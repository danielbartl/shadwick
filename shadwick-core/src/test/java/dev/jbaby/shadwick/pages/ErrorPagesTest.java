package dev.jbaby.shadwick.pages;

import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.RuntimeConfigurationType;
import org.apache.wicket.authorization.Action;
import org.apache.wicket.authorization.IAuthorizationStrategy;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.pages.AccessDeniedPage;
import org.apache.wicket.markup.html.pages.InternalErrorPage;
import org.apache.wicket.markup.html.pages.PageExpiredErrorPage;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.PageExpiredException;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.component.IRequestableComponent;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.IResource;
import org.apache.wicket.settings.ApplicationSettings;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Shadwick's error pages: installed in place of Wicket's defaults, their texts, statuses and the real error flows. */
class ErrorPagesTest {

    private WicketTester tester;

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private void start(App app) {
        tester = new WicketTester(app);
        tester.setExposeExceptions(false);
        // The session's locale comes from the JVM's default otherwise: en_US here, plain en on CI
        tester.getSession().setLocale(Locale.US);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private int status() {
        return tester.getLastResponse().getStatus();
    }

    private ApplicationSettings pages() {
        return tester.getApplication().getApplicationSettings();
    }

    @Test
    void givenShadwickInstalled_whenTheApplicationStarts_thenItsErrorPagesReplaceWicketsDefaults() {
        // given
        App app = new App();

        // when
        start(app);

        // then
        assertThat(pages().getAccessDeniedPage()).isEqualTo(SwAccessDeniedPage.class);
        assertThat(pages().getPageExpiredErrorPage()).isEqualTo(SwPageExpiredPage.class);
        assertThat(pages().getInternalErrorPage()).isEqualTo(SwInternalErrorPage.class);
    }

    @Test
    void givenAnApplicationSettingItsOwnErrorPageAfterInstall_whenItStarts_thenItsOwnPageStaysAndTheOthersAreShadwicks() {
        // given
        App app = new App() {
            @Override
            protected void init() {
                super.init();
                getApplicationSettings().setAccessDeniedPage(Secret.class);
            }
        };

        // when
        start(app);

        // then
        assertThat(pages().getAccessDeniedPage()).isEqualTo(Secret.class);
        assertThat(pages().getPageExpiredErrorPage()).isEqualTo(SwPageExpiredPage.class);
    }

    @Test
    void givenErrorPagesTurnedOff_whenTheApplicationStarts_thenWicketsDefaultsStay() {
        // given
        App app = new App() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this).setErrorPages(false);
            }
        };

        // when
        start(app);

        // then
        assertThat(pages().getAccessDeniedPage()).isEqualTo(AccessDeniedPage.class);
        assertThat(pages().getPageExpiredErrorPage()).isEqualTo(PageExpiredErrorPage.class);
        assertThat(pages().getInternalErrorPage()).isEqualTo(InternalErrorPage.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SwAccessDeniedPage  | 403 | Access denied        | You don't have permission to open this page.",
            "SwPageExpiredPage   | 410 | Page expired         | This page was open for too long. Open it again from the home page.",
            "SwInternalErrorPage | 500 | Something went wrong | The request couldn't be completed. Please try again in a moment.",
            "SwNotFoundPage      | 404 | Page not found       | The address may be mistyped, or the page may have moved.",
    })
    void givenAnErrorPage_whenItRenders_thenItSendsItsStatusTitleAndTextWithoutBeingIndexed(String page, int status, String title, String text)
            throws ClassNotFoundException {
        // given
        start(new App());
        Class<? extends WebPage> errorPage = Class.forName("dev.jbaby.shadwick.pages." + page).asSubclass(WebPage.class);

        // when
        tester.startPage(errorPage);

        // then
        assertThat(status()).isEqualTo(status);
        assertThat(html()).containsPattern("<title[^>]*>" + title + "</title>")
                .contains("<meta name=\"robots\" content=\"noindex\">")
                .containsPattern("<html[^>]* lang=\"en-US\" data-sw-mode-root")
                .contains("<main class=\"sw-error-page\">")
                .containsPattern("<h1 [^>]*class=\"sw-empty-title\"[^>]*>" + title + "</h1>")
                .contains(text.replace("'", "&#039;"))
                .doesNotContain("data-border");
    }

    @Test
    void givenAnErrorPage_whenItRenders_thenItLinksToTheHomePageAsAButton() {
        // given
        start(new App());

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        TagTester home = TagTester.createTagByAttribute(html(), "class", "sw-button");
        assertThat(home.getValue()).isEqualTo("Go to the home page");
        // The home page is the application's root, relative to the error page's address
        assertThat(home.getAttribute("href")).matches("(\\.\\./)+|\\./");
    }

    @Test
    void givenAGermanSession_whenAnErrorPageRenders_thenItsTextsAndLanguageAreGerman() {
        // given
        start(new App());
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        assertThat(html()).containsPattern("<title[^>]*>Seite nicht gefunden</title>")
                .contains("Zur Startseite")
                .containsPattern("<html[^>]* lang=\"de\"");
    }

    @Test
    void givenAPageTheUserMayNotOpen_whenTheyOpenIt_thenTheAccessDeniedPageIsSentWith403() {
        // given
        start(new App() {
            @Override
            protected void init() {
                super.init();
                getSecuritySettings().setAuthorizationStrategy(new DenySecret());
            }
        });

        // when
        tester.startPage(Secret.class);

        // then
        assertThat(status()).isEqualTo(403);
        assertThat(html()).containsPattern("<title[^>]*>Access denied</title>");
    }

    @Test
    void givenAPageThatHasExpired_whenTheUserClicksOnIt_thenThePageExpiredPageIsSentWith410() {
        // given
        start(new App());
        tester.startPage(Failing.class);

        // when
        tester.clickLink("expired");

        // then
        assertThat(status()).isEqualTo(410);
        assertThat(html()).containsPattern("<title[^>]*>Page expired</title>");
    }

    @Test
    void givenAnApplicationInDeployment_whenAnUnexpectedErrorHappens_thenTheInternalErrorPageIsSentWith500WithoutDetails() {
        // given
        start(new App() {
            @Override
            public RuntimeConfigurationType getConfigurationType() {
                return RuntimeConfigurationType.DEPLOYMENT;
            }
        });
        tester.startPage(Failing.class);

        // when
        tester.clickLink("broken");

        // then
        assertThat(status()).isEqualTo(500);
        assertThat(html()).containsPattern("<title[^>]*>Something went wrong</title>")
                .doesNotContain("Secret detail")
                .doesNotContain("Exception");
    }

    @Test
    void givenAnApplicationsOwnErrorPage_whenItRenders_thenItSendsItsStatusTitleAndText() {
        // given
        start(new App());

        // when
        tester.startPage(TooManyRequests.class);

        // then
        assertThat(status()).isEqualTo(429);
        assertThat(html()).containsPattern("<title[^>]*>Slow down</title>").contains("Try again in a minute.");
    }

    @Test
    void givenAStatusThatIsNoError_whenAnErrorPageIsMade_thenItIsRefused() {
        // given
        start(new App());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwErrorPage(302, "x", Model.of("a"), Model.of("b")) { })
                .withMessage("An error page sends a 4xx or 5xx status, not 302");
    }

    public static class App extends WebApplication {
        @Override
        public Class<Home> getHomePage() {
            return Home.class;
        }

        @Override
        protected void init() {
            super.init();
            Shadwick.install(this);
        }
    }

    public static class TooManyRequests extends SwErrorPage {
        public TooManyRequests() {
            super(429, "timer", Model.of("Slow down"), Model.of("Try again in a minute."));
        }
    }

    public static class Home extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body>Home</body></html>");
        }
    }

    public static class Secret extends Home {
    }

    /** One link throws an expired page, the other an unexpected error with a detail that mustn't be shown. */
    public static class Failing extends WebPage implements IMarkupResourceStreamProvider {
        public Failing() {
            add(new Link<Void>("expired") {
                @Override
                public void onClick() {
                    throw new PageExpiredException("Gone");
                }
            });
            add(new Link<Void>("broken") {
                @Override
                public void onClick() {
                    throw new IllegalStateException("Secret detail");
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><a wicket:id='expired'>x</a><a wicket:id='broken'>y</a></body></html>");
        }
    }

    static class DenySecret implements IAuthorizationStrategy {
        @Override
        public <T extends IRequestableComponent> boolean isInstantiationAuthorized(Class<T> type) {
            return !Secret.class.isAssignableFrom(type);
        }

        @Override
        public boolean isActionAuthorized(Component component, Action action) {
            return true;
        }

        @Override
        public boolean isResourceAuthorized(IResource resource, PageParameters parameters) {
            return true;
        }
    }
}

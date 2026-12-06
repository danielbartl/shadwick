package dev.jbaby.shadwick.pages;

import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.Component;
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
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.*;

/** Shadwick's error pages: installed in place of Wicket's defaults, their texts, statuses and the real error flows. */
class ErrorPagesTest {

    private WicketTester tester;

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private void start(App app) {
        tester = new WicketTester(app);
        tester.setExposeExceptions(false);
    }

    @Test
    void installReplacesWicketsDefaultErrorPages() {
        start(new App());
        var pages = tester.getApplication().getApplicationSettings();
        assertThat(pages.getAccessDeniedPage()).isEqualTo(SwAccessDeniedPage.class);
        assertThat(pages.getPageExpiredErrorPage()).isEqualTo(SwPageExpiredPage.class);
        assertThat(pages.getInternalErrorPage()).isEqualTo(SwInternalErrorPage.class);
    }

    @Test
    void errorPagesTheApplicationSetsStayEvenWhenSetAfterInstall() {
        start(new App() {
            @Override protected void init() {
                super.init();
                getApplicationSettings().setAccessDeniedPage(Secret.class);
            }
        });
        var pages = tester.getApplication().getApplicationSettings();
        assertThat(pages.getAccessDeniedPage()).isEqualTo(Secret.class);
        assertThat(pages.getPageExpiredErrorPage()).isEqualTo(SwPageExpiredPage.class);
    }

    @Test
    void turnedOffWicketsErrorPagesStay() {
        start(new App() {
            @Override protected void init() {
                super.init();
                Shadwick.install(this).setErrorPages(false);
            }
        });
        var pages = tester.getApplication().getApplicationSettings();
        assertThat(pages.getAccessDeniedPage()).isEqualTo(AccessDeniedPage.class);
        assertThat(pages.getPageExpiredErrorPage()).isEqualTo(PageExpiredErrorPage.class);
        assertThat(pages.getInternalErrorPage()).isEqualTo(InternalErrorPage.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SwAccessDeniedPage  | 403 | Access denied        | You don't have permission to open this page.",
            "SwPageExpiredPage   | 410 | Page expired         | This page was open for too long. Open it again from the home page.",
            "SwInternalErrorPage | 500 | Something went wrong | The request couldn't be completed. Please try again in a moment.",
            "SwNotFoundPage      | 404 | Page not found       | The address may be mistyped, or the page may have moved.",
    })
    void eachPageSendsItsStatusTitleTextAndALinkHome(String page, int status, String title, String text)
            throws ClassNotFoundException {
        start(new App());
        tester.startPage(Class.forName("dev.jbaby.shadwick.pages." + page).asSubclass(WebPage.class));
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(status);
        String html = tester.getLastResponseAsString();
        assertThat(html).containsPattern("<title[^>]*>" + title + "</title>")
                .contains("<meta name=\"robots\" content=\"noindex\">")
                .containsPattern("<html[^>]* lang=\"en-US\" data-sw-mode-root")
                .contains("<main class=\"sw-error-page\">")
                .containsPattern("<h1 [^>]*class=\"sw-empty-title\"[^>]*>" + title + "</h1>")
                .contains(text.replace("'", "&#039;"))
                .containsPattern("<a [^>]*class=\"sw-button\"[^>]*>Go to the home page</a>")
                .doesNotContain("data-border");
        tester.assertBookmarkablePageLink("state:content:home", Home.class, new PageParameters());
    }

    @Test
    void theTextsFollowTheLocale() {
        start(new App());
        tester.getSession().setLocale(Locale.GERMAN);
        tester.startPage(SwNotFoundPage.class);
        assertThat(tester.getLastResponseAsString()).containsPattern("<title[^>]*>Seite nicht gefunden</title>")
                .contains("Zur Startseite").containsPattern("<html[^>]* lang=\"de\"");
    }

    @Test
    void aDeniedPageShowsTheAccessDeniedPage() {
        start(new App() {
            @Override protected void init() {
                super.init();
                getSecuritySettings().setAuthorizationStrategy(new DenySecret());
            }
        });
        tester.startPage(Secret.class);
        tester.assertRenderedPage(SwAccessDeniedPage.class);
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void anExpiredPageShowsThePageExpiredPage() {
        start(new App());
        tester.startPage(Failing.class);
        tester.clickLink("expired");
        tester.assertRenderedPage(SwPageExpiredPage.class);
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(410);
    }

    @Test
    void anUnexpectedErrorInDeploymentShowsTheInternalErrorPageWithoutDetails() {
        start(new App() {
            @Override public RuntimeConfigurationType getConfigurationType() { return RuntimeConfigurationType.DEPLOYMENT; }
        });
        tester.startPage(Failing.class);
        tester.clickLink("broken");
        tester.assertRenderedPage(SwInternalErrorPage.class);
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(500);
        assertThat(tester.getLastResponseAsString()).doesNotContain("Secret detail").doesNotContain("Exception");
    }

    @Test
    void anApplicationsOwnErrorPageSendsItsStatus() {
        start(new App());
        tester.startPage(TooManyRequests.class);
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(429);
        assertThat(tester.getLastResponseAsString()).containsPattern("<title[^>]*>Slow down</title>")
                .contains("Try again in a minute.");
        assertThatIllegalArgumentException().isThrownBy(() -> new SwErrorPage(302, "x", Model.of("a"), Model.of("b")) { })
                .withMessage("An error page sends a 4xx or 5xx status, not 302");
    }

    public static class App extends WebApplication {
        @Override public Class<Home> getHomePage() { return Home.class; }
        @Override protected void init() {
            super.init();
            Shadwick.install(this);
        }
    }

    public static class TooManyRequests extends SwErrorPage {
        public TooManyRequests() { super(429, "timer", Model.of("Slow down"), Model.of("Try again in a minute.")); }
    }

    public static class Home extends WebPage implements IMarkupResourceStreamProvider {
        @Override public IResourceStream getMarkupResourceStream(org.apache.wicket.MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body>Home</body></html>");
        }
    }

    public static class Secret extends Home {
    }

    public static class Failing extends WebPage implements IMarkupResourceStreamProvider {
        public Failing() {
            add(new Link<Void>("expired") {
                @Override public void onClick() { throw new PageExpiredException("Gone"); }
            });
            add(new Link<Void>("broken") {
                @Override public void onClick() { throw new IllegalStateException("Secret detail"); }
            });
        }

        @Override public IResourceStream getMarkupResourceStream(org.apache.wicket.MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><a wicket:id='expired'>x</a><a wicket:id='broken'>y</a></body></html>");
        }
    }

    static class DenySecret implements IAuthorizationStrategy {
        @Override public <T extends IRequestableComponent> boolean isInstantiationAuthorized(Class<T> type) {
            return !Secret.class.isAssignableFrom(type);
        }
        @Override public boolean isActionAuthorized(Component component, Action action) { return true; }
        @Override public boolean isResourceAuthorized(IResource resource, org.apache.wicket.request.mapper.parameter.PageParameters parameters) { return true; }
    }
}

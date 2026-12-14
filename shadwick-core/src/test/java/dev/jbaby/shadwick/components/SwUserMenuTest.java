package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.DropdownMenuBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.MetaDataKey;
import org.apache.wicket.authorization.strategies.page.SimplePageAuthorizationStrategy;
import org.apache.wicket.Session;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.mock.MockHomePage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.http.flow.AbortWithHttpErrorCodeException;
import org.apache.wicket.resource.loader.ClassStringResourceLoader;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.catchThrowable;

class SwUserMenuTest {

    /** The signed-in user's name, kept in the session as an application would. */
    static final MetaDataKey<String> USER = new MetaDataKey<>() {
    };

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    /** A page with the user menu; stateless, as a public page or a sign-in page is. */
    public static class MenuPage extends WebPage implements IMarkupResourceStreamProvider {
        final SwUserMenu user;

        public MenuPage() {
            user = new SwUserMenu("user", () -> Session.get().getMetaData(USER));
            user.setDetail(Model.of("ada@example.com"));
            user.addLink("Profile", ProfilePage.class).setIcon("user");
            user.addLink("Settings", MenuPage.class);
            user.setSignInPage(SignInPage.class);
            add(user);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='user'></div></body></html>");
        }
    }

    public static class SignInPage extends MenuPage {
    }

    /** Signs out at the application's own URL, with a token, as with Spring Security's POST /logout. */
    public static class ElsewherePage extends MenuPage {
        static final AtomicInteger FIELD_READS = new AtomicInteger();

        public ElsewherePage() {
            user.setSignOutUrl("/logout").setSignOutFields(() -> {
                FIELD_READS.incrementAndGet();
                Map<String, String> fields = new LinkedHashMap<>();
                fields.put("_csrf", "t<k>\"1");
                fields.put("skipped", null);
                return fields;
            });
        }
    }

    public static class ProfilePage extends MenuPage {
    }

    /** The application's own sign-in page, built on another one. */
    public static class ThemedSignInPage extends SignInPage {
    }

    /** A menu whose sign-out and what follows it append to calls. */
    static class RecordingMenu extends SwUserMenu {
        private final StringBuilder calls;

        RecordingMenu(StringBuilder calls) {
            super("user", Model.of("Ada Lovelace"));
            this.calls = calls;
        }

        @Override
        protected void signOut() {
            calls.append("signOut ");
        }

        @Override
        protected void onSignedOut() {
            calls.append("onSignedOut");
        }
    }

    /** A menu for someone signed in whose name isn't known. */
    static class NamelessMenu extends SwUserMenu {
        NamelessMenu() {
            super("user", Model.of((String) null));
        }

        @Override
        protected boolean isSignedIn() {
            return true;
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private List<TagTester> menuItems() {
        return TagTester.createTagsByAttribute(html(), "role", "menuitem", false);
    }

    private List<TagTester> signOutFields() {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "signOutFields", false);
    }

    private void signIn(String name) {
        tester.getSession().setMetaData(USER, name);
    }

    private static <T> IModel<T> counting(AtomicInteger reads, T value) {
        return () -> {
            reads.incrementAndGet();
            return value;
        };
    }

    private void denyProfilePage() {
        tester.getApplication().getSecuritySettings().setAuthorizationStrategy(
                new SimplePageAuthorizationStrategy(ProfilePage.class, MockHomePage.class) {
                    @Override
                    protected boolean isAuthorized() {
                        return false;
                    }
                });
    }

    @Test
    void givenNoOneSignedIn_whenThePageRenders_thenTheMenuIsASidebarSignInLink() {
        // given
        signIn(null);

        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(tag("dropdown")).isNull();
        assertThat(tag("signIn").getValue()).contains("Sign in");
        assertThat(tag("signIn").getAttribute("class")).contains("sw-sidebar-menu-button");
    }

    @Test
    void givenNoOneSignedIn_whenSignInIsClicked_thenTheSignInPageRenders() {
        // given
        tester.startPage(MenuPage.class);

        // when
        tester.clickLink("user:signIn");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(SignInPage.class);
    }

    @ParameterizedTest
    @ValueSource(classes = {SignInPage.class, ThemedSignInPage.class})
    void givenNoOneSignedIn_whenTheSignInPageOrOneBuiltOnItRenders_thenThereIsNeitherASignInLinkNorAMenu(Class<? extends MenuPage> page) {
        // given
        signIn(null);

        // when
        tester.startPage(page);

        // then
        assertThat(tag("signIn")).isNull();
        assertThat(tag("dropdown")).isNull();
    }

    @Test
    void givenNoSignInPageAndNoOneSignedIn_whenTheMenuRenders_thenItShowsNothing() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of((String) null));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("dropdown")).isNull();
        assertThat(tag("signIn")).isNull();
    }

    @Test
    void givenSignedIn_whenThePageRenders_thenTheTriggerOpensTheMenuAsAPopoverInsteadOfASignInLink() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(tag("signIn")).isNull();
        TagTester trigger = tag("trigger");
        assertThat(trigger.getAttribute("aria-label")).isNull();
        assertThat(trigger.getAttribute("popovertarget")).isEqualTo(tag("menu").getAttribute("id"));
        assertThat(trigger.getAttribute("aria-haspopup")).isEqualTo("menu");
        assertThat(trigger.getAttribute("aria-expanded")).isEqualTo("false");
        assertThat(tag("menu").getAttribute("role")).isEqualTo("menu");
    }

    @Test
    void givenSignedIn_whenThePageRenders_thenTheTriggerShowsTheInitialsAndTheName() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(tag("initials").getValue()).isEqualTo("AL");
        assertThat(tag("name").getValue()).isEqualTo("Ada Lovelace");
    }

    @Test
    void givenSignedIn_whenTheProfilePageRenders_thenTheMenuShowsTheNameAndTheDetail() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(ProfilePage.class);

        // then
        assertThat(tag("menuName").getValue()).isEqualTo("Ada Lovelace");
        assertThat(tag("detail").getValue()).isEqualTo("ada@example.com");
    }

    @Test
    void givenSignedIn_whenTheProfilePageRenders_thenTheMenuItemsAreTheLinksThenSignOutWithTheProfileMarkedCurrent() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(ProfilePage.class);

        // then
        assertThat(menuItems()).extracting(item -> item.getChild("wicket:id", "label").getValue()).containsExactly("Profile", "Settings", "Sign out");
        assertThat(menuItems()).extracting(item -> item.getAttribute("aria-current")).containsExactly("page", null, null);
        assertThat(tag("linksEnd")).isNotNull();
    }

    @Test
    void givenALinkWithAnIconAndOneWithout_whenTheMenuRenders_thenOnlyTheFirstShowsAnIcon() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(ProfilePage.class);

        // then
        assertThat(menuItems().get(0).getChild("wicket:id", "icon").getName()).isEqualTo("svg");
        assertThat(menuItems().get(1).getChild("wicket:id", "icon")).isNull();
    }

    @Test
    void givenNoLinksOrDetail_whenTheMenuRenders_thenItHoldsOnlyTheNameAndSignOut() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("detail")).isNull();
        assertThat(tag("linksEnd")).isNull();
        assertThat(menuItems()).hasSize(1);
    }

    @Test
    void givenSignedIn_whenSignOutIsSubmitted_thenTheSessionIsInvalidatedAndTheHomePageRenders() {
        // given
        signIn("Ada Lovelace");
        tester.startPage(MenuPage.class);

        // when
        tester.submitForm("user:signOut");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(MockHomePage.class);
        assertThat(tester.getSession().getMetaData(USER)).isNull();
    }

    @Test
    void givenSignedInAndAFormOnAnotherSite_whenItSubmitsSignOut_thenItIsRefusedAndTheUserStaysSignedIn() {
        // given
        signIn("Ada Lovelace");
        tester.startPage(MenuPage.class);
        tester.getRequest().addHeader("sec-fetch-site", "cross-site");

        // when
        tester.submitForm("user:signOut");

        // then
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(403);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("Ada Lovelace");
    }

    @Test
    void givenSignedInAndARequestFromTheApplicationsOwnPage_whenSignOutIsSubmitted_thenTheUserIsSignedOut() {
        // given
        signIn("Ada Lovelace");
        tester.startPage(MenuPage.class);
        tester.getRequest().addHeader("sec-fetch-site", "same-origin");

        // when
        tester.submitForm("user:signOut");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(MockHomePage.class);
        assertThat(tester.getSession().getMetaData(USER)).isNull();
    }

    @Test
    void givenSignedIn_whenThePageRenders_thenSignOutIsAPostForm() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(tag("signOut").getName()).isEqualTo("form");
        assertThat(tag("signOut").getAttribute("method")).isEqualTo("post");
    }

    @Test
    void givenAPageStillOpenAfterTheUserWasSignedOutMeanwhile_whenSignOutIsSubmitted_thenTheHomePageRenders() {
        // given
        signIn("Ada Lovelace");
        tester.startPage(MenuPage.class);
        signIn(null);

        // when
        tester.submitForm("user:signOut");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(MockHomePage.class);
    }

    @Test
    void givenOverriddenSignOutAndWhatFollows_whenSignOutIsSubmitted_thenBothRunInOrder() {
        // given
        StringBuilder calls = new StringBuilder();
        tester.startComponentInPage(new RecordingMenu(calls));

        // when
        tester.submitForm("user:signOut");

        // then
        assertThat(calls).hasToString("signOut onSignedOut");
    }

    @Test
    void givenSignedIn_whenThePageRenders_thenItStaysStateless() {
        // given
        signIn("Ada Lovelace");

        // when
        MenuPage page = tester.startPage(MenuPage.class);

        // then
        assertThat(page.isPageStateless()).isTrue();
    }

    @Test
    void givenAPageRenderedWhileSignedOutAndAUserSignedInSince_whenItRendersAgain_thenTheMenuShowsThatUser() {
        // given
        tester.startPage(MenuPage.class);
        signIn("Grace Hopper");

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(tag("name").getValue()).isEqualTo("Grace Hopper");
        assertThat(tag("initials").getValue()).isEqualTo("GH");
    }

    @Test
    void givenSomeoneSignedInWithoutAName_whenTheMenuRenders_thenItShowsYourAccountAndAQuestionMark() {
        // given
        SwUserMenu user = new NamelessMenu();

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("dropdown")).isNotNull();
        assertThat(tag("name").getValue()).isEqualTo("Your account");
        assertThat(tag("initials").getValue()).isEqualTo("?");
    }

    @Test
    void givenNameAndPictureModels_whenTheMenuRenders_thenEachIsReadOnce() {
        // given
        AtomicInteger nameReads = new AtomicInteger();
        AtomicInteger pictureReads = new AtomicInteger();
        SwUserMenu user = new SwUserMenu("user", counting(nameReads, "Ada Lovelace")).setPicture(counting(pictureReads, "/ada.png"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(nameReads).hasValue(1);
        assertThat(pictureReads).hasValue(1);
    }

    @Test
    void givenAPicture_whenTheMenuRenders_thenItCoversTheInitialsAsADecorativeImage() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setPicture(Model.of("/ada.png"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("img").getAttribute("src")).isEqualTo("/ada.png");
        assertThat(tag("img").getAttribute("alt")).isEmpty();
        assertThat(tag("initials").getValue()).isEqualTo("AL");
    }

    @Test
    void givenAMenu_whenALinkGetsAnUnknownIcon_thenItIsRefusedRightAway() {
        // given
        SwUserMenu menu = new SwUserMenu("user", Model.of("Ada Lovelace"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> menu.addLink("Profile", MenuPage.class).setIcon("no-such-icon"));
    }

    @Test
    void givenTheHeaderPlacement_whenTheMenuRenders_thenTheTriggerIsAnAvatarButtonNamedForTheAccount() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setPlacement(SwUserMenu.Placement.HEADER);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("trigger").getAttribute("aria-label")).isEqualTo("Account: Ada Lovelace");
        assertThat(tag("trigger").getAttribute("class")).contains("sw-button").doesNotContain("sw-sidebar-menu-button");
        assertThat(tag("name")).isNull();
        assertThat(tag("initials").getAttribute("data-initials")).isEqualTo("AL");
    }

    @Test
    void givenTheHeaderPlacement_whenTheMenuRenders_thenItOpensBelowTheTriggerAlignedToItsEnd() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setPlacement(SwUserMenu.Placement.HEADER);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("menu").getAttribute("data-side")).isEqualTo("bottom");
        assertThat(tag("menu").getAttribute("data-align")).isEqualTo("end");
    }

    @Test
    void givenTheHeaderPlacementChangedBackToTheSidebar_whenTheMenuRenders_thenItIsASidebarMenuOpeningToTheRight() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setPlacement(SwUserMenu.Placement.HEADER);
        tester.startComponentInPage(user);
        user.setPlacement(SwUserMenu.Placement.SIDEBAR);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("trigger").getAttribute("aria-label")).isNull();
        assertThat(tag("menu").getAttribute("data-side")).isEqualTo("right");
        assertThat(tag("trigger").getAttribute("data-sw-sidebar-hint")).isEmpty();
    }

    @Test
    void whenTheMenuRenders_thenSignOutSubmitsAHiddenFormOutsideTheMenu() {
        // when
        tester.startComponentInPage(new SwUserMenu("user", Model.of("Ada")));

        // then
        assertThat(tag("signOut").getAttribute("hidden")).isNotNull();
        assertThat(tag("signOutButton").getAttribute("type")).isEqualTo("submit");
        assertThat(tag("signOutButton").getAttribute("form")).isEqualTo(tag("signOut").getAttribute("id"));
        assertThat(tag("menu").getValue()).doesNotContain("<form");
    }

    @Test
    void givenSignedInAndAGetRequest_whenTheSignOutFormIsProcessed_thenItIsRefusedAndTheUserStaysSignedIn() {
        // given
        signIn("Ada");
        MenuPage page = tester.startPage(MenuPage.class);
        tester.getRequest().setMethod("GET");

        // when
        Throwable refused = catchThrowable(() -> page.user.getSignOutForm().process(null));

        // then
        assertThat(refused).isInstanceOf(AbortWithHttpErrorCodeException.class);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("Ada");
    }

    @Test
    void givenSignedInAndADisabledMenu_whenAForgedSignOutIsProcessed_thenItIsRefusedAndTheUserStaysSignedIn() {
        // given
        signIn("Ada");
        MenuPage page = tester.startPage(MenuPage.class);
        page.user.setEnabled(false);
        tester.getRequest().setMethod("POST");

        // when
        Throwable refused = catchThrowable(() -> page.user.getSignOutForm().process(null));

        // then
        assertThat(refused).isInstanceOf(AbortWithHttpErrorCodeException.class);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("Ada");
    }

    @Test
    void givenANameAndADetailWithMarkupCharacters_whenTheMenuRenders_thenTheyAreEscaped() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("<Ada>")).setDetail("<ada@example.com>").setPicture("/ada.png");

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(html()).contains("&lt;Ada&gt;", "&lt;ada@example.com&gt;").doesNotContain("<Ada>");
    }

    @Test
    void givenADetailModel_whenTheMenuRenders_thenItIsReadOnce() {
        // given
        AtomicInteger reads = new AtomicInteger();
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada")).setDetail(counting(reads, "ada@example.com"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(reads).hasValue(1);
    }

    @Test
    void givenABlankDetail_whenTheMenuRenders_thenNeitherTheMenuNorTheTriggerShowsIt() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada")).setDetail(" ");

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("detail")).isNull();
        assertThat(tag("triggerDetail")).isNull();
    }

    @Test
    void givenABlankNameAndAnEmailDetail_whenTheMenuRenders_thenItSaysYourAccountWithTheEmailsInitial() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of(" ")).setDetail("ada@example.com");

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("name").getValue()).isEqualTo("Your account");
        assertThat(tag("initials").getValue()).isEqualTo("A");
    }

    /** A page mounted at {@code /account} whose menu links to URLs; WicketTester's filter is at {@code /servlet}. */
    public static class UrlMenuPage extends WebPage implements IMarkupResourceStreamProvider {
        public UrlMenuPage() {
            SwUserMenu user = new SwUserMenu("user", Model.of("Ada"));
            user.addLink("Account", "/servlet/account").setIcon("user");
            user.addLink(Model.of("Billing"), "/billing");
            user.addLink("Help", Model.of("https://example.com/help"));
            add(user);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='user'></div></body></html>");
        }
    }

    private TagTester menuLink(String label) {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "link", false).stream()
                .filter(tag -> tag.getValue().contains(">" + label + "<")).findFirst().orElseThrow();
    }

    @Test
    void givenLinksToUrls_whenTheMenuRenders_thenPathsAreUnderTheContextPathAndOtherUrlsAsTheyAre() {
        // given
        tester.getApplication().mountPage("/billing", UrlMenuPage.class);

        // when
        tester.startPage(UrlMenuPage.class);

        // then
        assertThat(menuLink("Billing").getAttribute("href")).isEqualTo("/context/billing");
        assertThat(menuLink("Help").getAttribute("href")).isEqualTo("https://example.com/help");
    }

    @Test
    void givenTheBrowserAtALinksPath_whenTheMenuRenders_thenOnlyThatLinkIsCurrent() {
        // given
        tester.getApplication().mountPage("/account", UrlMenuPage.class);

        // when
        tester.startPage(UrlMenuPage.class);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "aria-current", "page", false))
                .singleElement().satisfies(tag -> assertThat(tag.getValue()).contains(">Account<"));
    }

    @Test
    void givenPagesTheUserMayNotSee_whenTheMenuHasALinkToAUrl_thenItIsShown() {
        // given
        denyProfilePage();
        var user = new SwUserMenu("user", Model.of("Ada"));
        user.addLink("Private profile", ProfilePage.class);
        user.addLink("Account", "/account");

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(html()).contains(">Account<").doesNotContain("Private profile");
    }

    @Test
    void givenALinkToAPageTheUserMayNotSee_whenTheMenuRenders_thenTheLinkAndItsSeparatorAreLeftOut() {
        // given
        denyProfilePage();
        var user = new SwUserMenu("user", Model.of("Ada"));
        user.addLink("Private profile", ProfilePage.class);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(html()).doesNotContain("Private profile");
        assertThat(tag("linksEnd")).isNull();
    }

    @Test
    void givenTheHeaderPlacementWithAStartSideAndCentreAlignment_whenTheMenuRenders_thenItOpensThere() {
        // given
        var user = new SwUserMenu("user", Model.of("Ada")).setPlacement(SwUserMenu.Placement.HEADER)
                .setSide(DropdownMenuBehavior.Side.START).setAlign(DropdownMenuBehavior.Align.CENTER);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("menu").getAttribute("data-side")).isEqualTo("left");
        assertThat(tag("menu").getAttribute("data-align")).isEqualTo("center");
    }

    @Test
    void givenTheApplicationsOwnText_whenAHeaderMenuRenders_thenTheTriggerIsNamedWithIt() {
        // given
        tester.getApplication().getResourceSettings().getStringResourceLoaders().addFirst(new ClassStringResourceLoader(SwUserMenuTest.class));
        var user = new SwUserMenu("user", Model.of("Ada")).setPlacement(SwUserMenu.Placement.HEADER);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("trigger").getAttribute("aria-label")).isEqualTo("Account for Ada");
    }

    @Test
    void givenNoSignOutUrl_whenTheMenuRenders_thenSignOutUsesTheComponentsOwnForm() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(html()).doesNotContain("signOutTo", "signOutFields");
        assertThat(tag("signOutButton").getAttribute("form")).isEqualTo(tag("signOut").getAttribute("id"));
    }

    @Test
    void givenASignOutUrl_whenTheMenuRenders_thenSignOutPostsAPlainFormThereRelativeToTheServletContext() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(ElsewherePage.class);

        // then
        TagTester form = tag("signOutTo");
        assertThat(form.getName()).isEqualTo("form");
        assertThat(form.getAttribute("method")).isEqualTo("post");
        assertThat(form.getAttribute("action")).isEqualTo(tester.getRequest().getContextPath() + "/logout");
        assertThat(tag("signOutButton").getAttribute("form")).isEqualTo(form.getAttribute("id"));
    }

    @Test
    void givenASignOutUrlAndFields_whenTheMenuRenders_thenEachFieldWithAValueIsAnEscapedHiddenInputReadOnce() {
        // given
        signIn("Ada Lovelace");
        ElsewherePage.FIELD_READS.set(0);

        // when
        tester.startPage(ElsewherePage.class);

        // then
        assertThat(signOutFields()).singleElement().satisfies(field -> {
            assertThat(field.getAttribute("type")).isEqualTo("hidden");
            assertThat(field.getAttribute("name")).isEqualTo("_csrf");
            assertThat(field.getAttribute("value")).isEqualTo("t<k>\"1");
        });
        assertThat(html()).contains("value=\"t&lt;k&gt;&quot;1\"");
        assertThat(ElsewherePage.FIELD_READS.get()).isEqualTo(1);
    }

    @Test
    void givenASignOutUrl_whenTheMenuRenders_thenTheComponentsOwnFormIsLeftOut() {
        // given
        signIn("Ada Lovelace");

        // when
        tester.startPage(ElsewherePage.class);

        // then
        assertThat(tag("signOut")).isNull();
    }

    @Test
    void givenASignOutUrl_whenTheComponentsOwnFormIsCalled_thenItRefusesAndTheUserStaysSignedIn() {
        // given
        signIn("Ada Lovelace");
        ElsewherePage page = tester.startPage(ElsewherePage.class);

        // when
        tester.executeListener(page.user.getSignOutForm());

        // then
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(403);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("Ada Lovelace");
    }

    @Test
    void givenAFullSignOutUrl_whenTheMenuRenders_thenItIsUsedAsGivenWithoutFields() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setSignOutUrl(Model.of("https://id.example.com/end-session?client=a&b=c"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("signOutTo").getAttribute("action")).isEqualTo("https://id.example.com/end-session?client=a&b=c");
        assertThat(signOutFields()).isEmpty();
    }

    @Test
    void givenARelativeSignOutPath_whenTheMenuRenders_thenItIsUsedAsGiven() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setSignOutUrl(Model.of("sign-out"));

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("signOutTo").getAttribute("action")).isEqualTo("sign-out");
    }

    @Test
    void givenASignOutUrlSetBackToNull_whenTheMenuRenders_thenSignOutUsesTheComponentsOwnFormAgain() {
        // given
        SwUserMenu user = new SwUserMenu("user", Model.of("Ada Lovelace")).setSignOutUrl("sign-out").setSignOutUrl((String) null);

        // when
        tester.startComponentInPage(user);

        // then
        assertThat(tag("signOutTo")).isNull();
        assertThat(tag("signOutButton").getAttribute("form")).isEqualTo(tag("signOut").getAttribute("id"));
    }

    @Test
    void givenASignOutUrlAndNoOneSignedIn_whenThePageRenders_thenThereIsNoSignOutForm() {
        // given
        signIn(null);

        // when
        tester.startPage(ElsewherePage.class);

        // then
        assertThat(tag("signOutTo")).isNull();
    }
}

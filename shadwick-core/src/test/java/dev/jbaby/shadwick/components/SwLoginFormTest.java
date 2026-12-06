package dev.jbaby.shadwick.components;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.MetaDataKey;
import org.apache.wicket.RestartResponseAtInterceptPageException;
import org.apache.wicket.Session;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwLoginFormTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void noInlineStylesOrHandlers() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    /** A sign-in page checking "ada"/"secret", remembering the attempts. */
    public static class LoginPage extends WebPage implements IMarkupResourceStreamProvider {
        public final List<String> attempts = new ArrayList<>();
        public boolean signedIn;
        public final SwLoginForm login;
        private final boolean nested;

        public LoginPage() {
            this(false);
        }

        public LoginPage(boolean nested) {
            this.nested = nested;
            login = new SwLoginForm("login") {
                @Override
                protected boolean signIn(String username, String password, boolean rememberMe) {
                    attempts.add(username + "/" + password + "/" + rememberMe);
                    return "ada".equals(username) && "secret".equals(password);
                }

                @Override
                protected void onSignedIn() {
                    signedIn = true;
                }
            };
            if (nested) {
                Form<Void> outer = new Form<>("outer");
                add(outer);
                outer.add(login);
            } else {
                add(login);
            }
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            String login = "<div wicket:id='login'></div>";
            return new StringResourceStream("<html><body>" + (nested ? "<form wicket:id='outer'>" + login + "</form>" : login)
                    + "</body></html>");
        }
    }

    private static final MetaDataKey<String> USER = new MetaDataKey<>() {};

    /** A sign-in page keeping SwLoginForm's own onSignedIn; it remembers the user in the session. */
    public static class SignInPage extends WebPage implements IMarkupResourceStreamProvider {
        public SignInPage() {
            add(SwLoginForm.signIn("login", (username, password) -> {
                Session.get().setMetaData(USER, username);
                return true;
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='login'></div></body></html>");
        }
    }

    /** A page for signed-in users only, sending everyone else to sign in first. */
    public static class MembersPage extends WebPage implements IMarkupResourceStreamProvider {
        public MembersPage() {
            if (Session.get().getMetaData(USER) == null) {
                throw new RestartResponseAtInterceptPageException(SignInPage.class);
            }
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>Members only</body></html>");
        }
    }

    /** A page for the "forgot your password?" link. */
    public static class ForgotPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>Reset</body></html>");
        }
    }

    private void signIn(String username, String password) {
        FormTester form = tester.newFormTester("login:form");
        form.setValue("username:input", username);
        form.setValue("password:input", password);
        tester.executeAjaxEvent("login:form:signIn", "click");
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester usernameInput() {
        return TagTester.createTagByAttribute(html(), "autocomplete", "username");
    }

    private TagTester passwordInput() {
        return TagTester.createTagByAttribute(html(), "type", "password");
    }

    private String failure() {
        return tester.getTagByWicketId("failed").getValue();
    }

    private long updatedComponents() {
        return Pattern.compile("<component id=").matcher(html()).results().count();
    }

    private void submitNatively(String username, String password) {
        FormTester form = tester.newFormTester("login:form");
        form.setValue("username:input", username);
        form.setValue("password:input", password);
        form.submit("signIn");
    }

    @Test
    void whenTheFormRenders_thenItsFieldsHelpPasswordManagers() {
        // when
        tester.startPage(LoginPage.class);

        // then
        assertThat(usernameInput().getAttribute("autocapitalize")).isEqualTo("none");
        assertThat(usernameInput().getAttribute("spellcheck")).isEqualTo("false");
        assertThat(passwordInput().getAttribute("autocomplete")).isEqualTo("current-password");
    }

    @Test
    void whenTheFormRenders_thenItIsAFieldGroupOfLabelledFieldsAndASignInButton() {
        // when
        tester.startPage(LoginPage.class);

        // then
        assertThat(html()).contains(">Username</label>", ">Password</label>", ">Sign in</button>");
        assertThat(tester.getTagByWicketId("form").getAttribute("class")).isEqualTo("sw-field-group sw-login-form");
    }

    @Test
    void whenTheFormRenders_thenItHasNoFailureRememberMeOrPlainSubmitButton() {
        // when
        tester.startPage(LoginPage.class);

        // then
        assertThat(tester.getTagByWicketId("failed")).isNull();
        assertThat(tester.getTagByWicketId("options")).isNull();
        assertThat(tester.getTagByWicketId("post")).isNull();
    }

    @Test
    void whenTheFormRenders_thenItIsAWicketFormWithoutUrlOrPlainFieldNames() {
        // when
        tester.startPage(LoginPage.class);

        // then
        assertThat(tester.getTagByWicketId("form").getAttribute("action")).doesNotContain("/login");
        assertThat(html()).doesNotContain("name=\"username\"");
    }

    @Test
    void givenTheForm_whenSigningInFails_thenOnlyTheAlertAndPasswordAreUpdatedAndThePasswordIsFocused() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);
        String password = passwordInput().getAttribute("id");

        // when
        signIn("ada", "wrong");

        // then
        assertThat(page.attempts).containsExactly("ada/wrong/false");
        assertThat(page.signedIn).isFalse();
        assertThat(updatedComponents()).isEqualTo(2);
        assertThat(html()).contains("Wrong username or password.", "type=\"password\"").doesNotContain("autocomplete=\"username\"");
        assertThat(html()).contains("Wicket.Focus.setFocusOnId('" + password + "')");
    }

    @Test
    void givenAFailedSignIn_whenThePageRendersAgain_thenADestructiveAlertSaysSoWithoutDetailsAndThePasswordIsEmpty() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);
        signIn("ada", "wrong");

        // when
        tester.startPage(page);

        // then
        TagTester failed = tester.getTagByWicketId("failed");
        assertThat(failed.getValue()).contains("Wrong username or password.");
        assertThat(failed.getAttribute("role")).isEqualTo("alert");
        assertThat(failed.getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(passwordInput().getAttribute("value")).isNullOrEmpty();
    }

    @Test
    void givenAFailedSignIn_whenSigningInSucceedsOnAPageThatStays_thenTheAlertIsHiddenAgain() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);
        signIn("ada", "wrong");
        String failed = tester.getTagByWicketId("failed").getAttribute("id");

        // when
        signIn("ada", "secret");

        // then
        assertThat(page.signedIn).isTrue();
        assertThat(page.attempts).containsExactly("ada/wrong/false", "ada/secret/false");
        assertThat(html()).contains("<component id=\"" + failed + "\"").doesNotContain("Wrong username or password.");
    }

    @Test
    void givenAMembersPageThatSentTheUserToSignIn_whenSigningInSucceeds_thenTheMembersPageRenders() {
        // given
        tester.startPage(MembersPage.class);

        // when
        signIn("ada", "secret");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(MembersPage.class);
    }

    @Test
    void givenNoPageToGoBackTo_whenSigningInSucceeds_thenTheHomePageRenders() {
        // given
        tester.startPage(SignInPage.class);

        // when
        signIn("ada", "secret");

        // then
        assertThat(tester.getLastRenderedPage()).isInstanceOf(tester.getApplication().getHomePage());
    }

    @Test
    void givenAnHttpSession_whenSigningInSucceeds_thenTheSessionIdChangesButTheSessionIsKept() {
        // given
        tester.getHttpSession().setTemporary(false);
        tester.startPage(SignInPage.class);
        String idBefore = tester.getHttpSession().getId();

        // when
        signIn("ada", "secret");

        // then
        assertThat(tester.getHttpSession().getId()).isNotEqualTo(idBefore);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("ada");
    }

    @Test
    void givenTheForm_whenSignInIsPressedWithoutCredentials_thenNothingIsTriedAndEachFieldSaysItIsRequired() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);

        // when
        signIn("", "");

        // then
        assertThat(page.attempts).isEmpty();
        assertThat(html()).contains("'Username' is required.", "'Password' is required.");
    }

    @Test
    void givenNoJavaScript_whenSigningInFails_thenThePageShowsTheFailure() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);

        // when
        submitNatively("ada", "wrong");

        // then
        assertThat(page.attempts).containsExactly("ada/wrong/false");
        assertThat(failure()).contains("Wrong username or password.");
    }

    @Test
    void givenNoJavaScriptAndAFailedSignIn_whenSigningInSucceeds_thenTheUserIsSignedIn() {
        // given
        LoginPage page = tester.startPage(LoginPage.class);
        submitNatively("ada", "wrong");

        // when
        submitNatively("ada", "secret");

        // then
        assertThat(page.signedIn).isTrue();
    }

    @Test
    void givenAFormInsideAPagesForm_whenSigningInSucceeds_thenTheUserIsSignedIn() {
        // given
        LoginPage page = tester.startPage(new LoginPage(true));
        FormTester form = tester.newFormTester("outer:login:form");
        form.setValue("username:input", "ada");
        form.setValue("password:input", "secret");

        // when
        tester.executeAjaxEvent("outer:login:form:signIn", "click");

        // then
        assertThat(page.signedIn).isTrue();
    }

    @Test
    void givenAForgotPasswordPage_whenTheFormRenders_thenItLinksThereWithALinkButton() {
        // given
        LoginPage page = new LoginPage();
        page.login.setForgotPasswordLink(ForgotPage.class);

        // when
        tester.startPage(page);

        // then
        TagTester forgot = tester.getTagByWicketId("forgot");
        assertThat(forgot.getValue()).contains("Forgot your password?");
        assertThat(forgot.getAttribute("href")).contains("ForgotPage");
        assertThat(forgot.getAttribute("class")).isEqualTo("sw-button");
        assertThat(forgot.getAttribute("data-variant")).isEqualTo("link");
    }

    @Test
    void givenRememberMeTicked_whenSigningIn_thenSignInIsAskedToRemember() {
        // given
        LoginPage page = new LoginPage();
        page.login.setRememberMe(true);
        tester.startPage(page);
        tester.newFormTester("login:form").setValue("options:rememberMe:input", true);

        // when
        signIn("ada", "secret");

        // then
        assertThat(page.attempts).containsExactly("ada/secret/true");
    }

    @Test
    void givenAGermanSessionAndAUsernameLabel_whenTheFormRenders_thenItUsesTheLabelAndGermanTexts() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        LoginPage page = new LoginPage();
        page.login.setUsernameLabel("E-Mail");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains(">E-Mail</label>", ">Passwort</label>", ">Anmelden</button>");
    }

    @Test
    void givenAGermanSessionAndAFailedSignIn_whenThePageRendersAgain_thenTheFailureIsInGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        LoginPage page = tester.startPage(LoginPage.class);
        signIn("ada", "wrong");

        // when
        tester.startPage(page);

        // then
        assertThat(failure()).contains("Benutzername oder Passwort ist falsch.");
    }

    @Test
    void givenAFormWithoutSignInOrUrl_whenItRenders_thenItFailsSayingHowToSignIn() {
        // given
        SwLoginForm login = new SwLoginForm("login");

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(login))
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("Sign-in form 'login' can't sign in: override signIn(...), create it with "
                        + "SwLoginForm.signIn(id, ...), or post to a URL with setSignInUrl(...)");
    }

    // --- Posting to a URL, e.g. Spring Security's form login ---

    /** Posts to /login with a CSRF field and remember-me. */
    private static SwLoginForm postingForm() {
        Map<String, String> csrf = new LinkedHashMap<>();
        csrf.put("_csrf", "token-1");
        return new SwLoginForm("login")
                .setSignInUrl("/login")
                .setSignInFields(() -> csrf)
                .setRememberMe(true);
    }

    /** The names of the inputs in the response. */
    private List<String> inputNames() {
        return Pattern.compile("<input\\b[^>]*?\\sname=\"([^\"]*)\"").matcher(html()).results().map(match -> match.group(1)).toList();
    }

    private TagTester input(String name) {
        return TagTester.createTagByAttribute(html(), "name", name);
    }

    @Test
    void givenASignInUrl_whenTheFormRenders_thenItPostsThereRelativeToTheServletContext() {
        // given
        SwLoginForm login = postingForm();

        // when
        tester.startComponentInPage(login);

        // then
        TagTester form = tester.getTagByWicketId("form");
        assertThat(form.getAttribute("action")).isEqualTo(tester.getRequest().getContextPath() + "/login");
        assertThat(form.getAttribute("method")).isEqualTo("post");
    }

    @Test
    void givenASignInUrl_whenTheFormRenders_thenItsFieldsHavePlainNamesAndAreNativelyRequired() {
        // given
        SwLoginForm login = postingForm();

        // when
        tester.startComponentInPage(login);

        // then
        assertThat(input("username").getAttribute("autocomplete")).isEqualTo("username");
        assertThat(input("username").getAttribute("required")).isEqualTo("required");
        assertThat(input("password").getAttribute("type")).isEqualTo("password");
        assertThat(input("password").getAttribute("required")).isEqualTo("required");
        assertThat(input("remember-me").getAttribute("type")).isEqualTo("checkbox");
    }

    @Test
    void givenASignInUrlAndSignInFields_whenTheFormRenders_thenTheFieldsAreHiddenInputs() {
        // given
        SwLoginForm login = postingForm();

        // when
        tester.startComponentInPage(login);

        // then
        assertThat(input("_csrf").getAttribute("type")).isEqualTo("hidden");
        assertThat(input("_csrf").getAttribute("value")).isEqualTo("token-1");
    }

    @Test
    void givenASignInUrl_whenTheFormRenders_thenAPlainSubmitButtonSendsItWithoutAjaxOrFailure() {
        // given
        SwLoginForm login = postingForm();

        // when
        tester.startComponentInPage(login);

        // then
        assertThat(tester.getTagByWicketId("signIn")).isNull();
        TagTester post = tester.getTagByWicketId("post");
        assertThat(post.getAttribute("type")).isEqualTo("submit");
        assertThat(post.getAttribute("class")).isEqualTo("sw-button");
        assertThat(post.getValue()).isEqualTo("Sign in");
        assertThat(html()).doesNotContain("Wicket.Ajax");
        assertThat(tester.getTagByWicketId("failed")).isNull();
    }

    @Test
    void givenOtherFieldNamesAndAFailure_whenThePostingFormRenders_thenItUsesTheNamesAndShowsTheFailure() {
        // given
        SwLoginForm login = postingForm().setFieldNames("email", "secret", "stay").setFailed(true);

        // when
        tester.startComponentInPage(login);

        // then
        assertThat(inputNames()).contains("email", "secret", "stay", "_csrf").doesNotContain("username", "password", "remember-me");
        assertThat(failure()).contains("Wrong username or password.");
    }

    @Test
    void givenARenderedPostingForm_whenItsWicketFormIsAskedToCallItsListener_thenItRefuses() {
        // given
        tester.startComponentInPage(postingForm());
        Form<?> form = (Form<?>) tester.getComponentFromLastRenderedPage("login:form");

        // when
        boolean callable = form.canCallListener();

        // then
        assertThat(callable).isFalse();
    }

    @Test
    void givenAPostingFormInsideAPagesForm_whenItRenders_thenItFailsNamingTheOuterForm() {
        // given
        LoginPage page = new LoginPage(true);
        page.login.setSignInUrl("/login");

        // when / then
        assertThatThrownBy(() -> tester.startPage(page)).hasStackTraceContaining("posts to a URL, so it can't be inside form 'outer'");
    }

    @Test
    void givenAnAbsoluteSignInUrl_whenTheFormRenders_thenItIsKept() {
        // given
        SwLoginForm login = postingForm().setSignInUrl("https://id.example.com/login");

        // when
        tester.startComponentInPage(login);

        // then
        assertThat(tester.getTagByWicketId("form").getAttribute("action")).isEqualTo("https://id.example.com/login");
    }
}

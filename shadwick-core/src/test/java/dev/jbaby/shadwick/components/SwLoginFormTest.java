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
        assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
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

    /** The names of the inputs in the response. */
    private List<String> inputNames() {
        return java.util.regex.Pattern.compile("<input\\b[^>]*?\\sname=\"([^\"]*)\"").matcher(tester.getLastResponseAsString())
                .results().map(match -> match.group(1)).toList();
    }

    private TagTester input(String name) {
        TagTester input = TagTester.createTagByAttribute(tester.getLastResponseAsString(), "name", name);
        assertThat(input).as("input " + name).isNotNull();
        return input;
    }

    @Test
    void theFormHelpsPasswordManagers() {
        tester.startPage(LoginPage.class);

        TagTester username = tester.getTagById(tester.getComponentFromLastRenderedPage("login:form:username:input").getMarkupId());
        TagTester password = tester.getTagById(tester.getComponentFromLastRenderedPage("login:form:password:input").getMarkupId());
        assertThat(username.getAttribute("autocomplete")).isEqualTo("username");
        assertThat(username.getAttribute("autocapitalize")).isEqualTo("none");
        assertThat(username.getAttribute("spellcheck")).isEqualTo("false");
        assertThat(password.getAttribute("type")).isEqualTo("password");
        assertThat(password.getAttribute("autocomplete")).isEqualTo("current-password");
        // Labelled fields in a field group
        assertThat(tester.getLastResponseAsString()).contains(">Username</label>", ">Password</label>", ">Sign in</button>");
        assertThat(tester.getTagByWicketId("form").getAttribute("class")).isEqualTo("sw-field-group sw-login-form");
        tester.assertInvisible("login:form:failed");
        tester.assertInvisible("login:form:options");
        tester.assertInvisible("login:form:post");
        // A Wicket form: no URL to post to, no extra fields
        assertThat(tester.getTagByWicketId("form").getAttribute("action")).doesNotContain("/login");
        assertThat(tester.getLastResponseAsString()).doesNotContain("name=\"username\"");
    }

    @Test
    void aFailedSignInSaysSoWithoutDetailsClearsThePasswordAndFocusesIt() {
        LoginPage page = tester.startPage(LoginPage.class);

        signIn("ada", "wrong");

        assertThat(page.attempts).containsExactly("ada/wrong/false");
        assertThat(page.signedIn).isFalse();
        // Only the alert and the password are updated, so the rest keeps its state
        tester.assertComponentOnAjaxResponse("login:form:failed");
        tester.assertComponentOnAjaxResponse("login:form:password");
        assertThat(tester.getLastResponseAsString()).doesNotContain("autocomplete=\"username\"");
        String focus = "Wicket.Focus.setFocusOnId('" + tester.getComponentFromLastRenderedPage("login:form:password:input").getMarkupId() + "')";
        assertThat(tester.getLastResponseAsString()).contains(focus);

        tester.startPage(page);
        TagTester failed = tester.getTagByWicketId("failed");
        assertThat(failed.getValue()).contains("Wrong username or password.");
        assertThat(failed.getAttribute("role")).isEqualTo("alert");
        assertThat(failed.getAttribute("data-variant")).isEqualTo("destructive");
        String passwordId = tester.getComponentFromLastRenderedPage("login:form:password:input").getMarkupId();
        assertThat(tester.getTagById(passwordId).getAttribute("value")).isNullOrEmpty();
    }

    @Test
    void aSuccessfulSignInContinuesAndHidesAnEarlierFailure() {
        LoginPage page = tester.startPage(LoginPage.class);
        signIn("ada", "wrong");
        signIn("ada", "secret");
        assertThat(page.signedIn).isTrue();
        assertThat(page.attempts).containsExactly("ada/wrong/false", "ada/secret/false");
        // This page's onSignedIn stays on the page: the alert is updated to its hidden placeholder
        tester.assertComponentOnAjaxResponse("login:form:failed");
        assertThat(tester.getLastResponseAsString()).doesNotContain("Wrong username or password.");
    }

    @Test
    void aSuccessfulSignInContinuesToThePageTheUserWasGoingTo() {
        tester.startPage(MembersPage.class);
        tester.assertRenderedPage(SignInPage.class);

        signIn("ada", "secret");

        tester.assertRenderedPage(MembersPage.class);
    }

    @Test
    void aSuccessfulSignInWithoutAPageToGoBackToGoesHome() {
        tester.startPage(SignInPage.class);
        signIn("ada", "secret");
        tester.assertRenderedPage(tester.getApplication().getHomePage());
    }

    @Test
    void aSuccessfulSignInChangesTheSessionIdButKeepsTheSession() {
        // The HTTP session a servlet container would have; MockApplication's store creates none
        tester.getHttpSession().setTemporary(false);
        tester.startPage(SignInPage.class);
        String idBefore = tester.getHttpSession().getId();

        signIn("ada", "secret");

        assertThat(tester.getHttpSession().getId()).isNotEqualTo(idBefore);
        assertThat(tester.getSession().getMetaData(USER)).isEqualTo("ada");
    }

    @Test
    void emptyCredentialsAreNotTried() {
        LoginPage page = tester.startPage(LoginPage.class);
        signIn("", "");
        assertThat(page.attempts).isEmpty();
        // Each field shows its own error
        assertThat(tester.getLastResponseAsString()).contains("'Username' is required.", "'Password' is required.");
    }

    @Test
    void withoutJavaScriptTheFormSignsInNatively() {
        LoginPage page = tester.startPage(LoginPage.class);
        FormTester form = tester.newFormTester("login:form");
        form.setValue("username:input", "ada");
        form.setValue("password:input", "wrong");
        form.submit("signIn");

        assertThat(page.attempts).containsExactly("ada/wrong/false");
        assertThat(tester.getTagByWicketId("failed").getValue()).contains("Wrong username or password.");

        form = tester.newFormTester("login:form");
        form.setValue("username:input", "ada");
        form.setValue("password:input", "secret");
        form.submit("signIn");
        assertThat(page.signedIn).isTrue();
    }

    @Test
    void itWorksInsideAPagesForm() {
        LoginPage page = tester.startPage(new LoginPage(true));
        FormTester form = tester.newFormTester("outer:login:form");
        form.setValue("username:input", "ada");
        form.setValue("password:input", "secret");
        tester.executeAjaxEvent("outer:login:form:signIn", "click");
        assertThat(page.signedIn).isTrue();
    }

    @Test
    void theFormOffersRememberMeAndAForgotLink() {
        LoginPage page = new LoginPage();
        page.login.setRememberMe(true).setForgotPasswordLink(ForgotPage.class);
        tester.startPage(page);
        TagTester forgot = tester.getTagByWicketId("forgot");
        assertThat(forgot.getValue()).contains("Forgot your password?");
        assertThat(forgot.getAttribute("href")).contains("ForgotPage");
        assertThat(forgot.getAttribute("class")).isEqualTo("sw-button");
        assertThat(forgot.getAttribute("data-variant")).isEqualTo("link");

        FormTester form = tester.newFormTester("login:form");
        form.setValue("options:rememberMe:input", true);
        signIn("ada", "secret");
        assertThat(page.attempts).containsExactly("ada/secret/true");
    }

    @Test
    void theUsernameCanBeNamedAndTheTextsAreTranslated() {
        tester.getSession().setLocale(Locale.GERMANY);
        LoginPage page = new LoginPage();
        page.login.setUsernameLabel("E-Mail");
        tester.startPage(page);
        assertThat(tester.getLastResponseAsString()).contains(">E-Mail</label>", ">Passwort</label>", ">Anmelden</button>");
        signIn("ada", "wrong");
        tester.startPage(page);
        assertThat(tester.getTagByWicketId("failed").getValue()).contains("Benutzername oder Passwort ist falsch.");
    }

    @Test
    void aFormThatCanNotSignInFailsFast() {
        assertThatThrownBy(() -> tester.startComponentInPage(new SwLoginForm("login")))
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("Sign-in form 'login' can't sign in: override signIn(...), create it with "
                        + "SwLoginForm.signIn(id, ...), or post to a URL with setSignInUrl(...)");
    }

    // --- Posting to a URL, e.g. Spring Security's form login ---

    private SwLoginForm postingForm() {
        Map<String, String> csrf = new LinkedHashMap<>();
        csrf.put("_csrf", "token-1");
        return new SwLoginForm("login")
                .setSignInUrl("/login")
                .setSignInFields(() -> csrf)
                .setRememberMe(true);
    }

    @Test
    void postingToAUrlMakesAPlainFormWithPlainNames() {
        tester.startComponentInPage(postingForm());

        TagTester form = tester.getTagByWicketId("form");
        // Relative to the servlet context
        assertThat(form.getAttribute("action")).isEqualTo(tester.getRequest().getContextPath() + "/login");
        assertThat(form.getAttribute("method")).isEqualTo("post");
        assertThat(input("username").getAttribute("autocomplete")).isEqualTo("username");
        assertThat(input("username").getAttribute("required")).isEqualTo("required");
        assertThat(input("password").getAttribute("type")).isEqualTo("password");
        assertThat(input("password").getAttribute("required")).isEqualTo("required");
        assertThat(input("remember-me").getAttribute("type")).isEqualTo("checkbox");
        assertThat(input("_csrf").getAttribute("type")).isEqualTo("hidden");
        assertThat(input("_csrf").getAttribute("value")).isEqualTo("token-1");
        // A plain submit button: no Ajax submits the form to Wicket
        tester.assertInvisible("login:form:signIn");
        TagTester post = tester.getTagByWicketId("post");
        assertThat(post.getAttribute("type")).isEqualTo("submit");
        assertThat(post.getAttribute("class")).isEqualTo("sw-button");
        assertThat(post.getValue()).isEqualTo("Sign in");
        assertThat(tester.getLastResponseAsString()).doesNotContain("Wicket.Ajax");
        tester.assertInvisible("login:form:failed");
    }

    @Test
    void theFieldNamesCanBeChangedAndTheFailureShown() {
        tester.startComponentInPage(postingForm().setFieldNames("email", "secret", "stay").setFailed(true));
        assertThat(inputNames())
                .contains("email", "secret", "stay", "_csrf")
                .doesNotContain("username", "password", "remember-me");
        assertThat(tester.getTagByWicketId("failed").getValue()).contains("Wrong username or password.");
    }

    @Test
    void postingToAUrlTheWicketFormRefusesItsListener() {
        tester.startComponentInPage(postingForm());
        Form<?> form = (Form<?>) tester.getComponentFromLastRenderedPage("login:form");
        assertThat(form.canCallListener()).isFalse();
    }

    @Test
    void postingToAUrlCantBeInsideAnotherForm() {
        LoginPage page = new LoginPage(true);
        page.login.setSignInUrl("/login");
        assertThatThrownBy(() -> tester.startPage(page))
                .hasStackTraceContaining("posts to a URL, so it can't be inside form 'outer'");
    }

    @Test
    void absoluteUrlsAreKept() {
        tester.startComponentInPage(postingForm().setSignInUrl("https://id.example.com/login"));
        assertThat(tester.getTagByWicketId("form").getAttribute("action")).isEqualTo("https://id.example.com/login");
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.AlertBehavior;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.components.form.SwCheckBox;
import dev.jbaby.shadwick.components.form.SwPasswordField;
import dev.jbaby.shadwick.components.form.SwTextField;
import dev.jbaby.shadwick.util.SerializableBiFunction;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.Page;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.util.lang.Args;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A sign-in form: username, password, an optional "Remember me" checkbox and "Forgot your password?" link, and a
 * Sign in button. It follows Wicket Oat's {@code OatLoginForm}, and signs in one of two ways.
 * <p>
 * <b>In Wicket</b>, e.g. with wicket-auth-roles: override {@link #signIn} or use the factory,
 * <pre>{@code
 * add(SwLoginForm.signIn("login", (username, password) -> AuthenticatedWebSession.get().signIn(username, password)));
 * }</pre>
 * After a successful sign-in the session gets a new id (against session fixation) and {@link #onSignedIn} continues to
 * the page the user was going to, or else the home page. A failed one shows the {@code SwLoginForm.failed} message
 * ("Wrong username or password.") as an alert, without telling which of the two was wrong, and clears the password.
 * It submits over Ajax, and natively without JavaScript.
 * <p>
 * <b>By posting to a URL</b>, e.g. Spring Security's form login: {@link #setSignInUrl} makes the form a plain
 * {@code POST} to that URL with plain field names ({@code username}, {@code password}, {@code remember-me}: Spring
 * Security's, see {@link #setFieldNames}) and the hidden fields of {@link #setSignInFields}, such as the CSRF token.
 * The application then shows the failure, e.g. {@code setFailed(parameters.get("error") != null)} after Spring's
 * {@code /login?error} redirect.
 * <p>
 * The fields carry {@code autocomplete} hints, so password managers fill them in. The texts are the
 * {@code SwLoginForm.*} resources; {@link #setUsernameLabel} names the username, e.g. "Email". Use it on
 * {@code <div wicket:id="login"></div>}.
 */
public class SwLoginForm extends Panel {

    private final IModel<String> username = new Model<>();
    private final IModel<String> password = new Model<>();
    private final IModel<Boolean> rememberMe = Model.of(false);
    private boolean showRememberMe;
    private Class<? extends Page> forgotPasswordPage;
    private IModel<String> usernameLabel;
    private IModel<String> signInUrl;
    private IModel<Map<String, String>> signInFields;
    private IModel<Boolean> failedModel;
    private String usernameName = "username", passwordName = "password", rememberMeName = "remember-me";
    // A sign-in in Wicket failed in this page
    private boolean failed;
    private final Form<Void> form;
    private SwAlert failedAlert;
    private SwPasswordField passwordField;

    public SwLoginForm(String id) {
        super(id);
        // Eager, so getForm() works before the form is added to a page
        form = newForm();
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(form);
        form.add(newFailedAlert());
        form.add(newUsernameField());
        form.add(newPasswordField());
        form.add(newOptions());
        form.add(newSignInFields());
        SwSubmitButton signIn = newSignInButton();
        form.add(signIn);
        form.add(newPostButton());
        // Enter in a field signs in, also where the form is nested in a page's form
        form.setDefaultButton(signIn);
    }

    private Form<Void> newForm() {
        Form<Void> newForm = new Form<>("form") {
            @Override
            protected void onSubmit() {
                attemptSignIn();
            }

            @Override
            protected void onError() {
                failed = false;
            }

            // Posting to a URL, the Wicket form isn't in use and refuses its listener
            @Override
            public boolean canCallListener() {
                return !isPosting() && super.canCallListener();
            }

            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                if (isPosting()) {
                    tag.put("action", signInAction());
                    tag.put("method", "post");
                }
            }
        };
        newForm.setOutputMarkupId(true);
        return newForm;
    }

    private SwAlert newFailedAlert() {
        failedAlert = new SwAlert("failed", new StringResourceModel("SwLoginForm.failed", this), AlertBehavior.Variant.DESTRUCTIVE) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(isFailed());
            }
        };
        failedAlert.setOutputMarkupPlaceholderTag(true);
        return failedAlert;
    }

    private SwTextField<String> newUsernameField() {
        IModel<String> label = () -> (usernameLabel != null ? usernameLabel : new StringResourceModel("SwLoginForm.username", this)).getObject();
        SwTextField<String> field = new SwTextField<>("username", label, username);
        field.setRequired(true);
        field.addToInput(AttributeModifier.replace("autocomplete", "username"),
                AttributeModifier.replace("autocapitalize", "none"),
                AttributeModifier.replace("spellcheck", "false"),
                new PostedAs(() -> usernameName, true));
        return field;
    }

    private SwPasswordField newPasswordField() {
        passwordField = new SwPasswordField("password", new StringResourceModel("SwLoginForm.password", this), password);
        passwordField.setRequired(true);
        passwordField.addToInput(AttributeModifier.replace("autocomplete", "current-password"),
                new PostedAs(() -> passwordName, true));
        passwordField.setOutputMarkupId(true);
        return passwordField;
    }

    private WebMarkupContainer newOptions() {
        WebMarkupContainer options = new WebMarkupContainer("options") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(showRememberMe || forgotPasswordPage != null);
            }
        };
        SwCheckBox remember = new SwCheckBox("rememberMe", new StringResourceModel("SwLoginForm.rememberMe", this), rememberMe) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(showRememberMe);
            }
        };
        remember.addToInput(new PostedAs(() -> rememberMeName, false));
        options.add(remember);
        options.add(new ForgotPasswordLink("forgot"));
        return options;
    }

    private ListView<Map.Entry<String, String>> newSignInFields() {
        return new ListView<>("signInFields", (IModel<List<Map.Entry<String, String>>>) this::signInFieldList) {
            @Override
            protected void populateItem(ListItem<Map.Entry<String, String>> item) {
                item.add(AttributeModifier.replace("name", item.getModelObject().getKey()));
                item.add(AttributeModifier.replace("value", item.getModelObject().getValue()));
            }
        };
    }

    private SwSubmitButton newSignInButton() {
        SwSubmitButton signIn = new SwSubmitButton("signIn", new StringResourceModel("SwLoginForm.signIn", this)) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(!isPosting());
            }

            // After the form's onSubmit, which signs in: the alert shows the result (a success that stays on the page
            // hides an earlier failure), and after a failure the focus goes back to the emptied password
            @Override
            protected void onAfterSubmit(AjaxRequestTarget target) {
                target.add(failedAlert);
                if (failed) {
                    target.add(passwordField);
                    target.focusComponent(passwordField.getInput());
                }
            }

            @Override
            protected void onError(AjaxRequestTarget target) {
                target.add(failedAlert);
            }
        };
        signIn.setBusyIndicator(true);
        return signIn;
    }

    // Posting to a URL: a plain submit button, so no Ajax submits the form to Wicket
    private WebMarkupContainer newPostButton() {
        WebMarkupContainer post = new WebMarkupContainer("post") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(isPosting());
            }
        };
        post.add(new ButtonBehavior());
        post.add(new Label("label", new StringResourceModel("SwLoginForm.signIn", this)).setRenderBodyOnly(true));
        return post;
    }

    @Override
    protected void onConfigure() {
        super.onConfigure();
        if (!isPosting() && !overridesSignIn()) {
            throw new IllegalStateException("Sign-in form '" + getPageRelativePath() + "' can't sign in: override "
                    + "signIn(...), create it with SwLoginForm.signIn(id, ...), or post to a URL with setSignInUrl(...)");
        }
        // Wicket renders a nested form as a <div>: its plain button would submit the outer form instead
        if (isPosting() && !form.isRootForm()) {
            throw new IllegalStateException("Sign-in form '" + getPageRelativePath() + "' posts to a URL, so it can't "
                    + "be inside form '" + form.getRootForm().getPageRelativePath() + "': move it out of that form");
        }
    }

    private void attemptSignIn() {
        if (signIn(username.getObject(), password.getObject(), Boolean.TRUE.equals(rememberMe.getObject()))) {
            failed = false;
            renewSessionId();
            onSignedIn();
        } else {
            failed = true;
            password.setObject(null);
        }
    }

    /**
     * Gives the session a new id once signed in, so an id planted before can't be used. Not {@code replaceSession()}:
     * it clears the session's metadata, which holds the page {@code continueToOriginalDestination()} goes back to.
     * Without an HTTP session there is no id that could have been planted.
     */
    private void renewSessionId() {
        if (getRequest().getContainerRequest() instanceof HttpServletRequest request && request.getSession(false) != null) {
            getSession().changeSessionId();
        }
    }

    /**
     * Checks the credentials and signs the user in. Override it, or create the form with
     * {@link #signIn(String, SerializableBiFunction)}; not called when the form posts to a URL.
     *
     * @return whether they were right
     */
    protected boolean signIn(String username, String password, boolean rememberMe) {
        throw new IllegalStateException("Override signIn(...) of " + getPageRelativePath());
    }

    /**
     * Called after a successful sign-in in Wicket, over Ajax or not. By default continues to the page the user was
     * sent here from, or else the application's home page.
     */
    protected void onSignedIn() {
        continueToOriginalDestination();
        setResponsePage(getApplication().getHomePage());
    }

    private boolean overridesSignIn() {
        for (Class<?> type = getClass(); type != SwLoginForm.class; type = type.getSuperclass()) {
            try {
                type.getDeclaredMethod("signIn", String.class, String.class, boolean.class);
                return true;
            } catch (NoSuchMethodException notHere) {
                // Look further up
            }
        }
        return false;
    }

    private boolean isPosting() {
        return signInUrl != null;
    }

    private boolean isFailed() {
        return failed || (failedModel != null && Boolean.TRUE.equals(failedModel.getObject()));
    }

    private String signInAction() {
        String url = signInUrl.getObject();
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("The sign-in URL of " + getPageRelativePath() + " is empty");
        }
        // "/login" is relative to the servlet context, so it works under any context path
        return url.startsWith("/") && !url.startsWith("//") ? getRequest().getContextPath() + url : url;
    }

    private List<Map.Entry<String, String>> signInFieldList() {
        Map<String, String> fields = isPosting() && signInFields != null ? signInFields.getObject() : null;
        if (fields == null) return List.of();
        List<Map.Entry<String, String>> list = new ArrayList<>();
        fields.forEach((field, value) -> {
            if (field == null || field.isBlank()) {
                throw new IllegalStateException("A sign-in field of " + getPageRelativePath() + " has no name");
            }
            if (value != null) list.add(Map.entry(field, value));
        });
        return list;
    }

    /** Shows a "Remember me" checkbox; its value is passed to {@link #signIn}, or posted as {@code remember-me}. */
    public SwLoginForm setRememberMe(boolean shown) {
        showRememberMe = shown;
        return this;
    }

    /** Shows a "Forgot your password?" link to the given page. */
    public SwLoginForm setForgotPasswordLink(Class<? extends Page> page) {
        forgotPasswordPage = page;
        return this;
    }

    /** The username's label instead of "Username", e.g. "Email". */
    public SwLoginForm setUsernameLabel(String label) {
        return setUsernameLabel(Model.of(label));
    }

    public SwLoginForm setUsernameLabel(IModel<String> label) {
        usernameLabel = wrap(label);
        return this;
    }

    /**
     * Posts the form natively to this URL instead of signing in in Wicket, e.g. {@code "/login"} for Spring Security's
     * form login. A path starting with {@code /} is relative to the servlet context. {@code null} signs in in Wicket.
     * The form then can't be inside another form: a nested form is no {@code <form>} in HTML, so rendering fails.
     */
    public SwLoginForm setSignInUrl(String url) {
        return setSignInUrl(url != null ? Model.of(url) : null);
    }

    public SwLoginForm setSignInUrl(IModel<String> url) {
        signInUrl = url != null ? OncePerRequestModel.of(url) : null;
        return this;
    }

    /**
     * Hidden fields posted with the form to its {@linkplain #setSignInUrl sign-in URL}, e.g. Spring Security's CSRF
     * token: {@code () -> Map.of(token.getParameterName(), token.getToken())}. Read once per request.
     */
    public SwLoginForm setSignInFields(IModel<Map<String, String>> fields) {
        signInFields = fields != null ? OncePerRequestModel.of(fields) : null;
        return this;
    }

    /**
     * The fields' names when the form posts to a URL. Spring Security's form login by default reads
     * {@code username}, {@code password} and {@code remember-me}, which are the defaults here.
     */
    public SwLoginForm setFieldNames(String username, String password, String rememberMe) {
        usernameName = Args.notEmpty(username, "username");
        passwordName = Args.notEmpty(password, "password");
        rememberMeName = Args.notEmpty(rememberMe, "rememberMe");
        return this;
    }

    /**
     * Whether to show the failure message, e.g. after a sign-in posted to a URL came back with an error. A sign-in in
     * Wicket shows it by itself.
     */
    public SwLoginForm setFailed(boolean failed) {
        return setFailed(Model.of(failed));
    }

    public SwLoginForm setFailed(IModel<Boolean> failed) {
        failedModel = failed;
        return this;
    }

    /** The form, e.g. to add fields of your own. */
    public Form<Void> getForm() {
        return form;
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        Shadwick.renderResources(response);
    }

    @Override
    protected void onDetach() {
        super.onDetach();
        if (usernameLabel != null) usernameLabel.detach();
        if (signInUrl != null) signInUrl.detach();
        if (signInFields != null) signInFields.detach();
        if (failedModel != null) failedModel.detach();
    }

    /**
     * A sign-in form without a subclass: {@code signIn} checks the username and password and returns whether they were
     * right, e.g. {@code SwLoginForm.signIn("login", (user, password) -> AuthenticatedWebSession.get().signIn(user, password))}.
     */
    public static SwLoginForm signIn(String id, SerializableBiFunction<String, String, Boolean> signIn) {
        Objects.requireNonNull(signIn);
        return new SwLoginForm(id) {
            @Override
            protected boolean signIn(String username, String password, boolean rememberMe) {
                return Boolean.TRUE.equals(signIn.apply(username, password));
            }
        };
    }

    /** The link to the "forgot your password?" page, when there is one. */
    private final class ForgotPasswordLink extends WebMarkupContainer {
        ForgotPasswordLink(String id) {
            super(id);
            add(new ButtonBehavior().setVariant(ButtonBehavior.Variant.LINK).setSize(ButtonBehavior.Size.SMALL));
            add(new Label("label", new StringResourceModel("SwLoginForm.forgotPassword", SwLoginForm.this)).setRenderBodyOnly(true));
        }

        @Override
        protected void onConfigure() {
            super.onConfigure();
            setVisible(forgotPasswordPage != null);
        }

        @Override
        protected void onComponentTag(ComponentTag tag) {
            super.onComponentTag(tag);
            tag.put("href", urlFor(forgotPasswordPage, null));
        }
    }

    /** Posting to a URL: the input's plain name, and native {@code required} where Wicket would have checked it. */
    private final class PostedAs extends Behavior {
        private final IModel<String> name;
        private final boolean required;

        PostedAs(IModel<String> name, boolean required) {
            this.name = name;
            this.required = required;
        }

        @Override
        public void onComponentTag(Component component, ComponentTag tag) {
            if (!isPosting()) return;
            tag.put("name", name.getObject());
            if (required) tag.put("required", "required");
        }
    }
}

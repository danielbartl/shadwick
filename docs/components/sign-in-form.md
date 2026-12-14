# Sign-in form

> **New in 0.3.0.** `SwLoginForm` isn't in 0.2.0.

A username, a password, an optional "Remember me" checkbox and "Forgot your password?" link, and a Sign in button.
`SwLoginForm` follows Wicket Oat's `OatLoginForm`, and signs in one of two ways: in Wicket, or by posting to a URL such
as Spring Security's form login.

```html
<div wicket:id="login"></div>
```

## Signing in with Wicket

Check the credentials in `signIn`, for example with wicket-auth-roles:

```java
add(SwLoginForm.signIn("login", (username, password) -> AuthenticatedWebSession.get().signIn(username, password))
        .setRememberMe(true)
        .setForgotPasswordLink(ResetPasswordPage.class));
```

Or subclass it, to get the "Remember me" value too:

```java
add(new SwLoginForm("login") {
    @Override
    protected boolean signIn(String username, String password, boolean rememberMe) {
        return accounts.signIn(username, password, rememberMe);
    }
});
```

- **After a successful sign-in** the session gets a new id, against session fixation, and `onSignedIn()` continues to
  the page the visitor was going to (`RestartResponseAtInterceptPageException`), or else the home page. Override it to
  go elsewhere.
- **A failed sign-in** shows "Wrong username or password." as an alert, without telling which of the two was wrong,
  empties the password and puts the focus back in it. Empty fields aren't tried: each shows its own error.
- **Without JavaScript** the form posts natively and the page renders again with the result. With it, it signs in over
  Ajax and the button shows that it's busy.

## Posting to a URL (Spring Security)

`setSignInUrl(...)` makes the form a plain `POST` to that URL, with plain field names and hidden fields of your own,
such as the CSRF token. Wicket then doesn't sign in at all; the URL does. With Spring Security's form login:

```java
public SignInPage(PageParameters parameters) {
    super(parameters);
    add(new SwLoginForm("login")
            .setSignInUrl("/login")
            .setSignInFields(SignInPage::csrfFields)
            .setUsernameLabel("Email")
            .setRememberMe(true)
            .setFailed(!parameters.get("error").isNull()));
}

// Spring Security's token for this request, posted as a hidden field
private static Map<String, String> csrfFields() {
    HttpServletRequest request = (HttpServletRequest) RequestCycle.get().getRequest().getContainerRequest();
    CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    return token == null ? Map.of() : Map.of(token.getParameterName(), token.getToken());
}
```

```java
http.formLogin(login -> login.loginPage("/sign-in").loginProcessingUrl("/login").permitAll())
    .rememberMe(Customizer.withDefaults());
```

- **The URL.** A path starting with `/` is relative to the servlet context, so it works under any context path.
  The form must not be inside another form: HTML has no nested forms, so it fails fast with a message saying so.
- **Field names.** The inputs are named `username`, `password` and `remember-me`, Spring Security's defaults (the
  checkbox sends `on`). `setFieldNames(username, password, rememberMe)` renames them for another endpoint.
- **The failure.** The URL decides, so the page shows it: Spring Security redirects a failed sign-in to
  `/sign-in?error`, and `setFailed(...)` shows the same alert as in Wicket.
- **No JavaScript needed:** the button is a plain submit button, and the browser checks that both fields are filled
  (`required`). The Wicket form's own listener refuses requests in this mode.

## Options

| Method | What it does |
|---|---|
| `setRememberMe(true)` | Shows "Remember me"; its value goes to `signIn`, or is posted as `remember-me`. |
| `setForgotPasswordLink(page)` | Shows "Forgot your password?" as a link to that page, at the end of the row. |
| `setUsernameLabel(...)` | Names the username, for example "Email". |
| `getForm()` | The Wicket form, for example to add a field of your own in a subclass's markup. |

The fields carry `autocomplete` hints (`username`, `current-password`), so browsers and password managers fill them in;
the username isn't capitalised or spell-checked. The texts are the `SwLoginForm.*` resources in Shadwick's nine
languages; word them in your application's properties, for example
`SwLoginForm.failed=Invalid email or password.` in `MyApplication.properties` (see
[Wording Shadwick's texts](../guides/internationalization.md#wording-shadwicks-texts)).

For a whole sign-in page, a card in the middle of a page without the application's layout, see the
[sign-in page recipe](../layouts/sign-in.md).

## Coming from Wicket Oat

`OatLoginForm` becomes `SwLoginForm` with the same `signIn(username, password, rememberMe)`, `setRememberMe`,
`setForgotPasswordLink` and `getForm()`; `Oat.Components.loginForm(id, ...)` becomes `SwLoginForm.signIn(id, ...)`.
`onSignedIn(AjaxRequestTarget)` becomes `onSignedIn()`, since a Shadwick form also signs in without JavaScript.
The texts are `SwLoginForm.*` instead of `OatLoginForm.*`.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-login-form` |  |  |
| `sw-login-form-options` |  |  |
<!-- /styling-hooks -->

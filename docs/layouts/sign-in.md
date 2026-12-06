# Sign-in page

A public page with the sign-in form in a card in the middle, without the application's layout.

> **New in 0.3.0, not yet released.** The recipe uses `SwLoginForm`, which isn't in 0.2.0.

The page a visitor sees before signing in: no sidebar or header of the application, which would offer pages they can't
open yet, only a [sign-in form](../components/sign-in-form.md) in a [card](../components/cards.md). The page follows the
visitor's light or dark mode as `SwModeToggle` stored it, and the skin and theme of the application.

[Open it live](https://shadwick-production.up.railway.app/recipes/sign-in) · runs in the examples application, in every skin.

## The page

A `WebPage` of its own with its own `<html>`: the mode needs the `<html>` element, so it is a container with
`ModeBehavior`, as in the [error pages](../components/error-pages.md). Any email with the password "lantern" signs in;
an application checks the credentials in `signIn`, or posts the form to Spring Security
([Posting to a URL](../components/sign-in-form.md#posting-to-a-url-spring-security)).

<!-- snippet: shadwick-examples/src/main/java/dev/jbaby/shadwick/examples/SignInPage.java -->
```java
package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.behaviors.ModeBehavior;
import dev.jbaby.shadwick.components.SwLoginForm;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.CssResourceReference;

/**
 * Layout recipe "Sign-in page": a public page without the application's layout, the sign-in form in a card in the
 * middle. Any email with the password "lantern" signs in, and goes on to the page the visitor wanted, or home.
 */
public class SignInPage extends WebPage {

    static final CssResourceReference CSS = new CssResourceReference(SignInPage.class, "SignInPage.css");

    public SignInPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        TransparentWebMarkupContainer html = new TransparentWebMarkupContainer("html");
        html.add(AttributeModifier.replace("lang", (IModel<String>) () -> getLocale().toLanguageTag()));
        html.add(new ModeBehavior());
        add(html);
        add(SwLoginForm.signIn("login", (email, password) -> "lantern".equals(password))
                .setUsernameLabel("Email")
                .setRememberMe(true)
                .setForgotPasswordLink(ResetPasswordPage.class));
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(CssHeaderItem.forReference(CSS));
    }
}
```

<!-- snippet: shadwick-examples/src/main/resources/dev/jbaby/shadwick/examples/SignInPage.html -->
```html
<!DOCTYPE html>
<html xmlns:wicket="http://wicket.apache.org" wicket:id="html">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Sign in · Lantern</title>
</head>
<body>
<main class="app-sign-in">
  <div class="sw-card app-sign-in-card">
    <div class="sw-card-header">
      <h1 class="sw-card-title">Sign in to Lantern</h1>
      <p class="sw-card-description">Use your work email. In this example, any email with the password “lantern” works.</p>
    </div>
    <div class="sw-card-content"><div wicket:id="login"></div></div>
  </div>
  <p class="app-sign-in-note">A layout recipe:
    <a href="https://danielbartl.github.io/shadwick/docs/layouts/sign-in/">read its code in the Shadwick docs</a>.</p>
</main>
</body>
</html>
```

## The CSS

The application's own CSS around the form: Shadwick styles the card and the form, not the page between them.

<!-- snippet: shadwick-examples/src/main/resources/dev/jbaby/shadwick/examples/SignInPage.css -->
```css
/* The application's own CSS around the form: the card in the middle of an otherwise empty page. */
.app-sign-in {
  box-sizing: border-box;
  display: grid;
  min-height: 100svh;
  align-content: center;
  justify-items: center;
  gap: 1rem;
  padding: 1.5rem;
}

.app-sign-in-card {
  width: min(100%, 24rem);
}

.app-sign-in-note {
  margin: 0;
  color: var(--muted-foreground);
  font-size: 0.875rem;
  text-align: center;
}

.app-sign-in-note a {
  color: inherit;
  text-underline-offset: 4px;
}
```

## Variations

- **Signing in where the visitor was going:** send visitors who aren't signed in here with
  `throw new RestartResponseAtInterceptPageException(SignInPage.class)` (or let wicket-auth-roles do it); after
  signing in, the form continues to that page.
- **Your brand above the card:** put the logo and name in the `<main>`, above the card; `.app-sign-in` is a grid, so
  give it `align-content: center` and a gap.
- **Spring Security:** mount the page at the `loginPage(...)` path and post to the `loginProcessingUrl(...)`, with the
  CSRF token as a sign-in field.

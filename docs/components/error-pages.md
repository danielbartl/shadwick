# Error pages

> **New in 0.3.0.** Error pages aren't in 0.2.0.

When something goes wrong, a visitor sees a page in your application's skin, theme, light or dark mode and language,
not Wicket's plain one. Each page shows an icon, a title, a short explanation and a link to the home page, and sends
the right HTTP status.

| Page | When | Status |
|---|---|---|
| `SwAccessDeniedPage` | The visitor may not open a page or use a component (an authorization strategy says no). | 403 |
| `SwPageExpiredPage` | A page is no longer in the session, e.g. after a long pause or a restart. | 410 |
| `SwInternalErrorPage` | An unexpected error, in deployment. | 500 |
| `SwNotFoundPage` | An address that leads nowhere, through the servlet container's 404 mapping (below). | 404 |

## Installing

`Shadwick.install(this)` in `Application.init()` puts the first three in place of Wicket's `AccessDeniedPage`,
`PageExpiredErrorPage` and `InternalErrorPage`. It does that once `init()` has ended, and only where Wicket's own page
is still set, so error pages you set yourself, before or after `install`, stay:

```java
Shadwick.install(this);
getApplicationSettings().setAccessDeniedPage(SignInPage.class);   // yours stays
```

`Shadwick.install(this).setErrorPages(false)` keeps Wicket's pages.

- **Development mode:** Wicket shows its page with the exception and stack trace instead of the internal error page,
  as `getExceptionSettings().setUnexpectedExceptionDisplay(...)` says. In deployment, visitors see
  `SwInternalErrorPage`, without any detail of the error. Log errors with your own `IRequestCycleListener`.
- **Mode:** light or dark as the visitor chose with `SwModeToggle` (kept in the browser), otherwise the system's. An
  application that keeps the mode on the server, as a session setting, writes its own error pages.
- **Layout:** the pages don't use your application's layout, so they still render when that layout is what fails.
  The empty state sits in the middle of an otherwise empty page; it is excluded from search engines (`noindex`).
- **Texts:** the `SwErrorPage.*` resources in Shadwick's nine languages, for example
  `SwErrorPage.accessDenied.title` and `.description`, and `SwErrorPage.home` for the link. Word them in your
  application's properties, for example `SwErrorPage.notFound.title=404 - Page Not Found` in
  `MyApplication.properties` (see [Wording Shadwick's texts](../guides/internationalization.md#wording-shadwicks-texts)).
  *Changed in 0.4.0, not yet released:* in 0.3.0 this had no effect.

## Page not found

Wicket doesn't answer an address that no page or resource is mounted at: the request passes on, and the servlet
container answers 404. Map that to `SwNotFoundPage`: mount the page, map the container's 404 to its path, and let
Wicket's filter answer error dispatches too.

With Spring Boot:

```java
// In Application.init()
mountPage("/not-found", SwNotFoundPage.class);
```

```java
@Bean
FilterRegistrationBean<WicketFilter> wicketFilter(WebApplication wicketApp) {
    WicketFilter filter = new WicketFilter(wicketApp);
    filter.setFilterPath("/");
    FilterRegistrationBean<WicketFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ERROR);
    return registration;
}

@Bean
ErrorPageRegistrar notFoundPage() {
    return registry -> registry.addErrorPages(new ErrorPage(HttpStatus.NOT_FOUND, "/not-found"));
}
```

With `web.xml`:

```xml
<filter-mapping>
  <filter-name>wicket</filter-name>
  <url-pattern>/*</url-pattern>
  <dispatcher>REQUEST</dispatcher>
  <dispatcher>ERROR</dispatcher>
</filter-mapping>
<error-page>
  <error-code>404</error-code>
  <location>/not-found</location>
</error-page>
```

A page can send a 404 itself, for example for a ticket id that doesn't exist:
`throw new AbortWithHttpErrorCodeException(404)`. The container then shows the same page.

## Your own error page

`SwErrorPage` is the base of all four. Subclass it for another error; give the status, an icon and the texts:

```java
public class TooManyRequestsPage extends SwErrorPage {
    public TooManyRequestsPage() {
        super(429, "timer", new ResourceModel("tooManyRequests.title"), new ResourceModel("tooManyRequests.text"));
    }
}
```

For an error page inside your application's shell, write an ordinary page in your layout with an
[empty state](empty-state.md), and send the status from `setHeaders`:

```java
public class NoAccessPage extends MyLayoutPage {
    public NoAccessPage() {
        add(new SwEmptyState("state", "No access", "Ask an administrator for the Billing role.")
                .setIcon("lock").setHeadingLevel(1));
    }

    @Override
    protected void setHeaders(WebResponse response) {
        super.setHeaders(response);
        response.setStatus(403);
    }

    @Override
    public boolean isErrorPage() {
        return true;
    }
}
```

The **Error pages** showcase (`/error-pages`) reaches each page the way an application does: an action the visitor may
not take, an expired page, an address that leads nowhere, and a preview of the internal error page.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-error-page` |  |  |
<!-- /styling-hooks -->

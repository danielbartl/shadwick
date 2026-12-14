# Spring Boot

A working setup for a Wicket application with Shadwick in Spring Boot: the Wicket filter, Spring beans in pages, error
pages, Spring Security and DevTools. Shadwick itself has no Spring dependency; everything here is the application's.

> **New in 0.4.0, not yet released.** This guide is new; the setup works with Shadwick 0.3.0 as well.

## Dependencies

Next to Spring Boot's web starter and Shadwick:

```xml
<dependency>
    <groupId>org.apache.wicket</groupId>
    <artifactId>wicket-spring</artifactId>
    <version>11.0.0</version> <!-- the same version as wicket-core -->
</dependency>
<dependency>
    <!-- @SpringBean proxies of classes without a default constructor -->
    <groupId>org.objenesis</groupId>
    <artifactId>objenesis</artifactId>
    <version>3.6</version> <!-- the version Wicket 11.0.0 is built with -->
    <scope>runtime</scope>
</dependency>
```

Spring Boot doesn't manage Objenesis's version. Wicket's injector needs it to proxy a bean whose class has no default
constructor, which is every bean with constructor injection. Wicket declares it as an optional dependency, and in tests
Mockito usually brings it, so without it an application fails only outside its tests, when the first page with such
a `@SpringBean` is created.

## The filter

Wicket runs as a servlet filter. Register it with a `FilterRegistrationBean`:

```java
@Configuration
class WicketConfig {

    @Bean
    FilterRegistrationBean<WicketFilter> wicketFilter(ApplicationContext context) {
        WicketFilter filter = new WicketFilter(new MyApplication(context));
        filter.setFilterPath("/");
        FilterRegistrationBean<WicketFilter> registration = new FilterRegistrationBean<>(filter);
        // Wicket names its application after the filter and refuses a second one of the same name: tests that run
        // two Spring contexts side by side need a name per context
        registration.setName("wicket-" + Integer.toHexString(System.identityHashCode(context)));
        // ERROR: the container's error pages are Wicket pages too (see Error pages)
        registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ERROR);
        return registration;
    }
}
```

Requests Wicket doesn't answer, such as static files under `/css` or a Spring MVC controller, pass on to Spring MVC, so
both can live side by side during a migration. To give Wicket only some paths, add them with
`registration.addUrlPatterns("/tickets/*", "/admin/*")` and keep
`registration.addInitParameter(WicketFilter.FILTER_MAPPING_PARAM, "/*")`, so that Wicket sees the whole path and its
mounts stay absolute.

## The application

```java
public class MyApplication extends WebApplication {
    private final ApplicationContext context;

    public MyApplication(ApplicationContext context) {
        this.context = context;
    }

    @Override
    public Class<? extends Page> getHomePage() {
        return HomePage.class;
    }

    @Override
    protected void init() {
        super.init();
        // @SpringBean fields in pages and components
        getComponentInstantiationListeners().add(new SpringComponentInjector(this, context));
        // Wicket's own check against cross-site requests (Fetch Metadata), which Wicket 11 doesn't install itself
        getRequestCycleListeners().add(new ResourceIsolationRequestCycleListener());
        getMarkupSettings().setStripWicketTags(true);
        Shadwick.install(this).setSkin(Skin.VEGA);

        mountPage("/login", SignInPage.class);
        mountPage("/errors/403", SwAccessDeniedPage.class);
        mountPage("/errors/404", SwNotFoundPage.class);
        mountPage("/errors/500", SwInternalErrorPage.class);
    }
}
```

A page gets beans with `@SpringBean private TicketService tickets;`: Wicket injects a serializable proxy, so the page
can be stored with the session.

## Error pages

Map the container's errors to Shadwick's [error pages](../components/error-pages.md), which the filter answers through
its `ERROR` dispatch:

```java
@Bean
ErrorPageRegistrar errorPages() {
    return registry -> registry.addErrorPages(
            new ErrorPage(HttpStatus.FORBIDDEN, "/errors/403"),
            new ErrorPage(HttpStatus.NOT_FOUND, "/errors/404"),
            new ErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, "/errors/500"));
}
```

Then a refusal by Spring Security, an address nothing answers and a failure in a Spring MVC controller show the same
pages as Wicket's own errors. Word their texts in your application's properties
([Wording Shadwick's texts](internationalization.md#wording-shadwicks-texts)).

## Spring Security

```java
@Bean
SecurityFilterChain security(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(requests -> requests
            // Wicket's packaged CSS, scripts and icons: the sign-in and error pages need them before signing in
            .requestMatchers("/login", "/errors/**", "/wicket/resource/**").permitAll()
            .anyRequest().authenticated());
    // Wicket's forms and Ajax requests carry no Spring CSRF token; Wicket's ResourceIsolationRequestCycleListener
    // refuses cross-site requests to them instead. Spring's own endpoints, /login and /logout, keep Spring's token.
    http.csrf(csrf -> csrf.ignoringRequestMatchers(
            PathPatternRequestMatcher.pathPattern("/tickets/**"),
            PathPatternRequestMatcher.pathPattern("/admin/**")));
    http.formLogin(login -> login.loginPage("/login").permitAll());
    http.logout(logout -> logout.logoutSuccessUrl("/login?logout"));
    return http.build();
}
```

List the paths of your Wicket pages in the CSRF exemption, not everything: a Spring MVC endpoint keeps Spring's
protection. Spring Security also runs before the Wicket filter, so its URL rules apply to Wicket pages as to any other
request.

- **Sign-in.** [`SwLoginForm`](../components/sign-in-form.md#posting-to-a-url-spring-security) posts natively to
  Spring Security's login with `setSignInUrl("/login")`, `setSignInFields(...)` for the CSRF token and `setFailed(...)` for `?error`.
- **Sign-out.** [`SwUserMenu`](../components/user-menu.md#signing-out-elsewhere) posts to `/logout` with
  `setSignOutUrl("/logout")` and `setSignOutFields(...)` for the token.
- **Error pages.** Keep `/errors/**` public, so a visitor who isn't signed in sees them too.

Both guides show the field model that reads Spring's `CsrfToken` from the request.

## DevTools

DevTools restarts the application quickly by loading your classes in a restart class loader and the jars in a base
class loader. For Wicket that split breaks pages restored from the page store, for example after the browser's Back
button or a click on a page that is no longer the newest: Wicket deserializes the page with its own (base) class
loader, the page's `@SpringBean` proxy is made for the restart class loader's types, and the request fails with

```
java.lang.ClassCastException: cannot assign instance of jdk.proxy3.$Proxy69 to field HomePage.policy of type AccessPolicy
```

Tests don't show it: `WicketTester` keeps pages in memory, and tests run without DevTools. The fix is to load Wicket
with your classes, in the restart class loader. Create `src/main/resources/META-INF/spring-devtools.properties`:

```properties
restart.include.wicket=/wicket-[\\w.-]+\\.jar
restart.include.shadwick=/shadwick-[\\w.-]+\\.jar
```

Each entry is a pattern for jar file names. Every jar whose classes use Wicket's must load there too: one left in the
base class loader stops the application at start with a `LinkageError` ("loader constraint violation"). That is why
Shadwick has an entry of its own beside Wicket's. Jars named `wicket-…`, such as Wicket's own and `wicket-spring`, are
covered by the first line; add one for every other library built on Wicket, for example
`restart.include.wicketstuff=/wicketstuff-[\\w.-]+\\.jar`, and for your own jars that hold pages or components.

DevTools reads this file from every jar on the class path, so a starter that brings Wicket and Shadwick into an
application can ship it instead, with entries for the jars it adds. A restart after a code change works as before;
it reloads Wicket as well, which takes a moment longer. Without DevTools, as in a packaged application, the file has
no effect.

## Tests

`WicketTester` needs no Spring context. A test that starts the whole application with `@SpringBootTest` gets its
own filter, and with it its own Wicket application, per Spring context: the filter name above keeps two cached
contexts from colliding.

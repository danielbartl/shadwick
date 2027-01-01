# Internationalization

Built-in messages ship in **English, German, Spanish, French, Italian, Japanese, Dutch, Portuguese and Croatian**
(`en`, `de`, `es`, `fr`, `it`, `ja`, `nl`, `pt`, `hr`). They cover dialog actions, accessible names, menus, upload
feedback, calendar/date-picker controls, combobox searches, data-table pagination and library validation.
Wicket resolves them using the component/session locale, with language fallback for regional locales such as
`de-AT`, `pt-BR` or `hr-HR`, then English for unsupported languages. No extra setup or dependency is needed:

```java
Session.get().setLocale(Locale.GERMANY); // de-DE
// Croatian, with Croatia’s date/number conventions:
// Session.get().setLocale(Locale.forLanguageTag("hr-HR"));
```

Set the document's language too. `SwAppLayout` does this automatically; for your own page markup:

```java
html.add(AttributeModifier.replace("lang", (IModel<String>) () -> getLocale().toLanguageTag()));
```

Calendar month/day names, week rules, formatted dates, chart numbers and pagination numbers follow the locale.
Use a regional locale such as `de-DE` for country-specific week rules and date/number conventions.
An explicit `setCalendarLocale(...)` controls date presentation while messages continue to follow the component
locale. Native date/time values keep their ISO submission format. A native input's browser chrome follows the
browser/OS language. Ajax replacements resolve messages again when rendered.

Your field labels, option text, column headings, row actions, titles and notification bodies remain application
content. Translate them with Wicket models/resources as usual. Explicit labels and placeholders take precedence
over library defaults, including intentionally empty combobox placeholders.

Every setter that takes an `IModel<String>` takes a `ResourceModel`. It finds the text for the component that shows
it, so the text can be in the properties of your page, its base page or the application:

```java
MenuItem.of(new ResourceModel("orders"), OrdersPage.class)
```

### Wording Shadwick's texts

> **Changed in 0.4.0.** In 0.3.0 the application's own properties lost to Shadwick's, so an
> application had to put a `ClassStringResourceLoader` first itself. That is no longer needed.

Word any of Shadwick's texts in your application's properties, next to your application class, with the same keys:

```properties
# MyApplication.properties
SwLoginForm.failed=Invalid email or password.
SwErrorPage.notFound.title=404 - Page Not Found
```

and in `MyApplication_de.utf8.properties` and so on for other languages. A text worded in the base file applies in
every language you don't word it in, even where Shadwick has a translation: an application in several languages words
the text in each of them. Your page's (or base page's) properties come first, then the application's, then Shadwick's:

```properties
# MyPage_de.utf8.properties: only on this page
SwDialog.cancel=Verwerfen
```

`Shadwick.install(this).setTexts(ShadwickTexts.class)` reads the texts from another class's properties instead
(`ShadwickTexts.properties` next to it); `setTexts(null)` turns this off, so that Wicket's usual order applies, where a
component's own properties come before the application's. Only Shadwick's keys are read this way: for every other key
Wicket's order stays as it is.

A new language can use the same keys in a page, base page or the application's properties. Keep
`${label}`/`${format}` validation variables and `{0}`/`{1}` message arguments intact. The shipped UTF-8 bundles under `dev/jbaby/shadwick` document the available keys.

Context-aware toast helpers (`Sw.toast(target, ...)` or `ToastBehavior.script(component, ...)`) translate controls;
the pure script builder without a component uses English defaults. Direct JavaScript callers supply their own
`dismissLabel` and `regionLabel` options.

The runnable showcase has a language picker on every standard example page and a dedicated
`/internationalization` page. Open `/internationalization?lang=ja` or `/calendar?lang=de-AT`; language selection
persists in that Wicket session. The picker works without JavaScript. The showcase's example prose and the static
marketing site are English.

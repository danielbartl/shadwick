# Theming

Shadwick uses shadcn/ui's CSS variables (`--background`, `--primary`, `--radius`, …), so any shadcn theme, from the
[theme generator](https://ui.shadcn.com/themes) or [tweakcn](https://tweakcn.com), drops in unchanged: redefine the
variables in your own stylesheet, or register it as a [theme](#themes) so Shadwick loads it on every page. Dark mode
is `class="dark"` on `<html>`.

Shadwick keeps three things apart:

- the **skin** sets the shapes: radius, spacing, type sizes, focus rings ([skins](skins.md));
- the **theme** sets the colours, the font and the radius base through shadcn's tokens;
- the **mode** is light, dark or the system's choice, which each visitor picks.

Every combination works.

## Light, Dark and System mode

> **Changed in 0.3.0, not yet released.** Light and dark are now the *mode*, so that *theme* can mean a colour theme
> as in Wicket Oat and Shadleaf. In 0.2.0 the same API was named after themes: `ThemeBehavior`, `ThemeMode`,
> `SwThemeToggle`, `Sw.Behaviors.theme()`, `setDefaultThemeMode`, `setThemeStorageKey`, the `ShadwickTheme` script
> object and the `sw-theme-change` event.

Add `ModeBehavior` to the page's `<html>` container in your base page, then place `SwModeToggle` wherever a visitor
can choose an appearance. The default menu offers Light, Dark and System; the optional button switches light/dark.
The browser owns the preference, so switching needs no Ajax request or Wicket session:

```java
// Application startup: defaults are SYSTEM and "shadwick-mode".
Shadwick.install(this).setDefaultMode(Mode.SYSTEM).setModeStorageKey("my-app-mode");

// Base page, with <html wicket:id="html"> in its markup.
TransparentWebMarkupContainer html = new TransparentWebMarkupContainer("html");
html.add(Sw.Behaviors.mode());
add(html);
add(new SwModeToggle("appearance")); // <div wicket:id="appearance"></div>
add(new SwModeToggle("darkMode").setPresentation(SwModeToggle.Presentation.BUTTON));
```

The root behavior loads an external, parser-blocking priority script before the styles and body, applying the saved
or system preference before first paint. Keep it on every page that should follow the preference. A toggle alone
can initialize the document interactively, but does not provide the early root configuration. No inline scripts,
event handlers or style attributes are added, and Wicket's strict CSP stays unchanged.

> **New in 0.3.0, not yet released.** `SwModeToggle.setSize` isn't in 0.2.0; there the control is always `ICON`.

`Mode.LIGHT`, `DARK` and `SYSTEM` describe appearance independently of the skin and the theme. The default menu uses the existing native popover menu, with arrow keys, Home/End, typeahead, Escape and
focus return. Its selected item has `aria-checked`; the simple button uses `aria-pressed` for resolved dark mode.
All controls for the root stay synchronized, including after Ajax replacement. Use `setLabel(String/IModel)`,
`setVariant`, `setSize`, `setSide` and `setAlign` to customize a control; `getTrigger()` and `getMenu()` expose its parts.
`setSize` takes one of the square icon sizes (`ButtonBehavior.Size.ICON_EXTRA_SMALL`, `ICON_SMALL`, `ICON` by default,
`ICON_LARGE`); other sizes are refused, as the control holds only an icon. The
default labels are resources `SwModeToggle.label`, `.darkMode`, `.light`, `.dark` and `.system`.

The storage key contains `light`, `dark` or explicitly `system`; a missing or invalid value uses the configured
fallback. Storing System explicitly lets it override an application's Light/Dark fallback. System follows operating
system changes; explicit choices stay fixed. Changes synchronize across tabs with the same origin/key and are
restored on reload, full navigation and browser history restoration. If storage is blocked, the current page still
follows the visitor's choice. Printing temporarily resolves to light without changing the preference. With JavaScript
disabled, controls hide and the server fallback remains usable (System renders light).

`ModeBehavior.setDefaultMode` and `.setStorageKey` override application defaults for one root. A preview on a light
host can use its own container with `setRememberChoice(false)` and a toggle's `setTarget(container)`; this keeps the
preview independent and stores nothing. The landing studio uses this setup and mirrors its state onto overlays and
notifications. The enclosing landing page keeps its own appearance.

For application scripts, `ShadwickMode.getMode()`, `.isDark()`, `.setMode('system')` and `.refresh()` work on the
document root; an optional final argument selects a root element or its ID. A bubbling `sw-mode-change` event on the
root carries `{mode, dark, rootId}`. These browser preferences are not stored on the server. The **Light & dark mode** showcase (`/mode`) demonstrates persistence, synchronized controls, Ajax refresh and navigation;
other showcase pages keep their URL-based light/dark reference views.

## Themes

> **New in 0.3.0, not yet released.** Themes aren't in 0.2.0.

A theme is a stylesheet that Shadwick adds right after the skin's, on every page. It sets shadcn's tokens, and can
add its own rules for the components:

```css
:root {
  --primary: oklch(0.45 0.12 150);
  --primary-foreground: oklch(0.98 0.01 150);
  --ring: oklch(0.65 0.1 150);
  --radius: 0.75rem;
}
.dark {
  --primary: oklch(0.75 0.14 150);
  --primary-foreground: oklch(0.2 0.03 150);
  --ring: oklch(0.55 0.1 150);
}
```

Register it at startup. A `Theme` has a name (lowercase letters, digits and dashes), a label for a switcher and its
stylesheet: a CSS file next to a class, as here, or a `UrlResourceReference` to one your application serves:

```java
public static final Theme FERN = new Theme("fern", "Fern", new CssResourceReference(App.class, "themes/fern.css"));

Shadwick.install(this).setDefaultTheme(FERN);
```

Shadwick's tokens sit in a cascade layer, so the theme's unlayered rules win without `!important`, in the standalone
and the embedded bundle alike. Set a value in `.dark` for every token you change in `:root`, or dark mode keeps your
light colour. The stylesheet is an ordinary `<link>` with Wicket's nonce, so the strict CSP stays as it is; fonts from
another host need that host in the policy, or serve the font files yourself next to the stylesheet.

### Restyling components

Tokens change every component at once. To change one component, a theme selects its styling hooks: the `sw-` classes
of its parts and the `data-*` and `aria-*` attributes for its props and states. Each component guide lists them in a
"Styling hooks" section, generated from Shadwick's own CSS; [buttons](../components/buttons.md#styling-hooks) is an
example.

```css
.sw-button[data-variant='outline'] {
  border-width: 2px;
}
.sw-badge[data-variant='success'] {
  text-transform: uppercase;
}
.sw-card-header[data-border] {
  background: var(--muted);
}
```

Props come from the component's options in Java (`ButtonBehavior.Variant.OUTLINE` writes `data-variant="outline"`);
states change while the page is used (`aria-expanded`, `aria-invalid`) or with the data, such as a calendar's
`data-today`. The hooks are API, like the Java classes: a release renames or removes one only as a change listed in
the changelog, so a theme keeps working across updates. Shadwick's rules are in the `components` cascade layer, so a
theme's unlayered rules win at any specificity. Other markup inside a component is not a hook and may change.

### Letting users choose

To let each user pick a theme, register the others and give Shadwick a `ThemeStore`. It keeps the theme's name, in
the session, a cookie or the user's profile:

```java
Shadwick.install(this)
        .setDefaultTheme(FERN)
        .addTheme(ORCHARD)
        .setThemeStore(new SessionThemeStore()); // your own ThemeStore
```

```java
public class SessionThemeStore implements ThemeStore {
    private static final MetaDataKey<String> THEME = new MetaDataKey<>() {};

    @Override public String load() { return Session.exists() ? Session.get().getMetaData(THEME) : null; }

    @Override public void save(String name) {
        Session.get().bind(); // keep the choice beyond this request
        Session.get().setMetaData(THEME, name);
    }
}
```

`ShadwickSettings.get().setCurrentTheme(ORCHARD)` switches the current user, and `setCurrentTheme(null)` goes back to
the default. `Theme.current()` is the current user's theme, `getThemes()` lists the selectable ones for a switcher,
and `findTheme(name)` finds one by name. As with skins, a page shows a new theme when it renders as a whole again: an
Ajax update keeps the stylesheets the browser already has, so re-render the page (`setResponsePage(getPage())`) after
switching. A stored name that no theme has any more falls back to the default.

## Status colours

> **New in 0.3.0, not yet released.** The status tokens aren't in 0.2.0.

Next to shadcn's `--destructive`, Shadwick has three status colours, as Shadleaf 1.2.0 does: `--success`, `--info`
and `--warning`. Success, info and warning [badges](../components/badges.md) and [alerts](../components/alerts.md),
toast icons and [rich toasts](../components/toasts.md#rich-colours), [feedback](../components/feedback.md) and a stat
card's change use them. Set them in your theme like any other token, with a `.dark` value too:

```css
:root {
  --success: oklch(0.6 0.15 150);
}
.dark {
  --success: oklch(0.78 0.17 150);
}
```

The parts each component uses are mixed from those colours and from `--foreground` and `--popover`, so a theme that
sets none of them still gets readable text (at least 4.5:1) and icons (at least 3:1), light and dark:
`--success-text`, `-icon`, `-bg`, `-border`, `-description` and `-close`, the same for `info` and `warning`, and
`--error-*` from `--destructive`. Override one part to change only that part.

## Embedded styles

If your application supplies its own reset and page styles (for example, its own Tailwind build), use the embedded
bundle. It includes the same tokens and components, with no preflight, page base styles or Tailwind theme variables:

```java
Shadwick.install(this).setSkin(Skin.LYRA).setBundle(Bundle.EMBEDDED);
```

Configure the bundle at application startup. The default is `Bundle.STANDALONE`.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle the components in this guide, in a
[theme](theming.md#themes) or your own stylesheet. Props are set by the component's options, states by the browser or
Shadwick's scripts. The hooks are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-mode-toggle` |  | `data-sw-mode-dark` (`true`) |
| `sw-mode-toggle-dark` |  |  |
| `sw-mode-toggle-light` |  |  |
| Any element |  | `data-sw-mode-root` |
<!-- /styling-hooks -->

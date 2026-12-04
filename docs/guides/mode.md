# Light, dark and system mode

Let each visitor choose a light, dark or their system's appearance, applied before the first paint and kept in the
browser, with no Wicket session or Ajax request.

The mode is one of three independent things, next to the [skin](skins.md) (shapes) and the [theme](theming.md)
(colours and font): every combination works. Dark mode is `class="dark"` on `<html>`, as in shadcn/ui, so a theme sets
its dark colours in a `.dark` block.

> **Changed in 0.3.0, not yet released.** Light and dark are now the *mode*, so that *theme* can mean a colour theme
> as in Wicket Oat and Shadleaf. In 0.2.0 the same API was named after themes: `ThemeBehavior`, `ThemeMode`,
> `SwThemeToggle`, `Sw.Behaviors.theme()`, `setDefaultThemeMode`, `setThemeStorageKey`, the `ShadwickTheme` script
> object and the `sw-theme-change` event.

## Set it up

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

## The toggle

> **New in 0.3.0, not yet released.** `SwModeToggle.setSize` isn't in 0.2.0; there the control is always `ICON`.

`Mode.LIGHT`, `DARK` and `SYSTEM` describe appearance independently of the skin and the theme. The default menu uses
the existing native popover menu, with arrow keys, Home/End, typeahead, Escape and focus return. Its selected item has
`aria-checked`; the simple button uses `aria-pressed` for resolved dark mode. All controls for the root stay
synchronized, including after Ajax replacement.

Use `setLabel(String/IModel)`, `setVariant`, `setSize`, `setSide` and `setAlign` to customize a control; `getTrigger()`
and `getMenu()` expose its parts. `setSize` takes one of the square icon sizes (`ButtonBehavior.Size.ICON_EXTRA_SMALL`,
`ICON_SMALL`, `ICON` by default, `ICON_LARGE`); other sizes are refused, as the control holds only an icon. The default
labels are resources `SwModeToggle.label`, `.darkMode`, `.light`, `.dark` and `.system`.

## Where the choice is kept

The storage key contains `light`, `dark` or explicitly `system`; a missing or invalid value uses the configured
fallback. Storing System explicitly lets it override an application's Light/Dark fallback. System follows operating
system changes; explicit choices stay fixed. Changes synchronize across tabs with the same origin/key and are
restored on reload, full navigation and browser history restoration. If storage is blocked, the current page still
follows the visitor's choice. Printing temporarily resolves to light without changing the preference. With JavaScript
disabled, controls hide and the server fallback remains usable (System renders light).

## Previews and scripts

`ModeBehavior.setDefaultMode` and `.setStorageKey` override application defaults for one root. A preview on a light
host can use its own container with `setRememberChoice(false)` and a toggle's `setTarget(container)`; this keeps the
preview independent and stores nothing. The landing studio uses this setup and mirrors its state onto overlays and
notifications. The enclosing landing page keeps its own appearance.

For application scripts, `ShadwickMode.getMode()`, `.isDark()`, `.setMode('system')` and `.refresh()` work on the
document root; an optional final argument selects a root element or its ID. A bubbling `sw-mode-change` event on the
root carries `{mode, dark, rootId}`. These browser preferences are not stored on the server.

The **Light & dark mode** showcase (`/mode`) demonstrates persistence, synchronized controls, Ajax refresh and
navigation; other showcase pages keep their URL-based light/dark reference views.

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

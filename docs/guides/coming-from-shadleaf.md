# Coming from Shadleaf

What carries over from [Shadleaf](https://shadleaf.dev) (shadcn/ui for Thymeleaf), and the few renames that otherwise
break a theme without any error.

> **New in 0.4.0.** This guide is new; everything it describes is in 0.3.0 as well.

Shadwick is the Wicket counterpart of Shadleaf: its markup, per-skin CSS and tokens are adapted from Shadleaf's, so a
page ported from Thymeleaf looks the same. The Java side is Wicket's (components bound to models, see
[Wicket integration](wicket-integration.md)); this guide is about the CSS, where a port goes wrong silently: a rule
written for Shadleaf's classes matches nothing under Shadwick, and the page just looks plainer.

## What carries over unchanged

- **The tokens.** Both use shadcn/ui's variables unprefixed (`--background`, `--primary`, `--radius`, the chart and
  sidebar colours, the status colours) on `:root` and `.dark`. A Shadleaf theme's token block works as it is; load the
  stylesheet as a Shadwick [theme](theming.md#themes).
- **The skins.** The same nine: vega, lyra, nova, maia, mira, luma, rhea, sera and sketch, with the same geometry.
  Siva is Shadwick's own addition.
- **The attributes.** Variants and sizes are `data-variant` and `data-size` with the same values, and the default
  variant or size writes no attribute, so `:not([data-variant])` still selects it. State is native or ARIA, as in
  Shadleaf: `aria-current="page"`, `aria-invalid`, `aria-expanded`, `:checked`, `[open]`.
- **The anatomy.** The parts keep their names: a card's title is `card-title` in Shadleaf and `sw-card-title` here.

## Every class gets the `sw-` prefix

Shadwick's component classes are Shadleaf's with `sw-` in front: `.button` is `.sw-button`, `.badge` is `.sw-badge`,
`.sidebar-menu-button` is `.sw-sidebar-menu-button`. Of Shadleaf's 260 component classes, 246 keep their name after
the prefix. Rename the classes in your theme's own rules and keep the rest of each selector:

```css
/* Shadleaf */
.button:not([data-variant]):hover { box-shadow: 4px 4px 0 var(--foreground); }
.sidebar-menu-button[aria-current='page'] { font-weight: 600; }

/* Shadwick */
.sw-button:not([data-variant]):hover { box-shadow: 4px 4px 0 var(--foreground); }
.sw-sidebar-menu-button[aria-current='page'] { font-weight: 600; }
```

The ones that differ:

| Shadleaf | Shadwick |
|---|---|
| `.theme-toggle`, `-light`, `-dark` | `.sw-mode-toggle`, `-light`, `-dark`: light and dark are the *mode* here ([Mode](mode.md)) |
| `.toaster-viewport`, `.toaster-list` | `.sw-toaster` ([Toasts](../components/toasts.md)) |
| `.button-spinner` | `.sw-busy-spinner`, shared by busy buttons and inputs ([Busy controls](../components/busy-controls.md)) |
| `.collapsible-trigger-icon` | `.sw-collapsible-icon` |
| `.chart-tooltip-body` | `.sw-chart-tooltip-content` |
| `.sl-sr-only`, `.dialog-body-content`, `.dialog-body-error`, `.sheet-body-error`, `.dropdown-menu-item-indicator`, `.item-listitem` | none: Shadwick's markup has no such part |

Each component page lists its classes and attributes under "Styling hooks"; those are Shadwick's documented API, so a
rule written against them keeps working across releases (see [Restyling components](theming.md#restyling-components)).

## Your rules still win

Shadwick's rules sit in cascade layers (`@layer components`, and the tokens in a layer of their own), as Shadleaf's
do. A theme's rules outside any layer come first, whatever their specificity, so a theme needs no `!important` and no
longer selectors to override the skin. The same goes for a dark value: `.dark { --primary: …; }` in your theme beats
Shadwick's.

## The skin is a setting

Shadleaf reads its skin from `shadleaf.skin` (and the bundle from `shadleaf.assets.variant`). Shadwick ignores those
properties: it takes the skin from its settings in `Application.init()`.

```java
Shadwick.install(this)
        .setSkin(Skin.MAIA)            // shadleaf.skin=maia
        .setBundle(Bundle.EMBEDDED);   // shadleaf.assets.variant=embedded
```

To keep choosing the skin per environment, read your own property and pass it on, for example
`Skin.valueOf(environment.getProperty("app.skin", "vega").toUpperCase(Locale.ROOT))` in a Spring Boot application.
A skin per user is a [`SkinStore`](skins.md).

## Fonts from another host

A Shadleaf theme that imports a web font, such as Google Fonts, needs that host in Wicket's Content Security Policy,
which allows only the application's own fonts and styles by default; see
[Fonts and radius](theming.md#fonts-and-radius).

## A port, step by step

1. Load each theme stylesheet as a [`Theme`](theming.md#themes); its tokens apply at once.
2. Search the theme for class selectors and put `sw-` in front of each (the table above lists the exceptions).
3. Set the skin with `setSkin(...)` and drop the `shadleaf.*` properties.
4. Add any font host to the Content Security Policy.
5. Compare a page in light and dark mode with the Shadleaf version.

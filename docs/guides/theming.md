# Theming

Shadwick's look can be changed at several levels. Start with the first step below and go further only as far as you
need: each step reaches more, and the later ones leave more for you to keep up to date.

| Step | Changes | With |
|---|---|---|
| [Options](#options) | One component: its variant, size or layout | Setters and enums in Java |
| [Your own classes and attributes](#your-own-classes-and-attributes) | One component on one page | `class` and `data-*` in the template, and your CSS |
| [Themes](#themes) | Colours, font and corner radius everywhere | shadcn's tokens in a theme stylesheet |
| [Skins](#skins) | Shapes everywhere: radius, spacing, type sizes, focus rings | `setSkin(Skin.…)` |
| [Restyling components](#restyling-components) | One component everywhere | CSS rules against its styling hooks |
| [Your own markup](#your-own-markup) | A component's structure | A subclass with its own template |

The skin, the theme and the [mode](mode.md) (light, dark or the system's) are independent, and every combination
works. Shadwick uses shadcn/ui's CSS variables (`--background`, `--primary`, `--radius`, …), so any shadcn theme, from
the [theme generator](https://ui.shadcn.com/themes) or [tweakcn](https://tweakcn.com), drops in unchanged.

> **Changed in 0.3.0.** Light, dark and system mode has its own guide now:
> [Light, dark and system mode](mode.md).

Why no step needs `!important`: Shadwick's tokens sit in a cascade layer (`base`) and its component rules in another
(`components`). CSS outside any layer, which is what your stylesheets and themes are unless they say otherwise, wins
over every layer, whatever its specificity and wherever it loads. Tailwind utilities from your own build win as well:
their `utilities` layer comes after `components`.

## Options

Most changes need no CSS. Components and behaviors take their variant, size and layout as Java options, each
component guide lists them, and every skin and theme styles them:

```java
add(SwButton.onClick("archive", "Archive", target -> archive(target))
        .setVariant(ButtonBehavior.Variant.OUTLINE)
        .setSize(ButtonBehavior.Size.SMALL));
add(new SwBadge("state", "Paid", BadgeBehavior.Variant.SUCCESS));
```

An option renders as an attribute, such as `data-variant="outline"`, which is also what the later steps can select.

## Your own classes and attributes

A component keeps the classes and attributes its tag has in your template, and a behavior adds its own class to them.
Style them in your stylesheet, or with Tailwind utilities from your own build:

```html
<a wicket:id="archive" class="toolbar-action" data-testid="archive"></a>
```

```css
.toolbar-action {
  min-inline-size: 8rem;
}
```

Your rule wins over the button's, as above, and changes only this one button.

## Themes

> **New in 0.3.0.** Themes aren't in 0.2.0.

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
public static final Theme HARBOR =
        new Theme("harbor", "Harbor", new CssResourceReference(App.class, "themes/harbor.css"));

Shadwick.install(this).setDefaultTheme(HARBOR);
```

The theme's rules win over Shadwick's tokens in the standalone and the embedded bundle alike. Set a value in `.dark`
for every token you change in `:root`, or dark mode keeps your light colour. The stylesheet is an ordinary `<link>`
with Wicket's nonce, so the strict Content-Security-Policy stays as it is.

### Fonts and radius

`--font-sans` sets the text font of the standalone bundle. The embedded bundle takes the font of your page, so set it
on your own page there. The sketch skin keeps its hand-drawn font with any theme; siva's font gives way to
the theme's. `--radius` is the base of the
skin's corner radii; skins with square corners, such as lyra and sera, keep them square.

The default Content-Security-Policy allows fonts only from your own application. A font from the visitor's system
needs nothing: `--font-sans: ui-serif, Georgia, serif;`. To use a web font, put the font files next to the theme's
stylesheet and load them with `@font-face` and a relative `url(...)`, or allow the font host in your policy.
A theme that imports Google Fonts (`@import url('https://fonts.googleapis.com/css2?family=…')`) needs both of its
hosts, the stylesheet's and the font files':

```java
// In Application.init()
getCspSettings().blocking()
        .add(CSPDirective.STYLE_SRC, "https://fonts.googleapis.com")
        .add(CSPDirective.FONT_SRC, "https://fonts.gstatic.com");
```

> **New in 0.4.0.** The two policy lines are new in this guide; the policy itself is unchanged.

### The example themes

The showcase's [Themes page](https://shadwick-production.up.railway.app/themes) has three themes, one for each way a
theme can go, with their stylesheets in the
[examples app](https://github.com/danielbartl/shadwick/tree/main/shadwick-examples/src/main/resources/dev/jbaby/shadwick/examples/themes):

- **Harbor** sets tokens only: navy and slate colours and rounder corners.
- **Paper** sets tokens made for the sera skin: warm paper, ink-brown text and a serif font from the system.
- **Console** sets tokens and adds rules of its own against the [styling hooks](#restyling-components): a monospace
  font, a green accent, capital labels, square badges, heavier card frames and a bar on every alert.

### Letting users choose

To let each user pick a theme, register the others and give Shadwick a `ThemeStore`. It keeps the theme's name, in
the session, a cookie or the user's profile:

```java
Shadwick.install(this)
        .setDefaultTheme(HARBOR)
        .addTheme(CONSOLE)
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

`ShadwickSettings.get().setCurrentTheme(CONSOLE)` switches the current user, and `setCurrentTheme(null)` goes back to
the default. `Theme.current()` is the current user's theme, `getThemes()` lists the selectable ones for a switcher,
and `findTheme(name)` finds one by name. As with skins, a page shows a new theme when it renders as a whole again: an
Ajax update keeps the stylesheets the browser already has, so re-render the page (`setResponsePage(getPage())`) after
switching. A stored name that no theme has any more falls back to the default.

## Status colours

> **New in 0.3.0.** The status tokens aren't in 0.2.0.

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

## Skins

A skin sets the shapes of every component: corner radius, spacing, type sizes and focus rings, from vega's defaults to
lyra's square, compact look and sera's editorial spacing. Pick one at startup, or let each user choose with a
`SkinStore`:

```java
Shadwick.install(this).setSkin(Skin.SERA);
```

[Skins](skins.md) shows all of them. A theme can be made for a skin, as the showcase's Paper is for sera, but the two stay
independent: register and choose them separately, and a theme still works with every other skin.

## Restyling components

> **New in 0.3.0.** The styling hooks became documented API in 0.3.0.

Tokens change every component at once. To change one component everywhere, a theme or your own stylesheet selects
its styling hooks: the `sw-` classes of its parts and the `data-*` and `aria-*` attributes for its props and states.
Each component guide lists them in a "Styling hooks" section, generated from Shadwick's own CSS;
[buttons](../components/buttons.md#styling-hooks) is an example.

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

## Your own markup

When a component's structure has to change, not just its look, subclass it and give the subclass its own template.
Wicket looks for a template next to the subclass first. Copy the original's (each guide links its source), keep every
`wicket:id` and keep the `sw-` classes, so that the component's Java and the styling hooks still apply. This empty
state puts its icon beside the text:

```java
public class InlineEmptyState extends SwEmptyState {
    public InlineEmptyState(String id, String title, String message) {
        super(id, title, message);
    }
}
```

```html
<!-- InlineEmptyState.html, next to InlineEmptyState.java -->
<wicket:panel xmlns:wicket="http://wicket.apache.org">
    <div wicket:id="empty" class="sw-empty inline-empty">
        <div wicket:id="mediaFrame" class="sw-empty-media"><svg wicket:id="icon"></svg><div wicket:id="media"></div></div>
        <div class="sw-empty-header">
            <h3 wicket:id="title" class="sw-empty-title"></h3>
            <p wicket:id="message" class="sw-empty-description"></p>
        </div>
        <div class="sw-empty-content"><div wicket:id="content"></div></div>
    </div>
</wicket:panel>
```

For several layouts of one subclass, override `getVariation()` to return, say, `"compact"`, and add
`InlineEmptyState_compact.html`. The copy is yours to keep up to date: when a release adds a part to the original
template, it says so under "Changed", and Wicket reports the missing `wicket:id` when your page renders. Prefer the
earlier steps where they do the job.

## Embedded styles

If your application supplies its own reset and page styles (for example, its own Tailwind build), use the embedded
bundle. It includes the same tokens and components, with no preflight, page base styles or Tailwind theme variables:

```java
Shadwick.install(this).setSkin(Skin.LYRA).setBundle(Bundle.EMBEDDED);
```

Configure the bundle at application startup. The default is `Bundle.STANDALONE`.

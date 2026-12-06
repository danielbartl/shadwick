# Icons

`SwIcon` draws any [Lucide](https://lucide.dev/icons/) icon, or one of your own, as inline SVG, by name. Unnamed
icons are decorative.

```java
add(new SwIcon("search", "search").setLabel("Search"));
add(new SwIcon("chevron", "chevron-right"));
```

```html
<svg wicket:id="search"></svg>
<svg wicket:id="chevron"></svg>
```

`SwIcon.names()` lists the known names. Use a fixed name or an `IModel<String>` for a changing icon.
`ofNullable(id, name)` creates an icon that is hidden for null; `decorativeMarkup(name)` provides trusted registry
SVG for component APIs that explicitly need markup. Do not put user-supplied SVG into those slots.

## Bundled icons

> **New in 0.3.0, not yet released.** Every Lucide icon is bundled (0.2.0 had 70), and Lucide's old names for renamed
> icons work too.

> **Changed in 0.3.0, not yet released.** The bundled icons are now generated from Lucide 1.73.0. Seven of 0.2.0's
> icons changed with it: `circle-help`, `loader-circle` (the spinner), `moon` and `sun` are drawn differently, `tag`
> has a filled dot, and `monitor` and `chevrons-up-down` draw the same shapes with different elements.

Shadwick bundles all 2,055 icons of [Lucide](https://lucide.dev/icons/) 1.73.0 (ISC license). Find an icon on
lucide.dev and use the name it shows there, such as `rocket`, `layout-dashboard` or `user-plus`.

- **Old names:** Lucide renames icons now and then and keeps the old name as an alias. Shadwick does the same, so
  `trash-2` draws `trash`, `home` draws `house` and `triangle-alert` draws `triangle-exclamation-point`. Every name
  Shadwick bundled before keeps working. `SwIcon.names()` lists only the current names.
- **Unknown names:** an unknown name fails when the icon is created, with the closest known names, such as
  `No icon "serach"; did you mean search?`.
- **Cost:** the icons add about 90 KB to the jar. They are read the first time an icon is drawn, and a page contains
  only the icons it shows.

Set a label for a standalone meaningful icon; leave an icon inside an already named action decorative. Put an
`aria-label` on an icon-only button itself. Icons have no click or keyboard behavior on their own. Bind to an
`svg` or a wrapper; the component supplies its SVG attributes and body. The registry is bundled, so rendering does
not contact an external icon service.

## Size and stroke width

> **New in 0.2.0.** `SwIcon.setSize` and `setStrokeWidth` aren't in 0.1.0; there an icon takes the size of the text around it.

An icon is 1em by default, following the surrounding text, or the size a component gives its icons (16 pixels in a
button). `setSize(pixels)` fixes its width and height, from 1 to 1024 pixels; `setStrokeWidth(width)` replaces
Lucide's stroke width of 2 (more than 0, at most 24, in the icon's 24×24 units). `null` restores either default.

```java
add(new SwIcon("favourite", "star").setSize(32).setStrokeWidth(1.25).setLabel("Favourite"));
```

An explicit size renders `width`, `height` and `data-icon-size`, which the skins' icon sizing inside buttons, input
groups, alert dialogs and similar parts leaves alone. A few parts still size their icons outright, such as a badge's;
there the part's size wins. No `style` attribute is involved, so strict CSP is unaffected.

## Your own icons

> **Changed in 0.3.0, not yet released.** `ShadwickSettings.registerIcon` and `registerIcons` replace 0.2.0's
> JVM-wide `SwIcon.register(name, shapes)`: call `Shadwick.install(this).registerIcon(name, shapes)` instead.

Register icons for your application when you install Shadwick, from a file next to your application class or one at
a time:

```java
Shadwick.install(this)
        .registerIcons(getClass().getResource("icons.properties"))
        .registerIcon("brand-mark", "<circle cx=\"12\" cy=\"12\" r=\"10\"/><path d=\"M8 12h8\"/>");
```

```properties
# Icons from Lucide (ISC license, https://lucide.dev), plus our own
headset=<path d="M3 11h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-5Zm0 0a9 9 0 1 1 18 0m0 0v5a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3Z"/><path d="M21 16v2a4 4 0 0 1-4 4h-5"/>
brand-mark=<circle cx="12" cy="12" r="10"/><path d="M8 12h8"/>
```

The file is UTF-8, one `name=<shapes>` line per icon; blank lines and lines starting with `#` are ignored. Names use
letters, digits, `.`, `_` and `-`. A line without `=`, a bad name, empty shapes or a name listed twice fails at
startup with the file and line number, and then no icon from that file is registered. A later registration replaces
an icon of the same name, also a bundled one, but only in that application. Replacing a bundled icon replaces it under
its old names too.

`SwIcon` looks up a name in the application's icons first, then in the bundled ones, so tests and several
applications in one JVM stay apart. `SwIcon.names()` lists both; `ShadwickSettings.getIcons()` only the
application's own.

The shapes are written into the page as they are, so register only shapes you trust, never text from users. Draw
them like Lucide: a 24×24 view box with strokes, no fill. Shadwick supplies the `<svg>` with `fill="none"`,
`stroke="currentColor"`, a stroke width of 2 and round caps and joins, so give only the drawing elements (`path`,
`circle`, `rect`, `line`, `polyline`, `polygon`, `ellipse`). Icons copied from Lucide are under the ISC license:
keep its copyright notice with your application, for example in your own `NOTICE` file.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-icon` |  |  |
<!-- /styling-hooks -->

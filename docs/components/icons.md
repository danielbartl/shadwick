# Icons

`SwIcon` renders a bundled Lucide SVG by registered name. Unnamed icons are decorative.

```java
add(new SwIcon("search", "search").setLabel("Search"));
add(new SwIcon("chevron", "chevron-right"));
```

```html
<svg wicket:id="search"></svg>
<svg wicket:id="chevron"></svg>
```

`SwIcon.names()` lists the registry. Use a fixed registered name or an `IModel<String>` for a changing icon.
`ofNullable(id, name)` creates an icon that is hidden for null; `decorativeMarkup(name)` provides trusted registry
SVG for component APIs that explicitly need markup. Do not put user-supplied SVG into those slots.

## Bundled icons

> **New in 0.3.0, not yet released.** 77 icons are added to 0.2.0's 70, including the ones an application shell or
> help desk needs, such as `layout-dashboard`, `inbox`, `ticket`, `life-buoy` and `user-plus`.

> **Changed in 0.3.0, not yet released.** The bundled icons are now generated from Lucide 1.73.0. Seven of 0.2.0's
> icons changed with it: `circle-help`, `loader-circle` (the spinner), `moon` and `sun` are drawn differently, `tag`
> has a filled dot, and `monitor` and `chevrons-up-down` draw the same shapes with different elements.

Shadwick bundles 147 icons from [Lucide](https://lucide.dev/icons/) 1.73.0 (ISC license): `activity`, `archive`, `arrow-down`, `arrow-down-up`, `arrow-left`, `arrow-right`, `arrow-up`, `arrow-up-right`, `at-sign`, `badge-check`, `ban`, `bell`, `bell-off`, `bookmark`, `bot`, `briefcase`, `building-2`, `calendar`, `calendar-days`, `camera`, `chart-bar`, `chart-column`, `chart-line`, `chart-pie`, `check`, `chevron-down`, `chevron-left`, `chevron-right`, `chevron-up`, `chevrons-up-down`, `circle`, `circle-alert`, `circle-check`, `circle-help`, `circle-plus`, `circle-x`, `clipboard`, `clipboard-list`, `clock`, `cloud`, `code`, `copy`, `credit-card`, `database`, `download`, `ellipsis`, `ellipsis-vertical`, `external-link`, `eye`, `eye-off`, `file`, `file-plus`, `file-question-mark`, `file-text`, `filter`, `flag`, `folder`, `folder-open`, `globe`, `grip-vertical`, `hard-hat`, `heart`, `history`, `house`, `image`, `inbox`, `info`, `key`, `layers`, `layout-dashboard`, `layout-grid`, `life-buoy`, `lightbulb`, `link`, `list`, `list-checks`, `list-filter`, `loader`, `loader-circle`, `lock`, `lock-open`, `log-in`, `log-out`, `mail`, `map-pin`, `maximize-2`, `menu`, `message-circle`, `message-square`, `minimize-2`, `minus`, `monitor`, `moon`, `package`, `panel-left`, `paperclip`, `pause`, `pencil`, `phone`, `pin`, `play`, `plus`, `printer`, `receipt`, `redo-2`, `refresh-cw`, `rotate-ccw`, `rotate-cw`, `save`, `search`, `send`, `server`, `server-crash`, `settings`, `share-2`, `shield`, `shield-alert`, `shield-check`, `shopping-cart`, `sliders-horizontal`, `sparkles`, `square-pen`, `star`, `sun`, `table`, `tag`, `tags`, `thumbs-up`, `ticket`, `timer`, `trash-2`, `trending-down`, `trending-up`, `triangle-alert`, `truck`, `undo-2`, `upload`, `user`, `user-check`, `user-plus`, `user-x`, `users`, `video`, `wallet`, `wrench`, `x`, `zap`.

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
an icon of the same name, also a bundled one, but only in that application.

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

# Layout helpers

> **New in 0.3.0, not yet released.** The layout helpers aren't in 0.2.0.

Shadwick needs no Tailwind, but a page still needs rows, columns and grids around its components. The layout helpers
cover the few that almost every page uses, with the skin's own spacing, so a compact skin stays compact:

| Class | Behavior | Lays out |
|---|---|---|
| `sw-hstack` | `Sw.Behaviors.hstack()` | A row that wraps, children vertically centred: toolbars, row actions |
| `sw-vstack` | `Sw.Behaviors.vstack()` | A column: sections, cards, a page's content |
| `sw-grid` | `Sw.Behaviors.grid()` | As many equal columns as fit, one column on a phone: cards, KPI tiles, charts |
| `sw-muted` | `Sw.Behaviors.muted()` | Secondary text in the skin's muted colour and description size |
| `sw-numeric` | `Sw.Behaviors.numeric()` | Tabular figures, so digits line up and don't shift while a value changes |

Write the classes straight into a template:

```html
<div class="sw-hstack" data-justify="between">
  <h2>Support overview</h2>
  <div class="sw-hstack" data-gap="sm">
    <a wicket:id="export"></a>
    <a wicket:id="create"></a>
  </div>
</div>

<div class="sw-grid" data-min="sm">
  <div class="sw-card"><div class="sw-card-content sw-vstack" data-gap="sm">
    <p class="sw-muted">Open tickets</p>
    <p class="sw-numeric">128</p>
  </div></div>
  …
</div>
```

For dashboard figures with their change and trend, put [stat cards](stat-card.md) in the grid.

Or add the same behaviors from Java, for a container you build there or to set the options with types:

```java
WebMarkupContainer actions = new WebMarkupContainer("actions");
actions.add(Sw.Behaviors.hstack().setGap(StackBehavior.Gap.SMALL).setJustify(StackBehavior.Justify.END));
actions.add(SwButton.onClick("refresh", "Refresh", target -> refresh(target)));
add(actions);
add(new WebMarkupContainer("tiles").add(Sw.Behaviors.grid().setMinColumnWidth(GridBehavior.ColumnWidth.SMALL)));
add(new Label("total", totalModel).add(Sw.Behaviors.numeric()));
add(new Label("note", "Billed this month.").add(Sw.Behaviors.muted()));
```

A behavior adds its class to the classes already in the template.

## Options

| Attribute | Java | Values |
|---|---|---|
| `data-gap` on all three layouts | `setGap(StackBehavior.Gap…)` / `setGap(GridBehavior.Gap…)` | `sm`, default, `lg` |
| `data-justify` on `sw-hstack` and `sw-vstack` | `setJustify(StackBehavior.Justify…)` | start (default), `center`, `end`, `between` |
| `data-min` on `sw-grid` | `setMinColumnWidth(GridBehavior.ColumnWidth…)` | `sm` 12rem, default 16rem, `lg` 24rem |

The defaults write no attribute. A behavior removes an option the template wrote when the behavior's value is the
default, so a re-render never keeps a stale value.

- **Gaps** come from the skin. In vega a small, default and large gap are 0.5rem, 1rem and 1.5rem. Lyra and mira are
  tighter, and sera is roomier.
- **`between`** puts the first child at the start and the last at the end, for a title and its actions. When the
  row wraps on a narrow screen, the actions move to the next line.
- **Grid columns** are at least the minimum wide and share the rest of the row equally. Below the minimum, the grid
  shows one full-width column, so it fits a 320px screen. There's a fixed set of widths because a strict
  Content-Security-Policy doesn't allow `style` attributes.
- **Direction.** Rows, `start` and `end` follow the writing direction, so they flip in right-to-left languages
  without extra work.

## With your own CSS or Tailwind

The helpers are ordinary component rules in Shadwick's `components` cascade layer, so your own CSS and your
Tailwind utilities override them: `<div class="sw-vstack gap-10">` gets Tailwind's gap. They also work in the
[embedded bundle](../guides/installation.md).

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-grid` | `data-gap` (`lg`, `sm`), `data-min` (`lg`, `sm`) |  |
| `sw-hstack` | `data-gap` (`lg`, `sm`), `data-justify` (`between`, `center`, `end`) |  |
| `sw-muted` |  |  |
| `sw-numeric` |  |  |
| `sw-vstack` | `data-gap` (`lg`, `sm`), `data-justify` (`between`, `center`, `end`) |  |
<!-- /styling-hooks -->

## Coming from Wicket Oat

`Oat.Behaviors.hstack()` and `vstack()` keep their names: `Sw.Behaviors.hstack()` and `vstack()`. Oat's 12-column
`row()` / `col(span)` grid has no counterpart. Use `Sw.Behaviors.grid()` with a minimum column width instead, which
also adapts to narrow screens on its own. Oat's `hint()` is `Sw.Behaviors.muted()`.

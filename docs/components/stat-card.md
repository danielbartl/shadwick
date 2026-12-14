# Stat cards

> **New in 0.3.0.** `SwStatCard` and the shared `ValueFormat` aren't in 0.2.0.

A stat card is a dashboard tile for one key figure. It shows a label and the value in large type. Optionally it also
shows how the value changed, its recent trend as a sparkline, and a hint such as "vs. last month":

```java
SwStatCard revenue = new SwStatCard("revenue", "Revenue", () -> reports.revenueThisMonth())
        .setCurrency(Currency.getInstance("EUR"))
        .setChange(() -> reports.revenueChangePercent())
        .setTrend(() -> reports.lastSixMonths())
        .setHint("vs. last month");
revenue.add(new BookmarkablePageLink<>("report", RevenueReportPage.class));
add(revenue);
```

```html
<div class="sw-grid" data-min="sm">
  <article wicket:id="revenue"><a wicket:id="report" class="sw-button" data-variant="link">View report</a></article>
  <article wicket:id="customers"></article>
</div>
```

`SwStatCard` is a Wicket `Border` drawn as a [card](cards.md), so it goes on a tag such as `<article>`. Anything you put
inside the tag, such as a link to the full report or a progress bar, shows at the bottom of the card. Add those
components to the stat card itself, as with any border. Leave the tag empty when there's nothing to add. Lay several
cards out with the [layout helpers](layout-helpers.md)' `sw-grid`.

A stat card carries both `sw-stat-card` and `sw-card`, so a theme's rules for cards also style stat cards; select
`.sw-card:not(.sw-stat-card)` for the other cards, or `.sw-stat-card` for these alone.

## The value

A `Number` is formatted in the user's locale with `setValueFormat`. The formats are the ones
[charts](charts.md#formatting-and-interaction) use:

| Format | In English | |
|---|---|---|
| `ValueFormat.NUMBER` (default) | 48250.5 shows as 48,250.5 | Grouping, up to two decimals |
| `ValueFormat.INTEGER` | 48250.5 shows as 48,250 | Rounded half to even |
| `ValueFormat.COMPACT` | 48250.5 shows as 48.2K | |
| `ValueFormat.PERCENT` | 0.94 shows as 94% | Of a fraction |
| `setCurrency(Currency.getInstance("EUR"))` | 48250.5 shows as €48,250.50 | The currency's own decimals |

`setValueFormat((number, locale) -> ...)` formats the value your own way. Any other value goes through Wicket's
converter for its type, so a `String` model such as `"1h 12m"` shows as it is.

## The change

`setChange(percentModel)` takes the change in percent: `12.5` shows as **+12.5%** with a rising icon, `-3.2` as
**-3.2%** with a falling one, and `0` as **0%** without an icon. A `null` change hides the badge.

The sign and the icon say the direction, so it doesn't depend on colour. A change in the good direction also shows in
the theme's success colour, and one in the bad direction in its destructive colour; no change stays neutral. By
default a rise is good. For costs, response times or other figures where a
fall is good, pass `setChange(model, false)`.

## Trend, hint, heading and size

- `setTrend(listModel)` draws the value's recent history, oldest first, as a [sparkline](charts.md#sparklines). The
  sparkline is decorative, so say what the trend means in the hint. Fewer than two values hide it.
- `setHint(text)` or `setHint(model)` adds a note under the figure; `null` hides it.
- The label is a paragraph, so a row of tiles doesn't add headings to the page outline. When each figure is a section
  of the page, `setHeadingLevel(3)` makes the label an `<h3>` (any level 1 to 6).
- `setSize(CardBehavior.Size.SMALL)` uses the small card's tighter spacing.

All models are read on every render and detached with the card. To refresh figures over Ajax, add their container to
the target. The `/stat-cards` example does that.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-stat-card-change` |  |  |
| `sw-stat-card-footer` |  |  |
| `sw-stat-card-hint` |  |  |
| `sw-stat-card-trend` |  |  |
| `sw-stat-card-value` |  |  |
<!-- /styling-hooks -->

## Coming from Wicket Oat

`OatStatCard` becomes `SwStatCard` with the same constructor, `setChange(percent)`, `setChange(percent,
higherIsBetter)`, `setTrend` and `setHint`. A good change is green and a bad one red, as in Oat, from the theme's
`--success` and `--destructive` [status colours](../guides/theming.md#status-colours). Numbers take the named formats
above. Lay cards
out with `Sw.Behaviors.grid()` in place of Oat's `row()` and `col(3)`.

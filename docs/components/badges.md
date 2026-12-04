# Badges

A badge is a short visible label for a category or status. Its message is HTML-escaped.

```java
add(new SwBadge("status", "Ready", BadgeBehavior.Variant.SECONDARY));
```

```html
<span wicket:id="status"></span>
```

Use `setVariant(...)` with a value or model to change appearance.

> **New in 0.3.0, not yet released.** The `SUCCESS`, `INFO` and `WARNING` variants aren't in 0.2.0.

`SUCCESS`, `INFO` and `WARNING` tint the badge in the theme's [status colours](../guides/theming.md#status-colours),
like `DESTRUCTIVE` in its destructive colour, for statuses such as Paid, New or Due soon:

```java
add(new SwBadge("paid", "Paid", BadgeBehavior.Variant.SUCCESS));
```
 Available variants come from `BadgeBehavior`;
the generated enum reference below lists them. `Sw.Behaviors.badge()` supports caller-owned composed content.
Keep meaning in text, not only color. A badge does not create a live announcement, submit a value or perform an
action. Use a real link/button when the label is interactive and give that element an action-specific name.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-badge` | `data-variant` (`default`, `destructive`, `ghost`, `info`, `link`, `outline`, `secondary`, `success`, `warning`) | `aria-invalid` (`true`) |
| `sw-badge-icon` |  |  |
<!-- /styling-hooks -->

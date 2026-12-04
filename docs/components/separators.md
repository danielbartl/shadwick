# Separators

A separator divides related groups visually. It is decorative by default.

```java
add(new SwSeparator("divider"));
add(new SwSeparator("columns").setOrientation(SeparatorBehavior.Orientation.VERTICAL)
        .setDecorative(false));
```

```html
<div wicket:id="divider"></div>
<div class="my-flex-row"><div wicket:id="columns"></div></div>
```

Use `HORIZONTAL` or `VERTICAL`; a vertical divider needs a flex parent with an appropriate height in your own CSS.
`setDecorative(false)` exposes a separator role and the vertical orientation to assistive technology. Keep ordinary
visual dividers decorative to avoid unnecessary announcements. `Sw.Behaviors.separator()` styles an existing
container. Separators have no focus, model input or Ajax action behavior.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-separator` | `data-orientation` (`horizontal`, `vertical`) |  |
<!-- /styling-hooks -->

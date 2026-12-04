# Cards

Use a card to group a heading, description, content and optional actions. `SwCard` keeps your markup.

```java
add(new SwCard("card").setSize(CardBehavior.Size.SMALL));
```

```html
<section wicket:id="card">
  <header class="sw-card-header"><h2 class="sw-card-title">Workspace</h2>
    <p class="sw-card-description">Your team's current projects.</p></header>
  <div class="sw-card-content">Application content</div>
  <footer class="sw-card-footer">Application actions</footer>
</section>
```

Only `<section wicket:id="card">` is required; `SwCard` adds the card's look to your element and leaves its contents
alone, as Wicket Oat's `OatCard` does. The parts are optional classes on your own markup:

| Class | What it is |
| --- | --- |
| `sw-card-header` | The top of the card, holding the title and description; with an `sw-card-action` child, the action sits at the end. |
| `sw-card-title`, `sw-card-description` | The title (use a real heading at the level your page needs) and a muted line under it. |
| `sw-card-content` | The body. |
| `sw-card-footer` | The bottom row, usually actions. |

As in shadcn/ui, the card itself only has vertical spacing and the gap between parts; the parts add the horizontal
padding (24 pixels, 16 for `SMALL`, depending on the skin). So an image or a table placed directly in the card runs
edge to edge, while text should sit in a part: without one, it touches the card's sides.

`CardBehavior.Size.DEFAULT` and `SMALL` control size. `Sw.Behaviors.card()` styles an existing Wicket container.
Use real headings at the appropriate level; a card is not itself a button or a landmark. Put interactive actions
inside it rather than making a container with nested controls clickable. Models, actions and Ajax refresh are
ordinary Wicket behavior; the card adds no data loading or persistence.

## Header and footer lines

> **New in 0.3.0, not yet released.** Documented and tested from 0.3.0; the skins have drawn them since 0.1.0.

`data-border` on the header draws a line under it, and on the footer a line above it, with matching space between the
line and the text, as in Shadleaf:

```html
<header class="sw-card-header" data-border><h2 class="sw-card-title">Billing</h2></header>
<div class="sw-card-content">Application content</div>
<footer class="sw-card-footer" data-border>Application actions</footer>
```

The attribute needs no value. In lyra and nova every footer already has a line, so there it changes nothing on the
footer. To switch it from Java, add `AttributeModifier.replace("data-border", "")` to a header or footer component.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-card` | `data-size` (`default`, `sm`) |  |
| `sw-card-action` |  |  |
| `sw-card-content` |  |  |
| `sw-card-description` |  |  |
| `sw-card-footer` | `data-border` |  |
| `sw-card-header` | `data-border` |  |
| `sw-card-title` |  |  |
<!-- /styling-hooks -->

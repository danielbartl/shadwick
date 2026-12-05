# Collapsible

`SwCollapsible` provides the same native disclosure without an accordion's group or heading semantics:

```java
add(new SwCollapsible("more", "A little more about this workspace")
        .setTriggerVariant(ButtonBehavior.Variant.OUTLINE)
        .setContent(new WorkspaceDetailsPanel(SwCollapsible.CONTENT_ID)));
```

```html
<details wicket:id="more"></details>
```

The label is escaped and accepts String/model values, as do text-content overloads. `setContent(Component)` accepts
arbitrary markup with `CONTENT_ID`; `getTrigger()` and `getContent()` expose the parts. A plain summary is the default;
`setTriggerVariant` or `setTriggerSize` draws it as a button using existing skins. `setOpen(true)` renders it open.
`isOpen()` reports that configured initial state; native user toggles do not post to Wicket. Re-render the component to
apply server configuration. Disabling it locks/skips the summary and omits content when initially closed, while
initially open content stays readable. It works without JavaScript and does not animate its height.
`Sw.Behaviors.collapsible()` and `.collapsibleTrigger()` support caller-owned details/summary; manage content visibility
when disabling that markup.

> **Changed in 0.3.0, not yet released.** The trigger's button look moved from `setVariant` and `setSize` to
> `setTriggerVariant` and `setTriggerSize`; `setVariant` now takes the collapsible's own variant.

## Panel

> **New in 0.3.0, not yet released.** The panel variant isn't in 0.2.0.

`setVariant(CollapsibleBehavior.Variant.PANEL)` draws shadcn's basic collapsible, as Shadleaf 1.2.0 does: the trigger
is a full-width ghost button with its chevron at the end, and while it is open the collapsible is a muted panel with
its content inset as far as the trigger's label. Each skin sets the panel's corners and padding:

```java
add(new SwCollapsible("order", "Order #4189: 3 items")
        .setVariant(CollapsibleBehavior.Variant.PANEL)
        .setContent(new OrderItemsPanel(SwCollapsible.CONTENT_ID)));
```

Keep text inside the panel in the normal colour: shadcn's muted text colour on its muted background is below 4.5:1 in
the default colours. `setTriggerVariant` still picks another button variant for the trigger. In forced-colours mode the
panel's background is gone and the chevron shows the state.

On your own `<details>`, `Sw.Behaviors.collapsible().setVariant(PANEL)` sets the variant. Add
`Sw.Behaviors.collapsibleTrigger()` and `Sw.Behaviors.button(ButtonBehavior.Variant.GHOST)` to its `<summary>`, and end
the summary in a chevron, `<svg class="sw-collapsible-icon">`.

The **Tabs & disclosures** showcase (`/disclosure`) includes bookmarkable tabs, manual/vertical/nested views, native
single/multiple accordions, disabled sections, fragment links and Ajax refreshes. The landing studio's Actions/Details
tabs preview all three families. Lazy server-created tab panels through Wicket's `ITab`/`AjaxTabbedPanel` remain a
separate integration. The data-table module now supplies `wicket-extensions`, so the dependency is available for that
future work.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-collapsible` | `data-variant` (`panel`) | `data-disabled` |
| `sw-collapsible-content` |  |  |
| `sw-collapsible-icon` |  |  |
| `sw-collapsible-trigger` | `data-size` (`default`, `icon`, `icon-lg`, `icon-sm`, `icon-xs`, `lg`, `sm`, `xs`) |  |
<!-- /styling-hooks -->

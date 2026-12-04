# Collapsible

`SwCollapsible` provides the same native disclosure without an accordion's group or heading semantics:

```java
add(new SwCollapsible("more", "A little more about this workspace")
        .setVariant(ButtonBehavior.Variant.OUTLINE)
        .setContent(new WorkspaceDetailsPanel(SwCollapsible.CONTENT_ID)));
```

```html
<details wicket:id="more"></details>
```

The label is escaped and accepts String/model values, as do text-content overloads. `setContent(Component)` accepts
arbitrary markup with `CONTENT_ID`; `getTrigger()` and `getContent()` expose the parts. A plain summary is the default;
`setVariant` or `setSize` draws it as a button using existing skins. `setOpen(true)` renders it open. `isOpen()` reports
that configured initial state; native user toggles do not post to Wicket. Re-render the component to apply server
configuration. Disabling it locks/skips the summary and omits content when initially closed, while initially open
content stays readable. It works without JavaScript and does not animate its height. `Sw.Behaviors.collapsible()` and
`.collapsibleTrigger()` support caller-owned details/summary; manage content visibility when disabling that markup.

The **Tabs & disclosures** showcase (`/disclosure`) includes bookmarkable tabs, manual/vertical/nested views, native
single/multiple accordions, disabled sections, fragment links and Ajax refreshes. The landing studio's Actions/Details
tabs preview all three families. Lazy server-created tab panels through Wicket's `ITab`/`AjaxTabbedPanel` remain a
separate integration. The data-table module now supplies `wicket-extensions`, so the dependency is available for that future work.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-collapsible` |  | `data-disabled` |
| `sw-collapsible-content` |  |  |
| `sw-collapsible-icon` |  |  |
| `sw-collapsible-trigger` | `data-size` (`default`, `icon`, `icon-lg`, `icon-sm`, `icon-xs`, `lg`, `sm`, `xs`) |  |
<!-- /styling-hooks -->

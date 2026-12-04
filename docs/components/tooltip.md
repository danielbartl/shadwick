# Tooltip

Add `TooltipBehavior` to an existing control, or use the facade:

```java
button.add(Sw.Behaviors.tooltip("Download a CSV copy."));
field.addToInput(new TooltipBehavior(Model.of("Use the public project name."))
        .setPlacement(TooltipBehavior.Placement.BOTTOM)
        .setDelay(Duration.ofMillis(300)));
```

The API retains Oat's `Placement.TOP`/`BOTTOM`/`LEFT`/`RIGHT`; left/right follow the inline start/end in RTL.
A tooltip is centred along that side. `setAlign(TooltipBehavior.Align.START)` or `END` lines it up with the trigger's
start or end edge instead, which suits a wide trigger (new in 0.3.0, not yet released); start and end follow the text
direction, and the arrow stays centred on the tooltip, as in Shadleaf.
Tooltips contain escaped plain text and supplement an existing accessible name. Attach them to the actual focusable
component, such as a field's input. `Mode.DESCRIPTION` preserves existing `aria-describedby` help/error references;
`Mode.LABEL` visually repeats an existing name without adding a duplicate description, for example on an icon button
with its own `aria-label`. Null or blank labels produce no tooltip.

Keyboard focus shows a tooltip immediately; pointer hover uses a 300 ms default delay. It stays while the pointer is
over the trigger or tooltip, has no interactive content, and Escape dismisses it without closing a surrounding
popover or dialog. Touch does not show hover hints. Model changes and Ajax replacement refresh the text and remove
stale tooltip elements. Without JavaScript, the native `title` remains available as a fallback. Keep essential help
in visible text or an interactive popover.

The **Popovers & tooltips** showcase (`/popups`) covers forms, nested panels, reactive hints, label mode, touch and
positioning. The landing page uses the same library script for its Java badge popover and preview-control hints.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-tooltip` |  |  |
| `sw-tooltip-arrow` |  |  |
| `sw-tooltip-content` | `data-align` (`center`, `end`, `start`), `data-side` (`bottom`, `left`, `right`, `top`) | `data-placed` (`bottom`, `left`, `right`, `top`), `data-sw-instant` |
| `sw-tooltip-text` |  |  |
<!-- /styling-hooks -->

# Busy controls

Opt in to a spinner, localized loading text and repeated-activation protection while a request runs:

```java
add(SwButton.onClick("run", "Run report", target -> runReport()).setBusyIndicator(true));
form.add(SwSubmitButton.onSubmit("save", "Save", target -> save()).setBusyIndicator(true));
dialog.setBusyIndicator(true); // also available on sheets and confirmation dialogs

// Ordinary Wicket Ajax links/buttons and AjaxEventBehavior controls:
link.add(Sw.Behaviors.ajaxBusy());
```

Requires `Shadwick.install(this)`. Busy handling starts before queueing and restores the control after success,
validation failure, transport failure or a cancelled precondition. Labels and keyboard focus are preserved; Ajax
replacement leaves the new element's state intact. Native submit controls stay enabled for Wicket's form
serialization while `aria-busy`/`aria-disabled` describe the temporary state. Input submitters get an adjacent
loading indicator. No inline styles/handlers or new CSP allowances are required.

`setBusyIndicator(false)` removes the behavior. Override `AjaxBusyBehavior.loading` through normal Wicket
resources. The guard covers repeated activation of that control; application-level idempotency remains the
application's responsibility.

When the response leads to another page (`setResponsePage`), the control stays busy until the browser has left this
one, so a click while the next page is loading doesn't repeat the action. If the browser stays, for instance because
the address was a download, the control works again after ten seconds.

> **Changed in 0.4.1, not yet released.** In 0.4.0 the control worked again as soon as the response had arrived.

## Saving once

> **New in 0.4.1, not yet released.** In 0.4.0 a submit button ignores repeated clicks only with `setBusyIndicator(true)`.

`SwSubmitButton` and the confirm button of a [dialog](dialog.md) ignore further clicks, and Enter, while their request
is running, so a double click saves once. Nothing shows; add `setBusyIndicator(true)` for work that takes a moment. For
a button people click several times in a row, and mean each click, turn it off:

```java
form.add(SwSubmitButton.onSubmit("addRow", "Add a row", target -> addRow()).setIgnoreRepeatedClicks(false));
```

For an `AjaxButton` of your own, add `new IgnoreRepeatedClicksBehavior()`.

## Loading from the server

> **New in 0.3.0.** `setLoading` isn't in 0.2.0.

For work the server knows is still running, such as an export started earlier, show the button busy from the first
render with `setLoading` on `SwButton` or `SwSubmitButton`:

```java
SwButton export = SwButton.onClick("export", "Export report", target -> exports.start());
export.setLoading(() -> exports.isRunning()).setOutputMarkupId(true);
```

While the model is true the button is disabled, Wicket refuses its action on the server (so an old page can't start
the work twice), it has `aria-busy="true"`, and it starts with the same spinner and "Loading" text as the Ajax busy
state. It needs no JavaScript. The model is read on every render: when the work ends, refresh the button with
`target.add(export)` (from another action or a timer such as `AjaxSelfUpdatingTimerBehavior`) or load the page again.
`setLoading(true)` sets a fixed state. On an `<input type="submit">` there is no room for a spinner, so the button is
only disabled and busy; use a `<button>` to show it. The **Progress & ratings** showcase (`/status-controls`) has an
export to start and finish.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-busy-indicator` |  |  |
| `sw-busy-input-indicator` |  |  |
| `sw-busy-label` |  |  |
| `sw-busy-spinner` |  |  |
<!-- /styling-hooks -->

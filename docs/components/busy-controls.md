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

## Loading from the server

> **New in 0.3.0, not yet released.** `setLoading` isn't in 0.2.0.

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

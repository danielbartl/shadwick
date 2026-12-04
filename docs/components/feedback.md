# Feedback

Inline validation, fenced feedback panels and feedback toasts.

```java
// A panel for this form's messages; updates and clears itself during Ajax requests.
form.add(new SwFeedbackPanel("feedback", form));

// On a page: messages outside fenced panels, including session messages after navigation.
add(Sw.Behaviors.feedbackToasts());
```

Both skip the first field error already shown inline. Panels render alerts in the level's variant: `error()` and
`fatal()` destructive, `warn()` warning, `success()` success, `info()` info, and debug messages plain. Override
`SwFeedbackPanel.getVariant(FeedbackMessage)` to show a level differently, for example `info()` plain. Toasts use the
same variants, render message text safely and remain until dismissed.

> **Changed in 0.3.0, not yet released.** In 0.2.0 panels show every level but errors as a plain alert, and an error
> toast colours its whole text; now each level has its [status colour](../guides/theming.md#status-colours), and an
> error toast looks like `Sw.toast(..., ERROR)`. Panel filters and fences work as with Wicket's `FencedFeedbackPanel`; a fenced panel reserves its
container's messages even while hidden. Set up the fences when constructing the page.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-feedback-list` |  |  |
<!-- /styling-hooks -->

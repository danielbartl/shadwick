# Dialog

A modal on the native `<dialog>` element, with the same API as Wicket Oat's `OatDialog`:

```java
SwDialog dialog = new SwDialog("delete", "Delete the project?") {
    @Override
    protected void onConfirm(AjaxRequestTarget target) {
        projects.delete(project);
    }
};
dialog.setDescription("This cannot be undone.");
dialog.setConfirmLabel("Delete").setConfirmVariant(ButtonBehavior.Variant.DESTRUCTIVE);
add(dialog);
add(SwButton.onClick("openDelete", "Delete project", dialog::open));
```

Give it content with `setContent(...)` (id `SwDialog.CONTENT_ID`); its form fields are validated on Confirm, and it
stays open while one has an error. `setTrigger("About")` adds a button that opens it in the browser, without a
request.

> **New in 0.3.0, not yet released.** `setTriggerSize` and `setButtonSize` aren't in 0.2.0; there the buttons always
> have the default size.

`setTriggerSize(ButtonBehavior.Size)` sizes that button, and `setButtonSize(...)` the Cancel and Confirm buttons in the
footer (`DEFAULT`, `EXTRA_SMALL`, `SMALL` or `LARGE`; they hold text, so the square icon sizes are refused).
`SwSheet` and `SwConfirmDialog` inherit both.

The title is a level-2 heading, as a dialog starts an outline of its own. `setHeadingLevel(Integer)` (new in 0.3.0, not
yet released; inherited by `SwSheet` and `SwConfirmDialog`) sets another level, 1 to 6, or `null` for plain text; the
title still names the dialog either way.

## Open on page load

> **New in 0.3.0, not yet released.** `open()` without a target isn't in 0.2.0; there a dialog opens only over Ajax.

`open(target)` opens a dialog from an Ajax request. For a page that should arrive with a dialog already open, such as
a link to `/invoices?edit=42` or the answer to a plain (non-Ajax) request, call `open()` while building the page:

```java
@Override
protected void onInitialize() {
    super.onInitialize();
    add(editDialog);
    if (!getPageParameters().get("edit").isEmpty()) {
        editDialog.open();
    }
}
```

The page then opens it as a modal once it has loaded, with the same focus, fade and closing as `open(target)`.
`SwSheet` and `SwConfirmDialog` inherit it. It needs JavaScript: without it the page loads with the dialog closed.

After a failed Confirm, a Shadwick field shows its input's first error in place, keeping the focus and what was typed.
Any other error - on the form or the dialog, on a field itself rather than its input, or a second one on the same
input - re-renders the form, so a feedback panel or an `SwFormErrors` summary in the content can show it. Session
messages left over from an earlier request don't keep the dialog open.

> **Changed in 0.2.0.** In 0.1.0 an error reported on a field itself, or a second error on its input,
> wasn't shown, and an unrelated session error message kept the dialog open.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-dialog` |  | `data-sw-instant` |
| `sw-dialog-body` |  |  |
| `sw-dialog-body-loading` |  |  |
| `sw-dialog-body-spinner` |  |  |
| `sw-dialog-close` |  |  |
| `sw-dialog-description` |  |  |
| `sw-dialog-footer` |  |  |
| `sw-dialog-form` |  |  |
| `sw-dialog-header` |  |  |
| `sw-dialog-root` |  |  |
| `sw-dialog-title` |  |  |
<!-- /styling-hooks -->

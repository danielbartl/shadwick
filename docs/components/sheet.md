# Sheet

`SwSheet` is a native modal panel with `SwDialog`'s content, validation and open/close API, following OatDrawer's role:

```java
SwSheet settings = new SwSheet("settings", "Project settings") {
    @Override
    protected void onConfirm(AjaxRequestTarget target) {
        service.save(project); // content fields have validated and updated their models
    }
};
settings.setDescription("Edit the project, then save your changes.")
        .setContent(new SettingsPanel(SwSheet.CONTENT_ID, project))
        .setConfirmLabel("Save")
        .setTrigger("Edit project")
        .setSide(SwSheet.Side.END);
add(settings);
```

Render it on `<div wicket:id="settings"></div>`. `Side.END` is the default; `START` and `END` follow text direction,
while `TOP` and `BOTTOM` span the viewport width. The header and footer stay visible while the body scrolls. The
corner close button, Cancel, Escape and backdrop dismiss it. `setFooterVisible(false)` supports informational sheets.

Open it from any Ajax handler with `open(target)`, or use `open(content, target)` for temporary content removed on
close. Re-rendering an open sheet keeps it modal. Invalid fields update in place and keep focus; unconfirmed browser
input is cleared when it closes. Native modality handles the inert background and focus return. The **Overlays**
showcase (`/overlays`) covers confirmations, follow-up questions, nested overlays and all four sheet edges. The landing
page previews a confirmation and an end sheet as browser-only demos.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-sheet` | `data-side` (`bottom`, `end`, `start`, `top`) | `data-sw-instant` |
| `sw-sheet-body` |  |  |
| `sw-sheet-body-content` |  |  |
| `sw-sheet-body-loading` |  |  |
| `sw-sheet-body-spinner` |  |  |
| `sw-sheet-close` |  |  |
| `sw-sheet-description` |  |  |
| `sw-sheet-footer` |  |  |
| `sw-sheet-form` |  |  |
| `sw-sheet-header` |  |  |
| `sw-sheet-title` |  |  |
<!-- /styling-hooks -->

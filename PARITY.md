# Shadwick ↔ Shadleaf attribute parity

Checked on 2026-12-05: Shadleaf 1.2.0 (tag `1.2.0`, commit b3065f5c) against Shadwick 0.3.0-SNAPSHOT (main after
roadmap item S3). Roadmap item S4, re-running O3's audit of 2026-11-29 (Shadleaf 1.1.0, commit dd2e07a, 52 pages and
315 attributes); the gaps became items in [ROADMAP.md](ROADMAP.md). Rows are updated as those items close;
"(0.3.0, O5)" marks what a gap item added.

Method: every "Attributes" table on Shadleaf's 55 component pages (from its `llms.txt`), one row per attribute,
compared with Shadwick's public API (`api-0.1.txt`), sources and skins. Layouts and guides are out of scope. Shadleaf
generates those tables from its templates' `<sl:prop>` declarations, so the 1.2.0 update compared the declarations of
both tags: 1.2.0 added the Code Block, Item and Progress pages, `collapsible variant`, `toaster rich-colors`, and the
`success`, `info` and `warning` variants of `alert` and `badge`.

- **Same**: Shadwick has it (the setter, enum or class named).
- **By design**: Wicket covers it another way: binding (`th:field`), slots (child markup, setters), htmx, Spring
  Data/Security, element choice or ids (caller-owned markup), events.
- **Partial**: some of it; the note says what is missing.
- **Missing**: no way without the application's own CSS or markup.
- "→ O5" names the roadmap item for a gap.

Some Shadleaf tables list a part's attributes under its neighbour's tag (for example a button's under
`sl:input-group-text`); rows keep Shadleaf's tag and the note says so.

## Summary

| Family | Components | Same | By design | Partial | Missing |
| --- | --- | --- | --- | --- | --- |
| Actions | 2 | 9 | 3 | 0 | 0 |
| Forms | 18 | 51 | 8 | 0 | 0 |
| Overlays | 6 | 42 | 14 | 0 | 0 |
| Feedback | 6 | 14 | 2 | 0 | 0 |
| Data | 5 | 67 | 16 | 0 | 0 |
| Application shell | 6 | 34 | 14 | 0 | 0 |
| Disclosure | 3 | 15 | 3 | 0 | 0 |
| Display | 9 | 26 | 6 | 1 | 0 |
| **All** | **55** | **258** | **66** | **1** | **0** |

325 attributes in all. Pages without props of their own: Label, Textarea, Progress, Application shell, Site Header,
Kbd.

## Actions

### Button

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:button> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `ButtonBehavior.setVariant` / `SwButton` | Same |  |
| `<sl:button> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm… | `ButtonBehavior.Size` (all eight, 0.2.0) | Same |  |
| `<sl:button> as` | `button`, `a`, `label` | `ButtonBehavior` on any `<button>`, `<a>` or `<label>` | By design | Wicket markup owns the element |
| `<sl:button> type` | `button`, `submit`, `reset` | `SwButton` (`type="button"`), `SwSubmitButton` | Same |  |
| `<sl:button> disabled` | boolean | `setEnabled(false)` | By design | disabled links lose `href` |
| `<sl:button> loading` | boolean | `SwButton`/`SwSubmitButton.setLoading` (0.3.0, L4); `setBusyIndicator` during Ajax | Same |  |

### Theme Toggle

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:theme-toggle> as` | `menu`, `button` | `SwModeToggle.setPresentation(MENU/BUTTON)` | Same |  |
| `<sl:theme-toggle> id` | string | Wicket markup ids | By design |  |
| `<sl:theme-toggle> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `SwModeToggle.setVariant` | Same |  |
| `<sl:theme-toggle> size` | `icon`, `icon-xs`, `icon-sm`, `icon-lg` | `SwModeToggle.setSize` (icon sizes; 0.3.0, O5) | Same |  |
| `<sl:theme-toggle> side` | `top`, `right`, `bottom`, `left` | `SwModeToggle.setSide` | Same |  |
| `<sl:theme-toggle> align` | `start`, `center`, `end` | `SwModeToggle.setAlign` | Same |  |

## Forms

### Field

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:field> orientation` | `vertical`, `horizontal`, `responsive` | `BaseSwField.setOrientation` (0.2.0) | Same |  |
| `<sl:field> for` | string | the field wires its own input | By design |  |
| `<sl:field> depends-on` | string | form validators report on the component they choose | By design |  |
| `<sl:field-label> depends-on` | string | as above | By design |  |
| `<sl:field-legend> variant` | `legend`, `label` | `SwFieldset.setLegendVariant` (0.3.0, O6) | Same |  |

### Form

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:form> validate` | string | `AjaxFormValidatingBehavior` / Ajax field updates | By design | no htmx |

### Form errors

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:form-errors> show` | `global`, `all` | `SwFormErrors.setShow` | Same |  |
| `<sl:form-errors> title` | string | `SwFormErrors.setTitle` | Same |  |
| `<sl:form-errors> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwFormErrors.setHeadingLevel` | Same |  |
| `<sl:form-errors> autofocus` | boolean | `SwFormErrors.setAutofocus` | Same |  |

### Label

No props of its own: every attribute passes through. Shadwick: caller markup.

### Input

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:input> type` | `text`, `email`, `password`, `number`, `search`, `tel… | `SwTextField`, `SwEmailField`, `SwPasswordField`, `SwNumberField`, `SwSearchField`, `SwTelField`, `SwUrlField`, `SwDateField`, `SwDateTimeLocalField`, `SwMonthField`, `SwWeekField`, `SwTimeField` | Same |  |

### Input Group

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:input-group> align` | `inline-start`, `inline-end`, `block-start`, `block-end` | `InputGroupAddonBehavior.setAlign`; fields: `setPrefix`/`setSuffix` | Same |  |
| `<sl:input-group> border` | boolean | `InputGroupAddonBehavior.setBorder` | Same |  |
| `<sl:input-group-text> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `InputGroupButtonBehavior.setVariant` | Same | Shadleaf's table lists the button's attributes under this tag |
| `<sl:input-group-text> size` | `xs`, `sm`, `icon-xs`, `icon-sm` | `InputGroupButtonBehavior.setSize` | Same |  |
| `<sl:input-group-input> type` | `text`, `email`, `password`, `number`, `search`, `tel… | the `Sw*Field` classes above | By design |  |

### Textarea

No props of its own: every attribute passes through. Shadwick: caller markup.

### Select

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:select> size` | `sm`, `default` | `SwSelect.setSize` | Same |  |
| `<sl:select> placeholder` | string | `SwSelect.setPlaceholder` | Same |  |
| `<sl:select-item> label` | string | `SwSelect.setGroup` | Same | group headings |

### Select (Native)

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:native-select> size` | `sm`, `default` | `SwDropdownChoice.setSize` (0.3.0, O1) | Same |  |

### Combobox

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:combobox> placeholder` | string | `SwCombobox.setPlaceholder` | Same |  |
| `<sl:combobox> multiple` | boolean | `SwMultiCombobox` | Same |  |
| `<sl:combobox> show-clear` | boolean | `setShowClear` | Same |  |
| `<sl:combobox> show-trigger` | boolean | `SwCombobox.setShowTrigger` (0.3.0, O6) | Same |  |
| `<sl:combobox> auto-highlight` | boolean | `setAutoHighlight` | Same |  |
| `<sl:combobox> empty` | string | `setEmpty` | Same |  |
| `<sl:combobox> search-url` | string | `setChoices(query -> ...)` (Wicket callback) / `ComboboxBehavior.setSearchUrl` | Same |  |
| `<sl:combobox-item> label` | string | `setGroup` | Same | group headings |

### Checkbox

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:checkbox> indeterminate` | boolean | `SwCheckBox.setIndeterminate` (0.2.0) | Same |  |

### Radio Group

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:radio-group> orientation` | `vertical`, `horizontal` | `SwRadioChoice.setInline` | Same |  |

### Switch

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:switch> size` | `sm`, `default` | `SwSwitch.setSize` | Same |  |

### Toggle

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:toggle> variant` | `default`, `outline` | `SwToggle.setVariant` | Same |  |
| `<sl:toggle> size` | `sm`, `default`, `lg` | `SwToggle.setSize` | Same |  |

### Toggle Group

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:toggle-group> type` | `single`, `multiple` | `SwToggleChoice` / `SwToggleMultipleChoice` | Same |  |
| `<sl:toggle-group> variant` | `default`, `outline` | `setVariant` | Same |  |
| `<sl:toggle-group> size` | `sm`, `default`, `lg` | `setSize` | Same |  |
| `<sl:toggle-group> spacing` | `0`, `1`, `2`, `3`, `4` | `setSpacing` | Same |  |
| `<sl:toggle-group> orientation` | `horizontal`, `vertical` | `setOrientation` | Same |  |
| `<sl:toggle-group> name` | string | Wicket input names | By design |  |
| `<sl:toggle-group> disabled` | boolean | `setEnabled(false)` | By design |  |

### Calendar

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:calendar> caption-layout` | `label`, `dropdown`, `dropdown-months`, `dropdown-years` | `BaseSwCalendar`/`CalendarBehavior` `setCaption` | Same |  |
| `<sl:calendar> number-of-months` | number | `BaseSwCalendar`/`CalendarBehavior` `setNumberOfMonths` | Same |  |
| `<sl:calendar> show-outside-days` | boolean | `BaseSwCalendar`/`CalendarBehavior` `setShowOutsideDays` | Same |  |
| `<sl:calendar> show-week-number` | boolean | `BaseSwCalendar`/`CalendarBehavior` `setShowWeekNumber` | Same |  |
| `<sl:calendar> week-starts-on` | number | `BaseSwCalendar`/`CalendarBehavior` `setWeekStartsOn` | Same |  |
| `<sl:calendar> default-month` | string | `BaseSwCalendar`/`CalendarBehavior` `setDefaultMonth` | Same |  |
| `<sl:calendar> start-month` | string | `BaseSwCalendar`/`CalendarBehavior` `setStartMonth` | Same |  |
| `<sl:calendar> end-month` | string | `BaseSwCalendar`/`CalendarBehavior` `setEndMonth` | Same |  |
| `<sl:calendar> disabled-dates` | string | `BaseSwCalendar`/`CalendarBehavior` `setDisabledDates` | Same |  |

### Date Picker

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:date-picker> placeholder` | string | `setPlaceholder` | Same |  |
| `<sl:date-picker> format` | `short`, `medium`, `long`, `full` | `setFormat(FormatStyle)` | Same |  |
| `<sl:date-picker> popover-id` | string | Wicket markup ids | By design |  |

### File Upload

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:file-upload> multiple` | boolean | `setMultiple` | Same |  |
| `<sl:file-upload> accept` | string | `setAccept` | Same |  |
| `<sl:file-upload> max-size` | string | `setMaxFileSize(Bytes)` | Same |  |
| `<sl:file-upload> level` | number | `SwFileDropzone.setHeadingLevel` (0.3.0, O7) | Same |  |
| `<sl:file-upload> previews` | boolean | `SwFileDropzone.setPreviews` (0.2.0) | Same |  |
| `<sl:file-upload> layout` | `list`, `grid` | `SwFileDropzone.setLayout` (0.2.0) | Same |  |
| `<sl:file-upload> browse-label` | string | `SwFileDropzone.setBrowseLabel` (0.3.0, O6); resources by default | Same |  |

## Overlays

### Dialog

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:dialog> id` | string | Wicket markup ids; `open(target)`/`close(target)` | By design |  |
| `<sl:dialog> open` | boolean | `SwDialog.open()` for a full render (0.3.0, O8), `open(target)` over Ajax | Same | needs JavaScript, as Shadleaf's |
| `<sl:dialog> show-close-button` | boolean | `setCloseButton` | Same |  |
| `<sl:dialog-header> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwDialog.setHeadingLevel` (0.3.0, O7) | Same |  |
| `<sl:dialog-description> load-error` | `toast`, `inline` | Ajax error handling | By design | htmx-specific |
| `<sl:dialog-footer> show-close-button` | boolean | footer Cancel (`setCancelLabel`, `setFooterVisible`) | Same |  |

### Alert Dialog

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:alert-dialog> id` | string | Wicket markup ids; `open(target)`/`close(target)` | By design |  |
| `<sl:alert-dialog> size` | `default`, `sm` | `SwConfirmDialog.setSize` (0.2.0) | Same |  |
| `<sl:alert-dialog> open` | boolean | `SwConfirmDialog.open()` for a full render (0.3.0, O8), `open(target)` over Ajax | Same | needs JavaScript, as Shadleaf's |
| `<sl:alert-dialog-header> variant` | `default`, `destructive` | `setIconVariant` (0.2.0) | Same |  |
| `<sl:alert-dialog-title> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwConfirmDialog.setHeadingLevel` (0.3.0, O7) | Same |  |
| `<sl:alert-dialog-description> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `setConfirmVariant` | Same | Shadleaf lists the action button's attributes under this tag |
| `<sl:alert-dialog-description> size` | `xs`, `sm`, `default`, `lg` | `setButtonSize` (0.3.0, O5) | Same | Shadleaf lists the action button's attributes under this tag |

### Sheet

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:sheet> id` | string | Wicket markup ids; `open(target)`/`close(target)` | By design |  |
| `<sl:sheet> side` | `top`, `right`, `bottom`, `left` | `SwSheet.setSide(START/END/TOP/BOTTOM)` | Same |  |
| `<sl:sheet> open` | boolean | `SwSheet.open()` for a full render (0.3.0, O8), `open(target)` over Ajax | Same | needs JavaScript, as Shadleaf's |
| `<sl:sheet> show-close-button` | boolean | `setCloseButton` | Same |  |
| `<sl:sheet-header> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwSheet.setHeadingLevel` (0.3.0, O7) | Same |  |
| `<sl:sheet-description> load-error` | `toast`, `inline` | Ajax error handling | By design | htmx-specific |
| `<sl:sheet-footer> show-close-button` | boolean | footer Cancel | Same |  |

### Popover

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:popover> id` | string | Wicket markup ids | By design |  |
| `<sl:popover-trigger> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `SwPopover.setTriggerVariant` | Same |  |
| `<sl:popover-trigger> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm… | `SwPopover.setTriggerSize` (0.3.0, O5) | Same |  |
| `<sl:popover-content> side` | `top`, `right`, `bottom`, `left` | `SwPopover.setSide` | Same |  |
| `<sl:popover-content> align` | `start`, `center`, `end` | `SwPopover.setAlign` | Same |  |
| `<sl:popover-header> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwPopover.setHeadingLevel` (0.3.0, O7) | Same | default level 2; `null` for Shadleaf's plain title |
| `<sl:popover-description> sl-popover-close` | the popover, or anything inside it (it bubbles) | `SwPopover.close(target)` | Same | an event in Shadleaf's table |
| `<sl:popover-description> toggle` | the popover (the browser's own) | native `toggle` event | Same | an event in Shadleaf's table |

### Dropdown Menu

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:dropdown-menu> id` | string | Wicket markup ids | By design |  |
| `<sl:dropdown-menu-trigger> as` | `button`, `sidebar-menu-button`, `sidebar-menu-action` | `DropdownMenuBehavior` on caller markup (button, sidebar menu button or action) | By design |  |
| `<sl:dropdown-menu-trigger> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `SwDropdown.setTriggerVariant` | Same |  |
| `<sl:dropdown-menu-trigger> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm… | `SwDropdown.setTriggerSize` (0.3.0, O5) | Same |  |
| `<sl:dropdown-menu-trigger> tooltip` | string | `TooltipBehavior` (label mode) / sidebar hints | Same |  |
| `<sl:dropdown-menu-trigger> show-on-hover` | boolean | `SidebarActionBehavior.setShowOnHover` | Same |  |
| `<sl:dropdown-menu-content> side` | `top`, `right`, `bottom`, `left` | `setSide` | Same |  |
| `<sl:dropdown-menu-content> align` | `start`, `center`, `end` | `setAlign` | Same |  |
| `<sl:dropdown-menu-item> as` | `button`, `a` | `DropdownMenuItemBehavior` on a button or link | By design |  |
| `<sl:dropdown-menu-item> variant` | `default`, `destructive` | `DropdownMenuItemBehavior.Variant.DESTRUCTIVE` | Same |  |
| `<sl:dropdown-menu-item> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:dropdown-menu-item> inset` | boolean | `DropdownMenuItemBehavior.setInset` | Same |  |
| `<sl:dropdown-menu-item> disabled` | boolean | `setEnabled(false)` (skipped by the arrow keys) | Same |  |
| `<sl:dropdown-menu-checkbox-item> checked` | boolean | `Sw.Behaviors.dropdownMenuCheckboxItem(model)` | Same |  |
| `<sl:dropdown-menu-checkbox-item> as` | `button`, `a` | `DropdownMenuItemBehavior` on a button or link | By design |  |
| `<sl:dropdown-menu-checkbox-item> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:dropdown-menu-checkbox-item> inset` | boolean | `DropdownMenuItemBehavior.setInset` | Same |  |
| `<sl:dropdown-menu-checkbox-item> disabled` | boolean | `setEnabled(false)` (skipped by the arrow keys) | Same |  |
| `<sl:dropdown-menu-radio-group> checked` | boolean | `Sw.Behaviors.dropdownMenuRadioItem(model)` | Same | Shadleaf lists the radio item's attributes under the group |
| `<sl:dropdown-menu-radio-group> as` | `button`, `a` | `DropdownMenuItemBehavior` on a button or link | By design |  |
| `<sl:dropdown-menu-radio-group> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:dropdown-menu-radio-group> inset` | boolean | `DropdownMenuItemBehavior.setInset` | Same |  |
| `<sl:dropdown-menu-radio-group> disabled` | boolean | `setEnabled(false)` (skipped by the arrow keys) | Same |  |
| `<sl:dropdown-menu-label> inset` | boolean | `Sw.Behaviors.dropdownMenuLabel().setInset(true)` (0.3.0, O5) | Same |  |

### Tooltip

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:tooltip> mode` | `description`, `label` | `TooltipBehavior.setMode` | Same |  |
| `<sl:tooltip> delay` | number | `TooltipBehavior.setDelay(Duration)` | Same |  |
| `<sl:tooltip-content> side` | `top`, `right`, `bottom`, `left` | `TooltipBehavior.setPlacement` (logical LEFT/RIGHT) | Same |  |
| `<sl:tooltip-content> align` | `start`, `center`, `end` | `TooltipBehavior.setAlign` (0.3.0, O9) | Same |  |

## Feedback

### Alert

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:alert> variant` | `default`, `destructive`, `success`, `info`, `warning` | `AlertBehavior.setVariant` (status variants: 0.3.0, T1) | Same | status variants added in Shadleaf 1.2.0 |
| `<sl:alert-title> level` | `1`, `2`, `3`, `4`, `5`, `6` | caller markup (`sw-alert-title` on any heading) | By design |  |

### Toast

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:toaster> id` | string | one toaster per page, created by the script | By design |  |
| `<sl:toaster> position` | `top-left`, `top-center`, `top-right`, `bottom-left`, `bo… | `ShadwickSettings.setToastPosition` (0.2.0) | Same |  |
| `<sl:toaster> duration` | number | `ShadwickSettings.setToastDuration` (0.3.0, L4); per toast `Duration` | Same | feedback-message toasts stay until dismissed |
| `<sl:toaster> visible-toasts` | number | `ShadwickSettings.setVisibleToasts` (0.2.0) | Same |  |
| `<sl:toaster> rich-colors` | boolean | `ShadwickSettings.setToastRichColors` (0.3.0, T1) | Same | Added in Shadleaf 1.2.0; app-wide, feedback toasts included |
| `<sl:toast> title` | string | `Sw.toast(..., title)` | Same |  |
| `<sl:toast> description` | string | the toast message | Same |  |
| `<sl:toast> variant` | `default`, `success`, `info`, `warning`, `error` | `ToastBehavior.Variant` | Same |  |
| `<sl:toast> duration` | number | `Sw.toast(..., Duration)` | Same |  |

### Progress

Added in Shadleaf 1.2.0. No props of its own: `value` and `max` are the native element's. Shadwick: `SwProgress(id,
value, max)` and `Sw.Behaviors.progress()`; the look follows Shadleaf 1.2.0 (0.3.0, S1).

### Skeleton

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:skeleton> shape` | `line`, `circle` | `SkeletonBehavior.Shape` (LINE, BOX, CIRCLE) | Same |  |

### Spinner

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:spinner> size` | number | `SwSpinner.setSize` (from `SwIcon`, 0.2.0) | Same |  |

### Empty

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:empty> border` | boolean | `SwEmptyState.setBorder` (0.2.0) | Same |  |
| `<sl:empty-header> variant` | `default`, `icon` | `SwEmptyState.setMedia` (default, 0.3.0, L5) / `setIcon` (icon) | Same |  |
| `<sl:empty-title> level` | `1`, `2`, `3`, `4`, `5`, `6` | `SwEmptyState.setHeadingLevel` (0.3.0, O7) | Same | default `<h3>`; `null` for a paragraph |

## Data

### Table

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:table> th:page` | object | Wicket `IDataProvider` / `SwDataTable` | By design | Spring Data |
| `<sl:table> qualifier` | string | `TableQuery` qualifiers | Same |  |
| `<sl:table> sticky-first-column` | boolean | `setStickyFirstColumn` | Same |  |
| `<sl:table> size` | `default`, `sm` | `TableBehavior.Size` | Same |  |
| `<sl:table-head> sort` | string | sortable columns (`SwHeadersToolbar`) | Same |  |
| `<sl:table-head> align` | `start`, `center`, `end` | column alignment (`data-align`) | Same |  |
| `<sl:table-empty> colspan` | number | `setEmptyState` (spans the visible columns) | Same |  |
| `<sl:table-select-all> name` | string | `SwSelectionColumn` | By design |  |
| `<sl:table-selection-count> for` | string | `SwSelectionColumn` bulk bar | Same |  |

### Pagination

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:pagination> th:page` | object | Wicket `IPageable` | By design | Spring Data |
| `<sl:pagination> current` | number | `SwPagination` factory | Same |  |
| `<sl:pagination> total` | number | `SwPagination` factory | Same |  |
| `<sl:pagination> siblings` | number | `SwPagingNavigator.setSiblings` | Same |  |
| `<sl:pagination> qualifier` | string | `TableQuery` qualifiers | Same |  |
| `<sl:pagination-content> active` | boolean | set by the navigator | By design |  |
| `<sl:pagination-content> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm`, `icon-lg` | `SwPagingNavigator.setSize` (0.3.0, L5); `paginationLink().setSize` | Same | one size for all links: page numbers get the matching icon size |
| `<sl:pagination-content> disabled` | boolean | set by the navigator | By design |  |
| `<sl:pagination-previous> disabled` | boolean | set by the navigator | By design |  |
| `<sl:pagination-next> disabled` | boolean | set by the navigator | By design |  |
| `<sl:pagination-ellipsis> th:page` | object | Wicket `IPageable` | By design | Shadleaf lists the summary's attributes under this tag |
| `<sl:pagination-ellipsis> format` | `range`, `page` | `SwPaginationSummary.Format` | Same |  |
| `<sl:pagination-size> th:page` | object | Wicket `IPageable` | By design |  |
| `<sl:pagination-size> sizes` | string | `SwPaginationSize.setSizes` | Same |  |
| `<sl:pagination-size> qualifier` | string | `TableQuery` qualifiers | Same |  |
| `<sl:pagination-size> id` | string | Wicket markup ids | By design |  |

### Query params

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:query-params> except` | string | `SwQueryParameters` takes the `PageParameters` to copy | By design |  |
| `<sl:query-params> qualifier` | string | `TableQuery` qualifiers | Same |  |

### Month view

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:month-view> month` | string | `SwMonthView` constructor month model | Same |  |
| `<sl:month-view> month-param` | string | `SwMonthView` `setMonthParameter` | Same |  |
| `<sl:month-view> day-href` | string | `SwMonthView` `setDayPage` | Same |  |
| `<sl:month-view> today` | string | `SwMonthView` `setToday` | Same |  |
| `<sl:month-view> show-outside-days` | boolean | `SwMonthView` `setShowOutsideDays` | Same |  |
| `<sl:month-view> show-week-number` | boolean | `SwMonthView` `setShowWeekNumber` | Same |  |
| `<sl:month-view> nav-size` | `default`, `icon-xs`, `icon-sm`, `icon`, `icon-lg` | `SwMonthView` `setNavSize` | Same |  |
| `<sl:month-view> week-starts-on` | number | `SwMonthView` `setWeekStartsOn` | Same |  |

### Chart

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:chart> th:data` | object | the data model + extractors | By design |  |
| `<sl:chart> label` | string | `SwChart` `setTitle` | Same |  |
| `<sl:chart> margin` | number | `SwChart` `setPlotMargin` (0.2.0) | Same |  |
| `<sl:chart> time-zone` | string | `SwChart` `setTimeZone` | Same |  |
| `<sl:chart-grid> vertical` | boolean | `SwChart` `setShowCategoryGrid` (0.2.0) | Same |  |
| `<sl:chart-grid> horizontal` | boolean | `SwChart` `setShowGrid` | Same |  |
| `<sl:chart-x-axis> key` | string | category extractor | By design |  |
| `<sl:chart-x-axis> format` | `number`, `integer`, `compact`, `percent`, `currency`, `d… | `SwChart` `setAxisCategoryFormat` | Same |  |
| `<sl:chart-x-axis> currency` | string | `SwChart` `setAxisCurrency` | Same |  |
| `<sl:chart-x-axis> tick-margin` | number | `SwChart` `setCategoryTickMargin` (0.2.0) | Same |  |
| `<sl:chart-x-axis> min-tick-gap` | number | `SwChart` `setMinCategoryTickGap` | Same |  |
| `<sl:chart-y-axis> format` | `number`, `integer`, `compact`, `percent`, `currency`, `d… | `SwChart` `setAxisValueFormat` | Same |  |
| `<sl:chart-y-axis> currency` | string | `SwChart` `setAxisCurrency` | Same |  |
| `<sl:chart-y-axis> tick-margin` | number | `SwChart` `setValueTickMargin` (0.2.0) | Same |  |
| `<sl:chart-y-axis> tick-count` | number | `SwChart` `setValueTickCount` | Same |  |
| `<sl:chart-tooltip> indicator` | `dot`, `line`, `dashed` | `SwChart` `setTooltipIndicator` | Same |  |
| `<sl:chart-tooltip> cursor` | boolean | `SwChart` `setShowTooltipCursor` | Same |  |
| `<sl:chart-tooltip> hide-label` | boolean | `SwChart` `setShowTooltipLabel(false)` | Same |  |
| `<sl:chart-tooltip> hide-indicator` | boolean | `SwChart` `setShowTooltipIndicator(false)` | Same |  |
| `<sl:chart-tooltip> label-key` | string | `SwChart` `setTooltipLabel` | Same |  |
| `<sl:chart-tooltip> label-format` | `number`, `integer`, `compact`, `percent`, `currency`, `d… | `SwChart` `setTooltipLabelFormat` | Same |  |
| `<sl:chart-tooltip> value-format` | `number`, `integer`, `compact`, `percent`, `currency`, `d… | `SwChart` `setTooltipValueFormat` | Same |  |
| `<sl:chart-tooltip> currency` | string | `SwChart` `setTooltipCurrency` | Same |  |
| `<sl:chart-legend> vertical-align` | `bottom`, `top` | `SwChart` `setLegendPosition` | Same |  |
| `<sl:chart-bar> key` | string | `ChartSeries` value extractor | By design |  |
| `<sl:chart-bar> label` | string | `ChartSeries` label model | Same |  |
| `<sl:chart-bar> color` | string | `ChartSeries.setColor` | Same |  |
| `<sl:chart-bar> color-dark` | string | `ChartSeries.setColors(light, dark)` | Same |  |
| `<sl:chart-bar> radius` | string | `ChartSeries.setBarRadius` | Same |  |
| `<sl:chart-bar> stack` | string | `ChartSeries.setStack` | Same |  |
| `<sl:chart-line> key` | string | `ChartSeries` value extractor | By design |  |
| `<sl:chart-line> label` | string | `ChartSeries` label model | Same |  |
| `<sl:chart-line> color` | string | `ChartSeries.setColor` | Same |  |
| `<sl:chart-line> color-dark` | string | `ChartSeries.setColors(light, dark)` | Same |  |
| `<sl:chart-line> curve` | `monotone`, `natural`, `linear`, `step`, `step-before… | `ChartSeries.setCurve` | Same |  |
| `<sl:chart-line> dots` | boolean | `ChartSeries.setDots` | Same |  |
| `<sl:chart-line> dashed` | boolean | `ChartSeries.setDashed` | Same |  |
| `<sl:chart-line> join` | string | `ChartSeries.setJoin` | Same |  |
| `<sl:chart-line> stroke-width` | number | `ChartSeries.setStrokeWidth` | Same |  |
| `<sl:chart-area> key` | string | `ChartSeries` value extractor | By design |  |
| `<sl:chart-area> label` | string | `ChartSeries` label model | Same |  |
| `<sl:chart-area> color` | string | `ChartSeries.setColor` | Same |  |
| `<sl:chart-area> color-dark` | string | `ChartSeries.setColors(light, dark)` | Same |  |
| `<sl:chart-area> curve` | `natural`, `monotone`, `linear`, `step`, `step-before… | `ChartSeries.setCurve` | Same |  |
| `<sl:chart-area> stack` | string | `ChartSeries.setStack` | Same |  |
| `<sl:chart-area> dashed` | boolean | `ChartSeries.setDashed` | Same |  |
| `<sl:chart-area> join` | string | `ChartSeries.setJoin` | Same |  |
| `<sl:chart-area> fill-opacity` | number | `ChartSeries.setFillOpacity` | Same |  |

## Application shell

### Application shell

No props of its own: every attribute passes through. A guide page, not a component.

### Sidebar

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:sidebar-provider> state` | `expanded`, `collapsed` | `SidebarProviderBehavior.setRememberState(false)` + `setDefaultState` | Same |  |
| `<sl:sidebar-provider> default-state` | `expanded`, `collapsed` | `setDefaultState` | Same |  |
| `<sl:sidebar> id` | string | Wicket markup ids | By design |  |
| `<sl:sidebar> side` | `left`, `right` | `SidebarBehavior.Side` (START/END) | Same |  |
| `<sl:sidebar> placement` | `sidebar`, `header` | `setPlacement` | Same |  |
| `<sl:sidebar> variant` | `sidebar`, `floating`, `inset` | `setVariant` | Same |  |
| `<sl:sidebar> collapsible` | `offcanvas`, `icon`, `none` | `setCollapsible` | Same |  |
| `<sl:sidebar-trigger> for` | string | `new SwSidebarTrigger(id, sidebar)` | By design |  |
| `<sl:sidebar-trigger> variant` | `default`, `outline`, `ghost`, `destructive`, | `SwSidebarTrigger.setVariant` (0.3.0, O10) | Same |  |
| `<sl:sidebar-trigger> size` | `icon`, `icon-xs`, `icon-sm`, `icon-lg` | `SwSidebarTrigger.setSize` (0.3.0, O10) | Same |  |
| `<sl:sidebar-inset> id` | string | Wicket markup ids; `SwSkipLink` target | By design |  |
| `<sl:sidebar-header> panel-only` | boolean | `data-panel-only` (as `SwAppLayout` sets it in header placement) | Same |  |
| `<sl:sidebar-content> panel-only` | boolean | `MenuItem.withPanelOnly` | Same |  |
| `<sl:sidebar-separator> id` | string | Wicket markup ids | By design | Shadleaf lists the group's attributes under this tag |
| `<sl:sidebar-separator> panel-only` | boolean | `MenuItem.withPanelOnly` on the group | Same |  |
| `<sl:sidebar-separator> collapsible` | boolean | `MenuItem.withCollapsible` (0.3.0, O10) | Same |  |
| `<sl:sidebar-separator> open` | boolean | open around the current page; `setGroupsOpen` | Same |  |
| `<sl:sidebar-separator> icon-hidden` | boolean | `MenuItem.withIconHidden` (0.3.0, O10) | Same |  |
| `<sl:sidebar-group-label> as` | `button`, `a` | `newGroupAction` | Same | group action |
| `<sl:sidebar-group-label> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:sidebar-group-content> id` | string | Wicket markup ids | By design | Shadleaf lists the menu item's attributes under this tag |
| `<sl:sidebar-group-content> collapsible` | boolean | `MenuItem.submenu` / `withChildren` | Same |  |
| `<sl:sidebar-group-content> open` | boolean | open around the current page | Same |  |
| `<sl:sidebar-group-content> panel-only` | boolean | `MenuItem.withPanelOnly` | Same |  |
| `<sl:sidebar-menu-button> as` | `a`, `button` | links; actions via `newMenuAction` | By design |  |
| `<sl:sidebar-menu-button> active` | boolean | `isCurrentPage` (`aria-current`) | Same |  |
| `<sl:sidebar-menu-button> variant` | `default`, `outline` | `MenuItem.withVariant` (0.3.0, O10) | Same |  |
| `<sl:sidebar-menu-button> size` | `default`, `sm`, `lg` | `MenuItem.withSize`, `SwSidebar.setSize` (0.3.0, O10) | Same |  |
| `<sl:sidebar-menu-button> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:sidebar-menu-button> disabled` | boolean | `MenuItem.withDisabled` (0.3.0, O10) | Same |  |
| `<sl:sidebar-menu-button> tooltip` | string | automatic label tooltips in the icon rail | Same |  |
| `<sl:sidebar-menu-action> as` | `button`, `a` | `newMenuAction` returns any component | By design |  |
| `<sl:sidebar-menu-action> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:sidebar-menu-action> show-on-hover` | boolean | `SidebarActionBehavior.setShowOnHover` | Same |  |
| `<sl:sidebar-menu-badge> label` | string | `MenuItem.withBadgeLabel` (0.3.0, O10) | Same |  |
| `<sl:sidebar-menu-sub> collapsible` | boolean | `MenuItem.withChildren` (sibling disclosure) | Same |  |
| `<sl:sidebar-menu-sub> open` | boolean | open around the current page | Same |  |
| `<sl:sidebar-menu-sub-item> as` | `a`, `button` | links | By design |  |
| `<sl:sidebar-menu-sub-item> active` | boolean | `isCurrentPage` | Same |  |
| `<sl:sidebar-menu-sub-item> size` | `sm`, `md` | `MenuItem.withSize(SMALL)` (0.3.0, O10) | Same |  |
| `<sl:sidebar-menu-sub-item> type` | `button`, `submit`, `reset` | the caller's button | By design |  |
| `<sl:sidebar-menu-sub-item> disabled` | boolean | `MenuItem.withDisabled` (0.3.0, O10) | Same |  |

### Site Header

No props of its own: every attribute passes through. Shadwick: caller markup.

### User Menu

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:user-menu> placement` | `sidebar`, `header` | `SwUserMenu.setPlacement` | Same |  |
| `<sl:user-menu> id` | string | Wicket markup ids | By design |  |
| `<sl:user-menu> side` | `top`, `right`, `bottom`, `left` | `setSide` | Same |  |
| `<sl:user-menu> align` | `start`, `center`, `end` | `setAlign` | Same |  |

### Breadcrumb

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:breadcrumb> id` | string | Wicket markup ids | By design |  |

### Skip Link

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:skip-link> for` | string | `new SwSkipLink(id, target)` | Same |  |

## Disclosure

### Tabs

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:tabs> id` | string | Wicket markup ids | By design |  |
| `<sl:tabs> active` | string | `SwTabs.setSelectedTab` | Same |  |
| `<sl:tabs> orientation` | `horizontal`, `vertical` | `setOrientation` | Same |  |
| `<sl:tabs> activation-mode` | `automatic`, `manual` | `setActivation` | Same |  |
| `<sl:tabs-list> variant` | `default`, `line` | `setVariant(LINE)` | Same |  |
| `<sl:tabs-trigger> tab` | string | tabs are list items (index) | By design |  |
| `<sl:tabs-trigger> disabled` | boolean | `isTabEnabled` hook | Same |  |
| `<sl:tabs-content> tab` | string | tabs are list items (index) | By design |  |

### Accordion

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:accordion> type` | `single`, `multiple` | `SwAccordion.setExclusive` | Same |  |
| `<sl:accordion> name` | string | `AccordionBehavior.setName` (generated by `SwAccordion`) | Same |  |
| `<sl:accordion-item> open` | boolean | `setOpenItems` | Same |  |
| `<sl:accordion-item> disabled` | boolean | `setEnabled(false)` on the item | Same |  |
| `<sl:accordion-trigger> level` | `1`, `2`, `3`, `4`, `5`, `6` | `setHeadingLevel` | Same |  |

### Collapsible

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:collapsible> open` | boolean | `SwCollapsible.setOpen` | Same |  |
| `<sl:collapsible> disabled` | boolean | `setEnabled(false)` | Same |  |
| `<sl:collapsible> variant` | `default`, `panel` | `SwCollapsible.setVariant(CollapsibleBehavior.Variant)` | Same | Added in 0.3.0 (Shadleaf 1.2.0) |
| `<sl:collapsible-trigger> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | `setTriggerVariant` | Same | `setVariant` until 0.2.0 |
| `<sl:collapsible-trigger> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm… | `setTriggerSize` | Same | `setSize` until 0.2.0 |

## Display

### Card

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:card> size` | `default`, `sm` | `CardBehavior.Size` | Same |  |
| `<sl:card-header> border` | boolean | `data-border` on `sw-card-header` (documented in 0.3.0, O11) | Same |  |
| `<sl:card-title> level` | `1`, `2`, `3`, `4`, `5`, `6` | caller markup (any heading) | By design |  |
| `<sl:card-description> border` | boolean | `data-border` on `sw-card-footer` (documented in 0.3.0, O11) | Same | Shadleaf lists the footer's attribute under this tag |

### Item

Added in 0.3.0 (Shadleaf 1.2.0). Parts without props of their own (content, description, actions, header, footer,
separator) are classes in caller markup and slots on `SwItem` / `SwItemGroup`.

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:item> variant` | `default`, `outline`, `muted` | `ItemBehavior.Variant`, `SwItem`/`SwItemGroup.setVariant` | Same |  |
| `<sl:item> size` | `default`, `sm`, `xs` | `ItemBehavior.Size`, `setSize` | Same |  |
| `<sl:item> as` | `div`, `a` | `setLink`/`setOnClick`, `<a class="sw-item-link">` in the title | By design | the title's link covers the item, so actions stay buttons |
| `<sl:item-media> variant` | `default`, `icon`, `image` | `ItemMediaBehavior.Variant`, `setIcon`/`setImage`/`setMediaVariant` | Same |  |
| `<sl:item-title> level` | `1`–`6` | `ItemTitleBehavior.setHeadingLevel`, `setHeadingLevel` | Same |  |
| `<sl:item-group> layout` | `list`, `grid` | `ItemGroupBehavior.Layout`, `SwItemGroup.setLayout` | Same | separators: `setSeparators(true)` |

### Attachment

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:attachment> state` | `idle`, `uploading`, `processing`, `error`, `done` | `AttachmentBehavior.State` | Same |  |
| `<sl:attachment> size` | `default`, `sm`, `xs` | `AttachmentBehavior.Size` | Same |  |
| `<sl:attachment> orientation` | `horizontal`, `vertical` | `setOrientation` | Same |  |
| `<sl:attachment> full-width` | boolean | `setFullWidth` | Same |  |
| `<sl:attachment-media> variant` | `icon`, `image` | `setIcon` / `setImageUrl` | Same |  |
| `<sl:attachment-content> variant` | `default`, `outline`, `ghost`, `destructive`, `secondary… | caller actions (`setActions`, `ButtonBehavior`) | By design | Shadleaf lists the action's attributes under this tag |
| `<sl:attachment-content> size` | `xs`, `sm`, `default`, `lg`, `icon`, `icon-xs`, `icon-sm… | caller actions | By design |  |
| `<sl:attachment-content> as` | `button`, `a` | caller actions | By design |  |
| `<sl:attachment-trigger> as` | `button`, `a` | `setLink` / `setPreview` | Same |  |
| `<sl:attachment-group> layout` | `row`, `grid` | `AttachmentGroupBehavior.setLayout` | Same |  |
| `<sl:attachment-group> label` | string | `setLabel` | Same |  |

### Badge

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:badge> variant` | `default`, `secondary`, `destructive`, `success`, `info`… | `BadgeBehavior.Variant` (status variants: 0.3.0, T1) | Same | status variants added in Shadleaf 1.2.0 |
| `<sl:badge> as` | `span`, `a` | `BadgeBehavior` on a link | By design |  |

### Avatar

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:avatar> size` | `sm`, `default`, `lg` | `SwAvatar.Size` | Same |  |
| `<sl:avatar> label` | string | `SwAvatar.setLabel` | Same |  |

### Icon

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:icon> name` | string | 147 bundled + registered icons (N1) | Partial → L3 | not every Lucide icon; see L3 |
| `<sl:icon> size` | number | `SwIcon.setSize` | Same |  |
| `<sl:icon> stroke-width` | number | `SwIcon.setStrokeWidth` | Same |  |
| `<sl:icon> label` | string | `SwIcon.setLabel` | Same |  |

### Kbd

No props of its own: every attribute passes through. Shadwick: caller markup.

### Code Block

Added in 0.3.0 (Shadleaf 1.2.0).

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:code-block> wrap` | boolean | `SwCodeBlock.setWrap`, `CodeBlockBehavior.setWrap` | Same |  |
| `<sl:code-block> copy` | boolean | `SwCodeBlock.setCopyable` | Same | `CodeBlockBehavior` has no copy button |

### Separator

| Shadleaf | Values | Shadwick | Status | Note |
| --- | --- | --- | --- | --- |
| `<sl:separator> orientation` | `horizontal`, `vertical` | `SeparatorBehavior.setOrientation` | Same |  |
| `<sl:separator> decorative` | boolean | `setDecorative` | Same |  |

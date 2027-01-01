# Changelog

## Unreleased

Development continues on `0.5.0-SNAPSHOT`.

### Fixed

- A chart with `ValueFormat.INTEGER` has whole numbers on its axes. Before, an axis for small numbers repeated its labels,
  such as 0, 0, 1, 2, 2, and a step of 2.5 was shown as 0, 2, 5, 8, 10. The automatic scale of a radar or radial chart
  now ends at the whole number it names, too.

## 0.4.1 — 2027-01-01

Published as `dev.jbaby:shadwick:0.4.1`, from tag `v0.4.1`. 0.4.1 adds the siva skin and fixes what came up while two
applications were built on 0.4.0. No declaration of 0.4.0 was changed or removed.

### Added

- `Skin.SIVA`, a tenth skin: thick ink outlines, hard shadows, heavy headings and bright colors, after Siva Prasad
  Reddy K.'s HelpDesk. It has vega's sizes, colors of its own for light and dark that a theme still replaces, and
  Bricolage Grotesque bundled in the jar.
- `SwCsvExport.download(owner, provider, columns, fileName)`: a CSV download in the component's locale, with headers
  worded in the properties of its page. The data table's "Export CSV" uses it.
- A submit button saves once: `SwSubmitButton` and the confirm button of `SwDialog` ignore further clicks, and Enter,
  while their request is running. `setIgnoreRepeatedClicks(false)` turns it off for a button people click several times
  in a row and mean each click. For an `AjaxButton` of your own, add `IgnoreRepeatedClicksBehavior`.
- `LocalizedText.get(component, model)`: a model's text, looked up for a component, for behaviors of your own.

### Fixed

- A control with `setBusyIndicator(true)` or `AjaxBusyBehavior` whose response leads to another page stays busy until
  the browser has left the page. Before, it worked again while the next page was loading, and a second click repeated
  the action.
- A busy control works again when an "active" Ajax channel ignored its request. Before, it stayed busy for good.
- A `ResourceModel` whose key is in a page's properties now works for every text. Before, many texts, such as those of
  `MenuItem`, `SwPagingNavigator.setLabel`, `SwSelect.setPlaceholder`, chart titles and a data table's column headers,
  failed the page with "Unable to find property", or showed the model's default text if it had one. Keys in the
  application's properties already worked, and so did a `StringResourceModel` with a component.

## 0.4.0 — 2026-12-14

Published as `dev.jbaby:shadwick:0.4.0`, from tag `v0.4.0`. 0.4.0 closes the gaps the HelpDesk port found. It keeps
favouring the clearer API over compatibility: the breaking changes are listed under Changed, each with what to change.

### Added

- `ShadwickSettings.setTexts(Class)`: the class whose properties word Shadwick's texts, the application class by
  default (see Fixed).
- Sidebar and user-menu links to URLs, for pages that aren't Wicket pages or belong to a module the menu mustn't
  depend on: `MenuItem.of(label, url)` and `SwUserMenu.addLink(label, url)`, each with String or `IModel<String>`
  label and URL. A path starting with `/` is relative to the servlet context. Such a link is current
  (`aria-current="page"`) while the browser's path is its path, whatever the query string, also after an Ajax update.
  Links to URLs skip the page authorization check. `MenuItem.isLink()` tells a link from a group or submenu.
- `SwLinkFilter.setDefault(value)`: the value chosen while the address names none or an unknown one, instead of "All"
  or the first value. Its link leaves the parameter out; with "All" as well, "All" links with an empty value.
- `SwMessageInput.setRequired(true)` refuses a blank message with its own text, `SwMessageInput.required` ("Write a
  message first.", in all nine languages), instead of ignoring it. `reject(reason)`, from `onSend`, refuses a message:
  the box keeps the text and shows the reason, nothing is updated and `onSent` doesn't run.
- `MessageSource.of(label)` for a source without an address, shown as text in the links' row and colour, and
  `MessageSource.of(label, url)`.
- `SwEmailField.setAddressValidation(false)` keeps the email input but leaves checking the address to the
  application, such as a use case with Bean Validation; the inputs guide shows how to put a use case's violations on
  the fields.
- Guides: "Coming from Shadleaf" (porting Shadleaf themes and skins), "Spring Boot" (the Wicket filter, Spring beans,
  error pages, Spring Security, and the DevTools settings that stop pages restored from the page store failing with a
  `ClassCastException`), and the Content Security Policy lines a theme with Google Fonts needs.

### Changed

- Breaking: what to change in an application.
  - `MenuItem` has a new record component, `url`, after `parameters`, so its canonical constructor and record patterns
    over it take one more value (`null` for a page link). Wicket Oat's five-argument constructor stays.
  - `MenuItem.of(label, null)` and `SwUserMenu`'s `addLink(label, null)` no longer compile, as a URL overload exists:
    pass a page class (they never accepted `null`).
  - `SwDropdownChoice.setPlaceholder(...)` is now the text of the empty option, as for `SwSelect`, instead of a
    `placeholder` attribute, which a `<select>` ignores. Applications that set it get their text in the empty option.
  - The data table's "Clear selection" button has the component id `clearSelection` (was `clear`), so a page's own
    `clear` link keeps a unique id. Tests that click `table:bulkActions:clear` click `table:bulkActions:clearSelection`.
  - A message source without a link (one whose URL isn't allowed) is a `<span>` instead of an `<a>` without `href`,
    so skins no longer underline it like a link. Selectors such as `.sw-message-sources-list a` match only links;
    `.sw-message-sources-list span` matches the others.
  - Shadwick's texts worded in the application's properties now take effect (see Fixed), in every language the
    application doesn't word them in: a key only in `MyApplication.properties`, such as `SwLoginForm.failed`, now
    replaces Shadwick's German, French and other translations too. Word it in each `MyApplication_xx` file as well, or
    remove it to keep Shadwick's wording.

### Fixed

- Shadwick's texts worded in the application's properties (`MyApplication.properties`) now take effect, as the error
  pages and sign-in form guides said: before, Shadwick's own properties always won, and Shadwick's error pages couldn't
  be worded at all. A page's own properties still come first. Applications that put a `ClassStringResourceLoader`
  first to work around this can remove it.

## 0.3.0 — 2026-12-07

Published as `dev.jbaby:shadwick:0.3.0`, from tag `v0.3.0`. 0.3.0 favours the clearer API over compatibility with
0.2.0: the breaking changes are listed under Changed, each with what to change in an application.

### Changed

- `Shadwick.install` replaces Wicket's default access denied, page expired and internal error pages with Shadwick's
  (below). Error pages an application sets itself stay; to keep Wicket's, call `setErrorPages(false)`.
- The bundled icons are generated from Lucide 1.73.0 by a script in `shadwick-core/icons/`. Seven of 0.2.0's icons
  changed with it: `circle-help`, `loader-circle` (the spinner), `moon` and `sun`
  are drawn differently, `tag` has a filled dot, and `monitor` and `chevrons-up-down` draw the same shapes with
  different elements.
- Inset dropdown menu items now line up with the text of items that start with an icon in every skin. In lyra, nova,
  rhea and sera the inset was 2–4 pixels off (lyra and rhea 28 → 32 px, nova 28 → 30 px, sera 38 → 36 px).
- Breaking: 0.3.0 favours the clearer API over compatibility with 0.2.0. What to change in an application:
  - `SwIcon.register(name, shapes)` (JVM-wide) is gone: register icons per application with
    `Shadwick.install(this).registerIcon(name, shapes)` or `registerIcons(url)` (below).
  - `MenuItem` has six more record components for the new sidebar options (below), so record patterns over it need
    them. Its six- and eight-argument constructors are gone: use the factories (`MenuItem.of`, `group`, `submenu`) and
    the `with…` methods; Wicket Oat's five-argument constructor stays.
  - `ChartSeries.Curve.STEP` is gone: use `STEP_AFTER`, which draws the same.
  - The charts' named number formats moved from `SwChart.ValueFormat` to the top-level
    `dev.jbaby.shadwick.components.ValueFormat`, which stat cards share: replace `SwChart.ValueFormat.X` with
    `ValueFormat.X` and import it. The constants and their output are unchanged.
  - Light and dark are now the *mode*, so that *theme* can mean a colour theme (below), as in Wicket Oat and Shadleaf:
    rename `ThemeBehavior` to `ModeBehavior`, `ThemeMode` to `Mode`, `SwThemeToggle` to `SwModeToggle` (and its
    resource keys `SwThemeToggle.*` to `SwModeToggle.*`), `Sw.Behaviors.theme()` to `mode()`,
    `SwAppLayout.newThemeBehavior()` to `newModeBehavior()`, `setDefaultThemeMode` to `setDefaultMode`,
    `setThemeStorageKey` to `setModeStorageKey`, `Shadwick.THEME_JS`/`renderThemeScript` to `MODE_JS`/
    `renderModeScript`. In the browser: `ShadwickTheme` is `ShadwickMode`, the event `sw-theme-change` is
    `sw-mode-change`, the attributes `data-sw-theme-*` are `data-sw-mode-*`, the classes `sw-theme-toggle*` are
    `sw-mode-toggle*` and the script is `js/mode.js`. The default storage key is `shadwick-mode` (was
    `shadwick-theme`): visitors choose their mode once more, unless you keep `setModeStorageKey("shadwick-theme")`.
    The toggle's English label is "Appearance" (was "Theme"), and so in the other languages but German, which already
    said "Darstellung".
  - `SwCollapsible.setVariant(ButtonBehavior.Variant)` and `setSize(ButtonBehavior.Size)`, which draw the trigger as
    a button, are now `setTriggerVariant` and `setTriggerSize`; `setVariant` takes the collapsible's own variant
    (below).
  - `ButtonBehavior.Size` lists its constants from small to large (`EXTRA_SMALL`, `SMALL`, `DEFAULT`, `LARGE`, then
    the icon sizes); code that relies on their ordinals or `values()` order sees the new order.
- Feedback in status colours: `SwFeedbackPanel` shows `warn()`, `success()` and `info()` messages as warning, success
  and info alerts (0.2.0: plain alerts); errors stay destructive and debug messages plain. Override
  `SwFeedbackPanel.getVariant(FeedbackMessage)` to keep a level plain. An error feedback toast now looks like
  `Sw.toast(..., ERROR)`: a coloured icon instead of red text (`data-variant="error"`, was `destructive`).
- Every toast variant's icon takes its status colour in every skin (0.2.0: only an error's icon, and in vega, lyra and
  nova only that one).
- `BadgeBehavior.Variant` lists `SUCCESS`, `INFO` and `WARNING` before `LINK`; code that relies on ordinals or
  `values()` order sees the new order.
- Progress bars and meters look like Shadleaf 1.2.0's in every skin: the track is muted (0.2.0: tinted with the
  primary colour, also under a secondary or destructive bar), and the heights and corners are Shadleaf's: vega
  8 → 6 px, lyra and nova 6 → 4, maia 10 → 12, luma 8 → 12, rhea 6 → 8, sera 6 → 2 (a hairline), mira's corners a
  little rounder, and sketch an ink-drawn pill on the page colour. Luma's and rhea's inner shadow is gone. In
  Chromium and Safari a progress bar moves smoothly to a new value, except under reduced motion. The variants, the
  moving stripe of unknown progress and the native look in forced colours stay.
- A collapsible's chevron turns smoothly, except under reduced motion.
- In lyra and sketch a legend drawn as a label (`SwCustomField`'s, and `SwFieldset`'s with `LegendVariant.LABEL`) now
  has a field label's normal weight, not the section legend's heavier one.

### Added

- `SwLoginForm`, Wicket Oat's `OatLoginForm`: username, password, an optional "Remember me" and "Forgot your
  password?" link. It signs in with Wicket (`signIn`, or `SwLoginForm.signIn(id, ...)`), over Ajax or natively, with
  a new session id and a failure alert that doesn't say which field was wrong; or it posts natively to a URL
  (`setSignInUrl`, `setSignInFields` for the CSRF token, Spring Security's field names, `setFailed`). The texts are in
  all nine languages; styling hook `sw-login-form`. A new layout recipe, "Sign-in page" (`/recipes/sign-in`), puts it
  in a card on a public page.
- `SwLinkFilter`: the filter's row of chips as links, choosing a value by a page parameter (`?status=OPEN`), so a
  filtered list has its own address, works without JavaScript and goes back with the browser. The chosen chip is
  marked `aria-current="page"`; the page's other parameters stay (`setResetParameters` drops some, such as a page
  number). Its model is the value in the address.
- `SwFilter.setCount` and `SwLinkFilter.setCount`: a count after each chip's text ("Open 12"), part of its name for
  screen readers, read once per request and formatted in the page's locale. Styling hook `sw-filter-count`.
- Error pages: `Shadwick.install` puts `SwAccessDeniedPage` (403), `SwPageExpiredPage` (410) and
  `SwInternalErrorPage` (500) in place of Wicket's own, in the current skin, theme, mode and language, wherever an
  application hasn't set its own (`ShadwickSettings.setErrorPages(false)` keeps Wicket's). `SwNotFoundPage` (404) is
  for the servlet container's 404 mapping, and `SwErrorPage` is the base for an application's own error pages.
- Every Lucide icon is bundled: all 2,055 of Lucide 1.73.0 (0.2.0 had 70), by the names lucide.dev shows, such as
  `layout-dashboard`, `inbox`, `ticket`, `life-buoy` or `user-plus`. Lucide's old names for renamed icons work too
  (`trash-2` draws `trash`, `home` draws `house`), so every earlier name keeps working; `SwIcon.names()` lists the
  current names. The icons add about 90 KB to the jar and are read on first use. An unknown icon name now fails with
  the closest known names instead of listing them all.
- Icons for one application: `ShadwickSettings.registerIcons(URL)` reads a file of `name=<shapes>` lines and fails
  with the line number on a malformed one, `registerIcon(name, shapes)` adds one, and `getIcons()` lists them.
  `SwIcon` looks in the application's icons first, then in the bundled ones.
- `SwAppLayout.newTopNavStart(id)`: content such as a breadcrumb at the start of the top bar, in the app name's place,
  after a vertical separator that hides along with the sidebar trigger. Without an override the top bar is unchanged.
  The "Collapses to icons" layout recipe now shows its breadcrumb there, as shadcn/ui's sidebar-07 block does.
- `SwDropdownChoice.setSize(SelectBehavior.Size)`: a small native select (shadcn's `sm`), with the same sizes as
  `SwSelect`. The default keeps 0.2.0's markup.
- `SwUserMenu.setSignOutUrl(...)` and `setSignOutFields(...)`: Sign out posts natively to the application's own
  sign-out URL (such as Spring Security's `POST /logout`; `/`-paths are relative to the servlet context) with hidden
  fields such as a CSRF token, instead of the component's own form. Without a URL nothing changes.
- Sizes for the buttons composed components own: `SwModeToggle.setSize` (the icon sizes), `SwPopover.setTriggerSize`,
  `SwDropdown.setTriggerSize`, and on `SwDialog`, `SwSheet` and `SwConfirmDialog` `setTriggerSize` and
  `setButtonSize` (Cancel and Confirm). `Sw.Behaviors.dropdownMenuLabel()` returns a
  `DropdownMenuLabelBehavior` whose `setInset(true)` indents the label to line up with items that start with an icon.
- `SwFieldset.setLegendVariant(LegendVariant.LABEL)` draws a legend the size of a field label;
  `SwFileDropzone.setTitle` and `setBrowseLabel` give one dropzone its own texts; `SwCombobox.setShowTrigger(false)`
  (and `ComboboxBehavior.setShowTrigger`) leaves out a single combobox's chevron.
- `setHeadingLevel(Integer)` on `SwDialog` (inherited by `SwSheet` and `SwConfirmDialog`), `SwPopover`, `SwEmptyState` and
  `SwFileDropzone`: the title's heading level, 1 to 6, or `null` for plain text. Defaults are unchanged (dialogs and
  popovers 2, the empty state an `<h3>`, the dropzone no heading).
- `SwDialog.open()` (inherited by `SwSheet` and `SwConfirmDialog`) opens a dialog on the next full render, for a page
  that should arrive with it open, such as `/invoices?edit=42`; it needs JavaScript.
- `SwEmptyState.setMedia(Component)` with `MEDIA_ID`: media other than an icon (an avatar, an illustration), shown as
  it is without the icon's muted square.
- `SwCollapsible.setVariant(CollapsibleBehavior.Variant.PANEL)`, as in Shadleaf 1.2.0 (shadcn's basic collapsible):
  a full-width ghost trigger with its chevron at the end, and a muted panel with padded content while open, in every
  skin. `Sw.Behaviors.collapsible().setVariant(PANEL)` does the same for your own `<details>`.
- `SwCodeBlock`, as in Shadleaf 1.2.0: commands, snippets and stack traces in a monospace font with their whitespace
  kept, long lines scrolling (or wrapping with `setWrap(true)`), and a copy button that shows a check mark and
  announces "Copied" in all nine languages. The button needs JavaScript and the Clipboard API (HTTPS or `localhost`);
  without them it is not shown, and `setCopyable(false)` leaves it out. `setLanguage("java")` writes
  `class="language-java"` for an application's own highlighter. `Sw.Behaviors.codeBlock()` styles your own `<pre>`.
- Items, as shadcn's Item in Shadleaf 1.2.0: rows with media (an icon, an avatar or a picture), a title, a description
  and actions. `SwItemGroup<T>` lists rows from a model as a native list, as Wicket Oat's `OatList`
  (`setSubtitle`/`setLeading`/`setTrailing` are `setDescription`/`setMedia`/`setActions`), with `addAction`,
  separators, a grid layout, an empty state and `setRowKey`, so that actions act on the row they were shown for even
  after the list has changed. `SwItem` is one item. Both take three variants and three sizes, and
  `setLink` (a URL or a bookmarkable page) or `setOnClick` (Ajax) makes the title a link that covers the item while
  its actions stay clickable. `Sw.Behaviors.item()`, `itemGroup()`, `itemMedia()` and `itemTitle()` style your own
  markup.
- Messages, as Wicket Oat's `OatMessageList` and `OatMessageInput`: `SwMessageList<T>` shows messages from a model in
  a native `<ol>` with avatar, author, time and text (escaped, line breaks kept), as a comment thread or, with
  `setPresentation(CHAT)`, a chat where `setMine` puts the reader's messages at the end. Per message: `setVariant`
  (`ERROR`), `setSources` (`MessageSource` links), `setContent` (your own rendering, e.g. Markdown) and `setActions`.
  `setPending` shows a turn that waits for an answer your application writes in the background; new messages are
  announced to screen readers and scrolled into view. `SwMessageInput` is the box to write in: it sends with the button
  or Ctrl/Cmd+Enter (Enter too with `setEnterSends(true)`), empties itself, refreshes its `setUpdates` components and
  posts without JavaScript. `Sw.Behaviors.messageList()` and `message()` style your own markup. Moving from Oat:
  `new OatMessageInput(id, (target, text) -> …)` becomes `new SwMessageInput(id, text -> …).setUpdates(list)`.
- `SwPagingNavigator.setSize(...)`: the text sizes for Previous and Next, the matching square size for page numbers.
- `ShadwickSettings.setToastDuration(Duration)`: how long toasts without their own duration show (5 seconds by
  default); `ToastBehavior.validateDuration` checks a duration by the toast rules.
- `SwButton.setLoading` and `SwSubmitButton.setLoading` (`IModel<Boolean>` or `boolean`): a button busy from the
  first render, for work the server knows is still running. It is disabled, refuses its action on the server, has
  `aria-busy` and shows the Ajax busy state's spinner and text, without JavaScript.
- Card header and footer lines: `data-border` on `sw-card-header` / `sw-card-footer` draws a dividing line with
  matching spacing. Every skin has drawn it since 0.1.0; it is now documented and tested.
- Sidebar entry options on `MenuItem`: `withSize`, `withVariant(OUTLINE)`, `withDisabled`, `withBadgeLabel`, and for
  groups `withCollapsible(false)` and `withIconHidden`; `SwSidebar.setSize` (and `SwAppLayout.sidebarSize()`) for every
  entry without its own size; `SwSidebarTrigger.setVariant` and `setSize`.
- `TooltipBehavior.setAlign(Align.START/END)` lines a tooltip up with its trigger's start or end edge instead of its
  centre.
- Layout helpers, so a page needs no layout CSS of its own: `sw-hstack` (a wrapping row), `sw-vstack` (a column) and
  `sw-grid` (auto-fit columns with a minimum width of 12, 16 or 24rem) with the skin's gaps (`data-gap`,
  `data-justify`, `data-min`), plus `sw-muted` and `sw-numeric` text. The same from Java: `Sw.Behaviors.hstack()`,
  `vstack()`, `grid()`, `muted()` and `numeric()` (`StackBehavior`, `GridBehavior`). `hstack` and `vstack` keep
  Wicket Oat's names.
- `SwStatCard`, a dashboard tile for one key figure with Wicket Oat's `OatStatCard` API: a label, the value formatted
  with `ValueFormat` or a currency, `setChange(percent[, higherIsBetter])` as a badge with a sign and a trending icon
  (green when the change goes the good way, red when it goes the bad way), `setTrend` as a sparkline, `setHint`,
  `setHeadingLevel` and the tag's own content at the bottom. `ValueFormat.format(value, locale, currency)` is public for your own labels.
- Themes: `Shadwick.install(this).setDefaultTheme(theme)` adds a stylesheet that sets shadcn's tokens (and rules of
  its own) right after the skin's, on every page and with either bundle. `Theme` is a name, a label and a
  `ResourceReference`; `addTheme`, `setThemes` and `findTheme` make others selectable, and a `ThemeStore` with
  `setCurrentTheme` lets each user choose one, kept for the page's Ajax updates like the skin.
- Status colours, as in Shadleaf 1.2.0: the tokens `--success`, `--info` and `--warning` next to `--destructive`, with
  parts mixed from them that keep text at 4.5:1 and icons at 3:1 in any shadcn theme (`--success-text`, `-icon`,
  `-bg`, `-border`, …, and `--error-*` from `--destructive`). `BadgeBehavior.Variant` and `AlertBehavior.Variant`
  gain `SUCCESS`, `INFO` and `WARNING`. `ShadwickSettings.setToastRichColors(true)` colours a whole success, info,
  warning or error toast (Sonner's `richColors`).
- Styling hooks: each component guide lists the `sw-` classes and the `data-*`/`aria-*` attributes (props and states,
  with their values) that your CSS can select to restyle it, generated from Shadwick's CSS. They are now API: a release
  renames or removes one only as a change listed here. The theming guide shows how a theme restyles a component.
- The theming guide is now the customization ladder: options, your own classes and attributes, themes, skins, rules
  against the styling hooks and your own markup (a subclass with its own template). Light, dark and system mode has
  its own guide. The showcase has three example themes (Harbor, Paper and Console) with a switcher next to the skins.

### Fixed

- `SwCrud` shows an error that `setOnSave` reports on the editor dialog itself (`crud.getEditor().error(...)`) in the
  summary above the fields. Before, the dialog stayed open without showing it, or a feedback panel of the page behind
  the dialog showed it.
- A minified stylesheet (`.min.css`, served in deployment mode) can no longer lose a rule. Lightning CSS, which Tailwind
  minifies with, occasionally drops one, depending on a random seed in each process
  ([lightningcss#1235](https://github.com/parcel-bundler/lightningcss/issues/1235)). About one clean build in twenty had a
  bundle without the checkbox's focus border colour. The build now minifies each bundle in three separate processes
  and keeps the result only when all three agree. The published 0.1.0 and 0.2.0 bundles were checked and are complete.

## 0.2.0 — 2026-11-17

Published as `dev.jbaby:shadwick:0.2.0`, from tag `v0.2.0`. Adds to the 0.1.0 API without removing anything; the three
changes in behavior are listed under Changed.

### Changed

- A component given to a Shadwick factory or slot with the wrong id fails with the same message everywhere, naming the
  id it must use and the one it had (`ComponentIds`). Setting `null` as a dialog's, popover's, empty state's or
  collapsible's content, or as a sidebar or attachment slot, now throws `IllegalArgumentException` instead of
  `NullPointerException`.
- Toasts stack, as in shadcn/ui's Sonner and Shadleaf: the newest in front, at most three showing, spreading out on
  hover or keyboard focus, with older ones waiting (their time stopped) until a newer one closes. In 0.1.0 every toast
  showed in a scrolling column. `ShadwickSettings.setVisibleToasts(...)` raises the count (1–10); browsers without
  constructable stylesheets keep the column. The toaster's distance from the edge is now 1.5rem (1rem on narrow screens).
- `SwFileDropzone` shows each chosen file as a small attachment (name and size, a rejected file as an error card), as
  Shadleaf does, in place of 0.1.0's own rows. Applications styling `.sw-file-upload-item/-name/-size` should style the
  attachment's parts instead.

### Added

- Workflow components from Wicket Oat: `SwWizard` (a form in steps on `SwSteps`, each validated on Next, with
  `onNext`/`onFinish`, a summary for step-level errors and focus on the new step), `SwFilter` (a row of toggle chips
  choosing one value, with an optional "All") and `SwMasterDetail` (a list beside the selected item's details, one pane
  at a time below 40rem). All three also work without JavaScript.
- `SwLoadMoreList` and `SwCrud`, the rest of Wicket Oat's workflow components. `SwLoadMoreList` shows a provider's
  items a batch at a time: Load more appends only the next batch and moves the focus to its first item, optionally as
  the button scrolls into view; without JavaScript it is a link to the page with the next batch. `SwCrud` puts New, Edit
  and Delete around a data table, with an edit dialog that keeps field and form errors in it, a confirmation before
  deleting, announcements for screen readers, focus returning to the row (`setRowKey`), and `refresh(target)` for a
  search beside New.
- `SwCalendarHeatmap`: one cell per day in weeks and weekdays on the heatmap's five bands, with a period of up to
  three years, days without data shown as not measured unless `setMissingValue` gives them a value, locale week starts
  and month labels; a native table with every day's full date and value, and keyboard exploration by day and week.
- Docs: six copy-ready layout recipes (collapses to icons, grouped by section, collapsible sub-menus, inset with
  secondary navigation, a table of contents on the end, navigation in the header), each running in the examples app
  at `/recipes/…` and printed from its source; and a "Coming from shadcn/ui" guide.
- `SwSidebar.setGroupsOpen(true)` / `SwAppLayout.sidebarGroupsOpen()`: every sidebar group starts open, not only the one
  holding the current page.
- `SwChart`: `setShowCategoryGrid(true)` adds a grid line per category; `setCategoryTickMargin`,
  `setValueTickMargin` and `setPlotMargin` set the space between tick labels and the plot and at both ends of the plot,
  through a nonce-protected header stylesheet.
- `SwFileDropzone`: upload progress during Ajax submits (each file's share, Processing, Upload failed, and Uploaded after
  `clearSelection`), a Cancel upload button, `setLayout(Layout.GRID)` cards and `setPreviews(true)` image thumbnails,
  drawn into a canvas so no Content-Security-Policy change is needed. New messages in all nine languages.
- Field layout: `BaseSwField.setOrientation(HORIZONTAL)` puts a label beside its control, and `RESPONSIVE` does so while
  the enclosing field group is at least 28rem wide. `Sw.Behaviors.fieldGroup()` / `SwFieldGroup` stack fields with the
  skin's spacing and provide that container.
- `SwFormErrors`: a form's errors in one titled, destructive alert (global errors, or all with `Show.ALL`, each field
  error linking to its control), with an optional heading level and autofocus after normal and Ajax submits. Title
  translated into all nine languages.
- Toast positions: `ShadwickSettings.setToastPosition(ToastBehavior.Position...)` for a corner or the middle of the top
  or bottom edge (logical start/end), and `ToastBehavior.configure(...)`/`configureScript(...)` to change position and
  count for one page.
- Button sizes `EXTRA_SMALL`, `ICON_EXTRA_SMALL`, `ICON_SMALL` and `ICON_LARGE` in all nine skins. On a touch screen,
  the three smallest icon sizes get an invisible 44-pixel hit area, except inside input groups.
- `SwCheckBox.setIndeterminate(...)`: the mixed state ("some of a group selected"), from a model read on each render.
- `SwEmptyState.setBorder(false)` leaves out the dashed outline, which stays the default.
- `SwIcon.setSize(...)` and `setStrokeWidth(...)` for a fixed pixel size and a lighter or heavier stroke.
- `SwConfirmDialog.setSize(Size.SMALL)` for a narrow confirmation whose buttons share the width and stack when a label
  doesn't fit, and `setIcon(...)`/`setIconVariant(...)` for a decorative icon above the title.

### Fixed

- A dialog (`SwDialog`) whose confirm left an error a field doesn't show in place - one reported on the field itself
  rather than its input, or a second error on the same input - now re-renders its form so a summary there can show it;
  the message was lost. A session error message left over from an earlier request no longer keeps a dialog open.
- A custom select (`SwSelect`) whose native picker is replaced by Shadwick's fallback no longer leaves the native
  select's own button in the tab order when the browser parses that button after the select was enhanced. Screen
  readers could otherwise reach a control hidden from them; this also made a browser test fail intermittently.
- A combobox with server search (`SwCombobox`/`SwMultiCombobox` with `setChoices`) no longer empties itself on form
  Reset when it was enhanced before the browser had parsed all of its options. It now remembers the server-rendered
  options when it first needs them, not when it is enhanced; this also made a browser test fail intermittently.
- A link styled as a button (`sw-button`) inside a dialog, alert-dialog, sheet, empty-state or field description,
  or inside accordion content, is no longer underlined like a prose link. Fixed in all nine skins, following
  Shadleaf's equivalent fix.

## 0.1.0 — 2026-11-09

Published coordinates: `dev.jbaby:shadwick:0.1.0`.
The initial release includes the Wicket 11 / Java 21 migration.

- Server-rendered Wicket components and behaviors for forms, choices, calendars, overlays, menus, navigation,
  layouts, tables, charts, record displays and feedback.
- Field-owned labels, descriptions and validation messages; native/Ajax form submission and focused partial updates.
- Sortable/editable tables with stable row keys, selection, CSV export, column choices and expandable details.
- Native SVG Cartesian/donut/pie charts, 100% stacked bars/areas, reference lines/bands, forecasts, sparklines and value labels, with accessible data tables and keyboard exploration.
- Scatter plots with independently modeled numeric X/Y series, fixed-size circle/square/diamond markers, exact tables and keyboard/touch/Ajax support.
- Heatmap matrices with SVG intensity tiles, exact native table values, signed/fixed ranges, distinct missing cells and two-dimensional keyboard/touch/Ajax exploration.
- Concentric radial bars with common scales, full/partial sweeps, configurable tracks/gaps/ends and native/keyboard/touch/Ajax exploration.
- Radar profiles with common dimensions, fixed/automatic scales, missing-value gaps, numbered dimension keys and native/keyboard/touch/Ajax exploration.
- Fieldsets/custom fields, money/percent/range controls, button groups/split buttons, timelines, lazy panels,
  freeform tags, avatar groups and steps indicators.
- Nine visual skins, light/dark appearance, standalone/embedded bundles and nine built-in message languages.
- Packaged CSS, scripts, markup, fonts and licenses; strict Wicket CSP without a frontend build in consuming apps.
- Searchable documentation, a source-backed component catalog, Clover Studio and portable agent guidance/templates.
- Human-readable lifecycle composition, a reviewed public/protected API baseline and serialization round-trip checks.
- Wicket 11.0.0 / Java 21 baseline, Java 21/25 CI, Java 21 Docker/runtime builds and Servlet 6.1 hosts; preserved inline validation and explicit placeholders.
- Bound Cartesian tooltips to the full chart width in narrow embedded RTL layouts, keeping ordinary currency values on one line alongside wider axis glyphs and long values contained; browser coverage for native table controls and label collision handling.

Requires Java 21+, Wicket 11.0.0 and Jakarta Servlet 6.1+. The library remains independent of Spring Boot.
Stored Wicket pages/sessions are not a cross-build migration format. See the
[release notes](docs/releases/0.1.0.md) and [compatibility guide](docs/guides/compatibility.md).

# Component documentation

Guides for installing Shadwick and composing its Wicket components, with matching Java/HTML,
accessibility notes and source-based API references. Start with [installation](guides/installation.md)
and [Wicket integration](guides/wicket-integration.md).

The website build renders these Markdown sources at `/docs/` in the existing GitHub Pages site.
The website adds API references generated from the [Java API source](../shadwick-core/src/main/java/dev/jbaby/shadwick/).
Those sources provide declared constructors, methods and hooks when reading the Markdown directly.

The initial component collection includes compound and numeric fields, connected actions,
record details, timelines, lazy panels, tags, avatar groups and process steps. Shadwick `0.4.0` is available from Maven Central with Wicket 11 and Java 21+; applications word Shadwick's texts in their own properties, menus link to URLs, and new guides cover Spring Boot and coming from Shadleaf ([release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.4.0.md)). See
[Compatibility](guides/compatibility.md) for the released API and Java/Wicket requirements.

## Getting started

- [Release preparation](guides/releases.md) — Release artifacts, signing, Central staging and publication.
- [Installation](guides/installation.md) — Install Shadwick, configure Wicket and run your first form.
- [Coming from shadcn/ui](guides/coming-from-shadcn.md) — What carries over, each component's name here and what changes with Wicket.
- [Spring Boot](guides/spring-boot.md) — The Wicket filter, Spring beans in pages, error pages, Spring Security and DevTools.
- [Coming from Shadleaf](guides/coming-from-shadleaf.md) — Port Shadleaf themes and skins: the sw- prefix, unchanged tokens and attributes, the skin setting.
- [Wicket integration](guides/wicket-integration.md) — Models, markup ownership, Ajax, forms, resources and application responsibilities.
- [Compatibility](guides/compatibility.md) — Java/Wicket requirements, the released API, stored pages and browser coverage.
- [Agent guidance](guides/agent-guidance.md) — Use the portable coding skill, working templates and machine-readable guides.
- [Clover Studio](guides/clover-studio.md) — Run the connected agency workspace and try the project-to-payment journey.
- [Skins](guides/skins.md) — Choose from ten looks, in light and dark, over the same color tokens.
- [Theming](guides/theming.md) — Customize step by step: options, your own classes, themes and tokens, skins, styling hooks and your own markup.
- [Light, dark and system mode](guides/mode.md) — Let each visitor choose a light, dark or their system's appearance.
- [Internationalization](guides/internationalization.md) — Use nine message languages, regional formats and Wicket resource overrides.
- [Accessibility](guides/accessibility.md) — Naming, keyboard use, feedback, native fallbacks and application content.

## Actions and feedback

- [Buttons](components/buttons.md) — Ajax actions, submit buttons, variants, sizes and icon-only names.
- [Button groups and split buttons](components/button-groups.md) — Connected controls and primary actions with related commands.
- [Busy controls](components/busy-controls.md) — Show pending work and guard repeated Ajax activation.
- [Toasts](components/toasts.md) — Notifications, dismissal, timing and accessible announcements.
- [Error pages](components/error-pages.md) — Access denied, page expired, not found and internal error pages in your skin and language.
- [Feedback](components/feedback.md) — Inline validation, fenced feedback panels and feedback toasts.

## Forms and choices

- [Fieldsets and custom fields](components/fieldsets-custom-fields.md) — Native groups and compound inputs.
- [Money and percentages](components/money-percent.md) — Exact localized decimal values.
- [Range field](components/range.md) — Native slider with server-validated bounds and steps.

- [Form fields](components/forms.md) — Labels, models, validators, inline errors and normal or Ajax submission.
- [Text and number inputs](components/inputs.md) — Text, email, password, URL, telephone, search, textarea and numeric input.
- [Native selections](components/native-selects.md) — Browser select and multi-select controls with typed Wicket choices.
- [Custom select](components/select.md) — Styled single selection with native and progressive listbox paths.
- [Combobox](components/combobox.md) — Search single or multiple choices, remotely or locally.
- [Freeform tags](components/tag-input.md) — Editable chips, comma-separated native fallback and list validation.
- [Date and time fields](components/date-time.md) — Native local date, time, month, week and date-time inputs.
- [Toggles and input groups](components/toggles-input-groups.md) — Pressed buttons, single/multiple toggle choices and input addons.
- [Checkboxes switches and radios](components/choices.md) — Boolean and multiple choices with native form semantics.
- [File upload](components/file-upload.md) — Native upload and dropzones, validation, metadata and storage callbacks.
- [Ratings](components/ratings.md) — Half-star read-only ratings and native whole-star radio inputs.
- [Wizard](components/wizard.md) — A form in several steps, each checked before the next, with Back, Next and Finish.
- [Sign-in form](components/sign-in-form.md) — Username, password, remember me and a forgotten-password link, signing in with Wicket or posting to Spring Security.

## Data and planning

- [Steps indicator](components/steps.md) — Ordered process stages, current state and optional completed-step selection.
- [Filter](components/filter.md) — A row of chips choosing one value, such as the status of the list below, over Ajax or by the address.
- [Load-more list](components/load-more-list.md) — A long list shown a batch at a time, with Load more or loading as you scroll.
- [CRUD](components/crud.md) — A table of records with New, Edit and Delete, an edit dialog and a confirmation.
- [Calendar and date picker](components/calendar.md) — Single dates, ranges, disabled days and native-backed popup pickers.
- [Month view](components/month-view.md) — Server-rendered monthly plans with locale-aware weeks and custom day slots.
- [Charts](components/charts.md) — Native SVG bars, lines and areas with exact accessible data.
- [Native tables](components/table.md) — Compose native, compact, grouped and sticky-column tables.
- [Data tables](components/data-table.md) — Providers, sort state, selection, row actions and bookmarkable filters.
- [Advanced tables](components/advanced-table.md) — CSV downloads, column choices, lazy row details and staged inline edits.
- [Pagination](components/pagination.md) — Independent pagers, summaries, page sizes and native URL factories.
- [Progress](components/progress.md) — Native progress and SVG rings with known or indeterminate values.
- [Meters](components/meters.md) — Native measurements with bounds and quality thresholds.

## Overlays

- [Dialog](components/dialog.md) — Modal content, validation, confirmation and focus restoration.
- [Confirmation dialog](components/confirmation-dialog.md) — Confirm actions with server state and explicit destructive choices.
- [Sheet](components/sheet.md) — Side panels using native dialogs and logical edges.
- [Popover](components/popover.md) — Native popover content with controlled placement and focus behavior.
- [Tooltip](components/tooltip.md) — Descriptions for focus and hover without replacing control names.
- [Dropdown menus](components/dropdown-menu.md) — Action menus, checked items, native placement and keyboard navigation.

## Navigation and layout

- [Layout helpers](components/layout-helpers.md) — Rows, columns and card grids with the skin's spacing, muted text and aligned figures.
- [App shell](components/app-shell.md) — Header, breadcrumb and skip-link primitives for your own page structure.
- [Sidebar](components/sidebar.md) — Responsive navigation, submenus, row actions and logical placement.
- [App layout](components/app-layout.md) — Application chrome, named slots, menus and page locale.
- [User menu](components/user-menu.md) — Identity display, menu placements and native sign-in/sign-out integration.
- [Tabs](components/tabs.md) — Keyboard tab selection with server-configured panels.
- [Accordion](components/accordion.md) — Single or multiple native details sections with named triggers.
- [Collapsible](components/collapsible.md) — One native details disclosure with optional content.
- [Master–detail](components/master-detail.md) — A list beside the selected item's details, one pane at a time where only one fits.


## Layout recipes

- [Layout recipes](layouts/overview.md) — Whole page frames to copy: the layout, a page and its CSS.
- [Collapses to icons](layouts/collapses-to-icons.md) — A team switcher and sub-menus, collapsing to a strip of icons.
- [Grouped by section](layouts/grouped-by-section.md) — Documentation-style groups with a version switcher and search.
- [Collapsible sub-menus](layouts/collapsible-sub-menus.md) — Sections that open and close in a floating sidebar.
- [Inset with secondary navigation](layouts/secondary-navigation.md) — Section pages, help links and the user menu.
- [Table of contents on the end](layouts/table-of-contents.md) — A page's sections at the end of the line.
- [Navigation in the header](layouts/header-navigation.md) — A handful of pages as a row in the site header.
- [Sign-in page](layouts/sign-in.md) — A public page with the sign-in form in a card in the middle, without the application's layout.
## Display

Related measurements and ratings: [Progress](components/progress.md), [Meters](components/meters.md) and [Ratings](components/ratings.md).

- [Cards](components/cards.md) — Compose content into cards with caller-owned markup.
- [Description lists](components/description-list.md) — Read-only record details with native term/value relationships.
- [Timelines](components/timeline.md) — Ordered activity histories with localized times and decorative markers.
- [Badges](components/badges.md) — Short escaped labels and status indicators.
- [Alerts](components/alerts.md) — Persistent messages and composed alert content.
- [Stat cards](components/stat-card.md) — Dashboard figures with their change, trend and a hint.
- [Code block](components/code-block.md) — Commands, snippets and stack traces with their whitespace kept and a copy button.
- [Item](components/item.md) — Rows of media, a title, a description and actions: settings, people, notifications and files.
- [Messages](components/messages.md) — Comments on a ticket and a conversation with an assistant, each with a box to write in.
- [Avatars](components/avatars.md) — Pictures, initials, loading/error fallbacks and overlapping team groups.
- [Icons](components/icons.md) — Every Lucide icon as inline SVG, decorative or named.
- [Skeletons and spinners](components/loading.md) — Decorative placeholders and named loading indicators.
- [Lazy-loaded panels](components/lazy-load.md) — Deferred content with shared readiness polling and a native fallback.
- [Empty state](components/empty-state.md) — A heading, explanation and optional next action.
- [Separators](components/separators.md) — Decorative or semantic horizontal and vertical dividers.
- [Keyboard keys](components/keyboard.md) — Display keys and shortcut sequences in semantic markup.
- [Attachments](components/attachments.md) — Stored file cards, image previews, downloads and grouped displays.

## Contributing

See [documentation maintenance](CONTRIBUTING.md) for the build, supported Markdown, coverage checks and compiled examples.

<img src="site/assets/logo.svg" alt="Shadwick four-leaf clover" width="56" height="56">

# Shadwick

shadcn/ui-style UI components for [Apache Wicket](https://wicket.apache.org): shadcn's look, tokens and component
catalog, rendered on the server by Wicket. Add one Maven dependency and you're done: no Node, no Tailwind, no CSS
build in your application.

Shadwick is inspired by [Shadleaf](https://github.com/wimdeblauwe/shadleaf), shadcn/ui for Thymeleaf, and adapts its
markup and CSS. It is not affiliated with or endorsed by Shadleaf or shadcn/ui. Its Java API follows
[Wicket Oat](https://github.com/danielbartl/wicket-oat): if you know Wicket Oat, moving to Shadwick is mostly
renaming `Oat` to `Sw`.

> **Status: Forms, overlays, app shell, disclosures, attachment displays and data tables implemented.** Buttons, button groups/split buttons, native input fields, custom selects, comboboxes, calendars/date pickers, month views, SVG charts, choices, toggles,
> freeform tag inputs, input groups, dialogs, menus, toasts, layouts, tabs, accordions, collapsibles, attachment cards/galleries, sortable/editable data tables with CSV export, row details and column choices, pagination, description lists, timelines, lazy-loaded panels, avatar groups, steps indicators, display components and feedback,
> wizards, filters, master–detail views, load-more lists, CRUD tables and calendar heatmaps, messages, items, stat cards,
> code blocks, a sign-in form and error pages, every Lucide icon,
> in nine skins (vega, lyra, nova, maia, mira, luma, rhea, sera, sketch), light and dark, with application themes and status colours. Standalone and embedded CSS bundles. Busy buttons, progress/meter controls and star ratings. Built-in messages in nine languages.
> Available on Maven Central as `dev.jbaby:shadwick:0.3.0`.

Read the [component documentation](docs/README.md) for focused guides, matching markup, accessibility notes and
API references generated from the Java source. The existing README anchors below link to those guides.

Shadwick `0.3.0` is published on Maven Central. It adds application themes and status colours, every Lucide icon,
messages, items, a sign-in form, error pages, link filters and stat cards, and catches up with Shadleaf 1.2.0. Some
0.2.0 names changed (light and dark are now the *mode*); the release notes say what to change. Try the
[messages](https://shadwick-production.up.railway.app/messages), [items](https://shadwick-production.up.railway.app/items),
[themes](https://shadwick-production.up.railway.app/themes) and the
[sign-in page](https://shadwick-production.up.railway.app/recipes/sign-in) in the live catalog.
See the [0.3.0 release notes](docs/releases/0.3.0.md), [release preparation](docs/guides/releases.md) and the
[changelog](CHANGELOG.md).

The examples build their initial component trees in `onInitialize()`, with named methods for forms, fields and
actions. Start with the [complete form example](docs/components/forms.md#complete-example), then browse the
matching source in the live catalog.

## Agent guidance

Use the [Shadwick skill](shadwick/SKILL.md) with its supporting references and working Java/HTML templates.
The [agent guide](docs/guides/agent-guidance.md) explains how to add the portable package to a compatible coding
agent. [llms.txt](https://danielbartl.github.io/shadwick/llms.txt) links to machine-readable guides with
source-derived API references. No agent configuration is changed by this repository.

## Getting started

Built against Wicket 11.0.0 with Java 21 as the minimum and Jakarta Servlet 6.1 at runtime. Read [Compatibility](docs/guides/compatibility.md) for the
released API and stored-page contracts. Add the published Maven dependency:

```xml
<dependency>
    <groupId>dev.jbaby</groupId>
    <artifactId>shadwick</artifactId>
    <version>0.3.0</version>
</dependency>
```

Install it in your application's `init()`:

```java
@Override
protected void init() {
    super.init();
    Shadwick.install(this);                    // vega, shadcn's classic look
    // Shadwick.install(this).setSkin(Skin.LYRA); // boxy, small type, square corners
    // Shadwick.install(this).setSkin(Skin.NOVA); // compact controls, rounder fields, muted footers
}
```

That adds Shadwick's stylesheet to every page. It works under Wicket's default strict, nonce-based Content Security
Policy and adds nothing to it.

Use `getMarkupSettings().setStripWicketTags(true)` for the component markup, as the showcase does. This also keeps
development-only `<wicket:panel>` wrappers out of native `details`/`summary` relationships.

### Skins

Choose from nine geometries with shared light and dark color tokens.

[Skins](docs/guides/skins.md)

### Internationalization

Use nine message languages, regional formats and Wicket resource overrides.

[Internationalization](docs/guides/internationalization.md)

### Lazy-loaded panels

Defer expensive components with skeletons, shared readiness polling and a native fallback.

[Lazy-loaded panels](docs/components/lazy-load.md)

### Steps indicator

Show numbered process stages with localized state captions and optional completed-step selection.

[Steps indicator](docs/components/steps.md)

### Sign-in form

Username, password, remember me and a forgotten-password link, signing in with Wicket (as Wicket Oat's) or posting
natively to Spring Security's form login, with a sign-in page recipe. New in 0.3.0.

[Sign-in form](docs/components/sign-in-form.md) · [Sign-in page](docs/layouts/sign-in.md)

### Wizard, filter and master–detail

A form in several steps with Back, Next and Finish; a row of chips choosing one value; and a list beside the selected
item's details. All three follow Wicket Oat and work without JavaScript. New in 0.2.0. New in 0.3.0, not yet
released: counts on the chips, and `SwLinkFilter`, whose chips are links that put the choice in the address.

[Wizard](docs/components/wizard.md) · [Filter](docs/components/filter.md) · [Master–detail](docs/components/master-detail.md)

### Load-more lists and CRUD

A long list shown a batch at a time, with Load more or loading as you scroll; and a table of records with New, Edit
and Delete, an edit dialog and a confirmation. Both follow Wicket Oat. New in 0.2.0.

[Load-more list](docs/components/load-more-list.md) · [CRUD](docs/components/crud.md)

### Freeform tags

Create and remove tags with native/Ajax validation and a comma-separated no-script input.

[Freeform tags](docs/components/tag-input.md)

### Record details and activity

Native description lists and ordered histories with localized values and times.

[Description lists](docs/components/description-list.md) · [Timelines](docs/components/timeline.md)

### Buttons

Ajax actions, submit buttons, variants, sizes and icon-only names.

[Buttons](docs/components/buttons.md)

### Button groups and split buttons

Connect existing controls or pair a primary Ajax action with a menu of alternatives.

[Button groups and split buttons](docs/components/button-groups.md)

### Busy Ajax controls

Show pending work and guard repeated Ajax activation.

[Busy controls](docs/components/busy-controls.md)

### Progress, meters and ratings

Native progress and SVG rings with known or indeterminate values.

[Progress](docs/components/progress.md) · [Meters](docs/components/meters.md) · [Ratings](docs/components/ratings.md)

### Form fields

Labels, models, validators, inline errors and normal or Ajax submission.

[Form fields](docs/components/forms.md)

### Everyday inputs

Text, email, password, URL, telephone, search, textarea and numeric input.

[Text and number inputs](docs/components/inputs.md)

### Quote fields

Native fieldsets, compound inputs, localized money/percentage amounts and a native range slider.

[Fieldsets and custom fields](docs/components/fieldsets-custom-fields.md) · [Money and percentages](docs/components/money-percent.md) · [Range](docs/components/range.md)

### Native selections

Browser select and multi-select controls with typed Wicket choices.

[Native selections](docs/components/native-selects.md)

### Custom select

Styled single selection with native and progressive listbox paths.

[Custom select](docs/components/select.md)

### Combobox

Search single or multiple choices, remotely or locally.

[Combobox](docs/components/combobox.md)

### Month view

Server-rendered monthly plans with locale-aware weeks and custom day slots.

[Month view](docs/components/month-view.md)

### Charts

Native SVG bars, lines and areas with grouped/stacked and 100% stacked series, reference lines/bands and forecast joins; donuts, pies, scatter/radar plots, concentric radial bars and labeled heatmaps. Chart options include independent formats, light/dark colors, curves/corners, value labels and exact data; decorative sparklines fit cards and tables.

[Charts](docs/components/charts.md)

### Calendar and date picker

Single dates, ranges, disabled days and native-backed popup pickers.

[Calendar and date picker](docs/components/calendar.md)

### Native dates and times

Native local date, time, month, week and date-time inputs.

[Date and time fields](docs/components/date-time.md)

### Toggles and input groups

Pressed buttons, single/multiple toggle choices and input addons.

[Toggles and input groups](docs/components/toggles-input-groups.md)

### File upload

Native upload and dropzones, validation, metadata and storage callbacks.

[File upload](docs/components/file-upload.md)

### Checkboxes, switches and radio groups

Boolean and multiple choices with native form semantics.

[Checkboxes switches and radios](docs/components/choices.md)

### Dialog

Modal content, validation, confirmation and focus restoration.

[Dialog](docs/components/dialog.md)

### Confirmation dialog

Confirm actions with server state and explicit destructive choices.

[Confirmation dialog](docs/components/confirmation-dialog.md)

### Sheet

Side panels using native dialogs and logical edges.

[Sheet](docs/components/sheet.md)

### Popover

Native popover content with controlled placement and focus behavior.

[Popover](docs/components/popover.md)

### Tooltip

Descriptions for focus and hover without replacing control names.

[Tooltip](docs/components/tooltip.md)

### Dropdown menus

Action menus, checked items, native placement and keyboard navigation.

[Dropdown menus](docs/components/dropdown-menu.md)

### Toasts

Notifications, actions, timing and accessible announcements.

[Toasts](docs/components/toasts.md)

### Error pages

Access denied, page expired, not found and internal error pages in your skin, mode and language.

[Error pages](docs/components/error-pages.md)

### Layout helpers

Rows, columns and card grids with the skin's spacing, muted text and aligned figures.

[Layout helpers](docs/components/layout-helpers.md)

### App shell

Header, breadcrumb and skip-link primitives for your own page structure.

[App shell](docs/components/app-shell.md)

### Sidebar

Responsive navigation, submenus, row actions and logical placement.

[Sidebar](docs/components/sidebar.md)

#### Submenus and actions

[Submenus and row actions](docs/components/sidebar.md#submenus-and-actions).

#### Navigation in the header

[Header navigation](docs/components/sidebar.md#navigation-in-the-header).

### Reusable app layout

Application chrome, named slots, menus and page locale.

[App layout](docs/components/app-layout.md)

### Tabs and disclosures

Keyboard tab selection with server-configured panels.

[Tabs](docs/components/tabs.md) · [Accordion](docs/components/accordion.md) · [Collapsible](docs/components/collapsible.md)

#### Accordion

[Accordion guide](docs/components/accordion.md).

#### Collapsible

[Collapsible guide](docs/components/collapsible.md).

### Tables

Compose native, compact, grouped and sticky-column tables.

[Native tables](docs/components/table.md)

### Data tables

Providers, sort state, selection, row actions and bookmarkable filters.

[Data tables](docs/components/data-table.md)

### Advanced tables

CSV downloads, column choices, lazy row details and staged inline edits.

[Advanced tables](docs/components/advanced-table.md)

### Bookmarkable table state

Providers, sort state, selection, row actions and bookmarkable filters.

[Data tables](docs/components/data-table.md)

### Pagination

Independent pagers, summaries, page sizes and native URL factories.

[Pagination](docs/components/pagination.md)

### Attachment displays

Stored file cards, image previews, downloads and grouped displays.

[Attachments](docs/components/attachments.md)

### User menu

Identity display, menu placements and native sign-in/sign-out integration.

[User menu](docs/components/user-menu.md)

### Theming

Customize step by step: options, your own classes, themes and tokens, skins, styling hooks and your own markup.

[Theming](docs/guides/theming.md)

#### Light, Dark and System mode

[Light, dark and system mode](docs/guides/mode.md).

#### Themes

[Application themes, chosen per user](docs/guides/theming.md#themes).

#### Status colours

[Success, info and warning colours](docs/guides/theming.md#status-colours).

#### Restyling components

[Styling hooks: the classes and attributes your CSS can select](docs/guides/theming.md#restyling-components).

#### Embedded styles

[Embedded bundle integration](docs/guides/theming.md#embedded-styles).

### Display components

Compose content into cards with caller-owned markup.

[Cards](docs/components/cards.md) · [Stat cards](docs/components/stat-card.md) · [Badges](docs/components/badges.md) · [Alerts](docs/components/alerts.md) · [Avatars](docs/components/avatars.md) · [Icons](docs/components/icons.md) · [Skeletons and spinners](docs/components/loading.md) · [Empty state](docs/components/empty-state.md) · [Separators](docs/components/separators.md) · [Keyboard keys](docs/components/keyboard.md) · [Code block](docs/components/code-block.md) · [Item](docs/components/item.md) · [Messages](docs/components/messages.md)

### Feedback

Inline validation, fenced feedback panels and feedback toasts.

[Feedback](docs/components/feedback.md)

## Building

```sh
./mvnw clean verify
```

No Node needed: the build installs a pinned Node LTS into `target/` and compiles the CSS with Tailwind CSS v4. The
jar ships only the finished CSS.

Run the showcase to explore the components with skin, light/dark and language controls:

```sh
./mvnw -B install -pl shadwick-core -am -DskipTests
./mvnw -B -pl shadwick-examples spring-boot:run
```

Open **http://localhost:8080/** for **Clover Studio**, a working agency workspace: create and edit
projects, complete tasks, prepare a downloadable client handoff and record invoice payments. The overview,
project screens and invoices share private, resettable session data. Commands and in-app navigation use
Ajax updates without full-page refreshes; native browsing/filtering remains available without script. Demo settings switch skins and the full interface between English and German; the header switches appearance.
See the [Clover Studio guide](docs/guides/clover-studio.md) for
the complete journey, design and data lifecycle. Try the [hosted Studio](https://shadwick-production.up.railway.app/) on Railway; existing `/studio` links continue to work.

The [live component catalog](https://shadwick-production.up.railway.app/components) is at **http://localhost:8080/components** locally. Its grouped navigation includes component search (Ctrl/⌘K), and each demo displays the actual Java and Wicket markup with copy controls and guide links.

While working on the CSS, `npm run watch:css` in `shadwick-core` (with a local
Node) rebuilds the bundles into `target/classes` on every change; reload the page to see it.

The browser checks (Playwright and axe-core, every page in all supported skins, light and dark) run with:

```sh
./mvnw verify -pl shadwick-examples -am -Pbrowser
# Optional: run every browser scenario for just one skin
./mvnw verify -pl shadwick-examples -am -Pbrowser -Dshadwick.browser.skins=nova
```

## Landing page

The static website lives in [`site/`](site/README.md), with an interactive component studio and a GitHub Pages
deployment workflow. See the site README for local preview and publishing instructions.

## License

Apache License 2.0. See [LICENSE](LICENSE), and [NOTICE](NOTICE) for the projects Shadwick adapts code from
(Shadleaf, shadcn/ui, Basecoat, Lucide).

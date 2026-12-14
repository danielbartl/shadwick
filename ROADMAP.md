# Shadwick roadmap: gaps found by planning the HelpDesk port

Written on 2026-11-28 against Shadwick 0.2.0 (`main`), while planning a port of
[HelpDesk](https://github.com/sivaprasadreddy/HelpDesk) from Thymeleaf + Shadleaf to Wicket + Shadwick.
HelpDesk uses 72 Shadleaf tags from 26 component families. 25 families map onto Shadwick 0.2.0; the gaps
below are the Shadwick-side work. Everything here is Spring-free and generic. Spring Security and Spring Data
glue belongs in the Wicket Spring Boot starter and is out of scope (see the end of this file).

Target: 0.3.0, released on 2026-12-07 with every item up to H3. The items B1–D3, found by the HelpDesk port, are
done for 0.4.0 (prepared for release on 2026-12-14). Breaking changes are allowed (see "Usability first" below).

## Overview

Work in this order. Sizes: XS under 2 hours, S up to a day, M 2–4 days, L more than a week.

| ID | Item | Need | Size | Depends on | Status |
| --- | --- | --- | --- | --- | --- |
| N1 | Icon registry for applications | Needed | S | — | Done |
| N2 | `SwAppLayout`: a start slot in the top bar (breadcrumbs) | Needed | S | — | Done |
| O1 | Small native select | Optional | XS | — | Done |
| O2 | `SwUserMenu`: sign out to a URL | Optional | S | — | Done |
| O3 | Attribute-level parity audit against Shadleaf | Optional | M | — | Done |
| O4 | Layout helpers | Optional | M | A decision (see item) | Done |
| O5 | Sizes for composed triggers, and inset menu labels | Optional | S | — | Done |
| O6 | Form details: legend as label, dropzone Browse label, combobox without chevron | Optional | S | — | Done |
| O7 | Heading levels for overlay, empty-state and dropzone titles | Optional | S | A decision (see item) | Done |
| O8 | Overlays open in a full page response | Optional | S | A decision (see item) | Done |
| O9 | Tooltip alignment | Optional | S | — | Done |
| O10 | Sidebar menu options | Optional | M | A decision (see item) | Done |
| O11 | Card header and footer borders | Optional | S | — | Done |
| L1 | KPI tile | Later | M | O4 | Done |
| L2 | Chat / messaging family | Later | L | A design spike (see item) | Done |
| L3 | Every Lucide icon | Later | M | N1 | Done |
| L4 | Toast default duration and a render-time loading button | Later | S | A decision (see item) | Done |
| L5 | Empty-state media and pagination link size | Later | XS | — | Done |
| T1 | Status colours: tokens and variants | Needed | M | — | Done |
| T2 | Application themes: a theme stylesheet setting and store | Needed | S | T1 | Done |
| T3 | Styling hooks as documented API | Needed | M | — | Done |
| T4 | Theming guide (the customization ladder) and example themes | Needed | M | T1–T3 | Done |
| S1 | Collapsible panel variant; progress look against Shadleaf 1.2.0 | Optional | XS | — | Done |
| S2 | Code block | Optional | S | — | Done |
| S3 | Item family | Optional | M | — | Done |
| S4 | `PARITY.md` against Shadleaf 1.2.0 | Needed | S | T1, S1–S3 | Done |
| H1 | Styled error pages | Needed | S–M | A decision (see item) | Done |
| H2 | `SwFilter`: counts and bookmarkable links | Needed | S | A decision (see item) | Done |
| H3 | Sign-in form (`OatLoginForm`) and a sign-in page recipe | Needed | S–M | A decision (see item) | Done |
| B1 | Applications can override Shadwick's texts | Needed | S | — | Done |
| C1 | Menu and user-menu entries that link to a URL | Needed | M | — | Done |
| C2 | `SwDropdownChoice.setPlaceholder`: the empty option's text | Needed | XS | — | Done |
| C3 | `SwLinkFilter.setDefault` | Needed | S | — | Done |
| C4 | `SwMessageInput`: required, and keeping a refused message | Needed | S | — | Done |
| C5 | `MessageSource.of(label)`: sources without a link | Optional | XS | — | Done |
| C6 | An email field without its address validator | Optional | S | — | Done |
| D1 | "Coming from Shadleaf" guide; Google Fonts in the CSP | Needed | S | — | Done |
| D2 | Spring Boot setup guide | Needed | M | B1, C1, C4 | Done |
| D3 | Data table, chart and stat card notes; the bulk bar's clear link renamed | Optional | XS | — | Done |
| W1 | WebMCP declarative tools (prototype idea) | Later | M | The declarative API in the WebMCP spec | Idea |

## Rules for every item

- **Verify first.** The claims below come from reading the 0.2.0 sources on 2026-11-28. Re-check them against
  HEAD before writing code, and correct this file if something has changed.
- **Decide before coding.** Where an item says "decide", lay out the options with a recommendation and wait for
  the maintainer's answer. Record the decision in `CLAUDE.md`.
- **Usability first.** The best API wins over compatibility: breaking changes to 0.2.0 are fine (maintainer,
  2026-12-04). List every break under "Changed" in `CHANGELOG.md`, with what an application has to change. Without
  an opt-in, defaults may still keep today's look where that is simply the better default.
- **Project conventions.** Follow `AGENTS.md` and the composition rules in `docs/CONTRIBUTING.md`. No Spring
  dependency. No inline scripts, event handlers or `style` attributes (strict CSP). No utility classes in the
  CSS bundles.
- **Quality bar.** All nine skins, light and dark, RTL, forced colors, a 320px viewport, WCAG 2.2 AA (axe in the
  browser tests). New user-visible strings in all nine message sets.
- **Docs.** Update the component guide with a `> **New in 0.3.0, not yet released.**` note (drop ", not yet
  released" at the 0.3.0 release); add every new public `Sw*` type to the
  `apis` list in `docs/catalog.json`; add a `CHANGELOG.md` entry under Unreleased.
- **API baseline.** Review the public/protected API diff, then update the baseline with
  `-Dshadwick.api.update=true` (`PublicApiTest`).
- **HelpDesk is a reference only.** Its repository has no license file. Use it to understand requirements;
  never copy its code, markup or CSS into Shadwick.
- **Verification.** Per item: `./mvnw -B verify`; the commands in `docs/CONTRIBUTING.md#verify` when docs change;
  the item's own focused browser tests (`-Pbrowser`, all nine skins) when markup, CSS or JavaScript changes. Fix
  failures without weakening assertions. The long `ShowcaseBrowserTest` run (`-Dshadwick.browser.skins=vega,sketch`)
  happens once per batch of items (for the O3 gap batch: after L5) and before any push, not after every item.
- **Finishing an item.** Tick its boxes, set its status in the overview, add a short checkpoint to `CLAUDE.md`,
  commit locally. Never push, tag, stage or publish.

## N1 — Icon registry for applications

Need: Needed · Size: S

`SwIcon` bundles 70 Lucide icons from `components/icons/lucide.properties`. The file says it was generated from
`lucide-static`, but the repository has no generator script and no pinned Lucide version. HelpDesk needs 27
icons, and 17 of them are missing: circle-plus, clipboard-list, file-question-mark, hard-hat, inbox,
layout-dashboard, life-buoy, loader, message-circle, rotate-ccw, server-crash, shield-alert, tags, ticket,
user-plus, user-x, wrench. `SwIcon.register(name, shapes)` exists, but it is documented only in Javadoc, takes
one icon at a time and writes to a JVM-wide static `ConcurrentHashMap`.

Re-checked against HEAD on 2026-11-29: all of the above holds (70 icons, 9,608 bytes, none of the 17 present).
Lucide publishes daily; 1.73.0 (2026-11-14) is the newest release at least two weeks old and has all 17 icons.
Seven of the 70 built-in icons differ from what 1.73.0 produces: circle-help, loader-circle (the spinner), moon
and sun draw differently; tag only adds `fill="currentColor"` to its dot; monitor and chevrons-up-down draw the
same shapes with different elements. Regenerating them would change how existing applications render (see the
additive rule).

Scope:

- [x] A reproducible generator: a pinned `lucide-static` (1.73.0) and `generate.mjs` in their own package,
      `shadwick-core/icons/`, writing `lucide.properties` from `names.txt`. Not in `shadwick-core/package.json`:
      lucide-static is 7.4 MB (56 MB unpacked) and Maven runs `npm ci` there on every build. The Lucide version is
      in the file header and in `NOTICE`. Run on demand; the output stays checked in.
- [x] Decided: regenerate the seven differing icons from 1.73.0 and record the change under Changed (nobody uses
      Shadwick in production yet).
- [x] Added the 17 icons above plus 60 common application icons (147 in all); `lucide.properties` grew from
      9,608 to 21,493 bytes.
- [x] Bulk registration: `ShadwickSettings.registerIcons(URL)`, plus `registerIcon(name, shapes)` and `getIcons()`.
- [x] Decided: application registrations live in `ShadwickSettings`; lookup is the application's icons, then
      `SwIcon.register`'s JVM-wide ones, then the bundled ones. (2026-12-04: `SwIcon.register` was removed in the
      usability cleanup; lookup is now the application's icons, then the bundled ones.)
- [x] Decided: malformed lines fail fast with the source and line number, and nothing from that file is added.

Done when:

- [x] `SwIcon.names()` contains the 17 icons, and a WicketTester test renders each (`IconRegistryTest`).
- [x] Bulk registration is tested, including malformed input (`IconFileTest`).
- [x] `docs/components/icons.md` covers `register`, bulk registration, the trust warning (shapes are written
      as they are), the 24×24 stroke style and the Lucide license for icons an application copies.
- [x] Any icon gallery on the site is updated: none exists; `site/assets/icons.svg` is the landing page's own
      sprite, not an `SwIcon` gallery, so it is unchanged. The icons guide lists every bundled name.
- [x] API baseline (three additions on `ShadwickSettings`) and `CHANGELOG.md` are updated.

## N2 — `SwAppLayout`: a start slot in the top bar

Need: Needed · Size: S

`SwAppLayout.html` renders the top bar as: sidebar trigger, the `appName` label, header navigation, and
`topNavExtra` inside `sw-site-header-end`. HelpDesk's header, like shadcn/ui's inset sidebar blocks, is:
trigger, a vertical separator, a breadcrumb trail, then actions at the end. There is no hook for the start
area. A breadcrumb can only go into `topNavExtra`, which is end-aligned, or the application has to compose
`SwSidebar` and `SwSiteHeader` by hand.

Re-checked against HEAD on 2026-11-29: all of the above holds. The "Collapses to icons" recipe showed its breadcrumb
in the page header above the title, not in the top bar.

Scope:

- [x] `protected Component newTopNavStart(String id)`. Decided: its default is `null`, which keeps the app-name
      label exactly as in 0.2.0; a returned component replaces the app name in a `sw-app-layout-start` slot.
- [x] Decided: the vertical `SwSeparator` belongs to `SwAppLayout`, rendered only when the hook returns content,
      and hidden by CSS whenever the trigger is hidden.
- [x] Decided: the layout overrides the hook (one hook, no breadcrumb model API) and returns a fragment holding a
      `<nav>` for `SwBreadcrumb`, fed by the page's own methods.
- [x] Decided: the slot is the same in header placement, before the navigation row; the separator hides there on a
      desktop with the trigger.
- [x] Decided: no seventh recipe. "Collapses to icons" (shadcn's sidebar-07 shape) moves its breadcrumb into the
      top bar; `docs/layouts/collapses-to-icons.md` prints the changed files.

Done when:

- [x] A rendering test shows that the output without an override matches 0.2.0 (`SwAppLayoutTest`; the whole page
      was also compared with HEAD before the change: identical apart from CSP nonces and whitespace).
- [x] The recipe passes the browser tests in all skins, on mobile (sheet) and on desktop with the sidebar
      collapsed to icons (`LayoutRecipeBrowserTest`).
- [x] `docs/components/app-layout.md`, the recipe docs, API baseline (one protected method) and `CHANGELOG.md` are
      updated.

## O1 — Small native select

Need: Optional · Size: XS

Shadleaf has `native-select size="sm"`. All nine skins already style
`.sw-native-select-wrapper[data-size='sm']`, but `SwDropdownChoice` has no setter for it, and
`SwDropdownChoice.html` renders the wrapper without `data-size`. The custom `SelectBehavior` already has
`Size.SMALL`.

Re-checked against HEAD on 2026-11-29: all of the above holds; every skin's size rules apply to `:not([multiple])`.

Scope:

- [x] `setSize(...)` on `SwDropdownChoice`, rendering `data-size` on the wrapper (a transparent container, so the
      select keeps its path). Decided: it reuses `SelectBehavior.Size`, the custom select's enum, so switching
      between `SwSelect` and `SwDropdownChoice` keeps the call. `DEFAULT` writes no attribute (0.2.0 markup).
- [x] Decided: `SwListMultipleChoice` gets no size; a list box's height comes from its rows, and the skins size
      only single selects.

Done when:

- [x] A WicketTester test asserts both sizes (`SelectFieldsTest`); the examples app shows both (`/selections`,
      Sizes), checked in all skins by `QuickParityBrowserTest`.
- [x] `docs/components/native-selects.md`, API baseline (`setSize`/`getSize`) and `CHANGELOG.md` are updated.

## O2 — `SwUserMenu`: sign out to a URL

Need: Optional · Size: S

Sign-out submits a hidden `StatelessForm` to Wicket and calls `signOut()`, which by default invalidates the
Wicket session. Applications whose sign-out lives elsewhere (Spring Security's `/logout`, Jakarta Security, an
OpenID Connect end-session URL) have to override it and redirect.

Re-checked against HEAD on 2026-11-29: all of the above holds.

Scope:

- [x] `setSignOutUrl(String)` / `setSignOutUrl(IModel<String>)`: a plain hidden form posts natively to that URL,
      without a Wicket listener (the component's own form is hidden and refuses with 403). Decided: a path starting
      with `/` is relative to the servlet context, so `/logout` works under any context path; full URLs and other
      paths are used as given.
- [x] Decided: `setSignOutFields(IModel<Map<String, String>>)`, read once per render, so a dynamic field name
      (Spring's `token.getParameterName()`) works. No Spring type.
- [x] The current behavior stays the default (no URL: 0.2.0 markup and hooks). The forms stay outside
      `role="menu"`; keyboard and focus behavior are unchanged.

Done when:

- [x] Both modes are tested: `SwUserMenuTest` (markup, context path, full URLs, escaping, reads, refusal) and a
      browser case posting to the examples app's `/demo-sign-out` with a token, with and without JavaScript.
- [x] `docs/components/user-menu.md` ("Signing out elsewhere"), API baseline (three setters) and `CHANGELOG.md`
      are updated.

## O3 — Attribute-level parity audit against Shadleaf

Need: Optional · Size: M

`CLAUDE.md` records family-level parity with Shadleaf (checked on 2026-11-04) and says that is not a claim of
full parity for every part or variant. The HelpDesk check covered 26 families and found two attribute-level
gaps (N2 and O1). The rest of the catalog has not been checked at that level.

Done on 2026-11-29 against Shadleaf 1.1.0 (dd2e07a): [PARITY.md](PARITY.md). Of 315 attributes on 52 component
pages, 215 are the same, 65 covered by design, 15 partial and 20 missing. Charts, data, disclosure and calendars are
complete; the gaps are small options, mostly in the sidebar, overlays and composed triggers.

Scope:

- [x] For each Shadleaf component page (its attribute table, from `shadleaf.dev/current/llms.txt` and
      `components/<name>.md`), list each attribute's Shadwick counterpart or mark it missing.
- [x] Skip what Wicket covers by design: `th:field`, slots and htmx attributes (also Spring Data, ids, element
      choice and events), marked "By design" rather than left out.
- [x] Add a new item to this roadmap for each real gap, with its need: O5–O11 (Optional) and L4–L5 (Later); the
      partial icon set is L3.
- [x] Decided: the parity table is `PARITY.md` at the repository root, next to this file, not published; it
      covers the component pages only (not layouts or guides).

Done when:

- [x] The parity table exists and its gaps are items in this file.

This needs network access to shadleaf.dev. Without it, use a local Shadleaf checkout.

## O4 — Layout helpers

Need: Optional · Size: M

Shadwick promises that applications need no Tailwind setup, so each application writes its own page layout
CSS. HelpDesk's 122-line stylesheet re-creates primitives most applications need: a vertical stack, a toolbar
or cluster, row actions, muted text, tabular numbers, and auto-fit grids for cards and charts. `SwFieldGroup`
already covers form stacking, and table `data-align` covers cell alignment.

Checked against HEAD (2026-12-04): the bundles have no layout classes (`CssBundleTest` only requires every class
selector to start with `sw-`, and all rules sit in `@layer components`, below an application's utilities). Skins
have no shared spacing scale; each component's gaps are written per skin. Shadwick's own examples re-create the
same primitives in `examples.css` (`.ex-row`, `.ex-muted`, `.ex-layout-toolbar`, `.ex-layout-stats`,
`.ex-display-grid`). Wicket Oat has them as behaviors: `Oat.Behaviors.hstack()`/`vstack()` (`StackBehavior`, class
`hstack`/`vstack`) and a 12-column `row()`/`col(span)`/`container()` (`GridBehavior`).

Decide first: `CLAUDE.md` says the bundles emit no utility classes, so that an application's utilities always
win. Decide whether a few layout classes in `@layer components` fit that rule, whether they become behaviors
on containers (for example `Sw.Behaviors.stack()`), or whether this stays a documented recipe.

Decided (maintainer, 2026-12-04): a small set of `sw-` classes in `@layer components`, mirrored by behaviors, with
Wicket Oat's names: `sw-hstack`/`sw-vstack` (`Sw.Behaviors.hstack()`/`vstack()`, `StackBehavior`) and `sw-grid`
(`Sw.Behaviors.grid()`, `GridBehavior`), plus `sw-muted` and `sw-numeric` with `Sw.Behaviors.muted()`/`numeric()`.
Options are `data-gap` (`sm`, `lg`), `data-justify` (`center`, `end`, `between`) and `data-min` (`sm` 12rem,
default 16rem, `lg` 24rem). Oat's 12-column `row`/`col` grid has no counterpart.

Scope:

- [x] A small set: hstack, vstack, grid (auto-fit with a fixed set of minimum column widths, because `style`
      attributes are not allowed), muted text and numeric. Gaps come from each skin's spacing, so every skin
      keeps its density.
- [x] Logical properties for RTL; works in the standalone and embedded bundles.
- [x] Decide whether behaviors mirror the classes (yes, all five).

Done when:

- [x] The CSS works across the nine skins; an examples page (`/layout-helpers`) and a docs guide
      (`docs/components/layout-helpers.md`) exist.
- [x] Browser tests pass at 320px and on desktop; `CHANGELOG.md` is updated.

## O5 — Sizes for composed triggers, and inset menu labels

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

Components that own their trigger button take a variant but not a size: `SwThemeToggle` (Shadleaf: `size` of the icon
sizes), `SwPopover` and `SwDropdown` (`setTriggerVariant` only), and `SwConfirmDialog`'s action buttons. Shadleaf's
`sl:dropdown-menu-label` has `inset`; `Sw.Behaviors.dropdownMenuLabel()` doesn't.

Scope:

- [x] `SwThemeToggle.setSize` (icon sizes only), `SwPopover.setTriggerSize`, `SwDropdown.setTriggerSize`.
- [x] Decided: on `SwDialog` and inherited by `SwSheet` and `SwConfirmDialog`: `setTriggerSize` and `setButtonSize`
      (Cancel and Confirm; text sizes only).
- [x] Inset labels: `Sw.Behaviors.dropdownMenuLabel().setInset(true)` (`DropdownMenuLabelBehavior`). All nine skins
      already styled `[data-inset]` labels. The browser check found the inset 2–4 px off an icon item's text in
      lyra, nova, rhea and sera (for items too, since 0.2.0); fixed to padding + icon + gap (recorded under Changed).

Done when:

- [x] Default markup is unchanged; tests (`TriggerSizeTest`, `QuickParityBrowserTest` in all skins), docs, API
      baseline (additions only) and `CHANGELOG.md` are updated.

## O6 — Form details: legend as label, dropzone Browse label, combobox without chevron

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

Three small form options Shadleaf has: `sl:field-legend variant="label"` (a legend the size of a field label; the
skins already style `.sw-field-legend[data-variant='label']`, but `SwFieldset` can't set it), a per-field Browse
label on the dropzone (Shadwick has only the application-wide resource keys) and `sl:combobox show-trigger="false"`
(the chevron is always there on a single combobox).

Scope:

- [x] `SwFieldset.setLegendVariant(LegendVariant.LABEL)`, rendering `data-variant="label"`. The browser check found
      lyra and sketch drawing a label legend heavier than a field label (also `SwCustomField`'s since 0.2.0); fixed.
- [x] `SwFileDropzone.setBrowseLabel(String/IModel)`, falling back to the resources. Decided: `setTitle` too.
- [x] `SwCombobox.setShowTrigger(false)` / `ComboboxBehavior.setShowTrigger`; the script drops the chevron as it
      already did for a multiple combobox, so no CSS change was needed.

Done when:

- [x] Default markup is unchanged; tests (`FormDetailsTest`, `QuickParityBrowserTest` in all skins), docs, API
      baseline (additions only) and `CHANGELOG.md` are updated.

## O7 — Heading levels for overlay, empty-state and dropzone titles

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

Shadleaf lets the page choose the heading level of dialog, alert-dialog and sheet titles (default 2), popover titles
(default: no heading), empty-state titles (default: no heading) and the dropzone title. Shadwick fixes them:
`aria-level="2"` on dialog, confirm-dialog, sheet and popover titles, an `<h3>` for the empty state, and no heading
on the dropzone. `SwFormErrors.setHeadingLevel` and `SwAccordion.setHeadingLevel` already exist.

Scope:

- [x] Decided: `setHeadingLevel(Integer)` on all of them (`SwDialog`, inherited by `SwSheet` and `SwConfirmDialog`;
      `SwPopover`, `SwEmptyState`, `SwFileDropzone`), 1 to 6, `null` for plain text; defaults unchanged.
- [x] Implemented, keeping 0.2.0 markup by default. The empty state changes its real element (`<hN>` or `<p>`).

Done when:

- [x] Tests cover each level and the default (`HeadingLevelTest`, `QuickParityBrowserTest` in all skins); docs, API
      baseline (additions only) and `CHANGELOG.md` are updated.

## O8 — Overlays open in a full page response

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

Shadleaf's `open` renders a dialog, alert dialog or sheet already open, for a server response such as a form
redisplayed with errors. `SwDialog`, `SwConfirmDialog` and `SwSheet` open only through `open(target)` over Ajax;
a full page render (for example without JavaScript) can't show one open.

Scope:

- [x] Decided: yes, JavaScript only. `SwDialog.open()` (inherited by `SwSheet`, `SwConfirmDialog`) marks the dialog
      open for the next full render, and the existing DOM-ready `showDialog` script opens it as a modal; without
      JavaScript it stays closed (documented). No script or markup change.
- [x] Implemented, keeping focus, fade-in and the open-across-re-render behavior (`open(target)` shares the state
      change).

Done when:

- [x] Tests (`SwDialogTest`; `QuickParityBrowserTest` in Chromium and Firefox, with and without JavaScript), docs,
      API baseline (additions only) and `CHANGELOG.md`.

## O9 — Tooltip alignment

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

`sl:tooltip-content align` (`start`, `center`, `end`) has no counterpart: `TooltipBehavior` always centres the tooltip
along its side (`setPlacement` covers the side).

Scope:

- [x] `TooltipBehavior.setAlign(Align)` (START, CENTER default, END). The popup CSS already handled `data-align` for
      tooltips; the script had hard-coded `center`. The arrow stays centred on the tooltip, as in Shadleaf.

Done when:

- [x] Browser tests in all skins (LTR and RTL, `QuickParityBrowserTest`); docs, API baseline (additions only) and
      `CHANGELOG.md`.

## O10 — Sidebar menu options

Need: Optional · Size: M · From [PARITY.md](PARITY.md)

The sidebar has most of Shadleaf's structure, but not these options: the trigger's variant and size
(`SwSidebarTrigger` is always ghost/icon-sm), menu button variant (`outline`) and size (`sm`, `lg`), sub-item size
(`sm`), disabled menu items, a screen-reader label for a badge ("12 unread messages"), groups that don't collapse
(Shadwick's groups are always native `details`) and groups hidden in the icon rail (`icon-hidden`).

Scope:

- [x] Decided (2026-12-04): the maintainer accepts breaking changes for now and wants the most usable API, so the
      "additive only" rule is waived for this item. Per-entry options are `MenuItem` record components with `with…`
      methods (`withSize`, `withVariant`, `withDisabled`, `withBadgeLabel`, `withCollapsible`, `withIconHidden`); the
      old constructors remain; record patterns over `MenuItem` break (CHANGELOG "Changed"). `SwSidebar.setSize` /
      `SwAppLayout.sidebarSize()` set a default size; `SwSidebarTrigger.setVariant` / `setSize`.
- [x] All eight options implemented. The skins already styled sizes, the outline variant, disabled entries and
      icon-hidden groups; only a non-collapsible group's label needed one structural rule (no chevron).

Done when:

- [x] Default markup is unchanged; core (`SidebarOptionsTest`) and browser tests (`QuickParityBrowserTest`: icon rail,
      phone panel, all skins; `LayoutRecipeBrowserTest`), docs, API baseline and `CHANGELOG.md`.

## O11 — Card header and footer borders

Need: Optional · Size: S · From [PARITY.md](PARITY.md)

Shadleaf's card header and footer take `border`: a dividing line with matching spacing.

Re-checked (2026-12-04): all nine skins have drawn it since 0.1.0 (`data-border:` rules ported from Shadleaf); it was
only undocumented and untested, so the parity audit missed it.

Scope:

- [x] `data-border` on the caller's `sw-card-header` / `sw-card-footer` markup (no Java API needed: the parts are the
      caller's markup). No CSS change; lyra and nova draw every footer's line anyway, as in Shadleaf.

Done when:

- [x] Browser check in all skins (`QuickParityBrowserTest`), a bordered card on `/display`, docs and `CHANGELOG.md`.

## L1 — KPI tile

Need: Later · Size: M

Dashboards repeat a label, a large value and often a change against a previous period. HelpDesk's analytics
page builds four of them from a small card and one class.

Checked against HEAD (2026-12-04): Wicket Oat has this as `OatStatCard` (a `Border` on e.g. `<article>`: label,
value — a `Number` formatted with grouping, a `String` as given — `setChange(percent, higherIsBetter)` as a green or
red badge such as `+12.5%`, `setTrend(list)` as a sparkline, `setHint(model)`, and anything in the body below the
figure). Shadleaf has no counterpart; shadcn's "section cards" block is a card with a muted label, a large value and an
outline badge with a trending icon. Shadwick's value formatting lives in the package-private
`chart/ChartValues.format`, reached only through `SwChart.ValueFormat` and `setCurrency`; `SwSparkline` (decorative,
`aria-hidden`) exists; the themes have no success colour (badge variants end at `destructive`); `trending-up` and
`trending-down` are bundled icons. O4's `sw-grid` lays tiles out.

Decided (maintainer, 2026-12-04): `SwStatCard` with `OatStatCard`'s shape (a `Border` drawn as a card; the tag's
content goes in the footer); `SwChart.ValueFormat` moves to a shared top-level `ValueFormat` (breaking for charts);
the change is an outline badge with a sign and a trending icon, in the destructive colour only when it goes the bad
way (`setChange(percent, higherIsBetter)`), because the themes have no success colour; the label is a paragraph unless
`setHeadingLevel` makes it a heading.

Scope:

- [x] A component (`SwStatCard`) with a label, a value with locale formatting (the shared `ValueFormat`,
      `setCurrency`, or a custom formatter; other values through Wicket's converter), an optional hint, an optional
      change with its direction shown in text as well as color, an optional sparkline (`SwSparkline`) and an
      optional link (the tag's own content).
- [x] Works inside O4's grid; the application chooses the heading level.

Done when:

- [x] Component, docs page with a catalog entry, examples route (`/stat-cards`), browser and axe tests,
      translations for any built-in strings (none: the change is a number), API baseline and `CHANGELOG.md`.

## L2 — Chat / messaging family

Need: Later · Size: L

Wicket Oat has `OatMessageList<T>` (author, text, time and avatar per message, in an `<ol>`) and
`OatMessageInput` (a text box and Send over Ajax that empties after sending); shadcn/ui and Shadleaf have no chat
component, so the markup and look are Shadwick's own, from shadcn's tokens and existing parts (avatar, card,
button, skeleton). HelpDesk's AI assistant shows the requirements: a conversation of user, assistant and error turns;
a pending turn while the answer is generated; sources under an answer; an action card (create a ticket from a draft);
and a composer that clears after sending.

Start with a design spike: a short design note for the maintainer to approve before any code.

### Design note (2026-12-05)

Two components with Oat's names and constructors, so `OatMessageList`/`OatMessageInput` move by renaming; they serve
a ticket's comments as well as an assistant.

```java
SwMessageList<Turn> conversation = new SwMessageList<>("conversation", turns, Turn::author, Turn::text, Turn::at)
        .setRowKey(Turn::id)                                   // stable ids, so only new turns are announced
        .setMine(Turn::fromCurrentUser)                        // the reader's own turns
        .setVariant(turn -> turn.failed() ? MessageVariant.ERROR : MessageVariant.DEFAULT)
        .setSources(Turn::sources)                             // List<MessageSource(label, url)> under a turn
        .setActions((id, turn) -> new DraftTicketCard(id, turn))  // a slot under a turn: an action card, Retry
        .setPending(assistant.answering(conversationId));      // IModel<Boolean>: a pending turn while true
add(conversation);
add(new SwMessageInput("composer", text -> assistant.ask(conversationId, text)).setUpdates(conversation));
```

- **List:** a native `<ol>` of `<li class="sw-message">`: avatar (initials, or `setAvatar` with an image), a header with
  author and `<time datetime>` (locale formatting as `SwTimeline`, explicit `ZoneId`), the text and the optional
  sources and actions. Text is escaped and keeps its line breaks; `setContent((id, turn) -> …)` replaces it with an
  application component (for example Markdown the application renders and sanitises). Rows are read once per request.
- **Presentation:** `setPresentation(THREAD)` (the default, Oat's look: every message at the start, for comments) or
  `CHAT` (the reader's own turns as bubbles at the end, the others at the start, for an assistant), per list, styled
  in all nine skins.
- **Pending turn:** while the pending model is true, a last turn shows the assistant's avatar and a "Writing a reply…"
  skeleton. It is an `SwLazyLoadPanel` whose `isContentReady()` is the model turning false (the application's
  background work; Shadwick starts no threads); then the list re-renders and the answer is an ordinary turn. Without
  JavaScript its native "Load" link checks again.
- **Composer:** an `SwTextArea` (label "Message" for screen readers, placeholder) and an `SwSubmitButton` "Send" in a
  form that also posts without JavaScript. `onSend(text)` gets the stripped text (blank is not sent); with Ajax the
  composer then refreshes `setUpdates(...)` components, empties the box and keeps the focus in it; `onSent(target)` is
  an overridable hook for toasts. Ctrl/Cmd+Enter always sends; `setEnterSends(true)` makes plain Enter send
  (Shift+Enter adds a line), never during IME composition or from a touch keyboard. By default Enter adds a line.
- **Announcements:** the list is not a live region (Wicket's whole-list replacement would re-announce every turn).
  A polite `role=status` beside it, outside the replaced markup, gets "<author>: <text>" for each new turn that isn't
  the reader's own, found by row key in `shadwick.js`; the first render and re-renders announce nothing new. The error
  variant is announced the same way, with its error label.
- **Scrolling:** after an update the shared script scrolls the newest turn into view (the list's own scroll box if
  the application gives it a height, else the page), only if the previous newest turn was in view, so reading older
  turns is never interrupted; instant under reduced motion. No inline JavaScript.
- **Texts (nine languages):** Message, Write a message…, Send, Sources, Writing a reply…, Error.
- **Examples:** `/messages`: a ticket's comment thread (`THREAD`) and an assistant (`CHAT`) whose scripted fake replies
  come from an examples-only `CompletableFuture` with a delay, including an error turn with Retry, sources and a
  "Create ticket" action card. No AI dependency.

Decided (user, 2026-12-05): Oat's names (`SwMessageList`, `SwMessageInput`); both presentations, per list, `THREAD`
by default; Enter sends only with `setEnterSends(true)`, Ctrl/Cmd+Enter always; text stays plain (escaped, line breaks
kept) and Markdown is the application's, through `setContent`.

Scope:

- [x] A message list: an ordered list of turns with role, author and time; escaped text; optional application
      content per turn.
- [x] A pending turn built on `SwLazyLoadPanel`, using `isContentReady()` for background work, with a
      skeleton or "thinking" state.
- [x] A composer from `SwTextArea` and `SwSubmitButton` that clears and keeps focus after an Ajax submit.
      Decide whether Enter sends.
- [x] New assistant turns announced politely through a live region, without double announcements; the newest
      turn scrolled into view by the shared script, with no inline JavaScript.
- [x] A sources list and an action slot per turn.
- [x] Translations of built-in labels in all nine languages.

Done when:

- [x] The spike is approved, then the component family, docs and an examples route with scripted fake replies
      (no AI dependency) exist.
- [x] Browser and axe tests pass, including reduced motion and assertions on the live region's content.

## L3 — Every Lucide icon

Need: Later · Size: M

Even with N1's curated set, applications will keep needing more icons, and copying SVG paths by hand doesn't
scale.

Planned as an optional artifact (`dev.jbaby:shadwick-icons-lucide`). Checked on 2026-12-06: the whole of Lucide
1.73.0 is 2,055 icons, 391 KB as `name=<shapes>` lines and about 89 KB compressed (+3% on the 2.9 MB core jar), and
Shadleaf bundles all of Lucide in its main jar. Lucide 1.73.0 also renamed eight of the 147 bundled names (`trash-2`,
`circle-alert`, `triangle-alert`, …), keeping them as aliases.

Scope:

- [x] Decided (2026-12-06): every Lucide icon in the core jar, so there is no module to activate and nothing to add to
      the release automation. Lucide's 304 old names resolve to the renamed icon, as in Shadleaf; `SwIcon.names()`
      lists the current names only.
- [x] N1's script generates the whole set (`lucide.properties`) and the old names (`lucide-aliases.properties`, each
      matched to exactly one current icon by its shapes); `names.txt` is gone. The bundled files are read on first use.
- [x] Fixed on the way: the script dropped attributes with digits, so every `<line>` lost `x1`/`y1`/`x2`/`y2` and drew
      nothing (eight icons since N1, never released). It now fails on an attribute it can't read, and `IconFileTest`
      checks each element's placing attributes.
- [x] An unknown name fails with the closest names (edit distance) and the Lucide version, not a list of every name.
- [x] Lucide's ISC license and version in `NOTICE`; the size is in the guide and `CHANGELOG.md`.

Done when:

- [x] Every Lucide icon renders by its current or old name, every earlier bundled name keeps working
      (`IconRegistryTest`), and `docs/components/icons.md` explains it.

## L4 — Toast default duration and a render-time loading button

Need: Later · Size: S · From [PARITY.md](PARITY.md)

Two Partial rows: the toaster's default duration is fixed at five seconds (each toast can set its own; Shadleaf's
`sl:toaster duration` sets the default), and a button can show its busy state only during an Ajax request
(`setBusyIndicator`), not when the page renders (Shadleaf's `loading`, for work the server knows is running).

Scope:

- [x] `ShadwickSettings.setToastDuration(Duration)` used by every toast without its own. Feedback-message toasts
      stay until dismissed, as before (by design).
- [x] Decided (2026-12-04): render-time loading fits Wicket as `setLoading(IModel<Boolean>/boolean)` on `SwButton` and
      `SwSubmitButton` (not on `ButtonBehavior`): disabled (callbacks refused), `aria-busy`, server-rendered spinner
      and the existing `AjaxBusyBehavior.loading` text; no JavaScript.

Done when:

- [x] Tests (`LoadingButtonTest`, `QuickParityBrowserTest` in all skins with and without JavaScript), docs, API
      baseline and `CHANGELOG.md`.

## L5 — Empty-state media and pagination link size

Need: Later · Size: XS · From [PARITY.md](PARITY.md)

`SwEmptyState` shows only an icon on a muted square; Shadleaf's `sl:empty-header variant="default"` shows any media
as it is (an avatar, an illustration). Shadleaf's pagination links take a size; Shadwick's keep the icon size.

Scope:

- [x] `SwEmptyState.setMedia(Component)` (MEDIA_ID) beside `setIcon`; the skins already styled media without
      `data-variant` (Shadleaf's default variant), so no CSS change.
- [x] `SwPagingNavigator.setSize(EXTRA_SMALL/SMALL/DEFAULT/LARGE)`: Previous/Next take that size, page numbers the
      matching icon size (Shadleaf sizes only the page links; one size keeps all links the same height). Caller-built
      pagination already had `paginationLink().setSize`.

Done when:

- [x] Tests (`EmptyMediaAndPagerSizeTest`, a `QuickParityBrowserTest` case in all skins), docs, API baseline and
      `CHANGELOG.md`.

## Shadleaf 1.2.0 and application themes (added 2026-12-04)

Shadleaf 1.2.0 (2026-12-03) adds status colours, an item and a code block component, a collapsible panel and a
progress bar, and documents every component's styling hooks as API. Wim Deblauwe's post "Customizing your application
with Shadleaf" (2026-12-03) describes the adjustability ladder: props, pass-through attributes, token overrides, a
skin, your own CSS rules against the styling hooks, and owning the template. HelpDesk applied it with four theme
stylesheets (`aurora`, `fern`, `orchard`, `siva`) chosen by one property and loaded after Shadleaf's CSS. HelpDesk has
no license: use it to understand the feature, never copy its CSS.

Checked against HEAD (2026-12-04): Shadwick's tokens sit in `@layer base` and its components in `@layer components`,
so an application's unlayered CSS already wins in any load order; `--font-sans` is overridable in the standalone
bundle (the embedded one inherits the host's font); the theming guide says shadcn and tweakcn themes drop in. Missing:
status tokens, a way to load a theme stylesheet (apps never add `<link>` tags), documented styling hooks, the ladder as
a guide, and example themes. "Theme" then named light/dark in Shadwick (`ThemeBehavior`, `SwThemeToggle`); T2
renamed that to mode.

Decided (maintainer, 2026-12-04): a theme setting plus an optional per-user store, like skins; styling hooks
generated and checked by an approval test; two or three original example themes with a switcher in the examples app;
and all of 1.2.0's components and variants below.

### T1 — Status colours: tokens and variants

Status: **Done** (2026-12-04).

Checked against HEAD (2026-12-04): Shadleaf 1.2.0's status rules are its destructive rules with the status tokens
(`--x-text` for text, `--x-icon` for toast icons, `--x-bg/-border/-text/-description/-close` for rich toasts), in all
nine skins; sera's badge is text-only and its alert keeps the accent bar, sketch adds the border. Shadwick's toasts
coloured only an error's icon (vega, lyra, nova) and feedback toasts marked errors `destructive` (whole text red).

Decided (maintainer, 2026-12-04): every feedback level in its status colour (override
`SwFeedbackPanel.getVariant`); a good stat-card change green, a bad one red; toasts like Shadleaf (icons always, the
whole toast with the app-wide `setToastRichColors(true)`); only the enums grow, no shortcuts. Feedback toasts now use
the same variants as `Sw.toast` (an error is `error`, no longer `destructive`).

- [x] `--success`, `--info` and `--warning` (light and dark) beside `--destructive`, and the derived parts
      (`--success-text`, `-bg`, `-border`, `-icon`, …, and `--error-*` from `--destructive`), Shadleaf's names and
      oklab mixes, registered as Tailwind colours.
- [x] `BadgeBehavior.Variant` and `AlertBehavior.Variant` get `SUCCESS`, `INFO`, `WARNING`, in every skin.
- [x] Toasts: every variant's icon in its colour in every skin; `ShadwickSettings.setToastRichColors(true)` colours the
      whole toast (`data-rich-colors` on the toaster).
- [x] `SwFeedbackPanel` and feedback toasts map Wicket's levels to the variants (debug stays plain).
- [x] L1 revisited: a good change on `SwStatCard` is `success`, a bad one `destructive`, none `outline`.
- [x] Tests: `CssBundleTest` (every skin and bundle), core tests, QuickParity `whenStatusVariantsRender_thenTheirColoursTellBadgesAlertsAndToastsApart`
      and `givenRichColours_whenAToastShows_thenTheWholeToastIsColoured` (all skins, axe contrast); docs, `CHANGELOG.md`, API baseline.

### T2 — Application themes: a theme stylesheet setting and store

Status: **Done** (2026-12-04).

Checked against HEAD (2026-12-04): Wicket Oat's themes are an `OatTheme(value, label, icon)` record with
`setDefaultTheme`, `addTheme`/`setThemes`/`findTheme`, a name-keeping `OatThemeStore` and `OatThemeSwitcher`;
Shadwick used "theme" for light/dark in ~170 places.

Decided (maintainer, 2026-12-04): light/dark becomes the *mode* (breaking rename: `ModeBehavior`, `Mode`,
`SwModeToggle`, `Sw.Behaviors.mode()`, `setDefaultMode`, `setModeStorageKey`, `ShadwickMode`, `sw-mode-*`), so
"theme" means a colour theme as in Oat and Shadleaf; a theme is Oat's shape, `Theme(name, label, stylesheet)`, with a
name-keeping `ThemeStore` and no bundled store; themes are independent of skins; no library switcher yet (the examples
get one in T4). The toggle's label became "Appearance".

- [x] `setDefaultTheme(Theme)`: the stylesheet is rendered right after the skin's in `Shadwick.renderResources` (every
      page, both bundles, nonce; components add it with the skin when `setAddResources(false)`); `null` for none.
- [x] `addTheme`, `setThemes`, `findTheme`, `ThemeStore`, `getCurrentTheme`/`setCurrentTheme`, `Theme.current()`; a page
      keeps its skin and theme for Ajax updates (one `Look` in page metadata).
- [x] Tests (`ShadwickTest`): order after the bundle, nonce, embedded bundle, store round trip and fallback, Ajax,
      serialization, validation. Docs (theming guide), `CHANGELOG.md`, API baseline.

### T3 — Styling hooks as documented API

Status: **Done** (2026-12-04).

- [x] Per component: its parts (`sw-*` classes), props (`data-*` attributes such as `data-variant`, `data-size`) and
      states (native and ARIA attributes, `data-sw-*`), generated from the CSS and markup into a "Styling hooks"
      section of each component guide.
- [x] An approval test fails when a hook is added, renamed or removed until the generated list is updated, so a
      change is deliberate; renames are breaking and go under "Changed".

Decided (user, 2026-12-04): the hooks come from Shadwick's compiled CSS (every skin and bundle), not from a hand-kept
list; an approved list (`styling-hooks.txt`, `-Dshadwick.hooks.update=true`) plus generated guide sections; grouped
as parts, props and states; every listed hook is API (no exclusion list). Guides claim class prefixes through
`hooks` in `docs/catalog.json`; `StylingHooksTest` keeps the explicit list of state attributes. The scan found one
dead sketch selector (`.sw-month-view-day-:where(...)`), now removed.

### T4 — Theming guide and example themes

Status: **Done** (2026-12-04).

- [x] Rewrite `docs/guides/theming.md` as the ladder for Wicket: setters, your own attributes and classes in the
      templates, token overrides (with a `.dark` block, fonts, radius, status colours), a skin, your own CSS rules
      against the styling hooks, your own markup (Wicket markup variations or a subclass). Cascade layers explain why
      no `!important` is needed. Note that the default CSP blocks remote fonts: self-host them or allow the host.
- [x] Two or three original themes in the examples app (tokens only; tokens with a skin; tokens with their own
      rules), switchable next to the skin switcher, checked in light and dark with axe.

Decided (user, 2026-12-04): the theme switcher sits in the showcase header next to the skins (`?theme=`, kept in the
session) plus a `/themes` page; Clover Studio keeps its own green branding. Three themes: Harbor (tokens only), Paper
(tokens made for sera, serif system font) and Console (monospace, green, rules against the hooks). Themes stay
independent of skins: the `/themes` page offers "Try it with sera". The mode API reference moved to its own guide,
`docs/guides/mode.md`. Themes use system fonts (no font files); the guide explains self-hosting.

### S1 — Collapsible panel variant; progress look

- [x] `SwCollapsible` gets Shadleaf's `panel` variant (a muted panel with padded content) in every skin.
- [x] Compare `SwProgress` with Shadleaf 1.2.0's progress CSS per skin and align the look where it differs.

Decided (user, 2026-12-05): `SwCollapsible.setVariant(CollapsibleBehavior.Variant.PANEL)` as in Shadleaf; the
trigger's button look moved to `setTriggerVariant`/`setTriggerSize` (breaking). Progress and meter take Shadleaf's
per-skin height, corners and muted track (every skin differed; the track was primary-tinted under every variant) and
its value transition; Shadwick keeps its variants, the moving indeterminate stripe and the native forced-colours look.
The panel's content is inset by the button's padding plus border, so it lines up exactly with the label (Shadleaf's is
1–2px off).

### S2 — Code block

- [x] A code block component (monospace, keeps whitespace, scrolls long lines, a copy button with a localized,
      announced result), following Shadleaf's markup and CSS; works without JavaScript (no copy button then) and
      under strict CSP.

Decided (user, 2026-12-05): `SwCodeBlock(id, text)` with `setWrap`, `setCopyable` and `setLanguage` (writes
`class="language-…"` on the `<code>` for an application's highlighter; Shadwick ships none), plus
`Sw.Behaviors.codeBlock()` for your own `<pre>` without a copy button. No height option: the guide shows a
`max-height` rule. The copy script lives in `shadwick.js` (no Alpine); the button uses `ButtonBehavior` and a label
`TooltipBehavior`.

### S3 — Item family

- [x] shadcn's Item as in Shadleaf 1.2.0: item, media (icon, avatar, image), content, title, description, actions,
      header, footer, group and separator; variants and sizes; as a link. Components and behaviors, Oat-style API;
      plan the API before coding.

Decided (user, 2026-12-05): three layers. `SwItemGroup<T>(id, rows, title)` is Oat's `OatList` with shadcn's names
(`setDescription`, `setMedia`/`setIcon`/`setImage`, `setActions`/`addAction`, `setHeader`/`setFooter`, `setLink`,
`setOnClick`, `setEmptyState`, `setSeparators`, `setLayout`), rendered as a native `<ul>`; `SwItem` is one item with
the same options; `ItemBehavior`, `ItemGroupBehavior`, `ItemMediaBehavior` and `ItemTitleBehavior`
(`Sw.Behaviors.item/itemGroup/itemMedia/itemTitle`) style caller markup, the other parts are classes. A link item puts
the link on the title (`.sw-item-link`) and stretches it over the item, so actions stay buttons (Shadleaf's `as="a"`
wraps the item in the link). Per-skin look follows Shadleaf 1.2.0.

### S4 — `PARITY.md` against Shadleaf 1.2.0

- [x] Re-run the attribute audit against Shadleaf 1.2.0 and add rows for the new attributes and components.

Done on 2026-12-05 against Shadleaf 1.2.0 (b3065f5c): Shadleaf generates its attribute tables from the templates'
`<sl:prop>` declarations, and those of 1.1.0 and 1.2.0 differ by exactly what T1 and S1–S3 added (Code Block, Item,
`collapsible variant`, `toaster rich-colors`, the status variants of `alert` and `badge`) plus a Progress page without
props of its own. 55 pages, 325 attributes: 258 Same, 66 By design, 1 Partial (the icon set, L3), 0 Missing. No new gap.

## Before the HelpDesk port (added 2026-12-06)

Checked against HelpDesk `0d6a44b` (2026-12-04): since this roadmap was planned it only added themes (T1–T4 cover
them). Its own CSS is now covered by L1 (KPI tiles), L2 (chat and comments), O4 (stacks, toolbars, row actions,
muted and numeric text) and the description list. Three gaps remain that every Wicket application has too.

Decided (maintainer, 2026-12-06): HelpDesk's Siva theme is part of the port, not of Shadwick: the port loads it as a
`Theme` with its rules rewritten against the `sw-` styling hooks and its font self-hosted (no Google Fonts request).
The maintainer clarifies HelpDesk's license with its author before anything of the port is made public.

### H1 — Styled error pages

Need: Needed · Size: S–M · Status: **Done** (2026-12-06)

HelpDesk has 403, 404 and 500 pages. Wicket's own error pages (`AccessDeniedPage`, `PageExpiredErrorPage`,
`InternalErrorPage`: 403, 410, 500) are plain HTML with English texts, Shadwick had none, and Wicket has no 404 page
(the servlet container's error mapping or Spring Boot's error handling shows one).

Scope:

- [x] Decided (2026-12-06): on by default. `Shadwick.install` replaces, once `init()` has ended (an
      `IApplicationListener`), only the pages still set to Wicket's defaults; `setErrorPages(false)` keeps Wicket's.
      Standalone pages (no application layout, so they render when that fails); a public `SwNotFoundPage` the
      application mounts and maps, with a guide for Spring Boot, `web.xml` and `AbortWithHttpErrorCodeException`.
- [x] `SwErrorPage` (public base: status, icon, texts) with `SwAccessDeniedPage` (403), `SwPageExpiredPage` (410),
      `SwInternalErrorPage` (500, deployment only; development keeps Wicket's exception page) and `SwNotFoundPage`
      (404): a centred empty state (`h1`) and a link home, in all nine languages, `noindex`, the page's skin, theme
      and the visitor's stored or system mode.
- [x] Tests: `ErrorPagesTest` (installation, statuses, texts, German, the real 403/410/500 flows, an own 429 page),
      QuickParity `whenErrorPagesAreRequested_thenTheyAnswerWithTheirStatusInTheSkinModeAndLanguage` (all skins, both engines, axe) and
      `givenNoScript_whenErrorPagesAreRequested_thenTheyWork`; guide `docs/components/error-pages.md`, `/error-pages` example with a real 404
      (the examples app's Studio mapper no longer answers unknown addresses), `CHANGELOG.md`, API baseline.

### H2 — `SwFilter`: counts and bookmarkable links

Need: Needed · Size: S · Status: **Done** (2026-12-06)

HelpDesk filters tickets by status and the dashboard by period with a row of links, each with a count
("Open 12"), the chosen one marked `aria-current="page"`, so a filtered list has its own URL. `SwFilter<T>`
(0.2.0, Wicket Oat's `OatFilter`) was a radio group over Ajax with a model, with neither counts nor links.

Scope:

- [x] `setCount(SerializableFunction<? super T, ? extends Number>)` on both filters: a count after each chip's text
      (`.sw-filter-count`, quieter except on the chosen chip), read once per chip and request (null for "All"),
      formatted in the page's locale, part of the chip's accessible name.
- [x] Decided (2026-12-06): a separate `SwLinkFilter<T>(id, choices, parameter)` (no Ajax-only options in link mode),
      drawn like `SwFilter`'s chips (current = filled, `aria-current="page"`, a rule in every skin), keeping the page's
      other parameters (`setResetParameters` drops some). Its read-only model is the value in the address: a missing
      or unknown one is "All", or the first value without "All". Shared code in package-private `FilterChips`.
- [x] Tests (`SwFilterTest`, `SwLinkFilterTest`, QuickParity `whenFiltersAreChosen_thenChipsShowCountsAndALinkFilterPutsTheChoiceInTheAddress`
      + `givenNoScript_whenALinkFilterIsChosen_thenItFilters`), `docs/components/filter.md`, the workflow example's "Filtered by the address"
      section, `CHANGELOG.md`, API baseline, styling hooks.

### H3 — Sign-in form and a sign-in page recipe

Need: Needed · Size: S–M · Status: **Done** (2026-12-06)

Wicket Oat has `OatLoginForm` (username, password, remember me, "forgot your password?", `signIn(...)`, a new
session id after sign-in, a failure message that doesn't tell which field was wrong); Shadwick had no counterpart.
HelpDesk's sign-in page is a centred card on a public layout and posts to Spring Security's login URL.

Scope:

- [x] Decided (2026-12-06): both modes in one `SwLoginForm`. Oat's API (`signIn` override or
      `SwLoginForm.signIn(id, ...)`, signing in in the form's `onSubmit`, so over Ajax and natively; `onSignedIn()`
      without a target) and `setSignInUrl` + `setSignInFields` (a native post with Spring Security's field names,
      `setFieldNames`, `setFailed` for `?error`), as `SwUserMenu.setSignOutUrl` (O2). A form with neither fails fast.
- [x] Autocomplete hints, the failure as a destructive alert (password emptied and focused), all nine languages
      (Oat's texts, plus Croatian); `setUsernameLabel`. The form is a `sw-field-group`, so each skin's spacing applies.
- [x] Layout recipe "Sign-in page" (`/recipes/sign-in`, `SignInPage` + a small reset page) with the form in a card on
      a public page, following the stored mode.
- [x] Tests (`SwLoginFormTest`, QuickParity `whenTheSignInPageIsUsed_thenItSignsInShowsAFailureAndOffersItsOptions` +
      `givenNoScript_whenTheSignInFormIsSubmitted_thenItSignsIn`), `docs/components/sign-in-form.md`, `docs/layouts/sign-in.md`,
      `CHANGELOG.md`, API baseline, styling hooks.

## Found by the HelpDesk port (added 2026-12-13, target 0.4.0)

HelpDesk is ported to Wicket 11 + Shadwick 0.3.0 (`/home/db/Projects/HelpDesk`, branch `spike/wicket-categories`);
its `docs/migration-report.md` (section "Shadwick", S1–S15) lists the gaps, each with a workaround in HelpDesk. The
maintainer checked every item against `main` (05f5d13) on 2026-12-13 and approved the order, sizes and the
recommended choices below the same day. Breaking changes to 0.3.0 are fine (maintainer, 2026-12-13): the best API
wins. S4 is withdrawn; wicket-testkit, fullstack4j and Wicket upstream findings are out of scope. Each item names
the HelpDesk workaround it makes removable; HelpDesk itself is not changed from Shadwick.

### B1 — Applications can override Shadwick's texts (report S13)

Need: Needed · Size: S · Status: **Done** (2026-12-13)

Wicket's `ComponentStringResourceLoader` reads a component's own `.properties` before the application's
`ClassStringResourceLoader`, so an override in the application's bundle never wins over Shadwick's, and Shadwick's
error pages, being Shadwick's own page classes, have no page bundle an application could use. The error pages and
sign-in form guides said "override them in your application's properties"; the internationalization guide already
documented HelpDesk's workaround (a `ClassStringResourceLoader` prepended by hand).

- [x] Decided (2026-12-13): `Shadwick.install` puts a loader first that reads the application class's bundle, for
      Shadwick's own keys only, so Wicket's order stays as it is for every other key. `ShadwickSettings.setTexts(Class)`
      names another bundle; `setTexts(null)` turns it off. A base-file override applies in every language (documented).
- [x] Tests (`ApplicationTextsTest`): an application-bundle override takes effect on an error page and on the sign-in
      form, in every language from the base file; a page's wording wins; other keys keep Wicket's order; `setTexts`
      names another class or turns it off; every key in Shadwick's properties is answered (`ApplicationTexts.PREFIXES`).
      `TranslationsTest`'s override application now only calls `Shadwick.install`.
- [x] Docs: error pages, sign-in form, internationalization. Removable in HelpDesk: `ShadwickTexts` and its loader
      (rename the file to the application's bundle, or call `setTexts(ShadwickTexts.class)`).

### C1 — Menu and user-menu entries that link to a URL (report S1)

Need: Needed · Size: M · Status: **Done** (2026-12-13)

`MenuItem` and `SwUserMenu.addLink` take only page classes. An application migrating page by page links to
non-Wicket pages, and a shell module must not depend on other modules' page classes.

- [x] `MenuItem.of(label, url)` (`String`/`IModel` for both) and `SwUserMenu.addLink(label, url)`; a path starting
      with `/` gets the servlet context path, as `setSignOutUrl`. Links skip the page authorization check.
- [x] Decided (2026-12-13): current when the browser's path equals the entry's (query and trailing slash ignored; the
      client URL during Ajax), `aria-current="page"` as for pages; `isCurrentPage` stays the hook for other rules.
- [x] Removable in HelpDesk: `NavigationTarget` and the `newMenuLink`/`isCurrentPage` overrides in `HelpDeskPage`.

### C2 — The text of a select's empty option (report S6)

Need: Needed · Size: XS · Status: **Done** (2026-12-13)

- [x] `SwDropdownChoice.setPlaceholder(String/IModel<String>)` for both the "null valid" option and the "nothing
      chosen yet" option. Removable in HelpDesk: the `newInput` override in `Fields.select`.
- [x] Decided (2026-12-13, while implementing): named `setPlaceholder`, not `setPrompt`, as `SwSelect.setPlaceholder`
      (drop-in symmetry); it overrides the field's `setPlaceholder`, whose `placeholder` attribute a `<select>` ignores
      (Changed). Tests: `SelectFieldsTest`.

### C3 — A link filter's default value (report S8)

Need: Needed · Size: S · Status: **Done** (2026-12-13)

- [x] `SwLinkFilter.setDefault(T)`: the value for a missing or unknown parameter; its link leaves the parameter out.
      Removable in HelpDesk: `AnalyticsPage` writing `days=30` into its page parameters.
- [x] With "All" too, "All" links with an empty parameter (`?days`, as Wicket writes it); a default that isn't a value
      fails in `onConfigure`. Tests: `SwLinkFilterTest`.

### C4 — A message box that can refuse a message (report S10)

Need: Needed · Size: S · Status: **Done** (2026-12-13)

- [x] `SwMessageInput.setRequired(boolean)` with its own text (`SwMessageInput.required`, nine languages).
- [x] Decided (2026-12-13): the text stays when `onSend` left an error on the box; `reject(String/IModel)` puts one
      there. Removable in HelpDesk: `getBox().getInput().setRequired(true)` and its `Required` wording.
- [x] A refused message's box isn't re-rendered over Ajax: the browser keeps text, caret and undo history; nothing is
      updated and `onSent` doesn't run. Tests: `MessageComponentsTest`.

### C5 — Message sources without a link (report S11)

Need: Optional · Size: XS · Status: **Done** (2026-12-13)

- [x] `MessageSource.of(label)` (null URL), rendered as its label. Removable in HelpDesk: the source badges.
- [x] A source without a link is a `<span>` (was an `<a>` without `href`, underlined by the skins; Changed).

### C6 — An email field without its address validator (report S5)

Need: Optional · Size: S · Status: **Done** (2026-12-13)

- [x] Decided (2026-12-13): `SwEmailField.setAddressValidation(boolean)`; `SwPasswordField` already has
      `setRequired(false)` (documented). Check the browser's own `type=email` check. A Bean Validation recipe in the
      examples app instead of a library helper (no new library dependency). Removable in HelpDesk: `Fields.email()`/
      `newPassword()` removing the rules.
- [x] The recipe is `UseCaseViolations` (examples module, which gained `spring-boot-starter-validation`), printed in
      `inputs.md` as a checked snippet and tested by `UseCaseViolationsTest`; the guide shows `novalidate` for the
      browser's own email check.

### D1 — "Coming from Shadleaf" (reports S15, S3)

Need: Needed · Size: S · Status: **Done** (2026-12-13)

- [x] A guide beside `coming-from-shadcn.md`: the `sw-` prefix, unchanged attributes and tokens, cascade layers, the
      skin setting, a theme's tokens carry over, a class mapping table; the Google Fonts CSP lines in theming.

### D2 — Spring Boot setup guide (report S2, fullstack4j F2, F3, F5, F5a, F8)

Need: Needed · Size: M · Status: **Done** (2026-12-13)

- [x] One guide: the filter (`REQUEST`, `ERROR`), `SpringComponentInjector`, Objenesis, a unique filter name, Spring
      Security (CSRF exemption + `ResourceIsolationRequestCycleListener`, public resources, sign-in, sign-out, error
      pages), DevTools.
- [x] Reproduced (2026-12-13) in a scratch Spring Boot 4.2.0 application against the published 0.3.0 instead of the
      examples app (a reproducer needs `spring-boot:run` and a page restored from the store, which no test runs): a
      restored page with an interface `@SpringBean` failed with F8's `ClassCastException`; with a
      `META-INF/spring-devtools.properties` (Wicket and Shadwick in the restart class loader) it answered and a
      DevTools restart still worked, both with the file in the application and in a library's jar. Wicket alone in
      the restart loader stops the start with a `LinkageError` in `Shadwick.install`, so both entries are needed.
- [x] Decided (2026-12-14, user): Shadwick doesn't ship the file (no Spring in the library); the guide shows it, and
      the Fullstack4j starter ships it with entries for every jar it adds.

### D3 — Smaller notes (reports S7, S9)

Need: Optional · Size: XS · Status: **Done** (2026-12-13)

- [x] Decided (2026-12-13): the data table's bulk bar link `clear` is renamed (`clearSelection`) so it doesn't
      collide with a page's own `clear` (Changed). Notes on the chart (own `<figcaption>` title) and stat card
      (`sw-card`) pages.

## Ideas for later (added 2026-12-06)

Not planned for 0.3.0. An idea becomes an item only when the maintainer asks for it.

### W1 — WebMCP declarative tools (prototype idea)

Need: Later · Size: M · Status: Idea, a prototype in the examples app only

[WebMCP](https://github.com/webmachinelearning/webmcp) lets a page offer tools to an AI agent in the browser. Its
declarative part turns a native `<form>` into a tool with attributes, which suits Shadwick's native-first forms.
Checked on 2026-12-06:

- The spec (W3C Web Machine Learning CG draft, 4 December 2026, not on the standards track) covers only the imperative
  `document.modelContext.registerTool(...)`. The declarative API is an early explainer (`declarative-api-explainer.md`),
  "not part of the specification at this time", with the form-to-schema rules still TBD.
- Explainer names: `toolname`, `tooldescription`, `toolautosubmit` on `<form>`; `toolparamdescription` on controls
  (`name` gives the property); `SubmitEvent.agentInvoked` and `respondWith(promise)`; the result of a navigating
  submit is the target page's first `<script type="application/ld+json">`; events `toolactivated`/`toolcancel`;
  pseudo-classes `:tool-form-active`, `:tool-submit-active`.
- Origin trials in Chrome 149 and Edge 150 (local testing: `about:flags#enable-webmcp-testing`); nothing in Firefox
  or Safari. Third-party articles are partly out of date (e.g. `navigator.modelContext`); read the explainer.

What Shadwick could add beyond plain attributes:

- `toolparamdescription` from each `BaseSwField`'s label and description; `required` and choices from the field.
- An Ajax submit answering the agent through `respondWith`; a native submit answering through JSON-LD.
- A visible state while an agent fills a form (`:tool-form-active` in every skin).
- Safe defaults: `toolautosubmit` off unless the application asks; the guide warns against exposing forms that
  delete or change data without a person confirming (no consent prompt is specified yet).

Prototype first, in the examples app only (for example a `WebMcpTool` behavior on a form), tested in Chrome with the
flag. Nothing goes into the library or its API baseline until the declarative API is in the spec or ships outside a
trial; then decide the API (or an explicitly experimental package outside the baseline) as a normal item.

## Out of scope

- Spring Security session bridge, sign-in and sign-out, the Wicket filter beside `DispatcherServlet`, Spring
  Data paging and a signed-in `WicketTester`: the Wicket Spring Boot starter or wicket-testkit.
- HelpDesk's access rules, badge mappings, page styling, Siva theme, URLs, attachments and emails: the HelpDesk fork.

## Appendix: HelpDesk's Shadleaf families and their Shadwick counterparts

Input for O3.

| Shadleaf family | Shadwick 0.2.0 |
| --- | --- |
| `sidebar-*` (provider, header, content, group, menu, footer, inset, trigger) | `SwAppLayout`, or `SwSidebar` with `MenuItem`, `Sw.Behaviors.sidebarInset()`, `SwSidebarTrigger` |
| `site-header` | `SwSiteHeader`, `Sw.Behaviors.siteHeaderEnd()` |
| `skip-link` | `SwSkipLink` |
| `theme-toggle` | `SwThemeToggle` with `ThemeBehavior` |
| `user-menu`, `dropdown-menu-item` | `SwUserMenu` with `addLink(...)` |
| `breadcrumb-*` | `SwBreadcrumb` |
| `card-*` | `SwCard`, `Sw.Behaviors.card()`, `sw-card-*` parts |
| `button` | `SwButton`, `SwSubmitButton`, `Sw.Behaviors.button()` |
| `icon` | `SwIcon` |
| `badge` | `SwBadge` |
| `alert-*` | `SwAlert`, `AlertBehavior`, `SwFeedbackPanel` |
| `separator` | `SwSeparator` |
| `spinner` | `SwSpinner` |
| `empty-*` | `SwEmptyState` |
| `field-*`, `form-errors` | `BaseSwField` subclasses, `SwFormErrors` |
| `input`, `textarea` | `SwTextField`, `SwEmailField`, `SwPasswordField`, `SwTextArea` |
| `native-select` | `SwDropdownChoice` |
| `combobox` | `SwCombobox`, `SwMultiCombobox` |
| `file-upload` | `SwFileDropzone` |
| `attachment-*` | `SwAttachmentGroup`, `SwAttachment` |
| `table-*` | `SwTable`, `SwDataTable` |
| `pagination-*` | `SwPagingNavigator`, `SwPaginationSummary` |
| `chart-*` | `SwChart`, `ChartSeries` (`CategoryFormat.DAY`, `ValueFormat.INTEGER` cover HelpDesk's formats) |
| `slot` | No counterpart: child markup and setters |

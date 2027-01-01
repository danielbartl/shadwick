# Shadwick

shadcn/ui-style UI components for Apache Wicket: the Wicket counterpart of Shadleaf (shadcn/ui for Thymeleaf),
with the Java API of Wicket Oat. An app adds one Maven dependency and is done: no Node, no Tailwind, no CSS build.

- Coordinates `dev.jbaby:shadwick` (parent `dev.jbaby:shadwick-parent`), package `dev.jbaby.shadwick`, Apache 2.0.
- Platform: Wicket 11, Java 21 minimum (CI also on 25), Servlet 6.1 (provided). No Spring in the library.
- Full history of this file is in git (`git log -p CLAUDE.md`); release records are in `docs/guides/releases.md`.

## Current state (2027-01-01)

- **0.1.0** (2026-11-09), **0.2.0** (2026-11-17), **0.3.0** (2026-12-07) and **0.4.0** (2026-12-14, on Central
  2026-12-15) are published on Maven Central with immutable annotated tags `v0.1.0` … `v0.4.0` and GitHub releases.
  Never retag, restage or republish them.
- `main` is **0.4.1** / SCM `v0.4.1`, prepared for release on 2027-01-01: the siva skin, saving once, and the
  `ResourceModel` fix. Release steps in `docs/guides/releases.md`; afterwards: drop ", not yet released", update
  README/docs index/compatibility/landing to 0.4.1 (with siva on the landing page), move to 0.5.0-SNAPSHOT / SCM HEAD.
  0.4.0 closed the gaps the HelpDesk port found (items B1–D3, `ROADMAP.md`, which keeps its rules for new items).
- The HelpDesk port runs on 0.4.0; its Siva look is the `siva` skin, for 0.4.1. `PARITY.md` (Shadleaf 1.2.0, 325
  attributes): edit its rows by hand and recount the summary from the rows (Shadleaf's attribute tables are its
  templates' `<sl:prop>` declarations).
- Later chart scope (not planned yet): custom/diverging colour bands, stacked radial series, radar
  per-dimension maxima, scatter bubbles/fitted lines/brushes, editable/per-row-scaled heatmaps.

## Hosting and publication

- GitHub Pages (landing `site/`, docs, agent skill, `llms.txt`): https://shadwick.dev/ ,
  deployed from `main` by `.github/workflows/pages.yml` (Website, `SITE_URL`). Custom domain since 2026-12-15: DNS
  at Hover (GitHub's apex A/AAAA, `www` CNAME, verified-domain TXT, SPF `-all`, no wildcard); the old
  `danielbartl.github.io/shadwick/` URLs redirect.
- Railway runs the examples app via its GitHub integration on `main`: Clover Studio at
  https://shadwick-production.up.railway.app/ (`/studio` alias), component catalog at `/components`.
  Railway service UUID is hard-coded in both Dockerfile cache-mount IDs (`s/<service UUID>-<path>`); keep in sync.
- Releases: `release.yml` stages (needs full green Build CI for the exact tagged SHA; autoPublish=false),
  `publish.yml` publishes a VALIDATED deployment (run status-only first). Procedure: `docs/guides/releases.md`.
  Signing/Central credentials live only in repository secrets. Signing key fingerprint
  2C2AD8BB3979FE4A4E2269241EF738AE00E644CF (public key on keys.openpgp.org).
- Commit/push only when asked; pushing `main` publishes the website and redeploys Railway.

## Two references

| Reference | Take from it | Don't take |
|---|---|---|
| **Wicket Oat** — https://github.com/danielbartl/wicket-oat (MIT, same author) | Java API and feel, Wicket integration patterns, tests, CSP handling, translations | Oat's markup, CSS, JS |
| **Shadleaf** — https://github.com/wimdeblauwe/shadleaf (Apache 2.0), https://shadleaf.dev | Markup structure, per-skin CSS, tokens, native-HTML behaviour, accessibility details | Thymeleaf/Spring integration, tag-attribute API |

- Clone both outside the repo (e.g. `/tmp/wicket-oat`, `/tmp/shadleaf`); never commit or depend on them.
- Oat's Java may be copied/adapted freely. CSS/markup adapted from Shadleaf keeps Apache 2.0 attribution in
  `NOTICE` and a header comment; credit shadcn/ui (MIT) too. README says: inspired by Shadleaf, not affiliated.
- For every component, read the Oat equivalent (API + tests) and the Shadleaf equivalent (markup + CSS) first.

## API design: same feel as Wicket Oat

Moving an app between Oat and Shadwick should be mostly renaming. Match Oat's shape unless shadcn differs.

- Plain Wicket components created with `new`, bound to models, subclassable. Lambda factories for callbacks:
  `SwButton.onClick("save", "Save", target -> ...)`, `SwSubmitButton.onSubmit(...)`, `SwAccordion.of(...)`.
- Component when the library owns the markup, Behavior to style an existing component
  (`link.add(Sw.Behaviors.button().setVariant(...))`). Facades `Sw.Behaviors.*` / `Sw.Components.*`.
- Form fields (`BaseSwField`) wrap label + input + description + inline error; work with
  `CompoundPropertyModel`, labels from `.properties`, auto `aria-describedby`/`aria-invalid`, error state updated
  in place after Ajax validation; child `"input"` via `getInput()` / `addToInput(...)`; fluent setters keep the type.
- `SwDialog` follows `OatDialog`: `setContent` with `CONTENT_ID`, `open/close(target)`, `onConfirm/onClose`,
  server-side `isOpen()`, re-render keeps an open dialog open.
- Install: `Shadwick.install(this)` in `Application.init()` → fluent `ShadwickSettings`.
- `AccessibilityChecks.FAIL` (default in DEVELOPMENT) / `WARN` (DEPLOYMENT, logs once) / `OFF`.
- Works under Wicket's default strict nonce-based CSP.
- Where shadcn differs: variants/sizes are per component (nested enums, e.g. `ButtonBehavior.Variant/Size`;
  Java constants use Oat words `SMALL/LARGE/ICON`, values are shadcn's `sm/lg/icon`; `DEFAULT` writes no
  attribute). Skins (app-wide geometry) replace Oat's density; light/dark/system themes via `ModeBehavior`.
  Dialogs use `setTitle/setDescription` + `setTrigger(label)`; field description and error are separate elements.
- Every public setter taking `IModel<String>` also takes `String`.

## Architecture

### Modules

```
shadwick-parent (pom)
├── shadwick-core/      library, artifactId shadwick (published)
├── shadwick-examples/  showcase + Clover Studio, Spring Boot (not published)
└── shadwick/           portable agent skill (SKILL.md, references, assets)
docs/  guides + components Markdown, catalog.json, compiled examples     site/  landing + docs/site builder
```

### CSS

- Tailwind CSS v4 compiled at library build time; the jar ships finished CSS (40 bundles: 10 skins × standalone/
  embedded × plain/min). Output `target/classes/dev/jbaby/shadwick/css/shadwick-<skin>[-embedded][.min].css`.
- Markup uses component classes only (`sw-<component>[-<part>]`), never utilities. Variants/sizes via
  `data-variant`/`data-size`; state via native/ARIA attributes; Shadwick's own state attributes are `data-sw-*`.
- All rules in `@layer components` with `@apply`; entries use `@import "tailwindcss" source(none)` so no utility
  class is emitted (`CssBundleTest` checks). App utilities always win.
- Tokens: shadcn's unprefixed variable names on `:root` / `.dark`, in a cascade layer; any shadcn theme drops in.
  Dark mode = `class="dark"` on `<html>`.
- Shadleaf's split: `components/*.css` = structure only (layout, states, forced colours); each `skins/<skin>.css`
  = full look of every component (radius, spacing, type, ring, motion), consuming tokens, never defining colours.
- Skins: vega (default), lyra, nova, maia, mira, luma, rhea, sera, sketch, siva. Sketch bundles Balsamiq Sans (OFL) under
  `dev/jbaby/shadwick/fonts/`; embedded scopes the font to sw- components.
- Bundles: `standalone` (preflight + page base + tokens + components) and `embedded` (tokens + components only,
  Tailwind theme values compiled inline; for hosts with their own reset). Embedded must work without a host
  reset: components set their own border-box sizing etc.
- Adding a component: `components/<name>.css` + a block in every skin + import in `components.css`.
  Adding a skin: `skins/<skin>.css` + entries + a `Skin` constant. A skin rule that must beat another component's
  size/variant rule uses equal specificity and comes later.

### Build

- `frontend-maven-plugin` installs pinned Node and runs `npm ci --ignore-scripts` + `npm run build:css` in
  `generate-resources`; `mvn clean verify` works without local Node. `npm run watch:css` rebuilds into
  `target/classes` for the running examples app.
- `scripts/build-css.mjs` builds every entry (max four compiler processes), plain + `.min` (served in deployment).
  Lightning CSS (the CLI's minifier) sometimes drops a rule, seeded per process (lightningcss#1235, ~1 bundle in
  400; found 2026-12-06 behind the once-dropped checkbox focus border): every `.min` is minified by three
  processes and written only when they agree. Keep that until an upstream release fixes it (re-test: clean-build
  200 times and compare hashes); plain bundles don't use it.
- Verify current versions on Maven Central / npm before using or bumping any. Ask before adding any dependency to
  the library module (current: wicket-core/extensions only).
- Run Maven phases serially against shared target directories.
- Release build tooling: `scripts/` Python helpers with their own tests; lint workflows with
  `docker run --rm -v "$PWD":/repo -w /repo rhysd/actionlint:1.7.7 -no-color`.

### Wicket integration

- Settings are Application metadata; `ShadwickSettings.get` reads without a lock.
- `Shadwick.install` adds the current skin's stylesheet to every page (`setAddResources(false)` opts out); every
  component/behavior also contributes CSS/JS in `renderHead`. Apps never add `<link>` tags.
- Skin: `setSkin` default, optional `SkinStore` per user, `setCurrentSkin`. Resolved once per request; a page keeps
  its last full render's skin for Ajax updates (never loads two skins).
- JS: small vanilla scripts (`shadwick.js` + per-family runtimes) as `JavaScriptResourceReference`. Guarded IIFEs,
  document-level delegated listeners, idempotent, re-run safe after Ajax replacement, clean up removed nodes.
  Server → browser via `appendJavaScript` / `OnDomReadyHeaderItem` with `JSONObject.quote(...)` arguments.
- Never inline scripts, inline event handlers or `style` attributes. Dynamic styling uses content-addressed
  classes + nonce-protected `CssHeaderItem`, or constructable stylesheets (`adoptedStyleSheets`).
- Library texts live in `<ClassName>.properties` next to the class (`<ClassName>.<key>`), shipped in nine
  languages: en, de, es, fr, it, ja, nl, pt, hr (`_xx.utf8.properties`). Every new string goes into all nine;
  preserve placeholders; prefer count wording that works without plural forms. Behaviors on caller markup use
  `LocalizedText`. Don't change Wicket's resource-loader order otherwise: the one exception is `ApplicationTexts`
  (B1), first in the list, answering only Shadwick's keys (`PREFIXES`, kept complete by a test; add a new component's
  prefix there) from the application's classes on the path, then `setTexts`' class (default: the application class).
- `dev.jbaby.shadwick.util.ComponentIds` (`fromFactory` / `forSlot`) is the one check for factory/slot results
  with the wrong id; use it for every new factory or slot.
- Feedback: `SwFeedbackPanel`, `SwFormErrors` and toasts skip errors a field already shows inline
  (`NotShownInlineFilter`, fences).

### Readable Wicket composition

Apply `AGENTS.md` and `docs/CONTRIBUTING.md#readable-wicket-composition`: constructors hold parameters/models/
configuration; initial trees are built in `onInitialize()` after `super`; composition methods read as an overview
and delegate to plainly named private methods. Preserve eager/lazy contracts that setters/getters/slots need before
attachment. Don't call overridable factories from superclass constructors.

## Working agreements

- Use plan mode before each new component group; small focused commits.
- Record each decision under Conventions below as soon as it is made (briefly).
- **API usability comes first; breaking changes are fine** while Shadwick is young (user, 2026-12-04). Never keep an
  awkward API, a duplicate or a workaround only to stay compatible with 0.1/0.2: design the best API and break the
  old one if needed. Still review the public API diff, update the baseline only with `-Dshadwick.api.update=true`
  (`PublicApiTest`; never in ordinary commands/CI), and list every break under "Changed" in `CHANGELOG.md` with
  what to change in the application.
- Quality bar for UI work: all skins, light/dark, RTL, forced colours, reduced motion, 320px, embedded bundle,
  no-script fallback, strict CSP, WCAG 2.2 AA (axe), Chromium + Firefox.
- Docs: unreleased additions/changes in guides get a callout "**New in 0.4.1, not yet released.**" /
  "**Changed in 0.4.1, not yet released.**" (compare against v0.4.0's API baseline); drop ", not yet released" at
  release. Add new public `Sw*` types to `docs/catalog.json` `apis`; add a `CHANGELOG.md` Unreleased entry.
  The landing page names the released version only.
- Never weaken assertions or add axe exclusions to make tests pass; fix the cause.

## Tests

- Tests are the executable spec (user, 2026-12-06): `given…_when…_then…` names (given optional), `// given`,
  `// when`, `// then` blocks separated by one blank line, one behaviour per test, outcomes only (markup, responses,
  callbacks, exceptions; no component paths in assertions). Rules in `docs/CONTRIBUTING.md#tests-as-the-specification`;
  `TestShapeTest` enforces them for every test in core and examples. Browser tests: names only.
- Library: WicketTester + JUnit Jupiter + AssertJ, modelled on Oat's tests. Every component test asserts no
  `style=` and no `on*=` attributes. `Markup.of(...)` needs the tester's application (never a static field).
  After `startComponentInPage`, the response holds only the component; check page-level things on a real page.
  Serialization checks use real resource-provider pages; serializable fixtures are static classes.
- `PublicApiTest` (baseline, Java 21 bytecode cap), `DocumentationExamplesTest` (compiles printed docs examples),
  `TranslationsTest` (key/placeholder parity).
- Per roadmap item: verify, docs checks and the whole `QuickParityBrowserTest` in all skins (~25 min of tests by
  2026-12-13, so give a `timeout` of 45 min; one item's
  page change broke an earlier item's case unnoticed when only the new case ran). `ShowcaseBrowserTest`
  (vega, sketch; ~25 min) only once per batch of items and before a push (user's choice, 2026-12-04).
- Browser tests (`-Pbrowser`, `@Tag("browser")`): Playwright + axe, fail on console errors. Optional
  `-Dshadwick.browser.skins=<skin>`; `-Dsurefire.reportNameSuffix=...`. CI shards ShowcaseBrowserTest and
  QuickParityBrowserTest by skin (a new skin goes into both lists in `build.yml`) and the other classes automatically.
- Docs: Node tests with the Maven-managed Node (`--test-isolation=none`), `node site/build.mjs` + `site/check.mjs`.
- Browser-test lessons:
  - Wait on observable conditions (finite animations, `Wicket.channelManager` idle, POST responses), never sleeps.
  - Check for `[style]` before running axe or taking screenshots (both can leave `style=""`).
  - Strict CSP blocks injected `<style>`: inject test CSS via a constructable stylesheet.
  - Run axe in normal colours; assert forced-colour borders/focus explicitly (axe doesn't model system colours).
  - axe stalls in a JavaScript-disabled context: do native no-script assertions there, axe elsewhere.
  - Simulate network failures with `route.abort("failed")`, not a 500 with a non-XML body.
  - Theme via localStorage in Firefox; clear CDP throttling on the same CDPSession that set it.

## Conventions and gotchas

Component-specific design decisions are in the guides under `docs/components/` and in the code; these are the
rules that are easy to break.

- **Enhancing parsed markup:** scripts run from a MutationObserver while the parser streams. Never snapshot an
  element's children at enhancement time (take snapshots when first needed), and re-apply hiding of native
  controls (e.g. `tabIndex=-1`) on every rebuild/child change, not only once. (Fixed races: custom select
  fallback, combobox reset.) Wait for complete markup before retaining nodes (charts, calendars).
- **Native first:** everything must work without JavaScript (native forms/links/details/dialog/popover, GET
  forms, `AjaxFallback*`); JS progressively enhances. Native controls own submitted values and validation.
- **Models:** snapshot list/value models once per request, detach every owned model (even when hidden),
  idempotent detach. Lambdas/comparators held by pages must be serializable (static classes, not lambdas, for
  comparators). Avoid two serializable method references to the same inherited method on different receiver types
  (lambda deserialization can cast to the wrong type; use explicit lambdas).
- **Ajax:** update fields in place without `target.add`; preserve focus and DOM identity where possible; whole
  replacement resets client-only state (open menus, tabs). Use stable row keys (`setRowKey`) for stable ids.
- **Wicket 11:** text fields derive native `required`/`pattern`/placeholder from validators; `BaseSwField`
  removes those defaults (opt in via `addToInput`). Markup ids may not contain colons.
- **Toasts:** stacked by default (`setToastPosition`, `setVisibleToasts`), layout via one constructable
  stylesheet keyed by toast id; falls back to a scrolling column without constructable stylesheets.
- **Buttons:** coarse-pointer icon buttons get a ≥44px `::after` hit area, except inside input groups and toast
  close buttons.
- **Uploads:** image previews draw to canvas via `createImageBitmap` (no `blob:` CSP exception). Progress hooks
  `Wicket.Event` `/ajax/call/beforeSend` + `/complete`; with jQuery engine wrap `settings.xhr`.
- **Charts:** native SVG + exact data table, no charting dependency. Text overlays are native-pixel SVG with
  percentage anchors (don't stretch text in the viewBox). Bar corner masks: SVG-attribute viewport sizes, not CSS.
  Date-only categories never shift zones; instants use an explicit `ZoneId` (UTC default).
- **Examples app:** example/demo CSS belongs to the examples module, never to library skins. Layout recipes live
  in the root example package (`/recipes/<slug>`), with docs code fences checked byte-for-byte against the files
  (`<!-- snippet: path -->`). Don't overwrite or restart a running user example JAR.
- **CI Maven cache:** each workflow job has its own `actions/cache` step (key per workflow/job/POM hash) over
  `~/.m2/repository` + `~/.m2/wrapper`, excluding `dev/jbaby`; never cache `~/.m2/settings.xml`. Don't reintroduce
  setup-java `cache: maven` (one shared key caused Central 429s).
- **Icons (N1 2026-11-29, L3 2026-12-06):** bundled icons are generated, never hand-edited: `shadwick-core/icons/`
  (own package.json pinning `lucide-static` 1.73.0, `generate.mjs`); run `npm ci && npm run generate` there. Kept out
  of `shadwick-core/package.json` so Maven/CI/Railway never download it. Since L3 every Lucide icon is in the core jar
  (2,055; `lucide.properties`) plus Lucide's old names (`lucide-aliases.properties`, matched by shapes), read on first
  use; `names()` lists current names only. Application icons: `ShadwickSettings.registerIcon(s)`, file format checked
  by package-private `IconFile` (fail fast with line number, all-or-nothing); lookup = application(name) →
  application(current name) → bundled. Unknown names fail with the closest names. `IconFileTest` ties the files to the
  pinned version and `NOTICE` and checks each element's placing attributes; `IconRegistryTest` keeps every earlier
  bundled name working.
- **App layout top bar (N2, 2026-11-29):** `SwAppLayout.newTopNavStart(id)` returns null by default (app name,
  0.2.0 markup); content replaces the app name after a decorative vertical separator. CSS hides
  `.sw-sidebar-trigger + .sw-separator` wherever the trigger is hidden. Breadcrumbs go in a layout fragment with a
  `<nav>`; the "Collapses to icons" recipe shows it (no separate recipe).
- **Native select size (O1):** `SwDropdownChoice.setSize(SelectBehavior.Size)` reuses the custom select's enum
  (drop-in symmetry with `SwSelect`); list boxes have no size.
- **User menu sign-out URL (O2):** `SwUserMenu.setSignOutUrl` posts a plain hidden form (`signOutTo`) natively;
  `/`-paths get the servlet context path; `setSignOutFields(IModel<Map>)` for CSRF. In URL mode the Wicket form is
  hidden and its listener refuses (its `canCallListener()` returns true for expired pages).
- **Loading buttons (L4):** `setLoading` lives on `SwButton`/`SwSubmitButton` only (they own the body and can
  override `isEnabled()`); it reuses the busy runtime's markup/CSS and `AjaxBusyBehavior.loading`. WicketTester
  re-renders a stored copy of a page: change page state through a request (an Ajax link), not the old instance.
- **Layout helpers (O4, 2026-12-04):** `sw-hstack`/`sw-vstack`/`sw-grid` + `sw-muted`/`sw-numeric` are component
  classes (sw- prefix, `@layer components`, so app utilities still win), mirrored by `Sw.Behaviors.hstack/vstack/grid/
  muted/numeric` (Oat's names). Structure in `components/layout.css` (imported last); gaps and muted size per skin.
  Default options write no attribute and behaviors remove a template's stale one. Keep the set small: no utilities.
- **Stat card (L1, 2026-12-04):** `SwStatCard` keeps `OatStatCard`'s API (Border; body → footer). Number formats are the
  shared top-level `components.ValueFormat` (moved out of `SwChart`; `format(value, locale, currency)` is public).
  A change shows sign + trending icon; only the bad direction is coloured (destructive badge), as shadcn themes have no
  success colour. The footer hides when empty, also around an empty dev-mode `<wicket:body>` (CSS `:has`).
- **Themes (2026-12-04, roadmap T1–T4):** Shadleaf 1.2.0's customization ladder. Skin = shapes, theme = colours/font
  (a `Theme(name, label, stylesheet)` loaded right after the skin's CSS, optional name-keeping `ThemeStore`, Oat's
  API), mode = light/dark/system (renamed from "theme" in T2: `ModeBehavior`, `Mode`, `SwModeToggle`,
  `ShadwickMode`, `sw-mode-*`). Never call light/dark a theme. Styling hooks generated with an approval test (T3);
  original example themes with a switcher (T4). HelpDesk is MIT since 2026-12-20: its Siva look is a skin (see below).
- **Status colours (T1, 2026-12-04):** `--success/--info/--warning` + derived `--x-text/-icon/-bg/-border/-description/
  -close` (and `--error-*` from `--destructive`) in `tokens.css`, Shadleaf's oklab mixes. Status rules copy each skin's
  destructive rule with the status tokens. Feedback levels map to variants (`SwFeedbackPanel.getVariant`); feedback
  toasts use `Sw.toast`'s variants (no `destructive` toast). Rich toasts: app-wide `setToastRichColors`.
- **Styling hooks (T3, 2026-12-04):** `StylingHooksTest` derives every `sw-` class and selected `data-*`/`aria-*`
  attribute (+ exact values) from the compiled CSS; approved list `compatibility/styling-hooks.txt` and the guides'
  generated sections (between `<!-- styling-hooks -->` markers; the site renderer skips them) are rewritten only with
  `-Dshadwick.hooks.update=true`. New CSS classes need a guide prefix in `docs/catalog.json` `hooks`; new state
  attributes go into the test's `STATES`. A removed/renamed hook is breaking (Changed).
- **Example themes (T4, 2026-12-04):** `ExampleThemes` (Harbor, Paper, Console) in the examples module, stylesheets
  under `examples/themes/`, `SessionThemeStore`, `?theme=<name>|default` on every showcase page, `/themes` sampler.
  Original palettes, system fonts only; Clover Studio keeps its own tokens. `theming.md` is the ladder (keep its
  anchors `#themes`, `#status-colours`, `#embedded-styles`, `#restyling-components`); mode lives in `guides/mode.md`.
- **Collapsible panel and progress look (S1, 2026-12-05):** `SwCollapsible.setVariant(CollapsibleBehavior.Variant)` is
  the collapsible's own variant (PANEL: ghost full-width trigger, chevron at the end, muted padded panel); the trigger's
  button look is `setTriggerVariant`/`setTriggerSize` (a `ButtonBehavior` enabled only when set or in a panel). Panel
  content padding = the button's padding + border (`px-[calc(--spacing(n)+1px)]`). Progress/meter per skin follow
  Shadleaf 1.2.0 (muted track); Shadwick's variants, indeterminate stripe and native forced colours stay.
- **Code block (S2, 2026-12-05):** `SwCodeBlock` (div > `pre.sw-code-block-content[tabindex=0]` > `code`, hidden
  copy button + sr-only `role=status` with `data-sw-message`) and `CodeBlockBehavior` (both classes on your own `<pre>`,
  no button). The copy script in `shadwick.js` unhides buttons only where `navigator.clipboard.writeText` exists;
  `data-sw-copied` for 2 s. Skin rules follow Shadleaf 1.2.0; `rounded-[inherit]` only on `.sw-code-block >` content.
- **Item (S3, 2026-12-05):** `SwItemGroup<T>` (Oat's `OatList`, shadcn names) renders `<ul>` > `<li class="sw-item">`
  with separators as `<li aria-hidden>`; `SwItem` binds to `<div>` or `<li>`. A link item's link is the title's
  `.sw-item-link`, its `::after` covers the item; actions and other controls sit above it (`z-10`); hover/focus are
  drawn on the item via `:has(.sw-item-link…)`. Pages that use `Sw.toast` need `Sw.Behaviors.toasts()`.
- **Messages (L2, 2026-12-06):** `SwMessageList<T>`/`SwMessageInput` keep Oat's names and list constructor; the
  input takes `onSend(text)` + `setUpdates(...)`. THREAD (default) or CHAT per list; text escaped with line breaks kept,
  Markdown only via `setContent`. Only the inner `<ol>` is refreshed (`refresh(target)`) so the sibling status
  survives; `shadwick.js` announces new non-mine keys (`data-sw-message-key`) and scrolls if the reader was at the end.
  The pending turn is a fresh `SwLazyLoadPanel` per wait (a lazy panel loads once). Slots are `<wicket:container>`:
  factories return a Panel/Fragment (a Label for content). Ctrl/Cmd+Enter always sends; Enter only with
  `setEnterSends(true)`, never while composing or on touch-only devices.
- **Error pages (H1, 2026-12-06):** `dev.jbaby.shadwick.pages`: `SwErrorPage` + four pages, standalone (no app layout),
  texts `SwErrorPage.<kind>.title/description`. `Shadwick.install` registers the package-private `ErrorPages`
  `IApplicationListener`; after `init()` it replaces only pages still equal to Wicket's defaults. The fragment for
  the home link lives inside `<html wicket:id="html">`, so its markup provider is that container, not the page.
  404 needs the container's mapping plus Wicket's filter on the ERROR dispatch (examples: `FilterRegistrationBean`).
- **Link filter (H2, 2026-12-06):** `SwLinkFilter<T>(id, choices, parameter)` = `SwFilter`'s chips as `BookmarkablePageLink`s
  to the current page class (other page parameters kept, `setResetParameters`); read-only model from the page
  parameter. Shared values/renderer/counts/label in package-private `FilterChips`. Link chips: `.sw-toggle:where(a)`
  (no underline, no browser outline) and `[aria-current='page']` beside `:checked` in every skin's toggle rules. A
  page with only such links is stateless: WicketTester renders a new instance after the redirect (configure tests
  through the page class, not an instance).
- **Sign-in form (H3, 2026-12-06):** `SwLoginForm` signs in in the Wicket form's `onSubmit` (AjaxButton ignores a
  native submit) and updates only the alert + password after a failure (`onAfterSubmit`). URL mode: plain names and
  native `required` via a tag behavior on the inputs, a plain submit button instead of `SwSubmitButton`, the form's
  listener refused. `signIn` isn't abstract (URL mode needs none); `onConfigure` fails fast when neither is set.
- **HelpDesk port items (B1–D3, 2026-12-13):** URL menu entries go through package-private `ContextUrls` (`/`-paths
  get the context path; current = same path segments, query ignored, read from the URL renderer's base URL: the page's
  during Ajax, the target's in a render before a redirect) and `CurrentPage.link/isCurrent`.
  `SwDropdownChoice.setPlaceholder` is the empty option's text (no attribute). `SwLinkFilter.setDefault`: the
  default's link omits the parameter; with "All", "All" writes it empty (`?days`). `SwMessageInput.reject` = an error
  on the box's input; a refused send re-renders nothing. `MessageSource.of(label)` renders a `<span>` (links' row
  height and colour, per skin). `SwEmailField.setAddressValidation`: Wicket wraps validators in `ValidatorAdapter`,
  unwrap to check. DevTools' `META-INF/spring-devtools.properties` is not shipped (no Spring in the library, user
  2026-12-14): the Spring Boot guide shows it, the Fullstack4j starter ships it (Wicket, Shadwick and every jar built
  on Wicket). Bean Validation recipe: examples' `UseCaseViolations`. `ApplicationTexts` skips Shadwick's classes on
  the path: its package and its jar (either alone fails: the examples' package, a shaded jar).
- **Siva skin (2026-12-31, for 0.4.1):** HelpDesk's look (MIT, its author agrees with the name), as `@import
  "./vega.css"` plus the differences: a vega change reaches siva by itself, so check siva after one. The only skin with
  colours of its own, tokens in `@layer base` so a theme still wins. `--siva-ink` is the shadow; `--siva-on-<status>` is
  the text on a solid status colour, picked by that colour's lightness, so it holds under any theme. Text on
  `--sidebar` must use `--sidebar-foreground`. Landing page, its skin picker and social card still show the nine skins
  of 0.4.0: add siva there (`site/skins.mjs`, `look.js`, `index.html`, `social-card.html`, `site/README.md`) with the
  0.4.1 release.
- **Breaking changes:** see Working agreements. Done so far (2026-12-04): `MenuItem` got six record components
  (O10) and lost its 6/8-argument constructors; `SwIcon.register`, `Curve.STEP` and `dropdownMenuLabel(boolean)` were
  removed; `SwChart.ValueFormat` became `components.ValueFormat` (L1); `ButtonBehavior.Size` is ordered small to large;
  `SwCollapsible.setVariant/setSize(Button…)` became `setTriggerVariant/setTriggerSize` (S1); 0.4.0: `MenuItem` got a
  `url` component (C1), `SwDropdownChoice.setPlaceholder` (C2), the bulk bar's `clearSelection` id (D3), source
  `<span>`s (C5). All listed under Changed in `CHANGELOG.md`.
- **Website (2026-12-17):** the landing page wears Shadwick: standalone skin bundles, the site's Clover theme, mode
  via `mode.js`; a visitor's skin/theme/mode restyles the whole page and is kept (`look.js`). Site CSS uses tokens only.
  Hero sample and skin samples are same-origin frames (skins can't be scoped). Details in `site/README.md`.
- **Record-display no-script flake** (Firefox, once in CI, not reproduced): the test now reports name, input value,
  newest event and navigations on failure. Read that message before changing code if it recurs.

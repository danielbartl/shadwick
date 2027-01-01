# Shadwick landing page

A static, responsive website for GitHub Pages. Plain HTML, CSS and JavaScript; no site package installation, client framework or external runtime requests. Geist is self-hosted under its SIL Open Font License (`assets/fonts/OFL.txt`). The icon sprite uses Lucide shapes (ISC; see the root NOTICE).

**The page wears Shadwick.** It is styled the way an application is: one skin's **standalone bundle** (preflight,
page base, tokens and components, as `Shadwick.install` adds it), a theme and a mode. Every section, the header,
the component preview, its dialogs, sheets and toasts are built from `sw-` component classes and the shadcn tokens, so
a visitor's choice restyles the whole page. The default look is Vega, the site's green **Clover** theme
(`assets/clover.css`, Geist) and the system mode. Site CSS uses tokens only (`color-mix` for tints), never fixed colours,
and is unlayered, so it wins over the bundles' layers as application CSS does.

- `assets/look.js` (sync, in `<head>` right after `#component-styles`) keeps the skin and theme
  (`localStorage` `shadwick-site-look`) and applies them before the first paint: `data-skin`/`data-theme` on `<html>`
  and, for a stored skin other than Vega, the link's new address with `blocking="render"` (Chromium paints without it;
  Firefox blocks either way). The bundle map is the link's `data-skin-<skin>` attributes, filled with versioned URLs by
  `build.mjs` (`__SKIN_BUNDLES__`). Later changes load the new bundle beside the old one and remove the old one once
  the new one has arrived, so nothing shows unstyled. `window.ShadwickSite` (`get`, `set`, `picked`, `bundle`) is the
  API for the other scripts; `set` dispatches `shadwick-site-look`.
- The mode is the library's `mode.js` on `<html>` (`data-sw-mode-root`, default system, storage key
  `shadwick-site-mode`), switched by the header's `SwModeToggle` markup or the picker.
- **Themes.** `build.mjs` writes `assets/themes.css` from the examples app's theme stylesheets (`themes` in
  `skins.mjs`): `:root` becomes `[data-theme="<name>"][data-theme]`, `.dark` that plus `.dark`, and a theme's own rules
  are prefixed with it. A theme that sets `--font-sans` also sets the font. Edit the themes in the examples module,
  never the generated file. Clover is the site's own theme and is not offered to applications.

**Hero.** Headline and calls to action beside a sample app (`hero-sample.html`, an invoices page in a browser frame)
and the "Pick a look" picker (radio toggle groups for skin, theme and mode; hidden without script, where a note says
which look the page wears). Skins are whole bundles and can't be scoped to an element, so the sample runs in a
same-origin frame (`aria-hidden`, untabbable, its app `inert`); `assets/sample.js` gives it the page's look and
`ShadwickSample.show(look)` for others. `assets/hero.js` tours eight looks in the frame every 3.6 s until the visitor
picks; it pauses while the pointer or focus is in the hero, off screen, in a hidden tab, on the Pause button, and never
runs with reduced motion. A pick applies the look on show with that part changed to the whole page and stops the tour
for good (`ShadwickSite.picked()`). The hero names the released version only.

**How it works** (`#how-it-works`) builds an invoices page in seven steps: `SwAppLayout`, the sidebar menu, the user
menu, the page content, a dialog, an Ajax round trip and the look. Each step has its text, Java/HTML code (new
lines marked) and a caption; on wide screens with script, `assets/walk.js` shows the active step (the one crossing
the middle of the window) on a sticky, decorative, `inert` stage: the component tree (ids and classes as in
`SwAppLayout.html`, `SwSidebar.html` and `SwDialog`), a mini app in Shadwick markup and the code. Stage elements use
`data-from`/`data-only`/`data-mark` with step numbers; the tree uses `data-depth`. The last step cycles themes on the
mini app (fixed with reduced motion). Without script or below 1080 px every step shows its own code. The step texts,
code and tree are generated into `index.html` (edit them there; keep them true to the library's API).

Page order: header, hero, facts band, Why Shadwick (six cards), How it works, skin gallery, component preview,
collection, Clover Studio showcase, "Get started" band and footer. The facts band's guide count comes from
`docs/catalog.json` at build time (`__GUIDE_COUNT__`), its icon count from the core's `lucide.properties`
(`__ICON_COUNT__`). Below 900px the header's links collapse into one native `<details>` menu (works without script;
site.js closes it after navigation, on Escape and on outside clicks).

Clover Studio is the server-backed Wicket homepage at https://shadwick-production.up.railway.app/;
the component catalog is at `/components`, with grouped navigation and copyable Java/Wicket source.
The `/studio` alias remains available. Its [guide](../docs/guides/clover-studio.md) is included in the static
documentation. The static component preview remains a browser preview.

**Component preview** (`#components`, styles in `assets/preview.css`) uses the library's component scripts and the
page's look; its footer names the current look. Demo forms, buttons, dialogs, sheets, dropdown menus, popovers,
tooltips and toasts run locally in the browser; no information is submitted or persisted. The site distinguishes
this static preview from Wicket's server-side behavior.

**Skin gallery.** `build.mjs` turns `skin-sample.html` into `dist/skin-samples/<skin>.html`, one page per skin
loading only that skin's bundle, and fills `__SKIN_GALLERY__` from `skinDetails` in `skins.mjs`. Each sample takes the
page's theme and mode through `sample.js` (`data-sample-skin` fixes its skin). Frames are lazy, `aria-hidden` and
untabbable, so they add no tab stops or duplicate semantics. Samples post their card height (same origin only); the
gallery sizes every frame to the tallest sample through a constructable stylesheet. "Try <skin>" buttons appear only
with script and apply the skin to the whole page (`aria-pressed` marks the current one). Phones get a horizontal snap
carousel.

**Compact mobile preview.** At 760px and below, examples marked `studio-extra` are tucked away behind
`#studio-expand` until requested; without script the full preview remains. Account Settings and fragment links
that target a tucked-away example expand it first.

**Showcase screenshots** (`assets/studio-desktop.webp`, `assets/studio-phone.webp`) are committed captures of the
live Clover Studio overview (`?mode=light` at 1440×900 and `?mode=dark` at 390×844, device scale 2, WebP q82).
Refresh them when Studio's overview changes noticeably.

**Social card.** `assets/social.png` (1200×630) is rendered from `social-card.html`, which frames three of the built
skin samples and names no version, so releases don't make it stale. It isn't part of the built site. To render it:
build the site, `cp site/social-card.html site/dist/`, run `node site/serve.mjs 4173` and capture
`http://127.0.0.1:4173/shadwick/social-card.html` at 1200×630 and device scale 1 (for example
`chromium --headless=new --hide-scrollbars --window-size=1200,630 --force-device-scale-factor=1
--screenshot=site/assets/social.png <url>`).

**Catalog.** Six featured families have decorative miniatures (`aria-hidden`) drawn with the tokens and
component classes, so they follow the page's look. The other families form a compact list.

**Motion.** Sections settle into place with scroll-driven animations of the `translate` property only, inside
`prefers-reduced-motion: no-preference` and `@supports (animation-timeline: view())`. Content never starts
hidden, so screenshots and accessibility audits are unaffected; hover lifts use `transform` independently.

The preview places the chart, inline calendar and compact month view together below the main cards; keep the
calendar out of the preferences column so its height cannot leave a large gap before the chart. Insights use
three columns on desktop, a full-width chart above two calendars on tablet, and one column on mobile.

## Build and preview

From the repository root:

```sh
./mvnw -B -pl shadwick-core -am verify
node site/build.mjs
node site/check.mjs
node site/serve.mjs
```

Open **http://127.0.0.1:4173/shadwick/**. The preview deliberately uses a project subpath to catch asset URL problems before deployment. Stop it with Ctrl+C. An optional positional argument changes the port (`node site/serve.mjs 4174`).

If Node isn't on your PATH, use the Node installed by Maven: `./shadwick-core/target/node/node` instead of `node` (Windows: `shadwick-core\target\node\node.exe`).

`build.mjs` writes the ignored `site/dist/`, copying the ten minified standalone skin bundles and core component scripts from `shadwick-core/target/classes`. Never edit these copied assets or commit generated site output. Edit the page in `index.html`, presentation in `assets/site.css` (page) and `assets/preview.css` (component preview), the sample frames' in `assets/sample.css`, and interactions in `assets/site.js`, `hero.js`, `walk.js` and `look.js`. All asset URLs are relative. CSS, scripts and image/icon references receive content hashes in their query strings, including dynamically selected skins and table icons, so a new deployment does not reuse stale assets from a previous version.

## GitHub Pages

1. In the repository's **Settings → Pages**, select **GitHub Actions** as the build and deployment source.
2. Commit and push the site and the library sources it uses to `main`.
3. The **Website** workflow builds and tests the library, builds and checks the static site, uploads its artifact, and deploys it to the `github-pages` environment. Pull requests build and check the artifact without deploying. The workflow can also be run manually.

The site is served at `https://shadwick.dev/`: the domain is set in the repository's GitHub Pages settings, and the
Website workflow passes it to the build as `SITE_URL`, from which the canonical and social URLs are made. Without
`SITE_URL` (local builds, forks), the build derives `https://<owner>.github.io/<repository>/` from `GITHUB_REPOSITORY`.
See [GitHub's custom workflow documentation](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages).

## Design and checks

By default the page uses the Clover theme's ivory canvas, forest-green accents and Geist typography; every look a visitor picks must stay as readable. Shadwick’s original four-leaf clover represents a lucky find and a welcoming developer experience, with a botanical nod to Shadleaf. The vector mark lives in `assets/logo.svg`, with the same artwork in the favicon and a one-color version in the icon sprite; the social card carries the same identity. A reduced-motion preference disables decorative animation. Navigation, the look picker, code copying, field validation, menus and overlays work with a keyboard. The page remains readable with JavaScript disabled; interactive controls are progressively enabled.

`check.mjs` verifies IDs, local anchors, SVG symbols, fonts, required assets, license files, subpath-safe references and matching content hashes. Before shipping visual changes, inspect desktop and narrow mobile layouts in a browser, try all skins, themes and modes (axe in a few combinations, Chromium and Firefox), test invalid form input, menu arrows/typeahead/Tab, toast Alt+T/dismissal/timer pausing, Escape and focus return on overlays (including the menu’s delete confirmation), and copy a code snippet. Browser testing should serve the built `dist/` at `/shadwick/`, as the preview does. Keep marketing typography scoped to its sections so it cannot override component dialog headings.

The studio includes the library sidebar: desktop icon rail, expandable navigation and a native mobile panel.
Its provider uses `data-sidebar-remember="false"`, so the preview stores no sidebar cookie.

The Layout selector moves that one navigation between its column and the site header; it never duplicates the
navigation or its IDs. Header placement shows the desktop link row and the same mobile panel, with branding/account
footer marked panel-only. Switching closes any open panel and nested menu first. Explore is a native submenu; in
the icon rail activating its summary expands the sidebar. Collection actions use a native menu beside the link.
Try both layouts at desktop/mobile widths, including keyboard focus, nested-menu Escape and switching back to a
previously expanded sidebar. Layout selection is transient and the no-script preview keeps its native sidebar.

Account menus in the sidebar and header share a transient demo state. My account/Settings focus the corresponding
preview fields; Sign out/Sign in switch the preview state locally without contacting an authentication service.

Actions/Details in the button card uses the core tabs runtime and styles. Actions stays the initial panel; Details
contains a native single accordion and standalone collapsible. Keyboard arrows switch tabs, and the native sections
use Enter/Space. The tabs wrapper is the direct card-content child so the selected skin supplies its inset;
narrow cards stack the action buttons. Inactive panels remain zero-sized even with host card padding. The accordion has a fixed unique
name because this static preview is never replaced over Ajax; Wicket's repeating component generates names per render.
With scripting disabled the initial Actions panel remains visible. Check open disclosure content, switching back to
Actions and opening its menu, in all skins/modes and both sidebar/header compositions. These previews store no state.

The studio's illustration attachment uses the core attachment anatomy, CSS and image fallback runtime.
Its stretched native button opens a labelled image-preview dialog; the separate download link saves the actual SVG
without opening the preview. Both remain usable without script in browsers with invoker commands. The preview follows
the page's look and supports Escape, its native close button and backdrop dismissal. Check the trigger/actions in
all skins and modes at desktop/mobile widths. The thumbnail has explicit dimensions, cover cropping and a fallback
icon; the preview preserves the illustration's aspect ratio. The original SVG is shared with the Wicket `/attachments` showcase.

The studio now includes a full-width invoice table using the actual table/pagination CSS. The six original rows
remain visible without script. With scripting, the preview filters names/invoices, sorts by invoice or amount,
shows three rows per page, keeps selected IDs across its pages and opens native invoice preview dialogs. Select-all
changes only eligible visible rows; INV-2005 is locked. All preview state is transient, with no storage or requests.
The preview demonstrates appearance/interactions; Wicket's providers and server callbacks own real table operations.
Check sorting, empty filters, checkboxes/indeterminate, pagination, preview/close/focus and dark-mode dialogs in all
skins, responsive widths and navigation placements. Source is assets/table-demo.js, without a runtime dependency.

The studio plan field now uses the actual custom-select anatomy and `select.js`. Browsers with customizable
select support use their styled native picker; other modern browsers progressively get the listbox. Both
retain the native select and its existing transient preview behavior. Check keyboard selection, reset/native
fallback, all skins/modes and narrow layouts; no inline positioning styles or persistent preferences are added.

The Project teams field uses the actual combobox CSS and `combobox.js`, backed by a native multiple select.
Type to filter, press Enter to add a chip, use Backspace/remove buttons to remove it, and Clear teams to reset
the choice locally. It has no server search or persistent storage. Without script it remains a labelled native
multiple select. Check chips, keyboard, narrow layouts, all skins/modes and native no-script selection.

The landing studio includes the actual inline calendar CSS/runtime for Next catch-up, and its project dialog
uses the date picker over the original native #project-date input. Selection stays local; the existing save toast
includes the ISO launch date. Check grid keys, nested popup focus/Escape, reset, all skins/modes and narrow
layouts. The catch-up field remains a native date input without script.

The Plans and progress section previews the actual chart CSS/runtime over native SVG and a data disclosure.
The adjacent month view uses server-style static HTML for October–December 2026; native fragment links
switch the visible month without script. Both previews follow the page's look and the navigation layout.

All ten skins can be picked: Vega, Lyra, Nova, Maia, Mira, Luma, Rhea, Sera, Sketch and Siva, each its actual standalone
bundle. Extra decorative card shadows in the preview apply only to Vega/Lyra, preserving the other skins' own card
identities. Sketch's local handwriting fonts and OFL license are copied to `dist/fonts/balsamiq-sans/`; with Sketch
the whole page is handwritten, as an application in that skin is.

The collection catalog links to all implemented families, including calendars/date pickers, month view, charts,
data tables/pagination, disclosures, attachments and reusable layouts. The status copy lists the nine shipped
skins and built-in messages in nine languages. The static page remains English; the runnable Wicket
showcase has a language picker and a dedicated `/internationalization` page. A language panel below the
catalog names all nine languages, including Croatian, and links to the locale setup/override guide.
Searchable component documentation is available under `/docs/`. Clover Studio is implemented and
hosted on Railway, with source examples in the component catalog. Maven Central publication remains pending.

The display catalog includes progress bars/rings, native meters, star ratings and busy Ajax buttons.
The runnable Wicket `/status-controls` page exercises these APIs; the static studio remains a local preview.

The table catalog copy now includes inline edits, lazy row details, column choices and CSV exports.
The runnable `/advanced-tables` example demonstrates server-side behavior; the static invoice preview
continues to use transient sample interactions.

## Component documentation

The same build generates `/docs/` from the Markdown and catalog in `../docs/`. It includes searchable
navigation, on-page links, complete Java/HTML examples, copy controls and API references read from Java
sources. Guides remain readable as Markdown on GitHub. The README keeps its existing heading anchors
as links to the focused guides. This static documentation does not deploy the runnable Wicket examples.

Run `./shadwick-core/target/node/node --test --test-isolation=none site/docs/*.test.mjs` before building when the renderer/API scanner changes. The checker
now validates every generated HTML page, cross-page fragments, Markdown source links, the search inventory
and versioned assets. `DocumentationBrowserTest` audits every guide in desktop/light and mobile/dark
views and exercises search recovery, clipboard fallbacks and native navigation. Docs changes trigger the Website workflow. Source/authoring instructions are in
`../docs/CONTRIBUTING.md`. Preview at `http://127.0.0.1:4173/shadwick/docs/`.

## Agent guidance

The build also publishes `/llms.txt`, an `index.md` companion for every documentation page, and the complete
portable Shadwick skill at `/skills/shadwick/`. Markdown guides include the same source-derived API declarations
as their HTML pages. HTML metadata advertises the Markdown companion and documentation index.

`../shadwick/` is the skill source. Its references and working templates remain usable when copied out of this
repository; template/source parity and local links are checked before publication. The documentation test command above
includes the agent-resource tests, and `node site/check.mjs` crawls the generated index, Markdown targets and
published skill. The publisher uses Node built-ins. See the agent guide under `/docs/`
and `../docs/CONTRIBUTING.md` for maintenance.

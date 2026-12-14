# App layout

Extend `SwAppLayout` to share a complete application shell across pages. It follows OatAppLayout's constructors and
protected model/factory hooks, using the existing Shadwick components:

```java
public abstract class WorkspaceLayout extends SwAppLayout {
    protected WorkspaceLayout(PageParameters parameters) { super(parameters); }

    @Override protected IModel<String> appNameModel() { return Model.of("My workspace"); }
    @Override protected IModel<List<MenuItem>> sidebarMenuItemsModel() {
        return Model.ofList(List.of(
                MenuItem.of("Overview", OverviewPage.class).withIcon("house"),
                MenuItem.of("Inbox", InboxPage.class).withIcon("mail")));
    }

    // Omit this override for a sidebar with an icon rail.
    @Override protected SidebarBehavior.Placement sidebarPlacement() {
        return SidebarBehavior.Placement.HEADER;
    }
}
```

Concrete pages pass their `PageParameters` to `super`, add their usual components with `add(...)`, and put their
markup in `<wicket:extend>…</wicket:extend>`. A single focusable `<main id="sw-main">` receives that content. The first
link skips to it, `lang` follows the page locale, and the priority theme script applies browser preferences before
paint. The defaults are an inset sidebar, icon collapse, remembered desktop state and a header theme menu. Layout
hooks run in `onInitialize`, after the subclass constructor has initialized its fields. Page spacing and content
typography belong to the application.

Override `appTitleModel()` for the document title (`SwAppLayout.title` by default; the name resource is
`SwAppLayout.name`). `newTopNavExtra(id)` supplies header actions such as a panel containing a mode toggle and
header `SwUserMenu`. `newSidebarHeader(id)` supplies branding, and `newSidebarFooter(id)` supplies a footer such as
`SwUserMenu`; use the supplied IDs. In header placement, sidebar header/footer slots are mobile-only.

## Content at the start of the top bar

> **New in 0.3.0.** `newTopNavStart(id)` isn't in 0.2.0; there the top bar always shows the app
> name after the trigger.

The top bar shows the sidebar trigger, the app name, the header navigation (in header placement) and the
`newTopNavExtra` actions at the end. `newTopNavStart(id)` puts other content in the app name's place, typically a
breadcrumb, as shadcn/ui's inset sidebar blocks do. It is called once, from `onInitialize`; the default, `null`, keeps
the app name, and the page renders exactly as in 0.2.0. A returned component, with the supplied ID, goes into a
`<div class="sw-app-layout-start">` after a decorative vertical separator. The separator is hidden whenever the
trigger is: on a desktop in header placement, with `Collapsible.NONE`, and on a desktop without JavaScript. The slot is
the same in both placements; in header placement it comes before the navigation row.

A breadcrumb needs a `<nav>`, so return a fragment from the layout's markup:

```java
@Override
protected Component newTopNavStart(String id) {
    Fragment start = new Fragment(id, "breadcrumbStart", this);
    start.add(SwBreadcrumb.of("breadcrumb", Model.ofList(breadcrumb()), (item, level) -> item.add(
            new BookmarkablePageLink<>("link", level.pageClass(), level.parameters())
                    .add(new Label("label", level.label())))).setCurrent(title()));
    return start;
}
```

```html
<wicket:fragment wicket:id="breadcrumbStart"><nav wicket:id="breadcrumb"></nav></wicket:fragment>
```

Here `breadcrumb()` and `title()` are the layout's own methods that each page implements. A breadcrumb without levels
above the current page renders nothing, which would leave the separator next to an empty slot on a top-level page;
start the trail at a root level, such as the application or team, so every page has one. The
[Collapses to icons](../layouts/collapses-to-icons.md) recipe shows the whole layout. A long trail wraps inside the slot
instead of pushing the end actions away; on narrow screens, `setMaxItems` collapses middle levels into a menu.

`sidebarVariant()`, `sidebarCollapsible()` and `sidebarSize()` (new in 0.3.0) select the appearance; `newSidebarProviderBehavior()` configures the
cookie, initial state or disabled persistence. `newModeBehavior()` configures appearance or returns null for
application-owned appearance; also replace the default theme control if the app supplies another. `newSidebar(id)`
can replace the composed sidebar. `newMenuLink`, `newMenuIcon`, `isCurrentPage`, `isAuthorized`, `newMenuAction` and
`newGroupAction` expose the same hooks on the base page. Default route matching uses the exact page class and supplied
parameters, or for an entry with a URL the browser's path ([Links to URLs](sidebar.md#links-to-urls)); override it
when UI query parameters should not affect the current entry.

After initialization, `getSidebar()`, `getTopNav()`, `getMain()` and `getProvider()` expose the shell. Use
`target.add(getSidebar().getMenu())` to refresh navigation in place; a whole sidebar replacement closes its panel.
The **App layouts** showcases (`/layouts` and `/header-layout`) share content and routes across both compositions,
with submenu navigation, badge actions, Ajax refresh/replacement and theme preferences. The landing studio's Layout
selector moves its existing navigation between the two compositions without storing a preference.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-app-layout` |  |  |
| `sw-app-layout-start` |  |  |
| `sw-app-name` |  |  |
<!-- /styling-hooks -->

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.ComponentIds;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.SidebarBehavior;
import dev.jbaby.shadwick.behaviors.SidebarActionBehavior;
import dev.jbaby.shadwick.behaviors.TooltipBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.AbstractLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.StringResourceModel;

import java.util.List;
import java.util.Objects;

/**
 * Navigation links and collapsible groups, using OatAppLayout's MenuItem and link hooks.
 * Bind to a nav directly inside a sidebar provider; pair it with a sidebar inset and trigger.
 * Desktop state is browser-owned. Replacing the whole sidebar closes its mobile panel;
 * {@link #getMenu()} can be updated in place for badges. Navigation uses ordinary links.
 */
public class SwSidebar extends Panel {

    public static final String HEADER_ID = "header";
    public static final String FOOTER_ID = "footer";

    private final SidebarBehavior appearance = new SidebarBehavior();
    private boolean groupsOpen;
    private MenuItem.Size size;
    private final WebMarkupContainer menu = new WebMarkupContainer("menu");
    private IModel<String> label;

    public SwSidebar(String id) {
        this(id, Model.ofList(List.of()));
    }

    public SwSidebar(String id, IModel<List<MenuItem>> items) {
        super(id);
        add(appearance);
        add(new WebMarkupContainer(HEADER_ID).setVisible(false), new WebMarkupContainer(FOOTER_ID).setVisible(false));
        menu.setOutputMarkupId(true);
        add(menu);
        menu.add(new ListView<>("items", OncePerRequestModel.of(Objects.requireNonNull(items))) {
            @Override
            protected void populateItem(ListItem<MenuItem> item) {
                populateNavigationItem(item, true);
            }
        });
        WebMarkupContainer close = new WebMarkupContainer("close");
        // Explicit lambdas keep distinct serialized identities for inherited Component methods.
        close.add(AttributeModifier.replace("popovertarget", (IModel<String>) () -> getMarkupId()));
        close.add(AttributeModifier.replace("aria-label", new StringResourceModel("SwSidebar.close", this)
                .setDefaultValue("Close sidebar")));
        close.add(new ButtonBehavior(ButtonBehavior.Variant.GHOST).setSize(ButtonBehavior.Size.ICON));
        add(close);
    }

    private Component absent(String id) { return new WebMarkupContainer(id).setVisible(false); }

    private boolean isVisibleEntry(MenuItem entry) {
        if (entry.isGroup()) return entry.items().stream().anyMatch(this::isVisibleEntry);
        if (entry.isLink() && !isAuthorized(entry)) return false;
        return !entry.isSubmenu() || entry.isLink() || entry.children().stream().anyMatch(this::isVisibleEntry);
    }

    private boolean containsCurrent(MenuItem entry) {
        if (!isVisibleEntry(entry)) return false;
        return entry.isLink() && isCurrentPage(entry)
                || entry.items().stream().anyMatch(this::containsCurrent)
                || entry.children().stream().anyMatch(this::containsCurrent);
    }

    private void populateNavigationItem(ListItem<MenuItem> item, boolean allowGroup) {
        MenuItem entry = item.getModelObject();
        item.add(AttributeModifier.replace("data-panel-only", entry.panelOnly() ? "" : null));
        if (entry.isGroup() && allowGroup) {
            item.add(absent("link"), absent("menuBadge"), absent("badgeLabel"), absent("submenu"), absent("action"));
            item.add(newMenuGroup("group", entry));
        } else {
            IModel<String> text = OncePerRequestModel.of(wrap(entry.label()));
            if (entry.isLink()) populateMenuLink(item, text, false);
            else item.add(absent("link"), absent("menuBadge"), absent("badgeLabel"));
            item.add(entry.isSubmenu() ? new Submenu("submenu", entry, text) : absent("submenu"));
            Component action = entry.isSubmenu() ? absent("action") : newMenuAction("action", entry);
            action.add(new SidebarActionBehavior(SidebarActionBehavior.Kind.MENU));
            item.add(action);
            if (allowGroup) item.add(absent("group"));
        }
        item.setVisible(isVisibleEntry(entry));
    }

    private WebMarkupContainer newMenuGroup(String id, MenuItem group) {
        WebMarkupContainer container = new WebMarkupContainer(id);
        WebMarkupContainer details = new WebMarkupContainer("details");
        container.add(details);
        if (group.iconHidden()) container.add(AttributeModifier.replace("data-icon-hidden", ""));
        // Transparent, so the label and icon keep their paths directly under "details"
        WebMarkupContainer summary = new TransparentWebMarkupContainer("summary");
        details.add(summary);
        Label label = new Label("label", OncePerRequestModel.of(wrap(group.label())));
        label.setOutputMarkupId(true);
        container.add(AttributeModifier.replace("aria-labelledby", (IModel<String>) () -> label.getMarkupId()));
        details.add(label, new SwIcon("groupIcon", group.icon() != null ? group.icon() : Model.of("folder")));
        details.add(AttributeModifier.replace("open", (IModel<String>) () ->
                groupsOpen || group.items().stream().anyMatch(this::containsCurrent) ? "open" : null));
        if (!group.collapsible()) {
            // A plain heading over always visible entries, rather than a native disclosure
            details.add(renamed("div", "sw-sidebar-group-content"));
            summary.add(renamed("div", null));
        }
        details.add(new ListView<>("groupItems", Model.ofList(group.items())) {
            @Override
            protected void populateItem(ListItem<MenuItem> item) {
                populateNavigationItem(item, false);
            }
        });
        Component action = newGroupAction("groupAction", group);
        action.add(new SidebarActionBehavior(SidebarActionBehavior.Kind.GROUP));
        container.add(action);
        return container;
    }

    // Turns a disclosure part into a plain element, after the markup's own attributes
    private static Behavior renamed(String tagName, String cssClass) {
        return new Behavior() {
            @Override
            public void onComponentTag(Component component, ComponentTag tag) {
                tag.setName(tagName);
                tag.remove("open");
                if (cssClass != null) tag.put("class", cssClass);
            }
        };
    }

    // The entry's own size, or the sidebar's; sub-items have only a small size
    private String sizeOf(MenuItem entry, boolean sub) {
        MenuItem.Size chosen = entry.size() != null ? entry.size() : size;
        if (chosen == MenuItem.Size.SMALL) return "sm";
        return chosen == MenuItem.Size.LARGE && !sub ? "lg" : null;
    }

    private void addLook(Component button, MenuItem entry, boolean sub) {
        button.add(AttributeModifier.replace("data-size", (IModel<String>) () -> sizeOf(entry, sub)));
        if (!sub && entry.variant() == MenuItem.Variant.OUTLINE) button.add(AttributeModifier.replace("data-variant", "outline"));
    }

    private void populateMenuLink(ListItem<MenuItem> item, IModel<String> text, boolean sub) {
        MenuItem entry = item.getModelObject();
        AbstractLink link = newMenuLink("link", entry);
        if (sub) link.add(AttributeModifier.replace("class", "sw-sidebar-menu-sub-button"));
        link.add(new Label("label", text), newMenuIcon("icon", entry));
        addLook(link, entry, sub);
        if (entry.disabled()) {
            // No href (Wicket's own disabled link), out of the tab order, announced as unavailable
            link.setEnabled(false);
            link.add(AttributeModifier.replace("aria-disabled", "true"), AttributeModifier.replace("tabindex", "-1"));
        }
        link.add(AttributeModifier.replace("aria-current", (IModel<String>) () -> !entry.disabled() && isCurrentPage(entry) ? "page" : null));
        link.add(AttributeModifier.replace("data-sw-sidebar-hint", ""));
        link.add(new TooltipBehavior(text).setMode(TooltipBehavior.Mode.LABEL).setPlacement(TooltipBehavior.Placement.RIGHT));
        Label badge = new Label("menuBadge", entry.badge() != null ? entry.badge() : new Model<>()) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                Object value = getDefaultModelObject();
                setVisible(value != null && !value.toString().isBlank()
                        && (!(value instanceof Number number) || number.doubleValue() != 0));
            }
        };
        badge.setOutputMarkupId(true);
        // With a label, screen readers hear it in place of the badge's own text
        Label badgeLabel = new Label("badgeLabel", entry.badgeLabel() != null ? entry.badgeLabel() : new Model<>()) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                badge.configure();
                setVisible(entry.badgeLabel() != null && badge.isVisible());
            }
        };
        badgeLabel.setOutputMarkupId(true);
        badge.add(AttributeModifier.replace("aria-hidden", (IModel<String>) () -> entry.badgeLabel() != null ? "true" : null));
        link.add(AttributeModifier.replace("aria-describedby", (IModel<String>) () -> {
            badge.configure();
            if (!badge.isVisible()) return null;
            return entry.badgeLabel() != null ? badgeLabel.getMarkupId() : badge.getMarkupId();
        }));
        item.add(link, badge, badgeLabel);
        item.setVisible(isAuthorized(entry));
    }

    /** A native button beside a leaf item; give it an aria-label. Its body contains a decorative ellipsis. */
    protected Component newMenuAction(String id, MenuItem item) { return absent(id); }

    /** A native button beside the group heading, outside its summary; give it an aria-label. */
    protected Component newGroupAction(String id, MenuItem group) { return absent(id); }

    private class Submenu extends Panel {
        Submenu(String id, MenuItem entry, IModel<String> text) {
            super(id);
            boolean linked = entry.isLink();
            add(AttributeModifier.append("class", linked ? "sw-sidebar-menu-sub-collapsible" : "sw-sidebar-menu-collapsible"));
            add(AttributeModifier.replace("open", (IModel<String>) () -> containsCurrent(entry) ? "open" : null));
            WebMarkupContainer summary = new WebMarkupContainer("summary");
            summary.add(AttributeModifier.append("class", linked ? "sw-sidebar-menu-action" : "sw-sidebar-menu-button"));
            if (!linked) addLook(summary, entry, false);
            summary.add(AttributeModifier.replace("aria-label", linked
                    ? new StringResourceModel("SwSidebar.pages", SwSidebar.this).setParameters(text) : null));
            summary.add(new Label("label", text).setVisible(!linked));
            summary.add(linked ? absent("icon") : newMenuIcon("icon", entry));
            summary.add(new SwIcon("chevron", "chevron-right").add(AttributeModifier.append("class",
                    linked ? "sw-sidebar-menu-sub-toggle-icon" : "sw-sidebar-menu-button-chevron")));
            if (!linked) summary.add(new TooltipBehavior(text).setMode(TooltipBehavior.Mode.LABEL)
                    .setPlacement(TooltipBehavior.Placement.RIGHT), AttributeModifier.replace("data-sw-sidebar-hint", ""));
            add(summary);
            add(new ListView<>("children", Model.ofList(entry.children())) {
                @Override protected void populateItem(ListItem<MenuItem> item) {
                    item.add(AttributeModifier.replace("data-panel-only", item.getModelObject().panelOnly() ? "" : null));
                    populateMenuLink(item, OncePerRequestModel.of(wrap(item.getModelObject().label())), true);
                }
            });
            setVisible(entry.children().stream().anyMatch(SwSidebar.this::isVisibleEntry));
        }
    }

    /**
     * The entry's link: a bookmarkable page link, or a link to its URL. Override for custom navigation, including Ajax
     * links; supply the link with this id.
     */
    protected AbstractLink newMenuLink(String id, MenuItem item) {
        return CurrentPage.link(id, item.pageClass(), item.parameters(), item.url());
    }

    /** Override for application-owned icon markup. */
    protected Component newMenuIcon(String id, MenuItem item) {
        return new SwIcon(id, item.icon() != null ? item.icon() : Model.of("circle"));
    }

    /**
     * Exact page class and, when supplied, page parameters; for a URL entry, the browser's path (see
     * {@link MenuItem#of(String, String)}). Override for custom route matching.
     */
    protected boolean isCurrentPage(MenuItem item) {
        return CurrentPage.isCurrent(getPage(), item.pageClass(), item.parameters(), item.url());
    }

    /** Whether the user may open the entry's page; entries with a URL are always shown. */
    protected boolean isAuthorized(MenuItem item) {
        return item.pageClass() == null
                || getApplication().getSecuritySettings().getAuthorizationStrategy().isInstantiationAuthorized(item.pageClass());
    }

    public SwSidebar setSide(SidebarBehavior.Side side) {
        appearance.setSide(side);
        return this;
    }

    public SwSidebar setVariant(SidebarBehavior.Variant variant) {
        appearance.setVariant(variant);
        return this;
    }

    public SwSidebar setCollapsible(SidebarBehavior.Collapsible collapsible) {
        appearance.setCollapsible(collapsible);
        return this;
    }

    public SwSidebar setPlacement(SidebarBehavior.Placement placement) { appearance.setPlacement(placement); return this; }

    /**
     * Opens every labelled group when the page loads, as the sections of documentation are, instead of only the group
     * holding the current page (the default). The groups stay collapsible.
     */
    public SwSidebar setGroupsOpen(boolean open) {
        groupsOpen = open;
        return this;
    }

    public boolean isGroupsOpen() { return groupsOpen; }

    /**
     * The height of every entry without its own ({@link MenuItem#withSize}): {@code SMALL} for a dense list,
     * {@code LARGE} for entries with two lines; {@code null} or {@code DEFAULT} for the usual one. Sub-menu entries
     * take only the small size.
     */
    public SwSidebar setSize(MenuItem.Size size) {
        this.size = size;
        return this;
    }

    public MenuItem.Size getSize() { return size; }

    public SwSidebar setLabel(String label) {
        return setLabel(Model.of(label));
    }

    public SwSidebar setLabel(IModel<String> label) {
        this.label = label;
        return this;
    }

    /** Ajax target for updating links/badges while keeping an open mobile panel. */
    public WebMarkupContainer getMenu() {
        return menu;
    }

    public SwSidebar setHeader(Component header) {
        return slot(header, HEADER_ID);
    }

    public SwSidebar setFooter(Component footer) {
        return slot(footer, FOOTER_ID);
    }

    private SwSidebar slot(Component component, String id) {
        ComponentIds.forSlot(component, id, "The sidebar's " + (HEADER_ID.equals(id) ? "header" : "footer"));
        replace(component);
        return this;
    }

    @Override
    protected void onComponentTag(ComponentTag tag) {
        checkComponentTag(tag, "nav");
        super.onComponentTag(tag);
        if (label != null) {
            tag.put("aria-label", wrap(label).getObject());
        } else if (tag.getAttribute("aria-label") == null && tag.getAttribute("aria-labelledby") == null) {
            tag.put("aria-label", getString("SwSidebar.label"));
        }
    }

    @Override
    protected void onDetach() {
        if (label != null) label.detach();
        super.onDetach();
    }
}

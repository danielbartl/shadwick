package dev.jbaby.shadwick.components;

import org.apache.wicket.Page;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * A sidebar navigation entry for {@link SwSidebar}: either a link - a label and the
 * Wicket {@link Page} it opens, optionally with {@link PageParameters}, or a URL - or a
 * {@linkplain #group group} of links under a heading, which the sidebar shows as a
 * collapsible section, open while one of its pages is shown. A {@link #submenu} has
 * leaf page links below a native summary; {@link #withChildren} adds a disclosure beside
 * an entry's own page link. A labelled group may contain either kind. Entries for pages the
 * current user isn't authorized to instantiate are left out, and so is a group left
 * without entries.
 * <p>
 * A link can show a count or short text next to its label, such as unread messages,
 * with {@link #withBadge}:
 * <pre>{@code
 * MenuItem.group("Sales",
 *         MenuItem.of("Orders", OrdersPage.class).withBadge(() -> orders.countOpen()),
 *         MenuItem.of("Invoices", InvoicesPage.class))
 * }</pre>
 *
 * @param label the label; use a {@code ResourceModel} to translate it
 * @param pageClass the page to link to, or {@code null} for a group
 * @param parameters the page parameters, or {@code null}
 * @param url the address of a link that isn't to a Wicket page, or {@code null}: a path starting with {@code /} is
 *            relative to the servlet context ({@link #of(String, String)})
 * @param badge the badge's content, or {@code null} for none
 * @param items a group's entries; empty for a link
 * @param icon the optional Lucide name model (a Shadwick extension)
 * @param children leaf links in a submenu, distinct from a labelled group
 * @param panelOnly whether this entry is only shown in the mobile panel
 * @param disabled whether this link is shown but can't be followed ({@link #withDisabled})
 * @param badgeLabel what a screen reader says for the badge, or {@code null} for its visible text ({@link #withBadgeLabel})
 * @param size this entry's height, or {@code null} for the sidebar's ({@link #withSize}, {@link SwSidebar#setSize})
 * @param variant this entry's look, or {@code null} for the default ({@link #withVariant})
 * @param iconHidden whether this group is left out while the sidebar is collapsed to icons ({@link #withIconHidden})
 * @param collapsible whether this group opens and closes; {@code true} unless set ({@link #withCollapsible})
 */
public record MenuItem(
        IModel<String> label,
        Class<? extends Page> pageClass,
        PageParameters parameters,
        IModel<String> url,
        IModel<?> badge,
        List<MenuItem> items,
        IModel<String> icon,
        List<MenuItem> children,
        boolean panelOnly,
        boolean disabled,
        IModel<String> badgeLabel,
        Size size,
        Variant variant,
        boolean iconHidden,
        boolean collapsible
) implements Serializable {

    /** A menu button's height: {@code SMALL} for a dense list, {@code LARGE} for an entry with two lines of text. */
    public enum Size { SMALL, DEFAULT, LARGE }

    /** A menu button's look: {@code OUTLINE} adds a background and a border. */
    public enum Variant { DEFAULT, OUTLINE }

    public MenuItem {
        Objects.requireNonNull(label, "label");
        items = items == null ? List.of() : List.copyOf(items);
        children = children == null ? List.of() : List.copyOf(children);
        if (pageClass != null && url != null) throw new IllegalArgumentException("A link goes to a page or to a URL, not both");
        if (url != null && parameters != null) throw new IllegalArgumentException("Page parameters belong to a page link; put them in the URL");
        boolean link = pageClass != null || url != null;
        if (items.isEmpty()) {
            if (children.isEmpty() && !link) {
                throw new NullPointerException("pageClass: a menu item needs a page, a URL, a group or submenu entries");
            }
        } else {
            if (link) {
                throw new IllegalArgumentException("A group has entries instead of a link of its own");
            }
            if (!children.isEmpty()) throw new IllegalArgumentException("Use either group entries or submenu children");
            for (MenuItem item : items) {
                if (item.isGroup()) {
                    throw new IllegalArgumentException("Groups can't be nested");
                }
            }
        }
        if (children.stream().anyMatch(item -> item.isGroup() || item.isSubmenu())) {
            throw new IllegalArgumentException("Submenu children must be leaf links");
        }
        if (!link && badge != null) throw new IllegalArgumentException("Only links can have badges");
        if (!collapsible && items.isEmpty()) throw new IllegalArgumentException("Only a group can be left open for good");
        if (iconHidden && items.isEmpty()) throw new IllegalArgumentException("Only a group can be hidden in the icon strip");
    }

    /** Wicket Oat's constructor: a link or group without icon, submenu or the options set by the {@code with…} methods. */
    public MenuItem(IModel<String> label, Class<? extends Page> pageClass, PageParameters parameters, IModel<?> badge, List<MenuItem> items) {
        this(label, pageClass, parameters, null, badge, items, null, List.of(), false, false, null, null, null, false, true);
    }

    /** Optional Lucide icon for this entry; a generic circle is used otherwise. */
    public MenuItem withIcon(String icon) { return withIcon(Model.of(icon)); }
    public MenuItem withIcon(IModel<String> icon) {
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** A native disclosure whose summary opens a list of page links, rather than navigating itself. */
    public static MenuItem submenu(String label, MenuItem... children) { return submenu(Model.of(label), children); }
    public static MenuItem submenu(IModel<String> label, MenuItem... children) {
        if (children.length == 0) throw new IllegalArgumentException("A submenu needs at least one child");
        return new MenuItem(label, null, null, null, null, List.of(), null, List.of(children), false, false, null, null, null, false, true);
    }

    /** Keep this entry's page link and put a separate native disclosure beside it. */
    public MenuItem withChildren(MenuItem... children) {
        if (isGroup()) throw new IllegalStateException("A labelled group already has entries");
        if (children.length == 0) throw new IllegalArgumentException("A submenu needs at least one child");
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, List.of(children), panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    public MenuItem withPanelOnly(boolean panelOnly) {
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /**
     * A link shown but not followed, for a page the user will be able to open later: it has no {@code href}, isn't in
     * the tab order and is drawn faded. Leave out pages the user may never open instead (see {@code isAuthorized}).
     */
    public MenuItem withDisabled(boolean disabled) {
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** What a screen reader says for the badge instead of its visible text, e.g. "12 unread messages" for "12". */
    public MenuItem withBadgeLabel(String label) { return withBadgeLabel(label != null ? Model.of(label) : null); }

    public MenuItem withBadgeLabel(IModel<String> badgeLabel) {
        if (!isLink()) throw new IllegalStateException("Only links have badges, not groups");
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** This entry's height, overriding the sidebar's ({@link SwSidebar#setSize}); {@code null} uses the sidebar's. */
    public MenuItem withSize(Size size) {
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** This entry's look; {@code OUTLINE} adds a background and a border. Top-level entries only. */
    public MenuItem withVariant(Variant variant) {
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** Leaves this group out while the sidebar is collapsed to a strip of icons, e.g. a group of projects. */
    public MenuItem withIconHidden(boolean iconHidden) {
        if (!isGroup()) throw new IllegalStateException("Only a group can be hidden in the icon strip");
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** {@code false} shows this group's heading as a plain label with its entries always visible. */
    public MenuItem withCollapsible(boolean collapsible) {
        if (!isGroup()) throw new IllegalStateException("Only a group opens and closes");
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    public boolean isSubmenu() { return !children.isEmpty(); }

    /** Whether this entry is a link of its own, to a page or a URL. */
    public boolean isLink() { return pageClass != null || url != null; }

    /** A link to a page, with its parameters (or {@code null}). */
    public MenuItem(IModel<String> label, Class<? extends Page> pageClass, PageParameters parameters) {
        this(label, pageClass, parameters, null, List.of());
    }

    public MenuItem(String label, Class<? extends Page> pageClass) {
        this(Model.of(label), pageClass, null);
    }

    public static MenuItem of(String label, Class<? extends Page> pageClass) {
        return new MenuItem(Model.of(label), pageClass, null);
    }

    public static MenuItem of(String label, Class<? extends Page> pageClass, PageParameters parameters) {
        return new MenuItem(Model.of(label), pageClass, parameters);
    }

    public static MenuItem of(IModel<String> label, Class<? extends Page> pageClass) {
        return new MenuItem(label, pageClass, null);
    }

    public static MenuItem of(IModel<String> label, Class<? extends Page> pageClass, PageParameters parameters) {
        return new MenuItem(label, pageClass, parameters);
    }

    /**
     * A link to an address that isn't a Wicket page, such as a Spring MVC page during a migration, or a page of
     * another module the menu mustn't depend on. A path starting with {@code /} is relative to the servlet context, so
     * {@code "/tickets"} works under any context path; other URLs are written as they are. The link is current
     * ({@code aria-current="page"}) while the browser's path is the link's, whatever the query string and a trailing
     * slash; override {@code isCurrentPage} for other rules, e.g. to keep it current on the pages below it.
     */
    public static MenuItem of(String label, String url) {
        return of(Model.of(label), Model.of(Objects.requireNonNull(url, "url")));
    }

    public static MenuItem of(IModel<String> label, String url) {
        return of(label, Model.of(Objects.requireNonNull(url, "url")));
    }

    public static MenuItem of(String label, IModel<String> url) {
        return of(Model.of(label), url);
    }

    public static MenuItem of(IModel<String> label, IModel<String> url) {
        return new MenuItem(label, null, null, Objects.requireNonNull(url, "url"), null, List.of(), null, List.of(),
                false, false, null, null, null, false, true);
    }

    /** A collapsible section of links under a heading. Groups can't contain groups. */
    public static MenuItem group(String label, MenuItem... items) {
        return group(Model.of(label), List.of(items));
    }

    /** A collapsible section of links under a heading. Groups can't contain groups. */
    public static MenuItem group(IModel<String> label, MenuItem... items) {
        return group(label, List.of(items));
    }

    /** A collapsible section of links under a heading. Groups can't contain groups. */
    public static MenuItem group(IModel<String> label, List<MenuItem> items) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("A group needs at least one entry");
        }
        return new MenuItem(label, null, null, null, items);
    }

    /**
     * This link with a badge after its label, e.g. a count. The badge is read on every
     * render and hidden while its content is {@code null}, empty or zero, so
     * {@code withBadge(() -> inbox.unreadCount())} shows only when there's something unread.
     */
    public MenuItem withBadge(IModel<?> badge) {
        if (!isLink()) {
            throw new IllegalStateException("Only links have badges, not groups");
        }
        return new MenuItem(label, pageClass, parameters, url, badge, items, icon, children, panelOnly, disabled, badgeLabel, size, variant, iconHidden, collapsible);
    }

    /** This link with a fixed badge after its label, e.g. "New". */
    public MenuItem withBadge(String badge) {
        return withBadge(Model.of(badge));
    }

    /** Whether this is a group of entries rather than a link. */
    public boolean isGroup() {
        return !items.isEmpty();
    }
}

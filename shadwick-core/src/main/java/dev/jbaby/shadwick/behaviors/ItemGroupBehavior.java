package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * Styles your own list of items: stacked with a gap that follows their size, or in a grid. On a {@code <ul>} or
 * {@code <ol>} of {@code <li class="sw-item">} it adds {@code role="list"}, which keeps the list semantics with the
 * markers removed; on another element it adds the role too, and each item needs {@code role="listitem"}. Put an
 * {@code <li aria-hidden="true"><div class="sw-separator sw-item-separator"></div></li>} between items for a line.
 */
public class ItemGroupBehavior extends StyledBehavior {

    /** How the items are laid out, as {@code data-layout}. */
    public enum Layout {
        /** Stacked. */
        LIST(null),
        /** As many columns as fit the width, for items with an image in their header. */
        GRID("grid");

        private final String value;

        Layout(String value) { this.value = value; }

        public String value() { return value; }
    }

    private Layout layout = Layout.LIST;

    public ItemGroupBehavior() { super("sw-item-group"); }

    public ItemGroupBehavior setLayout(Layout layout) { this.layout = Objects.requireNonNull(layout); return this; }
    public Layout getLayout() { return layout; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        tag.put("role", "list");
        LayoutAttributes.put(tag, "data-layout", layout.value());
    }
}

package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

/**
 * A dropdown menu's group label, optionally indented ({@link #setInset}) to line up with items that start with an
 * icon, as {@link DropdownMenuItemBehavior#setInset} does for items.
 */
public class DropdownMenuLabelBehavior extends StyledBehavior {
    private boolean inset;

    public DropdownMenuLabelBehavior() {
        super("sw-dropdown-menu-label");
    }

    public DropdownMenuLabelBehavior setInset(boolean inset) { this.inset = inset; return this; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        if (inset) tag.put("data-inset", "true");
        else tag.remove("data-inset");
    }
}

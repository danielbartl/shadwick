package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.SidebarTriggerBehavior;
import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.html.panel.Panel;

/** Icon button, bound to a native button tag. For your own button use SidebarTriggerBehavior. */
public class SwSidebarTrigger extends Panel {
    public SwSidebarTrigger(String id, Component sidebar) {
        super(id);
        add(new SidebarTriggerBehavior(sidebar));
        add(button);
    }

    private final ButtonBehavior button = new ButtonBehavior(ButtonBehavior.Variant.GHOST).setSize(ButtonBehavior.Size.ICON);

    /** The trigger's look; {@code GHOST} by default. */
    public SwSidebarTrigger setVariant(ButtonBehavior.Variant variant) {
        button.setVariant(java.util.Objects.requireNonNull(variant));
        return this;
    }

    /** One of the square icon sizes; {@code ICON} by default. */
    public SwSidebarTrigger setSize(ButtonBehavior.Size size) {
        if (size == null || size.value() == null || !size.value().startsWith("icon")) {
            throw new IllegalArgumentException("A sidebar trigger is an icon button: use one of the ICON sizes, not " + size);
        }
        button.setSize(size);
        return this;
    }
    @Override protected void onComponentTag(ComponentTag tag) { checkComponentTag(tag, "button"); super.onComponentTag(tag); }
}

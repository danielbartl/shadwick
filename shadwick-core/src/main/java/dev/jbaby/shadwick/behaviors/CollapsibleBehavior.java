package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * A native disclosure's server-rendered initial state and look. User toggles stay in the browser.
 * <p>
 * {@link Variant#PANEL} draws shadcn's basic collapsible: a muted panel while open, with its content padded inside.
 * On your own markup, draw the {@code <summary>} as a full-width ghost button
 * ({@code Sw.Behaviors.button(ButtonBehavior.Variant.GHOST)}) and end it in an {@code sw-collapsible-icon} chevron.
 */
public class CollapsibleBehavior extends StyledBehavior {

    /** The collapsible's look, as {@code data-variant}. */
    public enum Variant {
        /** A trigger and its content, nothing around them. */
        DEFAULT(null),
        /** A full-width trigger with its chevron at the end, and a muted panel around the open content. */
        PANEL("panel");

        private final String value;

        Variant(String value) { this.value = value; }

        /** The {@code data-variant} value, or null for the default. */
        public String value() { return value; }
    }

    private boolean open;
    private Variant variant = Variant.DEFAULT;

    public CollapsibleBehavior() { super("sw-collapsible"); }

    public boolean isOpen() { return open; }

    public CollapsibleBehavior setOpen(boolean open) { this.open = open; return this; }

    public Variant getVariant() { return variant; }

    public CollapsibleBehavior setVariant(Variant variant) { this.variant = Objects.requireNonNull(variant); return this; }

    @Override public void onComponentTag(Component component, ComponentTag tag) {
        if (!"details".equals(tag.getName())) throw new IllegalArgumentException("A collapsible requires <details> markup");
        super.onComponentTag(component, tag);
        if (open) tag.put("open", "open"); else tag.remove("open");
        if (variant.value() != null) tag.put("data-variant", variant.value()); else tag.remove("data-variant");
        if (!component.isEnabledInHierarchy()) tag.put("data-disabled", "true"); else tag.remove("data-disabled");
    }
}

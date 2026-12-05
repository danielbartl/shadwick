package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/** Styles the icon, avatar or image at the start of an item ({@code sw-item-media}). */
public class ItemMediaBehavior extends StyledBehavior {

    /** How the media shows its content, as {@code data-variant}. */
    public enum Variant {
        /** As it is: an avatar, or a few of them. */
        DEFAULT(null),
        /** Sizes an icon. */
        ICON("icon"),
        /** Crops an {@code <img>} to a square that follows the item's size. */
        IMAGE("image");

        private final String value;

        Variant(String value) { this.value = value; }

        public String value() { return value; }
    }

    private Variant variant = Variant.DEFAULT;

    public ItemMediaBehavior() { super("sw-item-media"); }

    public ItemMediaBehavior setVariant(Variant variant) { this.variant = Objects.requireNonNull(variant); return this; }
    public Variant getVariant() { return variant; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-variant", variant.value());
    }
}

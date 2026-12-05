package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * Styles your own element as an item: a row of media, content (title and description) and actions, with the parts
 * written as classes in the template ({@code sw-item-media}, {@code sw-item-content}, {@code sw-item-title},
 * {@code sw-item-description}, {@code sw-item-actions}, {@code sw-item-header}, {@code sw-item-footer}). A title with
 * an {@code <a class="sw-item-link">} makes the whole item a link while its actions stay clickable.
 */
public class ItemBehavior extends StyledBehavior {

    /** shadcn's item variants, as {@code data-variant}. */
    public enum Variant {
        /** No border or background. */
        DEFAULT(null),
        /** A border. */
        OUTLINE("outline"),
        /** A muted background. */
        MUTED("muted");

        private final String value;

        Variant(String value) { this.value = value; }

        public String value() { return value; }
    }

    /** shadcn's item sizes, as {@code data-size}: the padding, the gaps and an image's size. */
    public enum Size {
        EXTRA_SMALL("xs"),
        SMALL("sm"),
        DEFAULT(null);

        private final String value;

        Size(String value) { this.value = value; }

        public String value() { return value; }
    }

    private Variant variant = Variant.DEFAULT;
    private Size size = Size.DEFAULT;

    public ItemBehavior() { super("sw-item"); }

    public ItemBehavior setVariant(Variant variant) { this.variant = Objects.requireNonNull(variant); return this; }
    public Variant getVariant() { return variant; }

    public ItemBehavior setSize(Size size) { this.size = Objects.requireNonNull(size); return this; }
    public Size getSize() { return size; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-variant", variant.value());
        LayoutAttributes.put(tag, "data-size", size.value());
    }
}

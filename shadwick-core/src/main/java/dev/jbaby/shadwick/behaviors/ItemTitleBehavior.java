package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

/**
 * Styles an item's title ({@code sw-item-title}). With a heading level the title is a heading
 * ({@code role="heading"} and {@code aria-level}) that screen reader users can jump to; without one, plain text.
 */
public class ItemTitleBehavior extends StyledBehavior {
    private Integer headingLevel;

    public ItemTitleBehavior() { super("sw-item-title"); }

    /** The title's heading level, 1 to 6, or {@code null} for plain text (the default). */
    public ItemTitleBehavior setHeadingLevel(Integer level) {
        if (level != null && (level < 1 || level > 6)) {
            throw new IllegalArgumentException("A heading level is 1 to 6, not " + level);
        }
        this.headingLevel = level;
        return this;
    }

    public Integer getHeadingLevel() { return headingLevel; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "role", headingLevel == null ? null : "heading");
        LayoutAttributes.put(tag, "aria-level", headingLevel == null ? null : headingLevel.toString());
    }
}

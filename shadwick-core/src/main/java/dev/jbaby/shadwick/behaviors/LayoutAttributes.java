package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.markup.ComponentTag;

/** Writes a layout helper's option, or removes it for the default, so a re-render never keeps a stale value. */
final class LayoutAttributes {

    private LayoutAttributes() {
    }

    static void put(ComponentTag tag, String name, String value) {
        if (value != null) {
            tag.put(name, value);
        } else {
            tag.remove(name);
        }
    }
}

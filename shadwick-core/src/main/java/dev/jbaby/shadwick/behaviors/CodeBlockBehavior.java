package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

/**
 * Styles your own {@code <pre>} as a code block: muted, monospace, with its whitespace kept, scrolling long lines (or
 * wrapping them with {@link #setWrap}) and focusable, so a keyboard can scroll it. It has no copy button: that needs
 * the markup {@code SwCodeBlock} owns.
 */
public class CodeBlockBehavior extends StyledBehavior {
    private boolean wrap;

    public CodeBlockBehavior() { super("sw-code-block sw-code-block-content"); }

    public boolean isWrap() { return wrap; }

    /** Wraps long lines instead of scrolling them horizontally. */
    public CodeBlockBehavior setWrap(boolean wrap) { this.wrap = wrap; return this; }

    @Override public void onComponentTag(Component component, ComponentTag tag) {
        if (!"pre".equals(tag.getName())) throw new IllegalArgumentException("A code block behavior requires <pre> markup");
        super.onComponentTag(component, tag);
        if (tag.getAttribute("tabindex") == null) tag.put("tabindex", "0");
        if (wrap) tag.put("data-wrap", "true"); else tag.remove("data-wrap");
    }
}

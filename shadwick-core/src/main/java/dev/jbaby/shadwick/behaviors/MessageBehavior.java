package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * Styles your own element, usually an {@code <li>} in a list with {@link MessageListBehavior}, as one message: an
 * avatar ({@code sw-message-avatar}) beside a body with a header ({@code sw-message-header}: {@code sw-message-author},
 * {@code <time class="sw-message-time">}), the text ({@code sw-message-content}) and optional
 * {@code sw-message-sources} and {@code sw-message-actions}.
 */
public class MessageBehavior extends StyledBehavior {

    /** How a message looks, as {@code data-variant}. */
    public enum Variant {
        DEFAULT(null),
        /** A failed turn, such as an answer that could not be generated: the destructive colours. */
        ERROR("error");

        private final String value;

        Variant(String value) { this.value = value; }

        public String value() { return value; }
    }

    private Variant variant = Variant.DEFAULT;
    private boolean mine;

    public MessageBehavior() { super("sw-message"); }

    public MessageBehavior setVariant(Variant variant) { this.variant = Objects.requireNonNull(variant); return this; }
    public Variant getVariant() { return variant; }

    /** Whether the reader wrote this message: in a chat it is a bubble at the end, without the avatar. */
    public MessageBehavior setMine(boolean mine) { this.mine = mine; return this; }
    public boolean isMine() { return mine; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-variant", variant.value());
        LayoutAttributes.put(tag, "data-mine", mine ? "true" : null);
    }
}

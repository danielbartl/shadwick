package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/** Styles your own {@code <ol>} of messages ({@link MessageBehavior}) as a comment thread or a chat. */
public class MessageListBehavior extends StyledBehavior {

    /** How the messages are laid out, as {@code data-presentation}. */
    public enum Presentation {
        /** Every message at the start, without a bubble: comments, a ticket's conversation. */
        THREAD(null),
        /** The reader's own messages as bubbles at the end, the others as bubbles at the start: an assistant. */
        CHAT("chat");

        private final String value;

        Presentation(String value) { this.value = value; }

        public String value() { return value; }
    }

    private Presentation presentation = Presentation.THREAD;

    public MessageListBehavior() { super("sw-message-list"); }

    public MessageListBehavior setPresentation(Presentation presentation) {
        this.presentation = Objects.requireNonNull(presentation);
        return this;
    }

    public Presentation getPresentation() { return presentation; }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-presentation", presentation.value());
    }
}

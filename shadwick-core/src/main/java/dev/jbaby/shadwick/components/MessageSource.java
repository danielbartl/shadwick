package dev.jbaby.shadwick.components;

import java.io.Serializable;
import java.util.Objects;

/**
 * A source under a message, such as the article an answer was taken from: its label, and a link to it if it has an
 * address. A URL starting with {@code /} is relative to the application's context. Only paths and {@code http},
 * {@code https} and {@code mailto} URLs become links; a source without a URL ({@link #of(String)}), or with any other,
 * such as a {@code javascript:} URL in generated text, shows its label as text.
 *
 * @param label what the reader sees
 * @param url the source's address, or {@code null} for a source that has none, such as a section of a knowledge base
 */
public record MessageSource(String label, String url) implements Serializable {
    public MessageSource {
        Objects.requireNonNull(label, "label");
    }

    /** A source without an address, shown as text. */
    public static MessageSource of(String label) {
        return new MessageSource(label, null);
    }

    /** A source shown as a link to its address. */
    public static MessageSource of(String label, String url) {
        return new MessageSource(label, Objects.requireNonNull(url, "url"));
    }
}

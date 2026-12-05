package dev.jbaby.shadwick.components;

import java.io.Serializable;
import java.util.Objects;

/**
 * A source under a message, such as the article an answer was taken from: a link with its label. A URL starting with
 * {@code /} is relative to the application's context.
 */
public record MessageSource(String label, String url) implements Serializable {
    public MessageSource {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(url, "url");
    }
}

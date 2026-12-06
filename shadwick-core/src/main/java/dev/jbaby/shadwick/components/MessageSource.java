package dev.jbaby.shadwick.components;

import java.io.Serializable;
import java.util.Objects;

/**
 * A source under a message, such as the article an answer was taken from: a link with its label. A URL starting with
 * {@code /} is relative to the application's context. Only paths and {@code http}, {@code https} and {@code mailto}
 * URLs become links; any other, such as a {@code javascript:} URL in generated text, shows the label without a link.
 */
public record MessageSource(String label, String url) implements Serializable {
    public MessageSource {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(url, "url");
    }
}

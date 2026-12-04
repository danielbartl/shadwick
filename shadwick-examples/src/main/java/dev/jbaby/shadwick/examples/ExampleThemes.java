package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Theme;
import org.apache.wicket.request.resource.CssResourceReference;

import java.util.List;

/**
 * The showcase's example themes, each a stylesheet next to this class. They are the theming guide's three steps:
 * tokens only, tokens made for a skin, and tokens with rules of their own against the styling hooks.
 */
public final class ExampleThemes {

    /** Navy and slate colours and rounder corners: tokens only. */
    public static final Theme HARBOR = theme("harbor", "Harbor");

    /** Warm paper, ink-brown text and a serif font: tokens made for the sera skin. */
    public static final Theme PAPER = theme("paper", "Paper");

    /** A monospace font, a green accent and rules of its own against the styling hooks. */
    public static final Theme CONSOLE = theme("console", "Console");

    public static final List<Theme> ALL = List.of(HARBOR, PAPER, CONSOLE);

    private ExampleThemes() {
    }

    private static Theme theme(String name, String label) {
        return new Theme(name, label, new CssResourceReference(ExampleThemes.class, "themes/" + name + ".css"));
    }
}

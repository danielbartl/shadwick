package dev.jbaby.shadwick;

import org.apache.wicket.request.resource.ResourceReference;

import java.io.Serializable;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An application theme: a stylesheet that Shadwick adds right after the skin's, on every page, to set shadcn's tokens
 * ({@code --primary}, {@code --radius}, {@code --font-sans}, the status colours, ...) and, if it wants, its own rules
 * against the components' {@code sw-} classes and attributes. A theme changes colours and type; the skin keeps the
 * shapes, so every theme works with every skin. Light and dark are the {@link Mode}, not a theme: a theme sets its
 * dark values in a {@code .dark} block.
 * <pre>{@code
 * public static final Theme FERN = new Theme("fern", "Fern", new CssResourceReference(App.class, "themes/fern.css"));
 *
 * Shadwick.install(this).setDefaultTheme(FERN);
 * }</pre>
 * Any {@link ResourceReference} works: a CSS file next to a class, as above, or a {@code UrlResourceReference} to a
 * file the application serves itself.
 *
 * @param name the theme's name, which a {@link ThemeStore} keeps: lowercase letters, digits and dashes
 * @param label a human-readable name, for a theme switcher
 * @param stylesheet the theme's stylesheet
 */
public record Theme(String name, String label, ResourceReference stylesheet) implements Serializable {

    private static final Pattern NAME = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    public Theme {
        Objects.requireNonNull(name, "name");
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("A theme name is lowercase letters, digits and dashes, not \"" + name + "\"");
        }
        Objects.requireNonNull(label, "label");
        if (label.isBlank()) {
            throw new IllegalArgumentException("Give the theme \"" + name + "\" a label");
        }
        Objects.requireNonNull(stylesheet, "stylesheet");
    }

    /** The current user's theme, or {@code null} for none: {@link ShadwickSettings#getCurrentTheme()}. */
    public static Theme current() {
        return ShadwickSettings.get().getCurrentTheme();
    }
}

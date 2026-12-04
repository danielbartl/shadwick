package dev.jbaby.shadwick;

import java.io.Serializable;

/**
 * Keeps the current user's theme, by its {@link Theme#name() name}: in the session, a cookie or the user's profile.
 * Asked once per request. Switch a user's theme with {@link ShadwickSettings#setCurrentTheme(Theme)}, which saves it
 * here.
 *
 * @see ShadwickSettings#setThemeStore(ThemeStore)
 */
public interface ThemeStore extends Serializable {

    /** The name of the current user's theme, or {@code null} for the default ({@link ShadwickSettings#getDefaultTheme()}). */
    String load();

    /** Stores the current user's theme name; {@code null} goes back to the default. */
    void save(String name);
}

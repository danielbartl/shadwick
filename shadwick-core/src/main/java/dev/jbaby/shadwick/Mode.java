package dev.jbaby.shadwick;

import java.util.Locale;

/** Browser color-mode preference; SYSTEM follows prefers-color-scheme. Independent of the skin, the theme and the color tokens. */
public enum Mode {
    LIGHT, DARK, SYSTEM;
    public String id() { return name().toLowerCase(Locale.ROOT); }
}

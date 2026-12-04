package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.ShadwickSettings;
import dev.jbaby.shadwick.Mode;
import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Applies a browser-owned color preference. Put on html to apply storage/system preference before first paint.
 * A separate preview container can own an independent preference and opt out of storage.
 * Configuration is a fallback, not the browser's current choice; no session or server callback is needed.
 */
public class ModeBehavior extends Behavior {
    private Mode defaultMode;
    private String storageKey;
    private boolean rememberChoice = true;

    public ModeBehavior setDefaultMode(Mode mode) { defaultMode = Objects.requireNonNull(mode); return this; }
    public ModeBehavior setStorageKey(String key) { storageKey = validateStorageKey(key); return this; }
    public ModeBehavior setRememberChoice(boolean remember) { rememberChoice = remember; return this; }

    public static String validateStorageKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9_.:-]{1,128}")) {
            throw new IllegalArgumentException("Use a storage key of 1–128 letters, numbers, _, ., : or -");
        }
        return key;
    }

    @Override public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        ShadwickSettings settings = ShadwickSettings.get();
        Mode mode = defaultMode != null ? defaultMode : settings.getDefaultMode();
        tag.put("data-sw-mode-root", "");
        tag.put("data-sw-mode-default", mode.id());
        tag.put("data-sw-mode-storage-key", storageKey != null ? storageKey : settings.getModeStorageKey());
        tag.put("data-sw-mode-remember", String.valueOf(rememberChoice));
        String classes = Objects.toString(tag.getAttribute("class"), "");
        String rest = Arrays.stream(classes.split("\\s+")).filter(value -> !value.isBlank() && !value.equals("dark"))
                .collect(Collectors.joining(" "));
        if (mode == Mode.DARK) rest = (rest + " dark").trim();
        if (rest.isEmpty()) tag.remove("class"); else tag.put("class", rest);
    }

    @Override public void renderHead(Component component, IHeaderResponse response) {
        Shadwick.renderModeScript(response);
        Shadwick.renderResources(response);
    }
}

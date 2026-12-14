package dev.jbaby.shadwick;

import org.apache.wicket.Application;
import org.apache.wicket.MetaDataKey;

import java.io.Serializable;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Application-wide Shadwick settings, returned by {@link Shadwick#install}:
 *
 * <pre>
 * Shadwick.install(this)
 *         .setSkin(Skin.LYRA);
 * </pre>
 */
public class ShadwickSettings implements Serializable {

    private static final MetaDataKey<ShadwickSettings> KEY = new MetaDataKey<>() {};

    private Skin skin = Skin.VEGA;
    private Mode defaultMode = Mode.SYSTEM;
    private String modeStorageKey = "shadwick-mode";
    private Bundle bundle = Bundle.STANDALONE;
    private SkinStore skinStore;
    private boolean addResources = true;
    private boolean errorPages = true;
    private volatile Class<?> texts;
    private AccessibilityChecks accessibilityChecks;
    private dev.jbaby.shadwick.behaviors.ToastBehavior.Position toastPosition =
            dev.jbaby.shadwick.behaviors.ToastBehavior.Position.BOTTOM_END;
    private int visibleToasts = dev.jbaby.shadwick.behaviors.ToastBehavior.DEFAULT_VISIBLE_TOASTS;
    private java.time.Duration toastDuration = dev.jbaby.shadwick.behaviors.ToastBehavior.DEFAULT_DURATION;
    private boolean toastRichColors;
    private Theme defaultTheme;
    // Replaced as a whole, so renders read it without a lock
    private volatile List<Theme> themes = List.of();
    private ThemeStore themeStore;
    // Replaced as a whole on registration, so renders read it without a lock
    private volatile Map<String, String> icons = Map.of();

    /** The settings of the current application. */
    public static ShadwickSettings get() {
        return get(Application.get());
    }

    public static ShadwickSettings get(Application application) {
        // Read on every render, so without a lock once they exist (Shadwick.install creates them)
        ShadwickSettings settings = application.getMetaData(KEY);
        return settings != null ? settings : create(application);
    }

    private static synchronized ShadwickSettings create(Application application) {
        ShadwickSettings settings = application.getMetaData(KEY);
        if (settings == null) {
            settings = new ShadwickSettings();
            settings.accessibilityChecks = application.usesDevelopmentConfig() ? AccessibilityChecks.FAIL : AccessibilityChecks.WARN;
            settings.texts = application.getClass();
            application.setMetaData(KEY, settings);
        }
        return settings;
    }

    /** Fallback color preference before a visitor chooses; SYSTEM by default. */
    public Mode getDefaultMode() { return defaultMode; }
    public ShadwickSettings setDefaultMode(Mode mode) { defaultMode = Objects.requireNonNull(mode); return this; }
    public String getModeStorageKey() { return modeStorageKey; }
    public ShadwickSettings setModeStorageKey(String key) {
        modeStorageKey = dev.jbaby.shadwick.behaviors.ModeBehavior.validateStorageKey(key); return this;
    }

    /** Where toasts appear; BOTTOM_END by default. Start and end follow the text direction. */
    public dev.jbaby.shadwick.behaviors.ToastBehavior.Position getToastPosition() { return toastPosition; }
    public ShadwickSettings setToastPosition(dev.jbaby.shadwick.behaviors.ToastBehavior.Position position) {
        toastPosition = Objects.requireNonNull(position); return this;
    }

    /**
     * How many toasts show at once, from 1 to 10; 3 by default. The newest is in front and the others stack behind
     * it, spreading out on hover or keyboard focus; older ones wait, with their time stopped, until a newer one closes.
     */
    public int getVisibleToasts() { return visibleToasts; }
    public ShadwickSettings setVisibleToasts(int count) {
        if (count < 1 || count > dev.jbaby.shadwick.behaviors.ToastBehavior.MAX_VISIBLE_TOASTS) {
            throw new IllegalArgumentException("The number of visible toasts must be between 1 and "
                    + dev.jbaby.shadwick.behaviors.ToastBehavior.MAX_VISIBLE_TOASTS + ", not " + count);
        }
        visibleToasts = count; return this;
    }

    /**
     * How long a toast shows when it doesn't set its own duration; 5 seconds by default. {@code Duration.ZERO} keeps
     * toasts until they are dismissed. Toasts for Wicket feedback messages always stay until dismissed.
     */
    public java.time.Duration getToastDuration() { return toastDuration; }
    public ShadwickSettings setToastDuration(java.time.Duration duration) {
        toastDuration = dev.jbaby.shadwick.behaviors.ToastBehavior.validateDuration(duration); return this;
    }

    /**
     * Whether a success, info, warning or error toast takes its status colour as a whole (background, border, text and
     * close button), as Sonner's {@code richColors}; off by default, when only the toast's icon is coloured. Applies to
     * every toast, feedback toasts included. The colours come from the {@code --success}, {@code --info},
     * {@code --warning} and {@code --destructive} tokens.
     */
    public boolean isToastRichColors() { return toastRichColors; }
    public ShadwickSettings setToastRichColors(boolean richColors) { toastRichColors = richColors; return this; }

    /** The app-wide skin; VEGA by default. */
    public Skin getSkin() {
        return skin;
    }

    public Bundle getBundle() {
        return bundle;
    }

    /** Use EMBEDDED when the application supplies its own reset and page styles. Configure at install time. */
    public ShadwickSettings setBundle(Bundle bundle) {
        this.bundle = Objects.requireNonNull(bundle);
        return this;
    }

    /** The skin every page is rendered with, unless the {@link #setSkinStore skin store} has another one. */
    public ShadwickSettings setSkin(Skin skin) {
        this.skin = Objects.requireNonNull(skin);
        return this;
    }

    /** The skin of the current user: the {@link #getSkinStore() store}'s, or else the app-wide one. */
    public Skin getCurrentSkin() {
        Skin stored = skinStore != null ? skinStore.load() : null;
        return stored != null ? stored : skin;
    }

    /**
     * Switches the current user to another skin, kept by the {@link #setSkinStore skin store}; {@code null} goes back
     * to the app-wide one. A page shows it once it renders as a whole again: an Ajax update keeps the skin the page was
     * rendered with, so a page never mixes two.
     *
     * @throws IllegalStateException if there is no skin store
     */
    public ShadwickSettings setCurrentSkin(Skin skin) {
        if (skinStore == null) {
            throw new IllegalStateException("Switching a user's skin needs a SkinStore to keep it: "
                    + "Shadwick.install(this).setSkinStore(...), e.g. one that keeps it in the session.");
        }
        skinStore.save(skin);
        Shadwick.lookChanged();
        return this;
    }

    /** The store of a skin other than the app-wide one, or {@code null} if there is none (the default). */
    public SkinStore getSkinStore() {
        return skinStore;
    }

    /**
     * Where a skin other than the app-wide one is kept, e.g. in the session for a showcase that switches skins;
     * {@code null} for none, so every page has the app-wide skin.
     */
    public ShadwickSettings setSkinStore(SkinStore skinStore) {
        this.skinStore = skinStore;
        return this;
    }

    /** The theme for users who haven't chosen one, or {@code null} (the default) for Shadwick's own tokens. */
    public Theme getDefaultTheme() {
        return defaultTheme;
    }

    /**
     * The theme every page is rendered with, unless the {@link #setThemeStore theme store} has another one; {@code null}
     * for none. Its stylesheet comes right after the skin's, on every page.
     */
    public ShadwickSettings setDefaultTheme(Theme theme) {
        this.defaultTheme = theme;
        return this;
    }

    /** The themes users can choose from, besides the default one. */
    public List<Theme> getThemes() {
        return themes;
    }

    /**
     * Makes a theme selectable, for {@link #setCurrentTheme(Theme)}.
     *
     * @throws IllegalArgumentException if another theme has the same name
     */
    public ShadwickSettings addTheme(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        List<Theme> added = new ArrayList<>(themes);
        if (!added.contains(theme)) {
            added.add(theme);
        }
        return setThemes(added);
    }

    /**
     * Replaces the selectable themes.
     *
     * @throws IllegalArgumentException if two themes have the same name
     */
    public ShadwickSettings setThemes(List<Theme> themes) {
        List<Theme> copy = List.copyOf(themes);
        Set<String> names = new HashSet<>();
        for (Theme theme : copy) {
            if (!names.add(theme.name())) {
                throw new IllegalArgumentException("Two themes are named \"" + theme.name() + "\"");
            }
        }
        this.themes = copy;
        return this;
    }

    /** The selectable theme, or the default one, with the given name; {@code null} if there is none. */
    public Theme findTheme(String name) {
        for (Theme theme : themes) {
            if (theme.name().equals(name)) {
                return theme;
            }
        }
        return defaultTheme != null && defaultTheme.name().equals(name) ? defaultTheme : null;
    }

    /**
     * The theme of the current user: the {@link #getThemeStore() store}'s, or else the default one. A stored name no
     * theme has any more (a theme the application dropped) falls back to the default.
     */
    public Theme getCurrentTheme() {
        String stored = themeStore != null ? themeStore.load() : null;
        Theme theme = stored != null ? findTheme(stored) : null;
        return theme != null ? theme : defaultTheme;
    }

    /**
     * Switches the current user to another theme, kept by the {@link #setThemeStore theme store}; {@code null} goes back
     * to the default. As with skins, a page shows it once it renders as a whole again, so an Ajax update never mixes
     * two themes.
     *
     * @throws IllegalStateException if there is no theme store
     * @throws IllegalArgumentException if the theme is neither selectable ({@link #addTheme}) nor the default
     */
    public ShadwickSettings setCurrentTheme(Theme theme) {
        if (themeStore == null) {
            throw new IllegalStateException("Switching a user's theme needs a ThemeStore to keep it: "
                    + "Shadwick.install(this).setThemeStore(...), e.g. one that keeps it in the session.");
        }
        if (theme != null && !theme.equals(findTheme(theme.name()))) {
            throw new IllegalArgumentException("The theme \"" + theme.name()
                    + "\" isn't selectable: add it with Shadwick.install(this).addTheme(...)");
        }
        themeStore.save(theme != null ? theme.name() : null);
        Shadwick.lookChanged();
        return this;
    }

    /** The store of the users' themes, or {@code null} if there is none (the default). */
    public ThemeStore getThemeStore() {
        return themeStore;
    }

    /** Where each user's theme is kept; {@code null} for none, so every page has the default theme. */
    public ShadwickSettings setThemeStore(ThemeStore themeStore) {
        this.themeStore = themeStore;
        return this;
    }

    public boolean isAddResources() {
        return addResources;
    }

    /**
     * Whether Shadwick's stylesheet is added to every page (the default). Turned off, only the pages with a Shadwick
     * component or behavior get it, as each adds it itself; {@link Shadwick#renderResources} adds it to others.
     */
    public ShadwickSettings setAddResources(boolean addResources) {
        this.addResources = addResources;
        return this;
    }

    public boolean isErrorPages() {
        return errorPages;
    }

    /**
     * Whether Shadwick's error pages replace Wicket's own (the default): {@code SwAccessDeniedPage},
     * {@code SwPageExpiredPage} and {@code SwInternalErrorPage}, in the current skin, theme and mode and in Shadwick's
     * languages. Only pages still set to Wicket's defaults when {@code Application.init()} ends are replaced, so error
     * pages the application sets itself stay. {@code false} keeps Wicket's.
     */
    public ShadwickSettings setErrorPages(boolean errorPages) {
        this.errorPages = errorPages;
        return this;
    }

    /** The class whose properties word Shadwick's texts for this application, or {@code null} for none. */
    public Class<?> getTexts() {
        return texts;
    }

    /**
     * The class whose properties word Shadwick's texts, such as {@code SwErrorPage.notFound.title} or
     * {@code SwLoginForm.failed}, for the whole application: the application class by default, so
     * {@code MyApplication.properties} (and {@code MyApplication_de.utf8.properties} and so on) can word them. A page's
     * own properties still come first, Shadwick's last; Wicket's order stays as it is for every other key. A text worded
     * in the base file applies in every language that its class has no file of its own for. {@code null} leaves
     * Shadwick's texts to Wicket's usual lookup, where a component's own properties come before the application's.
     */
    public ShadwickSettings setTexts(Class<?> texts) {
        this.texts = texts;
        return this;
    }

    public AccessibilityChecks getAccessibilityChecks() {
        return accessibilityChecks;
    }

    /**
     * What happens with an accessibility mistake Shadwick can detect, for now a button without an accessible name:
     * {@code FAIL} in Wicket's development mode, so that tests and local runs catch it, {@code WARN} in deployment.
     */
    public ShadwickSettings setAccessibilityChecks(AccessibilityChecks accessibilityChecks) {
        this.accessibilityChecks = Objects.requireNonNull(accessibilityChecks);
        return this;
    }

    /**
     * This application's own icons, by name: the ones given to {@link #registerIcon} and {@link #registerIcons}.
     * {@code SwIcon} looks here first, then at the bundled ones.
     */
    public Map<String, String> getIcons() {
        return icons;
    }

    /**
     * Adds an icon to this application, or replaces one, also a bundled one: {@code shapes} is the SVG content of a
     * 24×24 icon drawn with strokes, e.g. {@code <path d="M5 12h14"/>}. The shapes are written into the page as they
     * are, so only register shapes you trust. Names use letters, digits, '.', '_' and '-'.
     */
    public ShadwickSettings registerIcon(String name, String shapes) {
        IconFile.check(name, shapes);
        Map<String, String> icon = new LinkedHashMap<>();
        icon.put(name, shapes.strip());
        return addIcons(icon);
    }

    /**
     * Adds the icons in a UTF-8 file of {@code name=<shapes>} lines to this application, replacing icons of the
     * same name; blank lines and lines starting with {@code #} are ignored. A malformed line or a name listed twice
     * fails with the file and line, and then no icon from the file is added. For example
     * {@code registerIcons(getClass().getResource("icons.properties"))} in {@code Application.init()}.
     * As with {@link #registerIcon}, the shapes are written into the page as they are.
     */
    public ShadwickSettings registerIcons(URL url) {
        return addIcons(IconFile.read(url));
    }

    private synchronized ShadwickSettings addIcons(Map<String, String> added) {
        Map<String, String> merged = new LinkedHashMap<>(icons);
        merged.putAll(added);
        icons = Map.copyOf(merged);
        return this;
    }
}

package dev.jbaby.shadwick;

import org.apache.wicket.Application;
import org.apache.wicket.Component;
import org.apache.wicket.resource.loader.ClassStringResourceLoader;
import org.apache.wicket.resource.loader.ComponentStringResourceLoader;
import org.apache.wicket.resource.loader.IStringResourceLoader;

import java.net.URL;
import java.security.CodeSource;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Lets an application word Shadwick's texts in its own properties ({@link ShadwickSettings#setTexts}). Wicket reads a
 * component's own properties before the application's, so without this loader Shadwick's wording always wins.
 * {@link Shadwick#install} puts it first. It answers only Shadwick's keys, in this order: the properties of the
 * application's classes on the component's path (a page, a panel), as Wicket does, then the texts class's. Everything
 * else, and Shadwick's own wording, is left to Wicket's loaders.
 */
final class ApplicationTexts implements IStringResourceLoader {

    /** The first part of every key in Shadwick's properties; {@code ApplicationTextsTest} keeps it complete. */
    static final Set<String> PREFIXES = Set.of(
            "AjaxBusyBehavior", "BreadcrumbBehavior", "FeedbackToastsBehavior", "Html5Converters", "SidebarBehavior",
            "SidebarTriggerBehavior", "ToastBehavior",
            "SwAppLayout", "SwBreadcrumb", "SwCalendar", "SwCalendarHeatmap", "SwChart", "SwCodeBlock", "SwCombobox",
            "SwCrud", "SwDataTable", "SwDatePicker", "SwDialog", "SwDonutChart", "SwEditableColumn", "SwErrorPage",
            "SwFileDropzone", "SwFileUpload", "SwFilter", "SwFormErrors", "SwHeatmapChart", "SwLazyLoadPanel",
            "SwLinkFilter", "SwLoadMoreList", "SwLoginForm", "SwMasterDetail", "SwMessageInput", "SwMessageList",
            "SwModeToggle", "SwMonthView", "SwPagination", "SwPaginationSize", "SwPaginationSummary",
            "SwPagingNavigator", "SwRadarChart", "SwRadialChart", "SwRangeField", "SwRating", "SwRatingField",
            "SwScatterChart", "SwSelect", "SwSidebar", "SwSkipLink", "SwSpinner", "SwSplitButton", "SwSteps",
            "SwTagInput", "SwUserMenu", "SwWizard");

    static final ApplicationTexts INSTANCE = new ApplicationTexts();

    // Shadwick's classes: in its package and from its jar. The package alone would take in the examples app; the jar
    // alone, every class of an application shaded into one jar with Shadwick.
    private static final ClassValue<Boolean> LIBRARY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            if (!type.getName().startsWith("dev.jbaby.shadwick.")) return false;
            URL library = location(Shadwick.class);
            return library == null || library.equals(location(type));
        }
    };

    private final OnThePath onThePath = new OnThePath();

    private ApplicationTexts() {
    }

    static boolean isShadwicksKey(String key) {
        int dot = key.indexOf('.');
        return dot > 0 && PREFIXES.contains(key.substring(0, dot));
    }

    @Override
    public String loadStringResource(Class<?> clazz, String key, Locale locale, String style, String variation) {
        Class<?> texts = texts();
        if (texts == null || !isShadwicksKey(key)) return null;
        return new ClassStringResourceLoader(texts).loadStringResource(clazz, key, locale, style, variation);
    }

    @Override
    public String loadStringResource(Component component, String key, Locale locale, String style, String variation) {
        Class<?> texts = texts();
        if (texts == null || !isShadwicksKey(key)) return null;
        String own = onThePath.loadStringResource(component, key, locale, style, variation);
        return own != null ? own : new ClassStringResourceLoader(texts).loadStringResource(component, key, locale, style, variation);
    }

    private static Class<?> texts() {
        return Application.exists() ? ShadwickSettings.get(Application.get()).getTexts() : null;
    }

    private static URL location(Class<?> type) {
        CodeSource source = type.getProtectionDomain().getCodeSource();
        return source != null ? source.getLocation() : null;
    }

    private static boolean isLibrary(Class<?> type) {
        return type != null && LIBRARY.get(type);
    }

    /**
     * Wicket's lookup along the component's path, from the page down, skipping Shadwick's own classes, so that a page's
     * wording keeps coming before the application's.
     */
    private static final class OnThePath extends ComponentStringResourceLoader {
        @Override
        public String loadStringResource(Class<?> clazz, String key, Locale locale, String style, String variation) {
            return isLibrary(clazz) ? null : super.loadStringResource(clazz, key, locale, style, variation);
        }

        @Override
        protected boolean isStopResourceSearch(Class<?> clazz) {
            return super.isStopResourceSearch(clazz) || isLibrary(Objects.requireNonNull(clazz).getSuperclass());
        }
    }
}

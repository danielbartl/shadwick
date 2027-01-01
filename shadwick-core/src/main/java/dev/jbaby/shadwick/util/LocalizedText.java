package dev.jbaby.shadwick.util;

import org.apache.wicket.Component;
import org.apache.wicket.model.IComponentAssignedModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.resource.loader.ComponentStringResourceLoader;

/** Resource lookup for parts and behaviors that do not inherit their owning component's bundle. */
public final class LocalizedText {
    private LocalizedText() {}

    /**
     * A model's text, read for the component that shows it, which a {@code ResourceModel} needs to find the text in
     * the properties of the component's page; {@code null} for no model. The model's owner still detaches it.
     */
    public static String get(Component component, IModel<String> text) {
        if (text instanceof IComponentAssignedModel<String> unassigned) return unassigned.wrapOnAssignment(component).getObject();
        return text == null ? null : text.getObject();
    }

    /** Normal Wicket resource lookup wins; the library scope supplies the locale-aware fallback. */
    public static String get(Component component, Class<?> scope, String key, String defaultValue) {
        String fallback = new ComponentStringResourceLoader().loadStringResource(scope, key,
                component.getLocale(), component.getStyle(), component.getVariation());
        return component.getString(key, null, fallback == null ? defaultValue : fallback);
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.AjaxBusyBehavior;
import dev.jbaby.shadwick.util.LocalizedText;
import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.string.Strings;

import java.io.Serializable;

/**
 * A button's render-time loading state ({@code setLoading}), shared by {@link SwButton} and {@link SwSubmitButton}:
 * busy attributes on the tag and, inside a button or link, the same spinner and text the Ajax busy runtime inserts.
 */
final class ButtonLoading implements Serializable {

    private IModel<Boolean> model;

    // Read live, not once per request: a click often changes it after Wicket has asked isEnabled(), and the button
    // must then render the new state
    void set(IModel<Boolean> model) {
        this.model = model;
    }

    boolean isLoading() {
        return model != null && Boolean.TRUE.equals(model.getObject());
    }

    void onComponentTag(ComponentTag tag) {
        if (!isLoading()) {
            return;
        }
        tag.put("aria-busy", "true");
        tag.put("data-sw-busy", "true");
        // A disabled link loses its href; tell assistive technology it can't be used
        if ("a".equalsIgnoreCase(tag.getName())) {
            tag.put("aria-disabled", "true");
        }
    }

    /** The spinner and visually hidden text for the start of the body, or an empty string when not loading. */
    String indicator(Component component, ComponentTag tag) {
        if (!isLoading() || "input".equalsIgnoreCase(tag.getName())) {
            return "";
        }
        String text = LocalizedText.get(component, AjaxBusyBehavior.class, "AjaxBusyBehavior.loading", "Loading");
        return "<span class=\"sw-busy-indicator\"><span class=\"sw-busy-spinner\" aria-hidden=\"true\"></span>"
                + "<span class=\"sw-busy-label\">" + Strings.escapeMarkup(text) + "</span></span>";
    }

    void detach() {
        if (model != null) {
            model.detach();
        }
    }
}

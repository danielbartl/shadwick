package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;

/**
 * For an Ajax submit button: ignores further clicks, and Enter, while its request is running, so a double click saves
 * once. When the response leads to another page, it ignores them until the browser has left this one. Nothing shows;
 * {@link AjaxBusyBehavior} does the same with a spinner. {@code SwSubmitButton} and the confirm button of a
 * {@code SwDialog} have this behavior already; add it to an {@code AjaxButton} of your own. Requires Shadwick.install.
 */
public class IgnoreRepeatedClicksBehavior extends Behavior {

    @Override
    public void renderHead(Component component, IHeaderResponse response) {
        super.renderHead(component, response);
        Shadwick.renderResources(response);
        response.render(JavaScriptHeaderItem.forReference(AjaxBusyBehavior.BUSY_JS));
    }
}

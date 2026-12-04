package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Mode;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.ModeBehavior;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwModeToggle;

import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.JavaScriptResourceReference;

/**
 * The document preference, independent of the showcase's other pages' reference light/dark
 * controls.
 */
public class ModePage extends BasePage {

    private final String storageKey;

    public ModePage(PageParameters parameters) {
        super(parameters);
        storageKey = "shadwick-example-mode";
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        PageParameters parameters = getPageParameters();
        addModeControls();
        add(
                new BookmarkablePageLink<Void>(
                        "next",
                        ModePage.class,
                        new PageParameters(parameters)
                                .set(
                                        "view",
                                        parameters.get("view").toString("first").equals("first")
                                                ? "second"
                                                : "first")));
        add(new Label("view", parameters.get("view").toString("first")));
    }

    private void addModeControls() {
        SwModeToggle primary = new SwModeToggle("primary").setLabel("Choose appearance");
        primary.setMarkupId("mode-primary");
        SwModeToggle secondary =
                new SwModeToggle("secondary")
                        .setLabel("Footer appearance")
                        .setVariant(ButtonBehavior.Variant.GHOST)
                        .setSize(ButtonBehavior.Size.ICON_SMALL);
        secondary.setMarkupId("mode-secondary");
        SwModeToggle button =
                new SwModeToggle("button").setPresentation(SwModeToggle.Presentation.BUTTON);
        button.setMarkupId("mode-button");
        add(primary, secondary, button);
        add(
                SwButton.onClick(
                                "refresh",
                                "Refresh mode controls",
                                target -> target.add(primary, secondary, button))
                        .setVariant(ButtonBehavior.Variant.OUTLINE));
    }

    @Override
    protected ModeBehavior newModeBehavior(PageParameters parameters) {
        ModeBehavior behavior = new ModeBehavior().setStorageKey(storageKey);
        String mode = parameters.get("mode").toString("");
        if (mode.equals("dark")) behavior.setDefaultMode(Mode.DARK);
        else if (mode.equals("light")) behavior.setDefaultMode(Mode.LIGHT);
        return behavior;
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(
                JavaScriptHeaderItem.forReference(
                        new JavaScriptResourceReference(ModePage.class, "mode-demo.js")));
    }

    @Override
    protected String getTitle() {
        return "Light & dark mode";
    }
}

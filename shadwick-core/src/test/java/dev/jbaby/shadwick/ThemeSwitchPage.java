package dev.jbaby.shadwick;

import dev.jbaby.shadwick.components.SwButton;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.request.resource.CssResourceReference;

/** A page whose button switches the user to the ocean theme over Ajax and re-renders itself. */
public class ThemeSwitchPage extends WebPage {

    static final Theme FERN = new Theme("fern", "Fern", new CssResourceReference(ThemeSwitchPage.class, "themes/fern.css"));
    static final Theme OCEAN = new Theme("ocean", "Ocean", new CssResourceReference(ThemeSwitchPage.class, "themes/ocean.css"));

    public ThemeSwitchPage() {
        SwButton button = SwButton.onClick("switch", "Ocean", target -> {
            ShadwickSettings.get().setCurrentTheme(OCEAN);
            target.add(target.getPage().get("switch"));
        });
        button.setOutputMarkupId(true);
        add(button);
    }
}

package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.Theme;
import dev.jbaby.shadwick.behaviors.AlertBehavior;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.components.SwAlert;
import dev.jbaby.shadwick.components.SwProgress;
import dev.jbaby.shadwick.components.SwSubmitButton;
import dev.jbaby.shadwick.components.form.SwCheckBox;
import dev.jbaby.shadwick.components.form.SwSwitch;
import dev.jbaby.shadwick.components.form.SwTextField;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import java.util.Map;

/**
 * The example themes ({@link ExampleThemes}) and a sampler of components to see them on. Picking a theme here or in the
 * header keeps it for the visit, on every page, in every skin and mode.
 */
public class ThemesPage extends BasePage {

    private static final Map<String, String> STEPS = Map.of(
            "harbor", "Tokens only",
            "paper", "Tokens made for a skin",
            "console", "Tokens and rules of its own");
    private static final Map<String, String> DESCRIPTIONS = Map.of(
            "harbor", "Navy and slate colours with rounder corners. It sets shadcn's tokens and nothing else, so every skin"
                    + " keeps its shapes.",
            "paper", "Warm paper, ink-brown text and a serif font from your system. Made for the sera skin's square,"
                    + " spacious shapes, and still fine with any other.",
            "console", "A monospace font and a green accent, plus a few rules against the styling hooks: capital labels,"
                    + " square badges, heavier card frames and a bar on every alert.");

    private Label receipt;

    public ThemesPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addThemeChoices();
        addAlerts();
        addForm();
    }

    private void addThemeChoices() {
        add(new ListView<>("themes", ExampleThemes.ALL) {
            @Override
            protected void populateItem(ListItem<Theme> item) {
                Theme theme = item.getModelObject();
                item.add(new Label("label", theme.label()));
                item.add(new Label("step", STEPS.get(theme.name())));
                item.add(new Label("description", DESCRIPTIONS.get(theme.name())));
                item.add(themeLink("use", theme.name(), theme.equals(Theme.current()))
                        .setBody(Model.of(theme.equals(Theme.current()) ? "In use" : "Use " + theme.label())));
                item.add(themeLink("withSera", theme.name(), false).setVisible(theme.equals(ExampleThemes.PAPER)));
            }
        });
        add(themeLink("useDefault", "default", Theme.current() == null));
    }

    /** A link to this page with another theme (and, for the "with sera" link, the sera skin). */
    private BookmarkablePageLink<Void> themeLink(String id, String theme, boolean current) {
        PageParameters parameters = new PageParameters(getPageParameters()).set("theme", theme);
        if (id.equals("withSera")) {
            parameters.set("skin", "sera");
        }
        BookmarkablePageLink<Void> link = new BookmarkablePageLink<>(id, ThemesPage.class, parameters);
        link.add(Sw.Behaviors.button(current ? ButtonBehavior.Variant.SECONDARY : ButtonBehavior.Variant.OUTLINE)
                .setSize(ButtonBehavior.Size.SMALL));
        if (current) {
            link.add(AttributeModifier.replace("aria-current", "true"));
        }
        return link;
    }

    private void addAlerts() {
        add(new SwAlert("note", "Deployments pause during the weekly maintenance window."));
        add(new SwAlert("success", "Your release notes were published.", AlertBehavior.Variant.SUCCESS));
        add(new SwAlert("warning", "Two reviewers haven't signed off yet.", AlertBehavior.Variant.WARNING));
        add(new SwAlert("destructive", "The last build failed on the payment tests.", AlertBehavior.Variant.DESTRUCTIVE));
    }

    private void addForm() {
        Form<Void> form = new Form<>("form");
        IModel<String> name = Model.of("Spring release");
        form.add(new SwTextField<>("name", "Release name", name).setRequired(true));
        form.add(new SwCheckBox("notify", "Notify the team", Model.of(true)));
        form.add(new SwSwitch("publish", "Publish the changelog", Model.of(false)));
        form.add(new SwProgress("progress", 64).setLabel("Release progress"));
        form.add(SwSubmitButton.onSubmit("save", "Save release", target -> saved(target, name.getObject())));
        receipt = new Label("receipt", Model.of(""));
        form.add(receipt.add(Sw.Behaviors.muted()).setOutputMarkupId(true));
        add(form);
    }

    private void saved(AjaxRequestTarget target, String name) {
        receipt.setDefaultModelObject("Saved " + name + ".");
        target.add(receipt);
    }

    @Override
    protected String getTitle() {
        return "Themes";
    }
}

package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.StackBehavior;
import dev.jbaby.shadwick.components.SwButton;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/** Layout helpers in templates (the HTML) and the same behaviors added from Java (the last section). */
public class LayoutHelpersPage extends BasePage {

    private Label receipt;

    public LayoutHelpersPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addSummary();
        addReceipt();
        addActions();
    }

    private void addSummary() {
        WebMarkupContainer summary = new WebMarkupContainer("summary");
        summary.add(Sw.Behaviors.vstack().setGap(StackBehavior.Gap.SMALL));
        summary.add(new Label("total", "€ 12,480.00").add(Sw.Behaviors.numeric()));
        summary.add(new Label("note", "Billed this month across 128 tickets.").add(Sw.Behaviors.muted()));
        add(summary);
    }

    private void addReceipt() {
        receipt = new Label("receipt", Model.of(""));
        add(receipt.add(Sw.Behaviors.muted()).setOutputMarkupId(true));
    }

    private void addActions() {
        WebMarkupContainer actions = new WebMarkupContainer("actions");
        actions.add(Sw.Behaviors.hstack().setGap(StackBehavior.Gap.SMALL).setJustify(StackBehavior.Justify.END));
        actions.add(action("refresh", "Refresh", "Refreshed the summary."));
        actions.add(action("archive", "Archive month", "Archived this month's tickets.").setVariant(ButtonBehavior.Variant.OUTLINE));
        add(actions);
    }

    private SwButton action(String id, String label, String message) {
        return SwButton.onClick(id, label, target -> showReceipt(target, message));
    }

    private void showReceipt(AjaxRequestTarget target, String message) {
        receipt.setDefaultModelObject(message);
        target.add(receipt);
    }

    @Override
    protected String getTitle() {
        return "Layout helpers";
    }
}

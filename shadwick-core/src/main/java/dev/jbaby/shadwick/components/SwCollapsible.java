package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.ComponentIds;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.CollapsibleBehavior;
import dev.jbaby.shadwick.behaviors.DisclosureTriggerBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import org.apache.wicket.Component;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.Objects;

/**
 * A native details/summary disclosure with escaped label and an arbitrary content slot. Bind to {@code <details>}.
 * <p>
 * {@link #setVariant(CollapsibleBehavior.Variant) setVariant(PANEL)} draws shadcn's basic collapsible: the trigger a
 * full-width ghost button with its chevron at the end, and the open collapsible a muted panel.
 * {@link #setTriggerVariant} and {@link #setTriggerSize} draw the trigger as a button of any variant and size.
 */
public class SwCollapsible extends Panel {
    public static final String CONTENT_ID = "content";
    private final CollapsibleBehavior appearance = new CollapsibleBehavior();
    private final WebMarkupContainer trigger = new WebMarkupContainer("trigger");
    private final WebMarkupContainer body;
    private final Label label;
    private final ButtonBehavior button = new TriggerButton();
    private ButtonBehavior.Variant triggerVariant;
    private ButtonBehavior.Size triggerSize;

    public SwCollapsible(String id, String label) { this(id, Model.of(label)); }
    public SwCollapsible(String id, IModel<String> label) {
        super(id); add(appearance); setOutputMarkupId(true);
        this.label = new Label("label", OncePerRequestModel.of(wrap(Objects.requireNonNull(label))));
        trigger.add(new DisclosureTriggerBehavior(DisclosureTriggerBehavior.Kind.COLLAPSIBLE), button);
        trigger.add(this.label, new SwIcon("icon", "chevron-down")); add(trigger);
        body = new WebMarkupContainer("body") {
            @Override protected void onConfigure() {
                super.onConfigure(); setVisible(SwCollapsible.this.isEnabledInHierarchy() || appearance.isOpen());
            }
        };
        body.add(new StyledBehavior("sw-collapsible-content"));
        body.add(new WebMarkupContainer(CONTENT_ID).setVisible(false)); add(body);
    }
    public SwCollapsible setLabel(String label) { return setLabel(Model.of(label)); }
    public SwCollapsible setLabel(IModel<String> label) { this.label.setDefaultModel(OncePerRequestModel.of(wrap(Objects.requireNonNull(label)))); return this; }
    public SwCollapsible setOpen(boolean open) { appearance.setOpen(open); return this; }
    public boolean isOpen() { return appearance.isOpen(); }
    public SwCollapsible setContent(String content) { return setContent(Model.of(content)); }
    public SwCollapsible setContent(IModel<String> content) { return setContent(new Label(CONTENT_ID, Objects.requireNonNull(content))); }
    public SwCollapsible setContent(Component content) {
        ComponentIds.forSlot(content, CONTENT_ID, "The collapsible's content (SwCollapsible.CONTENT_ID)");
        body.replace(content); return this;
    }
    /** The collapsible's look: {@link CollapsibleBehavior.Variant#PANEL} for shadcn's muted panel. */
    public SwCollapsible setVariant(CollapsibleBehavior.Variant variant) { appearance.setVariant(variant); return this; }
    public CollapsibleBehavior.Variant getVariant() { return appearance.getVariant(); }
    /** Draws the trigger as a button of this variant; a panel's trigger is a ghost button unless set. */
    public SwCollapsible setTriggerVariant(ButtonBehavior.Variant variant) { triggerVariant = Objects.requireNonNull(variant); return this; }
    /** Draws the trigger as a button of this size. */
    public SwCollapsible setTriggerSize(ButtonBehavior.Size size) { triggerSize = Objects.requireNonNull(size); return this; }
    public WebMarkupContainer getTrigger() { return trigger; }
    public Component getContent() { return body.get(CONTENT_ID); }

    private boolean isPanel() { return appearance.getVariant() == CollapsibleBehavior.Variant.PANEL; }

    /** The trigger's button look: only when a trigger variant or size is set, or in a panel. */
    private class TriggerButton extends ButtonBehavior {
        @Override public boolean isEnabled(Component component) {
            return triggerVariant != null || triggerSize != null || isPanel();
        }

        @Override public void onConfigure(Component component) {
            super.onConfigure(component);
            setVariant(triggerVariant != null ? triggerVariant : isPanel() ? Variant.GHOST : Variant.DEFAULT);
            setSize(triggerSize != null ? triggerSize : Size.DEFAULT);
        }
    }
}

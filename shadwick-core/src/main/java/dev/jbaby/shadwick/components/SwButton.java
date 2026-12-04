package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.util.SerializableConsumer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.MarkupStream;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.Objects;

/**
 * A shadcn button that runs {@link #onClick} over Ajax. Attach it to an {@code <a>} or a {@code <button>}; the label
 * becomes the tag's text, so no inner markup is needed: {@code <button wicket:id="save"></button>}. Without a label,
 * the tag's own body is rendered, e.g. for an icon. Like any {@code AjaxLink}, a {@code <button>} is rendered with
 * {@code type="button"}, so it never submits a surrounding form; to submit a form, use {@link SwSubmitButton}.
 */
public abstract class SwButton extends AjaxLink<Void> {

    private final ButtonBehavior buttonBehavior;
    private final ButtonLoading loading = new ButtonLoading();

    /** A button rendering its markup body, e.g. an icon. */
    public SwButton(String id) {
        this(id, (IModel<String>) null);
    }

    public SwButton(String id, String label) {
        this(id, Model.of(label));
    }

    public SwButton(String id, IModel<String> labelModel) {
        super(id);
        setBody(labelModel);
        this.buttonBehavior = new ButtonBehavior();
        add(this.buttonBehavior);
    }

    public SwButton setVariant(ButtonBehavior.Variant variant) {
        buttonBehavior.setVariant(variant);
        return this;
    }

    /** Show busy feedback and ignore repeated activation until this Ajax request finishes. */
    public SwButton setBusyIndicator(boolean enabled) {
        if (enabled && getBehaviors(dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.class).isEmpty())
            add(new dev.jbaby.shadwick.behaviors.AjaxBusyBehavior());
        else if (!enabled) getBehaviors(dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.class).forEach(this::remove);
        return this;
    }

    /**
     * The button's size; {@link ButtonBehavior.Size#ICON} and the other {@code ICON_*} sizes are square, for a single
     * icon. Name an icon button for screen readers with an {@code aria-label}.
     */
    public SwButton setSize(ButtonBehavior.Size size) {
        buttonBehavior.setSize(size);
        return this;
    }

    /**
     * Shows the button as busy while {@code loading} is true, for work the server knows is still running (an export,
     * an import): it is disabled, refuses its action on the server, has {@code aria-busy} and starts with a spinner
     * and the text "Loading" for screen readers. The model is read on every render, so refresh the button (with
     * {@code setOutputMarkupId(true)} and {@code target.add}, a timer or a new page) when the work ends. On an
     * {@code <input>} there is no spinner; use a {@code <button>}.
     */
    public SwButton setLoading(IModel<Boolean> loading) {
        this.loading.set(loading);
        return this;
    }

    /** A fixed loading state; see {@link #setLoading(IModel)}. */
    public SwButton setLoading(boolean loading) {
        return setLoading(Model.of(loading));
    }

    /** Whether the button shows as busy now; see {@link #setLoading(IModel)}. */
    public boolean isLoading() {
        return loading.isLoading();
    }

    /** Not enabled while loading, so it renders disabled and Wicket refuses its callbacks. */
    @Override
    public boolean isEnabled() {
        return super.isEnabled() && !isLoading();
    }

    @Override
    protected void onComponentTag(ComponentTag tag) {
        super.onComponentTag(tag);
        loading.onComponentTag(tag);
    }

    @Override
    public void onComponentTagBody(MarkupStream markupStream, ComponentTag openTag) {
        getResponse().write(loading.indicator(this, openTag));
        super.onComponentTagBody(markupStream, openTag);
    }

    @Override
    protected void onDetach() {
        loading.detach();
        super.onDetach();
    }

    @Override
    public abstract void onClick(AjaxRequestTarget target);

    /**
     * A button running {@code onClick} over Ajax, without a subclass:
     * {@code add(SwButton.onClick("save", "Save", target -> ...))}.
     */
    public static SwButton onClick(String id, String label, SerializableConsumer<AjaxRequestTarget> onClick) {
        return onClick(id, Model.of(label), onClick);
    }

    /** A button running {@code onClick} over Ajax, without a subclass. */
    public static SwButton onClick(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onClick) {
        Objects.requireNonNull(onClick);
        return new SwButton(id, label) {
            @Override
            public void onClick(AjaxRequestTarget target) {
                onClick.accept(target);
            }
        };
    }
}

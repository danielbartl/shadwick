package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.IgnoreRepeatedClicksBehavior;
import dev.jbaby.shadwick.behaviors.NestedFormButtonBehavior;
import dev.jbaby.shadwick.util.SerializableConsumer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.MarkupStream;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.Objects;

/**
 * A shadcn-styled {@link AjaxButton}: submits its form over Ajax, running {@code onSubmit(target)} when the form is
 * valid and {@code onError(target)} when it isn't. Attach it to a {@code <button>} or an
 * {@code <input type="submit">}; the label becomes the button's text (or {@code value}), so
 * {@code <button wicket:id="save"></button>} is enough. Shadwick fields show their own errors, without the handler
 * adding them to the target.
 * <p>
 * While its request is running it ignores further clicks, so a double click saves once; see
 * {@link #setIgnoreRepeatedClicks}.
 * <p>
 * In a form nested in another, it renders as {@code type="button"}, so Enter in a field of the outer form can't click
 * it ({@link NestedFormButtonBehavior}); make it the nested form's default button for Enter in that form's fields.
 */
public class SwSubmitButton extends AjaxButton {

    private final ButtonBehavior buttonBehavior = new ButtonBehavior();
    private final ButtonLoading loading = new ButtonLoading();

    /** A button keeping its markup label. */
    public SwSubmitButton(String id) {
        this(id, (IModel<String>) null);
    }

    public SwSubmitButton(String id, String label) {
        this(id, Model.of(label));
    }

    public SwSubmitButton(String id, IModel<String> label) {
        super(id, label);
        add(buttonBehavior, new NestedFormButtonBehavior(), new IgnoreRepeatedClicksBehavior());
    }

    /** A button submitting the given form, which needn't contain it. */
    public SwSubmitButton(String id, String label, Form<?> form) {
        this(id, Model.of(label), form);
    }

    /** A button submitting the given form, which needn't contain it. */
    public SwSubmitButton(String id, IModel<String> label, Form<?> form) {
        super(id, label, form);
        add(buttonBehavior, new NestedFormButtonBehavior(), new IgnoreRepeatedClicksBehavior());
    }

    public SwSubmitButton setVariant(ButtonBehavior.Variant variant) {
        buttonBehavior.setVariant(variant);
        return this;
    }

    /**
     * Whether further clicks, and Enter, are ignored while the button's request is running and, when the response leads
     * to another page, until the browser has left this one. True by default. Use false for a button people click
     * several times in a row and mean each click, such as "Add a row"; {@link #setBusyIndicator} ignores them anyway.
     */
    public SwSubmitButton setIgnoreRepeatedClicks(boolean ignore) {
        if (!ignore) getBehaviors(IgnoreRepeatedClicksBehavior.class).forEach(this::remove);
        else if (getBehaviors(IgnoreRepeatedClicksBehavior.class).isEmpty()) add(new IgnoreRepeatedClicksBehavior());
        return this;
    }

    /** Show busy feedback through validation and submission; restore it after success or failure. */
    public SwSubmitButton setBusyIndicator(boolean enabled) {
        if (enabled && getBehaviors(dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.class).isEmpty())
            add(new dev.jbaby.shadwick.behaviors.AjaxBusyBehavior());
        else if (!enabled) getBehaviors(dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.class).forEach(this::remove);
        return this;
    }

    /**
     * The button's size; {@link ButtonBehavior.Size#ICON} and the other {@code ICON_*} sizes are square, for a single
     * icon. Name an icon button for screen readers with an {@code aria-label}.
     */
    public SwSubmitButton setSize(ButtonBehavior.Size size) {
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
    public SwSubmitButton setLoading(IModel<Boolean> loading) {
        this.loading.set(loading);
        return this;
    }

    /** A fixed loading state; see {@link #setLoading(IModel)}. */
    public SwSubmitButton setLoading(boolean loading) {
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

    /**
     * A button submitting its form over Ajax, running {@code onSubmit} when the form is valid, without a subclass:
     * {@code form.add(SwSubmitButton.onSubmit("save", "Save", target -> ...))}.
     */
    public static SwSubmitButton onSubmit(String id, String label, SerializableConsumer<AjaxRequestTarget> onSubmit) {
        return onSubmit(id, Model.of(label), onSubmit, null);
    }

    /** A button submitting its form over Ajax, running {@code onSubmit} when the form is valid. */
    public static SwSubmitButton onSubmit(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onSubmit) {
        return onSubmit(id, label, onSubmit, null);
    }

    /**
     * A button submitting its form over Ajax, running {@code onSubmit} when the form is valid and {@code onError}
     * when it isn't, e.g. {@code target -> form.error("Please fix the errors.")}. Shadwick fields show their own
     * errors without it.
     */
    public static SwSubmitButton onSubmit(String id, String label, SerializableConsumer<AjaxRequestTarget> onSubmit,
                                          SerializableConsumer<AjaxRequestTarget> onError) {
        return onSubmit(id, Model.of(label), onSubmit, onError);
    }

    /**
     * A button submitting the given form, which needn't contain it, over Ajax, running {@code onSubmit} when the form
     * is valid: e.g. a toolbar button outside the form.
     */
    public static SwSubmitButton onSubmit(String id, String label, Form<?> form, SerializableConsumer<AjaxRequestTarget> onSubmit) {
        Objects.requireNonNull(onSubmit);
        return new SwSubmitButton(id, Model.of(label), form) {
            @Override
            protected void onSubmit(AjaxRequestTarget target) {
                onSubmit.accept(target);
            }
        };
    }

    /**
     * A button submitting its form over Ajax, running {@code onSubmit} when the form is valid and {@code onError},
     * if given, when it isn't.
     */
    public static SwSubmitButton onSubmit(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onSubmit,
                                          SerializableConsumer<AjaxRequestTarget> onError) {
        Objects.requireNonNull(onSubmit);
        return new SwSubmitButton(id, label) {
            @Override
            protected void onSubmit(AjaxRequestTarget target) {
                onSubmit.accept(target);
            }

            @Override
            protected void onError(AjaxRequestTarget target) {
                if (onError != null) {
                    onError.accept(target);
                }
            }
        };
    }
}

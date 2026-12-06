package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.ToggleBehavior;
import dev.jbaby.shadwick.behaviors.ToggleGroupBehavior;
import dev.jbaby.shadwick.util.SerializableConsumer;
import dev.jbaby.shadwick.util.SerializableFunction;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormChoiceComponentUpdatingBehavior;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.form.AbstractChoice;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.markup.html.form.RadioChoice;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.util.value.IValueMap;

import java.util.List;
import java.util.Objects;

/**
 * A row of chips choosing one value, e.g. a status above a list of orders: "All", "Open", "Paid", "Overdue". It follows
 * Wicket Oat's {@code OatFilter}. The chosen chip is filled. Choosing one sets the model and runs {@link #onChange} over
 * Ajax, e.g. to re-render the list:
 * <pre>{@code
 * add(SwFilter.onChange("status", status, Model.ofList(List.of(Status.values())),
 *         target -> target.add(orders))
 *         .setChoiceRenderer(new EnumChoiceRenderer<>(this))
 *         .setNullValid(true));
 * }</pre>
 * on {@code <div wicket:id="status"></div>}. The chips are native radio buttons styled as toggles: Tab reaches the
 * group, the arrow keys choose. Without JavaScript an "Apply" button ({@code SwFilter.apply}) submits the choice and the
 * page renders again with it. The group's name for screen readers is looked up by the filter's id in your
 * {@code .properties} files, or set with {@link #setLabel}. {@link #setCount} shows a count on each chip.
 * <p>
 * For a filter whose choice is part of the page's address, with links instead of radio buttons, use
 * {@link SwLinkFilter}.
 *
 * @param <T> the type of the values
 */
public class SwFilter<T> extends GenericPanel<T> {

    private final FilterChips<T> chips;

    /**
     * @param model the chosen value, {@code null} for none; or {@code null} to inherit one from a parent
     *              {@code CompoundPropertyModel} by the filter's id
     * @param choices the values to choose from, read once per request; a {@code null} in them is left out
     *                ({@link #setNullValid} adds a chip for no value)
     */
    public SwFilter(String id, IModel<T> model, IModel<? extends List<? extends T>> choices) {
        super(id, model);
        chips = new FilterChips<>(this, "SwFilter", choices);
        setOutputMarkupId(true);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        Form<Void> form = new Form<>("form");
        add(form);
        form.add(newChoice());
        // Without JavaScript the choice needs a submit: the page then renders again with it
        form.add(new Button("apply", new StringResourceModel("SwFilter.apply", this))
                .add(new dev.jbaby.shadwick.behaviors.ButtonBehavior().setSize(dev.jbaby.shadwick.behaviors.ButtonBehavior.Size.SMALL)));
    }

    private RadioChoice<T> newChoice() {
        ToggleBehavior chip = new ToggleBehavior().setVariant(ToggleBehavior.Variant.OUTLINE).setSize(ToggleBehavior.Size.SMALL);
        // "All", for no value, first
        IModel<List<T>> chipValues = chips::chips;
        RadioChoice<T> choice = new RadioChoice<>("choice", new ChosenModel(), chipValues, new ChipRenderer()) {
            @Override
            protected IValueMap getAdditionalAttributes(int index, T value) {
                IValueMap attributes = new org.apache.wicket.util.value.ValueMap();
                attributes.put("class", "sw-toggle-input");
                return attributes;
            }

            @Override
            protected IValueMap getAdditionalAttributesForLabel(int index, T value) {
                return chip.itemAttributes();
            }

            // Without "All", a value must be chosen, also by a request made up or out of date
            @Override
            public boolean isRequired() {
                return !chips.isNullValid();
            }
        };
        // The chip renderer escapes the text itself, to add the count's element
        choice.setEscapeModelStrings(false);
        choice.setLabelPosition(AbstractChoice.LabelPosition.WRAP_AFTER);
        choice.setPrefix("").setSuffix("");
        choice.setLabel((IModel<String>) () -> chips.label().getObject());
        choice.add(new ToggleGroupBehavior().setSpacing(1));
        choice.add(AttributeModifier.replace("aria-label", (IModel<String>) () -> chips.label().getObject()));
        choice.add(new AjaxFormChoiceComponentUpdatingBehavior() {
            @Override
            protected void onUpdate(AjaxRequestTarget target) {
                // Not re-rendered: the browser has checked the chosen chip, which fills it, and new radios would lose
                // the focus the arrow keys move
                onChange(target);
            }
        });
        return choice;
    }

    /** Called after a chip was chosen over Ajax, with the model already set; e.g. to re-render the list it filters. */
    protected void onChange(AjaxRequestTarget target) {
    }

    /**
     * The chips' text and the values' ids, e.g. {@code new EnumChoiceRenderer<>(this)} for translated enum values, or
     * {@code new ChoiceRenderer<>("name", "id")}. By default strings, numbers and enums are their own ids.
     */
    public SwFilter<T> setChoiceRenderer(IChoiceRenderer<? super T> renderer) {
        chips.setRenderer(renderer);
        return this;
    }

    /** Whether a first chip chooses no value, {@code null}; named by the {@code SwFilter.all} resource ("All"). Off by default. */
    public SwFilter<T> setNullValid(boolean nullValid) {
        chips.setNullValid(nullValid);
        return this;
    }

    /**
     * A count after each chip's text, e.g. the orders with that status: "Open 12". It is part of the chip's name for
     * screen readers. The function is called once per chip and request, with {@code null} for "All"; return
     * {@code null} for no count. Counts are formatted in the page's locale.
     */
    public SwFilter<T> setCount(SerializableFunction<? super T, ? extends Number> count) {
        chips.setCount(count);
        return this;
    }

    /** The name of the group for screen readers, instead of the one looked up by id. */
    public SwFilter<T> setLabel(String label) {
        return setLabel(org.apache.wicket.model.Model.of(label));
    }

    public SwFilter<T> setLabel(IModel<String> label) {
        chips.setLabel(wrap(label));
        return this;
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        Shadwick.renderResources(response);
    }

    @Override
    protected void onDetach() {
        super.onDetach();
        chips.detach();
    }

    /** The filter's own model, also one inherited from a {@code CompoundPropertyModel} by its id. */
    private final class ChosenModel implements IModel<T> {
        @Override
        public T getObject() {
            return getModelObject();
        }

        @Override
        public void setObject(T object) {
            IModel<T> model = getModel();
            if (model == null) {
                throw new IllegalStateException("Filter '" + getPageRelativePath() + "' has no model: pass one to its "
                        + "constructor, or add it to a container with a CompoundPropertyModel");
            }
            model.setObject(object);
        }
    }

    /** The chips' texts with their counts, already escaped, and their ids: "" for "All". */
    private final class ChipRenderer implements IChoiceRenderer<T> {
        @Override
        public Object getDisplayValue(T object) {
            return chips.markup(object);
        }

        @Override
        public String getIdValue(T object, int index) {
            return chips.id(object);
        }

        @Override
        public T getObject(String id, IModel<? extends List<? extends T>> choices) {
            return chips.value(id);
        }
    }

    /** A filter without a subclass: {@code onChange} runs after a chip was chosen, e.g. {@code target -> target.add(orders)}. */
    public static <T> SwFilter<T> onChange(String id, IModel<T> model, IModel<? extends List<? extends T>> choices,
                                           SerializableConsumer<AjaxRequestTarget> onChange) {
        Objects.requireNonNull(onChange);
        return new SwFilter<>(id, model, choices) {
            @Override
            protected void onChange(AjaxRequestTarget target) {
                onChange.accept(target);
            }
        };
    }
}

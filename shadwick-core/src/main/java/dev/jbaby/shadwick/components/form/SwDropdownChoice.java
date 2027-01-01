package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.behaviors.SelectBehavior;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A shadcn-styled form field wrapping a native {@code <select>} ({@link DropDownChoice}).
 *
 * @param <T> the type of the selectable choices
 */
public class SwDropdownChoice<T> extends BaseSwField<T, DropDownChoice<T>, SwDropdownChoice<T>> {

    private final IModel<? extends List<? extends T>> choices;
    private final IChoiceRenderer<? super T> renderer;
    private SelectBehavior.Size size = SelectBehavior.Size.DEFAULT;
    private IModel<String> placeholder;

    /**
     * Label looked up by {@code id} in the {@code .properties} files, model inherited
     * from a parent {@code CompoundPropertyModel}.
     */
    public SwDropdownChoice(String id, IModel<? extends List<? extends T>> choices) {
        this(id, null, null, choices, null, null);
    }

    /**
     * Label looked up by {@code id} in the {@code .properties} files, model inherited
     * from a parent {@code CompoundPropertyModel}.
     */
    public SwDropdownChoice(String id, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer) {
        this(id, null, null, choices, renderer, null);
    }

    /** Label looked up by {@code id} in the {@code .properties} files. */
    public SwDropdownChoice(String id, IModel<T> model, IModel<? extends List<? extends T>> choices) {
        this(id, null, model, choices, null, null);
    }

    /** Label looked up by {@code id} in the {@code .properties} files. */
    public SwDropdownChoice(String id, IModel<T> model, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer) {
        this(id, null, model, choices, renderer, null);
    }

    public SwDropdownChoice(String id, String label, IModel<T> model, IModel<? extends List<? extends T>> choices) {
        this(id, Model.of(label), model, choices, null, null);
    }

    public SwDropdownChoice(String id, String label, IModel<T> model, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer) {
        this(id, Model.of(label), model, choices, renderer, null);
    }

    public SwDropdownChoice(String id, IModel<String> label, IModel<T> model, IModel<? extends List<? extends T>> choices) {
        this(id, label, model, choices, null, null);
    }

    public SwDropdownChoice(String id, IModel<String> label, IModel<T> model, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer) {
        this(id, label, model, choices, renderer, null);
    }

    public SwDropdownChoice(String id, IModel<String> label, IModel<T> model, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer, IModel<String> description) {
        super(id, label, model, description);
        this.choices = choices;
        this.renderer = renderer;
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addWrapper();
    }

    // Transparent, so the select keeps its short path ("team:input")
    private void addWrapper() {
        TransparentWebMarkupContainer wrapper = new TransparentWebMarkupContainer("wrapper");
        wrapper.add(AttributeModifier.replace("data-size",
                (IModel<String>) () -> size == SelectBehavior.Size.SMALL ? "sm" : null));
        add(wrapper);
    }

    /**
     * The select's height: {@code DEFAULT} or {@code SMALL}, shadcn's {@code sm}, for toolbars and dense forms. The
     * same sizes as {@link SwSelect#setSize}, so switching between the native and the custom select keeps the call.
     */
    public SwDropdownChoice<T> setSize(SelectBehavior.Size size) {
        this.size = Objects.requireNonNull(size);
        return this;
    }

    public SelectBehavior.Size getSize() {
        return size;
    }

    /**
     * The text of the empty option, as for {@link SwSelect#setPlaceholder}: "Choose a category" while nothing is chosen
     * yet, or "All statuses" where choosing nothing is valid ({@code getInput().setNullValid(true)}). Without one,
     * Wicket's own texts apply ("Choose One", and an empty option where nothing is valid). A {@code <select>} has no
     * {@code placeholder} attribute, so none is written.
     */
    @Override
    public SwDropdownChoice<T> setPlaceholder(String placeholder) {
        return setPlaceholder(placeholder != null ? Model.of(placeholder) : null);
    }

    @Override
    public SwDropdownChoice<T> setPlaceholder(IModel<String> placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    @Override
    protected void onDetach() {
        if (placeholder != null) placeholder.detach();
        super.onDetach();
    }

    @Override
    protected DropDownChoice<T> newInput(String id, IModel<T> model) {
        if (choices == null) {
            return new Select(id, model, Collections.emptyList(), null);
        }
        return new Select(id, model, choices, renderer);
    }

    // The empty option reads the placeholder, whether nothing is chosen yet or choosing nothing is valid
    private final class Select extends DropDownChoice<T> {
        Select(String id, IModel<T> model, List<? extends T> choices, IChoiceRenderer<? super T> renderer) {
            super(id, model, choices, renderer);
        }

        Select(String id, IModel<T> model, IModel<? extends List<? extends T>> choices, IChoiceRenderer<? super T> renderer) {
            super(id, model, choices, renderer);
        }

        @Override
        protected String getNullValidDisplayValue() {
            String text = placeholder != null ? wrap(placeholder).getObject() : null;
            return text != null ? text : super.getNullValidDisplayValue();
        }

        @Override
        protected String getNullKeyDisplayValue() {
            String text = placeholder != null ? wrap(placeholder).getObject() : null;
            return text != null ? text : super.getNullKeyDisplayValue();
        }
    }
}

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

    @Override
    protected DropDownChoice<T> newInput(String id, IModel<T> model) {
        if (choices == null) {
            return new DropDownChoice<>(id, model, Collections.emptyList());
        }
        return new DropDownChoice<>(id, model, choices, renderer);
    }
}

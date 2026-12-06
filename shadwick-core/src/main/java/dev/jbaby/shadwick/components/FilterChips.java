package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.SerializableFunction;

import org.apache.wicket.Component;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.model.IDetachable;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.util.convert.IConverter;
import org.apache.wicket.util.string.Strings;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What {@link SwFilter} and {@link SwLinkFilter} share: the values without null, "All" for no value, the renderer for
 * texts and ids, the counts and the group's name.
 */
final class FilterChips<T> implements IDetachable {

    private final Component owner;
    private final String resourcePrefix;
    private final IModel<? extends List<? extends T>> choices;
    private final LoadableDetachableModel<List<T>> values;
    private IChoiceRenderer<? super T> renderer = new ValueRenderer<>();
    private boolean nullValid;
    private SerializableFunction<? super T, ? extends Number> count;
    private IModel<String> label;
    // The counts of this request, by value (null for "All"); a count may be null, which shows none
    private transient Map<T, Number> counts;

    FilterChips(Component owner, String resourcePrefix, IModel<? extends List<? extends T>> choices) {
        this.owner = owner;
        this.resourcePrefix = resourcePrefix;
        this.choices = Objects.requireNonNull(choices);
        values = new LoadableDetachableModel<>() {
            @Override
            protected List<T> load() {
                List<T> list = new ArrayList<>();
                List<? extends T> given = FilterChips.this.choices.getObject();
                if (given != null) for (T value : given) if (value != null) list.add(value);
                return list;
            }
        };
    }

    /** The values, without null, read once per request. */
    List<T> values() {
        return values.getObject();
    }

    /** The chips' values: null ("All") first when it is valid, then the values. */
    List<T> chips() {
        List<T> list = new ArrayList<>();
        if (nullValid) list.add(null);
        list.addAll(values());
        return list;
    }

    IModel<? extends List<? extends T>> valuesModel() {
        return values;
    }

    void setRenderer(IChoiceRenderer<? super T> renderer) {
        this.renderer = Objects.requireNonNull(renderer);
    }

    boolean isNullValid() {
        return nullValid;
    }

    void setNullValid(boolean nullValid) {
        this.nullValid = nullValid;
    }

    void setCount(SerializableFunction<? super T, ? extends Number> count) {
        this.count = count;
    }

    void setLabel(IModel<String> label) {
        this.label = label;
    }

    /** The group's name: the one set, or the one looked up by the owner's id. */
    IModel<String> label() {
        return label != null ? label : new StringResourceModel(owner.getId(), owner).setDefaultValue(owner.getId());
    }

    /** A chip's text, unescaped: the renderer's, or "All" for no value. */
    String text(T value) {
        if (value == null) return owner.getString(resourcePrefix + ".all");
        Object display = renderer.getDisplayValue(value);
        if (display == null) return "";
        if (display instanceof String text) return text;
        @SuppressWarnings("unchecked")
        IConverter<Object> converter = (IConverter<Object>) owner.getConverter(display.getClass());
        return converter.convertToString(display, owner.getLocale());
    }

    /** A chip's count in the owner's locale, or null for none. */
    String count(T value) {
        if (count == null) return null;
        if (counts == null) counts = new HashMap<>();
        // Not computeIfAbsent: a null count is kept too, so the function still runs once per chip
        if (!counts.containsKey(value)) counts.put(value, count.apply(value));
        Number number = counts.get(value);
        return number == null ? null : NumberFormat.getNumberInstance(owner.getLocale()).format(number);
    }

    /** A chip's text and count as markup: the text escaped, the count in its own element after a space. */
    String markup(T value) {
        String markup = Strings.escapeMarkup(text(value)).toString();
        String count = count(value);
        return count == null ? markup : markup + " <span class=\"sw-filter-count\">" + count + "</span>";
    }

    /** A value's id: the renderer's for a value, by its place among the values, "" for no value. */
    String id(T value) {
        return value != null ? renderer.getIdValue(value, values().indexOf(value)) : "";
    }

    /** The value with this id, or null for "" and for an id no value has. */
    @SuppressWarnings("unchecked")
    T value(String id) {
        return Strings.isEmpty(id) ? null : (T) renderer.getObject(id, values);
    }

    @Override
    public void detach() {
        values.detach();
        choices.detach();
        if (label != null) label.detach();
        counts = null;
    }

    /** Strings, numbers and enums are their own ids; other values go by their place in the list. */
    private static final class ValueRenderer<T> extends ChoiceRenderer<T> {
        @Override
        public String getIdValue(T object, int index) {
            if (object instanceof Enum<?> value) return value.name();
            if (object instanceof CharSequence || object instanceof Number || object instanceof Boolean) return object.toString();
            return super.getIdValue(object, index);
        }
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.SerializableFunction;
import org.apache.wicket.model.IModel;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * A row of a list view, found again by its key whenever it's read, so that a click acts on the row it was rendered for
 * even when the list has changed since; it reads {@code null} once that row is gone. Without a key function, it finds
 * the row by its position, as Wicket's own {@code ListItemModel} does. The list model is the owner's to detach.
 */
final class ListRowModel<T> implements IModel<T> {
    private final IModel<? extends List<T>> list;
    private final int index;
    private final SerializableFunction<T, ?> keyOf;
    private final Object key;

    ListRowModel(IModel<? extends List<T>> list, int index, SerializableFunction<T, ?> keyOf) {
        this.list = Objects.requireNonNull(list);
        this.index = index;
        this.keyOf = keyOf;
        this.key = keyOf == null ? null : keyOf(keyOf.apply(list.getObject().get(index)));
    }

    private static Object keyOf(Object key) {
        Objects.requireNonNull(key, "A row key must not be null");
        if (!(key instanceof Serializable)) {
            throw new IllegalArgumentException("A row key must be serializable, not a " + key.getClass().getName());
        }
        return key;
    }

    @Override
    public T getObject() {
        List<T> rows = list.getObject();
        if (rows == null) return null;
        if (keyOf == null) return index < rows.size() ? rows.get(index) : null;
        if (index < rows.size() && key.equals(keyOf.apply(rows.get(index)))) return rows.get(index);
        for (T row : rows) {
            if (key.equals(keyOf.apply(row))) return row;
        }
        return null;
    }
}

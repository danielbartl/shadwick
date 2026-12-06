package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.ItemGroupBehavior;
import dev.jbaby.shadwick.behaviors.ItemMediaBehavior;
import dev.jbaby.shadwick.util.ComponentIds;
import dev.jbaby.shadwick.util.SerializableBiConsumer;
import dev.jbaby.shadwick.util.SerializableBiFunction;
import dev.jbaby.shadwick.util.SerializableFunction;
import org.apache.wicket.Component;
import org.apache.wicket.Page;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A list of items from a model, as Wicket Oat's {@code OatList}: each row an {@link SwItem} with a title, a line under
 * it, media in front and actions at the end.
 * <pre>{@code
 * add(new SwItemGroup<>("team", people, Person::name)
 *         .setDescription(Person::role)
 *         .setMedia((id, person) -> new SwAvatar(id, person.getObject().initials()))
 *         .addAction("Invite", (target, person) -> invite(target, person))
 *         .setLink(PersonPage.class, PersonPage::parameters));
 * }</pre>
 * on any tag, e.g. {@code <div wicket:id="team"></div>}. It renders a native list ({@code <ul>}, each item an
 * {@code <li>}), so a screen reader announces how many there are. The rows are shown in the order given, read once per
 * request. When the rows can change between showing them and a click, such as rows other people edit, give them a key
 * with {@link #setRowKey}: actions, links and the slots' models then find their row by it, rather than by its position
 * as a {@link ListView} does. The slot factories get the id to use and the row's model, and return a {@code Panel} or
 * {@code Fragment}. The group has a markup id, so
 * {@code target.add(group)} shows changed rows. While there are no rows, {@link #setEmptyState} shows a component
 * instead of the list.
 *
 * @param <T> the row type
 */
public class SwItemGroup<T> extends Panel {
    public static final String EMPTY_ID = "empty";

    private final IModel<List<T>> loaded;
    private final IModel<? extends List<T>> rows;
    private final SerializableFunction<T, ?> title;
    private final ItemGroupBehavior group = new ItemGroupBehavior();
    private SerializableFunction<T, ?> description;
    private SerializableFunction<T, String> icon;
    private SerializableFunction<T, String> image;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> media;
    private ItemMediaBehavior.Variant mediaVariant;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> actions;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> header;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> footer;
    private final List<Action<T>> buttons = new ArrayList<>();
    private SerializableFunction<T, String> url;
    private Class<? extends Page> page;
    private SerializableFunction<T, PageParameters> parameters;
    private SerializableBiConsumer<AjaxRequestTarget, T> onClick;
    private SerializableFunction<T, ?> rowKey;
    private ItemBehavior.Variant variant = ItemBehavior.Variant.DEFAULT;
    private ItemBehavior.Size size = ItemBehavior.Size.DEFAULT;
    private Integer headingLevel;
    private boolean separators;
    private SerializableFunction<String, ? extends Component> emptyState;

    /**
     * @param rows the rows, in the order to show them; {@code null} counts as none
     * @param title a row's title, e.g. a person's name
     */
    public SwItemGroup(String id, IModel<? extends List<T>> rows, SerializableFunction<T, ?> title) {
        super(id);
        this.rows = Objects.requireNonNull(rows);
        this.title = Objects.requireNonNull(title);
        this.loaded = LoadableDetachableModel.of(() -> {
            List<T> list = rows.getObject();
            return list != null ? List.copyOf(list) : List.of();
        });
        setOutputMarkupId(true);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addList();
        addEmptyState();
    }

    /** A line or two under each title, e.g. a role or a date; a blank one is not shown. */
    public SwItemGroup<T> setDescription(SerializableFunction<T, ?> description) { this.description = description; return this; }

    /** A bundled or registered icon in front of each row, by name; a row whose name is null has no media. */
    public SwItemGroup<T> setIcon(SerializableFunction<T, String> icon) { this.icon = icon; return this; }

    /**
     * A picture in front of each row, by URL, cropped to a square; its text alternative is empty. A row whose URL is
     * null has no media.
     */
    public SwItemGroup<T> setImage(SerializableFunction<T, String> image) { this.image = image; return this; }

    /** Media of your own in front of each row, such as an {@code SwAvatar}. */
    public SwItemGroup<T> setMedia(SerializableBiFunction<String, IModel<T>, ? extends Component> media) { this.media = media; return this; }

    /** How the media shows its content; {@link #setIcon} and {@link #setImage} pick theirs unless this is set. */
    public SwItemGroup<T> setMediaVariant(ItemMediaBehavior.Variant variant) { this.mediaVariant = Objects.requireNonNull(variant); return this; }

    /** Content at the end of each row, such as a panel with buttons or a menu. */
    public SwItemGroup<T> setActions(SerializableBiFunction<String, IModel<T>, ? extends Component> actions) { this.actions = actions; return this; }

    /** An outline button at the end of each row that runs {@code onClick} with the row over Ajax. */
    public SwItemGroup<T> addAction(String label, SerializableBiConsumer<AjaxRequestTarget, T> onClick) {
        return addAction(Model.of(label), onClick);
    }

    /** An outline button at the end of each row that runs {@code onClick} with the row over Ajax. */
    public SwItemGroup<T> addAction(IModel<String> label, SerializableBiConsumer<AjaxRequestTarget, T> onClick) {
        buttons.add(new Action<>(Objects.requireNonNull(label), Objects.requireNonNull(onClick)));
        return this;
    }

    /** A line of its own above the rest of each row, such as an image in a grid. */
    public SwItemGroup<T> setHeader(SerializableBiFunction<String, IModel<T>, ? extends Component> header) { this.header = header; return this; }

    /** A line of its own below the rest of each row. */
    public SwItemGroup<T> setFooter(SerializableBiFunction<String, IModel<T>, ? extends Component> footer) { this.footer = footer; return this; }

    /** Makes each row a link to its URL; a path starting with {@code /} is relative to the application's context. */
    public SwItemGroup<T> setLink(SerializableFunction<T, String> url) {
        clearLinks();
        this.url = Objects.requireNonNull(url);
        return this;
    }

    /** Makes each row a link to a bookmarkable page, which works without JavaScript. */
    public SwItemGroup<T> setLink(Class<? extends Page> page, SerializableFunction<T, PageParameters> parameters) {
        clearLinks();
        this.page = Objects.requireNonNull(page);
        this.parameters = Objects.requireNonNull(parameters);
        return this;
    }

    /** Makes each row a link that runs {@code onClick} with the row over Ajax, e.g. to open a dialog to edit it. */
    public SwItemGroup<T> setOnClick(SerializableBiConsumer<AjaxRequestTarget, T> onClick) {
        clearLinks();
        this.onClick = Objects.requireNonNull(onClick);
        return this;
    }

    /**
     * A stable, unique and serializable key per row, such as its id. An action, a click or a slot's model then gets
     * the row it was shown for, even when the list has changed since; when that row is gone, an action or click does
     * nothing and the group shows the current rows. By default a row is found by its position.
     */
    public SwItemGroup<T> setRowKey(SerializableFunction<T, ?> rowKey) { this.rowKey = Objects.requireNonNull(rowKey); return this; }

    public SwItemGroup<T> setVariant(ItemBehavior.Variant variant) { this.variant = Objects.requireNonNull(variant); return this; }
    public SwItemGroup<T> setSize(ItemBehavior.Size size) { this.size = Objects.requireNonNull(size); return this; }

    /** Each title's heading level, 1 to 6, or {@code null} for plain text (the default). */
    public SwItemGroup<T> setHeadingLevel(Integer level) {
        if (level != null && (level < 1 || level > 6)) throw new IllegalArgumentException("A heading level is 1 to 6, not " + level);
        this.headingLevel = level;
        return this;
    }

    /** Stacked rows (the default) or as many columns as fit the width. */
    public SwItemGroup<T> setLayout(ItemGroupBehavior.Layout layout) { group.setLayout(layout); return this; }

    /** A line between the rows, for rows without a border; the lines replace the gap. */
    public SwItemGroup<T> setSeparators(boolean separators) { this.separators = separators; return this; }

    /**
     * Shows a component instead of the list while there are no rows, e.g.
     * {@code group.setEmptyState(id -> new SwEmptyState(id, "No one yet", "Invite your team."))}; the factory gets the id
     * to use ({@link #EMPTY_ID}).
     */
    public SwItemGroup<T> setEmptyState(SerializableFunction<String, ? extends Component> emptyState) {
        this.emptyState = emptyState;
        if (isInitialized()) addOrReplace(newEmptyState());
        return this;
    }

    @Override
    protected void onDetach() {
        loaded.detach();
        rows.detach();
        buttons.forEach(button -> button.label().detach());
        super.onDetach();
    }

    private void clearLinks() {
        url = null;
        page = null;
        parameters = null;
        onClick = null;
    }

    private void addList() {
        // The <ul> has no wicket:id rows of its own: each row renders a separator <li> and the item's <li>.
        WebMarkupContainer list = new WebMarkupContainer("list") {
            @Override protected void onConfigure() {
                super.onConfigure();
                setVisible(!loaded.getObject().isEmpty());
            }
        };
        list.add(group);
        list.add(new ListView<T>("rows", loaded) {
            @Override protected IModel<T> getListItemModel(IModel<? extends List<T>> rows, int index) {
                return new ListRowModel<>(rows, index, rowKey);
            }

            @Override protected void populateItem(ListItem<T> row) {
                row.add(new WebMarkupContainer("separator").setVisible(separators && row.getIndex() > 0));
                row.add(newRowItem("item", row.getModel()));
            }
        });
        add(list);
    }

    private void addEmptyState() {
        add(newEmptyState());
    }

    private Component newEmptyState() {
        if (emptyState == null) return new WebMarkupContainer(EMPTY_ID).setVisible(false);
        Component component = ComponentIds.fromFactory(emptyState.apply(EMPTY_ID), EMPTY_ID, "The item group's empty state");
        return component.add(new Behavior() {
            @Override public void onConfigure(Component c) {
                c.setVisible(loaded.getObject().isEmpty());
            }
        });
    }

    private SwItem newRowItem(String id, IModel<T> row) {
        SwItem item = new SwItem(id, row.map(r -> text(title.apply(r))));
        item.setVariant(variant).setSize(size).setHeadingLevel(headingLevel);
        if (description != null) item.setDescription(row.map(r -> text(description.apply(r))));
        if (icon != null) item.setIcon(row.map(icon::apply));
        if (image != null) item.setImage(row.map(image::apply));
        if (media != null) item.setMedia(slot -> media.apply(slot, row));
        if (mediaVariant != null) item.setMediaVariant(mediaVariant);
        if (actions != null) item.setActions(slot -> actions.apply(slot, row));
        if (header != null) item.setHeader(slot -> header.apply(slot, row));
        if (footer != null) item.setFooter(slot -> footer.apply(slot, row));
        for (Action<T> button : buttons) {
            SerializableBiConsumer<AjaxRequestTarget, T> handler = button.onClick();
            item.addAction(button.label(), target -> withRow(target, row, handler));
        }
        if (url != null) item.setLink(row.map(url::apply));
        else if (page != null) item.setLink(page, parameters.apply(row.getObject()));
        else if (onClick != null) {
            SerializableBiConsumer<AjaxRequestTarget, T> handler = onClick;
            item.setOnClick(target -> withRow(target, row, handler));
        }
        return item;
    }

    // A row that is gone has nothing to act on: show the current rows instead
    private void withRow(AjaxRequestTarget target, IModel<T> row, SerializableBiConsumer<AjaxRequestTarget, T> handler) {
        T value = row.getObject();
        if (value != null) handler.accept(target, value);
        else target.add(this);
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private record Action<T>(IModel<String> label, SerializableBiConsumer<AjaxRequestTarget, T> onClick) implements Serializable {}
}

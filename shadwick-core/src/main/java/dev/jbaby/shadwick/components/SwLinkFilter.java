package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.ToggleBehavior;
import dev.jbaby.shadwick.behaviors.ToggleGroupBehavior;
import dev.jbaby.shadwick.util.SerializableFunction;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.lang.Args;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A row of chips that are links, choosing one value by a page parameter, e.g. a status above a list of tickets:
 * "All", "Open 12", "Closed 40". Each chip links to the current page with the parameter set to its value
 * ({@code ?status=OPEN}), so a filtered list has its own address, works without JavaScript, can be bookmarked and
 * goes back with the browser. The chosen chip is filled and marked {@code aria-current="page"}. The page reads the
 * choice from the filter's model to filter its list:
 * <pre>{@code
 * SwLinkFilter<Status> status = new SwLinkFilter<>("status", Model.ofList(List.of(Status.values())), "status")
 *         .setChoiceRenderer(new EnumChoiceRenderer<>(this))
 *         .setNullValid(true)
 *         .setCount(value -> tickets.count(value));
 * add(status);
 * add(new TicketList("tickets", status.getModel()));
 * }</pre>
 * on {@code <div wicket:id="status"></div>}. The links keep the page's other parameters, such as another filter or the
 * sort order; {@link #setResetParameters} drops those that must start again, such as the page number.
 * <p>
 * Without "All" ({@link #setNullValid}), a page without the parameter, or with a value no chip has, shows the first
 * value as chosen; {@link #setDefault} chooses another. {@link SwFilter} is the same row of chips as radio buttons over Ajax, choosing into a model.
 *
 * @param <T> the type of the values
 */
public class SwLinkFilter<T> extends GenericPanel<T> {

    private final String parameter;
    private final FilterChips<T> chips;
    private String[] resetParameters = new String[0];
    private T defaultValue;

    /**
     * @param choices the values to choose from, read once per request; a {@code null} in them is left out
     *                ({@link #setNullValid} adds a chip for no value)
     * @param parameter the name of the page parameter that holds the chosen value's id
     */
    public SwLinkFilter(String id, IModel<? extends List<? extends T>> choices, String parameter) {
        super(id);
        this.parameter = Args.notEmpty(parameter, "parameter");
        chips = new FilterChips<>(this, "SwLinkFilter", choices);
        setModel(new ChosenModel());
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        WebMarkupContainer navigation = new WebMarkupContainer("navigation");
        navigation.add(AttributeModifier.replace("aria-label", (IModel<String>) () -> chips.label().getObject()));
        add(navigation);
        WebMarkupContainer group = new WebMarkupContainer("group");
        group.add(new ToggleGroupBehavior().setSpacing(1));
        navigation.add(group);
        group.add(newChips());
    }

    @Override
    protected void onConfigure() {
        super.onConfigure();
        if (defaultValue != null && !chips.values().contains(defaultValue)) {
            throw new IllegalStateException("The default value '" + defaultValue + "' of filter '" + getId()
                    + "' isn't one of its values");
        }
    }

    private ListView<T> newChips() {
        ToggleBehavior chip = new ToggleBehavior().setVariant(ToggleBehavior.Variant.OUTLINE).setSize(ToggleBehavior.Size.SMALL);
        IModel<List<T>> values = chips::chips;
        return new ListView<>("chip", values) {
            @Override
            protected void populateItem(ListItem<T> item) {
                T value = item.getModelObject();
                BookmarkablePageLink<Void> link = new BookmarkablePageLink<>("link", getPage().getPageClass(), parametersFor(value));
                link.add(chip);
                link.add(AttributeModifier.replace("aria-current", Model.of(isChosen(value) ? "page" : null)));
                link.add(new Label("text", chips.text(value)).setRenderBodyOnly(true));
                String count = chips.count(value);
                link.add(new Label("count", count).setVisible(count != null));
                item.add(link);
                item.setRenderBodyOnly(true);
            }
        }.setReuseItems(false);
    }

    private boolean isChosen(T value) {
        return Objects.equals(value, SwLinkFilter.this.getModelObject());
    }

    /**
     * The page's parameters, with this filter's set to the value and the reset ones removed. The default value's link
     * leaves the parameter out; so does "All", unless there is a default, which a missing parameter stands for: then
     * "All" sets it empty.
     */
    private PageParameters parametersFor(T value) {
        PageParameters parameters = new PageParameters(getPage().getPageParameters());
        for (String reset : resetParameters) parameters.remove(reset);
        parameters.remove(parameter);
        if (value == null) {
            if (defaultValue != null) parameters.set(parameter, "");
        } else if (!value.equals(defaultValue)) {
            parameters.set(parameter, chips.id(value));
        }
        return parameters;
    }

    /** The name of the page parameter that holds the chosen value's id. */
    public String getParameter() {
        return parameter;
    }

    /**
     * The chips' text and the values' ids in the address, e.g. {@code new EnumChoiceRenderer<>(this)} for translated
     * enum values, or {@code new ChoiceRenderer<>("name", "id")}. By default strings, numbers and enums are their own
     * ids.
     */
    public SwLinkFilter<T> setChoiceRenderer(IChoiceRenderer<? super T> renderer) {
        chips.setRenderer(renderer);
        return this;
    }

    /**
     * Whether a first chip chooses no value, {@code null}, by a link without the parameter; named by the
     * {@code SwLinkFilter.all} resource ("All"). Off by default.
     */
    public SwLinkFilter<T> setNullValid(boolean nullValid) {
        chips.setNullValid(nullValid);
        return this;
    }

    /**
     * A count after each chip's text, e.g. the tickets with that status: "Open 12". It is part of the link's name for
     * screen readers. The function is called once per chip and request, with {@code null} for "All"; return
     * {@code null} for no count. Counts are formatted in the page's locale.
     */
    public SwLinkFilter<T> setCount(SerializableFunction<? super T, ? extends Number> count) {
        chips.setCount(count);
        return this;
    }

    /**
     * The value chosen while the address names none, or one no chip has, e.g. the last 30 days where the choices are
     * 7, 30 and 90; its link leaves the parameter out, so the page's plain address shows it. Without a default that is
     * "All" ({@link #setNullValid}), or else the first value. With both, "All" links with an empty parameter
     * ({@code ?days}). The default must be one of the values; {@code null} removes it.
     */
    public SwLinkFilter<T> setDefault(T value) {
        defaultValue = value;
        return this;
    }

    public T getDefault() {
        return defaultValue;
    }

    /**
     * Page parameters the links leave out, because they must start again when the filter changes, e.g. {@code "page"}
     * for the page number of a paged list. The other parameters are kept.
     */
    public SwLinkFilter<T> setResetParameters(String... names) {
        for (String name : names) Args.notEmpty(name, "names");
        resetParameters = Arrays.stream(names).distinct().toArray(String[]::new);
        return this;
    }

    /** The name of the navigation for screen readers, instead of the one looked up by id. */
    public SwLinkFilter<T> setLabel(String label) {
        return setLabel(Model.of(label));
    }

    public SwLinkFilter<T> setLabel(IModel<String> label) {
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

    /**
     * The chosen value, from the page parameter. For a missing or unknown one: the default, or else null when "All" is
     * valid, or else the first value. With a default, an empty parameter is "All". A link chooses; setting the model is
     * not supported.
     */
    private final class ChosenModel implements IModel<T> {
        @Override
        public T getObject() {
            String id = getPage().getPageParameters().get(parameter).toOptionalString();
            T value = chips.value(id);
            if (value != null) return value;
            if (defaultValue != null) {
                return "".equals(id) && chips.isNullValid() ? null : defaultValue;
            }
            if (chips.isNullValid()) return null;
            List<T> values = chips.values();
            return values.isEmpty() ? null : values.get(0);
        }


        @Override
        public void setObject(T object) {
            throw new UnsupportedOperationException("Filter '" + getId() + "' is chosen by its links: link to the page "
                    + "with the page parameter '" + parameter + "' instead");
        }
    }
}

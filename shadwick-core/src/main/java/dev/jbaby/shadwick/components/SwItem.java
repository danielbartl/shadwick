package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.ItemMediaBehavior;
import dev.jbaby.shadwick.behaviors.ItemTitleBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import dev.jbaby.shadwick.util.ComponentIds;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.Page;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import dev.jbaby.shadwick.util.SerializableConsumer;
import dev.jbaby.shadwick.util.SerializableFunction;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One item: a row with media (an icon, an avatar or an image), a title, a description and actions, as shadcn's Item.
 * Bind it to a {@code <div>}, or to an {@code <li>} in your own {@code <ul>} with {@code Sw.Behaviors.itemGroup()}:
 * <pre>{@code
 * add(new SwItem("twoFactor", "Two-factor authentication")
 *         .setDescription("Ask for a code at sign-in.")
 *         .setIcon("shield-check")
 *         .addAction("Enable", target -> enable(target))
 *         .setVariant(ItemBehavior.Variant.OUTLINE));
 * }</pre>
 * The title and description are escaped. {@link #setLink} or {@link #setOnClick} makes the title a link that covers the
 * whole item, while its actions stay clickable on their own. The slots ({@link #setMedia}, {@link #setActions},
 * {@link #setHeader}, {@link #setFooter}) have no tag of their own: the factory gets the id to use and returns a
 * {@code Panel} or {@code Fragment}, such as an {@code SwAvatar}. For a list of items from a model, use
 * {@link SwItemGroup}.
 */
public class SwItem extends Panel {
    private static final String MEDIA_CONTENT_ID = "mediaContent";
    private static final String ACTIONS_CONTENT_ID = "actionsContent";
    private static final String HEADER_CONTENT_ID = "headerContent";
    private static final String FOOTER_CONTENT_ID = "footerContent";
    private static final String LINK_ID = "link";

    private final ItemBehavior item = new ItemBehavior();
    private final ItemMediaBehavior mediaBehavior = new ItemMediaBehavior();
    private final ItemTitleBehavior titleBehavior = new ItemTitleBehavior();
    private IModel<String> title;
    private IModel<String> description = Model.of();
    private IModel<String> icon;
    private IModel<String> image;
    private boolean mediaVariantSet;
    private SerializableFunction<String, ? extends Component> media;
    private SerializableFunction<String, ? extends Component> actions;
    private SerializableFunction<String, ? extends Component> header;
    private SerializableFunction<String, ? extends Component> footer;
    private final List<Action> buttons = new ArrayList<>();
    private Link link = new NoLink();

    public SwItem(String id, String title) { this(id, Model.of(title)); }

    public SwItem(String id, IModel<String> title) {
        super(id);
        this.title = Objects.requireNonNull(title);
        add(item);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addSlot("header", HEADER_CONTENT_ID, "sw-item-header", () -> header);
        addMedia();
        addContent();
        addActions();
        addSlot("footer", FOOTER_CONTENT_ID, "sw-item-footer", () -> footer);
    }

    public SwItem setTitle(String title) { return setTitle(Model.of(title)); }
    public SwItem setTitle(IModel<String> title) { this.title = Objects.requireNonNull(title); replaceLinkIfInitialized(); return this; }
    public IModel<String> getTitle() { return title; }

    /** A line or two under the title, in muted text; a blank description is not shown. */
    public SwItem setDescription(String description) { return setDescription(Model.of(description)); }
    public SwItem setDescription(IModel<String> description) {
        this.description = Objects.requireNonNull(description);
        if (isInitialized()) get("content:description").setDefaultModel(description);
        return this;
    }

    public SwItem setVariant(ItemBehavior.Variant variant) { item.setVariant(variant); return this; }
    public SwItem setSize(ItemBehavior.Size size) { item.setSize(size); return this; }
    public ItemBehavior.Variant getVariant() { return item.getVariant(); }
    public ItemBehavior.Size getSize() { return item.getSize(); }

    /** The title's heading level, 1 to 6, or {@code null} for plain text (the default). */
    public SwItem setHeadingLevel(Integer level) { titleBehavior.setHeadingLevel(level); return this; }

    /**
     * A bundled or registered icon as the media, sized by the {@code icon} media variant; replaces other media. While
     * the name is null or blank the item has no media.
     */
    public SwItem setIcon(String icon) { return setIcon(Model.of(icon)); }
    public SwItem setIcon(IModel<String> icon) {
        this.icon = Objects.requireNonNull(icon);
        this.image = null;
        this.media = null;
        if (!mediaVariantSet) mediaBehavior.setVariant(ItemMediaBehavior.Variant.ICON);
        replaceMediaIfInitialized();
        return this;
    }

    /**
     * A picture as the media, cropped to a square that follows the item's size. Its text alternative is empty, as the
     * title names the item. While the URL is null or blank the item has no media.
     */
    public SwItem setImage(String url) { return setImage(Model.of(url)); }
    public SwItem setImage(IModel<String> url) {
        this.image = Objects.requireNonNull(url);
        this.icon = null;
        this.media = null;
        if (!mediaVariantSet) mediaBehavior.setVariant(ItemMediaBehavior.Variant.IMAGE);
        replaceMediaIfInitialized();
        return this;
    }

    /**
     * Media of your own, such as an {@code SwAvatar} or an {@code SwAvatarGroup}; the factory gets the id to use. It
     * replaces an icon or image, as they replace it.
     */
    public SwItem setMedia(SerializableFunction<String, ? extends Component> media) {
        this.media = media;
        if (media != null) {
            this.icon = null;
            this.image = null;
            if (!mediaVariantSet) mediaBehavior.setVariant(ItemMediaBehavior.Variant.DEFAULT);
        }
        replaceMediaIfInitialized();
        return this;
    }

    /** How the media shows its content; {@link #setIcon} and {@link #setImage} pick theirs unless this is set. */
    public SwItem setMediaVariant(ItemMediaBehavior.Variant variant) {
        mediaBehavior.setVariant(variant);
        mediaVariantSet = true;
        return this;
    }

    /** Content at the end of the item, such as a panel with buttons or a menu; the factory gets the id to use. */
    public SwItem setActions(SerializableFunction<String, ? extends Component> actions) {
        this.actions = actions;
        replaceSlotIfInitialized("actions", ACTIONS_CONTENT_ID, actions);
        return this;
    }

    /** An outline button at the end of the item that runs {@code onClick} over Ajax. */
    public SwItem addAction(String label, SerializableConsumer<AjaxRequestTarget> onClick) {
        return addAction(Model.of(label), onClick);
    }

    /** An outline button at the end of the item that runs {@code onClick} over Ajax. */
    public SwItem addAction(IModel<String> label, SerializableConsumer<AjaxRequestTarget> onClick) {
        buttons.add(new Action(Objects.requireNonNull(label), Objects.requireNonNull(onClick)));
        if (isInitialized()) addButton((RepeatingView) get("actions:action"), buttons.getLast());
        return this;
    }

    /** A line of its own above the rest of the item, such as an image; the factory gets the id to use. */
    public SwItem setHeader(SerializableFunction<String, ? extends Component> header) {
        this.header = header;
        replaceSlotIfInitialized("header", HEADER_CONTENT_ID, header);
        return this;
    }

    /** A line of its own below the rest of the item; the factory gets the id to use. */
    public SwItem setFooter(SerializableFunction<String, ? extends Component> footer) {
        this.footer = footer;
        replaceSlotIfInitialized("footer", FOOTER_CONTENT_ID, footer);
        return this;
    }

    /** Makes the item a link to this URL; a path starting with {@code /} is relative to the application's context. */
    public SwItem setLink(String url) { return setLink(Model.of(url)); }
    public SwItem setLink(IModel<String> url) { link = new UrlLink(Objects.requireNonNull(url)); replaceLinkIfInitialized(); return this; }

    /** Makes the item a link to a bookmarkable page, which works without JavaScript. */
    public SwItem setLink(Class<? extends Page> page, PageParameters parameters) {
        link = new PageLink(Objects.requireNonNull(page), parameters == null ? new PageParameters() : parameters);
        replaceLinkIfInitialized();
        return this;
    }

    /** Makes the item a link that runs {@code onClick} over Ajax, e.g. to open a dialog. */
    public SwItem setOnClick(SerializableConsumer<AjaxRequestTarget> onClick) {
        link = new AjaxClick(Objects.requireNonNull(onClick));
        replaceLinkIfInitialized();
        return this;
    }

    /** The title's link, or a plain label (rendered as text only) while the item is no link; null before initialization. */
    public Component getLink() { return isInitialized() ? get("content:title:" + LINK_ID) : null; }

    @Override
    protected void onDetach() {
        title.detach();
        description.detach();
        if (icon != null) icon.detach();
        if (image != null) image.detach();
        buttons.forEach(button -> button.label().detach());
        link.detach();
        super.onDetach();
    }

    private void addMedia() {
        // Shown only when it has something to show: a row's icon or image can be null, and media can hide itself.
        WebMarkupContainer area = new WebMarkupContainer("media") {
            @Override protected void onConfigure() {
                super.onConfigure();
                Component content = get(MEDIA_CONTENT_ID);
                if (media != null) content.configure();
                setVisible(isSet(icon) || isSet(image) || media != null && content.isVisible());
            }
        };
        area.add(mediaBehavior);
        add(area);
        fillMedia(area);
    }

    private void fillMedia(WebMarkupContainer area) {
        area.addOrReplace(icon == null ? new WebMarkupContainer("icon").setVisible(false)
                : new SwIcon("icon", icon).add(visibleWhenSet(icon)));
        WebMarkupContainer picture = new WebMarkupContainer("image");
        picture.setVisible(image != null);
        if (image != null) picture.add(AttributeModifier.replace("src", image), visibleWhenSet(image));
        area.addOrReplace(picture);
        area.addOrReplace(content(MEDIA_CONTENT_ID, media, "The item's media"));
    }

    private void addContent() {
        WebMarkupContainer content = new WebMarkupContainer("content");
        content.add(new StyledBehavior("sw-item-content"));
        WebMarkupContainer titleArea = new WebMarkupContainer("title");
        titleArea.add(titleBehavior);
        titleArea.add(newLink());
        content.add(titleArea);
        content.add(new Label("description", description) {
            @Override protected void onConfigure() {
                super.onConfigure();
                Object text = getDefaultModelObject();
                setVisible(text != null && !text.toString().isBlank());
            }
        });
        add(content);
    }

    private Component newLink() {
        return link.create(LINK_ID, title);
    }

    private void addActions() {
        WebMarkupContainer area = new WebMarkupContainer("actions") {
            @Override protected void onConfigure() {
                super.onConfigure();
                setVisible(actions != null || !buttons.isEmpty());
            }
        };
        area.add(content(ACTIONS_CONTENT_ID, actions, "The item's actions"));
        RepeatingView view = new RepeatingView("action");
        buttons.forEach(button -> addButton(view, button));
        area.add(view);
        add(area);
    }

    private static void addButton(RepeatingView view, Action action) {
        view.add(SwButton.onClick(view.newChildId(), action.label(), action.onClick())
                .setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.SMALL));
    }

    private void addSlot(String id, String contentId, String cssClass,
                         SerializableSupplierOfFactory factory) {
        WebMarkupContainer area = new WebMarkupContainer(id) {
            @Override protected void onConfigure() {
                super.onConfigure();
                setVisible(factory.get() != null);
            }
        };
        area.add(new StyledBehavior(cssClass));
        area.add(content(contentId, factory.get(), "The item's " + id));
        add(area);
    }

    private static boolean isSet(IModel<String> value) {
        if (value == null) return false;
        String text = value.getObject();
        return text != null && !text.isBlank();
    }

    private static Behavior visibleWhenSet(IModel<String> value) {
        return new Behavior() {
            @Override public void onConfigure(Component component) {
                component.setVisible(isSet(value));
            }
        };
    }

    private static Component content(String id, SerializableFunction<String, ? extends Component> factory, String what) {
        if (factory == null) return new WebMarkupContainer(id).setVisible(false);
        return ComponentIds.fromFactory(factory.apply(id), id, what);
    }

    private void replaceSlotIfInitialized(String area, String contentId, SerializableFunction<String, ? extends Component> factory) {
        if (isInitialized()) ((WebMarkupContainer) get(area)).replace(content(contentId, factory, "The item's " + area));
    }

    private void replaceMediaIfInitialized() {
        if (isInitialized()) fillMedia((WebMarkupContainer) get("media"));
    }

    private void replaceLinkIfInitialized() {
        if (isInitialized()) ((WebMarkupContainer) get("content:title")).replace(newLink());
    }

    @FunctionalInterface
    private interface SerializableSupplierOfFactory extends Serializable {
        SerializableFunction<String, ? extends Component> get();
    }

    private record Action(IModel<String> label, SerializableConsumer<AjaxRequestTarget> onClick) implements Serializable {}

    /** What the title links to. */
    private interface Link extends Serializable {
        Component create(String id, IModel<String> text);

        default void detach() {}
    }

    /** No link: the title as text. */
    private record NoLink() implements Link {
        @Override public Component create(String id, IModel<String> text) { return new Label(id, text).setRenderBodyOnly(true); }
    }

    private record UrlLink(IModel<String> url) implements Link {
        @Override public Component create(String id, IModel<String> text) {
            IModel<String> href = () -> {
                String value = url.getObject();
                return value != null && value.startsWith("/") && !value.startsWith("//")
                        ? RequestCycle.get().getRequest().getContextPath() + value : value;
            };
            return new ExternalLink(id, href, text);
        }
        @Override public void detach() { url.detach(); }
    }

    private record PageLink(Class<? extends Page> page, PageParameters parameters) implements Link {
        @Override public Component create(String id, IModel<String> text) {
            return new BookmarkablePageLink<Void>(id, page, parameters).setBody(text);
        }
    }

    private record AjaxClick(SerializableConsumer<AjaxRequestTarget> onClick) implements Link {
        @Override public Component create(String id, IModel<String> text) {
            return new AjaxLink<Void>(id) {
                @Override public void onClick(AjaxRequestTarget target) { AjaxClick.this.onClick.accept(target); }
            }.setBody(text);
        }
    }
}

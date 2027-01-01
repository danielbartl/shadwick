package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.MessageBehavior;
import dev.jbaby.shadwick.behaviors.MessageListBehavior;
import dev.jbaby.shadwick.behaviors.SkeletonBehavior;
import dev.jbaby.shadwick.util.ComponentIds;
import dev.jbaby.shadwick.util.SerializableBiFunction;
import dev.jbaby.shadwick.util.SerializableFunction;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.StringResourceModel;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A list of messages, as Wicket Oat's {@code OatMessageList}: comments on a ticket, or a conversation with an
 * assistant. Each message shows its author's avatar and name, its time and its text:
 * <pre>{@code
 * add(new SwMessageList<>("comments", commentsModel, Comment::author, Comment::text, Comment::at));
 * }</pre>
 * The messages are shown in the order given, read once per request, in a native {@code <ol>}. The text is escaped and
 * keeps its line breaks; {@link #setContent} replaces it with a component of your own, for example Markdown your
 * application renders. Times are any {@code java.time} value, shown in the user's locale in a {@code <time>} element.
 * <p>
 * {@link #setPresentation} chooses a comment thread (the default) or a chat, where {@link #setMine} marks the reader's
 * own messages as bubbles at the end. {@link #setPending} shows a turn that waits for an answer the application is
 * generating in the background, and {@link #refresh} shows new messages after an Ajax request. A polite status beside
 * the list announces each new message that isn't the reader's own, found by its {@link #setRowKey row key}, and the
 * newest message is scrolled into view while the reader is at the end. Pair it with an {@link SwMessageInput}.
 *
 * @param <T> the message type
 */
public class SwMessageList<T> extends Panel {
    public static final String CONTENT_ID = "content";
    public static final String ACTIONS_ID = "actions";
    private static final Pattern SCHEME = Pattern.compile("([a-zA-Z][a-zA-Z0-9+.-]*):");
    private static final Set<String> LINK_SCHEMES = Set.of("http", "https", "mailto");

    private final IModel<? extends List<T>> messages;
    private final IModel<List<T>> loaded;
    private final SerializableFunction<T, String> author;
    private final SerializableFunction<T, ?> text;
    private final SerializableFunction<T, ? extends TemporalAccessor> time;
    private final MessageListBehavior listBehavior = new MessageListBehavior();
    private final WebMarkupContainer list = new WebMarkupContainer("list");
    private final WebMarkupContainer status = new WebMarkupContainer("status");
    private SerializableFunction<T, String> avatar;
    private ZoneId timeZone = ZoneOffset.UTC;
    private SerializableFunction<T, Boolean> mine;
    private SerializableFunction<T, MessageBehavior.Variant> variant;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> content;
    private SerializableFunction<T, ? extends List<MessageSource>> sources;
    private SerializableBiFunction<String, IModel<T>, ? extends Component> actions;
    private SerializableFunction<T, ?> rowKey;
    private IModel<Boolean> pending;
    private IModel<String> pendingAuthor;
    private Duration pendingInterval = Duration.ofSeconds(1);
    private transient Boolean pendingSnapshot;

    /**
     * @param messages the messages, in the order to show them; {@code null} counts as none
     * @param author a message's author, shown by name and initials
     * @param text a message's text
     * @param time when a message was written, or {@code null} to leave it out
     */
    public SwMessageList(String id, IModel<? extends List<T>> messages, SerializableFunction<T, String> author,
                         SerializableFunction<T, ?> text, SerializableFunction<T, ? extends TemporalAccessor> time) {
        super(id);
        this.messages = Objects.requireNonNull(messages);
        this.author = Objects.requireNonNull(author);
        this.text = Objects.requireNonNull(text);
        this.time = Objects.requireNonNull(time);
        this.loaded = LoadableDetachableModel.of(() -> {
            List<T> rows = messages.getObject();
            return rows != null ? List.copyOf(rows) : List.of();
        });
        setOutputMarkupId(true);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addList();
        addStatus();
    }

    /** An image URL for a message's avatar, instead of the author's initials; {@code null} keeps them. */
    public SwMessageList<T> setAvatar(SerializableFunction<T, String> imageUrl) { this.avatar = imageUrl; return this; }

    /** The time zone that instants are shown in; UTC by default. Dates and local times are shown as they are. */
    public SwMessageList<T> setTimeZone(ZoneId timeZone) { this.timeZone = Objects.requireNonNull(timeZone); return this; }

    /** A comment thread (the default) or a chat. */
    public SwMessageList<T> setPresentation(MessageListBehavior.Presentation presentation) {
        listBehavior.setPresentation(presentation);
        return this;
    }

    public MessageListBehavior.Presentation getPresentation() { return listBehavior.getPresentation(); }

    /** Which messages the reader wrote: in a chat they are bubbles at the end, and they are never announced. */
    public SwMessageList<T> setMine(SerializableFunction<T, Boolean> mine) { this.mine = mine; return this; }

    /** A message's look, e.g. {@code ERROR} for an answer that failed; it then starts with "Error" for screen readers. */
    public SwMessageList<T> setVariant(SerializableFunction<T, MessageBehavior.Variant> variant) { this.variant = variant; return this; }

    /**
     * A component instead of a message's escaped text, e.g. Markdown that your application renders and sanitises: a
     * {@code Label}, {@code Panel} or {@code Fragment}, as the slot has no tag of its own. The factory gets the id to use
     * ({@link #CONTENT_ID}) and the message's model.
     */
    public SwMessageList<T> setContent(SerializableBiFunction<String, IModel<T>, ? extends Component> content) { this.content = content; return this; }

    /** Links under a message, such as the articles an answer was taken from; an empty list shows none. */
    public SwMessageList<T> setSources(SerializableFunction<T, ? extends List<MessageSource>> sources) { this.sources = sources; return this; }

    /**
     * Content under a message, such as an action card or a Retry button: a {@code Panel} or {@code Fragment}, as the
     * slot has no tag of its own. The factory gets the id ({@link #ACTIONS_ID}); for a message without actions, return
     * an invisible component.
     */
    public SwMessageList<T> setActions(SerializableBiFunction<String, IModel<T>, ? extends Component> actions) { this.actions = actions; return this; }

    /**
     * A stable, unique and serializable key per message, such as its id, so that only new messages are announced after
     * {@link #refresh}, and the models the content and actions slots get find their message by it even when the list
     * has changed since (they read {@code null} once it's gone). By default a message's position, which suits a
     * conversation that only grows at the end.
     */
    public SwMessageList<T> setRowKey(SerializableFunction<T, ?> rowKey) { this.rowKey = Objects.requireNonNull(rowKey); return this; }

    /**
     * While this is true, a last turn shows that an answer is being written. Make it true when your application starts
     * the work in the background (Shadwick starts no threads) and false when the answer is among the messages: the list
     * checks every {@link #setPendingInterval interval} and then shows it. Without JavaScript, a link checks again.
     */
    public SwMessageList<T> setPending(IModel<Boolean> pending) { this.pending = pending; pendingSnapshot = null; return this; }

    /** Whose answer the pending turn waits for; "Assistant" by default. */
    public SwMessageList<T> setPendingAuthor(String author) { return setPendingAuthor(Model.of(author)); }
    public SwMessageList<T> setPendingAuthor(IModel<String> author) { this.pendingAuthor = author; return this; }

    /** How often the pending turn checks for the answer; one second by default. */
    public SwMessageList<T> setPendingInterval(Duration interval) {
        if (interval == null || interval.toMillis() < 1) throw new IllegalArgumentException("The interval must be at least 1ms");
        this.pendingInterval = interval;
        return this;
    }

    /** Whether the pending turn shows now: the pending model, read once per request. */
    public boolean isPending() {
        if (pendingSnapshot == null) pendingSnapshot = pending != null && Boolean.TRUE.equals(pending.getObject());
        return pendingSnapshot;
    }

    /**
     * Shows the current messages after an Ajax request. Only the messages are replaced, so the status that announces
     * new ones stays in place, which screen readers follow most reliably; {@code target.add(list)} works too.
     */
    public void refresh(AjaxRequestTarget target) { target.add(list); }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(JavaScriptHeaderItem.forReference(Shadwick.SHADWICK_JS));
    }

    @Override
    protected void onDetach() {
        pendingSnapshot = null;
        loaded.detach();
        messages.detach();
        if (pending != null) pending.detach();
        if (pendingAuthor != null) pendingAuthor.detach();
        super.onDetach();
    }

    private void addList() {
        list.setOutputMarkupId(true);
        list.add(listBehavior);
        list.add(AttributeModifier.replace("data-sw-status", (IModel<String>) status::getMarkupId));
        list.add(new ListView<T>("rows", loaded) {
            @Override protected IModel<T> getListItemModel(IModel<? extends List<T>> rows, int index) {
                return new ListRowModel<>(rows, index, rowKey);
            }

            @Override protected void populateItem(ListItem<T> row) {
                populateMessage(row);
            }
        });
        list.add(newPendingTurn());
        add(list);
    }

    private void addStatus() {
        status.setOutputMarkupId(true);
        add(status);
    }

    private void populateMessage(ListItem<T> row) {
        T message = row.getModelObject();
        MessageBehavior.Variant look = variant == null ? null : variant.apply(message);
        boolean own = mine != null && Boolean.TRUE.equals(mine.apply(message));
        row.add(new MessageBehavior().setVariant(look == null ? MessageBehavior.Variant.DEFAULT : look).setMine(own));
        Object key = rowKey == null ? row.getIndex() : rowKey.apply(message);
        row.add(AttributeModifier.replace("data-sw-message-key", String.valueOf(key)));

        String name = author.apply(message);
        String image = avatar == null ? null : avatar.apply(message);
        row.add(newAvatar(name, image));
        row.add(new Label("author", name));
        row.add(newTime(message));
        row.add(new Label("errorLabel", new StringResourceModel("SwMessageList.error", this).setDefaultValue("Error")
                .map(label -> label + ": ")).setVisible(look == MessageBehavior.Variant.ERROR));
        row.add(content == null ? new Label(CONTENT_ID, text(text.apply(message)))
                : ComponentIds.fromFactory(content.apply(CONTENT_ID, row.getModel()), CONTENT_ID, "A message's content"));
        row.add(newSources(message));
        WebMarkupContainer actionArea = new WebMarkupContainer("actionArea") {
            @Override protected void onConfigure() {
                super.onConfigure();
                Component slot = get(ACTIONS_ID);
                slot.configure();
                setVisible(actions != null && slot.isVisible());
            }
        };
        actionArea.add(actions == null ? new WebMarkupContainer(ACTIONS_ID)
                : ComponentIds.fromFactory(actions.apply(ACTIONS_ID, row.getModel()), ACTIONS_ID, "A message's actions"));
        row.add(actionArea);
    }

    private static Component newAvatar(String name, String image) {
        return new SwAvatar("avatar", image == null ? null : Model.of(image), Model.of(SwAvatar.initialsOf(name)),
                SwAvatar.Size.SMALL);
    }

    private Component newTime(T message) {
        TemporalAccessor when = time.apply(message);
        Label label = new Label("time", when == null ? "" : DisplayValues.temporal(when, getLocale(), timeZone));
        label.setVisible(when != null);
        if (when != null) label.add(AttributeModifier.replace("datetime", DisplayValues.datetime(when)));
        return label;
    }

    private Component newSources(T message) {
        List<MessageSource> links = sources == null ? null : sources.apply(message);
        List<MessageSource> shown = links == null ? List.of() : List.copyOf(links);
        WebMarkupContainer area = new WebMarkupContainer("sources");
        area.setVisible(!shown.isEmpty());
        area.add(new Label("sourcesLabel", new StringResourceModel("SwMessageList.sources", this).setDefaultValue("Sources")));
        area.add(new ListView<>("source", shown) {
            @Override protected void populateItem(ListItem<MessageSource> item) {
                MessageSource source = item.getModelObject();
                item.add(new SourceLink("link", href(source.url()), source.label()));
            }
        });
        return area;
    }

    // A source with an address is a link, one without (or with one that isn't allowed) its label as plain text
    private static final class SourceLink extends ExternalLink {
        SourceLink(String id, String href, String label) {
            super(id, Model.of(href), Model.of(label));
        }

        @Override
        protected void onComponentTag(ComponentTag tag) {
            super.onComponentTag(tag);
            if (getDefaultModelObject() == null) tag.setName("span");
        }
    }

    // Sources often come from generated text: only web and mail links become links, so a javascript: or data: URL
    // can't run in the page
    private static String href(String url) {
        if (url == null || !isWebOrMail(url)) return null;
        return ContextUrls.href(url);
    }

    private static boolean isWebOrMail(String url) {
        // Browsers ignore tabs and line breaks in a URL, and spaces around it
        Matcher scheme = SCHEME.matcher(url.strip().replaceAll("[\\t\\n\\r]", ""));
        return !scheme.lookingAt() || LINK_SCHEMES.contains(scheme.group(1).toLowerCase(Locale.ROOT));
    }

    private Component newPendingTurn() {
        WebMarkupContainer turn = new WebMarkupContainer("pending") {
            @Override protected void onConfigure() {
                super.onConfigure();
                setVisible(isPending());
            }

            @Override protected void onBeforeRender() {
                // A lazy-load panel loads once: every new wait gets a fresh one, with its skeleton and timer.
                if (get("answer") instanceof SwMessageList<?>.PendingAnswer answer && answer.isAnswered()) addOrReplace(new PendingAnswer("answer"));
                super.onBeforeRender();
            }
        };
        turn.add(new MessageBehavior());
        IModel<String> name = () -> {
            String value = pendingAuthor == null ? null : wrap(pendingAuthor).getObject();
            return value != null && !value.isBlank() ? value
                    : getString("SwMessageList.assistant", null, "Assistant");
        };
        turn.add(new SwAvatar("avatar", null, name.map(SwAvatar::initialsOf), SwAvatar.Size.SMALL));
        turn.add(new Label("author", name));
        turn.add(new PendingAnswer("answer"));
        return turn;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    /** Waits for the pending model to turn false, then shows the list again with the answer among the messages. */
    private final class PendingAnswer extends SwLazyLoadPanel<Component> {
        PendingAnswer(String id) {
            super(id);
            setPlaceholder(SkeletonBehavior.Shape.LINE, 2);
            setLoadingLabel(new StringResourceModel("SwMessageList.pending", SwMessageList.this).setDefaultValue("Writing a reply…"));
        }

        private boolean answered;

        boolean isAnswered() { return answered; }

        @Override protected boolean isContentReady() { return !isPending(); }

        @Override public Duration getUpdateInterval() { return pendingInterval; }

        @Override public Component getLazyLoadComponent(String id) { return new WebMarkupContainer(id); }

        @Override protected void onContentLoaded(Component loadedContent, Optional<AjaxRequestTarget> target) {
            super.onContentLoaded(loadedContent, target);
            answered = true;
            target.ifPresent(SwMessageList.this::refresh);
        }

        @Override protected void onComponentTag(ComponentTag tag) {
            super.onComponentTag(tag);
            tag.append("class", "sw-message-pending", " ");
        }
    }
}

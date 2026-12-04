package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.AlertBehavior;
import dev.jbaby.shadwick.components.form.NotShownInlineFilter;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.MetaDataKey;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.event.IEvent;
import org.apache.wicket.feedback.FeedbackMessage;
import org.apache.wicket.feedback.FencedFeedbackPanel;
import org.apache.wicket.feedback.IFeedbackMessageFilter;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.panel.FeedbackPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.markup.head.IHeaderResponse;
import dev.jbaby.shadwick.Shadwick;

/**
 * A {@link FeedbackPanel} that renders each message as a Shadwick alert: destructive for errors,
 * default otherwise. The data-level attribute preserves the feedback level. Filters work as with
 * any {@code FeedbackPanel}; by default it leaves out errors Shadwick form fields already show inline
 * ({@link NotShownInlineFilter}).
 * <p>
 * Like Wicket's {@link FencedFeedbackPanel}, which it extends, it can show the messages
 * of one container only, its fence: {@code new SwFeedbackPanel("formFeedback", form)}
 * shows those reported by the form and the components in it, such as the form's own
 * errors from {@code form.error(...)}, next to the form. Then a panel without a fence and
 * {@code Sw.Behaviors.feedbackToasts()} leave them out, so each message shows once.
 * That holds for a panel without a fence that has a filter too, as in Wicket: to show the
 * messages of one component inside a fence, fence that component instead of filtering by
 * it, {@code new SwFeedbackPanel("nameFeedback", name)}. The fence is set when the panel
 * is created, so it holds while the panel is hidden too.
 * <p>
 * During an Ajax request it adds itself to the response whenever it has messages to
 * show, or still shows messages from an earlier request, so there's no need to call
 * {@code target.add(feedbackPanel)}.
 *
 * <pre>
 * &lt;div wicket:id="feedback"&gt;&lt;/div&gt;
 * </pre>
 */
public class SwFeedbackPanel extends FencedFeedbackPanel {

    // Wicket's own fence mark is private, so the toasts can't see it
    private static final MetaDataKey<Integer> FENCE = new MetaDataKey<>() {
    };

    private final Component fence;
    private boolean showingMessages;

    /** A panel for the messages of the whole page, other than those a panel with a fence shows. */
    public SwFeedbackPanel(String id) {
        this(id, (Component) null);
    }

    /**
     * A panel for the messages of the whole page that {@code filter} accepts, other than
     * those a panel with a fence shows.
     *
     * @param filter the messages to show, or {@code null} for all messages
     */
    public SwFeedbackPanel(String id, IFeedbackMessageFilter filter) {
        this(id, null, filter);
    }

    /**
     * A panel for the messages of {@code fence} and the components in it.
     *
     * @param fence the container, or {@code null} for the whole page
     */
    public SwFeedbackPanel(String id, Component fence) {
        this(id, fence, new NotShownInlineFilter());
    }

    /**
     * @param fence the container whose messages to show, or {@code null} for the whole page
     * @param filter the messages to show, or {@code null} for all messages
     */
    public SwFeedbackPanel(String id, Component fence, IFeedbackMessageFilter filter) {
        super(id, fence, filter);
        this.fence = fence;
        if (fence != null) {
            countFence(1);
        }
        setOutputMarkupId(true);
        add(AttributeModifier.append("class", "sw-feedback"));
    }

    /**
     * Whether a {@code SwFeedbackPanel} shows the messages of this component and the
     * components in it, so other feedback leaves them out.
     */
    public static boolean isFence(Component component) {
        return component.getMetaData(FENCE) != null;
    }

    private void countFence(int change) {
        Integer count = fence.getMetaData(FENCE);
        int changed = (count == null ? 0 : count) + change;
        fence.setMetaData(FENCE, changed > 0 ? changed : null);
    }

    @Override
    protected void onRemove() {
        super.onRemove();
        if (fence != null) {
            countFence(-1);
        }
    }

    @Override
    protected void onReAdd() {
        if (fence != null) {
            countFence(1);
        }
        super.onReAdd();
    }

    @Override
    protected ListItem<FeedbackMessage> newMessageItem(int index, IModel<FeedbackMessage> itemModel) {
        ListItem<FeedbackMessage> item = super.newMessageItem(index, itemModel);
        FeedbackMessage message = itemModel.getObject();
        item.add(new AlertBehavior(getVariant(message)));
        item.add(AttributeModifier.replace("data-level", message.getLevelAsString().toLowerCase(java.util.Locale.ROOT)));
        return item;
    }

    /**
     * The alert variant a message shows in: errors (and fatal ones) destructive, warnings, successes and infos in their
     * status colours, anything else (debug) plain. Override to show a level differently, as with Wicket's getCSSClass.
     */
    protected AlertBehavior.Variant getVariant(FeedbackMessage message) {
        if (message.isError()) {
            return AlertBehavior.Variant.DESTRUCTIVE;
        }
        return switch (message.getLevel()) {
            case FeedbackMessage.WARNING -> AlertBehavior.Variant.WARNING;
            case FeedbackMessage.SUCCESS -> AlertBehavior.Variant.SUCCESS;
            case FeedbackMessage.INFO -> AlertBehavior.Variant.INFO;
            default -> AlertBehavior.Variant.DEFAULT;
        };
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        Shadwick.renderResources(response);
    }

    @Override
    protected void onBeforeRender() {
        super.onBeforeRender();
        showingMessages = anyMessage();
    }

    @Override
    public void onEvent(IEvent<?> event) {
        super.onEvent(event);
        // Wicket broadcasts the AjaxRequestTarget to every component before responding
        if (event.getPayload() instanceof AjaxRequestTarget target
                && isVisibleInHierarchy()
                && (showingMessages || anyMessage())) {
            target.add(this);
        }
    }
}

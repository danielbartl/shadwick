package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.MessageBehavior;
import dev.jbaby.shadwick.behaviors.MessageListBehavior;
import dev.jbaby.shadwick.components.SwAvatar;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwItem;
import dev.jbaby.shadwick.components.SwMessageInput;
import dev.jbaby.shadwick.components.SwMessageList;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.PackageResourceReference;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Messages: a ticket's comments as a thread with a comment box, and a conversation with a scripted assistant as a chat
 * that waits for answers, shows sources, a failed answer and an action card. Your own markup at the end.
 */
public class MessagesPage extends BasePage {

    record Comment(long id, String author, String text, Instant at, boolean mine) implements Serializable {}

    static final String ME = "Ada Lovelace";

    private final ArrayList<Comment> comments = new ArrayList<>(List.of(
            new Comment(1, "Grace Hopper", "The customer can't sign in since this morning. I sent a reset link.",
                    Instant.parse("2026-11-30T08:12:00Z"), false),
            new Comment(2, "Alan Turing", "Their SSO certificate expired at midnight.\nI renewed it; can you ask them to try again?",
                    Instant.parse("2026-11-30T08:40:00Z"), false),
            new Comment(3, ME, "Asked them. Waiting for an answer.", Instant.parse("2026-11-30T09:05:00Z"), true)));
    private final String conversationId = UUID.randomUUID().toString();
    private SwMessageInput reply;

    public MessagesPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(Sw.Behaviors.toasts());
        addComments();
        addAssistant();
        addOwnMarkup();
    }

    private void addComments() {
        SwMessageList<Comment> thread = new SwMessageList<>("comments", (IModel<List<Comment>>) () -> comments,
                Comment::author, Comment::text, Comment::at)
                .setRowKey(Comment::id)
                .setMine(Comment::mine)
                .setAvatar(comment -> comment.author().equals("Grace Hopper") ? avatarUrl() : null);
        add(thread);
        // A blank comment is refused with a reason, and so is one that shares a password
        reply = new SwMessageInput("reply", this::postComment)
                .setRequired(true)
                .setPlaceholder("Write a comment…")
                .setMaxLength(2000)
                .setUpdates(thread);
        add(reply);
    }

    private void postComment(String text) {
        if (text.toLowerCase(Locale.ROOT).contains("password:")) {
            reply.reject("Don’t post passwords in comments. Send them through the password manager.");
        } else {
            comments.add(new Comment(comments.size() + 1L, ME, text, Instant.now(), true));
        }
    }

    private void addAssistant() {
        IModel<List<FakeAssistant.Turn>> turns = LoadableDetachableModel.of(() -> conversation().turns());
        SwMessageList<FakeAssistant.Turn> chat = new SwMessageList<>("conversation", turns,
                FakeAssistant.Turn::author, FakeAssistant.Turn::text, FakeAssistant.Turn::at);
        chat.setPresentation(MessageListBehavior.Presentation.CHAT)
                .setRowKey(FakeAssistant.Turn::id)
                .setMine(FakeAssistant.Turn::mine)
                .setVariant(turn -> turn.failed() ? MessageBehavior.Variant.ERROR : MessageBehavior.Variant.DEFAULT)
                .setSources(FakeAssistant.Turn::sources)
                .setActions((id, turn) -> newTurnActions(id, turn, chat))
                .setPending(() -> conversation().answering())
                .setPendingAuthor(FakeAssistant.NAME)
                .setPendingInterval(Duration.ofMillis(250));
        add(chat);
        add(new SwMessageInput("ask", text -> conversation().ask(text))
                .setLabel("Ask the assistant")
                .setPlaceholder("Ask a question…")
                .setEnterSends(true)
                .setUpdates(chat));
    }

    private Component newTurnActions(String id, IModel<FakeAssistant.Turn> turn, SwMessageList<?> chat) {
        FakeAssistant.Turn current = turn.getObject();
        if (current.failed()) {
            long failed = current.id();
            Fragment retry = new Fragment(id, "retryActions", this);
            retry.add(SwButton.onClick("retry", "Try again", target -> {
                conversation().retry(failed);
                chat.refresh(target);
            }).setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.SMALL));
            return retry;
        }
        if (current.ticketDraft()) {
            Fragment draft = new Fragment(id, "ticketDraft", this);
            draft.add(new SwItem("item", "Customer can't sign in")
                    .setDescription("Support inbox, normal priority: " + current.question())
                    .setIcon("ticket")
                    .setVariant(ItemBehavior.Variant.OUTLINE)
                    .setSize(ItemBehavior.Size.SMALL)
                    .addAction("Create ticket", target -> createTicket(target, chat)));
            return draft;
        }
        return new WebMarkupContainer(id).setVisible(false);
    }

    private void createTicket(AjaxRequestTarget target, SwMessageList<?> chat) {
        conversation().note("Created ticket #1043. I’ll tell you when the customer answers.");
        chat.refresh(target);
        Sw.toast(target, "Ticket #1043 created");
    }

    private void addOwnMarkup() {
        WebMarkupContainer list = new WebMarkupContainer("ownList");
        list.add(Sw.Behaviors.messageList());
        WebMarkupContainer message = new WebMarkupContainer("ownMessage");
        message.add(Sw.Behaviors.message());
        message.add(new SwAvatar("ownAvatar", null, Model.of("RB"), SwAvatar.Size.SMALL));
        list.add(message);
        WebMarkupContainer error = new WebMarkupContainer("ownError");
        error.add(Sw.Behaviors.message().setVariant(MessageBehavior.Variant.ERROR));
        error.add(new SwAvatar("ownErrorAvatar", null, Model.of("RB"), SwAvatar.Size.SMALL));
        list.add(error);
        add(list);
    }

    @Override
    protected String getTitle() {
        return "Messages";
    }

    private FakeAssistant.Conversation conversation() {
        return FakeAssistant.conversation(conversationId);
    }

    private String avatarUrl() {
        return urlFor(new PackageResourceReference(MessagesPage.class, "avatar.svg"), null).toString();
    }
}

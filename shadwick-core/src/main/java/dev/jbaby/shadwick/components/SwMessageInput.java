package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.components.form.SwTextArea;
import dev.jbaby.shadwick.util.SerializableConsumer;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.validation.validator.StringValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A box for writing a message and a Send button, e.g. under an {@link SwMessageList}, as Wicket Oat's
 * {@code OatMessageInput}:
 * <pre>{@code
 * add(new SwMessageInput("reply", text -> comments.add(ticket, currentUser(), text)).setUpdates(commentList));
 * }</pre>
 * {@code onSend} gets the text, stripped of surrounding blank space; a blank message isn't sent. The form also posts
 * without JavaScript, and the page then shows the new message. With Ajax the box is emptied and keeps the focus, the
 * {@link #setUpdates} components are shown again (an {@code SwMessageList} with {@link SwMessageList#refresh}, so the
 * reader hears new messages) and {@link #onSent} runs, e.g. for a toast.
 * <p>
 * Ctrl+Enter (Cmd+Enter on a Mac) sends. {@link #setEnterSends(boolean) setEnterSends(true)} makes Enter alone send, as
 * in a chat, with Shift+Enter for a new line; by default Enter adds a line, as in a comment box. The box is named
 * "Message" for screen readers ({@code SwMessageInput.label}), with the {@code .placeholder} and {@code .send}
 * resources as its other texts.
 */
public class SwMessageInput extends Panel {
    private final SerializableConsumer<String> onSend;
    private final IModel<String> text = new Model<>();
    private final Form<Void> form;
    private final SwTextArea<String> box;
    private final List<Component> updates = new ArrayList<>();
    private boolean enterSends;

    public SwMessageInput(String id, SerializableConsumer<String> onSend) {
        super(id);
        this.onSend = Objects.requireNonNull(onSend);
        this.form = new Form<>("form") {
            @Override protected void onSubmit() {
                sendMessage();
            }
        };
        this.box = new SwTextArea<>("text",
                new StringResourceModel("SwMessageInput.label", this).setDefaultValue("Message"), text);
        box.setPlaceholder(new StringResourceModel("SwMessageInput.placeholder", this).setDefaultValue("Write a message…"));
        box.addToInput(AttributeModifier.replace("rows", "3"));
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        form.setOutputMarkupId(true);
        form.add(AttributeModifier.replace("data-sw-enter-sends", (IModel<String>) () -> enterSends ? "true" : null));
        box.getInput().setOutputMarkupId(true);
        form.add(box);
        form.add(new SendButton("send"));
        add(form);
    }

    /** Components to show again after a message is sent over Ajax, usually the {@link SwMessageList}. */
    public SwMessageInput setUpdates(Component... components) {
        for (Component component : components) updates.add(Objects.requireNonNull(component));
        return this;
    }

    /** Whether Enter alone sends (Shift+Enter adds a line), as in a chat; off by default, as in a comment box. */
    public SwMessageInput setEnterSends(boolean enterSends) { this.enterSends = enterSends; return this; }

    public SwMessageInput setLabel(String label) { return setLabel(Model.of(label)); }
    public SwMessageInput setLabel(IModel<String> label) { box.setLabel(label); return this; }

    public SwMessageInput setPlaceholder(String placeholder) { return setPlaceholder(Model.of(placeholder)); }
    public SwMessageInput setPlaceholder(IModel<String> placeholder) { box.setPlaceholder(placeholder); return this; }

    /** The longest message, in characters: the box stops there and the server refuses longer text. */
    public SwMessageInput setMaxLength(int maxLength) {
        if (maxLength < 1) throw new IllegalArgumentException("A maximum length is at least 1, not " + maxLength);
        box.addValidator(StringValidator.maximumLength(maxLength));
        box.addToInput(AttributeModifier.replace("maxlength", String.valueOf(maxLength)));
        return this;
    }

    /** The text box, e.g. for a test or another behavior. */
    public SwTextArea<String> getBox() { return box; }

    /** Runs after a message was sent over Ajax and the updates were added, e.g. to show a toast. */
    protected void onSent(AjaxRequestTarget target) {
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(JavaScriptHeaderItem.forReference(dev.jbaby.shadwick.Shadwick.SHADWICK_JS));
    }

    @Override
    protected void onDetach() {
        text.detach();
        super.onDetach();
    }

    private void sendMessage() {
        String message = text.getObject() == null ? "" : text.getObject().strip();
        if (!message.isEmpty()) onSend.accept(message);
        text.setObject(null);
    }

    private final class SendButton extends SwSubmitButton {
        SendButton(String id) {
            super(id, new StringResourceModel("SwMessageInput.send", SwMessageInput.this).setDefaultValue("Send"));
            setBusyIndicator(true);
        }

        @Override
        protected void onAfterSubmit(AjaxRequestTarget target) {
            super.onAfterSubmit(target);
            target.add(box.getInput());
            target.focusComponent(box.getInput());
            for (Component update : updates) {
                if (update instanceof SwMessageList<?> list) list.refresh(target);
                else target.add(update);
            }
            onSent(target);
        }
    }
}

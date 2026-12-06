package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.MessageBehavior;
import dev.jbaby.shadwick.behaviors.MessageListBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class MessageComponentsTest {
    WicketTester tester;

    record Note(long id, String author, String text, Instant at, boolean mine, boolean failed) implements Serializable {}

    static final List<Note> NOTES = new ArrayList<>();
    static final List<String> SENT = new ArrayList<>();
    static boolean pending;

    @BeforeEach void before() {
        NOTES.clear();
        NOTES.add(new Note(7, "Grace Hopper", "First line\nsecond <line>", Instant.parse("2026-11-30T08:12:00Z"), false, false));
        NOTES.add(new Note(9, "Ada Lovelace", "Thanks!", null, true, false));
        SENT.clear();
        pending = false;
        tester = new WicketTester(new MockApplication() {
            @Override protected void init() { super.init(); Shadwick.install(this); getCspSettings().blocking().strict(); }
        });
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    String html() { return tester.getLastResponseAsString(); }

    static SwMessageList<Note> list() {
        return new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text, Note::at);
    }

    void render(SwMessageList<?> list) { tester.startComponentInPage(list, Markup.of("<div wicket:id='list'></div>")); }

    static List<TagTester> tags(String html, String cssClass) {
        return TagTester.createTagsByAttribute(html, "class", cssClass, false);
    }

    @Test void rendersAThreadOfMessagesInAnOrderedList() {
        render(list());
        var list = TagTester.createTagByName(html(), "ol");
        assertThat(list.getAttribute("class")).isEqualTo("sw-message-list");
        assertThat(list.getAttribute("data-presentation")).isNull();
        var messages = tags(html(), "sw-message");
        assertThat(messages).hasSize(2);
        assertThat(messages).extracting(tag -> tag.getAttribute("data-sw-message-key")).containsExactly("0", "1");
        assertThat(messages).allSatisfy(tag -> {
            assertThat(tag.getName()).isEqualTo("li");
            assertThat(tag.getAttribute("data-variant")).isNull();
            assertThat(tag.getAttribute("data-mine")).isNull();
        });
        assertThat(tags(html(), "sw-message-author")).extracting(TagTester::getValue).containsExactly("Grace Hopper", "Ada Lovelace");
        assertThat(tags(html(), "sw-message-content").get(0).getValue()).contains("First line\nsecond &lt;line&gt;");
        var times = TagTester.createTagsByAttribute(html(), "class", "sw-message-time", false);
        assertThat(times).hasSize(1);
        assertThat(times.get(0).getAttribute("datetime")).isEqualTo("2026-11-30T08:12Z");
        assertThat(times.get(0).getValue()).contains("2026").contains("8:12");
        assertThat(html()).contains("GH").contains("AL")
                .doesNotContain("sw-message-sources", "sw-message-actions", "data-sw-pending", "sw-message-error-label");
    }

    @Test void theStatusSitsOutsideTheReplacedList() {
        render(list());
        var status = TagTester.createTagByAttribute(html(), "class", "sw-message-list-status");
        assertThat(status.getAttribute("role")).isEqualTo("status");
        var list = TagTester.createTagByName(html(), "ol");
        assertThat(list.getAttribute("data-sw-status")).isEqualTo(status.getAttribute("id"));
        assertThat(list.getAttribute("id")).isNotBlank();
        assertThat(html().indexOf("sw-message-list-status")).isGreaterThan(html().indexOf("</ol>"));
    }

    @Test void aChatMarksMyMessagesAndErrors() {
        NOTES.add(new Note(11, "Assistant", "No answer", Instant.parse("2026-11-30T09:00:00Z"), false, true));
        render(list().setPresentation(MessageListBehavior.Presentation.CHAT).setMine(Note::mine)
                .setVariant(note -> note.failed() ? MessageBehavior.Variant.ERROR : null));
        assertThat(TagTester.createTagByName(html(), "ol").getAttribute("data-presentation")).isEqualTo("chat");
        var messages = tags(html(), "sw-message");
        assertThat(messages).extracting(tag -> tag.getAttribute("data-mine")).containsExactly(null, "true", null);
        assertThat(messages).extracting(tag -> tag.getAttribute("data-variant")).containsExactly(null, null, "error");
        var labels = tags(html(), "sw-message-error-label");
        assertThat(labels).hasSize(1);
        assertThat(labels.get(0).getValue()).isEqualTo("Error: ");
    }

    @Test void showsImageAvatarsAndInstantsInTheChosenZone() {
        render(list().setAvatar(note -> note.mine() ? "/me.png" : null).setTimeZone(ZoneId.of("Europe/Vienna")));
        assertThat(html()).containsPattern("<img[^>]+src=\"/me.png\"");
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-message-time").getValue()).contains("9:12");
    }

    @Test void datesAndBlankTimesAreShownAsTheyAre() {
        SwMessageList<Note> list = new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text,
                note -> note.at() == null ? null : LocalDate.of(2026, 11, 30));
        render(list);
        var time = TagTester.createTagByAttribute(html(), "class", "sw-message-time");
        assertThat(time.getAttribute("datetime")).isEqualTo("2026-11-30");
        assertThat(tags(html(), "sw-message-time")).hasSize(1);
    }

    @Test void sourcesAreLinksUnderTheMessage() {
        render(list().setSources(note -> note.mine() ? List.of()
                : List.of(new MessageSource("Passwords", "/help/passwords"), new MessageSource("SSO", "https://example.com/sso"))));
        var sources = tags(html(), "sw-message-sources");
        assertThat(sources).hasSize(1);
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-message-sources-label").getValue()).isEqualTo("Sources");
        var links = TagTester.createTagsByAttribute(html(), "href", "https://example.com/sso", false);
        assertThat(links).hasSize(1);
        assertThat(links.get(0).getValue()).isEqualTo("SSO");
        assertThat(html()).containsPattern("href=\"[^\"]*/help/passwords\"");
        assertThatNullPointerException().isThrownBy(() -> new MessageSource(null, "/x"));
    }

    @Test void onlyWebAndMailSourcesBecomeLinks() {
        render(list().setSources(note -> List.of(new MessageSource("Script", "javascript:alert(1)"),
                new MessageSource("Hidden", " Java\tScript:alert(1)"), new MessageSource("Data", "data:text/html,x"),
                new MessageSource("Mail", "mailto:help@example.com"), new MessageSource("Page", "help/sso"))));
        assertThat(html()).doesNotContainIgnoringCase("script:").doesNotContain("data:text")
                .contains("href=\"mailto:help@example.com\"", "href=\"help/sso\"");
        var labels = tags(html(), "sw-message-sources").get(0).getValue();
        assertThat(labels).contains(">Script<", ">Hidden<", ">Data<");
    }

    @Test void aRowKeyKeepsTheSlotsOnTheirMessage() {
        var list = list().setRowKey(Note::id)
                .setActions((id, note) -> new org.apache.wicket.ajax.markup.html.AjaxLink<Note>(id, note) {
                    @Override public void onClick(org.apache.wicket.ajax.AjaxRequestTarget target) {
                        SENT.add(getModelObject() == null ? "gone" : "retry " + getModelObject().id());
                    }
                });
        tester.startComponentInPage(list, Markup.of("<div wicket:id='list'></div>"));
        var second = list.get("list:rows:1:actionArea:actions");
        var first = list.get("list:rows:0:actionArea:actions");
        NOTES.add(0, new Note(3, "Alan Turing", "Earlier", null, false, false));
        tester.executeAjaxEvent(second, "click");
        NOTES.removeIf(note -> note.id() == 7);
        tester.executeAjaxEvent(first, "click");
        assertThat(SENT).containsExactly("retry 9", "gone");
    }

    @Test void contentAndActionsAreSlots() {
        render(list()
                .setContent((id, note) -> new Label(id, note.map(n -> "<b>" + n.text().length() + "</b>")).setEscapeModelStrings(false))
                .setActions((id, note) -> note.getObject().mine() ? new WebMarkupContainer(id).setVisible(false)
                        : new Label(id, "Retry")));
        assertThat(html()).contains("<b>24</b>", "<b>7</b>").doesNotContain("First line");
        var actions = tags(html(), "sw-message-actions");
        assertThat(actions).hasSize(1);
        assertThat(actions.get(0).getValue()).contains("Retry");
    }

    @Test void slotFactoriesMustUseTheGivenId() {
        assertThatThrownBy(() -> render(list().setContent((id, note) -> new Label("other", "x"))))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
        tester.destroy();
        before();
        assertThatThrownBy(() -> render(list().setActions((id, note) -> null)))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test void rowKeysComeFromTheMessages() {
        render(list().setRowKey(Note::id));
        assertThat(tags(html(), "sw-message")).extracting(tag -> tag.getAttribute("data-sw-message-key")).containsExactly("7", "9");
    }

    @Test void readsTheMessagesOncePerRequestAndDetachesTheModels() {
        AtomicInteger reads = new AtomicInteger();
        var detached = new AtomicInteger();
        LoadableDetachableModel<List<Note>> messages = new LoadableDetachableModel<>() {
            @Override protected List<Note> load() { reads.incrementAndGet(); return NOTES; }
            @Override protected void onDetach() { detached.incrementAndGet(); }
        };
        IModel<Boolean> waiting = new LoadableDetachableModel<>() {
            @Override protected Boolean load() { return false; }
            @Override protected void onDetach() { detached.incrementAndGet(); }
        };
        render(new SwMessageList<>("list", messages, Note::author, Note::text, Note::at).setPending(waiting));
        assertThat(reads).hasValue(1);
        assertThat(detached.get()).isGreaterThanOrEqualTo(2);
        assertThat(messages.isAttached()).isFalse();
    }

    @Test void readsThePendingModelOncePerRequest() {
        AtomicInteger reads = new AtomicInteger();
        render(list().setPending(() -> { reads.incrementAndGet(); return true; }));
        assertThat(reads).hasValue(1);
        assertThat(html()).contains("data-sw-pending");
    }

    @Test void validatesItsSettings() {
        assertThatIllegalArgumentException().isThrownBy(() -> list().setPendingInterval(java.time.Duration.ZERO));
        assertThatNullPointerException().isThrownBy(() -> list().setRowKey(null));
        assertThatNullPointerException().isThrownBy(() -> list().setTimeZone(null));
        assertThatNullPointerException().isThrownBy(() -> new SwMessageList<Note>("list", null, Note::author, Note::text, Note::at));
    }

    /** A thread with a composer, a pending answer and a button that starts waiting. */
    public static class ConversationPage extends WebPage implements IMarkupResourceStreamProvider {
        final SwMessageList<Note> list;

        public ConversationPage() {
            list = new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text, Note::at)
                    .setPending(() -> pending);
            add(list);
            add(new SwMessageInput("reply", SENT::add).setUpdates(list));
            add(SwButton.onClick("ask", "Ask", target -> { pending = true; list.refresh(target); }));
        }

        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='list'></div><div wicket:id='reply'></div>"
                    + "<button wicket:id='ask'></button></body></html>");
        }
    }

    @Test void thePendingTurnWaitsForTheAnswerAndShowsItInTheList() {
        pending = true;
        ConversationPage page = tester.startPage(ConversationPage.class);
        var turn = TagTester.createTagByAttribute(html(), "data-sw-pending", "true");
        assertThat(turn.getName()).isEqualTo("li");
        assertThat(turn.getAttribute("class")).isEqualTo("sw-message");
        assertThat(turn.getValue()).contains("Assistant", "Writing a reply…", "sw-skeleton");
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-message-pending sw-lazy-load").getAttribute("aria-busy"))
                .isEqualTo("true");

        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());
        assertThat(html()).doesNotContain("Here is the answer");

        NOTES.add(new Note(10, "Assistant", "Here is the answer", Instant.now(), false, false));
        pending = false;
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());
        assertThat(html()).contains("Here is the answer").doesNotContain("data-sw-pending");
        assertThat(html()).contains("id=\"" + ((ConversationPage) tester.getLastRenderedPage()).list.get("list").getMarkupId() + "\"");

        tester.executeAjaxEvent("ask", "click");
        var again = TagTester.createTagByAttribute(html(), "data-sw-pending", "true");
        assertThat(again).isNotNull();
        assertThat(again.getValue()).contains("Writing a reply…");
        assertThat(page).isNotNull();
    }

    @Test void withoutScriptTheLoadLinkChecksAgain() {
        pending = true;
        tester.startPage(ConversationPage.class);
        pending = false;
        NOTES.add(new Note(10, "Assistant", "Late answer", Instant.now(), false, false));
        tester.clickLink("list:list:pending:answer:content:load", false);
        assertThat(html()).contains("Late answer").doesNotContain("data-sw-pending");
    }

    @Test void theComposerSendsTheStrippedTextAndEmptiesTheBox() {
        tester.startPage(ConversationPage.class);
        var box = TagTester.createTagByName(html(), "textarea");
        assertThat(box.getAttribute("rows")).isEqualTo("3");
        assertThat(box.getAttribute("placeholder")).isEqualTo("Write a message…");
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("class")).isEqualTo("sw-message-input");
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("data-sw-enter-sends")).isNull();
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-label sw-field-label").getValue()).isEqualTo("Message");

        FormTester form = tester.newFormTester("reply:form");
        form.setValue("text:input", "  Hello there  \n");
        tester.executeAjaxEvent("reply:form:send", "click");
        assertThat(SENT).containsExactly("Hello there");
        String listId = ((ConversationPage) tester.getLastRenderedPage()).list.get("list").getMarkupId();
        String boxId = ((SwMessageInput) tester.getLastRenderedPage().get("reply")).getBox().getInput().getMarkupId();
        assertThat(html()).contains("id=\"" + listId + "\"", "id=\"" + boxId + "\"")
                .doesNotContain("Hello there").contains("Wicket.Focus.setFocusOnId('" + boxId + "')");

        form = tester.newFormTester("reply:form");
        form.setValue("text:input", "   ");
        tester.executeAjaxEvent("reply:form:send", "click");
        assertThat(SENT).containsExactly("Hello there");
    }

    @Test void theComposerPostsWithoutScript() {
        tester.startPage(ConversationPage.class);
        FormTester form = tester.newFormTester("reply:form");
        form.setValue("text:input", "Native");
        form.submit();
        assertThat(SENT).containsExactly("Native");
    }

    @Test void theComposerHasItsOwnSettings() {
        var composer = new SwMessageInput("reply", SENT::add).setEnterSends(true).setMaxLength(5)
                .setLabel("Ask the assistant").setPlaceholder("Ask…");
        tester.startComponentInPage(composer, Markup.of("<div wicket:id='reply'></div>"));
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("data-sw-enter-sends")).isEqualTo("true");
        var box = TagTester.createTagByName(html(), "textarea");
        assertThat(box.getAttribute("maxlength")).isEqualTo("5");
        assertThat(box.getAttribute("placeholder")).isEqualTo("Ask…");
        assertThat(html()).contains("Ask the assistant");
        assertThatIllegalArgumentException().isThrownBy(() -> composer.setMaxLength(0));
        assertThatNullPointerException().isThrownBy(() -> new SwMessageInput("x", null));
    }

    @Test void theComposerRefusesTooLongMessages() {
        tester.startPage(new ConversationPage() {
            { ((SwMessageInput) get("reply")).setMaxLength(3); }
        });
        FormTester form = tester.newFormTester("reply:form");
        form.setValue("text:input", "Too long");
        tester.executeAjaxEvent("reply:form:send", "click");
        assertThat(SENT).isEmpty();
        assertThat(html()).contains("Shadwick.fieldFeedback(", "longer than the maximum of 3 characters");
    }

    @Test void translatesItsTexts() {
        tester.getSession().setLocale(Locale.GERMAN);
        pending = true;
        tester.startPage(new ConversationPage() {
            { list.setSources(note -> List.of(new MessageSource("Hilfe", "/hilfe")))
                    .setVariant(note -> MessageBehavior.Variant.ERROR); }
        });
        assertThat(html()).contains("Nachricht", "Nachricht schreiben…", "Senden", "Quellen", "Antwort wird geschrieben…",
                "Assistent", "Fehler: ");
    }

    @Test void behaviorsStyleYourOwnMarkup() {
        var list = new WebMarkupContainer("list").add(Sw.Behaviors.messageList().setPresentation(MessageListBehavior.Presentation.CHAT));
        tester.startComponentInPage(list, Markup.of("<ol wicket:id='list' data-presentation='stale'></ol>"));
        assertThat(tester.getTagByWicketId("list").getAttribute("class")).isEqualTo("sw-message-list");
        assertThat(tester.getTagByWicketId("list").getAttribute("data-presentation")).isEqualTo("chat");

        var thread = new WebMarkupContainer("list").add(Sw.Behaviors.messageList());
        tester.startComponentInPage(thread, Markup.of("<ol wicket:id='list' data-presentation='chat'></ol>"));
        assertThat(tester.getTagByWicketId("list").getAttribute("data-presentation")).isNull();

        var message = new WebMarkupContainer("message").add(Sw.Behaviors.message().setMine(true).setVariant(MessageBehavior.Variant.ERROR));
        tester.startComponentInPage(message, Markup.of("<li wicket:id='message'></li>"));
        var tag = tester.getTagByWicketId("message");
        assertThat(tag.getAttribute("class")).isEqualTo("sw-message");
        assertThat(tag.getAttribute("data-mine")).isEqualTo("true");
        assertThat(tag.getAttribute("data-variant")).isEqualTo("error");

        var plain = new WebMarkupContainer("message").add(Sw.Behaviors.message());
        tester.startComponentInPage(plain, Markup.of("<li wicket:id='message' data-mine='true' data-variant='error'></li>"));
        assertThat(tester.getTagByWicketId("message").getAttribute("data-mine")).isNull();
        assertThat(tester.getTagByWicketId("message").getAttribute("data-variant")).isNull();
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.message().setVariant(null));
    }

    @Test void refreshAddsOnlyTheMessages() {
        tester.startPage(ConversationPage.class);
        ConversationPage page = (ConversationPage) tester.getLastRenderedPage();
        AjaxRequestTarget target = new org.apache.wicket.ajax.AjaxRequestHandler(page);
        page.list.refresh(target);
        assertThat(List.<Object>copyOf(target.getComponents())).containsExactly(page.list.get("list"));
    }
}

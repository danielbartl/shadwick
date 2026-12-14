package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.MessageBehavior;
import dev.jbaby.shadwick.behaviors.MessageListBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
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
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageComponentsTest {
    private static final List<Note> NOTES = new ArrayList<>();
    private static final List<String> SENT = new ArrayList<>();
    private static boolean pending;

    private WicketTester tester;

    record Note(long id, String author, String text, Instant at, boolean mine, boolean failed) implements Serializable {
    }

    @BeforeEach
    void before() {
        NOTES.clear();
        NOTES.add(new Note(7, "Grace Hopper", "First line\nsecond <line>", Instant.parse("2026-11-30T08:12:00Z"), false, false));
        NOTES.add(new Note(9, "Ada Lovelace", "Thanks!", null, true, false));
        SENT.clear();
        pending = false;
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                getCspSettings().blocking().strict();
            }
        });
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    /** A thread with a composer, a pending answer and a button that starts waiting. */
    public static class ConversationPage extends WebPage implements IMarkupResourceStreamProvider {
        final SwMessageList<Note> list;
        final SwMessageInput reply;

        public ConversationPage() {
            list = new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text, Note::at)
                    .setPending(() -> pending);
            add(list);
            reply = new SwMessageInput("reply", SENT::add).setUpdates(list);
            add(reply);
            add(SwButton.onClick("ask", "Ask", target -> {
                pending = true;
                list.refresh(target);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='list'></div><div wicket:id='reply'></div>"
                    + "<button wicket:id='ask'></button></body></html>");
        }
    }

    /** A thread whose composer refuses questions about passwords, as a use case would, and counts what it sent. */
    public static class RefusingPage extends WebPage implements IMarkupResourceStreamProvider {
        final SwMessageList<Note> list;
        final SwMessageInput reply;
        int sentCalls;

        public RefusingPage() {
            list = new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text, Note::at);
            add(list);
            reply = new SwMessageInput("reply", this::ask) {
                @Override
                protected void onSent(AjaxRequestTarget target) {
                    sentCalls++;
                }
            }.setUpdates(list);
            add(reply);
        }

        private void ask(String text) {
            if (text.contains("password")) reply.reject("Ask the help desk about passwords.");
            else SENT.add(text);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='list'></div><div wicket:id='reply'></div></body></html>");
        }
    }

    /** An action that records "retry" with its note's id, or "gone" when the note no longer exists. */
    static class Retry extends AjaxLink<Note> {
        Retry(String id, IModel<Note> note) {
            super(id, note);
        }

        @Override
        public void onClick(AjaxRequestTarget target) {
            SENT.add(getModelObject() == null ? "gone" : "retry " + getModelObject().id());
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private static SwMessageList<Note> list() {
        return new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text, Note::at);
    }

    /** A chat that marks my notes and shows failed ones as errors. */
    private static SwMessageList<Note> chat() {
        return list().setPresentation(MessageListBehavior.Presentation.CHAT).setMine(Note::mine)
                .setVariant(note -> note.failed() ? MessageBehavior.Variant.ERROR : null);
    }

    private static SwMessageList<Note> withSources() {
        return list().setSources(note -> note.mine() ? List.of()
                : List.of(new MessageSource("Passwords", "/help/passwords"), new MessageSource("SSO", "https://example.com/sso")));
    }

    private static SwMessageList<Note> withAddressesOfEveryKind() {
        return list().setSources(note -> List.of(new MessageSource("Script", "javascript:alert(1)"),
                new MessageSource("Hidden", " Java\tScript:alert(1)"), new MessageSource("Data", "data:text/html,x"),
                new MessageSource("Mail", "mailto:help@example.com"), new MessageSource("Page", "help/sso")));
    }

    private static SwMessageList<Note> withContentAndActions() {
        return list()
                .setContent((id, note) -> new Label(id, note.map(n -> "<b>" + n.text().length() + "</b>")).setEscapeModelStrings(false))
                .setActions((id, note) -> note.getObject().mine() ? new WebMarkupContainer(id).setVisible(false) : new Label(id, "Retry"));
    }

    /** NOTES, counting the loads in reads and the detaches in detached. */
    private static LoadableDetachableModel<List<Note>> countingNotes(AtomicInteger reads, AtomicInteger detached) {
        return new LoadableDetachableModel<>() {
            @Override
            protected List<Note> load() {
                reads.incrementAndGet();
                return NOTES;
            }

            @Override
            protected void onDetach() {
                detached.incrementAndGet();
            }
        };
    }

    private static IModel<Boolean> notWaiting(AtomicInteger detached) {
        return new LoadableDetachableModel<>() {
            @Override
            protected Boolean load() {
                return false;
            }

            @Override
            protected void onDetach() {
                detached.incrementAndGet();
            }
        };
    }

    private void render(SwMessageList<?> list) {
        tester.startComponentInPage(list, Markup.of("<div wicket:id='list'></div>"));
    }

    private List<TagTester> tags(String cssClass) {
        return TagTester.createTagsByAttribute(html(), "class", cssClass, false);
    }

    private TagTester tag(String cssClass) {
        return TagTester.createTagByAttribute(html(), "class", cssClass);
    }

    private TagTester orderedList() {
        return TagTester.createTagByName(html(), "ol");
    }

    private TagTester pendingTurn() {
        return TagTester.createTagByAttribute(html(), "data-sw-pending", "true");
    }

    private void send(String text) {
        tester.newFormTester("reply:form").setValue("text:input", text);
        tester.executeAjaxEvent("reply:form:send", "click");
    }

    private void addAnswer(String text) {
        NOTES.add(new Note(10, "Assistant", text, Instant.now(), false, false));
    }

    @Test
    void whenAListRenders_thenItIsAThreadInAnOrderedListOfMessagesKeyedByPosition() {
        // when
        render(list());

        // then
        assertThat(orderedList().getAttribute("class")).isEqualTo("sw-message-list");
        assertThat(orderedList().getAttribute("data-presentation")).isNull();
        assertThat(tags("sw-message")).hasSize(2).allSatisfy(tag -> {
            assertThat(tag.getName()).isEqualTo("li");
            assertThat(tag.getAttribute("data-variant")).isNull();
            assertThat(tag.getAttribute("data-mine")).isNull();
        });
        assertThat(tags("sw-message")).extracting(tag -> tag.getAttribute("data-sw-message-key")).containsExactly("0", "1");
    }

    @Test
    void whenAListRenders_thenEachMessageShowsItsAuthorAndItsEscapedTextWithLineBreaks() {
        // when
        render(list());

        // then
        assertThat(tags("sw-message-author")).extracting(TagTester::getValue).containsExactly("Grace Hopper", "Ada Lovelace");
        assertThat(tags("sw-message-content").get(0).getValue()).contains("First line\nsecond &lt;line&gt;");
    }

    @Test
    void givenOneMessageWithATimeAndOneWithout_whenTheListRenders_thenOnlyTheFirstHasANativeTimeInUtc() {
        // given
        SwMessageList<Note> list = list();

        // when
        render(list);

        // then
        var times = tags("sw-message-time");
        assertThat(times).hasSize(1);
        assertThat(times.get(0).getAttribute("datetime")).isEqualTo("2026-11-30T08:12Z");
        assertThat(times.get(0).getValue()).contains("2026").contains("8:12");
    }

    @Test
    void whenAListRenders_thenAvatarsShowInitialsAndThereAreNoSourcesActionsPendingTurnOrErrorLabels() {
        // when
        render(list());

        // then
        assertThat(html()).contains("GH").contains("AL")
                .doesNotContain("sw-message-sources", "sw-message-actions", "data-sw-pending", "sw-message-error-label");
    }

    @Test
    void whenAListRenders_thenItsStatusIsNamedByTheListAndSitsAfterIt() {
        // when
        render(list());

        // then
        var status = tag("sw-message-list-status");
        assertThat(status.getAttribute("role")).isEqualTo("status");
        assertThat(orderedList().getAttribute("data-sw-status")).isEqualTo(status.getAttribute("id"));
        assertThat(orderedList().getAttribute("id")).isNotBlank();
        assertThat(html().indexOf("sw-message-list-status")).isGreaterThan(html().indexOf("</ol>"));
    }

    @Test
    void whenAChatRenders_thenTheListIsAChat() {
        // when
        render(chat());

        // then
        assertThat(orderedList().getAttribute("data-presentation")).isEqualTo("chat");
    }

    @Test
    void givenMyMessageAndAFailedOne_whenTheChatRenders_thenMineIsMarkedAndTheFailedOneIsAnError() {
        // given
        NOTES.add(new Note(11, "Assistant", "No answer", Instant.parse("2026-11-30T09:00:00Z"), false, true));

        // when
        render(chat());

        // then
        assertThat(tags("sw-message")).extracting(tag -> tag.getAttribute("data-mine")).containsExactly(null, "true", null);
        assertThat(tags("sw-message")).extracting(tag -> tag.getAttribute("data-variant")).containsExactly(null, null, "error");
    }

    @Test
    void givenAFailedMessage_whenTheChatRenders_thenItStartsWithAnErrorLabel() {
        // given
        NOTES.add(new Note(11, "Assistant", "No answer", Instant.parse("2026-11-30T09:00:00Z"), false, true));

        // when
        render(chat());

        // then
        assertThat(tags("sw-message-error-label")).extracting(TagTester::getValue).containsExactly("Error: ");
    }

    @Test
    void givenAnAvatarImageForMyMessages_whenTheListRenders_thenMineShowsTheImage() {
        // given
        SwMessageList<Note> list = list().setAvatar(note -> note.mine() ? "/me.png" : null);

        // when
        render(list);

        // then
        assertThat(html()).containsPattern("<img[^>]+src=\"/me.png\"");
    }

    @Test
    void givenViennaTime_whenTheListRenders_thenInstantsAreShownInIt() {
        // given
        SwMessageList<Note> list = list().setTimeZone(ZoneId.of("Europe/Vienna"));

        // when
        render(list);

        // then
        assertThat(tag("sw-message-time").getValue()).contains("9:12");
    }

    @Test
    void givenADateForOneMessageAndNoneForTheOther_whenTheListRenders_thenTheDateIsShownAsItIs() {
        // given
        SwMessageList<Note> list = new SwMessageList<>("list", (IModel<List<Note>>) () -> NOTES, Note::author, Note::text,
                note -> note.at() == null ? null : LocalDate.of(2026, 11, 30));

        // when
        render(list);

        // then
        assertThat(tag("sw-message-time").getAttribute("datetime")).isEqualTo("2026-11-30");
        assertThat(tags("sw-message-time")).hasSize(1);
    }

    @Test
    void givenSourcesForOtherPeoplesMessages_whenTheListRenders_thenOneMessageHasALabelledSourcesList() {
        // given
        SwMessageList<Note> list = withSources();

        // when
        render(list);

        // then
        assertThat(tags("sw-message-sources")).hasSize(1);
        assertThat(tag("sw-message-sources-label").getValue()).isEqualTo("Sources");
    }

    @Test
    void givenSources_whenTheListRenders_thenEachIsALinkToItsAddress() {
        // given
        SwMessageList<Note> list = withSources();

        // when
        render(list);

        // then
        var links = TagTester.createTagsByAttribute(html(), "href", "https://example.com/sso", false);
        assertThat(links).extracting(TagTester::getValue).containsExactly("SSO");
        assertThat(html()).containsPattern("href=\"[^\"]*/help/passwords\"");
    }

    @Test
    void whenASourceHasNoLabel_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new MessageSource(null, "/x"));
    }

    @Test
    void givenScriptAndDataSources_whenTheListRenders_thenTheyAreLabelsWithoutLinks() {
        // given
        SwMessageList<Note> list = withAddressesOfEveryKind();

        // when
        render(list);

        // then
        assertThat(html()).doesNotContainIgnoringCase("script:").doesNotContain("data:text");
        assertThat(tags("sw-message-sources").get(0).getValue()).contains(">Script<", ">Hidden<", ">Data<");
    }

    @Test
    void givenASourceWithoutAnAddress_whenTheListRenders_thenItIsItsLabelAsTextNotALink() {
        // given
        SwMessageList<Note> list = list().setSources(note -> note.mine() ? List.of() : List.of(MessageSource.of("Amenities - Swimming pool")));

        // when
        render(list);

        // then
        TagTester source = TagTester.createTagByName(tag("sw-message-sources-list").getValue(), "span");
        assertThat(source.getValue()).isEqualTo("Amenities - Swimming pool");
        assertThat(tag("sw-message-sources-list").getValue()).doesNotContain("<a");
    }

    @Test
    void givenAScriptSource_whenTheListRenders_thenItIsItsLabelAsTextNotALink() {
        // given
        SwMessageList<Note> list = list().setSources(note -> note.mine() ? List.of() : List.of(new MessageSource("Script", "javascript:alert(1)")));

        // when
        render(list);

        // then
        assertThat(tag("sw-message-sources-list").getValue()).contains("<span", ">Script<").doesNotContain("<a");
    }

    @Test
    void givenMailAndRelativeSources_whenTheListRenders_thenTheyAreLinks() {
        // given
        SwMessageList<Note> list = withAddressesOfEveryKind();

        // when
        render(list);

        // then
        assertThat(html()).contains("href=\"mailto:help@example.com\"", "href=\"help/sso\"");
    }

    @Test
    void givenRowKeysAndAMessageAddedInFrontSinceTheRender_whenTheSecondShownActionIsClicked_thenItActsOnTheMessageShownThere() {
        // given
        var list = list().setRowKey(Note::id).setActions(Retry::new);
        render(list);
        var second = list.get("list:rows:1:actionArea:actions");
        NOTES.add(0, new Note(3, "Alan Turing", "Earlier", null, false, false));

        // when
        tester.executeAjaxEvent(second, "click");

        // then
        assertThat(SENT).containsExactly("retry 9");
    }

    @Test
    void givenRowKeysAndAShownMessageThatIsGone_whenItsActionIsClicked_thenItActsOnNoMessage() {
        // given
        var list = list().setRowKey(Note::id).setActions(Retry::new);
        render(list);
        var first = list.get("list:rows:0:actionArea:actions");
        NOTES.removeIf(note -> note.id() == 7);

        // when
        tester.executeAjaxEvent(first, "click");

        // then
        assertThat(SENT).containsExactly("gone");
    }

    @Test
    void givenAContentSlot_whenTheListRenders_thenItReplacesTheText() {
        // given
        SwMessageList<Note> list = withContentAndActions();

        // when
        render(list);

        // then
        assertThat(html()).contains("<b>24</b>", "<b>7</b>").doesNotContain("First line");
    }

    @Test
    void givenAnActionsSlotHiddenForMyMessage_whenTheListRenders_thenOnlyTheOtherMessageHasActions() {
        // given
        SwMessageList<Note> list = withContentAndActions();

        // when
        render(list);

        // then
        assertThat(tags("sw-message-actions")).hasSize(1);
        assertThat(tags("sw-message-actions").get(0).getValue()).contains("Retry");
    }

    @Test
    void givenAContentFactoryUsingAnotherId_whenTheListRenders_thenItFails() {
        // given
        SwMessageList<Note> list = list().setContent((id, note) -> new Label("other", "x"));

        // when / then
        assertThatThrownBy(() -> render(list)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenAnActionsFactoryReturningNothing_whenTheListRenders_thenItFails() {
        // given
        SwMessageList<Note> list = list().setActions((id, note) -> null);

        // when / then
        assertThatThrownBy(() -> render(list)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenRowKeys_whenTheListRenders_thenEachMessageIsKeyedByIt() {
        // given
        SwMessageList<Note> list = list().setRowKey(Note::id);

        // when
        render(list);

        // then
        assertThat(tags("sw-message")).extracting(tag -> tag.getAttribute("data-sw-message-key")).containsExactly("7", "9");
    }

    @Test
    void givenMessageAndPendingModels_whenTheListRenders_thenTheMessagesAreReadOnceAndBothAreDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detached = new AtomicInteger();
        LoadableDetachableModel<List<Note>> messages = countingNotes(reads, detached);

        // when
        render(new SwMessageList<>("list", messages, Note::author, Note::text, Note::at).setPending(notWaiting(detached)));

        // then
        assertThat(reads).hasValue(1);
        assertThat(detached.get()).isGreaterThanOrEqualTo(2);
        assertThat(messages.isAttached()).isFalse();
    }

    @Test
    void givenAPendingModel_whenTheListRenders_thenItIsReadOnce() {
        // given
        AtomicInteger reads = new AtomicInteger();
        IModel<Boolean> waiting = () -> {
            reads.incrementAndGet();
            return true;
        };

        // when
        render(list().setPending(waiting));

        // then
        assertThat(reads).hasValue(1);
        assertThat(html()).contains("data-sw-pending");
    }

    @Test
    void givenAList_whenAZeroIntervalOrNoRowKeyOrZoneIsSet_thenItIsRefused() {
        // given
        SwMessageList<Note> list = list();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> list.setPendingInterval(Duration.ZERO));
        assertThatNullPointerException().isThrownBy(() -> list.setRowKey(null));
        assertThatNullPointerException().isThrownBy(() -> list.setTimeZone(null));
    }

    @Test
    void whenAListHasNoMessagesModel_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new SwMessageList<Note>("list", null, Note::author, Note::text, Note::at));
    }

    @Test
    void givenAWaitingAnswer_whenThePageRenders_thenALastBusyTurnSaysTheAssistantIsWriting() {
        // given
        pending = true;

        // when
        tester.startPage(ConversationPage.class);

        // then
        assertThat(pendingTurn().getName()).isEqualTo("li");
        assertThat(pendingTurn().getAttribute("class")).isEqualTo("sw-message");
        assertThat(pendingTurn().getValue()).contains("Assistant", "Writing a reply…", "sw-skeleton");
        assertThat(tag("sw-message-pending sw-lazy-load").getAttribute("aria-busy")).isEqualTo("true");
    }

    @Test
    void givenAnAnswerStillBeingWritten_whenTheTimerTicks_thenNoAnswerIsShown() {
        // given
        pending = true;
        tester.startPage(ConversationPage.class);

        // when
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());

        // then
        assertThat(html()).doesNotContain("Here is the answer");
    }

    @Test
    void givenAnAnswerThatArrived_whenTheTimerTicks_thenTheListShowsItAsAnOrdinaryTurn() {
        // given
        pending = true;
        tester.startPage(ConversationPage.class);
        String messages = orderedList().getAttribute("id");
        addAnswer("Here is the answer");
        pending = false;

        // when
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());

        // then
        assertThat(html()).contains("Here is the answer", "id=\"" + messages + "\"").doesNotContain("data-sw-pending");
    }

    @Test
    void givenNoWaitingAnswer_whenTheUserAsks_thenThePendingTurnAppears() {
        // given
        tester.startPage(ConversationPage.class);

        // when
        tester.executeAjaxEvent("ask", "click");

        // then
        assertThat(pendingTurn()).isNotNull();
        assertThat(pendingTurn().getValue()).contains("Writing a reply…");
    }

    @Test
    void givenNoJavaScriptAndAnAnswerThatArrived_whenTheLoadLinkIsFollowed_thenTheAnswerIsShown() {
        // given
        pending = true;
        tester.startPage(ConversationPage.class);
        pending = false;
        addAnswer("Late answer");

        // when
        tester.clickLink("list:list:pending:answer:content:load", false);

        // then
        assertThat(html()).contains("Late answer").doesNotContain("data-sw-pending");
    }

    @Test
    void whenTheComposerRenders_thenItIsALabelledThreeRowBoxWithAPlaceholder() {
        // when
        tester.startPage(ConversationPage.class);

        // then
        var box = TagTester.createTagByName(html(), "textarea");
        assertThat(box.getAttribute("rows")).isEqualTo("3");
        assertThat(box.getAttribute("placeholder")).isEqualTo("Write a message…");
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("class")).isEqualTo("sw-message-input");
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("data-sw-enter-sends")).isNull();
        assertThat(tag("sw-label sw-field-label").getValue()).isEqualTo("Message");
    }

    @Test
    void givenTextWithSpaceAround_whenItIsSent_thenTheStrippedTextIsSent() {
        // given
        tester.startPage(ConversationPage.class);

        // when
        send("  Hello there  \n");

        // then
        assertThat(SENT).containsExactly("Hello there");
    }

    @Test
    void givenAComposerThatUpdatesTheList_whenTextIsSent_thenTheListAndTheEmptiedBoxAreUpdatedAndTheBoxKeepsTheFocus() {
        // given
        tester.startPage(ConversationPage.class);
        String messages = orderedList().getAttribute("id");
        String box = TagTester.createTagByName(html(), "textarea").getAttribute("id");

        // when
        send("Hello there");

        // then
        assertThat(html()).contains("id=\"" + messages + "\"", "id=\"" + box + "\"")
                .doesNotContain("Hello there").contains("Wicket.Focus.setFocusOnId('" + box + "')");
    }

    @Test
    void givenBlankText_whenItIsSent_thenNothingIsSent() {
        // given
        tester.startPage(ConversationPage.class);

        // when
        send("   ");

        // then
        assertThat(SENT).isEmpty();
    }

    @Test
    void givenARequiredComposer_whenBlankTextIsSent_thenTheBoxAsksForAMessageAndNothingIsSent() {
        // given
        ConversationPage page = new ConversationPage();
        page.reply.setRequired(true);
        tester.startPage(page);

        // when
        send("   ");

        // then
        assertThat(SENT).isEmpty();
        assertThat(html()).contains("Shadwick.fieldFeedback(", "Write a message first.");
    }

    @Test
    void givenASendThatRefusesTheText_whenItIsSent_thenTheBoxIsLeftAsTypedAndShowsTheReason() {
        // given
        tester.startPage(RefusingPage.class);

        // when
        send("How do I reset my password?");

        // then
        assertThat(SENT).isEmpty();
        assertThat(html()).doesNotContain("<textarea").contains("Shadwick.fieldFeedback(", "Ask the help desk about passwords.");
    }

    @Test
    void givenASendThatRefusesTheText_whenItIsSent_thenTheListIsNotUpdatedAndOnSentDoesNotRun() {
        // given
        RefusingPage page = tester.startPage(RefusingPage.class);
        String messages = orderedList().getAttribute("id");

        // when
        send("How do I reset my password?");

        // then
        assertThat(html()).doesNotContain("id=\"" + messages + "\"");
        assertThat(page.sentCalls).isZero();
    }

    @Test
    void givenASendThatAcceptsTheText_whenItIsSent_thenTheBoxIsEmptiedAndOnSentRuns() {
        // given
        RefusingPage page = tester.startPage(RefusingPage.class);

        // when
        send("Is the pool open?");

        // then
        assertThat(SENT).containsExactly("Is the pool open?");
        assertThat(TagTester.createTagByName(html(), "textarea").getValue()).isEmpty();
        assertThat(page.sentCalls).isOne();
    }

    @Test
    void givenNoJavaScriptAndASendThatRefusesTheText_whenTheComposerIsSubmitted_thenThePageShowsTheTextAndTheReason() {
        // given
        tester.startPage(RefusingPage.class);
        FormTester form = tester.newFormTester("reply:form");
        form.setValue("text:input", "My password expired");

        // when
        form.submit();

        // then
        assertThat(TagTester.createTagByName(html(), "textarea").getValue()).isEqualTo("My password expired");
        assertThat(tester.getTagByWicketId("error").getValue()).contains("Ask the help desk about passwords.");
    }

    @Test
    void givenNoJavaScript_whenTheComposerIsSubmitted_thenTheTextIsSent() {
        // given
        tester.startPage(ConversationPage.class);
        FormTester form = tester.newFormTester("reply:form");
        form.setValue("text:input", "Native");

        // when
        form.submit();

        // then
        assertThat(SENT).containsExactly("Native");
    }

    @Test
    void givenEnterSendsAMaximumLengthALabelAndAPlaceholder_whenTheComposerRenders_thenItHasThem() {
        // given
        var composer = new SwMessageInput("reply", SENT::add).setEnterSends(true).setMaxLength(5)
                .setLabel("Ask the assistant").setPlaceholder("Ask…");

        // when
        tester.startComponentInPage(composer, Markup.of("<div wicket:id='reply'></div>"));

        // then
        assertThat(TagTester.createTagByName(html(), "form").getAttribute("data-sw-enter-sends")).isEqualTo("true");
        var box = TagTester.createTagByName(html(), "textarea");
        assertThat(box.getAttribute("maxlength")).isEqualTo("5");
        assertThat(box.getAttribute("placeholder")).isEqualTo("Ask…");
        assertThat(html()).contains("Ask the assistant");
    }

    @Test
    void givenAComposer_whenAMaximumLengthOfZeroIsSet_thenItIsRefused() {
        // given
        var composer = new SwMessageInput("reply", SENT::add);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> composer.setMaxLength(0));
    }

    @Test
    void whenAComposerHasNothingToSendTo_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new SwMessageInput("x", null));
    }

    @Test
    void givenAMaximumOfThreeCharacters_whenALongerTextIsSent_thenItIsRefusedAtTheField() {
        // given
        ConversationPage page = new ConversationPage();
        page.reply.setMaxLength(3);
        tester.startPage(page);

        // when
        send("Too long");

        // then
        assertThat(SENT).isEmpty();
        assertThat(html()).contains("Shadwick.fieldFeedback(", "longer than the maximum of 3 characters");
    }

    @Test
    void givenAGermanSessionAWaitingAnswerSourcesAndErrors_whenThePageRenders_thenTheTextsAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        pending = true;
        ConversationPage page = new ConversationPage();
        page.list.setSources(note -> List.of(new MessageSource("Hilfe", "/hilfe"))).setVariant(note -> MessageBehavior.Variant.ERROR);

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("Nachricht", "Nachricht schreiben…", "Senden", "Quellen", "Antwort wird geschrieben…",
                "Assistent", "Fehler: ");
    }

    @Test
    void givenTheApplicationsListWithAStalePresentation_whenTheChatBehaviorStylesIt_thenItIsAChatList() {
        // given
        var list = new WebMarkupContainer("list").add(Sw.Behaviors.messageList().setPresentation(MessageListBehavior.Presentation.CHAT));

        // when
        tester.startComponentInPage(list, Markup.of("<ol wicket:id='list' data-presentation='stale'></ol>"));

        // then
        assertThat(tester.getTagByWicketId("list").getAttribute("class")).isEqualTo("sw-message-list");
        assertThat(tester.getTagByWicketId("list").getAttribute("data-presentation")).isEqualTo("chat");
    }

    @Test
    void givenTheApplicationsChatList_whenTheDefaultListBehaviorStylesIt_thenItIsAThread() {
        // given
        var thread = new WebMarkupContainer("list").add(Sw.Behaviors.messageList());

        // when
        tester.startComponentInPage(thread, Markup.of("<ol wicket:id='list' data-presentation='chat'></ol>"));

        // then
        assertThat(tester.getTagByWicketId("list").getAttribute("data-presentation")).isNull();
    }

    @Test
    void givenTheApplicationsListItem_whenTheMessageBehaviorStylesItAsMyError_thenItIsMarkedSo() {
        // given
        var message = new WebMarkupContainer("message").add(Sw.Behaviors.message().setMine(true).setVariant(MessageBehavior.Variant.ERROR));

        // when
        tester.startComponentInPage(message, Markup.of("<li wicket:id='message'></li>"));

        // then
        var tag = tester.getTagByWicketId("message");
        assertThat(tag.getAttribute("class")).isEqualTo("sw-message");
        assertThat(tag.getAttribute("data-mine")).isEqualTo("true");
        assertThat(tag.getAttribute("data-variant")).isEqualTo("error");
    }

    @Test
    void givenTheApplicationsListItemMarkedAsMyError_whenTheDefaultMessageBehaviorStylesIt_thenTheStaleMarksAreRemoved() {
        // given
        var plain = new WebMarkupContainer("message").add(Sw.Behaviors.message());

        // when
        tester.startComponentInPage(plain, Markup.of("<li wicket:id='message' data-mine='true' data-variant='error'></li>"));

        // then
        assertThat(tester.getTagByWicketId("message").getAttribute("data-mine")).isNull();
        assertThat(tester.getTagByWicketId("message").getAttribute("data-variant")).isNull();
    }

    @Test
    void whenTheMessageBehaviorGetsNoVariant_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.message().setVariant(null));
    }

    @Test
    void givenARenderedConversation_whenTheListIsRefreshed_thenOnlyTheMessagesAreUpdatedSoTheStatusSurvives() {
        // given
        tester.startPage(ConversationPage.class);
        String messages = orderedList().getAttribute("id");
        String status = tag("sw-message-list-status").getAttribute("id");

        // when
        tester.executeAjaxEvent("ask", "click");

        // then
        assertThat(Pattern.compile("<component id=\"([^\"]*)\"").matcher(html()).results().map(match -> match.group(1)))
                .containsExactly(messages);
        assertThat(html()).doesNotContain("id=\"" + status + "\"");
    }
}

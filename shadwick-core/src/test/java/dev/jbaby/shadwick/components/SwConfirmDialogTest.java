package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwConfirmDialogTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** A confirm dialog and buttons that ask questions, chain two, close it and re-render it. */
    public static class ConfirmPage extends WebPage implements IMarkupResourceStreamProvider {
        final List<String> actions = new ArrayList<>();
        int closes;
        final SwConfirmDialog confirm = new SwConfirmDialog("confirm") {
            @Override
            protected void onClose(AjaxRequestTarget target) {
                super.onClose(target);
                closes++;
            }
        };

        public ConfirmPage() {
            add(confirm);
            add(SwButton.onClick("delete", "Delete", target -> confirm.ask(target,
                    "Delete <invoice>?", "This <cannot> be undone.", t -> actions.add("deleted"))));
            add(SwButton.onClick("archive", "Archive", target -> confirm.setConfirmLabel("Archive")
                    .setConfirmVariant(ButtonBehavior.Variant.DEFAULT)
                    .ask(target, "Archive invoice?", (String) null, t -> actions.add("archived"))));
            add(SwButton.onClick("chain", "Delete all", target -> confirm.ask(target, "Delete all?", null,
                    t -> confirm.ask(t, "Really delete all?", null, next -> actions.add("all")))));
            add(SwButton.onClick("close", "Close", confirm::close));
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(confirm)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='confirm'></div>"
                    + "<button wicket:id='delete'></button><button wicket:id='archive'></button>"
                    + "<button wicket:id='chain'></button><button wicket:id='close'></button>"
                    + "<button wicket:id='refresh'></button></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester dialog() {
        return TagTester.createTagByName(html(), "dialog");
    }

    /** The part of the dialog with this wicket:id, or null when the dialog doesn't render it. */
    private TagTester inDialog(String wicketId) {
        String markup = html().substring(html().indexOf("<dialog"), html().indexOf("</dialog>") + "</dialog>".length());
        return TagTester.createTagsByAttribute(markup, "wicket:id", wicketId, false).stream().findFirst().orElse(null);
    }

    private void confirm() {
        tester.executeAjaxEvent("confirm:dialog:form:confirm", "click");
    }

    private void ask() {
        tester.clickLink("delete");
    }

    private static Model<String> countingDetaches(String text, int[] counts, int index) {
        return new Model<>(text) {
            @Override
            public void detach() {
                counts[index]++;
            }
        };
    }

    /** Replaces the delete button with one asking a question from these models. */
    private static void askWithModels(ConfirmPage page, IModel<String> title, IModel<String> description) {
        page.addOrReplace(SwButton.onClick("delete", "Delete", target ->
                page.confirm.ask(target, title, description, t -> page.actions.add("reactive"))));
    }

    @Test
    void givenAQuestion_whenItIsAsked_thenTheDialogIsANamedAndDescribedAlertDialogClosedOnlyByRequest() {
        // given
        tester.startPage(ConfirmPage.class);

        // when
        ask();

        // then
        assertThat(dialog().getAttribute("class")).isEqualTo("sw-alert-dialog");
        assertThat(dialog().getAttribute("role")).isEqualTo("alertdialog");
        assertThat(dialog().getAttribute("closedby")).isEqualTo("closerequest");
        assertThat(dialog().getAttribute("aria-labelledby")).isEqualTo(inDialog("title").getAttribute("id"));
        assertThat(dialog().getAttribute("aria-describedby")).isEqualTo(inDialog("description").getAttribute("id"));
    }

    @Test
    void givenAQuestion_whenItIsAsked_thenCancelHasTheFocusConfirmIsDestructiveAndThereIsNoCloseButton() {
        // given
        tester.startPage(ConfirmPage.class);

        // when
        ask();

        // then
        assertThat(inDialog("cancel").hasAttribute("autofocus")).isTrue();
        assertThat(TagTester.createTagByAttribute(html(), "type", "submit").getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(inDialog("close")).isNull();
    }

    @Test
    void givenAQuestionWithMarkupCharacters_whenItIsAsked_thenItIsShownEscaped() {
        // given
        tester.startPage(ConfirmPage.class);

        // when
        ask();

        // then
        assertThat(html()).contains("Delete &lt;invoice&gt;?", "This &lt;cannot&gt; be undone.", "Shadwick.showDialog(")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenTheDefaults_whenAQuestionIsAsked_thenTheDialogHasNoSizeAndNoIcon() {
        // given
        tester.startPage(ConfirmPage.class);

        // when
        ask();

        // then
        assertThat(dialog().getAttribute("data-size")).isNull();
        assertThat(inDialog("media")).isNull();
    }

    @Test
    void givenASmallDialogWithADestructiveIcon_whenAQuestionIsAsked_thenTheDialogIsSmallWithADecorativeIcon() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        page.confirm.setSize(SwConfirmDialog.Size.SMALL).setIcon("trash-2").setIconVariant(SwConfirmDialog.IconVariant.DESTRUCTIVE);

        // when
        ask();

        // then
        assertThat(dialog().getAttribute("data-size")).isEqualTo("sm");
        TagTester media = inDialog("media");
        assertThat(media.getAttribute("class")).isEqualTo("sw-alert-dialog-media");
        assertThat(media.getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(media.getAttribute("aria-hidden")).isEqualTo("true");
        assertThat(media.getChild("svg").getAttribute("aria-hidden")).isEqualTo("true");
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenADialogWithAnIcon_whenAQuestionIsAsked_thenTheIconComesBeforeTheTitle() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        page.confirm.setIcon("trash-2");

        // when
        ask();

        // then
        assertThat(html().indexOf("sw-alert-dialog-media")).isLessThan(html().indexOf("sw-alert-dialog-title"));
    }

    @Test
    void givenSizeIconAndIconVariantSetBackToNull_whenAQuestionIsAsked_thenTheDialogHasTheDefaultSizeAndNoIcon() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        page.confirm.setSize(SwConfirmDialog.Size.SMALL).setIcon("trash-2").setIconVariant(SwConfirmDialog.IconVariant.DESTRUCTIVE);
        page.confirm.setSize(null).setIcon(null).setIconVariant(null);

        // when
        ask();

        // then
        assertThat(page.confirm.getSize()).isEqualTo(SwConfirmDialog.Size.DEFAULT);
        assertThat(dialog().getAttribute("data-size")).isNull();
        assertThat(inDialog("media")).isNull();
    }

    @Test
    void givenAnIconAddedAfterTheVariantWasReset_whenTheDialogIsRefreshed_thenItShowsTheIconWithoutAVariant() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        page.confirm.setIcon("trash-2").setIconVariant(SwConfirmDialog.IconVariant.DESTRUCTIVE);
        page.confirm.setIcon(null).setIconVariant(null);
        ask();
        page.confirm.setIcon("info");

        // when
        tester.clickLink("refresh");

        // then
        assertThat(inDialog("media")).isNotNull();
        assertThat(inDialog("media").getAttribute("data-variant")).isNull();
    }

    @Test
    void whenAnUnknownIconIsSet_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwConfirmDialog("confirm").setIcon("no-such-icon"));
    }

    @Test
    void givenAQuestion_whenItIsAsked_thenItsActionDoesntRunYet() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);

        // when
        ask();

        // then
        assertThat(page.actions).isEmpty();
    }

    @Test
    void givenAnAskedQuestion_whenItIsConfirmed_thenTheActionRunsAndTheDialogCloses() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("deleted");
        assertThat(page.confirm.isOpen()).isFalse();
        assertThat(page.closes).isEqualTo(1);
        assertThat(html()).contains(".close()");
    }

    @Test
    void givenAConfirmedQuestion_whenTheConfirmIsSentAgain_thenTheActionDoesntRunTwice() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();
        confirm();

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("deleted");
    }

    @Test
    void givenAnAskedQuestion_whenTheBrowserClosesTheDialog_thenItIsClosed() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();

        // when
        tester.executeAjaxEvent("confirm:dialog", "close");

        // then
        assertThat(page.confirm.isOpen()).isFalse();
    }

    @Test
    void givenACancelledQuestion_whenAConfirmIsSentAfterwards_thenTheActionDoesntRun() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();
        tester.executeAjaxEvent("confirm:dialog", "close");

        // when
        confirm();

        // then
        assertThat(page.actions).isEmpty();
    }

    @Test
    void givenAQuestionClosedByTheServer_whenAConfirmIsSentAfterwards_thenTheActionDoesntRun() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();
        tester.clickLink("close");

        // when
        confirm();

        // then
        assertThat(page.actions).isEmpty();
    }

    @Test
    void givenAnAskedQuestion_whenAnotherWithoutDescriptionIsAsked_thenTheDescriptionGoesAndTheNewConfirmLabelIsShown() {
        // given
        tester.startPage(ConfirmPage.class);
        ask();

        // when
        tester.clickLink("archive");

        // then
        assertThat(inDialog("description")).isNull();
        assertThat(dialog().getAttribute("aria-describedby")).isNull();
        assertThat(inDialog("confirmLabel").getValue()).isEqualTo("Archive");
    }

    @Test
    void givenAQuestionReplacedByAnother_whenItIsConfirmed_thenOnlyTheNewActionRuns() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();
        tester.clickLink("archive");

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("archived");
    }

    @Test
    void givenAQuestionWhoseActionAsksAnother_whenItIsConfirmed_thenTheDialogStaysOpenWithTheNextQuestion() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        tester.clickLink("chain");

        // when
        confirm();

        // then
        assertThat(page.confirm.isOpen()).isTrue();
        assertThat(page.closes).isZero();
        assertThat(page.actions).isEmpty();
        assertThat(inDialog("title").getValue()).isEqualTo("Really delete all?");
        assertThat(html()).contains("Shadwick.showDialog(").doesNotContain(".close()");
    }

    @Test
    void givenTheSecondOfTwoChainedQuestions_whenItIsConfirmed_thenItsActionRunsAndTheDialogCloses() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        tester.clickLink("chain");
        confirm();

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("all");
        assertThat(page.confirm.isOpen()).isFalse();
    }

    @Test
    void whenThePageRenders_thenTheConfirmButtonUsesAnActiveChannelSoDoubleClicksArentQueued() {
        // when
        tester.startPage(ConfirmPage.class);

        // then
        assertThat(html()).containsPattern("sw-confirm-[^\"]*\\|a");
    }

    @Test
    void givenAnAskedQuestion_whenTheDialogIsRefreshed_thenItIsShownAgainInstantly() {
        // given
        tester.startPage(ConfirmPage.class);
        ask();

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("Shadwick.showDialog(", "data-sw-instant");
    }

    @Test
    void givenARefreshedQuestion_whenItIsConfirmed_thenItsActionRuns() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        ask();
        tester.clickLink("refresh");

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("deleted");
    }

    @Test
    void givenTitleAndDescriptionModels_whenTheQuestionIsAsked_thenBothAreDetached() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        int[] detached = {0, 0};
        askWithModels(page, countingDetaches("Reactive question", detached, 1), countingDetaches("Reactive description", detached, 0));
        tester.startPage(page);

        // when
        ask();

        // then
        assertThat(detached[0]).isPositive();
        assertThat(detached[1]).isPositive();
    }

    @Test
    void givenAQuestionFromModels_whenItIsConfirmed_thenItsActionRuns() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);
        askWithModels(page, Model.of("Reactive question"), Model.of("Reactive description"));
        tester.startPage(page);
        ask();

        // when
        confirm();

        // then
        assertThat(page.actions).containsExactly("reactive");
    }

    @Test
    void givenAConfirmDialog_whenAQuestionWithoutAnActionIsAsked_thenItIsRefused() {
        // given
        ConfirmPage page = tester.startPage(ConfirmPage.class);

        // when / then
        assertThatNullPointerException().isThrownBy(() -> page.confirm.ask(null, "Question", null, null));
    }
}

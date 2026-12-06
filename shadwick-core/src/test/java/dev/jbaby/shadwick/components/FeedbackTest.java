package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.form.SwTextField;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** A form with a Shadwick field, a SwFeedbackPanel, and Ajax actions that report messages. */
    public static class FeedbackPage extends WebPage implements IMarkupResourceStreamProvider {

        public FeedbackPage(boolean toasts) {
            if (toasts) {
                add(Sw.Behaviors.feedbackToasts());
            }
            add(new SwFeedbackPanel("feedback").setVisible(!toasts));

            Form<Void> form = new Form<>("form");
            add(form);
            form.add(new SwTextField<String>("name", "Name", Model.of("")).setRequired(true));
            form.add(new AjaxButton("submit") {
                @Override
                protected void onError(AjaxRequestTarget target) {
                    form.error("Please fix the errors.");
                }
            });

            // Report messages without adding anything to the AjaxRequestTarget
            add(new AjaxLink<Void>("success") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    success("Saved.");
                }
            });
            add(new AjaxLink<Void>("nothing") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                }
            });
            add(new AjaxLink<Void>("several") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    fatal("Fatal.");
                    error("Failed.");
                    warn("Careful.");
                    info("Noted.");
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>"
                    + "<div wicket:id='feedback'></div>"
                    + "<form wicket:id='form'><div wicket:id='name'></div><button wicket:id='submit'>Go</button></form>"
                    + "<a wicket:id='success'>success</a><a wicket:id='nothing'>nothing</a><a wicket:id='several'>several</a>"
                    + "</body></html>");
        }
    }

    /** A form with a panel for its own messages, beside a page-wide panel or toasts. */
    public static class FencePage extends WebPage implements IMarkupResourceStreamProvider {

        public final Form<Void> form;

        public FencePage(boolean toasts) {
            if (toasts) {
                add(Sw.Behaviors.feedbackToasts());
            }
            add(new SwFeedbackPanel("feedback").setVisible(!toasts));

            form = new Form<>("form") {
                @Override
                protected void onError() {
                    error("Please fix the errors.");
                }
            };
            add(form);
            form.add(new SwFeedbackPanel("formFeedback", form));
            form.add(new SwTextField<String>("name", "Name", Model.of("")).setRequired(true));
            form.add(new AjaxButton("ajax") {
            });
            form.add(new Button("plain"));
            add(new AjaxLink<Void>("outside") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    success("Saved.");
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>"
                    + "<div wicket:id='feedback'></div>"
                    + "<form wicket:id='form'><div wicket:id='formFeedback'></div><div wicket:id='name'></div>"
                    + "<button wicket:id='ajax'>Ajax</button><button wicket:id='plain'>Plain</button></form>"
                    + "<a wicket:id='outside'>outside</a>"
                    + "</body></html>");
        }
    }

    /** The whole page is the fence of its feedback panel, and has the toasts too. */
    public static class PageFencePage extends WebPage implements IMarkupResourceStreamProvider {

        public PageFencePage() {
            add(Sw.Behaviors.feedbackToasts());
            add(new SwFeedbackPanel("feedback", this));
            add(new AjaxLink<Void>("save") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    success("Saved.");
                    getSession().info("Welcome back.");
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='feedback'></div><a wicket:id='save'>save</a></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String idOf(String wicketId) {
        return tester.getTagByWicketId(wicketId).getAttribute("id");
    }

    private List<String> toastMessages() {
        return Pattern.compile("Shadwick\\.toast\\(\"([^\"]*)\"").matcher(html()).results().map(match -> match.group(1)).toList();
    }

    private int count(String text) {
        return html().split(Pattern.quote(text), -1).length - 1;
    }

    private void submitEmptyName() {
        tester.newFormTester("form").setValue("name:input", "");
        tester.executeAjaxEvent("form:submit", "click");
    }

    private void submitEmptyName(String button) {
        FormTester formTester = tester.newFormTester("form");
        formTester.setValue("name:input", "");
        if (button.equals("ajax")) {
            tester.executeAjaxEvent("form:ajax", "click");
        } else {
            formTester.submit(button);
        }
    }

    private static FeedbackPage withEveryLevel() {
        FeedbackPage page = new FeedbackPage(false);
        page.debug("Debug message");
        page.info("Info message");
        page.success("Success message");
        page.warn("Warning message");
        page.error("Error message");
        page.fatal("Fatal message");
        return page;
    }

    private List<TagTester> alerts() {
        return TagTester.createTagsByAttribute(html(), "role", "alert", false);
    }

    @Test
    void givenAMessageOfEveryLevel_whenThePanelRenders_thenEachIsAnAlertInTheOrderReported() {
        // given
        FeedbackPage page = withEveryLevel();

        // when
        tester.startPage(page);

        // then
        assertThat(alerts()).extracting(TagTester::getValue)
                .containsExactly("<span wicket:id=\"message\" class=\"sw-alert-description\">Debug message</span>",
                        "<span wicket:id=\"message\" class=\"sw-alert-description\">Info message</span>",
                        "<span wicket:id=\"message\" class=\"sw-alert-description\">Success message</span>",
                        "<span wicket:id=\"message\" class=\"sw-alert-description\">Warning message</span>",
                        "<span wicket:id=\"message\" class=\"sw-alert-description\">Error message</span>",
                        "<span wicket:id=\"message\" class=\"sw-alert-description\">Fatal message</span>");
    }

    @Test
    void givenAMessageOfEveryLevel_whenThePanelRenders_thenEachAlertHasItsLevelAndTheLevelsVariant() {
        // given
        FeedbackPage page = withEveryLevel();

        // when
        tester.startPage(page);

        // then
        assertThat(alerts()).extracting(tag -> tag.getAttribute("data-variant"))
                .containsExactly(null, "info", "success", "warning", "destructive", "destructive");
        assertThat(alerts()).extracting(tag -> tag.getAttribute("data-level"))
                .containsExactly("debug", "info", "success", "warning", "error", "fatal");
    }

    @Test
    void givenAFormWithAFieldError_whenItIsSubmittedOverAjax_thenThePanelShowsTheFormsErrorButNotTheFieldsWhichShowsItself() {
        // given
        tester.startPage(new FeedbackPage(false));
        String feedback = idOf("feedback");

        // when
        submitEmptyName();

        // then
        assertThat(html()).contains("<component id=\"" + feedback + "\"", "Please fix the errors.", "Shadwick.fieldFeedback(");
        assertThat(count("is required")).isEqualTo(1);
    }

    @Test
    void givenThePanel_whenAnAjaxRequestReportsAMessage_thenThePanelShowsIt() {
        // given
        tester.startPage(new FeedbackPage(false));
        String feedback = idOf("feedback");

        // when
        tester.clickLink("success");

        // then
        assertThat(html()).contains("<component id=\"" + feedback + "\"", "Saved.");
    }

    @Test
    void givenThePanelShowingAMessage_whenTheNextAjaxRequestHasNone_thenThePanelIsUpdatedWithoutIt() {
        // given
        tester.startPage(new FeedbackPage(false));
        String feedback = idOf("feedback");
        tester.clickLink("success");
        tester.cleanupFeedbackMessages();

        // when
        tester.clickLink("nothing");

        // then
        assertThat(html()).contains("<component id=\"" + feedback + "\"").doesNotContain("Saved.");
    }

    @Test
    void givenThePanelShowingNothing_whenAnAjaxRequestHasNoMessage_thenThePanelStaysOutOfTheResponse() {
        // given
        tester.startPage(new FeedbackPage(false));
        tester.clickLink("success");
        tester.cleanupFeedbackMessages();
        tester.clickLink("nothing");
        tester.cleanupFeedbackMessages();

        // when
        tester.clickLink("nothing");

        // then
        assertThat(html()).doesNotContain("id=\"feedback");
    }

    @Test
    void givenToastsAndMessages_whenThePageRenders_thenEachMessageIsAToastOfItsLevel() {
        // given
        FeedbackPage page = new FeedbackPage(true);
        page.info("Info message");
        page.error("Error message");

        // when
        tester.startPage(page);

        // then
        assertThat(html())
                .contains("Shadwick.toast(\"Info message\",\"info\",\"Dismiss notification\",\"Notifications (Alt+T)\")")
                .contains("Shadwick.toast(\"Error message\",\"error\",\"Dismiss notification\",\"Notifications (Alt+T)\")");
    }

    @Test
    void givenToastsAndMessagesOfSeveralLevels_whenThePageRenders_thenTheyAreToastedByLevelTheMostSevereLast() {
        // given
        FeedbackPage page = new FeedbackPage(true);
        page.error("First error");
        page.success("Saved.");
        page.info("Info message");
        page.error("Second error");

        // when
        tester.startPage(page);

        // then
        assertThat(toastMessages()).containsExactly("Info message", "Saved.", "First error", "Second error");
    }

    @Test
    void givenToasts_whenAnAjaxRequestReportsSeveralLevels_thenTheyAreToastedByLevelTheMostSevereLast() {
        // given
        tester.startPage(new FeedbackPage(true));

        // when
        tester.clickLink("several");

        // then
        assertThat(toastMessages()).containsExactly("Noted.", "Careful.", "Failed.", "Fatal.");
    }

    @Test
    void givenToastsAndASessionMessage_whenThePageRenders_thenItIsToasted() {
        // given
        tester.getSession().success("Welcome back.");

        // when
        tester.startPage(new FeedbackPage(true));

        // then
        assertThat(html()).contains("Shadwick.toast(\"Welcome back.\",\"success\",\"Dismiss notification\",\"Notifications (Alt+T)\")");
    }

    @Test
    void givenTwoToastBehaviorsAndAMessageWithScript_whenThePageRenders_thenItIsToastedOnceWithTheScriptQuoted() {
        // given
        FeedbackPage page = new FeedbackPage(true);
        page.add(Sw.Behaviors.feedbackToasts());
        page.info("</script><script>alert('unsafe')</script>");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.toast(").contains("\\u003cscript>").doesNotContain("<script>alert('unsafe')</script>");
    }

    @Test
    void givenToasts_whenAnAjaxRequestReportsAMessageWithoutAddingAnything_thenItIsToastedOnce() {
        // given
        tester.startPage(new FeedbackPage(true));

        // when
        tester.clickLink("success");

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.toast(\"Saved.\"").contains(",\"success\",");
    }

    @Test
    void givenAToastedMessage_whenTheNextAjaxRequestHasNone_thenNothingIsToasted() {
        // given
        tester.startPage(new FeedbackPage(true));
        tester.clickLink("success");

        // when
        tester.clickLink("nothing");

        // then
        assertThat(html()).doesNotContain("Shadwick.toast");
    }

    @Test
    void givenToastsAndAFormWithAFieldError_whenItIsSubmittedOverAjax_thenOnlyTheFormsErrorIsToasted() {
        // given
        tester.startPage(new FeedbackPage(true));

        // when
        submitEmptyName();

        // then
        assertThat(html()).contains("Shadwick.toast(\"Please fix the errors.\",\"error\",\"Dismiss notification\",\"Notifications (Alt+T)\")")
                .doesNotContain("Shadwick.toast(\"'Name' is required.\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ajax", "plain"})
    void givenAFormWithItsOwnPanelAndAPagePanel_whenItsSubmissionFails_thenTheFormsErrorIsShownOnce(String button) {
        // given
        tester.startPage(new FencePage(false));

        // when
        submitEmptyName(button);

        // then
        assertThat(count("Please fix the errors.")).isEqualTo(1);
    }

    @Test
    void givenAFormWithItsOwnPanel_whenItsAjaxSubmissionFails_thenItsPanelIsUpdated() {
        // given
        tester.startPage(new FencePage(false));
        String formFeedback = idOf("formFeedback");

        // when
        submitEmptyName("ajax");

        // then
        assertThat(html()).contains("<component id=\"" + formFeedback + "\"");
    }

    @Test
    void givenAFormWithItsOwnPanel_whenItsPlainSubmissionFails_thenItsPanelShowsTheFormsError() {
        // given
        tester.startPage(new FencePage(false));

        // when
        submitEmptyName("plain");

        // then
        assertThat(tester.getTagByWicketId("formFeedback").getValue()).contains("Please fix the errors.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ajax", "plain"})
    void givenAFormWithItsOwnPanelAndToasts_whenItsSubmissionFails_thenItsPanelShowsTheErrorAndNothingIsToasted(String button) {
        // given
        tester.startPage(new FencePage(true));

        // when
        submitEmptyName(button);

        // then
        assertThat(count("Please fix the errors.")).isEqualTo(1);
        assertThat(toastMessages()).isEmpty();
    }

    @Test
    void givenAFormWithItsOwnPanelAndToasts_whenAMessageIsReportedOutsideTheForm_thenItIsToasted() {
        // given
        tester.startPage(new FencePage(true));

        // when
        tester.clickLink("outside");

        // then
        assertThat(toastMessages()).containsExactly("Saved.");
    }

    @Test
    void whenAPageWithAFormWithItsOwnPanelIsMade_thenTheFormIsAFence() {
        // when
        FencePage page = new FencePage(true);

        // then
        assertThat(SwFeedbackPanel.isFence(page.form)).isTrue();
    }

    @Test
    void givenARenderedFormWithItsOwnPanel_whenThePanelIsRemoved_thenTheFormIsNoLongerAFence() {
        // given
        FencePage page = new FencePage(true);
        tester.startPage(page);

        // when
        page.form.get("formFeedback").remove();

        // then
        assertThat(SwFeedbackPanel.isFence(page.form)).isFalse();
    }

    @Test
    void givenAPageThatIsItsPanelsFenceWithToasts_whenAnAjaxRequestReportsMessages_thenThePanelShowsThePagesAndToastsOnlyTheSessions() {
        // given
        tester.startPage(new PageFencePage());
        String feedback = idOf("feedback");

        // when
        tester.clickLink("save");

        // then
        assertThat(html()).contains("<component id=\"" + feedback + "\"");
        assertThat(count("Saved.")).isEqualTo(1);
        assertThat(toastMessages()).containsExactly("Welcome back.");
    }
}

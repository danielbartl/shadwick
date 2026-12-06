package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.components.SwSubmitButton;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.event.Broadcast;
import org.apache.wicket.feedback.DefaultCleanupFeedbackMessageFilter;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.validator.StringValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Objects;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shadwick fields show the errors of an Ajax request themselves, without the handler adding
 * them to the AjaxRequestTarget.
 */
class AjaxFieldErrorsTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        // As in production: Wicket removes the messages it showed at the end of a request
        // (WicketTester keeps them)
        tester.getApplication().getApplicationSettings().setFeedbackMessageCleanupFilter(new DefaultCleanupFeedbackMessageFilter());
    }

    /**
     * A required field, one validated on its own when it loses the focus, buttons whose
     * handlers add nothing, add the form, send the target on or skip validation, and a link
     * outside the form.
     */
    public static class ErrorsPage extends WebPage implements IMarkupResourceStreamProvider {

        public final SwTextField<String> name;
        public final SwTextField<String> code;
        public final Form<Void> form;

        public ErrorsPage() {
            form = new Form<>("form");
            form.setOutputMarkupId(true);
            add(form);
            form.add(name = new SwTextField<String>("name", "Name", Model.of("")).setRequired(true));
            form.add(code = new SwTextField<String>("code", Model.of("Code"), Model.of(""), Model.of("Three letters"))
                    .addValidator(StringValidator.exactLength(3))
                    .add(new AjaxFormComponentUpdatingBehavior("blur") {
                        @Override
                        protected void onUpdate(AjaxRequestTarget target) {
                        }
                    }));
            form.add(SwSubmitButton.onSubmit("save", Model.of("Save"), target -> {
            }));
            form.add(SwSubmitButton.onSubmit("saveAndAdd", "Save", target -> target.add(form), target -> target.add(form)));
            form.add(SwSubmitButton.onSubmit("saveAndSend", "Save", target -> {
            }, target -> send(this, Broadcast.BREADTH, target)));
            form.add(new AjaxButton("cancel") {
            }.setDefaultFormProcessing(false));
            add(new AjaxLink<Void>("elsewhere") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body>"
                    + "<form wicket:id='form'><div wicket:id='name'></div><div wicket:id='code'></div>"
                    + "<button wicket:id='save'></button><button wicket:id='saveAndAdd'></button>"
                    + "<button wicket:id='saveAndSend'></button><button wicket:id='cancel'></button></form>"
                    + "<a wicket:id='elsewhere'>elsewhere</a>"
                    + "</body></html>");
        }
    }

    /** The markup ids a field rendered with: its root, its input and its error element. */
    record FieldIds(String field, String input, String error) {
    }

    private FieldIds ids(String field) {
        TagTester root = tester.getTagByWicketId(field);
        return new FieldIds(Objects.requireNonNull(root.getAttribute("id")), idInside(root, "input"), idInside(root, "error"));
    }

    private static String idInside(TagTester root, String wicketId) {
        return Objects.requireNonNull(TagTester.createTagByAttribute(root.getValue(), "wicket:id", wicketId).getAttribute("id"));
    }

    private ErrorsPage startPage() {
        return tester.startPage(new ErrorsPage());
    }

    private void submit(String button, String name) {
        tester.newFormTester("form").setValue("name:input", name);
        tester.executeAjaxEvent("form:" + button, "click");
    }

    private void blurCode(String code) {
        tester.newFormTester("form").setValue("code:input", code);
        tester.executeAjaxEvent("form:code:input", "blur");
    }

    private String response() {
        return tester.getLastResponseAsString();
    }

    private static String update(FieldIds field, String text, boolean invalid) {
        return "Shadwick.fieldFeedback(\"" + field.field() + "\",\"" + field.error() + "\",\"" + text + "\"," + invalid + ")";
    }

    private static String anyUpdate(FieldIds field) {
        return "Shadwick.fieldFeedback(\"" + field.field() + "\"";
    }

    private int count(String text) {
        return response().split(Pattern.quote(text), -1).length - 1;
    }

    /** The messages still waiting on a field's input; Wicket removes the ones it showed at the end of a request. */
    private static boolean hasUnshownMessages(BaseSwField<?, ?, ?> field) {
        return !field.getInput().getFeedbackMessages().isEmpty();
    }

    @Test
    void whenThePageRenders_thenItLoadsTheShadwickScriptThatShowsFieldErrors() {
        // when
        startPage();

        // then
        assertThat(response()).containsPattern("js/shadwick[^\"]*\\.js");
    }

    @Test
    void givenAnEmptyRequiredField_whenAButtonWhoseHandlerAddsNothingSubmits_thenTheFieldShowsTheError() {
        // given
        startPage();
        FieldIds name = ids("name");

        // when
        submit("save", "");

        // then
        assertThat(response()).contains(update(name, "'Name' is required.", true));
    }

    @Test
    void givenAnEmptyRequiredField_whenAButtonWhoseHandlerAddsNothingSubmits_thenNothingIsReRenderedSoFocusTypingAndLiveRegionStay() {
        // given
        startPage();
        FieldIds name = ids("name");

        // when
        submit("save", "");

        // then
        assertThat(response()).doesNotContain("<component id=\"" + name.field() + "\"", "<component id=\"" + name.input() + "\"",
                "<component id=\"" + name.error() + "\"");
    }

    @Test
    void givenAnEmptyRequiredField_whenItsErrorIsShownOverAjax_thenItCountsAsShown() {
        // given
        ErrorsPage page = startPage();

        // when
        submit("save", "");

        // then
        assertThat(hasUnshownMessages(page.name)).isFalse();
    }

    @Test
    void givenAShownError_whenTheFieldIsFixedAndSubmitted_thenTheErrorGoesAwayWithoutTheHandlerAddingTheField() {
        // given
        startPage();
        FieldIds name = ids("name");
        submit("save", "");

        // when
        submit("save", "Ada");

        // then
        assertThat(response()).doesNotContain("is required.").contains(update(name, "", false));
    }

    @Test
    void givenAShownError_whenTheSameErrorHappensAgain_thenItIsNotSentAgainButCountsAsShown() {
        // given
        ErrorsPage page = startPage();
        submit("save", "");

        // when
        submit("save", "");

        // then
        assertThat(response()).doesNotContain("<component", "Shadwick.fieldFeedback");
        assertThat(hasUnshownMessages(page.name)).isFalse();
    }

    @Test
    void givenAShownError_whenAnotherAjaxRequestRuns_thenTheErrorIsLeftAlone() {
        // given
        startPage();
        submit("save", "");

        // when
        tester.clickLink("elsewhere");

        // then
        assertThat(response()).doesNotContain("<component", "Shadwick.fieldFeedback");
    }

    @Test
    void givenAShownErrorAndAnotherAjaxRequest_whenTheFieldIsFixedAndSubmitted_thenTheErrorGoesAway() {
        // given
        startPage();
        FieldIds name = ids("name");
        submit("save", "");
        tester.clickLink("elsewhere");

        // when
        submit("save", "Ada");

        // then
        assertThat(response()).contains(update(name, "", false));
    }

    @Test
    void givenAShownError_whenAButtonThatSkipsValidationSubmits_thenTheErrorIsLeftAlone() {
        // given
        startPage();
        submit("save", "");

        // when
        submit("cancel", "Ada");

        // then
        assertThat(response()).doesNotContain("Shadwick.fieldFeedback");
    }

    @Test
    void givenAFieldValidatedOnBlur_whenItLosesTheFocusWithAnInvalidValue_thenOnlyItShowsItsError() {
        // given
        startPage();
        FieldIds code = ids("code");
        FieldIds name = ids("name");

        // when
        blurCode("ab");

        // then
        assertThat(response()).containsPattern(Pattern.quote(anyUpdate(code)) + ",\"[^\"]+\",\"[^\"]*Code[^\"]*\",true\\)")
                .doesNotContain(anyUpdate(name));
    }

    @Test
    void givenAFieldValidatedOnBlurShowingAnError_whenItLosesTheFocusWithAValidValue_thenTheErrorGoesAway() {
        // given
        startPage();
        FieldIds code = ids("code");
        blurCode("ab");

        // when
        blurCode("abc");

        // then
        assertThat(response()).contains(update(code, "", false));
    }

    @Test
    void givenAHandlerThatAddsTheForm_whenItSubmitsWithAnError_thenTheFieldIsRenderedOnceWithTheFormAndNoScriptUpdate() {
        // given
        startPage();
        String form = tester.getTagByWicketId("form").getAttribute("id");

        // when
        submit("saveAndAdd", "");

        // then
        assertThat(response()).contains("<component id=\"" + form + "\"", "data-invalid=\"true\"").doesNotContain("Shadwick.fieldFeedback");
        assertThat(count("is required.")).isEqualTo(1);
    }

    @Test
    void givenAHandlerThatSendsTheTargetOn_whenItSubmitsWithAnError_thenTheFieldIsUpdatedOnce() {
        // given
        startPage();
        FieldIds name = ids("name");

        // when
        submit("saveAndSend", "");

        // then
        assertThat(count(anyUpdate(name))).isEqualTo(1);
    }
}

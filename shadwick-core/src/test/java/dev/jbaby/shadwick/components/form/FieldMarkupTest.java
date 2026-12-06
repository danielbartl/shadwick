package dev.jbaby.shadwick.components.form;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** shadcn's field markup, and the ARIA attributes that tie its parts together. */
class FieldMarkupTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester input() {
        return tester.getTagByWicketId("input");
    }

    private static SwTextField<String> email() {
        return new SwTextField<>("email", "Email", Model.of(""));
    }

    private void renderInForm(SwTextField<String> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='email'></div></form>"));
    }

    private void submitEmpty() {
        FormTester formTester = tester.newFormTester("form");
        formTester.setValue("email:input", "");
        formTester.submit();
    }

    @Test
    void givenATextField_whenItRenders_thenItIsShadcnsFieldWithALabelForItsInput() {
        // given
        SwTextField<String> field = email();

        // when
        tester.startComponentInPage(field);

        // then
        TagTester label = TagTester.createTagByAttribute(html(), "class", "sw-label sw-field-label");
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-field").getAttribute("data-invalid")).isNull();
        assertThat(label.getName()).isEqualTo("label");
        assertThat(label.getAttribute("for")).isEqualTo(input().getAttribute("id"));
    }

    @Test
    void givenATextField_whenItRenders_thenItsInputIsShadcnsTextInputWithoutNativeRequired() {
        // given
        SwTextField<String> field = email();

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getAttribute("class")).isEqualTo("sw-input");
        assertThat(input().getAttribute("type")).isEqualTo("text");
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("false");
        assertThat(input().getAttribute("required")).isNull();
    }

    @Test
    void givenATextArea_whenItRenders_thenItsInputIsShadcnsTextarea() {
        // given
        SwTextArea<String> field = new SwTextArea<>("bio", "Bio", Model.of(""));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getName()).isEqualTo("textarea");
        assertThat(input().getAttribute("class")).isEqualTo("sw-textarea");
    }

    @Test
    void givenAFieldWithoutDescription_whenItRenders_thenTheInputIsDescribedByAnEmptyErrorStatus() {
        // given
        SwTextField<String> field = email();

        // when
        tester.startComponentInPage(field);

        // then
        TagTester error = tester.getTagByWicketId("error");
        assertThat(error.getAttribute("role")).isEqualTo("status");
        assertThat(error.getValue()).isEmpty();
        assertThat(input().getAttribute("aria-describedby")).isEqualTo(error.getAttribute("id"));
        assertThat(tester.getTagByWicketId("description")).isNull();
    }

    @Test
    void givenAFieldWithADescription_whenItRenders_thenTheInputIsDescribedByTheDescriptionAndTheError() {
        // given
        SwTextField<String> field = email().setDescription("We never share it.");

        // when
        tester.startComponentInPage(field);

        // then
        TagTester description = tester.getTagByWicketId("description");
        assertThat(description.getName()).isEqualTo("p");
        assertThat(description.getAttribute("class")).isEqualTo("sw-field-description");
        assertThat(description.getValue()).isEqualTo("We never share it.");
        assertThat(input().getAttribute("aria-describedby")).isEqualTo(description.getAttribute("id") + " " + tester.getTagByWicketId("error").getAttribute("id"));
    }

    @Test
    void givenARequiredFieldWithADescription_whenItIsSubmittedEmpty_thenItIsInvalidWithItsErrorBesideTheDescription() {
        // given
        renderInForm(email().setRequired(true).setDescription("We never share it."));

        // when
        submitEmpty();

        // then
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-field").getAttribute("data-invalid")).isEqualTo("true");
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(input().getAttribute("aria-required")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("error").getValue()).isEqualTo("&#039;Email&#039; is required.");
        assertThat(tester.getTagByWicketId("description").getValue()).isEqualTo("We never share it.");
    }

    @Test
    void whenAPageWithFieldsRenders_thenItHasTheStylesheetAndScriptAndNoInlineStylesOrHandlers() {
        // when
        tester.startPage(FieldTestPage.class);

        // then
        assertThat(html()).containsPattern("css/shadwick-vega[^\"]*\\.css").containsPattern("js/shadwick[^\"]*\\.js")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }
}

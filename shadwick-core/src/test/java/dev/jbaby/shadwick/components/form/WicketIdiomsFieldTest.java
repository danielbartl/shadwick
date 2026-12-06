package dev.jbaby.shadwick.components.form;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.form.AjaxFormValidatingBehavior;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponentUpdatingBehavior;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.validator.PatternValidator;
import org.apache.wicket.validation.validator.StringValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shadwick form fields used the way Wicket developers use plain form components: inherited models, labels from
 * properties, Ajax re-rendering, add(validator).
 */
class WicketIdiomsFieldTest {
    private WicketTester tester;

    /** A form with one text field "field" to which the given behaviors are added, the way they are added to a form component. */
    public static class BehaviorPage extends WebPage implements IMarkupResourceStreamProvider {
        public BehaviorPage(Behavior... behaviors) {
            Form<Void> form = new Form<>("form");
            add(form);
            SwTextField<String> field = new SwTextField<>("field", "Label", Model.of(""));
            form.add(field);
            field.add(behaviors);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><form wicket:id='form'><div wicket:id='field'></div></form></body></html>");
        }
    }

    static class NoOpChange extends AjaxFormComponentUpdatingBehavior {
        NoOpChange() {
            super("change");
        }

        @Override
        protected void onUpdate(AjaxRequestTarget target) {
        }
    }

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

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private TagTester fieldOf(String id) {
        return tag(id);
    }

    private TagTester inputOf(String id) {
        return TagTester.createTagByAttribute(fieldOf(id).getValue(), "name", id + ":input");
    }

    private TagTester errorOf(String id) {
        return TagTester.createTagByAttribute(fieldOf(id).getValue(), "class", "sw-field-error");
    }

    private TagTester labelOf(String id) {
        return TagTester.createTagByAttribute(fieldOf(id).getValue(), "wicket:id", "label");
    }

    private String inputId() {
        return Objects.requireNonNull(tag("input").getAttribute("id"));
    }

    private FormTester inForm(SwTextField<?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='" + field.getId() + "'></div></form>"));
        return tester.newFormTester("form");
    }

    private static void enter(FormTester form, String name, String value) {
        form.setValue(name + ":input", value);
        form.submit();
    }

    private static SwTextField<String> uppercaseReference() {
        return new SwTextField<>("code", "Reference", Model.of("")).setRequired(true).addValidator(new PatternValidator("[A-Z]+"));
    }

    private FieldTestPage pageOfAda() {
        FieldTestPage page = new FieldTestPage();
        page.person.name = "Ada";
        page.person.age = 36;
        page.person.bio = "Countess";
        return page;
    }

    @ParameterizedTest
    @CsvSource({"name,Full name", "age,Age", "nickname,nickname"})
    void givenFieldsWithoutLabels_whenThePageRenders_thenEachLabelIsLookedUpByIdOrIsTheId(String id, String label) {
        // given
        FieldTestPage page = new FieldTestPage();

        // when
        tester.startPage(page);

        // then
        assertThat(labelOf(id).getValue()).isEqualTo(label);
    }

    @Test
    void givenALabelFromProperties_whenTheRequiredFieldIsSubmittedEmpty_thenTheMessageUsesItAndIsShownEscapedInline() {
        // given
        tester.startPage(FieldTestPage.class);

        // when
        enter(tester.newFormTester("form"), "name", "");

        // then
        tester.assertErrorMessages("'Full name' is required.");
        assertThat(errorOf("name").getValue()).isEqualTo("&#039;Full name&#039; is required.");
    }

    @Test
    void givenACompoundPropertyModel_whenThePageRenders_thenEachFieldShowsItsProperty() {
        // given
        FieldTestPage page = pageOfAda();

        // when
        tester.startPage(page);

        // then
        assertThat(inputOf("name").getAttribute("value")).isEqualTo("Ada");
        assertThat(inputOf("age").getAttribute("value")).isEqualTo("36");
        assertThat(inputOf("bio").getValue()).isEqualTo("Countess");
    }

    @Test
    void givenACompoundPropertyModel_whenNewValuesAreSubmitted_thenEachPropertyHasItsValueInItsOwnType() {
        // given
        FieldTestPage page = tester.startPage(pageOfAda());
        FormTester form = tester.newFormTester("form");

        // when
        form.setValue("name:input", "Grace");
        form.setValue("age:input", "42");
        form.setValue("bio:input", "Admiral");
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(page.person.name).isEqualTo("Grace");
        assertThat(page.person.age).isEqualTo(42);
        assertThat(page.person.bio).isEqualTo("Admiral");
    }

    @Test
    void givenAFieldTheApplicationReRendersAfterAnAjaxSubmit_whenItFails_thenTheResponseHasTheInvalidFieldWithItsError() {
        // given
        tester.startPage(FieldTestPage.class);
        String nameId = Objects.requireNonNull(fieldOf("name").getAttribute("id"));
        tester.newFormTester("form").setValue("name:input", "");

        // when
        tester.executeAjaxEvent("form:submit", "click");

        // then
        assertThat(html()).contains("<component id=\"" + nameId + "\"", "data-invalid=\"true\"", "&#039;Full name&#039; is required.");
    }

    @Test
    void givenAFieldWithAClassInTheMarkup_whenThePageRenders_thenItsOwnTagHasAnIdAndKeepsTheClass() {
        // given
        FieldTestPage page = new FieldTestPage();

        // when
        tester.startPage(page);

        // then
        assertThat(fieldOf("name").getAttribute("id")).isNotBlank();
        assertThat(fieldOf("name").getAttribute("class")).isEqualTo("span-2");
    }

    @Test
    void givenAValidatorAddedToTheField_whenALongerValueIsSubmitted_thenTheInputIsInvalid() {
        // given
        tester.startPage(new BehaviorPage(StringValidator.maximumLength(3)));

        // when
        enter(tester.newFormTester("form"), "field", "toolong");

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAnAjaxChangeBehaviorAddedToTheField_whenThePageRenders_thenTheInputIsWhatItListensTo() {
        // given
        BehaviorPage page = new BehaviorPage(new NoOpChange());

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("\"c\":\"" + inputId() + "\",\"e\":\"change\"");
    }

    @Test
    void givenAnAttributeModifierAddedToTheField_whenItRenders_thenTheFieldsOwnTagHasTheAttribute() {
        // given
        BehaviorPage page = new BehaviorPage(AttributeModifier.append("class", "wide"));

        // when
        tester.startPage(page);

        // then
        assertThat(tag("field").getAttribute("class")).isEqualTo("wide");
        assertThat(tag("input").getAttribute("class")).doesNotContain("wide");
    }

    @Test
    void givenAnAjaxValidatingBehaviorAddedToTheField_whenThePageRenders_thenTheInputIsWhatItListensTo() {
        // given
        BehaviorPage page = new BehaviorPage(new AjaxFormValidatingBehavior("blur"));

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("\"c\":\"" + inputId() + "\",\"f\":\"" + tag("form").getAttribute("id") + "\",\"e\":\"blur\"");
    }

    @Test
    void givenAnUpdatingBehaviorAddedToTheField_whenThePageRenders_thenTheInputIsWhatItListensTo() {
        // given
        BehaviorPage page = new BehaviorPage(new FormComponentUpdatingBehavior());

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("'" + inputId() + "', 'change'");
    }

    @Test
    void givenAPlainModelWithAValue_whenANumberIsSubmitted_thenItIsConvertedToTheValuesType() {
        // given
        Model<Integer> age = Model.of(5);
        FormTester form = inForm(new SwTextField<>("age", "Age", age));

        // when
        enter(form, "age", "42");

        // then
        tester.assertNoErrorMessage();
        assertThat(age.getObject()).isEqualTo(42);
    }

    @Test
    void givenAnEmptyModelAndAnIntegerType_whenSomethingElseIsSubmitted_thenItIsNotAValidInteger() {
        // given
        FormTester form = inForm(new SwTextField<>("age", "Age", new Model<Integer>()).setType(Integer.class));

        // when
        enter(form, "age", "x");

        // then
        tester.assertErrorMessages("The value of 'Age' is not a valid Integer.");
    }

    @Test
    void givenAnEmptyModelAndAnIntegerType_whenANumberIsSubmitted_thenTheModelHasTheInteger() {
        // given
        Model<Integer> age = new Model<>();
        FormTester form = inForm(new SwTextField<>("age", "Age", age).setType(Integer.class));

        // when
        enter(form, "age", "42");

        // then
        assertThat(age.getObject()).isEqualTo(42);
    }

    @Test
    void givenALabelOnAFieldWithAnInheritedModel_whenItRenders_thenItShowsTheLabelAndTheProperty() {
        // given
        FieldTestPage.Person person = new FieldTestPage.Person();
        person.name = "Ada";
        Form<FieldTestPage.Person> form = new Form<>("form", new CompoundPropertyModel<>(person));
        form.add(new SwTextField<String>("name", "Your name"));

        // when
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='name'></div></form>"));

        // then
        assertThat(tag("label").getValue()).isEqualTo("Your name");
        assertThat(tag("input").getAttribute("value")).isEqualTo("Ada");
    }

    @Test
    void givenAnAttributeAddedToTheInput_whenTheFieldRenders_thenTheInputHasItAndTheFieldsTagDoesNot() {
        // given
        SwTextField<String> field = new SwTextField<String>("id", "Email", Model.of("")).addToInput(AttributeModifier.replace("autocomplete", "email"))
                .setPlaceholder("you@example.com");

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("autocomplete")).isEqualTo("email");
        assertThat(tag("input").getAttribute("placeholder")).isEqualTo("you@example.com");
        assertThat(tag("id").getAttribute("autocomplete")).isNull();
    }

    @Test
    void givenARequiredFieldWithAPattern_whenItRenders_thenWicketsNativeRequiredPatternAndPlaceholderAreLeftOut() {
        // given
        var field = uppercaseReference();

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("required")).isNull();
        assertThat(tag("input").getAttribute("pattern")).isNull();
        assertThat(tag("input").getAttribute("placeholder")).isNull();
        assertThat(tag("input").getAttribute("aria-required")).isEqualTo("true");
    }

    @Test
    void givenARequiredFieldWithAPattern_whenItIsSubmittedEmpty_thenTheServerStillRequiresIt() {
        // given
        FormTester form = inForm(uppercaseReference());

        // when
        enter(form, "code", "");

        // then
        assertThat(tag("error").getValue()).contains("required");
    }

    @Test
    void givenARequiredFieldWithAPattern_whenAValueNotMatchingItIsSubmitted_thenTheServerStillRefusesIt() {
        // given
        FormTester form = inForm(uppercaseReference());

        // when
        enter(form, "code", "abc");

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenNativeAttributesAddedToTheInputAfterConfiguration_whenTheFieldRenders_thenTheyAreKept() {
        // given
        var field = uppercaseReference().setPlaceholder("ABC")
                .addToInput(AttributeModifier.replace("required", "required"), AttributeModifier.replace("pattern", "[A-Z]+"));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("required")).isEqualTo("required");
        assertThat(tag("input").getAttribute("pattern")).isEqualTo("[A-Z]+");
        assertThat(tag("input").getAttribute("placeholder")).isEqualTo("ABC");
    }

    @Test
    void givenAField_whenItRenders_thenItsInputIsTheInputChildWithAShortName() {
        // given
        SwTextField<String> field = new SwTextField<>("email", "Email", Model.of(""));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag(BaseSwField.INPUT_ID).getAttribute("name")).isEqualTo("email:input");
    }

    @Test
    void givenATextFieldConfiguredFluently_whenItRenders_thenItShowsTheLabelAndPlaceholder() {
        // given
        SwTextField<String> text = new SwTextField<>("t", Model.of("")).setPlaceholder(Model.of("Type here")).setLabel(Model.of("Text"));

        // when
        tester.startComponentInPage(text);

        // then
        assertThat(tag("label").getValue()).isEqualTo("Text");
        assertThat(tag("input").getAttribute("placeholder")).isEqualTo("Type here");
    }

    @Test
    void givenATextAreaConfiguredFluently_whenItRenders_thenItIsRequiredAndDescribed() {
        // given
        SwTextArea<String> area = new SwTextArea<>("a", Model.of("")).setRequired(true).setDescription("Help");

        // when
        tester.startComponentInPage(area);

        // then
        assertThat(tag("input").getAttribute("aria-required")).isEqualTo("true");
        assertThat(tag("description").getValue()).isEqualTo("Help");
    }

    @Test
    void givenALabelSetOnTheField_whenItRenders_thenTheVisibleLabelShowsIt() {
        // given
        SwTextField<String> field = new SwTextField<String>("id", Model.of("")).setLabel(Model.of("Email"));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("label").getValue()).isEqualTo("Email");
    }

    @Test
    void givenALabelSetOnARequiredField_whenItIsSubmittedEmpty_thenTheMessageUsesTheLabel() {
        // given
        FormTester form = inForm(new SwTextField<String>("id", Model.of("")).setLabel(Model.of("Email")).setRequired(true));

        // when
        enter(form, "id", "");

        // then
        tester.assertErrorMessages("'Email' is required.");
    }
}

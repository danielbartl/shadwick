package dev.jbaby.shadwick.components.form;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class EverydayFieldsTest {
    private WicketTester tester;

    public static class Settings implements Serializable {
        public Integer value = 3;
    }

    static class DetachFlag extends Model<Integer> {
        boolean detached;

        DetachFlag(Integer value) {
            super(value);
        }

        @Override
        public void detach() {
            detached = true;
        }
    }

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private static BaseSwField<String, ?, ?> field(String type, Model<String> model) {
        return switch (type) {
            case "email" -> new SwEmailField("value", "Email", model);
            case "url" -> new SwUrlField("value", "Website", model);
            case "password" -> new SwPasswordField("value", "Password", model);
            case "search" -> new SwSearchField("value", "Search", model);
            case "tel" -> new SwTelField("value", "Telephone", model);
            default -> throw new IllegalArgumentException(type);
        };
    }

    private FormTester form(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
        return tester.newFormTester("form");
    }

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private static void enter(FormTester form, String value) {
        form.setValue("value:input", value);
        form.submit();
    }

    /** A form with a field bound by a compound property model to these settings. */
    private FormTester inheriting(Settings settings, SwNumberField<Integer> field) {
        Form<Settings> form = new Form<>("form", new CompoundPropertyModel<>(settings));
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
        return tester.newFormTester("form");
    }

    private static BaseSwField<String, ?, ?> described(String type) {
        return field(type, Model.of("<secret>\"&")).setDescription("Help <text>").setPlaceholder("Type here");
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "url", "password", "search", "tel"})
    void givenAFieldOfANativeType_whenItRenders_thenItsInputHasThatTypeAndIsLabelledDescribedAndPlaceheld(String type) {
        // given
        var field = described(type);

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo(type);
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input");
        assertThat(tag("label").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
        assertThat(tag("input").getAttribute("aria-describedby")).contains(tag("description").getAttribute("id"));
        assertThat(tag("description").getValue()).isEqualTo("Help &lt;text&gt;");
        assertThat(tag("input").getAttribute("placeholder")).isEqualTo("Type here");
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "url", "search", "tel"})
    void givenAValueWithMarkup_whenATextFieldRenders_thenTheValueIsEscaped(String type) {
        // given
        var field = described(type);

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(html()).contains("&lt;secret&gt;");
    }

    @Test
    void givenAPassword_whenThePasswordFieldRenders_thenThePasswordIsNotInThePage() {
        // given
        var field = described("password");

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(html()).doesNotContain("secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "url"})
    void givenAnAddressField_whenSomethingThatIsNoAddressIsSubmitted_thenTheServerRefusesIt(String type) {
        // given
        Model<String> model = Model.of("");
        FormTester form = form(field(type, model));

        // when
        enter(form, "not an address");

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tag("error").getValue()).isNotEmpty();
        assertThat(model.getObject()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"email,ada@example.com", "url,https://example.com", "tel,+49 (30) 123-456", "search,wicket components"})
    void givenATextField_whenAValidValueIsSubmitted_thenTheModelHasIt(String type, String value) {
        // given
        Model<String> model = Model.of("");
        FormTester form = form(field(type, model));

        // when
        enter(form, value);

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(value);
    }

    @Test
    void givenAnEmailField_whenAnInvalidAddressIsSubmitted_thenItIsRefusedAndTheModelKept() {
        // given
        Model<String> model = Model.of("ada@example.com");
        FormTester form = form(new SwEmailField("value", "Email", model));

        // when
        enter(form, "not-an-address");

        // then
        assertThat(tag("error").getValue()).contains("not a valid email address");
        assertThat(model.getObject()).isEqualTo("ada@example.com");
    }

    @Test
    void givenAnEmailFieldWithoutAddressValidation_whenAnInvalidAddressIsSubmitted_thenTheModelHasItWithoutAnError() {
        // given
        Model<String> model = Model.of("ada@example.com");
        FormTester form = form(new SwEmailField("value", "Email", model).setAddressValidation(false));

        // when
        enter(form, "not-an-address");

        // then
        assertThat(model.getObject()).isEqualTo("not-an-address");
        assertThat(tag("error").getValue()).isEmpty();
    }

    @Test
    void givenAnEmailFieldWithoutAddressValidation_whenItRenders_thenItIsStillAnEmailInput() {
        // given
        var field = new SwEmailField("value", "Email", Model.of("")).setAddressValidation(false);

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("email");
    }

    @Test
    void givenAPasswordFieldThatIsNotRequired_whenItIsSubmittedEmpty_thenThereIsNoError() {
        // given
        Model<String> model = Model.of("old");
        FormTester form = form(new SwPasswordField("value", "Password", model).setRequired(false));

        // when
        enter(form, "");

        // then
        assertThat(tag("error").getValue()).isEmpty();
        assertThat(model.getObject()).isNull();
    }

    @Test
    void givenAPasswordFieldWithoutSettings_whenItIsSubmittedEmpty_thenItIsRequiredAndThePasswordIsNotEchoed() {
        // given
        FormTester form = form(new SwPasswordField("value", "Password", Model.of("do-not-echo")));

        // when
        enter(form, "");

        // then
        assertThat(tag("error").getValue()).contains("required");
        assertThat(html()).doesNotContain("do-not-echo");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "11", "nonsense"})
    void givenANumberFieldFromOneToTen_whenAValueOutsideOrNoNumberIsSubmitted_thenItIsRefusedAndTheModelKept(String invalid) {
        // given
        Model<Integer> model = Model.of(2);
        FormTester form = form(new SwNumberField<>("value", "Seats", model).setMin(1).setMax(10).setStep(1));

        // when
        enter(form, invalid);

        // then
        assertThat(tag("error").getValue()).isNotEmpty();
        assertThat(model.getObject()).isEqualTo(2);
    }

    @Test
    void givenANumberFieldFromOneToTen_whenSevenIsSubmitted_thenTheModelIsSeven() {
        // given
        Model<Integer> model = Model.of(2);
        FormTester form = form(new SwNumberField<>("value", "Seats", model).setMin(1).setMax(10).setStep(1));

        // when
        enter(form, "7");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(7);
    }

    @Test
    void givenAGermanSession_whenADecimalNumberFieldRenders_thenItsValueAndStepAreInHtmlNumberFormat() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        form(new SwNumberField<>("value", "Budget", Model.of(new BigDecimal("12.5"))).setMin(BigDecimal.ZERO).setMax(new BigDecimal("100"))
                .setStep(new BigDecimal("0.5")));

        // then
        assertThat(tag("input").getAttribute("value")).isEqualTo("12.5");
        assertThat(tag("input").getAttribute("step")).isEqualTo("0.5");
    }

    @Test
    void givenAGermanSession_whenADecimalInHtmlNumberFormatIsSubmitted_thenTheModelHasIt() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        Model<BigDecimal> model = Model.of(new BigDecimal("12.5"));
        FormTester form = form(new SwNumberField<>("value", "Budget", model).setMin(BigDecimal.ZERO).setMax(new BigDecimal("100"))
                .setStep(new BigDecimal("0.5")));

        // when
        enter(form, "14.5");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo("14.5");
    }

    @Test
    void givenAnEmptyModelAndAnExplicitType_whenANumberIsSubmitted_thenTheModelHasItInThatType() {
        // given
        Model<Long> model = Model.of();
        FormTester form = form(new SwNumberField<>("value", "Count", model).setType(Long.class));

        // when
        enter(form, "123");

        // then
        assertThat(model.getObject()).isEqualTo(123L);
    }

    @Test
    void givenAnOptionalNumberField_whenItIsSubmittedEmpty_thenTheModelIsCleared() {
        // given
        Model<Long> model = Model.of(5L);
        FormTester form = form(new SwNumberField<>("value", "Count", model).setType(Long.class));

        // when
        enter(form, "");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isNull();
    }

    @Test
    void givenAMaximumModel_whenTheNumberFieldRenders_thenItIsDetached() {
        // given
        var max = new DetachFlag(10);

        // when
        form(new SwNumberField<>("value", Model.of(2)).setMin(Model.of(0)).setMax(max).setStep(Model.of(2)));

        // then
        assertThat(max.detached).isTrue();
    }

    @Test
    void givenAMaximumModelChangedAfterTheFieldWasMade_whenItRenders_thenItShowsTheNewMaximum() {
        // given
        var max = Model.of(10);
        var field = new SwNumberField<>("value", Model.of(2)).setMin(Model.of(0)).setMax(max).setStep(Model.of(2));
        max.setObject(20);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("max")).isEqualTo("20");
    }

    @Test
    void givenAZeroStep_whenTheNumberFieldRenders_thenAnyStepIsAllowed() {
        // given
        var field = new SwNumberField<>("value", Model.of(2)).setStep(0);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("step")).isEqualTo("any");
    }

    @Test
    void givenACompoundPropertyModel_whenANumberIsSubmitted_thenThePropertyHasIt() {
        // given
        Settings settings = new Settings();
        FormTester form = inheriting(settings, new SwNumberField<Integer>("value").setMin(0).setMax(10));

        // when
        enter(form, "8");

        // then
        assertThat(settings.value).isEqualTo(8);
    }

    @Test
    void givenADisabledNumberField_whenANumberIsForgedIntoTheRequest_thenThePropertyKeepsItsValue() {
        // given
        Settings settings = new Settings();
        var field = new SwNumberField<Integer>("value").setMin(0).setMax(10);
        field.setEnabled(false);
        FormTester form = inheriting(settings, field);

        // when
        enter(form, "9");

        // then
        assertThat(settings.value).isEqualTo(3);
    }
}

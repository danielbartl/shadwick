package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.components.SwFieldset;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponentPanel;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.ValidationError;
import org.apache.wicket.validation.validator.StringValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormCompletionTest {
    private WicketTester tester;

    private static class CountingModel<T extends Serializable> extends Model<T> {
        int detaches;

        CountingModel(T value) {
            super(value);
        }

        @Override
        public void detach() {
            detaches++;
        }
    }

    /** A compound reference of one part of at least three letters, described by a caller's own element. */
    public static class Compound extends FormComponentPanel<String> implements IMarkupResourceStreamProvider {
        final TextField<String> part;

        public Compound(String id, IModel<String> model) {
            super(id, model);
            part = new TextField<>("part", Model.of(model.getObject()));
            part.setLabel(Model.of("Reference"));
            part.add(StringValidator.minimumLength(3));
            part.add(AttributeModifier.replace("aria-describedby", "outside"));
            add(part);
        }

        @Override
        public void convertInput() {
            setConvertedInput(part.getConvertedInput());
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<wicket:panel><label for='compound-part'>Code</label><input wicket:id='part' id='compound-part'/>"
                    + "<span id='outside'>Three letters</span></wicket:panel>");
        }
    }

    @BeforeEach
    void start() {
        tester = new WicketTester();
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private void render(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
    }

    private void submit(String text) {
        var form = tester.newFormTester("form");
        form.setValue("value:input", text);
        form.submit();
    }

    private void submitPart(String text) {
        var form = tester.newFormTester("form");
        form.setValue("value:input:part", text);
        form.submit();
    }

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private static SwMoneyField dollars(IModel<BigDecimal> model) {
        return new SwMoneyField("value", "Amount", model).setCurrency(Currency.getInstance("USD"));
    }

    private void renderFieldset(SwFieldset group, String markup) {
        tester.startComponentInPage(group, Markup.of(markup));
    }

    /** A disabled fieldset with a markup legend, a description and a money field. */
    private static SwFieldset disabledPrices() {
        var group = new SwFieldset("group", "Prices <gross>").setDescription("Before tax");
        group.add(new SwMoneyField("amount", "Amount", Model.of(BigDecimal.TEN)));
        group.add(AttributeModifier.replace("aria-describedby", "outside"));
        group.setEnabled(false);
        return group;
    }

    @ParameterizedTest
    @CsvSource({"en-US,USD,'$1,234.565',1234.56", "de-DE,EUR,'1.234,575 EUR',1234.58", "fr-FR,EUR,'1 234,50 €',1234.50", "ja-JP,JPY,'JPY 1234.5',1234",
            "hr-HR,EUR,'1.234,50 EUR',1234.50"})
    void givenALocaleAndItsCurrency_whenAnAmountIsSubmitted_thenTheModelIsExactAndRoundedHalfEven(String locale, String currency, String text, String expected) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(locale));
        var model = Model.of(BigDecimal.ZERO);
        render(new SwMoneyField("value", "Amount", model).setCurrency(Currency.getInstance(currency)));

        // when
        submit(text);

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo(expected);
    }

    @Test
    void givenAMoneyField_whenItRenders_thenItIsATextInputWithADecimalKeyboard() {
        // given
        var field = dollars(Model.of(BigDecimal.ZERO));

        // when
        render(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("text");
        assertThat(tag("input").getAttribute("inputmode")).isEqualTo("decimal");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12,34.50", "1,23,456", "1$2", "$12$", "12USDUSD", "12junk", "NaN", "Infinity", "1e3", "--12", ".", "$", "USD"})
    void givenAnEnglishDollarField_whenAMalformedAmountIsSubmitted_thenTheModelIsKeptAndTheErrorNamesTheField(String value) {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(new BigDecimal("9.00"));
        render(dollars(model));

        // when
        submit(value);

        // then
        assertThat(model.getObject()).isEqualTo(new BigDecimal("9.00"));
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tag("error").getValue()).contains("Amount").doesNotContain("${");
    }

    @Test
    void givenACurrencyWithoutMinorUnits_whenAHugePreciseAmountIsSubmitted_thenItIsKeptWithoutFloatingPointLoss() {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.ZERO);
        render(new SwMoneyField("value", "Amount", model).setCurrency(Currency.getInstance("XXX")));

        // when
        submit("90071992547409931234567890.125");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(new BigDecimal("90071992547409931234567890.12"));
    }

    @Test
    void givenAGermanPercentFieldWithThreeDecimals_whenAPercentageIsSubmitted_thenTheModelIsInDisplayedUnitsRoundedToThree() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        var model = Model.of(BigDecimal.ZERO);
        render(new SwPercentField("value", "Tax", model).setFractionDigits(3));

        // when
        submit("19,1255 %");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(new BigDecimal("19.126"));
    }

    @Test
    void givenAPercentField_whenNegativeDecimalsAreSet_thenTheyAreRefused() {
        // given
        var field = new SwPercentField("value", "Tax", Model.of(BigDecimal.ZERO));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setFractionDigits(-1));
    }

    @Test
    void givenACurrencyModelChangedToYenAndAWidenedMaximum_whenAnAmountIsSubmitted_thenItIsConvertedAndCheckedWithTheNewSettings() {
        // given
        tester.getSession().setLocale(Locale.US);
        var currency = Model.of(Currency.getInstance("USD"));
        var model = Model.of(BigDecimal.TEN);
        render(new SwMoneyField("value", "Amount", model).setCurrency(currency).setMin(BigDecimal.ZERO).setMax(BigDecimal.TEN).setMax(new BigDecimal("100")));
        currency.setObject(Currency.getInstance("JPY"));

        // when
        submit("25.5");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(new BigDecimal("26"));
    }

    @Test
    void givenAMoneyFieldWithAMaximum_whenAMinimumAboveItIsSet_thenItIsRefused() {
        // given
        var field = dollars(Model.of(BigDecimal.TEN)).setMax(new BigDecimal("100"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setMin(new BigDecimal("101")));
    }

    @Test
    void givenBoundsThatWereCleared_whenAnAmountOutsideThemIsSubmitted_thenItIsAccepted() {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.TEN);
        render(dollars(model).setMin(BigDecimal.ZERO).setMax(new BigDecimal("100")).setMin((BigDecimal) null).setMax((BigDecimal) null));

        // when
        submit("-500");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo("-500");
    }

    @Test
    void givenARequiredMoneyField_whenItIsSubmittedEmpty_thenTheModelKeepsThePreviousAmountAndTheErrorIsShown() {
        // given
        var model = Model.of(BigDecimal.TEN);
        render(new SwMoneyField("value", "Amount", model).setRequired(true));

        // when
        submit("");

        // then
        assertThat(model.getObject()).isEqualTo(BigDecimal.TEN);
        assertThat(tag("error").getValue()).isNotBlank();
    }

    @Test
    void givenARangeFieldWithDefaults_whenItRenders_thenItIsANativeRangeFromZeroToOneHundredInWholeSteps() {
        // given
        var field = new SwRangeField<>("value", "Volume", Model.of(new BigDecimal("50")));

        // when
        render(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("range");
        assertThat(tag("input").getAttribute("min")).isEqualTo("0");
        assertThat(tag("input").getAttribute("max")).isEqualTo("100");
        assertThat(tag("input").getAttribute("step")).isEqualTo("1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "101", "12.5"})
    void givenARangeFieldWithDefaults_whenAValueOutsideTheRangeOrStepIsSubmitted_thenTheServerRefusesIt(String invalid) {
        // given
        var model = Model.of(new BigDecimal("50"));
        render(new SwRangeField<>("value", "Volume", model));

        // when
        submit(invalid);

        // then
        assertThat(model.getObject()).isEqualTo(new BigDecimal("50"));
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenADecimalRangeWhoseStepsStartAtItsMinimum_whenAValueOnAStepIsSubmitted_thenItIsAccepted() {
        // given
        var model = Model.of(BigDecimal.ZERO);
        render(new SwRangeField<>("value", "Offset", model).setMin(Model.of(new BigDecimal("-1.25"))).setMax(Model.of(new BigDecimal("2.25")))
                .setStep(Model.of(new BigDecimal("0.5"))));

        // when
        submit("-0.75");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo("-0.75");
    }

    @Test
    void givenAStepModelChangedAfterRendering_whenAValueOnTheNewStepIsSubmitted_thenItIsAccepted() {
        // given
        var step = Model.of(new BigDecimal("0.5"));
        var model = Model.of(new BigDecimal("1"));
        render(new SwRangeField<>("value", "Offset", model).setMin(Model.of(new BigDecimal("-1.25"))).setMax(Model.of(new BigDecimal("2.25"))).setStep(step));
        step.setObject(new BigDecimal("0.25"));

        // when
        submit("0");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo("0");
    }

    @Test
    void givenARangeField_whenAZeroStepIsSet_thenItIsRefused() {
        // given
        var field = new SwRangeField<>("value", "Offset", Model.of(BigDecimal.ZERO));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setStep(BigDecimal.ZERO));
    }

    @Test
    void givenConstraintsSetOnTheNativeRangeInput_whenAValueOffTheStepIsSubmitted_thenTheModelIsKept() {
        // given
        var model = Model.of(10);
        var field = new SwRangeField<>("value", "Volume", model);
        field.getInput().setMinimum(5).setMaximum(15).setStep(5);
        render(field);

        // when
        submit("7");

        // then
        assertThat(model.getObject()).isEqualTo(10);
    }

    @Test
    void givenADisabledFieldset_whenItRenders_thenTheFieldsetAndItsFieldsAreNativelyDisabled() {
        // given
        var group = disabledPrices();

        // when
        renderFieldset(group, "<fieldset wicket:id='group'><div wicket:id='amount'></div></fieldset>");

        // then
        assertThat(tag("group").getAttribute("disabled")).isEqualTo("disabled");
        assertThat(tag("input").getAttribute("disabled")).isEqualTo("disabled");
    }

    @Test
    void givenAFieldsetLegendWithMarkup_whenItRenders_thenTheLegendIsEscaped() {
        // given
        var group = disabledPrices();

        // when
        renderFieldset(group, "<fieldset wicket:id='group'><div wicket:id='amount'></div></fieldset>");

        // then
        assertThat(tag("legend").getValue()).isEqualTo("Prices &lt;gross&gt;");
    }

    @Test
    void givenACustomFieldWithANestedRule_whenItsPartIsInvalid_thenTheModelIsKeptAndThePartShowsTheErrorBesideItsOwnDescription() {
        // given
        var model = Model.of("old");
        render(new SwCustomField<>("value", "Reference", model, Compound::new).setDescription("Use three letters"));

        // when
        submitPart("x");

        // then
        assertThat(model.getObject()).isEqualTo("old");
        assertThat(tag("error").getValue()).isNotBlank();
        assertThat(tag("part").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tag("part").getAttribute("aria-describedby")).contains("outside", tag("error").getAttribute("id"), tag("description").getAttribute("id"));
    }

    @Test
    void givenACustomFieldShowingANestedError_whenItsPartIsFixed_thenTheModelHasTheValue() {
        // given
        var model = Model.of("old");
        render(new SwCustomField<>("value", "Reference", model, Compound::new).setDescription("Use three letters"));
        submitPart("x");

        // when
        submitPart("ABC");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo("ABC");
    }

    @Test
    void givenAFactoryThatIgnoresTheRequestedId_whenTheCustomFieldMakesItsInput_thenItIsRefused() {
        // given
        var field = new SwCustomField<String>("value", (id, model) -> new TextField<>("wrong", model));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(field::getInput);
    }

    @Test
    void givenACurrencyModel_whenTheMoneyFieldRenders_thenItIsDetachedOnce() {
        // given
        var currency = new CountingModel<>(Currency.getInstance("EUR"));

        // when
        render(new SwMoneyField("value", "Amount", Model.of(BigDecimal.TEN)).setCurrency(currency));

        // then
        assertThat(currency.detaches).isEqualTo(1);
    }

    @Test
    void givenConstraintModels_whenTheRangeFieldRenders_thenEachIsDetachedOnce() {
        // given
        var min = new CountingModel<>(0);
        var max = new CountingModel<>(10);
        var step = new CountingModel<>(1);

        // when
        render(new SwRangeField<>("value", "Volume", Model.of(5)).setMin(min).setMax(max).setStep(step));

        // then
        assertThat(min.detaches).isEqualTo(1);
        assertThat(max.detaches).isEqualTo(1);
        assertThat(step.detaches).isEqualTo(1);
    }

    @Test
    void givenAFieldsetDescriptionAndACallersDescription_whenTheFieldsetRenders_thenTheGroupIsDescribedByBoth() {
        // given
        var group = new SwFieldset("group", "Settings").setDescription(Model.of("Grouped settings"));

        // when
        renderFieldset(group, "<fieldset wicket:id='group' aria-describedby='outside'></fieldset>");

        // then
        assertThat(tag("group").getAttribute("aria-describedby")).contains("outside", tag("description").getAttribute("id"));
    }

    @Test
    void givenAnEmptyFieldsetDescriptionModel_whenTheFieldsetRenders_thenOnlyTheCallersDescriptionIsLeft() {
        // given
        var group = new SwFieldset("group", "Settings").setDescription(Model.of(""));

        // when
        renderFieldset(group, "<fieldset wicket:id='group' aria-describedby='outside'></fieldset>");

        // then
        assertThat(tag("group").getAttribute("aria-describedby")).isEqualTo("outside");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-$12.50", "$-12.50", "-12.50 USD"})
    void givenADollarField_whenANegativeAmountIsSubmittedWithItsUnit_thenTheModelIsNegative(String text) {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.ZERO);
        render(dollars(model));

        // when
        submit(text);

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(new BigDecimal("-12.50"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "19%%", "1%9", "1,23%"})
    void givenAPercentField_whenAMalformedPercentageIsSubmitted_thenTheModelIsKept(String text) {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.TEN);
        render(new SwPercentField("value", "Rate", model));

        // when
        submit(text);

        // then
        assertThat(model.getObject()).isEqualTo(BigDecimal.TEN);
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAPercentField_whenOneHundredAndFiftyPercentIsSubmitted_thenItIsAcceptedWithoutImplicitBounds() {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.TEN);
        render(new SwPercentField("value", "Rate", model));

        // when
        submit("150%");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualByComparingTo("150");
    }

    @Test
    void givenAnOptionalPercentField_whenOnlySpacesAreSubmitted_thenTheModelIsCleared() {
        // given
        tester.getSession().setLocale(Locale.US);
        var model = Model.of(BigDecimal.TEN);
        render(new SwPercentField("value", "Rate", model));

        // when
        submit("  ");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isNull();
    }

    @Test
    void givenAValidatorOnTheWholeCustomField_whenItRejectsAValidPart_thenTheErrorIsInlineAndThePartIsInvalid() {
        // given
        render(new SwCustomField<>("value", "Reference", Model.of("ABC"), Compound::new)
                .addValidator(value -> value.error(new ValidationError("Combined reference rejected"))));

        // when
        submitPart("VALID");

        // then
        assertThat(tag("error").getValue()).isEqualTo("Combined reference rejected");
        assertThat(tag("part").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAZeroStepModel_whenTheRangeFieldRenders_thenItFails() {
        // given
        var field = new SwRangeField<>("value", "Volume", Model.of(5)).setStep(Model.of(0));

        // when / then
        assertThatThrownBy(() -> render(field)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    }
}

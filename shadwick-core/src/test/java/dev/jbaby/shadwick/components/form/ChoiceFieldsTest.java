package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.SwitchBehavior;
import dev.jbaby.shadwick.components.SwFeedbackPanel;
import dev.jbaby.shadwick.components.SwSubmitButton;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormChoiceComponentUpdatingBehavior;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.feedback.DefaultCleanupFeedbackMessageFilter;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.ValidationError;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Submission and rendered semantics, following Wicket Oat's choice-field and core-form tests. */
class ChoiceFieldsTest {
    private WicketTester tester;

    enum Kind { CHECKBOX, SWITCH }

    public record Option(String id, String label) implements Serializable {
    }

    public static class Preferences implements Serializable {
        public boolean accepted;
        public boolean notifications;
        public String contact;
    }

    /** Terms that must be accepted, a switch and a required radio group, all on one compound model, with Ajax change counters. */
    public static class ChoicesPage extends WebPage implements IMarkupResourceStreamProvider {
        final Preferences preferences = new Preferences();
        final SwCheckBox accepted;
        final SwRadioChoice<String> contact;
        int changes;

        public ChoicesPage() {
            Form<Preferences> form = new Form<>("form", new CompoundPropertyModel<>(preferences));
            add(form);
            form.add(accepted = new SwCheckBox("accepted"));
            accepted.setDescription("Accept before saving.").addValidator(value -> {
                if (!Boolean.TRUE.equals(value.getValue())) {
                    value.error(new ValidationError().setMessage("Accept the terms."));
                }
            });
            SwSwitch notifications = new SwSwitch("notifications");
            form.add(notifications);
            notifications.add(new AjaxFormComponentUpdatingBehavior("change") {
                @Override
                protected void onUpdate(AjaxRequestTarget target) {
                    changes++;
                }
            });
            form.add(contact = new SwRadioChoice<String>("contact", Model.ofList(List.of("Email", "SMS"))).setRequired(true)
                    .setDescription("Pick one contact method."));
            contact.add(new AjaxFormChoiceComponentUpdatingBehavior() {
                @Override
                protected void onUpdate(AjaxRequestTarget target) {
                    changes++;
                }
            });
            form.add(SwSubmitButton.onSubmit("save", "Save", target -> {
            }));
            form.add(new SwFeedbackPanel("feedback", form));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><form wicket:id='form'>"
                    + "<div wicket:id='accepted'></div><div wicket:id='notifications'></div><div wicket:id='contact'></div>"
                    + "<button wicket:id='save'></button><div wicket:id='feedback'></div></form></body></html>");
        }
    }

    /** The choices page whose terms checkbox is validated on every change. */
    public static class ValidatingOnChangePage extends ChoicesPage {
        public ValidatingOnChangePage() {
            accepted.add(new AjaxFormComponentUpdatingBehavior("change") {
                @Override
                protected void onUpdate(AjaxRequestTarget target) {
                }
            });
        }
    }

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        tester.getApplication().getApplicationSettings().setFeedbackMessageCleanupFilter(new DefaultCleanupFeedbackMessageFilter());
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private String markupId(String wicketId) {
        return Objects.requireNonNull(tag(wicketId).getAttribute("id"));
    }

    /** The id of the switch input, or of the radio group whose options have this name. */
    private String inputId(String name) {
        TagTester input = TagTester.createTagByAttribute(html(), "name", name);
        String id = Objects.requireNonNull(input.getAttribute("id"));
        return "radio".equals(input.getAttribute("type")) ? id.substring(0, id.lastIndexOf('-')) : id;
    }

    private List<TagTester> radios() {
        return TagTester.createTagsByAttribute(html(), "type", "radio", false);
    }

    private static BaseSwField<Boolean, CheckBox, ?> bool(Kind kind, Model<Boolean> value) {
        return kind == Kind.CHECKBOX ? new SwCheckBox("choice", "Enabled", value) : new SwSwitch("choice", "Enabled", value);
    }

    /** A field whose validator asks for it to be checked. */
    private static BaseSwField<Boolean, CheckBox, ?> consent(Kind kind) {
        return bool(kind, Model.of(false)).addValidator(value -> {
            if (!Boolean.TRUE.equals(value.getValue())) {
                value.error(new ValidationError().setMessage("Please enable this."));
            }
        });
    }

    private FormTester formWith(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='choice'></div></form>"));
        return tester.newFormTester("form");
    }

    private void check(boolean checked) {
        FormTester form = tester.newFormTester("form");
        form.setValue("choice:input", checked);
        form.submit();
    }

    private static SwRadioChoice<String> sizes() {
        return new SwRadioChoice<>("choice", "Size", Model.of("Medium"), Model.ofList(List.of("Small", "Medium", "Large"))).setRequired(true)
                .setDescription("Choose one size.");
    }

    private static SwRadioChoice<Option> plans(IModel<Option> selected) {
        return new SwRadioChoice<>("choice", "Plan", selected, Model.ofList(List.of(new Option("a\"<&", "<First>"), new Option("second", "<Second>"))),
                new ChoiceRenderer<>("label", "id"));
    }

    private static IModel<Boolean> alwaysMixed(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public Boolean getObject() {
                return true;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static IModel<List<String>> countingDetaches(List<String> options, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<String> getObject() {
                return options;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private void saveWithAjax() {
        tester.executeAjaxEvent("form:save", "click");
    }

    /** Fills in the terms and the first contact method and saves with Ajax. */
    private void saveValidChoices() {
        FormTester form = tester.newFormTester("form");
        form.setValue("accepted:input", true);
        form.select("contact:input", 0);
        saveWithAjax();
    }

    private void changeTerms(boolean accepted) {
        tester.newFormTester("form").setValue("accepted:input", accepted);
        tester.executeAjaxEvent("form:accepted:input", "change");
    }

    private static boolean keepsNoMessages(BaseSwField<?, ?, ?> field) {
        return field.getInput().getFeedbackMessages().isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACheckedField_whenItRenders_thenItIsACheckedNativeCheckboxWithoutAriaChecked(Kind kind) {
        // given
        var field = bool(kind, Model.of(true));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getName()).isEqualTo("input");
        assertThat(tag("input").getAttribute("type")).isEqualTo("checkbox");
        assertThat(tag("input").getAttribute("checked")).isEqualTo("checked");
        assertThat(tag("input").getAttribute("aria-checked")).isNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACheckboxOrSwitch_whenItRenders_thenOnlyTheSwitchHasTheSwitchRole(Kind kind) {
        // given
        var field = bool(kind, Model.of(true));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("role")).isEqualTo(kind == Kind.SWITCH ? "switch" : null);
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADescription_whenACheckboxOrSwitchRenders_thenItHasItsOwnLabelAndIsDescribedByTheDescriptionAndError(Kind kind) {
        // given
        var field = bool(kind, Model.of(true)).setDescription("You can change this later.");

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("label").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
        assertThat(tag("label").getValue()).doesNotContain("role=\"status\"");
        assertThat(tag("input").getAttribute("aria-describedby")).isEqualTo(tag("description").getAttribute("id") + " " + tag("error").getAttribute("id"));
    }

    @Test
    void givenAMixedModelThatIsTrue_whenTheCheckboxRenders_thenItStartsMixedWithItsMinusIndicator() {
        // given
        SwCheckBox field = new SwCheckBox("choice", "All projects", Model.of(false)).setIndeterminate(Model.of(true));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(field.isIndeterminate()).isTrue();
        assertThat(tag("input").getAttribute("data-sw-indeterminate")).isEqualTo("true");
        assertThat(html()).contains("sw-checkbox-indeterminate-indicator");
    }

    @Test
    void givenAMixedCheckboxWhoseModelTurnsFalse_whenItRendersAgain_thenItIsNotMixed() {
        // given
        Model<Boolean> mixed = Model.of(true);
        SwCheckBox field = new SwCheckBox("choice", "All projects", Model.of(false)).setIndeterminate(mixed);
        tester.startComponentInPage(field);
        mixed.setObject(false);

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("data-sw-indeterminate")).isNull();
    }

    @Test
    void givenAMixedModelWithoutValue_whenTheCheckboxRenders_thenItIsNotMixed() {
        // given
        SwCheckBox field = new SwCheckBox("choice", "All projects", Model.of(false)).setIndeterminate(Model.of((Boolean) null));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(field.isIndeterminate()).isFalse();
        assertThat(tag("input").getAttribute("data-sw-indeterminate")).isNull();
    }

    @Test
    void givenACheckboxMadeMixedWithABoolean_whenItRenders_thenItStartsMixed() {
        // given
        SwCheckBox field = new SwCheckBox("choice", "All projects", Model.of(false)).setIndeterminate(true);

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(tag("input").getAttribute("data-sw-indeterminate")).isEqualTo("true");
    }

    @Test
    void givenAMixedModel_whenTheCheckboxRenders_thenItIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();

        // when
        formWith(new SwCheckBox("choice", "All projects", Model.of(false)).setIndeterminate(alwaysMixed(detaches)));

        // then
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAMixedCheckbox_whenItIsSubmittedChecked_thenTheModelIsTrueAndItStaysMixedAsItsModelSays() {
        // given
        Model<Boolean> value = Model.of(false);
        formWith(new SwCheckBox("choice", "All projects", value).setIndeterminate(alwaysMixed(new AtomicInteger())));

        // when
        check(true);

        // then
        assertThat(value.getObject()).isTrue();
        assertThat(tag("input").getAttribute("data-sw-indeterminate")).isEqualTo("true");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnUncheckedField_whenItIsSubmittedChecked_thenTheModelIsTrue(Kind kind) {
        // given
        Model<Boolean> value = Model.of(false);
        formWith(bool(kind, value));

        // when
        check(true);

        // then
        assertThat(value.getObject()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACheckedField_whenItIsSubmittedUnchecked_thenTheModelIsFalse(Kind kind) {
        // given
        Model<Boolean> value = Model.of(true);
        formWith(bool(kind, value));

        // when
        check(false);

        // then
        assertThat(value.getObject()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledField_whenItRenders_thenTheInputIsDisabled(Kind kind) {
        // given
        var field = bool(kind, Model.of(false));
        field.setEnabled(false);

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("disabled")).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledField_whenACheckIsForgedIntoTheRequest_thenTheModelIsKept(Kind kind) {
        // given
        Model<Boolean> value = Model.of(false);
        var field = bool(kind, value);
        field.setEnabled(false);
        formWith(field);

        // when
        check(true);

        // then
        assertThat(value.getObject()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredCheckedField_whenItIsSubmittedUnchecked_thenItIsAcceptedAsWicketRequiresOnlyAValue(Kind kind) {
        // given
        Model<Boolean> value = Model.of(true);
        formWith(bool(kind, value).setRequired(true));

        // when
        check(false);

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAConsentValidator_whenTheFieldIsSubmittedUnchecked_thenItIsInvalidWithTheValidatorsMessage(Kind kind) {
        // given
        FormTester form = formWith(consent(kind));

        // when
        form.submit();

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tag("error").getValue()).isEqualTo("Please enable this.");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAConsentFieldShowingItsError_whenItIsSubmittedChecked_thenTheErrorIsGone(Kind kind) {
        // given
        formWith(consent(kind)).submit();

        // when
        check(true);

        // then
        assertThat(tag("error").getValue()).isEmpty();
    }

    @Test
    void givenASmallSwitch_whenItRenders_thenTheInputIsSmall() {
        // given
        SwSwitch toggle = new SwSwitch("choice", Model.of(true)).setDescription("Small switch").setSize(SwitchBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(tag("input").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenThePlainWicketCheckboxWithTheSwitchBehavior_whenItRenders_thenItIsASwitch() {
        // given
        CheckBox plain = new CheckBox("plain", Model.of(true));
        plain.add(Sw.Behaviors.swSwitch());

        // when
        tester.startComponentInPage(plain, Markup.of("<input wicket:id='plain' type='checkbox' aria-label='Notifications'/>"));

        // then
        assertThat(tag("plain").getAttribute("class")).isEqualTo("sw-switch");
        assertThat(tag("plain").getAttribute("role")).isEqualTo("switch");
    }

    @Test
    void givenARequiredRadioChoice_whenItRenders_thenItIsAFieldsetWithALegendLabellingARequiredRadioGroup() {
        // given
        var field = sizes();

        // when
        formWith(field);

        // then
        assertThat(tag("container").getName()).isEqualTo("fieldset");
        assertThat(tag("label").getName()).isEqualTo("legend");
        assertThat(tag("label").getAttribute("for")).isNull();
        assertThat(tag("input").getAttribute("role")).isEqualTo("radiogroup");
        assertThat(tag("input").getAttribute("aria-labelledby")).isEqualTo(tag("label").getAttribute("id"));
        assertThat(tag("input").getAttribute("aria-required")).isEqualTo("true");
        assertThat(tag("input").getValue()).doesNotContain("<br");
    }

    @Test
    void givenARadioChoiceWithADescription_whenItRenders_thenEachOptionIsANamedRadioDescribedLikeTheGroup() {
        // given
        var field = sizes();

        // when
        formWith(field);

        // then
        assertThat(radios()).hasSize(3).allSatisfy(option -> {
            assertThat(option.getAttribute("class")).isEqualTo("sw-radio-group-item");
            assertThat(option.getAttribute("aria-describedby")).isEqualTo(tag("input").getAttribute("aria-describedby"));
            assertThat(option.getAttribute("name")).isEqualTo("choice:input");
        });
    }

    @Test
    void givenMediumChosen_whenTheRadioChoiceRenders_thenOnlyMediumIsChecked() {
        // given
        var field = sizes();

        // when
        formWith(field);

        // then
        assertThat(radios()).extracting(option -> option.getAttribute("checked")).containsExactly(null, "checked", null);
    }

    @Test
    void givenAnInlineRadioChoice_whenItRenders_thenTheGroupIsHorizontal() {
        // given
        var field = new SwRadioChoice<>("choice", "Size", Model.<String>of(), Model.ofList(List.of("S", "M", "L"))).setInline(true);

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("data-orientation")).isEqualTo("horizontal");
    }

    @Test
    void givenAnInlineRadioChoice_whenAnOptionIsChosen_thenTheModelHasIt() {
        // given
        Model<String> selected = Model.of();
        FormTester form = formWith(new SwRadioChoice<>("choice", "Size", selected, Model.ofList(List.of("S", "M", "L"))).setInline(true));

        // when
        form.select("choice:input", 2);
        form.submit();

        // then
        assertThat(selected.getObject()).isEqualTo("L");
    }

    @Test
    void givenARequiredRadioChoiceWithNothingChosen_whenItIsSubmitted_thenTheErrorNamesItAndEveryOptionIsInvalid() {
        // given
        FormTester form = formWith(new SwRadioChoice<>("choice", "Size", new Model<String>(), Model.ofList(List.of("S", "M"))).setRequired(true));

        // when
        form.submit();

        // then
        assertThat(tag("error").getValue()).contains("Size", "is required.");
        assertThat(radios()).isNotEmpty().allSatisfy(option -> assertThat(option.getAttribute("aria-invalid")).isEqualTo("true"));
    }

    @Test
    void givenARendererWithMarkupInLabelsAndIds_whenTheRadioChoiceRenders_thenBothAreEscaped() {
        // given
        var field = plans(Model.of());

        // when
        formWith(field);

        // then
        assertThat(html()).contains("&lt;First&gt;", "&lt;Second&gt;", "a&quot;&lt;&amp;").doesNotContain("<First>");
    }

    @Test
    void givenARendererWithStableIds_whenAnOptionIsChosen_thenTheModelHasThatOption() {
        // given
        Model<Option> selected = Model.of();
        FormTester form = formWith(plans(selected));

        // when
        form.select("choice:input", 1);
        form.submit();

        // then
        assertThat(selected.getObject()).isEqualTo(new Option("second", "<Second>"));
    }

    @Test
    void givenADisabledRadioChoice_whenItRenders_thenEveryOptionIsDisabled() {
        // given
        var field = new SwRadioChoice<>("choice", "Size", Model.of("S"), Model.ofList(List.of("S", "M")));
        field.setEnabled(false);

        // when
        formWith(field);

        // then
        assertThat(radios()).isNotEmpty().allSatisfy(option -> assertThat(option.getAttribute("disabled")).isNotNull());
    }

    @Test
    void givenADisabledRadioChoice_whenAnotherOptionIsForgedIntoTheRequest_thenTheSelectionIsKept() {
        // given
        Model<String> selected = Model.of("S");
        var field = new SwRadioChoice<>("choice", "Size", selected, Model.ofList(List.of("S", "M")));
        field.setEnabled(false);
        FormTester form = formWith(field);

        // when
        form.select("choice:input", 1);
        form.submit();

        // then
        assertThat(selected.getObject()).isEqualTo("S");
    }

    @Test
    void givenAChoicesModel_whenTheRadioChoiceRenders_thenItIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();

        // when
        formWith(new SwRadioChoice<>("choice", "Size", Model.of("S"), countingDetaches(List.of("S", "M"), detaches)));

        // then
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAChoicesModelChangedAfterRendering_whenThePageRendersAgain_thenTheNewOptionIsShown() {
        // given
        Model<ArrayList<String>> options = new Model<>(new ArrayList<>(List.of("S", "M")));
        formWith(new SwRadioChoice<>("choice", "Size", Model.of("S"), options));
        options.setObject(new ArrayList<>(List.of("S", "M", "L")));

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(radios()).hasSize(3);
    }

    @Test
    void givenFieldsOnACompoundPropertyModel_whenThePageRenders_thenTheirLabelsComeFromProperties() {
        // given
        ChoicesPage page = new ChoicesPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagsByWicketId("label")).extracting(TagTester::getValue).containsExactly("Accept terms", "Send updates", "Contact preference");
    }

    @Test
    void givenFieldsOnACompoundPropertyModel_whenTheFormIsSubmitted_thenEveryPropertyHasItsValue() {
        // given
        ChoicesPage page = tester.startPage(new ChoicesPage());
        FormTester form = tester.newFormTester("form");

        // when
        form.setValue("accepted:input", true);
        form.setValue("notifications:input", true);
        form.select("contact:input", 1);
        form.submit("save");

        // then
        assertThat(page.preferences.accepted).isTrue();
        assertThat(page.preferences.notifications).isTrue();
        assertThat(page.preferences.contact).isEqualTo("SMS");
    }

    @Test
    void givenUnacceptedTermsAndNoContact_whenTheFormIsSavedWithAjax_thenErrorsAreShownInPlaceAndOnlyOnce() {
        // given
        ChoicesPage page = tester.startPage(new ChoicesPage());
        String acceptedId = markupId("accepted");
        String contactId = markupId("contact");

        // when
        saveWithAjax();

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "Accept the terms.", "Contact preference");
        assertThat(html()).doesNotContain("<component id=\"" + acceptedId + "\"", "<component id=\"" + contactId + "\"");
        assertThat(html().split("Accept the terms\\.", -1)).hasSize(2);
        assertThat(keepsNoMessages(page.accepted)).isTrue();
        assertThat(keepsNoMessages(page.contact)).isTrue();
    }

    @Test
    void givenErrorsShownAfterAnAjaxSave_whenTheChoicesAreFixedAndSaved_thenTheErrorsAreClearedAndTheContactIsSaved() {
        // given
        ChoicesPage page = tester.startPage(new ChoicesPage());
        saveWithAjax();

        // when
        saveValidChoices();

        // then
        assertThat(html()).contains(",\"\",false)").doesNotContain("Accept the terms.");
        assertThat(page.preferences.contact).isEqualTo("Email");
    }

    @Test
    void givenAjaxChangeBehaviorsOnASwitchAndARadioChoice_whenTheSwitchChanges_thenItsPropertyIsUpdatedAndTheBehaviorCalled() {
        // given
        ChoicesPage page = tester.startPage(new ChoicesPage());
        tester.newFormTester("form").setValue("notifications:input", true);

        // when
        tester.executeAjaxEvent("form:notifications:input", "change");

        // then
        assertThat(page.preferences.notifications).isTrue();
        assertThat(page.changes).isEqualTo(1);
    }

    @Test
    void givenAjaxChangeBehaviorsOnASwitchAndARadioChoice_whenTheRadioChoiceChanges_thenItsPropertyIsUpdatedAndTheBehaviorCalled() {
        // given
        ChoicesPage page = tester.startPage(new ChoicesPage());
        tester.newFormTester("form").select("contact:input", 1);

        // when
        tester.executeAjaxEvent("form:contact:input", "change");

        // then
        assertThat(page.preferences.contact).isEqualTo("SMS");
        assertThat(page.changes).isEqualTo(1);
    }

    @Test
    void givenAjaxChangeBehaviorsOnASwitchAndARadioChoice_whenThePageRenders_thenTheListenersAreOnTheNativeInputs() {
        // given
        ChoicesPage page = new ChoicesPage();

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("\"c\":\"" + inputId("notifications:input") + "\",\"e\":\"change\"", "\"c\":\"" + inputId("contact:input") + "\"");
    }

    @Test
    void givenTermsValidatedOnChange_whenTheyAreUnchecked_thenTheErrorIsShownInPlace() {
        // given
        tester.startPage(new ValidatingOnChangePage());
        String acceptedId = markupId("accepted");

        // when
        changeTerms(false);

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "Accept the terms.").doesNotContain("<component id=\"" + acceptedId + "\"");
    }

    @Test
    void givenTermsValidatedOnChangeShowingTheirError_whenTheyAreChecked_thenThePropertyIsTrueAndTheErrorCleared() {
        // given
        ValidatingOnChangePage page = tester.startPage(new ValidatingOnChangePage());
        changeTerms(false);

        // when
        changeTerms(true);

        // then
        assertThat(page.preferences.accepted).isTrue();
        assertThat(html()).contains(",\"\",false)").doesNotContain("Accept the terms.");
    }
}

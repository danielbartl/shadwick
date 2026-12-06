package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.behaviors.ToggleBehavior;
import dev.jbaby.shadwick.behaviors.ToggleGroupBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ToggleFieldsTest {
    private WicketTester tester;

    enum Kind { SINGLE, MULTIPLE }

    /** A toggle group of One, Two and Three and the model it writes to, nothing chosen. */
    record Subject(BaseSwToggleGroup<?, ?, ?> field, IModel<?> model) {
    }

    public record Option(String id, String label) implements Serializable {
    }

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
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

    private FormTester form(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='choice'></div></form>"));
        return tester.newFormTester("form");
    }

    private static Subject group(Kind kind) {
        var choices = Model.ofList(List.of("One", "Two", "Three"));
        if (kind == Kind.SINGLE) {
            var model = new Model<String>();
            return new Subject(new SwToggleChoice<>("choice", "Options", model, choices), model);
        }
        var model = Model.ofList(new ArrayList<String>());
        return new Subject(new SwToggleMultipleChoice<>("choice", "Options", model, choices), model);
    }

    /** Two options with markup in their labels and ids, Second chosen by its stable id. */
    private static Subject options(Kind kind) {
        var choices = Model.ofList(List.of(new Option("first\"<&", "<First>"), new Option("second", "<Second>")));
        var renderer = new ChoiceRenderer<Option>("label", "id");
        if (kind == Kind.SINGLE) {
            var model = new Model<Option>();
            return new Subject(new SwToggleChoice<>("choice", "Options", model, choices, renderer), model);
        }
        var model = Model.ofList(new ArrayList<Option>());
        return new Subject(new SwToggleMultipleChoice<>("choice", "Options", model, choices, renderer), model);
    }

    private static BaseSwToggleGroup<?, ?, ?> styled(BaseSwToggleGroup<?, ?, ?> group) {
        return group.setVariant(ToggleBehavior.Variant.OUTLINE).setSize(ToggleBehavior.Size.LARGE).setSpacing(0)
                .setOrientation(ToggleGroupBehavior.Orientation.VERTICAL).setDescription("Pick an option.");
    }

    private static SwToggle bold() {
        return new SwToggle("choice", "Bold", Model.of(true)).setIcon("pencil").setIconOnly(true).setVariant(ToggleBehavior.Variant.OUTLINE)
                .setSize(ToggleBehavior.Size.SMALL).setDescription("Emphasize text.");
    }

    /** A required toggle whose validator asks for it to be on. */
    private static SwToggle mustBeOn(IModel<Boolean> value) {
        var toggle = new SwToggle("choice", "Bold", value).setRequired(true);
        toggle.addValidator(validatable -> {
            if (!Boolean.TRUE.equals(validatable.getValue())) {
                validatable.error(new ValidationError().setMessage("Turn bold on."));
            }
        });
        return toggle;
    }

    private List<TagTester> optionInputs() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-toggle-input", false);
    }

    private static void chooseSecond(FormTester form, Kind kind) {
        if (kind == Kind.SINGLE) {
            form.select("choice:input", 1);
        } else {
            form.selectMultiple("choice:input", new int[]{1}, true);
        }
    }

    /** Two for a single choice; One and Three for a multiple one. */
    private static void chooseOptions(FormTester form, Kind kind) {
        if (kind == Kind.SINGLE) {
            form.select("choice:input", 1);
        } else {
            form.selectMultiple("choice:input", new int[]{0, 2}, true);
        }
    }

    @Test
    void givenAToggleThatIsOn_whenItRenders_thenItIsACheckedNativeCheckboxWithoutAriaPressed() {
        // given
        var field = bold();

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("checkbox");
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-toggle-input");
        assertThat(tag("input").getAttribute("checked")).isNotNull();
        assertThat(tag("input").getAttribute("aria-pressed")).isNull();
    }

    @Test
    void givenAnOutlineSmallToggle_whenItRenders_thenTheToggleIsALabelWithItsVariantAndSize() {
        // given
        var field = bold();

        // when
        form(field);

        // then
        assertThat(tag("toggle").getName()).isEqualTo("label");
        assertThat(tag("toggle").getAttribute("class")).isEqualTo("sw-toggle");
        assertThat(tag("toggle").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(tag("toggle").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenAnIconOnlyToggleWithADescription_whenItRenders_thenItsCaptionIsHiddenVisuallyAndTheInputIsDescribed() {
        // given
        var field = bold();

        // when
        form(field);

        // then
        assertThat(tag("label").getValue()).isEqualTo("Bold");
        assertThat(tag("label").getAttribute("class")).isEqualTo("sw-toggle-caption-hidden");
        assertThat(tag("input").getAttribute("aria-describedby")).contains(tag("description").getAttribute("id"));
    }

    @Test
    void givenARequiredToggleThatIsOn_whenItIsSubmittedOff_thenTheModelIsFalse() {
        // given
        Model<Boolean> value = Model.of(true);
        FormTester form = form(new SwToggle("choice", "Bold", value).setRequired(true));

        // when
        form.setValue("choice:input", false);
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isFalse();
    }

    @Test
    void givenAToggleWhoseValidatorWantsItOn_whenItIsSubmittedOff_thenItIsInvalid() {
        // given
        FormTester form = form(mustBeOn(Model.of(false)));

        // when
        form.submit();

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAToggleWhoseValidatorWantsItOn_whenItIsSubmittedOn_thenTheModelIsTrue() {
        // given
        Model<Boolean> value = Model.of(false);
        FormTester form = form(mustBeOn(value));

        // when
        form.setValue("choice:input", true);
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAStyledToggleGroup_whenItRenders_thenItIsAFieldsetWithALabelledGroupCarryingTheLayout(Kind kind) {
        // given
        var field = styled(group(kind).field());

        // when
        form(field);

        // then
        assertThat(tag("container").getName()).isEqualTo("fieldset");
        assertThat(tag("input").getAttribute("role")).isEqualTo(kind == Kind.SINGLE ? "radiogroup" : "group");
        assertThat(tag("input").getAttribute("aria-labelledby")).isEqualTo(tag("label").getAttribute("id"));
        assertThat(tag("input").getAttribute("data-spacing")).isEqualTo("0");
        assertThat(tag("input").getAttribute("data-orientation")).isEqualTo("vertical");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAToggleGroupWithADescription_whenItRenders_thenEachOptionIsANativeInputDescribedLikeTheGroup(Kind kind) {
        // given
        var field = styled(group(kind).field());

        // when
        form(field);

        // then
        assertThat(optionInputs()).hasSize(3).allSatisfy(option -> {
            assertThat(option.getAttribute("type")).isEqualTo(kind == Kind.SINGLE ? "radio" : "checkbox");
            assertThat(option.getAttribute("aria-describedby")).isEqualTo(tag("input").getAttribute("aria-describedby"));
        });
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnOutlineLargeToggleGroup_whenItRenders_thenEachOptionIsALabelWithTheVariantAndSize(Kind kind) {
        // given
        var field = styled(group(kind).field());

        // when
        form(field);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-toggle sw-toggle-group-item", false)).hasSize(3).allSatisfy(label -> {
            assertThat(label.getName()).isEqualTo("label");
            assertThat(label.getAttribute("data-variant")).isEqualTo("outline");
            assertThat(label.getAttribute("data-size")).isEqualTo("lg");
        });
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredToggleGroup_whenNothingIsChosen_thenTheErrorSaysItIsRequired(Kind kind) {
        // given
        FormTester form = form(group(kind).field().setRequired(true));

        // when
        form.submit();

        // then
        assertThat(tag("error").getValue()).contains("required");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredToggleGroup_whenAForgedValueIsSubmitted_thenAnErrorIsShown(Kind kind) {
        // given
        FormTester form = form(group(kind).field().setRequired(true));

        // when
        form.setValue("choice:input", "forged");
        form.submit();

        // then
        assertThat(tag("error").getValue()).isNotEmpty();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredToggleGroup_whenOptionsAreChosen_thenTheModelHasThem(Kind kind) {
        // given
        Subject subject = group(kind);
        FormTester form = form(subject.field().setRequired(true));

        // when
        chooseOptions(form, kind);
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(kind == Kind.SINGLE ? "Two" : List.of("One", "Three"));
    }

    @Test
    void givenARequiredSingleToggleGroup_whenItRenders_thenTheRadioGroupIsMarkedRequired() {
        // given
        var field = group(Kind.SINGLE).field().setRequired(true);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("aria-required")).isEqualTo("true");
    }

    @Test
    void givenARequiredMultipleToggleGroup_whenItRenders_thenTheGroupIsNotMarkedRequiredAsGroupsCannotBe() {
        // given
        var field = group(Kind.MULTIPLE).field().setRequired(true);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("aria-required")).isNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledToggleGroup_whenAChoiceIsForgedIntoTheRequest_thenTheModelIsUnchanged(Kind kind) {
        // given
        Subject subject = group(kind);
        subject.field().setEnabled(false);
        FormTester form = form(subject.field());

        // when
        form.setValue("choice:input", "1");
        form.submit();

        // then
        assertThat(subject.model().getObject()).isEqualTo(kind == Kind.SINGLE ? null : List.of());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledToggleGroup_whenItRenders_thenEveryOptionIsDisabled(Kind kind) {
        // given
        var field = group(kind).field();
        field.setEnabled(false);

        // when
        form(field);

        // then
        assertThat(optionInputs()).isNotEmpty().allSatisfy(option -> assertThat(option.getAttribute("disabled")).isNotNull());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARendererWithMarkupInLabelsAndIds_whenTheGroupRenders_thenBothAreEscaped(Kind kind) {
        // given
        var field = options(kind).field();

        // when
        form(field);

        // then
        assertThat(html()).contains("&lt;First&gt;", "first&quot;&lt;&amp;").doesNotContain("<First>");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARendererWithStableIds_whenAnOptionIsChosen_thenTheModelHasThatOption(Kind kind) {
        // given
        Subject subject = options(kind);
        FormTester form = form(subject.field());

        // when
        chooseSecond(form, kind);
        form.submit();

        // then
        Option second = new Option("second", "<Second>");
        assertThat(subject.model().getObject()).isEqualTo(kind == Kind.SINGLE ? second : List.of(second));
    }

    @Test
    void givenAnOptionalMultipleGroupWithAChoice_whenNothingIsChosen_thenTheExistingCollectionIsEmptied() {
        // given
        List<String> selected = new ArrayList<>(List.of("One"));
        var model = Model.ofList(selected);
        FormTester form = form(new SwToggleMultipleChoice<>("choice", "Options", model, Model.ofList(List.of("One", "Two"))));

        // when
        form.selectMultiple("choice:input", new int[0], true);
        form.submit();

        // then
        assertThat(selected).isEmpty();
        assertThat(model.getObject()).isSameAs(selected);
    }

    @Test
    void givenAToggleChoice_whenASpacingAboveFourIsSet_thenItIsRefused() {
        // given
        var field = new SwToggleChoice<String>("choice", Model.ofList(List.of()));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setSpacing(5));
    }

    @Test
    void givenAToggleGroupBehavior_whenANegativeSpacingIsSet_thenItIsRefused() {
        // given
        var behavior = new ToggleGroupBehavior();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> behavior.setSpacing(-1));
    }
}

package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.behaviors.SelectBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SelectFieldsTest {
    private static final String FORM = "<form wicket:id='form'><div wicket:id='choice'></div></form>";

    private WicketTester tester;

    enum Kind { DROPDOWN, LIST, CHECKBOXES }

    /** A selection field and the model it writes to, with Design chosen. */
    record Subject(BaseSwField<?, ?, ?> field, IModel<?> model) {
    }

    public record Option(String id, String label) implements Serializable {
    }

    public static class Settings implements Serializable {
        public String team;
        public List<String> lists = new ArrayList<>();
        public List<String> checks = new ArrayList<>();
    }

    static class DetachFlag extends Model<ArrayList<String>> {
        boolean detached;

        DetachFlag(ArrayList<String> value) {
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

    private List<TagTester> checkboxes() {
        return TagTester.createTagsByAttribute(html(), "type", "checkbox", false);
    }

    private static Subject subject(Kind kind, IModel<? extends List<String>> choices) {
        return switch (kind) {
            case DROPDOWN -> {
                var model = Model.of("Design");
                yield new Subject(new SwDropdownChoice<>("choice", "Team", model, choices), model);
            }
            case LIST -> {
                var model = Model.ofList(new ArrayList<>(List.of("Design")));
                yield new Subject(new SwListMultipleChoice<>("choice", "Teams", model, choices).setMaxRows(3), model);
            }
            case CHECKBOXES -> {
                var model = Model.ofList(new ArrayList<>(List.of("Design")));
                yield new Subject(new SwCheckBoxMultipleChoice<>("choice", "Teams", model, choices), model);
            }
        };
    }

    private static Subject subject(Kind kind) {
        return subject(kind, Model.ofList(List.of("Design", "Engineering", "Support")));
    }

    /** Two options with markup in their labels and ids, nothing chosen. */
    private static Subject options(Kind kind) {
        var choices = Model.ofList(List.of(new Option("a\"<&", "<Design>"), new Option("support", "<Support>")));
        var renderer = new ChoiceRenderer<Option>("label", "id");
        return switch (kind) {
            case DROPDOWN -> {
                var model = new Model<Option>();
                yield new Subject(new SwDropdownChoice<>("choice", "Team", model, choices, renderer), model);
            }
            case LIST -> {
                var model = Model.ofList(new ArrayList<Option>());
                yield new Subject(new SwListMultipleChoice<>("choice", "Teams", model, choices, renderer), model);
            }
            case CHECKBOXES -> {
                var model = Model.ofList(new ArrayList<Option>());
                yield new Subject(new SwCheckBoxMultipleChoice<>("choice", "Teams", model, choices, renderer), model);
            }
        };
    }

    private static Object design(Kind kind) {
        return kind == Kind.DROPDOWN ? "Design" : List.of("Design");
    }

    private FormTester formWith(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of(FORM));
        return tester.newFormTester("form");
    }

    /** Support for a dropdown; Engineering and Support otherwise. */
    private static void chooseSupport(FormTester form, Kind kind) {
        if (kind == Kind.DROPDOWN) {
            form.select("choice:input", 2);
        } else {
            form.selectMultiple("choice:input", new int[]{1, 2}, true);
        }
    }

    private static void chooseSecond(FormTester form, Kind kind) {
        if (kind == Kind.DROPDOWN) {
            form.select("choice:input", 1);
        } else {
            form.selectMultiple("choice:input", new int[]{1}, true);
        }
    }

    private FormTester inheriting(Settings settings) {
        Form<Settings> form = new Form<>("form", new CompoundPropertyModel<>(settings));
        var choices = Model.ofList(List.of("Design", "Support"));
        form.add(new SwDropdownChoice<>("team", choices));
        form.add(new SwListMultipleChoice<>("lists", choices));
        form.add(new SwCheckBoxMultipleChoice<>("checks", choices).setInline(true));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='team'></div>"
                + "<div wicket:id='lists'></div><div wicket:id='checks'></div></form>"));
        return tester.newFormTester("form");
    }

    private static SwDropdownChoice<String> team() {
        return new SwDropdownChoice<>("choice", "Team", Model.of("Design"), Model.ofList(List.of("Design", "Engineering")));
    }

    static Stream<Arguments> everyKindWithEmptyAndForgedValues() {
        return Arrays.stream(Kind.values()).flatMap(kind -> Stream.of("", "forged-choice").map(value -> Arguments.of(kind, value)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADescription_whenASelectionFieldRenders_thenTheControlIsDescribedByTheDescriptionAndTheError(Kind kind) {
        // given
        var field = subject(kind).field().setDescription("Choose your teams.");

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("aria-describedby")).isEqualTo(tag("description").getAttribute("id") + " " + tag("error").getAttribute("id"));
    }

    private TagTester emptyOption() {
        return TagTester.createTagsByAttribute(html(), "value", "", false).stream()
                .filter(tag -> tag.getName().equals("option")).findFirst().orElse(null);
    }

    @Test
    void givenAPlaceholder_whenNothingIsChosenYet_thenTheEmptyOptionShowsItAndTheSelectHasNoPlaceholderAttribute() {
        // given
        var field = new SwDropdownChoice<>("choice", "Category", new Model<String>(), Model.ofList(List.of("Billing", "Access")))
                .setPlaceholder("Choose a category");

        // when
        formWith(field);

        // then
        assertThat(emptyOption().getValue()).isEqualTo("Choose a category");
        assertThat(tag("input").getAttribute("placeholder")).isNull();
    }

    @Test
    void givenAPlaceholderAndNoValueAllowed_whenAValueIsChosen_thenTheEmptyOptionStillShowsIt() {
        // given
        var field = new SwDropdownChoice<>("choice", "Status", Model.of("Open"), Model.ofList(List.of("Open", "Closed")))
                .setPlaceholder(Model.of("All statuses"));
        field.getInput().setNullValid(true);

        // when
        formWith(field);

        // then
        assertThat(emptyOption().getValue()).isEqualTo("All statuses");
    }

    @Test
    void givenAPlaceholderWithoutNoValueAllowed_whenAValueIsChosen_thenThereIsNoEmptyOption() {
        // given
        var field = new SwDropdownChoice<>("choice", "Category", Model.of("Billing"), Model.ofList(List.of("Billing", "Access")))
                .setPlaceholder("Choose a category");

        // when
        formWith(field);

        // then
        assertThat(emptyOption()).isNull();
    }

    @Test
    void givenCheckboxes_whenTheyRender_thenTheyAreAFieldsetWhoseLegendLabelsTheGroup() {
        // given
        var field = subject(Kind.CHECKBOXES).field();

        // when
        formWith(field);

        // then
        assertThat(tag("container").getName()).isEqualTo("fieldset");
        assertThat(tag("label").getName()).isEqualTo("legend");
        assertThat(tag("label").getAttribute("for")).isNull();
        assertThat(tag("input").getAttribute("role")).isEqualTo("group");
        assertThat(tag("input").getAttribute("aria-labelledby")).isEqualTo(tag("label").getAttribute("id"));
    }

    @Test
    void givenCheckboxesWithADescription_whenTheyRender_thenEachOptionIsAStyledCheckboxDescribedLikeTheGroup() {
        // given
        var field = subject(Kind.CHECKBOXES).field().setDescription("Choose your teams.");

        // when
        formWith(field);

        // then
        assertThat(checkboxes()).hasSize(3).allSatisfy(option -> {
            assertThat(option.getAttribute("class")).isEqualTo("sw-checkbox");
            assertThat(option.getAttribute("aria-describedby")).isEqualTo(tag("input").getAttribute("aria-describedby"));
        });
        assertThat(html()).contains("sw-checkbox-indicator").doesNotContain("<br");
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"DROPDOWN", "LIST"})
    void givenADropdownOrList_whenItRenders_thenItIsALabelledNativeSelect(Kind kind) {
        // given
        var field = subject(kind).field();

        // when
        formWith(field);

        // then
        assertThat(tag("input").getName()).isEqualTo("select");
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-native-select");
        assertThat(tag("label").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
    }

    @Test
    void givenAListOfAtMostThreeRows_whenItRenders_thenItIsAMultipleSelectOfThreeRowsWithoutAnIcon() {
        // given
        var field = subject(Kind.LIST).field();

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("multiple")).isNotNull();
        assertThat(tag("input").getAttribute("size")).isEqualTo("3");
        assertThat(html()).doesNotContain("sw-native-select-icon");
    }

    @Test
    void givenADropdown_whenItRenders_thenItIsASingleSelectWithAnIcon() {
        // given
        var field = subject(Kind.DROPDOWN).field();

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("multiple")).isNull();
        assertThat(html()).contains("sw-native-select-icon");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenASelectionField_whenChoicesAreSubmitted_thenTheModelHasTheChoiceObjects(Kind kind) {
        // given
        Subject subject = subject(kind);
        FormTester form = formWith(subject.field());

        // when
        chooseSupport(form, kind);
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(kind == Kind.DROPDOWN ? "Support" : List.of("Engineering", "Support"));
    }

    @ParameterizedTest(name = "{0}: \"{1}\"")
    @MethodSource("everyKindWithEmptyAndForgedValues")
    void givenARequiredSelectionField_whenNothingOrAForgedValueIsSubmitted_thenItIsRefusedAndTheModelKept(Kind kind, String value) {
        // given
        Subject subject = subject(kind);
        FormTester form = formWith(subject.field().setRequired(true));

        // when
        form.setValue("choice:input", value);
        form.submit();

        // then
        assertThat(tag("error").getValue()).isNotEmpty();
        assertThat(subject.model().getObject()).isEqualTo(design(kind));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "forged-choice"})
    void givenRequiredCheckboxes_whenNothingOrAForgedValueIsSubmitted_thenEveryOptionIsInvalidAndTheGroupNotMarkedRequired(String value) {
        // given
        FormTester form = formWith(subject(Kind.CHECKBOXES).field().setRequired(true));

        // when
        form.setValue("choice:input", value);
        form.submit();

        // then
        assertThat(tag("input").getAttribute("aria-required")).isNull();
        assertThat(checkboxes()).isNotEmpty().allSatisfy(option -> assertThat(option.getAttribute("aria-invalid")).isEqualTo("true"));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledSelectionField_whenChoicesAreForgedIntoTheRequest_thenTheModelIsKept(Kind kind) {
        // given
        Subject subject = subject(kind);
        subject.field().setEnabled(false);
        FormTester form = formWith(subject.field());

        // when
        chooseSupport(form, kind);
        form.submit();

        // then
        assertThat(subject.model().getObject()).isEqualTo(design(kind));
    }

    @Test
    void givenDisabledCheckboxes_whenTheyRender_thenEveryOptionIsDisabled() {
        // given
        var field = subject(Kind.CHECKBOXES).field();
        field.setEnabled(false);

        // when
        formWith(field);

        // then
        assertThat(checkboxes()).isNotEmpty().allSatisfy(option -> assertThat(option.getAttribute("disabled")).isNotNull());
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"DROPDOWN", "LIST"})
    void givenADisabledDropdownOrList_whenItRenders_thenTheSelectIsDisabled(Kind kind) {
        // given
        var field = subject(kind).field();
        field.setEnabled(false);

        // when
        formWith(field);

        // then
        assertThat(tag("input").getAttribute("disabled")).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"LIST", "CHECKBOXES"})
    void givenAnOptionalMultipleSelectionWithAChoice_whenNothingIsChosen_thenTheExistingListIsEmptied(Kind kind) {
        // given
        Subject subject = subject(kind);
        Object selected = subject.model().getObject();
        FormTester form = formWith(subject.field());

        // when
        form.selectMultiple("choice:input", new int[0], true);
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isSameAs(selected).isEqualTo(List.of());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARendererWithMarkupInLabelsAndIds_whenTheFieldRenders_thenBothAreEscaped(Kind kind) {
        // given
        var field = options(kind).field();

        // when
        formWith(field);

        // then
        assertThat(html()).contains("&lt;Design&gt;", "a&quot;&lt;&amp;").doesNotContain("<Design>");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARendererWithStableIds_whenAnOptionIsChosen_thenTheModelHasThatOption(Kind kind) {
        // given
        Subject subject = options(kind);
        FormTester form = formWith(subject.field());

        // when
        chooseSecond(form, kind);
        form.submit();

        // then
        Option support = new Option("support", "<Support>");
        assertThat(subject.model().getObject()).isEqualTo(kind == Kind.DROPDOWN ? support : List.of(support));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAChoicesModel_whenTheFieldRenders_thenItIsDetached(Kind kind) {
        // given
        var choices = new DetachFlag(new ArrayList<>(List.of("Design")));

        // when
        formWith(subject(kind, choices).field());

        // then
        assertThat(choices.detached).isTrue();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAChoicesModelChangedAfterRendering_whenThePageRendersAgain_thenTheNewChoiceIsShown(Kind kind) {
        // given
        var choices = new Model<>(new ArrayList<>(List.of("Design")));
        formWith(subject(kind, choices).field());
        choices.setObject(new ArrayList<>(List.of("Design", "Engineering")));

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(html()).contains("Engineering");
    }

    @Test
    void givenADropdownWhereNoChoiceIsValid_whenNothingIsSubmitted_thenTheModelIsCleared() {
        // given
        var model = Model.of("Design");
        var field = new SwDropdownChoice<>("choice", "Team", model, Model.ofList(List.of("Design", "Support")));
        field.getInput().setNullValid(true);
        FormTester form = formWith(field);

        // when
        form.setValue("choice:input", "");
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isNull();
    }

    @Test
    void givenACompoundPropertyModel_whenADropdownAListAndCheckboxesAreSubmitted_thenEachPropertyHasItsChoices() {
        // given
        Settings settings = new Settings();
        FormTester form = inheriting(settings);

        // when
        form.select("team:input", 1);
        form.selectMultiple("lists:input", new int[]{0, 1}, true);
        form.selectMultiple("checks:input", new int[]{1}, true);
        form.submit();

        // then
        assertThat(settings.team).isEqualTo("Support");
        assertThat(settings.lists).containsExactly("Design", "Support");
        assertThat(settings.checks).containsExactly("Support");
    }

    @Test
    void givenACompoundPropertyModelAndInlineCheckboxes_whenTheFormRenders_thenTheInputsAreNamedByPropertyAndTheCheckboxesAreHorizontal() {
        // given
        Settings settings = new Settings();

        // when
        inheriting(settings);

        // then
        assertThat(tag("input").getAttribute("name")).isEqualTo("team:input");
        assertThat(html()).contains("data-orientation=\"horizontal\"");
    }

    @Test
    void givenANewDropdown_whenItRenders_thenItIsADefaultSizedNativeSelectInsideItsWrapper() {
        // given
        var choice = team();

        // when
        formWith(choice);

        // then
        assertThat(choice.getSize()).isEqualTo(SelectBehavior.Size.DEFAULT);
        assertThat(tag("wrapper").getAttribute("class")).isEqualTo("sw-native-select-wrapper");
        assertThat(tag("wrapper").getAttribute("data-size")).isNull();
        assertThat(tag("wrapper").getChild("wicket:id", "input").getName()).isEqualTo("select");
        assertThat(tag("input").getAttribute("name")).isEqualTo("choice:input");
    }

    @Test
    void givenADropdown_whenItIsMadeSmallAndRendered_thenTheSetterReturnedItAndTheWrapperIsSmall() {
        // given
        var choice = team();

        // when
        var returned = choice.setSize(SelectBehavior.Size.SMALL);
        formWith(choice);

        // then
        assertThat(returned).isSameAs(choice);
        assertThat(tag("wrapper").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenASmallDropdownMadeDefaultAgain_whenItRenders_thenTheWrapperHasNoSize() {
        // given
        var choice = team().setSize(SelectBehavior.Size.SMALL).setSize(SelectBehavior.Size.DEFAULT);

        // when
        formWith(choice);

        // then
        assertThat(tag("wrapper").getAttribute("data-size")).isNull();
    }

    @Test
    void givenADropdown_whenANullSizeIsSet_thenItIsRefused() {
        // given
        var choice = team();

        // when / then
        assertThatNullPointerException().isThrownBy(() -> choice.setSize(null));
    }
}

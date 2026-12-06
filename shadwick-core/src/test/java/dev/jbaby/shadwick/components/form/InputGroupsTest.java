package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.InputGroupAddonBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.Button;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InputGroupsTest {
    private WicketTester tester;

    public static class Settings implements Serializable {
        public String value;
    }

    static class DetachFlag<T extends Serializable> extends Model<T> {
        boolean detached;

        DetachFlag(T value) {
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

    private FormTester form(BaseSwInputField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
        return tester.newFormTester("form");
    }

    private void renderAgain() {
        tester.startPage(tester.getLastRenderedPage());
    }

    private static void enter(FormTester form, String value) {
        form.setValue("value:input", value);
        form.submit();
    }

    private static SwTextField<String> website() {
        return new SwTextField<>("value", "Website", Model.of("example")).setPrefix("https://").setSuffix(".com").setDescription("Your public address.");
    }

    private static SwNumberField<Integer> weight(Model<Integer> value) {
        return new SwNumberField<>("value", "Weight", value).setMin(1).setMax(10).setSuffix("kg").addToInput(AttributeModifier.append("class", "application-control"));
    }

    private FormTester inheriting(Settings settings) {
        Form<Settings> form = new Form<>("form", new CompoundPropertyModel<>(settings));
        form.add(new SwTextField<String>("value").setPrefix("https://"));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
        return tester.newFormTester("form");
    }

    @Test
    void givenAFieldWithoutAddons_whenItRenders_thenItIsAPlainInputWithItsUsualName() {
        // given
        var field = new SwTextField<>("value", "Website", Model.of("example"));

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input");
        assertThat(tag("input").getAttribute("name")).isEqualTo("value:input");
        assertThat(html()).doesNotContain("class=\"sw-input-group\"", "<datalist");
    }

    @Test
    void givenAPrefixAndASuffix_whenTheFieldRenders_thenTheInputIsGroupedKeepingItsValueAndLabel() {
        // given
        var field = website();

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input-group-input");
        assertThat(tag("input").getAttribute("value")).isEqualTo("example");
        assertThat(tag("group").getAttribute("role")).isEqualTo("group");
        assertThat(tag("group").getAttribute("aria-labelledby")).isNull();
        assertThat(tag("label").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
        assertThat(tag("label").getValue()).isEqualTo("Website");
    }

    @ParameterizedTest
    @ValueSource(strings = {"prefix", "suffix"})
    void givenAPrefixAndASuffix_whenTheFieldRenders_thenEachIsATextThatDescribesTheInput(String addon) {
        // given
        var field = website();

        // when
        form(field);

        // then
        assertThat(tag(addon).getName()).isEqualTo("span");
        assertThat(tag(addon).getAttribute("for")).isNull();
        assertThat(tag("input").getAttribute("aria-describedby")).contains(tag(addon).getAttribute("id"));
    }

    @Test
    void givenAPrefix_whenTheFieldRenders_thenTheInputComesFirstInTheMarkup() {
        // given
        var field = website();

        // when
        form(field);

        // then
        assertThat(html().indexOf("wicket:id=\"input\"")).isLessThan(html().indexOf("wicket:id=\"prefix\""));
    }

    @Test
    void givenOnlyASuffix_whenTheFieldRenders_thenOnlyTheSuffixIsThere() {
        // given
        var field = new SwNumberField<>("value", "Weight", Model.of(5)).setSuffix(Model.of("kg"));

        // when
        form(field);

        // then
        assertThat(tag("prefix")).isNull();
        assertThat(tag("suffix").getValue()).isEqualTo("kg");
    }

    @Test
    void givenASuffixModelWithoutText_whenTheFieldRenders_thenItIsAPlainInput() {
        // given
        var field = new SwNumberField<>("value", "Weight", Model.of(5)).setSuffix(Model.of((String) null));

        // when
        form(field);

        // then
        assertThat(tag("suffix")).isNull();
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input");
        assertThat(html()).doesNotContain("class=\"sw-input-group\"");
    }

    @Test
    void givenAPlainInputWhoseSuffixModelGetsText_whenThePageRendersAgain_thenTheInputIsGroupedWithTheSuffix() {
        // given
        Model<String> unit = Model.of((String) null);
        form(new SwNumberField<>("value", "Weight", Model.of(5)).setSuffix(unit));
        unit.setObject("lb");

        // when
        renderAgain();

        // then
        assertThat(tag("suffix").getValue()).isEqualTo("lb");
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input-group-input");
    }

    @Test
    void givenAnApplicationClassOnAGroupedInput_whenItRenders_thenTheClassIsKeptBesideTheGroupInputClass() {
        // given
        var field = weight(Model.of(3));

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("class")).contains("application-control", "sw-input-group-input").doesNotContain("sw-input ");
    }

    @Test
    void givenAGroupedNumberFieldUpToTen_whenNinetyNineIsSubmitted_thenItIsRefusedAndTheModelKept() {
        // given
        Model<Integer> value = Model.of(3);
        FormTester form = form(weight(value));

        // when
        enter(form, "99");

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(value.getObject()).isEqualTo(3);
    }

    @Test
    void givenAGroupedNumberFieldUpToTen_whenSevenIsSubmitted_thenTheModelIsSeven() {
        // given
        Model<Integer> value = Model.of(3);
        FormTester form = form(weight(value));

        // when
        enter(form, "7");

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isEqualTo(7);
    }

    @Test
    void givenATextareaWithAddons_whenItRenders_thenTheAddonsAreAboveAndBelowIt() {
        // given
        var field = new SwTextArea<>("value", "Message", Model.of("Notes")).setPrefix("Draft").setSuffix("Markdown supported");

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-input-group-textarea");
        assertThat(tag("prefix").getAttribute("data-align")).isEqualTo("block-start");
        assertThat(tag("suffix").getAttribute("data-align")).isEqualTo("block-end");
    }

    @Test
    void givenATextareaWithAddons_whenTextIsSubmitted_thenTheModelHasIt() {
        // given
        Model<String> value = Model.of("Notes");
        FormTester form = form(new SwTextArea<>("value", "Message", value).setPrefix("Draft").setSuffix("Markdown supported"));

        // when
        enter(form, "Updated notes");

        // then
        assertThat(value.getObject()).isEqualTo("Updated notes");
    }

    @Test
    void givenADateFieldWithASuffix_whenItRenders_thenItIsANativeDateInputWithAnIsoValue() {
        // given
        var field = new SwDateField("value", "Due date", Model.of(LocalDate.of(2026, 11, 4))).setSuffix("Local date");

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("date");
        assertThat(tag("input").getAttribute("value")).isEqualTo("2026-11-04");
    }

    @Test
    void givenADateFieldWithASuffix_whenAnIsoDateIsSubmitted_thenTheModelHasIt() {
        // given
        Model<LocalDate> value = Model.of(LocalDate.of(2026, 11, 4));
        FormTester form = form(new SwDateField("value", "Due date", value).setSuffix("Local date"));

        // when
        enter(form, "2026-12-24");

        // then
        assertThat(value.getObject()).isEqualTo(LocalDate.of(2026, 12, 24));
    }

    @Test
    void givenMarkupInASuffixAndSuggestions_whenTheFieldRenders_thenTheyAreEscaped() {
        // given
        var field = new SwTextField<String>("value", "Project", new Model<>()).setSuffix("<unit>")
                .setSuggestions(new Model<>(new ArrayList<>(List.of("One", "<Two>\""))));

        // when
        form(field);

        // then
        assertThat(html()).contains("&lt;unit&gt;", "&lt;Two&gt;&quot;").doesNotContain("<unit>", "<Two>");
    }

    @Test
    void givenSuffixAndSuggestionModels_whenTheFieldRenders_thenBothAreDetached() {
        // given
        var unit = new DetachFlag<>("kg");
        var suggestions = new DetachFlag<>(new ArrayList<>(List.of("One")));

        // when
        form(new SwTextField<String>("value", "Project", new Model<>()).setSuffix(unit).setSuggestions(suggestions));

        // then
        assertThat(unit.detached).isTrue();
        assertThat(suggestions.detached).isTrue();
    }

    @Test
    void givenSuggestions_whenTheFieldRenders_thenTheInputPointsToTheirDatalist() {
        // given
        var field = new SwTextField<String>("value", "Project", new Model<>()).setSuggestions(List.of("One", "Two"));

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("list")).isEqualTo(tag("suggestions").getAttribute("id"));
    }

    @Test
    void givenNoSuggestions_whenTheFieldRenders_thenThereIsNoDatalist() {
        // given
        var field = new SwTextField<String>("value", "Project", new Model<>()).setSuggestions(new Model<>(new ArrayList<String>()));

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("list")).isNull();
        assertThat(html()).doesNotContain("<datalist");
    }

    @Test
    void givenSuggestions_whenAnotherValueIsSubmitted_thenTheModelHasIt() {
        // given
        Model<String> value = Model.of();
        FormTester form = form(new SwTextField<>("value", "Project", value).setSuggestions(List.of("One", "Two")));

        // when
        enter(form, "Another project");

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isEqualTo("Another project");
    }

    @Test
    void givenACompoundPropertyModel_whenAGroupedFieldIsSubmitted_thenThePropertyHasTheValue() {
        // given
        Settings settings = new Settings();
        FormTester form = inheriting(settings);

        // when
        enter(form, "example.com");

        // then
        assertThat(settings.value).isEqualTo("example.com");
    }

    @Test
    void givenACompoundPropertyModel_whenAFieldWithAPrefixRenders_thenItHasNoSuffixFromTheProperties() {
        // given
        Settings settings = new Settings();

        // when
        inheriting(settings);

        // then
        assertThat(tag("suffix")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"INLINE_START,", "INLINE_END,", "BLOCK_START,bottom", "BLOCK_END,top"})
    void givenTheInputGroupBehaviors_whenTheyRenderOnCallerMarkup_thenTheyGiveGroupAddonAndButtonTheirLook(String alignment, String border) {
        // given
        WebMarkupContainer group = new WebMarkupContainer("group");
        group.add(Sw.Behaviors.inputGroup());
        WebMarkupContainer addon = new WebMarkupContainer("addon");
        addon.add(Sw.Behaviors.inputGroupAddon().setAlign(InputGroupAddonBehavior.Align.valueOf(alignment)).setBorder(true));
        addon.add(new Button("clear").add(Sw.Behaviors.inputGroupButton().setVariant(ButtonBehavior.Variant.OUTLINE)));
        group.add(addon);

        // when
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group' aria-label='Search'><div wicket:id='addon'>"
                + "<button wicket:id='clear'>Clear</button></div></div>"));

        // then
        assertThat(tag("group").getAttribute("class")).isEqualTo("sw-input-group");
        assertThat(tag("group").getAttribute("role")).isEqualTo("group");
        assertThat(tag("addon").getAttribute("data-border")).isEqualTo(border);
        assertThat(tag("clear").getAttribute("class")).contains("sw-button", "sw-input-group-button");
        assertThat(tag("clear").getAttribute("data-size")).isEqualTo("sm");
        assertThat(tag("clear").getAttribute("data-variant")).isEqualTo("outline");
    }
}

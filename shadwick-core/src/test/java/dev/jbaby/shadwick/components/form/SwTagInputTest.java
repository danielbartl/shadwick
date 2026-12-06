package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.TagInputBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.ValidationError;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwTagInputTest {
    private static final String FORM = "<form wicket:id='form'><div wicket:id='tags'></div></form>";

    private WicketTester tester;

    public static class Data implements Serializable {
        public List<String> tags = new ArrayList<>();
    }

    static class CountingModel extends Model<String> {
        int detaches;

        CountingModel(String value) {
            super(value);
        }

        @Override
        public void detach() {
            detaches++;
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

    private void render(SwTagInput field) {
        var form = new Form<Void>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of(FORM));
    }

    private void submit(String value) {
        var form = tester.newFormTester("form");
        form.setValue("tags:input", value);
        form.submit();
    }

    private TagTester input() {
        return tester.getTagByWicketId("input");
    }

    private static IModel<List<String>> old() {
        return Model.ofList(new ArrayList<>(List.of("old")));
    }

    /** A tag input whose validator allows at most two tags. */
    private static SwTagInput atMostTwo(IModel<List<String>> model) {
        var field = new SwTagInput("tags", model);
        field.addValidator(validatable -> {
            if (validatable.getValue().size() > 2) {
                validatable.error(new ValidationError().setMessage("Choose at most two"));
            }
        });
        return field;
    }

    @Test
    void givenATagInput_whenTagsAreSubmitted_thenTheyAreTrimmedAndExactDuplicatesDroppedInOrder() {
        // given
        var model = old();
        render(new SwTagInput("tags", "Tags", model));

        // when
        submit("  java, wicket ,,java,Java, <script>, café ,日本語,  ");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).containsExactly("java", "wicket", "Java", "<script>", "café", "日本語");
    }

    @Test
    void givenATagInput_whenATagWithMarkupIsSubmitted_thenItIsShownEscaped() {
        // given
        render(new SwTagInput("tags", "Tags", old()));

        // when
        submit("java, <script>");

        // then
        assertThat(input().getAttribute("value")).contains("<script>");
        assertThat(tester.getLastResponseAsString()).contains("&lt;script&gt;");
    }

    @Test
    void givenATagInput_whenTagsAreSubmitted_thenTheModelGetsAListThatCanBeChanged() {
        // given
        var model = old();
        render(new SwTagInput("tags", "Tags", model));

        // when
        submit("java");

        // then
        assertThatCode(() -> model.getObject().add("mutable")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", ", ,,,", "\t,\n,\r"})
    void givenAnOptionalTagInput_whenOnlySpacesAndCommasAreSubmitted_thenTheModelIsAnEmptyList(String input) {
        // given
        var model = old();
        render(new SwTagInput("tags", model));

        // when
        submit(input);

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", ", ,,,"})
    void givenARequiredTagInput_whenNoTagIsSubmitted_thenTheModelIsKeptAndTheErrorShown(String input) {
        // given
        var model = old();
        render(new SwTagInput("tags", "Topics", model).setRequired(true));

        // when
        submit(input);

        // then
        assertThat(model.getObject()).containsExactly("old");
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("error").getValue()).contains("Topics");
    }

    @Test
    void givenARequiredTagInputShowingItsError_whenATagIsSubmitted_thenTheModelHasIt() {
        // given
        var model = old();
        render(new SwTagInput("tags", "Topics", model).setRequired(true));
        submit("");

        // when
        submit("new");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).containsExactly("new");
    }

    @Test
    void givenControlCharactersAndNonBreakingSpaces_whenTagsAreSubmitted_thenOnlyWhatJavaTrimsIsRemoved() {
        // given
        var model = Model.ofList(new ArrayList<String>());
        render(new SwTagInput("tags", model));

        // when
        submit("\u0001 java \u001f, java ,java");

        // then
        assertThat(model.getObject()).containsExactly("java", " java ");
    }

    @Test
    void givenModelTagsWithSpacesBlanksAndDuplicates_whenTheTagInputRenders_thenItShowsThemNormalizedWithoutChangingTheModel() {
        // given
        var model = Model.ofList(new ArrayList<>(Arrays.asList(" java ", "", null, "java", "Java")));

        // when
        render(new SwTagInput("tags", model));

        // then
        assertThat(input().getAttribute("value")).isEqualTo("java,Java");
        assertThat(model.getObject()).hasSize(5);
    }

    @Test
    void givenAModelWithoutAList_whenTheTagInputRenders_thenItIsEmpty() {
        // given
        IModel<List<String>> model = Model.ofList(new ArrayList<>());
        model.setObject(null);

        // when
        render(new SwTagInput("tags", model));

        // then
        assertThat(input().getAttribute("value")).isEmpty();
    }

    @Test
    void givenAModelTagWithAComma_whenTheTagInputRenders_thenItFailsAsTheTagWouldSplit() {
        // given
        var field = new SwTagInput("tags", Model.ofList(List.of("a,b")));

        // when / then
        assertThatThrownBy(() -> render(field)).hasStackTraceContaining("A tag cannot contain a comma");
    }

    @Test
    void givenAValidatorOfTheList_whenTooManyTagsAreSubmitted_thenTheModelIsKeptAndTheInputShowsWhatWasTyped() {
        // given
        var model = old();
        render(atMostTwo(model));

        // when
        submit("a, b, c");

        // then
        assertThat(model.getObject()).containsExactly("old");
        assertThat(input().getAttribute("value")).isEqualTo("a, b, c");
        assertThat(tester.getTagByWicketId("error").getValue()).isEqualTo("Choose at most two");
    }

    @Test
    void givenACompoundPropertyModel_whenTagsAreSubmitted_thenThePropertyHasThem() {
        // given
        Data data = new Data();
        var form = new Form<>("form", new CompoundPropertyModel<>(data));
        form.add(new SwTagInput("tags"));
        tester.startComponentInPage(form, Markup.of(FORM));

        // when
        submit("wicket, tags");

        // then
        tester.assertNoErrorMessage();
        assertThat(data.tags).containsExactly("wicket", "tags");
    }

    @Test
    void givenARequiredTagInputWithADescription_whenItRenders_thenTheNativeTextInputCarriesTheLabelHintsAndRequiredState() {
        // given
        var field = new SwTagInput("tags", "Topics <all>", Model.ofList(List.of("a"))).setRequired(true).setDescription("Project labels");

        // when
        render(field);

        // then
        assertThat(input().getAttribute("type")).isEqualTo("text");
        assertThat(input().getAttribute("aria-required")).isEqualTo("true");
        assertThat(input().getAttribute("required")).isNull();
        assertThat(input().getAttribute("aria-describedby")).contains(tester.getTagByWicketId("hint").getAttribute("id"),
                tester.getTagByWicketId("error").getAttribute("id"), tester.getTagByWicketId("description").getAttribute("id"));
        assertThat(tester.getTagByWicketId("label").getAttribute("for")).isEqualTo(input().getAttribute("id"));
        assertThat(tester.getTagByWicketId("label").getValue()).isEqualTo("Topics &lt;all&gt;");
    }

    @Test
    void givenADisabledTagInput_whenTagsAreForgedIntoTheRequest_thenTheModelIsKept() {
        // given
        var model = old();
        var field = new SwTagInput("tags", model);
        field.setEnabled(false);
        render(field);

        // when
        submit("forged");

        // then
        assertThat(model.getObject()).containsExactly("old");
    }

    @Test
    void givenAPlaceholderModel_whenTheTagInputRenders_thenItShowsThePlaceholderAndDetachesTheModel() {
        // given
        var placeholder = new CountingModel("Custom tags");

        // when
        render(new SwTagInput("tags").setPlaceholder(placeholder));

        // then
        assertThat(input().getAttribute("placeholder")).isEqualTo("Custom tags");
        assertThat(placeholder.detaches).isEqualTo(1);
    }

    @Test
    void givenAPlaceholderReplacedByText_whenTheTagInputRenders_thenItShowsTheText() {
        // given
        var field = new SwTagInput("tags").setPlaceholder(new CountingModel("Custom tags")).setPlaceholder("Other");

        // when
        render(field);

        // then
        assertThat(input().getAttribute("placeholder")).isEqualTo("Other");
    }

    @Test
    void givenAPlaceholderCleared_whenTheTagInputRenders_thenItHasNoPlaceholder() {
        // given
        var field = new SwTagInput("tags").setPlaceholder("Other").setPlaceholder((IModel<String>) null);

        // when
        render(field);

        // then
        assertThat(input().getAttribute("placeholder")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de", "fr", "es", "it", "ja", "nl", "pt", "hr"})
    void givenALanguage_whenTheTagInputRenders_thenItHasAHintAndARemoveMessageForEachTag(String language) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(new SwTagInput("tags"));

        // then
        assertThat(tester.getTagByWicketId("taginput").getAttribute("data-remove")).contains("{0}");
        assertThat(tester.getTagByWicketId("hint").getValue()).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {"de", "fr", "es", "it", "ja", "nl", "pt", "hr"})
    void givenALanguageOtherThanEnglish_whenTheTagInputRenders_thenItsPlaceholderAndHintAreTranslated(String language) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(new SwTagInput("tags"));

        // then
        assertThat(input().getAttribute("placeholder")).isNotEqualTo("Add tags…");
        assertThat(tester.getTagByWicketId("hint").getValue()).isNotEqualTo("Separate tags with commas.");
    }

    @Test
    void givenTheFacadesTagInputBehaviorRemovedAgain_whenTheInputRenders_thenOnlyTheCallersOwnDecorationIsLeft() {
        // given
        var input = new TextField<String>("input", Model.of("a,b"));
        input.add(AttributeModifier.replace("title", "Caller title"));
        var root = new WebMarkupContainer("root");
        var behavior = Sw.Behaviors.tagInput(input);
        root.add(input);
        root.add(behavior);
        root.remove(behavior);

        // when
        tester.startComponentInPage(root, Markup.of("<div wicket:id='root'><input wicket:id='input'></div>"));

        // then
        assertThat(input().getAttribute("title")).isEqualTo("Caller title");
        assertThat(input().getAttribute("class")).isNull();
        assertThat(input().getAttribute("placeholder")).isNull();
    }

    @Test
    void whenATagInputBehaviorIsMadeWithoutAnInput_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new TagInputBehavior(null));
    }
}

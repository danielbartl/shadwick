package dev.jbaby.shadwick.components.form;

import com.github.openjson.JSONArray;
import org.apache.wicket.behavior.AbstractAjaxBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.string.StringValue;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComboboxTest {
    private static final List<Person> PEOPLE = List.of(new Person("alex", "Alex", false), new Person("sam", "Sam", false), new Person("locked", "Locked", true));
    private static final String FORM = "<form wicket:id='form'><div wicket:id='choice'></div></form>";

    private WicketTester tester;

    enum Kind { SINGLE, MULTIPLE }

    record Person(String id, String name, boolean locked) implements Serializable {
    }

    /** A combobox and the model it writes to, with Alex chosen. */
    record Subject(BaseSwField<?, ?, ?> field, IModel<?> model) {
    }

    @BeforeEach
    void setup() {
        tester = new WicketTester();
    }

    @AfterEach
    void cleanup() {
        tester.destroy();
    }

    /** Local choices of everybody in one group with icons; Locked is disabled. */
    private static Subject local(Kind kind) {
        var choices = Model.ofList(PEOPLE);
        var renderer = new ChoiceRenderer<Person>("name", "id");
        if (kind == Kind.SINGLE) {
            var model = Model.of(PEOPLE.get(0));
            return new Subject(new SwCombobox<>("choice", "Person", model, choices, renderer).setDisabledWhen(Person::locked).setGroup(p -> "People")
                    .setIcon(p -> "user"), model);
        }
        var model = Model.ofList(new ArrayList<>(List.of(PEOPLE.get(0))));
        return new Subject(new SwMultiCombobox<>("choice", "People", model, choices, renderer).setDisabledWhen(Person::locked).setGroup(p -> "People")
                .setIcon(p -> "user"), model);
    }

    /** Remote choices searched on the server, resolved by id, at most this many per search; Locked is disabled. */
    private static Subject remote(Kind kind, int maxChoices) {
        if (kind == Kind.SINGLE) {
            var model = Model.of(PEOPLE.get(0));
            return new Subject(new SwCombobox<Person>("choice", "Person", model).setChoices(q -> PEOPLE).setChoiceId(Person::id)
                    .setChoiceResolver(ComboboxTest::resolve).setDisplay(Person::name).setDisabledWhen(Person::locked).setMaxChoices(maxChoices), model);
        }
        var model = Model.ofList(new ArrayList<>(List.of(PEOPLE.get(0))));
        return new Subject(new SwMultiCombobox<Person>("choice", "People", model).setChoices(q -> PEOPLE).setChoiceId(Person::id)
                .setChoiceResolver(ComboboxTest::resolve).setDisplay(Person::name).setDisabledWhen(Person::locked).setMaxChoices(maxChoices), model);
    }

    private static Person resolve(String id) {
        return PEOPLE.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    /** What the model holds when only this person is chosen. */
    private static Object only(Kind kind, Person person) {
        return kind == Kind.SINGLE ? person : List.of(person);
    }

    /** What the model holds when nobody is chosen. */
    private static Object nobody(Kind kind) {
        return kind == Kind.SINGLE ? null : List.of();
    }

    /** What a native select submits when nothing is chosen. */
    private static String[] nothing(Kind kind) {
        return kind == Kind.SINGLE ? new String[]{""} : new String[]{};
    }

    private void render(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of(FORM));
    }

    private void submit(String... values) {
        var form = tester.newFormTester("form");
        var input = (FormComponent<?>) tester.getComponentFromLastRenderedPage("form:choice:input");
        tester.getRequest().getPostParameters().setParameterValues(input.getInputName(), Arrays.stream(values).map(StringValue::valueOf).toList());
        form.submit();
    }

    private void search(BaseSwField<?, ?, ?> field, String query) {
        tester.getRequest().getPostParameters().setParameterValue("q", query);
        tester.executeBehavior(field.getInput().getBehaviors(AbstractAjaxBehavior.class).get(0));
    }

    private String invalid() {
        return tester.getTagByWicketId("input").getAttribute("aria-invalid");
    }

    private static <T> IModel<T> counting(T value, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public T getObject() {
                reads.incrementAndGet();
                return value;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static Stream<Arguments> everyKindWith(String... ids) {
        return Arrays.stream(Kind.values()).flatMap(kind -> Arrays.stream(ids).map(id -> Arguments.of(kind, id)));
    }

    static Stream<Arguments> unknownOrDisabledIds() {
        return everyKindWith("foreign", "locked");
    }

    static Stream<Arguments> unresolvableOrDisabledIds() {
        return everyKindWith("gone", "locked");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredComboboxWithGroupsAndIcons_whenItRenders_thenItIsTheEnhancedNativeSelectWithoutInlineStylesOrHandlers(Kind kind) {
        // given
        var field = local(kind).field().setDescription("Choose people").setRequired(true);

        // when
        render(field);

        // then
        assertThat(tester.getLastResponseAsString()).contains("sw-combobox", "sw-combobox-select", "sw-combobox-group", "sw-icon", "aria-required=\"true\"")
                .doesNotContain("style=", "onclick=");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACombobox_whenItRenders_thenItsLabelPointsToTheSelectWhichIsDescribedByTheError(Kind kind) {
        // given
        var field = local(kind).field().setDescription("Choose people");

        // when
        render(field);

        // then
        var input = tester.getTagByWicketId("input");
        assertThat(input.getAttribute("aria-describedby")).contains(tester.getTagByWicketId("error").getAttribute("id"));
        assertThat(tester.getTagByWicketId("label").getAttribute("for")).isEqualTo(input.getAttribute("id"));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenLocalChoices_whenAStableIdIsSubmitted_thenTheModelHasThatPerson(Kind kind) {
        // given
        Subject subject = local(kind);
        render(subject.field());

        // when
        submit("sam");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(1)));
    }

    @ParameterizedTest
    @MethodSource("unknownOrDisabledIds")
    void givenLocalChoices_whenAnUnknownOrDisabledIdIsSubmitted_thenItIsRefusedAndTheModelIsKept(Kind kind, String id) {
        // given
        Subject subject = local(kind);
        render(subject.field());

        // when
        submit(id);

        // then
        assertThat(invalid()).isEqualTo("true");
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(0)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenRemoteChoices_whenAnIdIsSubmitted_thenTheResolverLoadsAFreshPersonForTheModel(Kind kind) {
        // given
        Subject subject = remote(kind, 2);
        render(subject.field());

        // when
        submit("sam");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(1)));
    }

    @ParameterizedTest
    @MethodSource("unresolvableOrDisabledIds")
    void givenRemoteChoices_whenAnUnresolvableOrDisabledIdIsSubmitted_thenItIsRefusedAndTheModelIsKept(Kind kind, String id) {
        // given
        Subject subject = remote(kind, 2);
        render(subject.field());

        // when
        submit(id);

        // then
        assertThat(invalid()).isEqualTo("true");
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(0)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenRemoteChoicesOfAtMostTwo_whenTheUserSearches_thenTheAnswerIsJsonOfTwoAndTheChoiceIsUnchanged(Kind kind) {
        // given
        Subject subject = remote(kind, 2);
        render(subject.field());

        // when
        search(subject.field(), "a");

        // then
        JSONArray results = new JSONArray(tester.getLastResponseAsString());
        assertThat(results.length()).isEqualTo(2);
        assertThat(results.getJSONObject(0).getString("id")).isEqualTo("alex");
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(0)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnOptionalCombobox_whenNothingIsChosen_thenTheModelIsCleared(Kind kind) {
        // given
        Subject subject = local(kind);
        render(subject.field());

        // when
        submit(nothing(kind));

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(nobody(kind));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredCombobox_whenNothingIsChosen_thenItIsRefusedAndTheModelIsKept(Kind kind) {
        // given
        Subject subject = local(kind);
        render(subject.field().setRequired(true));

        // when
        submit(nothing(kind));

        // then
        assertThat(invalid()).isEqualTo("true");
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(0)));
    }

    @Test
    void givenAMultiCombobox_whenTheSameIdIsSubmittedTwice_thenThePersonIsChosenOnce() {
        // given
        Subject subject = local(Kind.MULTIPLE);
        render(subject.field());

        // when
        submit("sam", "sam");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(List.of(PEOPLE.get(1)));
    }

    @Test
    void givenAMultiCombobox_whenAValidAndADisabledIdAreSubmitted_thenBothAreRefusedAndTheModelIsKept() {
        // given
        Subject subject = local(Kind.MULTIPLE);
        render(subject.field());

        // when
        submit("sam", "locked");

        // then
        assertThat(invalid()).isEqualTo("true");
        assertThat(subject.model().getObject()).isEqualTo(List.of(PEOPLE.get(0)));
    }

    @Test
    void givenRemoteChoicesWithoutIdOrResolver_whenTheComboboxRenders_thenItFailsNamingBothSetters() {
        // given
        var field = new SwCombobox<String>("choice", "Choice", Model.of()).setChoices(q -> List.of("One"));

        // when / then
        assertThatThrownBy(() -> render(field)).hasStackTraceContaining("setChoiceId").hasStackTraceContaining("setChoiceResolver");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 201})
    void givenACombobox_whenAMaximumOfChoicesOutsideOneTo200IsSet_thenItIsRefused(int max) {
        // given
        var field = new SwCombobox<String>("choice", "Choice", Model.of());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setMaxChoices(max));
    }

    @Test
    void givenAChoicesModel_whenTheComboboxRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var field = new SwCombobox<>("choice", "Choice", Model.of(PEOPLE.get(0)), counting(PEOPLE, reads, detaches), new ChoiceRenderer<>("name", "id"));

        // when
        render(field);

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAHiddenCombobox_whenThePageRenders_thenItsChoicesModelIsStillDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        var field = new SwCombobox<>("choice", "Choice", Model.of(PEOPLE.get(0)), counting(PEOPLE, new AtomicInteger(), detaches),
                new ChoiceRenderer<>("name", "id"));
        field.setVisible(false);

        // when
        render(field);

        // then
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenMarkupInAChoiceGroupAndPlaceholder_whenTheComboboxRenders_thenEverythingIsEscaped() {
        // given
        var field = new SwCombobox<>("choice", "Choice", Model.of("<unsafe>"), Model.ofList(List.of("<unsafe>"))).setGroup(x -> "\"<group>")
                .setPlaceholder("<prompt>");

        // when
        render(field);

        // then
        assertThat(tester.getLastResponseAsString()).contains("&lt;unsafe&gt;", "&quot;&lt;group&gt;", "&lt;prompt&gt;").doesNotContain("<unsafe>", "<prompt>");
    }

    @Test
    void givenRemoteChoices_whenAQueryOf300CharactersArrives_thenTheSearchGetsOnlyTheFirst256() {
        // given
        AtomicInteger length = new AtomicInteger();
        var field = new SwCombobox<Person>("choice", "Choice", Model.of(PEOPLE.get(0))).setChoices(q -> {
            length.set(q.length());
            return PEOPLE;
        }).setChoiceId(Person::id).setChoiceResolver(ComboboxTest::resolve).setDisplay(Person::name);
        render(field);

        // when
        search(field, "x".repeat(300));

        // then
        assertThat(length.get()).isEqualTo(256);
    }

    @Test
    void givenAResolverThatLoadsSomebodyElse_whenAnIdIsSubmitted_thenItIsRefused() {
        // given
        render(new SwCombobox<Person>("choice", "Choice", Model.of(PEOPLE.get(0))).setChoices(q -> PEOPLE).setChoiceId(Person::id)
                .setChoiceResolver(id -> PEOPLE.get(0)).setDisplay(Person::name));

        // when
        submit("sam");

        // then
        assertThat(invalid()).isEqualTo("true");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenRemoteChoicesOfAtMostOneBesideAFailingField_whenAnotherPersonIsSubmitted_thenTheModelIsKeptAndThatPersonStaysSelected(Kind kind) {
        // given
        Subject subject = remote(kind, 1);
        Form<Void> form = new Form<>("form");
        form.add(subject.field(), new TextField<String>("required", Model.of()).setRequired(true));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='choice'></div><input wicket:id='required'></form>"));

        // when
        submit("sam");

        // then
        assertThat(subject.model().getObject()).isEqualTo(only(kind, PEOPLE.get(0)));
        var selected = TagTester.createTagByAttribute(tester.getLastResponseAsString(), "value", "sam");
        assertThat(selected).isNotNull();
        assertThat(selected.getAttribute("selected")).isNotNull();
    }
}

package dev.jbaby.shadwick.components;

import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwStepsTest {
    private static final List<String> ORDER = List.of("Ordered", "Paid", "Shipped", "Delivered");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.ENGLISH);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwSteps steps) {
        tester.startComponentInPage(steps);
    }

    private void renderAgain() {
        tester.startPage(tester.getLastRenderedPage());
    }

    private List<TagTester> items() {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "items", false);
    }

    /** Each step's link, or the span it is when the step can't be selected (its no-script copy left out). */
    private List<TagTester> links() {
        return tester.getTagsByWicketId("link");
    }

    /** One part of each step, such as its title, number or status. */
    private List<String> parts(String part) {
        return links().stream().map(link -> link.getChild("class", "sw-step-" + part).getValue()).toList();
    }

    private TagTester list() {
        return tester.getTagByWicketId("list");
    }

    /** Runs a step's selection as an old request for it would, whatever the step shows now. */
    private void selectFromAnOldPage(int index) {
        ((AjaxLink<?>) tester.getComponentFromLastRenderedPage("steps:list:items:" + index + ":link")).onClick(null);
    }

    @Test
    void givenSteps_whenTheyRender_thenTheyAreANativeOrderedListNamedSteps() {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(2));

        // when
        render(steps);

        // then
        assertThat(list().getName()).isEqualTo("ol");
        assertThat(list().getAttribute("role")).isEqualTo("list");
        assertThat(list().getAttribute("aria-label")).isEqualTo("Steps");
    }

    @Test
    void givenTheThirdStepCurrent_whenTheStepsRender_thenTheEarlierAreDoneTheLaterUpcomingAndOnlyItIsCurrent() {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(2));

        // when
        render(steps);

        // then
        assertThat(items()).extracting(item -> item.getAttribute("data-state")).containsExactly("done", "done", "current", "upcoming");
        assertThat(items()).extracting(item -> item.getAttribute("aria-current")).containsExactly(null, null, "step", null);
        assertThat(parts("status")).containsExactly("Completed", "Completed", "Current", "Upcoming");
    }

    @Test
    void givenStepsWithoutASelectionCallback_whenTheyRender_thenEachShowsItsNumberAndTitleAsPlainText() {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(2));

        // when
        render(steps);

        // then
        assertThat(parts("title")).containsExactlyElementsOf(ORDER);
        assertThat(parts("number")).containsExactly("1", "2", "3", "4");
        assertThat(links()).extracting(TagTester::getName).containsOnly("span");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, -9, Integer.MIN_VALUE})
    void givenNoOrANegativeCurrentStep_whenTheStepsRender_thenNoneHasStarted(Integer current) {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(current));

        // when
        render(steps);

        // then
        assertThat(items()).extracting(item -> item.getAttribute("data-state")).containsOnly("upcoming");
        assertThat(items()).allMatch(item -> item.getAttribute("aria-current") == null);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 5, Integer.MAX_VALUE})
    void givenACurrentStepPastTheEnd_whenTheStepsRender_thenAllAreDone(int current) {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(current));

        // when
        render(steps);

        // then
        assertThat(items()).extracting(item -> item.getAttribute("data-state")).containsOnly("done");
        assertThat(items()).allMatch(item -> item.getAttribute("aria-current") == null);
    }

    @Test
    void givenASelectionCallback_whenTheStepsRender_thenOnlyTheDoneStepsAreLinksWithANoScriptCopy() {
        // given
        SwSteps steps = new SwSteps("steps", ORDER, Model.of(2)).setOnSelect((target, index) -> { });

        // when
        render(steps);

        // then
        assertThat(links()).extracting(TagTester::getName).containsExactly("a", "a", "span", "span");
        assertThat(html()).contains("<noscript");
    }

    @Test
    void givenACallbackThatMovesTheCurrentStep_whenADoneStepIsClicked_thenTheResponseShowsItAsCurrent() {
        // given
        var current = Model.of(2);
        var selected = Model.of(-1);
        var steps = new SwSteps("steps", ORDER, current);
        steps.setOnSelect((target, index) -> {
            selected.setObject(index);
            current.setObject(index);
            target.add(steps);
        });
        render(steps);

        // when
        tester.executeAjaxEvent("steps:list:items:1:link", "click");

        // then
        assertThat(selected.getObject()).isEqualTo(1);
        assertThat(current.getObject()).isEqualTo(1);
        assertThat(html()).contains("aria-current=\"step\"", "data-state=\"current\"");
        assertThat(parts("status").get(1)).isEqualTo("Current");
        assertThat(links().get(1).getName()).isEqualTo("span");
    }

    @Test
    void givenADoneStepThatIsNowInTheFuture_whenAnOldPageSelectsIt_thenNothingIsSelected() {
        // given
        var current = Model.of(2);
        var selected = Model.of(-1);
        render(new SwSteps("steps", ORDER, current).setOnSelect((target, index) -> selected.setObject(index)));
        current.setObject(0);

        // when
        selectFromAnOldPage(1);

        // then
        assertThat(selected.getObject()).isEqualTo(-1);
    }

    @Test
    void givenADoneStepThatWasRenamed_whenAnOldPageSelectsIt_thenNothingIsSelected() {
        // given
        var titles = Model.ofList(new ArrayList<>(ORDER));
        var selected = Model.of(-1);
        render(new SwSteps("steps", titles, Model.of(2)).setOnSelect((target, index) -> selected.setObject(index)));
        titles.setObject(List.of("Different", "Renamed"));
        tester.getLastRenderedPage().detach();

        // when
        selectFromAnOldPage(1);

        // then
        assertThat(selected.getObject()).isEqualTo(-1);
    }

    @Test
    void givenADoneStepThatWasRemoved_whenAnOldPageSelectsIt_thenNothingIsSelected() {
        // given
        var titles = Model.ofList(new ArrayList<>(ORDER));
        var selected = Model.of(-1);
        render(new SwSteps("steps", titles, Model.of(2)).setOnSelect((target, index) -> selected.setObject(index)));
        titles.setObject(List.of());
        tester.getLastRenderedPage().detach();

        // when
        selectFromAnOldPage(1);

        // then
        assertThat(selected.getObject()).isEqualTo(-1);
    }

    @Test
    void givenTheCallbackClearedAfterRendering_whenAnOldPageSelectsAStep_thenNothingIsSelected() {
        // given
        var selected = Model.of(-1);
        var steps = new SwSteps("steps", ORDER, Model.of(2)).setOnSelect((target, index) -> selected.setObject(index));
        render(steps);
        steps.setOnSelect(null);

        // when
        selectFromAnOldPage(0);

        // then
        assertThat(selected.getObject()).isEqualTo(-1);
    }

    @Test
    void givenTheStepsDisabledAfterRendering_whenAnOldPageSelectsAStep_thenNothingIsSelected() {
        // given
        var selected = Model.of(-1);
        var steps = new SwSteps("steps", ORDER, Model.of(2)).setOnSelect((target, index) -> selected.setObject(index));
        render(steps);
        steps.setEnabled(false);

        // when
        selectFromAnOldPage(0);

        // then
        assertThat(selected.getObject()).isEqualTo(-1);
    }

    @Test
    void givenModels_whenTheStepsRender_thenTheTitlesAndCurrentStepAreReadOnceAndAllAreDetached() {
        // given
        var titles = new CountingModel<List<String>>(ORDER);
        var current = new CountingModel<>(1);
        var label = new CountingModel<>("Order status");

        // when
        render(new SwSteps("steps", titles, current).setLabel(label));

        // then
        assertThat(titles.reads).isEqualTo(1);
        assertThat(current.reads).isEqualTo(1);
        assertThat(titles.detaches).isEqualTo(1);
        assertThat(current.detaches).isEqualTo(1);
        assertThat(label.detaches).isEqualTo(1);
    }

    @Test
    void givenRenderedStepsThatAreHidden_whenThePageRendersAgain_thenNoModelIsReadButAllAreDetached() {
        // given
        var titles = new CountingModel<List<String>>(ORDER);
        var current = new CountingModel<>(1);
        var label = new CountingModel<>("Order status");
        var steps = new SwSteps("steps", titles, current).setLabel(label);
        render(steps);
        steps.setVisible(false);

        // when
        renderAgain();

        // then
        assertThat(titles.reads).isEqualTo(1);
        assertThat(current.reads).isEqualTo(1);
        assertThat(titles.detaches).isEqualTo(2);
        assertThat(current.detaches).isEqualTo(2);
        assertThat(label.detaches).isEqualTo(2);
    }

    @Test
    void givenNoTitles_whenTheStepsRender_thenTheListIsEmpty() {
        // given
        SwSteps steps = new SwSteps("steps", Model.<String>ofList(null), Model.of(0));

        // when
        render(steps);

        // then
        assertThat(items()).isEmpty();
    }

    @Test
    void givenRenderedEmptyStepsThatGetOneTitle_whenTheyRenderAgain_thenTheyShowThatOneStep() {
        // given
        var titles = Model.<String>ofList(null);
        render(new SwSteps("steps", titles, Model.of(0)));
        titles.setObject(List.of("Only"));

        // when
        renderAgain();

        // then
        assertThat(items()).hasSize(1);
        assertThat(parts("title")).containsExactly("Only");
    }

    @Test
    void givenRenderedStepsWhoseTitlesBecameEmpty_whenTheyRenderAgain_thenTheListIsEmpty() {
        // given
        var titles = Model.ofList(List.of("Only"));
        render(new SwSteps("steps", titles, Model.of(0)));
        titles.setObject(List.of());

        // when
        renderAgain();

        // then
        assertThat(items()).isEmpty();
    }

    @Test
    void givenATitleAndALabelWithMarkupCharacters_whenTheStepsRender_thenBothAreEscaped() {
        // given
        SwSteps steps = new SwSteps("steps", List.of("<script>literal</script>", ""), Model.of(0)).setLabel(Model.of("Order <status>"));

        // when
        render(steps);

        // then
        assertThat(html()).contains("&lt;script&gt;literal&lt;/script&gt;", "Order &lt;status&gt;");
    }

    @Test
    void givenALabelThatBecameBlank_whenTheStepsRenderAgain_thenTheDefaultLabelIsUsed() {
        // given
        var label = Model.of("Order status");
        render(new SwSteps("steps", ORDER, Model.of(0)).setLabel(label));
        label.setObject(" ");

        // when
        renderAgain();

        // then
        assertThat(list().getAttribute("aria-label")).isEqualTo("Steps");
    }

    @Test
    void givenANewTextLabelAfterRendering_whenTheStepsRenderAgain_thenItLabelsTheList() {
        // given
        var steps = new SwSteps("steps", ORDER, Model.of(0)).setLabel(Model.of("Order status"));
        render(steps);
        steps.setLabel("Custom");

        // when
        renderAgain();

        // then
        assertThat(list().getAttribute("aria-label")).isEqualTo("Custom");
    }

    @ParameterizedTest
    @CsvSource({"en,Steps,Completed,Current,Upcoming", "de,Schritte,Abgeschlossen,Aktuell,Ausstehend", "fr,Étapes,Terminée,En cours,À venir",
            "es,Pasos,Completado,Actual,Próximo", "it,Passaggi,Completato,Attuale,Successivo", "ja,ステップ,完了,現在,未完了",
            "nl,Stappen,Voltooid,Huidig,Komend", "pt,Etapas,Concluída,Atual,Próxima", "hr,Koraci,Dovršeno,Trenutačno,Slijedi"})
    void givenASessionInALanguage_whenTheStepsRender_thenTheListAndEveryStateAreNamedInIt(
            String language, String label, String done, String current, String upcoming) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(new SwSteps("steps", ORDER, Model.of(1)));

        // then
        assertThat(list().getAttribute("aria-label")).isEqualTo(label);
        assertThat(parts("status")).containsExactly(done, current, upcoming, upcoming);
    }

    @Test
    void whenStepsHaveNoTitlesModelOrNoCurrentStepModel_thenTheyAreRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new SwSteps("steps", (IModel<List<String>>) null, Model.of(0)));
        assertThatNullPointerException().isThrownBy(() -> new SwSteps("steps", ORDER, null));
    }

    static class CountingModel<T> implements IModel<T> {
        T value;
        int reads;
        int detaches;

        CountingModel(T value) {
            this.value = value;
        }

        @Override
        public T getObject() {
            reads++;
            return value;
        }

        @Override
        public void detach() {
            detaches++;
        }
    }
}

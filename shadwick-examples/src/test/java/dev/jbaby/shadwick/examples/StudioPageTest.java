package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Skin;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class StudioPageTest {
    /** Fern & Field's website, half done: its third and fourth tasks are open. */
    private static final long WEBSITE = 1;
    private static final Pattern COMPONENT = Pattern.compile("<component id=\"([^\"]+)\"");
    private static final Pattern LANGUAGES = Pattern.compile("<select wicket:id=\"language\" name=\"language\">(.*?)</select>",
            Pattern.DOTALL);
    private static final Pattern OPTION = Pattern.compile("<option[^>]* value=\"([^\"]*)\"");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = newTester();
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    /** A visitor's tester, keeping wicket:id in the markup for getTagByWicketId. */
    private static WicketTester newTester() {
        WicketTester tester = new WicketTester(new ExamplesApplication());
        tester.getApplication().getMarkupSettings().setStripWicketTags(false);
        return tester;
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String heading() {
        return tester.getTagByWicketId("heading").getValue();
    }

    private String idOf(String wicketId) {
        return tester.getTagByWicketId(wicketId).getAttribute("id");
    }

    private Set<String> updatedComponents() {
        return COMPONENT.matcher(html()).results().map(id -> id.group(1)).collect(Collectors.toSet());
    }

    private List<String> offeredLanguages() {
        Matcher languages = LANGUAGES.matcher(html());
        assertThat(languages.find()).as("the language picker").isTrue();
        return OPTION.matcher(languages.group(1)).results().map(option -> option.group(1)).toList();
    }

    private void openProject() {
        tester.startPage(StudioPage.class, StudioPage.route("project", WEBSITE));
    }

    private void completeThirdTask() {
        tester.clickLink("content:taskItems:tasks:2:row:toggle");
    }

    private void applyLanguage(int index) {
        FormTester preferences = tester.newFormTester("provider:workspace:topNav:topNavExtra:settings");
        preferences.select("language", index);
        preferences.submit("apply");
    }

    private FormTester newProject(String name, String client) {
        tester.clickLink("newProject");
        FormTester form = tester.newFormTester("projectEditor:dialog:form");
        form.setValue("content:name:input", name);
        form.setValue("content:client:input", client);
        return form;
    }

    private static Properties properties(String name) throws Exception {
        Properties properties = new Properties();
        try (var stream = StudioPage.class.getResourceAsStream(name)) {
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return properties;
    }

    static Stream<Arguments> screensInEverySkin() {
        return Stream.of("overview", "projects", "project", "invoices")
                .flatMap(view -> Arrays.stream(Skin.values()).map(skin -> Arguments.of(view, skin)));
    }

    @ParameterizedTest
    @MethodSource("screensInEverySkin")
    void whenAScreenRendersInASkin_thenItIsTheStudioInThatSkinWithoutInlineStylesOrHandlers(String view, Skin skin) {
        // when
        tester.startPage(StudioPage.class, StudioPage.route(view, WEBSITE).set("skin", skin.id()));

        // then
        tester.assertRenderedPage(StudioPage.class);
        assertThat(html()).contains("Clover", "studio", "shadwick-" + skin.id()).doesNotContain("style=", "onclick=");
    }

    @Test
    void givenANewProjectWithEveryField_whenItIsConfirmed_thenItIsSavedAndShown() {
        // given
        tester.startPage(StudioPage.class);
        FormTester form = newProject("A brighter future", "Bright Studio");
        form.setValue("content:category:input", "Identity");
        form.setValue("content:due:input", "2027-01-20");
        form.setValue("content:budget:input", "4200");

        // when
        tester.executeAjaxEvent("projectEditor:dialog:form:confirm", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(StudioWorkspace.get().projects()).hasSize(5);
        assertThat(html()).contains("Bright Studio", "A brighter future");
    }

    @Test
    void givenAnEmptyNewProject_whenItIsConfirmed_thenTheDialogStaysOpenWithItsErrorsAndNothingIsSaved() {
        // given
        tester.startPage(StudioPage.class);
        tester.clickLink("newProject");
        tester.newFormTester("projectEditor:dialog:form");

        // when
        tester.executeAjaxEvent("projectEditor:dialog:form:confirm", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "'Project name' is required.")
                .doesNotContain(".close()");
        assertThat(StudioWorkspace.get().projects()).hasSize(4);
    }

    @Test
    void givenAProjectChangedAfterItsEditorOpened_whenTheEditIsConfirmed_thenItIsRefusedAndTheNameIsKept() {
        // given
        openProject();
        tester.clickLink("content:edit");
        StudioWorkspace.get().completeTask(WEBSITE, 13, false);
        tester.newFormTester("projectEditor:dialog:form").setValue("content:name:input", "A conflicting edit");

        // when
        tester.executeAjaxEvent("projectEditor:dialog:form:confirm", "click");

        // then
        assertThat(html()).contains("Refresh before editing");
        assertThat(StudioWorkspace.get().project(WEBSITE).name()).isEqualTo("A little closer to nature.");
    }

    @Test
    void givenAHalfDoneProject_whenATaskIsCompleted_thenTheProjectIsThreeQuartersDone() {
        // given
        openProject();

        // when
        completeThirdTask();

        // then
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(75);
    }

    @Test
    void givenAHalfDoneProject_whenATaskIsCompleted_thenOnlyTheRowTheProgressAndTheFeedbackAreUpdatedInPlace() {
        // given
        openProject();
        String row = TagTester.createTagsByAttribute(html(), "wicket:id", "row", false).get(2).getAttribute("id");
        Set<String> changed = Set.of(row, idOf("progress"), idOf("percent"), idOf("taskCount"), idOf("feedback"));

        // when
        completeThirdTask();

        // then
        assertThat(updatedComponents()).containsExactlyInAnyOrderElementsOf(changed);
        assertThat(html()).doesNotContain("<redirect>", "window.location");
    }

    @Test
    void givenACompletedTask_whenItIsToggledAgain_thenItIsOpenAgain() {
        // given
        openProject();
        completeThirdTask();

        // when
        completeThirdTask();

        // then
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(50);
    }

    @Test
    void givenAWorkspaceResetInAnotherTab_whenATaskIsCompletedOnTheOldPage_thenNothingChangesAndThePageSaysSo() {
        // given
        openProject();
        completeThirdTask();
        StudioWorkspace.reset();

        // when
        tester.clickLink("content:taskItems:tasks:3:row:toggle");

        // then
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(50);
        assertThat(html()).contains("reset in another tab");
    }

    @Test
    void givenAPageWhoseProjectContextChanged_whenATaskIsCompleted_thenNothingChangesAndThePageSaysSo() {
        // given
        openProject();
        tester.getLastRenderedPage().getPageParameters().set("project", 2);

        // when
        completeThirdTask();

        // then
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(50);
        assertThat(html()).contains("workspace changed before this action").doesNotContain("<redirect>");
    }

    @Test
    void givenARestoredProjectPage_whenATaskIsCompleted_thenTheProjectIsThreeQuartersDone() {
        // given
        openProject();
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((StudioPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        completeThirdTask();

        // then
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(75);
    }

    @Test
    void givenAnUnpaidInvoiceOpenOnTheProject_whenItIsPaid_thenItIsMarkedPaidInPlaceWithoutLeavingTheProject() {
        // given
        openProject();
        String content = idOf("content");
        tester.clickLink("content:invoices:1:inspect");
        tester.newFormTester("invoiceDialog:dialog:form");

        // when
        tester.executeAjaxEvent("invoiceDialog:dialog:form:confirm", "click");

        // then
        assertThat(StudioWorkspace.get().invoice(2).paid()).isTrue();
        assertThat(html()).contains("data-variant=\"secondary\">Paid</span>", "Payment recorded.")
                .doesNotContain("<redirect>", "<component id=\"" + content + "\"");
    }

    @Test
    void givenAnInvoiceDialogFromEarlierSubmittedForAnotherInvoice_whenItIsConfirmed_thenNoInvoiceIsPaid() {
        // given
        openProject();
        tester.clickLink("content:invoices:1:inspect");
        String earlier = TagTester.createTagByAttribute(html(), "name", "content:context").getAttribute("value");
        tester.clickLink("content:back");
        tester.clickLink("content:results:projects:2:open");
        tester.clickLink("content:invoices:0:inspect");
        tester.newFormTester("invoiceDialog:dialog:form").setValue("content:context", earlier);

        // when
        tester.executeAjaxEvent("invoiceDialog:dialog:form:confirm", "click");

        // then
        assertThat(StudioWorkspace.get().invoice(2).paid()).isFalse();
        assertThat(StudioWorkspace.get().invoice(3).paid()).isFalse();
        assertThat(html()).contains("workspace changed before this action");
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de"})
    void givenAPaidInvoice_whenTheLanguageAndSkinChangeInTheAddress_thenTheWorkspaceKeepsItsData(String language) {
        // given
        tester.startPage(StudioPage.class);
        var generation = StudioWorkspace.get().generation;
        StudioWorkspace.get().pay(2);

        // when
        tester.startPage(StudioPage.class, StudioPage.route("invoices", 0).set("lang", language).set("skin", "nova"));

        // then
        assertThat(html()).contains("lang=\"" + language + "\"", "shadwick-nova");
        assertThat(StudioWorkspace.get().generation).isEqualTo(generation);
        assertThat(StudioWorkspace.get().invoice(2).paid()).isTrue();
    }

    @Test
    void givenTheOverview_whenGermanIsApplied_thenTheOverviewAndTheSettingsAreInGerman() {
        // given
        tester.startPage(StudioPage.class);

        // when
        applyLanguage(1);

        // then
        assertThat(heading()).isEqualTo("Ein guter Tag für neue Ideen.");
        assertThat(html()).contains("Aktive Projekte", "Demo-Einstellungen", "Sprache", "Einstellungen anwenden")
                .doesNotContain("Application copy stays in English");
    }

    @Test
    void givenGermanApplied_whenTheProjectsOpen_thenTheyAreInGerman() {
        // given
        tester.startPage(StudioPage.class);
        applyLanguage(1);

        // when
        tester.startPage(StudioPage.class, StudioPage.route("projects", 0));

        // then
        assertThat(heading()).isEqualTo("Gute Arbeit nimmt Gestalt an.");
        assertThat(html()).contains("Projekte durchsuchen", "In Bearbeitung", "Alle Projekte");
    }

    @Test
    void givenGermanApplied_whenATaskIsCompleted_thenTheFeedbackIsGermanAndTheEnteredTitleIsKept() {
        // given
        tester.startPage(StudioPage.class);
        applyLanguage(1);
        openProject();

        // when
        completeThirdTask();

        // then
        assertThat(html()).contains("Aufgabe abgeschlossen", "3 von 4 abgeschlossen");
        assertThat(StudioWorkspace.get().project(WEBSITE).tasks().get(2).title()).isEqualTo("Review the mobile experience");
    }

    @Test
    void givenGermanApplied_whenTheInvoicesOpen_thenTheyAreInGerman() {
        // given
        tester.startPage(StudioPage.class);
        applyLanguage(1);

        // when
        tester.startPage(StudioPage.class, StudioPage.route("invoices", 0));

        // then
        assertThat(html()).contains("Rechnungen", "Bezahlt", "Zahlung ausstehend", "CSV exportieren");
    }

    @Test
    void givenGermanACompletedTaskAndTheInvoices_whenEnglishIsApplied_thenTheInvoicesAreInEnglishWithTheSameWork() {
        // given
        tester.startPage(StudioPage.class);
        var generation = StudioWorkspace.get().generation;
        applyLanguage(1);
        openProject();
        completeThirdTask();
        tester.startPage(StudioPage.class, StudioPage.route("invoices", 0));

        // when
        applyLanguage(0);

        // then
        assertThat(heading()).isEqualTo("The business of good work.");
        assertThat(StudioWorkspace.get().generation).isEqualTo(generation);
        assertThat(StudioWorkspace.get().project(WEBSITE).progress()).isEqualTo(75);
    }

    @Test
    void givenACroatianSession_whenTheStudioRenders_thenItIsInEnglishAndOffersEnglishAndGerman() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr"));

        // when
        tester.startPage(StudioPage.class);

        // then
        assertThat(heading()).isEqualTo("A good day to create.");
        assertThat(offeredLanguages()).containsExactly("en", "de");
    }

    @Test
    void whenFrenchIsAskedForInTheAddress_thenTheStudioUsesEnglish() {
        // when
        tester.startPage(StudioPage.class, StudioPage.route("overview", 0).set("lang", "fr"));

        // then
        assertThat(tester.getSession().getLocale()).isEqualTo(Locale.ENGLISH);
        assertThat(heading()).isEqualTo("A good day to create.");
    }

    @Test
    void givenFiltersInTheAddress_whenTheProjectsRender_thenTheFilterFormIsANativeGetWithStableNamesAndValues() {
        // given
        var parameters = StudioPage.route("projects", 0).set("lang", "de").set("q", "Sunday").set("status", "In progress");

        // when
        tester.startPage(StudioPage.class, parameters);

        // then
        assertThat(tester.getTagByWicketId("filters").getAttribute("method")).isEqualTo("get");
        assertThat(html()).contains("name=\"q\"", "name=\"status\"", "name=\"sort\"", "name=\"view\" value=\"projects\"",
                "value=\"In progress\"", "In Bearbeitung");
    }

    @Test
    void givenASearchInTheAddress_whenTheProjectsRender_thenOnlyTheMatchingProjectsShow() {
        // given
        var parameters = StudioPage.route("projects", 0).set("q", "Sunday");

        // when
        tester.startPage(StudioPage.class, parameters);

        // then
        assertThat(html()).contains("Sunday Coffee").doesNotContain("Common Ground</strong>");
    }

    @Test
    void whenTheTextsAreLoaded_thenTheGermanBundleHasATextForEveryEnglishOne() throws Exception {
        // when
        Properties english = properties("StudioPage.properties");
        Properties german = properties("StudioPage_de.utf8.properties");

        // then
        assertThat(german.keySet()).containsExactlyInAnyOrderElementsOf(english.keySet());
        assertThat(german.values()).allSatisfy(value -> assertThat(value.toString()).isNotBlank());
    }

    @Test
    void whenAMissingProjectIsOpened_thenThePageSaysSoAndLinksBackToTheProjects() {
        // when
        tester.startPage(StudioPage.class, StudioPage.route("project", 999));

        // then
        assertThat(html()).contains("isn’t in your workspace", "Back to projects");
    }

    @Test
    void whenASearchMatchesNoProject_thenThePageSaysSo() {
        // when
        tester.startPage(StudioPage.class, StudioPage.route("projects", 0).set("q", "not-a-client"));

        // then
        assertThat(html()).contains("No projects match", "0 projects");
    }

    @Test
    void givenAVisitorWhoPaidAnInvoice_whenAnotherVisitorOpensTheStudio_thenTheyGetTheirOwnUnpaidWorkspace() {
        // given
        tester.startPage(StudioPage.class);
        StudioWorkspace first = StudioWorkspace.get();
        first.pay(2);
        tester.destroy();
        tester = newTester();

        // when
        tester.startPage(StudioPage.class);

        // then
        assertThat(StudioWorkspace.get().generation).isNotEqualTo(first.generation);
        assertThat(StudioWorkspace.get().invoice(2).paid()).isFalse();
        assertThat(first.invoice(2).paid()).isTrue();
    }
}

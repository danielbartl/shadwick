package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class StepsPageTest {
    private static final Pattern PROJECT_STAGES = Pattern.compile(
            "<div id=\"[^\"]+\"><div class=\"sw-steps-shell\">\\s*<ol class=\"sw-steps\" role=\"list\" aria-label=\"Project stages\">(.*?)</ol>",
            Pattern.DOTALL);
    private static final Pattern CURRENT = Pattern.compile("aria-current=\"step\">.*?class=\"sw-step-title\">([^<]+)<", Pattern.DOTALL);
    private static final Pattern STATUS = Pattern.compile("class=\"sw-step-status\">([^<]+)<");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new ExamplesApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private Matcher projectStages() {
        Matcher stages = PROJECT_STAGES.matcher(html());
        assertThat(stages.find()).as("the project stages in the response").isTrue();
        return stages;
    }

    /** The project's stages without their no-script copies. */
    private String stageMarkup() {
        return projectStages().group(1).replaceAll("(?s)<noscript>.*?</noscript>", "");
    }

    private String currentStage() {
        Matcher current = CURRENT.matcher(stageMarkup());
        assertThat(current.find()).as("a current stage").isTrue();
        return current.group(1);
    }

    private List<String> statuses() {
        return STATUS.matcher(stageMarkup()).results().map(status -> status.group(1)).toList();
    }

    private FormTester projectNamed(String name) {
        FormTester form = tester.newFormTester("form");
        form.setValue("name:input", name);
        return form;
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(StepsPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((StepsPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    @Test
    void whenThePageRenders_thenTheProjectIsAtReviewWithDetailsCompleted() {
        // when
        tester.startPage(StepsPage.class);

        // then
        assertThat(currentStage()).isEqualTo("Review");
        assertThat(statuses()).containsExactly("Completed", "Current", "Upcoming");
    }

    @Test
    void givenAnEmptyName_whenNextIsSubmittedNatively_thenTheProjectStaysAtReview() {
        // given
        tester.startPage(StepsPage.class);
        FormTester form = projectNamed("");

        // when
        form.submit("normal");

        // then
        assertThat(currentStage()).isEqualTo("Review");
        assertThat(html()).contains("aria-invalid=\"true\"");
    }

    @Test
    void givenAName_whenNextIsSubmittedNatively_thenTheProjectMovesToPublish() {
        // given
        tester.startPage(StepsPage.class);
        FormTester form = projectNamed("New project");

        // when
        form.submit("normal");

        // then
        tester.assertNoErrorMessage();
        assertThat(currentStage()).isEqualTo("Publish");
        assertThat(html()).contains("Now at Publish.");
    }

    @Test
    void givenAnEmptyName_whenNextIsSubmittedWithAjax_thenTheFieldShowsItsErrorInPlace() {
        // given
        tester.startPage(StepsPage.class);
        projectNamed("");

        // when
        tester.executeAjaxEvent("form:next", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback").doesNotContain("Project stages");
    }

    @Test
    void givenAnEmptyName_whenTheCompletedDetailsStageIsSelected_thenTheProjectReturnsToDetailsWithoutValidating() {
        // given
        tester.startPage(StepsPage.class);
        projectNamed("");

        // when
        tester.executeAjaxEvent("form:steps:list:items:0:link", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(currentStage()).isEqualTo("Details");
        assertThat(html()).contains("Returned to Details.");
    }

    @Test
    void givenTheProjectBackAtDetailsAndAName_whenNextIsSubmittedWithAjax_thenItMovesToReview() {
        // given
        tester.startPage(StepsPage.class);
        tester.executeAjaxEvent("form:steps:list:items:0:link", "click");
        projectNamed("New project");

        // when
        tester.executeAjaxEvent("form:next", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(currentStage()).isEqualTo("Review");
    }

    @Test
    void givenTheProjectAtReview_whenItIsMarkedComplete_thenEveryStageIsCompleted() {
        // given
        tester.startPage(StepsPage.class);

        // when
        tester.executeAjaxEvent("form:finish", "click");

        // then
        assertThat(statuses()).containsExactly("Completed", "Completed", "Completed");
        assertThat(html()).contains("All stages complete.");
    }

    @Test
    void givenTheIndicator_whenItIsReplacedWithAjax_thenTheNewIndicatorShowsTheSameStage() {
        // given
        tester.startPage(StepsPage.class);

        // when
        tester.executeAjaxEvent("form:replace", "click");

        // then
        assertThat(currentStage()).isEqualTo("Review");
    }

    @Test
    void givenAReplacedIndicator_whenTheCompletedDetailsStageIsSelected_thenTheProjectReturnsToDetails() {
        // given
        tester.startPage(StepsPage.class);
        tester.executeAjaxEvent("form:replace", "click");

        // when
        tester.executeAjaxEvent("form:steps:list:items:0:link", "click");

        // then
        assertThat(currentStage()).isEqualTo("Details");
    }

    @Test
    void givenACompletedProject_whenItIsStartedAgain_thenDetailsIsCurrent() {
        // given
        tester.startPage(StepsPage.class);
        tester.executeAjaxEvent("form:finish", "click");

        // when
        tester.executeAjaxEvent("form:reset", "click");

        // then
        assertThat(currentStage()).isEqualTo("Details");
        assertThat(html()).contains("Back at project details.");
    }

    @Test
    void givenARestoredCompletedProject_whenTheReviewStageIsSelected_thenReviewIsCurrent() {
        // given
        startRestoredPage();
        tester.executeAjaxEvent("form:finish", "click");

        // when
        tester.executeAjaxEvent("form:steps:list:items:1:link", "click");

        // then
        assertThat(currentStage()).isEqualTo("Review");
    }

    @Test
    void givenARestoredPageWithAReplacedIndicator_whenTheCompletedDetailsStageIsSelected_thenTheProjectReturnsToDetails() {
        // given
        startRestoredPage();
        tester.executeAjaxEvent("form:replace", "click");

        // when
        tester.executeAjaxEvent("form:steps:list:items:0:link", "click");

        // then
        assertThat(currentStage()).isEqualTo("Details");
    }

    @Test
    void whenTheCatalogIsAskedForThePage_thenItIsAtTheStepsRoute() {
        // when
        String route = CatalogPages.find(StepsPage.class).route();

        // then
        assertThat(route).isEqualTo("steps");
    }

    @Test
    void whenThePageSourcesAreListed_thenTheyIncludeItsJavaAndMarkup() {
        // when
        var files = ExampleSources.files(StepsPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains("StepsPage.java", "StepsPage.html");
    }
}

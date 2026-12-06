package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class LazyLoadPageTest {
    /** The shared timer that loads every pending panel, armed by a response. */
    private static final String TIMER = "Wicket.Timer.set";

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

    private int count(String text) {
        return (int) Pattern.compile(Pattern.quote(text)).matcher(html()).results().count();
    }

    private void fireTimers() {
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());
    }

    private FormTester seats(String seats) {
        FormTester form = tester.newFormTester("revenue:content:editor");
        form.setValue("seats:input", seats);
        return form;
    }

    private LazyLoadPage serialized(LazyLoadPage page) {
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (LazyLoadPage) serializer.deserialize(serializer.serialize(page));
    }

    private LazyLoadPage lastPage() {
        return (LazyLoadPage) tester.getLastRenderedPage();
    }

    @Test
    void whenThePageRenders_thenTheReportsAreStillLoadingWithOneSharedTimer() {
        // when
        tester.startPage(LazyLoadPage.class);

        // then
        assertThat(html()).containsPattern("<div id=\"revenue[0-9a-f]+\" aria-busy=\"true\" class=\"sw-lazy-load\">")
                .containsPattern("<div id=\"queued[0-9a-f]+\" aria-busy=\"true\" class=\"sw-lazy-load\">")
                .doesNotContain("Seats 12; projected total");
        assertThat(count(TIMER)).isEqualTo(1);
    }

    @Test
    void givenPendingReports_whenTheTimerFires_thenTheReadyReportAndTheFailureLoadAndTheTimerWaitsForTheQueuedOne() {
        // given
        tester.startPage(LazyLoadPage.class);

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Seats 12; projected total 1506.00.", "Report unavailable");
        assertThat(count(TIMER)).isEqualTo(1);
    }

    @Test
    void givenALoadedReport_whenZeroSeatsAreSavedWithAjax_thenTheFieldShowsItsErrorInPlace() {
        // given
        tester.startPage(LazyLoadPage.class);
        fireTimers();
        seats("0");

        // when
        tester.executeAjaxEvent("revenue:content:editor:save", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback").doesNotContain("projected total");
    }

    @Test
    void givenALoadedReport_whenTwentySeatsAreSavedWithAjax_thenTheTotalIsUpdated() {
        // given
        tester.startPage(LazyLoadPage.class);
        fireTimers();
        seats("20");

        // when
        tester.executeAjaxEvent("revenue:content:editor:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Seats 20; projected total 2510.00.");
    }

    @Test
    void givenALoadedReport_whenTenSeatsAreSubmittedNatively_thenTheTotalIsUpdated() {
        // given
        tester.startPage(LazyLoadPage.class);
        fireTimers();
        FormTester form = seats("10");

        // when
        form.submit("normal");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Seats 10; projected total 1255.00.");
    }

    @Test
    void givenAFailedReportRetried_whenTheTimerFires_thenTheRecoveredReportReplacesTheFailure() {
        // given
        tester.startPage(LazyLoadPage.class);
        fireTimers();
        tester.clickLink("recoverable:content:error:retry");

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Recovered report").doesNotContain("Report unavailable");
    }

    @Test
    void givenTheQueuedReportMarkedReady_whenTheTimerFires_thenEveryReportLoadsAndTheTimerStops() {
        // given
        tester.startPage(LazyLoadPage.class);
        tester.clickLink("ready");

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Seats 12; projected total 1506.00.", "Report unavailable", "Queued report 1");
        assertThat(count(TIMER)).isZero();
    }

    @Test
    void givenEveryReportLoaded_whenTheQueuedPanelIsReplaced_thenItIsPendingAgainAndTheTimerRestarts() {
        // given
        tester.startPage(LazyLoadPage.class);
        tester.clickLink("ready");
        fireTimers();

        // when
        tester.clickLink("replace");

        // then
        assertThat(html()).containsPattern("<div id=\"queued[0-9a-f]+\" aria-busy=\"true\" class=\"sw-lazy-load\">")
                .contains("Replaced queued panel with generation 2.");
        assertThat(count(TIMER)).isEqualTo(1);
    }

    @Test
    void givenAReplacedQueuedPanelMarkedReady_whenTheTimerFires_thenItLoadsTheNextGeneration() {
        // given
        tester.startPage(LazyLoadPage.class);
        tester.clickLink("ready");
        fireTimers();
        tester.clickLink("replace");
        tester.clickLink("ready");

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Queued report 2");
        assertThat(count(TIMER)).isZero();
    }

    @Test
    void givenARestoredPendingPage_whenTheTimerFires_thenTheReportsLoad() {
        // given
        tester.startPage(LazyLoadPage.class);
        tester.startPage(serialized(lastPage()));

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Seats 12; projected total 1506.00.", "Report unavailable");
    }

    @Test
    void givenAPageRestoredAfterItsReportsLoadedAndTheQueuedReportMarkedReady_whenTheTimerFires_thenTheQueuedReportLoads() {
        // given
        tester.startPage(LazyLoadPage.class);
        fireTimers();
        tester.startPage(serialized(lastPage()));
        tester.clickLink("ready");

        // when
        fireTimers();

        // then
        assertThat(html()).contains("Queued report 1");
    }

    @Test
    void givenNoScript_whenAReportsLoadLinkIsFollowed_thenTheReportLoads() {
        // given
        tester.startPage(LazyLoadPage.class);

        // when
        tester.clickLink("revenue:content:load");

        // then
        assertThat(html()).contains("Seats 12; projected total 1506.00.");
    }

    @Test
    void whenThePageSourcesAreListed_thenTheyIncludeTheReportAndRetryMarkup() {
        // when
        var files = ExampleSources.files(LazyLoadPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains("LazyLoadPage.java", "LazyLoadPage.html",
                "LazyLoadPage$ReportContent.html", "LazyLoadPage$RetryContent.html");
    }
}

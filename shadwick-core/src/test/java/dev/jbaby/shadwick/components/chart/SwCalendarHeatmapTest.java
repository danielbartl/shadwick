package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** One cell per day in weeks and weekdays, the period, missing days, the shared scale and its labels. */
class SwCalendarHeatmapTest {
    private WicketTester tester;

    record Day(LocalDate date, Number value) implements Serializable {
    }

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwCalendarHeatmap<Day> chart) {
        tester.startComponentInPage(chart);
    }

    private static SwCalendarHeatmap<Day> chart(List<Day> days) {
        return new SwCalendarHeatmap<>("chart", Model.ofList(days), Day::date, Day::value).setTitle("Activity").setValueHeader("Visits");
    }

    /** Wednesday March 4 and Tuesday March 10, 2026. */
    private static SwCalendarHeatmap<Day> twoWeeks() {
        return chart(List.of(day("2026-03-04", 3), day("2026-03-10", 5)));
    }

    /** Monday March 2 and Wednesday March 4, 2026, with nothing for the Tuesday between. */
    private static List<Day> tuesdayMissing() {
        return List.of(day("2026-03-02", 4), day("2026-03-04", 8));
    }

    private static Day day(String date, Number value) {
        return new Day(LocalDate.parse(date), value);
    }

    private List<TagTester> cells() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-heatmap-cell", false);
    }

    /** The cells of days in the period, without the padding of the first and last week. */
    private List<TagTester> days() {
        return cells().stream().filter(cell -> cell.getAttribute("data-outside") == null).toList();
    }

    /** The cell of a day, found by its full date. */
    private TagTester cell(String label) {
        return days().stream().filter(d -> label.equals(d.getAttribute("data-tooltip-label"))).findFirst().orElseThrow();
    }

    private List<String> monthLabels() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-calendar-heatmap-month", false).stream().map(TagTester::getValue).toList();
    }

    static Stream<Arguments> invalidCharts() {
        return Stream.of(
                Arguments.of(Named.<Supplier<SwCalendarHeatmap<Day>>>of("two entries for one day",
                        () -> chart(List.of(day("2026-03-04", 1), day("2026-03-04", 2)))), "aggregate per day first"),
                Arguments.of(Named.<Supplier<SwCalendarHeatmap<Day>>>of("an entry outside the period",
                        () -> chart(List.of(day("2026-05-01", 1))).setPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31))),
                        "within its period"),
                Arguments.of(Named.<Supplier<SwCalendarHeatmap<Day>>>of("a period ending before it starts",
                        () -> chart(List.of()).setPeriod(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 1))), "increasing"),
                Arguments.of(Named.<Supplier<SwCalendarHeatmap<Day>>>of("a period over three years",
                        () -> chart(List.of()).setPeriod(LocalDate.of(2023, 1, 1), LocalDate.of(2026, 1, 1))), "at most three years"),
                Arguments.of(Named.<Supplier<SwCalendarHeatmap<Day>>>of("a value outside the range",
                        () -> chart(List.of(day("2026-03-04", 50))).setRange(0, 10)), "within the configured range"));
    }

    @Test
    void givenAnEnglishUsSession_whenTheHeatmapRenders_thenWeeksAreColumnsAndWeekdaysRowsStartingOnSunday() {
        // given
        SwCalendarHeatmap<Day> chart = twoWeeks();

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-rows=\"7\"", "data-columns=\"2\"", "<span aria-hidden=\"true\">Sun</span>");
        assertThat(cells()).hasSize(14);
        assertThat(days()).hasSize(7);
        assertThat(cell("Wednesday, March 4, 2026").getAttribute("data-row")).isEqualTo("3");
        assertThat(cell("Wednesday, March 4, 2026").getAttribute("data-column")).isEqualTo("0");
    }

    @Test
    void givenAGermanSession_whenTheHeatmapRenders_thenWeeksStartOnMonday() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(twoWeeks());

        // then
        assertThat(html()).contains("<span aria-hidden=\"true\">Mo</span>", "data-columns=\"2\"");
        assertThat(cell("Mittwoch, 4. März 2026").getAttribute("data-row")).isEqualTo("2");
    }

    @Test
    void givenAGermanSessionAndWeeksStartingOnWednesday_whenTheHeatmapRenders_thenTheFirstDayWinsOverTheLocale() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2026-03-04", 3))).setFirstDayOfWeek(DayOfWeek.WEDNESDAY);

        // when
        render(chart);

        // then
        assertThat(cell("Mittwoch, 4. März 2026").getAttribute("data-row")).isEqualTo("0");
    }

    @Test
    void givenADayWithoutAnEntry_whenTheHeatmapRenders_thenItIsNotMeasuredWithAKeyForIt() {
        // given
        SwCalendarHeatmap<Day> chart = chart(tuesdayMissing());

        // when
        render(chart);

        // then
        assertThat(cell("Tuesday, March 3, 2026").getAttribute("data-tooltip-value")).isEqualTo("Not measured");
        assertThat(cell("Tuesday, March 3, 2026").getAttribute("title")).isEqualTo("Tuesday, March 3, 2026; Visits: Not measured");
        assertThat(html()).contains("× Not measured", "sw-heatmap-missing");
    }

    @Test
    void givenZeroForMissingDays_whenTheHeatmapRenders_thenADayWithoutAnEntryIsMeasuredInTheLowestBand() {
        // given
        SwCalendarHeatmap<Day> chart = chart(tuesdayMissing()).setMissingValue(0);

        // when
        render(chart);

        // then
        assertThat(cell("Tuesday, March 3, 2026").getAttribute("data-tooltip-value")).isNull();
        assertThat(cell("Tuesday, March 3, 2026").getAttribute("title")).isEqualTo("Tuesday, March 3, 2026; Visits: 0");
        assertThat(html()).doesNotContain("× Not measured").contains("sw-heatmap-level-0");
    }

    @Test
    void givenZeroForMissingDaysAndAnEntryWithoutValue_whenTheHeatmapRenders_thenThatDayIsNotMeasured() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2026-03-02", null), day("2026-03-04", 8))).setMissingValue(0);

        // when
        render(chart);

        // then
        assertThat(html()).contains("× Not measured");
    }

    @Test
    void givenMarchAsThePeriod_whenTheHeatmapRenders_thenItShowsEveryDayInWholeWeeks() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2026-03-04", 3))).setPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

        // when
        render(chart);

        // then
        assertThat(days()).hasSize(31);
        assertThat(html()).contains("data-columns=\"5\"");
    }

    @Test
    void givenAPeriodOverAYearBoundaryAndALeapDay_whenTheHeatmapRenders_thenItShowsEveryDay() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2028-02-29", 1))).setPeriod(LocalDate.of(2027, 12, 30), LocalDate.of(2028, 3, 1));

        // when
        render(chart);

        // then
        assertThat(days()).hasSize(63);
        assertThat(html()).contains("Tuesday, February 29, 2028");
    }

    @Test
    void givenFourMonthsInOneYear_whenTheHeatmapRenders_thenEachMonthIsLabelledOnTheWeekItStarts() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of()).setPeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 4, 30));

        // when
        render(chart);

        // then
        assertThat(monthLabels()).containsExactly("Jan", "Feb", "Mar", "Apr");
    }

    @Test
    void givenAPeriodOverTwoYearsStartingLateInAMonth_whenTheHeatmapRenders_thenThatMonthIsLeftOutAndTheYearsAreNamed() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of()).setPeriod(LocalDate.of(2025, 11, 25), LocalDate.of(2026, 2, 10));

        // when
        render(chart);

        // then
        assertThat(monthLabels()).containsExactly("Dec 2025", "Jan 2026", "Feb");
        assertThat(html()).contains("<span class=\"sw-chart-sr-only\">Week of Nov 23, 2025</span>");
    }

    @ParameterizedTest
    @MethodSource("invalidCharts")
    void givenInvalidDataOrSettings_whenTheHeatmapRenders_thenItFailsSayingWhy(Supplier<SwCalendarHeatmap<Day>> chart, String message) {
        // given
        SwCalendarHeatmap<Day> invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> render(invalid)).hasStackTraceContaining(message);
    }

    @Test
    void givenAHeatmap_whenANanMissingValueOrASixthColourIsSet_thenItIsRefused() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setMissingValue(Double.NaN));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setColor(6));
    }

    @Test
    void givenNoDays_whenTheHeatmapRenders_thenItSaysThereIsNoDataWithoutATable() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display.").doesNotContain("<table");
    }

    @Test
    void givenOnlyADayWithoutValue_whenTheHeatmapRenders_thenItSaysThereIsNothingToPlotAndKeepsTheTable() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2026-03-04", null)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No measurements to plot.", "<table");
    }

    @Test
    void givenATitleWithMarkupAndEuros_whenTheHeatmapRenders_thenTheTitleIsEscapedAndValuesAreAmounts() {
        // given
        SwCalendarHeatmap<Day> chart = chart(List.of(day("2026-03-04", new BigDecimal("1234.5"))))
                .setTitle("<b>Sales</b>").setCurrency(Currency.getInstance("EUR"));

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;b&gt;Sales&lt;/b&gt;", "€1,234.50").doesNotContain("<b>Sales</b>");
    }

    @Test
    void givenADateExtractor_whenTheHeatmapRenders_thenItIsCalledOncePerDay() {
        // given
        int[] reads = {0};
        var chart = new SwCalendarHeatmap<>("chart", Model.ofList(List.of(day("2026-03-04", 3))), d -> {
            reads[0]++;
            return d.date();
        }, Day::value);

        // when
        render(chart);

        // then
        assertThat(reads[0]).isEqualTo(1);
    }

    @Test
    void givenARenderedHeatmap_whenItIsSerialized_thenItCanBeRestored() {
        // given
        var chart = chart(List.of(day("2026-03-04", 3)));
        render(chart);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();

        // when
        Object restored = serializer.deserialize(serializer.serialize(chart));

        // then
        assertThat(restored).isNotNull();
    }
}

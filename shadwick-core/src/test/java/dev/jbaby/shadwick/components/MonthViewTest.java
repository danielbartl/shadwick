package dev.jbaby.shadwick.components;

import static org.assertj.core.api.Assertions.*;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MonthViewTest {
    private WicketTester tester;

    @BeforeEach
    void setup() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private static SwMonthView month(int year, int month) {
        return new SwMonthView("view", Model.of(YearMonth.of(year, month)));
    }

    private String firstWeekday() {
        return tester.getTagByWicketId("weekdays").getAttribute("aria-label");
    }

    @Test
    void givenAMonthAndToday_whenTheViewRenders_thenItHasACaptionFiveWeeksAndTodayMarked() {
        // given
        SwMonthView view = month(2026, 10).setToday(LocalDate.of(2026, 10, 23));

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(tester.getTagByWicketId("caption").getValue()).isEqualTo("October 2026");
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-month-view-day", false)).hasSize(35);
        assertThat(html()).contains("aria-label=\"Sunday\"", "Friday, October 23, 2026", "aria-current=\"date\"")
                .doesNotContain("role=\"grid\"", "style=");
    }

    @Test
    void givenABritishCalendarWithWeekNumbers_whenTheViewRenders_thenWeeksStartOnMondayAndAreNumbered() {
        // given
        SwMonthView view = month(2026, 1).setCalendarLocale(Locale.UK).setShowWeekNumber(true);

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(firstWeekday()).isEqualTo("Monday");
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-month-view-week-number", false))
                .extracting(TagTester::getValue).containsExactly("1", "2", "3", "4", "5");
    }

    @Test
    void givenABritishCalendarWithWeeksStartingOnSunday_whenTheViewRenders_thenTheFirstWeekdayIsSunday() {
        // given
        SwMonthView view = month(2026, 1).setCalendarLocale(Locale.UK).setWeekStartsOn(DayOfWeek.SUNDAY);

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(firstWeekday()).isEqualTo("Sunday");
    }

    @Test
    void givenALeapFebruaryWithoutOutsideDays_whenTheViewRenders_thenOnlyItsOwn29DaysHaveContent() {
        // given
        var renderedDays = new AtomicInteger();
        SwMonthView view = month(2024, 2).setShowOutsideDays(false).setDayContent((id, day) -> {
            renderedDays.incrementAndGet();
            return new Label(id, "Day " + day.number());
        });

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(renderedDays.get()).isEqualTo(29);
        assertThat(html()).contains("Day 29").doesNotContain("Day 30", "Day 31");
        assertThat(TagTester.createTagsByAttribute(html(), "data-hidden", "true", false))
                .isNotEmpty().allSatisfy(tag -> assertThat(tag.getValue()).isEmpty());
    }

    @Test
    void givenDayContentWithMarkupCharacters_whenTheViewRenders_thenItIsEscaped() {
        // given
        SwMonthView view = month(2026, 11).setDayContent(
                (id, day) -> new Label(id, day.date().equals(LocalDate.of(2026, 11, 10)) ? "<Booking>" : ""));

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(html()).contains("&lt;Booking&gt;").doesNotContain("<Booking>");
    }

    @Test
    void givenADayParameter_whenTheViewRenders_thenEachDayIsABookmarkableLinkWithItsIsoDate() {
        // given
        SwMonthView view = month(2026, 11).setDayParameter("day");

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(html()).contains("day=2026-11-10", "sw-month-view-day-link");
        assertThat(tester.getTagByWicketId("body").getName()).isEqualTo("a");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 9999})
    void givenTheFirstOrLastSupportedMonth_whenTheViewRenders_thenNoDayOrNavigationLinkLeavesTheSupportedYears(int year) {
        // given
        List<Integer> years = new ArrayList<>();
        SwMonthView view = month(year, year == 1 ? 1 : 12).setDayParameter("date").setDayContent((id, day) -> {
            years.add(day.date().getYear());
            return new Label(id, "");
        });

        // when
        tester.startComponentInPage(view);

        // then
        assertThat(years).isNotEmpty().allSatisfy(dayYear -> assertThat(dayYear).isBetween(1, 9999));
        assertThat(html()).doesNotContain("date=0000-", "date=%2B10000-");
        assertThat(tester.getTagByWicketId(year == 1 ? "previous" : "next").getAttribute("href")).isNull();
    }
}

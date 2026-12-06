package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.ValueFormat;
import dev.jbaby.shadwick.util.SerializableBiFunction;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwChartFormatTest {
    private WicketTester tester;

    record Sale(LocalDate day, BigDecimal revenue, String report) implements Serializable {
    }

    /** What the callbacks of a chart were called with and how often. */
    static class Calls implements Serializable {
        final AtomicInteger categories = new AtomicInteger();
        final AtomicInteger values = new AtomicInteger();
        final AtomicInteger labels = new AtomicInteger();
        final AtomicInteger formatted = new AtomicInteger();
        final List<Locale> locales = new ArrayList<>();
        final List<Class<?>> valueTypes = new ArrayList<>();
    }

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    public static class FormatPage extends WebPage implements IMarkupResourceStreamProvider {
        String unit = " USD";

        public FormatPage() {
            var chart = new SwChart<>("chart", Model.ofList(sales()), Sale::day)
                    .addSeries(ChartSeries.line("Revenue", Sale::revenue))
                    .setAxisCategoryFormat(SwChart.CategoryFormat.MONTH).setTooltipLabel(Sale::report)
                    .setTooltipValueFormat((value, locale) -> NumberFormat.getNumberInstance(locale).format(value) + unit);
            add(chart);
            add(new AjaxLink<Void>("refresh") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    unit = " EUR";
                    getSession().setLocale(Locale.GERMANY);
                    target.add(chart);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    /** January 1234.56789, February missing, March -2000.50 and April zero, each with a report name. */
    static List<Sale> sales() {
        return List.of(new Sale(LocalDate.of(2026, 1, 1), new BigDecimal("1234.56789"), "First report"),
                new Sale(LocalDate.of(2026, 2, 1), null, "Missing report"),
                new Sale(LocalDate.of(2026, 3, 1), new BigDecimal("-2000.50"), "Correction"),
                new Sale(LocalDate.of(2026, 4, 1), BigDecimal.ZERO, "No sales"));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTagsByAttribute(html(), "class", css, false);
    }

    private List<TagTester> cells(String name) {
        return TagTester.createTags(html(), tag -> tag.getName().equals(name), false);
    }

    private static SwChart<Sale> chart() {
        return new SwChart<>("chart", Model.ofList(sales()), Sale::day)
                .addSeries(ChartSeries.bar("Revenue", Sale::revenue).setValueLabels(ChartSeries.ValueLabels.ALL));
    }

    /** Exact values, dates in the table, short months and compact numbers on the axes, months and euros in tooltips. */
    private void renderWithOverrides(SwChart.Orientation orientation) {
        tester.startComponentInPage(chart().setOrientation(orientation).setValueFormat((value, locale) -> value.toString())
                .setCategoryFormat(SwChart.CategoryFormat.DATE).setAxisCategoryFormat(SwChart.CategoryFormat.MONTH_SHORT)
                .setAxisValueFormat(ValueFormat.COMPACT).setTooltipLabelFormat(SwChart.CategoryFormat.MONTH_YEAR)
                .setTooltipCurrency(Currency.getInstance("EUR")));
    }

    private static boolean vertical(SwChart.Orientation orientation) {
        return orientation == SwChart.Orientation.VERTICAL;
    }

    /** A chart whose extractors and formats record their calls. */
    private static SwChart<Sale> recording(Calls calls) {
        return new SwChart<>("chart", Model.ofList(sales()), row -> {
            calls.categories.incrementAndGet();
            return row.day;
        }).addSeries(ChartSeries.bar("Revenue", row -> {
            calls.values.incrementAndGet();
            return row.revenue;
        })).setTooltipLabel(row -> {
            calls.labels.incrementAndGet();
            return row.report;
        }).setTooltipLabelFormat((value, locale) -> {
            calls.locales.add(locale);
            return "<" + value + ">";
        }).setTooltipValueFormat((value, locale) -> {
            calls.formatted.incrementAndGet();
            calls.locales.add(locale);
            calls.valueTypes.add(value.getClass());
            return "<" + value + ">";
        }).setAxisCategoryFormat((value, locale) -> "<" + ((LocalDate) value).getMonthValue() + ">")
                .setAxisValueFormat((value, locale) -> "<tick>");
    }

    static Stream<Arguments> instantFormats() {
        return Stream.of(Arguments.of(SwChart.CategoryFormat.DAY, "Apr 2"), Arguments.of(SwChart.CategoryFormat.MONTH_SHORT, "Apr"),
                Arguments.of(SwChart.CategoryFormat.MONTH, "April"), Arguments.of(SwChart.CategoryFormat.MONTH_YEAR, "Apr 2026"),
                Arguments.of(SwChart.CategoryFormat.DATE, "Apr 2, 2026"), Arguments.of(SwChart.CategoryFormat.TIME, "8:00 AM"));
    }

    static Stream<Arguments> calendarFormats() {
        return Stream.of(Arguments.of(LocalDate.of(2026, 4, 1), SwChart.CategoryFormat.DAY, "Apr 1"),
                Arguments.of(LocalDateTime.of(2026, 4, 1, 23, 0), SwChart.CategoryFormat.TIME, "11:00 PM"),
                Arguments.of(YearMonth.of(2026, 4), SwChart.CategoryFormat.MONTH, "April"),
                Arguments.of(YearMonth.of(2026, 4), SwChart.CategoryFormat.TIME, "Apr 2026"),
                Arguments.of(LocalTime.of(10, 0), SwChart.CategoryFormat.TIME, "10:00 AM"),
                Arguments.of(OffsetDateTime.parse("2026-04-01T01:00:00+02:00"), SwChart.CategoryFormat.DAY, "Mar 31"),
                Arguments.of(ZonedDateTime.parse("2026-04-01T01:00:00+02:00[Europe/Berlin]"), SwChart.CategoryFormat.TIME, "4:00 PM"),
                Arguments.of("2026-04-01", SwChart.CategoryFormat.MONTH, "2026-04-01"),
                Arguments.of(42, SwChart.CategoryFormat.DATE, "42"));
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenACompactAxisFormat_whenTheChartRenders_thenTheValueAxisIsCompactWithoutTheTooltipCurrency(SwChart.Orientation orientation) {
        // given
        tester.getSession().setLocale(Locale.US);

        // when
        renderWithOverrides(orientation);

        // then
        assertThat(tags(vertical(orientation) ? "sw-chart-y-axis" : "sw-chart-value-axis").get(0).getValue())
                .contains("2K", "-3K").doesNotContain("€", "1234.56789");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenAShortMonthAxisFormat_whenTheChartRenders_thenTheCategoryAxisShowsMonthsWithoutYears(SwChart.Orientation orientation) {
        // given
        tester.getSession().setLocale(Locale.US);

        // when
        renderWithOverrides(orientation);

        // then
        assertThat(tags(vertical(orientation) ? "sw-chart-x-axis" : "sw-chart-category").get(0).getValue()).contains("Jan").doesNotContain("2026");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenAxisAndTooltipFormats_whenTheChartRenders_thenTheTableAndValueLabelsKeepTheOriginalPrecision(SwChart.Orientation orientation) {
        // given
        tester.getSession().setLocale(Locale.US);

        // when
        renderWithOverrides(orientation);

        // then
        assertThat(cells("td").get(0).getValue()).isEqualTo("1234.56789");
        assertThat(cells("td").get(1).getValue()).isEmpty();
        assertThat(html()).contains("data-tooltip-label=\"Jan 2026\">Jan 1, 2026</th>", ">1234.56789</text>").doesNotContain("NaN", "style=");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenATooltipCurrencyAndLabelFormat_whenTheChartRenders_thenTooltipsAndNativeTitlesUseThemAndMissingValuesHaveNone(SwChart.Orientation orientation) {
        // given
        tester.getSession().setLocale(Locale.US);

        // when
        renderWithOverrides(orientation);

        // then
        assertThat(cells("td")).extracting(cell -> cell.getAttribute("data-tooltip-value"))
                .containsExactly("€1,234.57", null, "-€2,000.50", "€0.00");
        assertThat(html()).contains("Jan 2026; Revenue: €1,234.57", "Feb 2026</title>");
    }

    @Test
    void givenAxisAndTooltipCurrenciesSetBeforeTheSharedOne_whenTheChartRenders_thenEachPartKeepsItsOwnCurrency() {
        // given
        var chart = chart().setAxisCurrency(Currency.getInstance("USD")).setTooltipCurrency(Currency.getInstance("JPY"))
                .setCurrency(Currency.getInstance("EUR"));

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).contains("$2,000.00");
        assertThat(cells("td").get(0).getValue()).isEqualTo("€1,234.57");
        assertThat(cells("td").get(0).getAttribute("data-tooltip-value")).isEqualTo("¥1,235");
    }

    @Test
    void givenCurrencyFormatsForAxisAndTooltipAndASharedCurrency_whenTheChartRenders_thenBothUseTheSharedCurrency() {
        // given
        var chart = chart().setAxisValueFormat(ValueFormat.CURRENCY).setTooltipValueFormat(ValueFormat.CURRENCY)
                .setCurrency(Currency.getInstance("EUR"));

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).contains("€2,000.00");
        assertThat(html()).doesNotContain("data-tooltip-value");
    }

    @Test
    void givenNamedAndCustomFormatsSetInTurn_whenTheChartRenders_thenTheLastOfEachWins() {
        // given
        var chart = chart().setAxisValueFormat((value, locale) -> "unused")
                .setAxisValueFormat(ValueFormat.COMPACT).setTooltipValueFormat(ValueFormat.PERCENT)
                .setTooltipValueFormat((value, locale) -> "exact " + value)
                .setAxisCategoryFormat((value, locale) -> "unused").setAxisCategoryFormat(SwChart.CategoryFormat.MONTH)
                .setTooltipLabelFormat(SwChart.CategoryFormat.MONTH).setTooltipLabelFormat((value, locale) -> "Report " + value);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("January", "Report 2026-01-01", "exact 1234.56789", "2K").doesNotContain("unused");
    }

    @Test
    void givenAnIntegerAxisAndPercentTooltips_whenTheChartRenders_thenTheTableKeepsItsNumber() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(.256)), value -> "Rate").addSeries(ChartSeries.bar("Share", value -> value))
                .setAxisValueFormat(ValueFormat.INTEGER).setTooltipValueFormat(ValueFormat.PERCENT);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(cells("td").get(0).getValue()).isEqualTo("0.26");
        assertThat(cells("td").get(0).getAttribute("data-tooltip-value")).isEqualTo("25.6%");
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).doesNotContain("%", "0.3");
    }

    @Test
    void givenRecordingExtractorsAndFormats_whenTheChartRenders_thenExtractorsAreCalledOncePerRowAndValueFormatsOncePerValue() {
        // given
        Calls calls = new Calls();

        // when
        tester.startComponentInPage(recording(calls));

        // then
        assertThat(calls.categories.get()).isEqualTo(4);
        assertThat(calls.values.get()).isEqualTo(4);
        assertThat(calls.labels.get()).isEqualTo(4);
        assertThat(calls.formatted.get()).isEqualTo(3);
    }

    @Test
    void givenAGermanSession_whenTheChartRenders_thenFormatsGetTheSessionLocaleAndTheOriginalValues() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        Calls calls = new Calls();

        // when
        tester.startComponentInPage(recording(calls));

        // then
        assertThat(calls.locales).isNotEmpty().containsOnly(Locale.GERMANY);
        assertThat(calls.valueTypes).isNotEmpty().containsOnly(BigDecimal.class);
    }

    @Test
    void givenFormatsReturningMarkup_whenTheChartRendersInGerman_thenTheirTextIsEscapedAndTheTableIsGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startComponentInPage(recording(new Calls()));

        // then
        assertThat(html()).contains("&lt;First report&gt;", "&lt;1234.56789&gt;", "&lt;tick&gt;", "&lt;1&gt;", "1.234,57")
                .doesNotContain("<First", "<tick>", "<1234");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenLabelsAndFormatsWithAnAttack_whenTheChartRenders_thenItIsEscapedInAttributesAndNativeTitles(SwChart.Orientation orientation) {
        // given
        String attack = "\"><img src=x onerror=alert(1)>&'";
        var chart = chart().setOrientation(orientation).setTooltipLabel(row -> attack)
                .setTooltipValueFormat((value, locale) -> attack).setAxisValueFormat((value, locale) -> attack)
                .setAxisCategoryFormat((value, locale) -> attack);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).doesNotContain("<img", "\" onerror=").contains("&lt;img", "&quot;");
        assertThat(cells("td").get(0).getAttribute("data-tooltip-value")).isEqualTo(attack);
    }

    @Test
    void givenTooltipFormatsReturningNothing_whenTheChartRenders_thenTooltipsAreBlankInsteadOfFallingBackToTheCells() {
        // given
        var chart = chart().setTooltipLabelFormat((value, locale) -> null).setTooltipValueFormat((value, locale) -> null);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(cells("td").get(0).getValue()).isEqualTo("1,234.57");
        assertThat(cells("td").get(0).getAttribute("data-tooltip-value")).isEmpty();
        assertThat(html()).contains("data-tooltip-label=\"\"").doesNotContain("Revenue: ");
    }

    @Test
    void givenEveryOverrideCleared_whenTheChartRenders_thenAllPartsUseTheSharedFormatOnceEachWithoutExtraTooltipData() {
        // given
        AtomicInteger reads = new AtomicInteger();
        var chart = chart().setAxisCategoryFormat(SwChart.CategoryFormat.MONTH)
                .setAxisCategoryFormat((SerializableBiFunction<Object, Locale, String>) null)
                .setTooltipLabelFormat(SwChart.CategoryFormat.MONTH).setTooltipLabelFormat((SerializableBiFunction<Object, Locale, String>) null)
                .setAxisValueFormat(ValueFormat.INTEGER).setAxisValueFormat((SerializableBiFunction<Number, Locale, String>) null)
                .setTooltipCurrency(Currency.getInstance("JPY")).setTooltipValueFormat((SerializableBiFunction<Number, Locale, String>) null)
                .setTooltipLabel(Sale::report).setTooltipLabel(null).setValueFormat((value, locale) -> {
                    reads.incrementAndGet();
                    return "value " + value;
                });

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(reads.get()).as("three real values and six axis ticks").isEqualTo(9);
        assertThat(html()).doesNotContain("data-tooltip-value=", "data-tooltip-label=", "First report").contains("value 1234.56789");
    }

    @ParameterizedTest
    @MethodSource("instantFormats")
    void givenAnInstantAndTheTokyoZone_whenANamedAxisAndTooltipFormatRenders_thenItShowsTheTokyoDateOrTime(SwChart.CategoryFormat format, String expected) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(Instant.parse("2026-04-01T23:00:00Z"))), value -> value)
                .addSeries(ChartSeries.bar("Count", value -> 1)).setTimeZone(ZoneId.of("Asia/Tokyo"))
                .setCategoryFormat((value, locale) -> "Original").setAxisCategoryFormat(format).setTooltipLabelFormat(format);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(tags("sw-chart-x-axis").get(0).getValue().replace(' ', ' ')).contains(expected);
        assertThat(html().replace(' ', ' ')).contains("Original</th>", expected + "; Count: 1");
    }

    @ParameterizedTest
    @MethodSource("calendarFormats")
    void givenACalendarValueOrAnotherKind_whenANamedFormatRendersInAnotherZone_thenItIsNeverShiftedOrParsed(Object value, SwChart.CategoryFormat format, String expected) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(value)), category -> category)
                .addSeries(ChartSeries.bar("Count", row -> 1)).setTimeZone(ZoneId.of("America/Los_Angeles")).setCategoryFormat(format);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html().replace(' ', ' ')).contains(expected + "</th>");
    }

    @ParameterizedTest
    @CsvSource({"hr, travanj", "pl, kwiecień"})
    void givenALanguageWithMonthCases_whenFullMonthsRender_thenTheyUseTheStandaloneForm(String language, String month) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));
        var chart = new SwChart<>("chart", Model.ofList(List.of(LocalDate.of(2026, 4, 1))), day -> day)
                .addSeries(ChartSeries.bar("Count", day -> 1)).setCategoryFormat(SwChart.CategoryFormat.MONTH);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains(month + "</th>", month + "; Count: 1");
        assertThat(tags("sw-chart-x-axis").get(0).getValue()).contains(month);
    }

    @Test
    void givenACurrencyAxisFormatWithoutACurrency_whenTheChartRenders_thenItFailsAskingForOne() {
        // given
        var chart = chart().setAxisValueFormat(ValueFormat.CURRENCY);

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(chart)).hasStackTraceContaining("Currency formatting requires");
    }

    @Test
    void givenACurrencyTooltipFormatWithoutACurrency_whenTheChartRenders_thenItFailsAskingForOne() {
        // given
        var chart = chart().setTooltipValueFormat(ValueFormat.CURRENCY);

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(chart)).hasStackTraceContaining("Currency formatting requires");
    }

    @Test
    void givenARestoredPage_whenItsFormatStateAndLocaleChangeOverAjax_thenTheChartUsesThem() {
        // given
        tester.startPage(FormatPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((FormatPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("März", "data-tooltip-value=\"1.234,568 EUR\"", "data-tooltip-label=\"First report\"");
    }
}

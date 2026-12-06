package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.SwButton;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwHeatmapChartTest {
    private WicketTester tester;

    record Row(String name, List<Number> values) implements Serializable {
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

    public static class HeatmapPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(row("A", 10, 20, 30), row("B", 40, 50, 60), row("C", 70, 80, 90)));
            IModel<Integer> lower = Model.of(0);
            IModel<Integer> upper = Model.of(100);
            IModel<String> heading = Model.of("Current");
            var chart = new SwHeatmapChart<>("chart", data, Row::name).setRange(lower, upper)
                    .addColumn(HeatmapColumn.of(heading, r -> r.values.get(0)))
                    .addColumn(HeatmapColumn.of("Second", r -> r.values.get(1)));
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(row("New team", 90, 100, 110), row("Other team", 80, 90, 100)));
                heading.setObject("Latest");
                upper.setObject(120);
                chart.addColumn(HeatmapColumn.of("New day", r -> r.values.get(2))).setColor(5).setShowValues(false);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    static Row row(String name, Number... values) {
        return new Row(name, Arrays.asList(values));
    }

    /** A heatmap of these rows with the first columns of Monday to Friday. */
    private static SwHeatmapChart<Row> chart(List<Row> rows, int width) {
        var chart = new SwHeatmapChart<>("chart", Model.ofList(rows), Row::name);
        String[] names = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
        for (int i = 0; i < width; i++) {
            int index = i;
            chart.addColumn(HeatmapColumn.of(names[i], row -> row.values.get(index)));
        }
        return chart;
    }

    private void render(SwHeatmapChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTags(html(), tag -> {
            CharSequence value = tag.getAttribute("class");
            return value != null && Arrays.asList(value.toString().split(" ")).contains(css);
        }, false);
    }

    /** The colour band of each cell, 0 to 4. */
    private List<String> levels() {
        return tags("sw-heatmap-fill").stream().limit(tags("sw-heatmap-cell").size())
                .map(tag -> tag.getAttribute("class").replace("sw-heatmap-fill sw-heatmap-level-", "")).toList();
    }

    private List<String> values() {
        return tags("sw-heatmap-value").stream().map(TagTester::getValue).toList();
    }

    /** One row Design of 0, 20, 40, 60 and 100 from Monday to Friday, on a scale from 0 to 100. */
    private static SwHeatmapChart<Row> week() {
        return chart(List.of(row("Design", 0, 20, 40, 60, 100)), 5).setRange(0, 100);
    }

    private static IModel<Number> countedBound(Number value, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public Number getObject() {
                return value;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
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

    private static Named<Supplier<SwHeatmapChart<Row>>> named(String name, Supplier<SwHeatmapChart<Row>> chart) {
        return Named.of(name, chart);
    }

    static Stream<Arguments> invalidCharts() {
        return Stream.of(
                Arguments.of(named("an empty range", () -> chart(List.of(row("A", 10)), 1).setRange(0, 0)), "defined and increasing"),
                Arguments.of(named("a decreasing range", () -> chart(List.of(row("A", 10)), 1).setRange(2, 1)), "defined and increasing"),
                Arguments.of(named("a range without a lower bound", () -> chart(List.of(row("A", 10)), 1)
                        .setRange(Model.<Number>of((Number) null), Model.of(100))), "defined and increasing"),
                Arguments.of(named("a NaN bound", () -> chart(List.of(row("A", 10)), 1).setRange(0, Double.NaN)), "must be finite"),
                Arguments.of(named("a value below the range", () -> chart(List.of(row("A", -1)), 1).setRange(0, 10)), "within the configured range"),
                Arguments.of(named("a value just above 1e100", () -> chart(List.of(row("A", new BigDecimal("1.000000000000000000001e100"))), 1)),
                        "magnitude at most 1e100"),
                Arguments.of(named("no columns", () -> chart(List.of(), 0)), "at least one column"),
                Arguments.of(named("a blank title", () -> chart(List.of(), 1).setTitle(" ")), "needs a title"),
                Arguments.of(named("a blank row header", () -> chart(List.of(), 1).setRowHeader(" ")), "row header"),
                Arguments.of(named("a blank value header", () -> chart(List.of(), 1).setValueHeader(" ")), "value header"),
                Arguments.of(named("a row with a blank label", () -> chart(List.of(row(" ", 10)), 1)), "row needs a label"),
                Arguments.of(named("a column with a blank label", () -> chart(List.of(), 1).addColumn(HeatmapColumn.of(" ", row -> 1))),
                        "column needs a label"));
    }

    @Test
    void givenARange_whenTheHeatmapRenders_thenEachValueIsInTheBandOfItsExactThreshold() {
        // given
        var chart = week();

        // when
        render(chart);

        // then
        assertThat(levels()).containsExactly("0", "1", "2", "3", "4");
    }

    @Test
    void givenARow_whenTheHeatmapRenders_thenEachValueHasACell() {
        // given
        var chart = week();

        // when
        render(chart);

        // then
        assertThat(tags("sw-heatmap-cell")).hasSize(5);
        assertThat(values()).containsExactly("0", "20", "40", "60", "100");
        assertThat(html()).contains("data-columns=\"5\"", "data-rows=\"1\"").doesNotContain("style=", "NaN", "Infinity");
    }

    @Test
    void givenARow_whenTheHeatmapRenders_thenTheTableHasRowAndColumnHeadersAndTheKeyAndTooltipsNameBoth() {
        // given
        var chart = week();

        // when
        render(chart);

        // then
        assertThat(html()).contains("<th scope=\"row\">Design</th>", "<th scope=\"col\">Monday</th>", "0 – 20", "80 – 100", "Design; Friday; Value: 100");
    }

    @Test
    void givenOnlyPositiveValues_whenTheHeatmapRenders_thenTheScaleStartsAtZero() {
        // given
        var chart = chart(List.of(row("Positive", 5, 10)), 2);

        // when
        render(chart);

        // then
        assertThat(html()).contains("0 – 2", "8 – 10");
    }

    @Test
    void givenOnlyNegativeValues_whenTheHeatmapRenders_thenTheScaleEndsAtZero() {
        // given
        var chart = chart(List.of(row("Negative", -10, -5)), 2);

        // when
        render(chart);

        // then
        assertThat(html()).contains("-10 – -8", "-2 – 0");
    }

    @Test
    void givenNegativeAndPositiveValues_whenTheHeatmapRenders_thenZeroIsInTheMiddleBand() {
        // given
        var chart = chart(List.of(row("Mixed", -2, 0, 2)), 3);

        // when
        render(chart);

        // then
        assertThat(levels()).containsExactly("0", "2", "4");
    }

    @Test
    void givenAPositiveRangeAboveZero_whenTheHeatmapRenders_thenItIsUsedWithoutZero() {
        // given
        var chart = chart(List.of(row("Positive", 1, 1.5, 2)), 3).setRange(1, 2);

        // when
        render(chart);

        // then
        assertThat(levels()).containsExactly("0", "2", "4");
    }

    @Test
    void givenANegativeRangeBelowZero_whenTheHeatmapRenders_thenItIsUsedWithoutZero() {
        // given
        var chart = chart(List.of(row("Negative", -2, -1.5, -1)), 3).setRange(-2, -1);

        // when
        render(chart);

        // then
        assertThat(html()).contains("-2 – -1.8");
    }

    @Test
    void givenAMissingValueAndTwoRowsWithTheSameName_whenTheHeatmapRenders_thenEveryCellKeepsItsPlace() {
        // given
        var chart = chart(List.of(row("Same", 0, null), row("Same", 10, 20)), 2);

        // when
        render(chart);

        // then
        assertThat(tags("sw-heatmap-cell")).hasSize(4);
        assertThat(values()).containsExactly("0", "", "10", "20");
        assertThat(tags("sw-heatmap-cell").get(1).getAttribute("data-row")).isEqualTo("0");
        assertThat(tags("sw-heatmap-cell").get(1).getAttribute("data-column")).isEqualTo("1");
    }

    @Test
    void givenAMissingValue_whenTheHeatmapRenders_thenItsCellIsMarkedAndNamedNotMeasured() {
        // given
        var chart = chart(List.of(row("Same", 0, null), row("Same", 10, 20)), 2);

        // when
        render(chart);

        // then
        assertThat(tags("sw-heatmap-missing")).hasSize(1);
        assertThat(tags("sw-heatmap-cell").get(1).getAttribute("aria-label")).isEqualTo("Not measured");
        assertThat(html()).contains("Same; Tuesday; Value: Not measured", "data-tooltip-value=\"Not measured\"");
    }

    @Test
    void givenNoRows_whenTheHeatmapRenders_thenItSaysThereIsNoDataWithoutATable() {
        // given
        var chart = chart(List.of(), 1);

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display").doesNotContain("<table");
    }

    @Test
    void givenAModelWithoutRows_whenTheHeatmapRenders_thenItSaysThereIsNoData() {
        // given
        var chart = chart(null, 1);

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display");
    }

    @Test
    void givenOnlyMissingValues_whenTheHeatmapRenders_thenItSaysThereIsNothingToPlotAndKeepsTheTable() {
        // given
        var chart = chart(List.of(row("Unknown", (Number) null)), 1);

        // when
        render(chart);

        // then
        assertThat(html()).contains("No measurements to plot", "<table", "Unknown", "data-tooltip-value=\"Not measured\"");
    }

    @Test
    void givenOnlyZeros_whenTheHeatmapRenders_thenTheyAreMeasuredOnAScaleFromZeroToOne() {
        // given
        var chart = chart(List.of(row("Zero", 0)), 1);

        // when
        render(chart);

        // then
        assertThat(html()).contains("0 – 0.2", "0.8 – 1").doesNotContain("No measurements");
        assertThat(tags("sw-heatmap-missing")).isEmpty();
        assertThat(tags("sw-heatmap-cell")).hasSize(1);
    }

    @Test
    void givenDecimalsBelowTheDoubleRange_whenTheHeatmapRenders_thenTheirBandsAreExact() {
        // given
        var chart = chart(List.of(row("Tiny", new BigDecimal("1e-1000"), new BigDecimal("4e-1001"))), 2).setValueFormat((n, locale) -> n.toString());

        // when
        render(chart);

        // then
        assertThat(levels()).containsExactly("4", "2");
        assertThat(html()).contains("1E-1000", "4E-1001").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenADecimalJustBelowAThresholdPastDoublePrecision_whenTheHeatmapRenders_thenItIsInTheBandBelow() {
        // given
        var chart = chart(List.of(row("Precise", new BigDecimal("0.1999999999999999999999999999999999999999"), new BigDecimal("0.2"))), 2).setRange(0, 1);

        // when
        render(chart);

        // then
        assertThat(levels()).containsExactly("0", "1");
    }

    @Test
    void givenADecimalJustAboveTheRangePastDoublePrecision_whenTheHeatmapRenders_thenItFails() {
        // given
        var chart = chart(List.of(row("Above", new BigDecimal("1.00000000000000000001"))), 1).setRange(0, 1);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("within the configured range");
    }

    @Test
    void givenHiddenValuesLegendAndTooltip_whenTheHeatmapRenders_thenTheExactTableAndScrollFocusStay() {
        // given
        var chart = chart(List.of(row("A", 10, 20)), 2).setColor(5).setShowValues(false).setShowLegend(false).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-values=\"false\"", "sw-chart-series-5", "data-tooltip=\"false\"", "tabindex=\"0\"")
                .doesNotContain("sw-heatmap-legend", "Use arrow keys");
        assertThat(values()).containsExactly("10", "20");
        assertThat(tags("sw-heatmap-plot").get(0).getAttribute("aria-describedby")).doesNotContain("-scale");
    }

    @Test
    void givenMarkupInTextsAndAFormat_whenTheHeatmapRenders_thenTheFormatGetsTheOriginalNumberAndEverythingIsEscaped() {
        // given
        var chart = chart(List.of(row("<img src=x>", new BigDecimal("0.123456789123456789"))), 1)
                .setTitle("<Title>").setRowHeader("<Row>").setValueHeader("<Value>").setRange(0, 1)
                .setValueFormat((n, locale) -> "<" + n + ">");

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;img", "&lt;Title&gt;", "&lt;Row&gt;", "&lt;Value&gt;", "&lt;0.123456789123456789&gt;")
                .doesNotContain("<img", "<Title>");
    }

    @Test
    void givenAFormatReturningNothing_whenTheHeatmapRenders_thenTheValueIsBlankButStillMeasured() {
        // given
        var chart = chart(List.of(row("Known", 10)), 1).setValueFormat((n, locale) -> null);

        // when
        render(chart);

        // then
        assertThat(tags("sw-heatmap-missing")).isEmpty();
        assertThat(values()).containsExactly("");
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 1e101, -1e101})
    void givenANonFiniteOrExcessiveValue_whenTheHeatmapRenders_thenItFails(double value) {
        // given
        var chart = chart(List.of(row("Bad", value)), 1);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Heatmap values must be finite with magnitude at most 1e100");
    }

    @ParameterizedTest
    @MethodSource("invalidCharts")
    void givenAnInvalidRangeValueOrLabel_whenTheHeatmapRenders_thenItFailsRatherThanClamping(Supplier<SwHeatmapChart<Row>> chart, String message) {
        // given
        var invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> render(invalid)).hasStackTraceContaining(message);
    }

    @Test
    void givenAHeatmapWithAColumn_whenTheSameColumnIsAddedAgain_thenItIsRefused() {
        // given
        var column = HeatmapColumn.of("A", (Row r) -> r.values.get(0));
        var chart = chart(List.of(), 1).addColumn(column);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.addColumn(column));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void givenAHeatmap_whenAColourOutsideOneToFiveIsSet_thenItIsRefused(int color) {
        // given
        var chart = chart(List.of(), 1);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setColor(color));
    }

    @ParameterizedTest
    @CsvSource({"de,Zeile,Skala,Nicht gemessen", "fr,Ligne,Échelle,Non mesuré", "ja,行,目盛,未測定"})
    void givenALanguageAndEuros_whenTheHeatmapRenders_thenItsTextsAndAmountsAreInThatLanguage(String language, String rowLabel, String scale, String missing) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(chart(List.of(row("A", 20, null)), 2).setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(html()).contains("<th scope=\"col\">" + rowLabel + "</th>", missing, scale,
                Currency.getInstance("EUR").getSymbol(tester.getSession().getLocale()));
    }

    @Test
    void givenARange_whenOneBoundIsReplaced_thenOnlyTheReplacedModelIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        IModel<Number> first = countedBound(0, detaches);
        var chart = chart(List.of(row("A", 10)), 1).setRange(first, countedBound(100, detaches));

        // when
        chart.setRange(first, countedBound(200, detaches));

        // then
        assertThat(detaches.get()).isEqualTo(1);
    }

    @Test
    void givenARange_whenItsBoundsAreSwapped_thenNoModelIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        IModel<Number> first = countedBound(0, detaches);
        IModel<Number> second = countedBound(100, detaches);
        var chart = chart(List.of(row("A", 10)), 1).setRange(first, second);

        // when
        chart.setRange(second, first);

        // then
        assertThat(detaches.get()).isZero();
    }

    @Test
    void givenARange_whenAutomaticScalingIsRestored_thenBothBoundsAreDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        var chart = chart(List.of(row("A", 10)), 1).setRange(countedBound(0, detaches), countedBound(100, detaches));

        // when
        chart.setAutoScale();

        // then
        assertThat(detaches.get()).isEqualTo(2);
    }

    @Test
    void givenAutomaticScalingRestoredAfterARange_whenTheHeatmapRenders_thenItScalesToTheDataWithoutTheOldBounds() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        var chart = chart(List.of(row("A", 10)), 1).setRange(countedBound(0, detaches), countedBound(100, detaches)).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(html()).contains("8 – 10");
        assertThat(detaches.get()).isEqualTo(2);
    }

    @Test
    void givenModelsForDataTextsAndBounds_whenTheHeatmapRenders_thenEachIsReadOnceAndAllAreDetached() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger names = new AtomicInteger();
        AtomicInteger measures = new AtomicInteger();
        AtomicInteger labels = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<String> text = counting("Caption", labels, detaches);
        var chart = new SwHeatmapChart<>("chart", counting(List.of(row("A", 10, 20), row("B", 30, 40)), loads, detaches), row -> {
            names.incrementAndGet();
            return row.name;
        }).setTitle(text).setRowHeader(text).setValueHeader(text)
                .setRange(countedBound(0, detaches), countedBound(100, detaches))
                .addColumn(HeatmapColumn.of(text, row -> {
                    measures.incrementAndGet();
                    return row.values.get(0);
                }))
                .addColumn(HeatmapColumn.of(text, row -> {
                    measures.incrementAndGet();
                    return row.values.get(1);
                }));

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(names.get()).isEqualTo(2);
        assertThat(measures.get()).isEqualTo(4);
        assertThat(labels.get()).isEqualTo(5);
        assertThat(detaches.get()).isEqualTo(8);
    }

    @Test
    void givenARestoredPage_whenRowsColumnsTextsColourAndBoundsChangeOverAjax_thenTheHeatmapShowsThem() {
        // given
        tester.startPage(HeatmapPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "Latest", "New day", "sw-chart-series-5", "data-values=\"false\"", "96 – 120",
                "data-rows=\"2\"", "data-columns=\"3\"").doesNotContain("<redirect");
        assertThat(tags("sw-heatmap-cell")).hasSize(6);
    }
}

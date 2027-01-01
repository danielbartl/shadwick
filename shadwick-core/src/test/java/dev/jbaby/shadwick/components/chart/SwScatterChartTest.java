package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.ValueFormat;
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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwScatterChartTest {
    private WicketTester tester;

    record Row(String name, Number x, Number y) implements Serializable {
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

    public static class ScatterPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("Original", 1, 2)));
            IModel<String> label = Model.of("Team");
            var series = ScatterSeries.of(label, data, Row::name, Row::x, Row::y);
            var chart = new SwScatterChart("chart").addSeries(series);
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(new Row("New point", 7, 9)));
                label.setObject("Updated team");
                series.setShape(ScatterSeries.Shape.DIAMOND).setColor(3).setPointRadius(6);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    private static ScatterSeries<Row> series(String label, List<Row> data) {
        return ScatterSeries.of(label, Model.ofList(data), Row::name, Row::x, Row::y);
    }

    /** One series Team of these rows, titled Measurements. */
    private static SwScatterChart chart(List<Row> rows) {
        return new SwScatterChart("chart").setTitle("Measurements").addSeries(series("Team", rows));
    }

    /** Origin (0, 0), Near (1, 10) and Far (10, 20). */
    private static SwScatterChart threePoints() {
        return chart(List.of(new Row("Origin", 0, 0), new Row("Near", 1, 10), new Row("Far", 10, 20)));
    }

    /** A (0, 0), Missing Y (1e100, –), B (10, 10) and Missing X (–, -1e100). */
    private static SwScatterChart withMissingPairs() {
        return chart(List.of(new Row("A", 0, 0), new Row("Missing Y", 1e100, null), new Row("B", 10, 10), new Row("Missing X", null, -1e100)));
    }

    /** Design with two points on the same spot, radius 6; Engineering in colour 4 as squares with a point and a missing X. */
    private static SwScatterChart twoSeries() {
        var first = series("Design", List.of(new Row("Same A", 1, 2), new Row("Same B", 1, 2))).setPointRadius(6);
        var second = series("Engineering", List.of(new Row("Other", 3, 4), new Row("Missing", null, 5))).setColor(4).setShape(ScatterSeries.Shape.SQUARE);
        return new SwScatterChart("chart").addSeries(first).addSeries(second);
    }

    private void render(SwScatterChart chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTags(html(), tag -> Arrays.asList(Objects.toString(tag.getAttributes().get("class"), "").split(" ")).contains(css), false);
    }

    private List<TagTester> points() {
        return tags("sw-scatter-mark");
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

    private static Named<Supplier<SwScatterChart>> named(String name, Supplier<SwScatterChart> chart) {
        return Named.of(name, chart);
    }

    static Stream<Arguments> invalidCharts() {
        return Stream.of(
                Arguments.of(named("no series", () -> new SwScatterChart("chart")), "at least one series"),
                Arguments.of(named("a blank title", () -> chart(List.of()).setTitle(" ")), "needs a title"),
                Arguments.of(named("a blank X label", () -> chart(List.of()).setXLabel(" ")), "X label"),
                Arguments.of(named("a blank point header", () -> chart(List.of()).setPointHeader(" ")), "point header"),
                Arguments.of(named("a series with a blank label", () -> new SwScatterChart("chart").addSeries(series(" ", List.of()))), "series needs a label"),
                Arguments.of(named("a point without a name", () -> chart(List.of(new Row("", 1, 2)))), "point needs a name"));
    }

    @Test
    void givenThreePoints_whenTheScatterRenders_thenBothCoordinatesPlaceEachPoint() {
        // given
        var chart = threePoints();

        // when
        render(chart);

        // then
        assertThat(points()).extracting(point -> point.getAttribute("x")).containsExactly("0%", "10%", "100%");
        assertThat(points()).extracting(point -> point.getAttribute("y")).containsExactly("240", "120", "0");
    }

    @Test
    void givenThreePoints_whenTheScatterRenders_thenMarksAreNativePixelSizedWithLargerHitAreasAndNoLine() {
        // given
        var chart = threePoints();

        // when
        render(chart);

        // then
        assertThat(tags("sw-scatter-points").get(0).getAttribute("viewBox")).isNull();
        assertThat(points().get(0).getValue()).contains("r=\"4\"");
        assertThat(tags("sw-scatter-hit")).hasSize(3).allSatisfy(point -> assertThat(point.getAttribute("r")).isEqualTo("12"));
        assertThat(html()).doesNotContain("sw-chart-line", "style=", "NaN", "Infinity");
    }

    @Test
    void givenThreePoints_whenTheScatterRenders_thenTheTableAndTooltipsHaveBothCoordinates() {
        // given
        var chart = threePoints();

        // when
        render(chart);

        // then
        assertThat(html()).contains("<td>1</td><td>10</td>", "Near; Team; X: 1; Y: 10");
    }

    @Test
    void givenNegativeAndPositiveCoordinates_whenTheScatterRenders_thenZeroIsWhereTheAxesCross() {
        // given
        var chart = chart(List.of(new Row("Negative", -10, -20), new Row("Zero", 0, 0), new Row("Positive", 10, 20)));

        // when
        render(chart);

        // then
        assertThat(points().get(1).getAttribute("x")).isEqualTo("50%");
        assertThat(points().get(1).getAttribute("y")).isEqualTo("120");
        assertThat(tags("sw-scatter-y-axis").get(0).getValue()).contains("-20", "20");
    }

    @Test
    void givenPositiveCoordinates_whenTheScatterRenders_thenTheAxesStartAtTheData() {
        // given
        var chart = chart(List.of(new Row("First", 2, 2), new Row("Second", 8, 8)));

        // when
        render(chart);

        // then
        assertThat(points().get(0).getAttribute("x")).isEqualTo("0%");
    }

    @Test
    void givenPositiveCoordinatesAndZeroIncluded_whenTheScatterRenders_thenTheAxesStartAtZero() {
        // given
        var chart = chart(List.of(new Row("First", 2, 2), new Row("Second", 8, 8))).setIncludeZero(true);

        // when
        render(chart);

        // then
        assertThat(points().get(0).getAttribute("x")).isEqualTo("25%");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 5, -5, Double.MIN_VALUE, 1e100, -1e100})
    void givenASinglePoint_whenTheScatterRenders_thenItIsInsideFinitePaddedAxes(double value) {
        // given
        var chart = chart(List.of(new Row("Single", value, value)));

        // when
        render(chart);

        // then
        assertThat(points()).hasSize(1);
        assertThat(html()).doesNotContain("NaN", "Infinity");
        assertThat(Double.parseDouble(points().get(0).getAttribute("x").replace("%", ""))).isBetween(0.0, 100.0);
        assertThat(Double.parseDouble(points().get(0).getAttribute("y"))).isBetween(0.0, 240.0);
    }

    @Test
    void givenRowsMissingACoordinate_whenTheScatterRenders_thenOnlyCompletePairsArePlottedAndScaled() {
        // given
        var chart = withMissingPairs();

        // when
        render(chart);

        // then
        assertThat(points()).extracting(point -> point.getAttribute("data-index")).containsExactly("0", "2");
        assertThat(points()).extracting(point -> point.getAttribute("x")).containsExactly("0%", "100%");
        assertThat(tags("sw-scatter-plot").get(0).getAttribute("data-row-count")).isEqualTo("4");
        assertThat(tags("sw-scatter-plot").get(0).getAttribute("data-point-count")).isEqualTo("2");
    }

    @Test
    void givenRowsMissingACoordinate_whenTheScatterRenders_thenTheTableKeepsThemWithTheKnownCoordinate() {
        // given
        var chart = withMissingPairs();

        // when
        render(chart);

        // then
        assertThat(html()).contains("Missing Y</th><td>Team</td><td>", "Missing X</th><td>Team</td><td></td>");
    }

    @Test
    void givenTwoSeriesWithTwoPointsOnOneSpot_whenTheScatterRenders_thenBothPointsAreDrawnThereInTheirSeriesLook() {
        // given
        var chart = twoSeries();

        // when
        render(chart);

        // then
        assertThat(points()).hasSize(3);
        assertThat(points().get(0).getAttribute("x")).isEqualTo(points().get(1).getAttribute("x"));
        assertThat(points().get(0).getValue()).contains("r=\"6\"");
        assertThat(points().get(2).getAttribute("class")).contains("sw-chart-series-4");
        assertThat(points().get(2).getValue()).contains("<rect", "width=\"8\"");
    }

    @Test
    void givenTwoSeries_whenTheScatterRenders_thenTheTableListsEveryRowInSeriesOrder() {
        // given
        var chart = twoSeries();

        // when
        render(chart);

        // then
        assertThat(html()).contains("Same A", "Same B", "Engineering", "Missing");
        assertThat(html().indexOf("Same B</th>")).isLessThan(html().indexOf("Other</th>"));
    }

    @ParameterizedTest
    @EnumSource(ScatterSeries.Shape.class)
    void givenAShapeRadiusAndColour_whenTheScatterRenders_thenTheMarkHasThemAtNativePixelSize(ScatterSeries.Shape shape) {
        // given
        var chart = new SwScatterChart("chart").addSeries(series("A", List.of(new Row("A", 1, 2))).setShape(shape).setPointRadius(12).setColor(5));

        // when
        render(chart);

        // then
        assertThat(points().get(0).getAttribute("class")).contains("sw-chart-series-5");
        assertThat(points().get(0).getValue()).contains(switch (shape) {
            case CIRCLE -> "r=\"12\"";
            case SQUARE -> "width=\"24\"";
            case DIAMOND -> "M0,-12 L12,0 L0,12 L-12,0 Z";
        });
        assertThat(tags("sw-scatter-hit").get(0).getAttribute("r")).isEqualTo("15");
    }

    @Test
    void givenNoRows_whenTheScatterRenders_thenItSaysThereIsNoDataWithoutATableOrPlot() {
        // given
        var chart = chart(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display").doesNotContain("<table", "sw-scatter-plot");
    }

    @Test
    void givenNoCompletePair_whenTheScatterRenders_thenItSaysSoAndTheTableKeepsTheKnownCoordinates() {
        // given
        var chart = chart(List.of(new Row("Hours", 10, null), new Row("Revenue", null, 20)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No complete coordinate pairs", "Hours</th><td>Team</td><td>10</td><td></td>",
                "Revenue</th><td>Team</td><td></td><td>20</td>").doesNotContain("sw-scatter-plot");
    }

    @Test
    void givenAGermanSessionACustomXFormatAndAYCurrency_whenTheScatterRenders_thenEachAxisUsesItsOwnFormat() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        var chart = chart(List.of(new Row("A", new BigDecimal("0.123456789123456789"), new BigDecimal("1234.56"))))
                .setXValueFormat((value, locale) -> value.toString()).setYCurrency(Currency.getInstance("EUR")).setXLabel("Share").setYLabel("Revenue");

        // when
        render(chart);

        // then
        assertThat(html()).contains("0.123456789123456789", "1.234,56", "€", "<th scope=\"col\">Share</th>", "<th scope=\"col\">Revenue</th>");
    }

    @Test
    void givenAGermanSessionAndPercentXValues_whenTheScatterRenders_thenXIsAGermanPercentageAndYAGermanNumber() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(chart(List.of(new Row("A", .25, .5))).setXValueFormat(ValueFormat.PERCENT));

        // then
        assertThat(html().replace(' ', ' ')).contains("25 %", "0,5");
    }

    @Test
    void givenMarkupInTextsAndAFormat_whenTheScatterRenders_thenEverythingIsEscaped() {
        // given
        var chart = new SwScatterChart("chart").setTitle("<Title>").setXLabel("<X>").setYLabel("<Y>").setPointHeader("<Point>")
                .setYValueFormat((value, locale) -> "<value>").addSeries(series("<Series>", List.of(new Row("<img src=x>", 1, 2))));

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;Title&gt;", "&lt;Point&gt;", "&lt;Series&gt;", "&lt;img", "&lt;value&gt;").doesNotContain("<img", "<value>", "style=");
    }

    @ParameterizedTest
    @CsvSource({"de,Punkt,Datenreihe,Daten anzeigen", "fr,Point,Série,Voir les données", "ja,点,系列,データを表示"})
    void givenALanguage_whenTheScatterRenders_thenTheTableTextsAreInIt(String language, String point, String series, String data) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(chart(List.of(new Row("A", 1, 2))));

        // then
        assertThat(html()).contains(point, series, data);
    }

    @Test
    void givenHiddenGridAxesLegendAndTooltip_whenTheScatterRenders_thenThePointsAndTableStay() {
        // given
        var chart = chart(List.of(new Row("A", 1, 2))).setShowGrid(false).setShowXAxis(false).setShowYAxis(false).setShowLegend(false).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(points()).hasSize(1);
        assertThat(html()).contains("data-tooltip=\"false\"", "<table")
                .doesNotContain("sw-scatter-x-axis", "sw-scatter-y-axis", "sw-chart-grid", "sw-chart-legend-content", "Use arrow keys");
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 1e101})
    void givenAnInvalidCoordinateWithoutItsPartner_whenTheScatterRenders_thenItStillFails(double value) {
        // given
        var chart = chart(List.of(new Row("Bad", value, null)));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Scatter coordinates must be finite");
    }

    @ParameterizedTest
    @MethodSource("invalidCharts")
    void givenAMissingSeriesOrBlankText_whenTheScatterRenders_thenItFailsSayingWhatIsMissing(Supplier<SwScatterChart> chart, String message) {
        // given
        var invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> render(invalid)).hasStackTraceContaining(message);
    }

    @Test
    void givenAScatterWithASeries_whenTheSameSeriesIsAddedAgain_thenItIsRefused() {
        // given
        var series = series("A", List.of());
        var chart = new SwScatterChart("chart").addSeries(series);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.addSeries(series));
    }

    @Test
    void givenASeries_whenAnInvalidColourRadiusOrShapeIsSet_thenItIsRefused() {
        // given
        var series = series("A", List.of());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> series.setColor(6));
        assertThatIllegalArgumentException().isThrownBy(() -> series.setPointRadius(Double.NaN));
        assertThatIllegalArgumentException().isThrownBy(() -> series.setPointRadius(13));
        assertThatNullPointerException().isThrownBy(() -> series.setShape(null));
    }

    @Test
    void givenAScatter_whenTickCountsOutsideTwoToTwentyAreSet_thenTheyAreRefused() {
        // given
        var chart = new SwScatterChart("chart");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setXTickCount(1));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setYTickCount(21));
    }

    @Test
    void givenModelsForDataAndTexts_whenTheScatterRenders_thenEachExtractorIsCalledOncePerRowAndAllModelsDetach() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger names = new AtomicInteger();
        AtomicInteger xs = new AtomicInteger();
        AtomicInteger ys = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<String> label = counting("Caption", new AtomicInteger(), detaches);
        var data = counting(List.of(new Row("A", 1, 2), new Row("B", 3, 4)), loads, detaches);
        var chart = new SwScatterChart("chart").setTitle(label).setXLabel(label).setYLabel(label).setPointHeader(label)
                .addSeries(ScatterSeries.of(label, data, row -> {
                    names.incrementAndGet();
                    return row.name;
                }, row -> {
                    xs.incrementAndGet();
                    return row.x;
                }, row -> {
                    ys.incrementAndGet();
                    return row.y;
                }));

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(names.get()).isEqualTo(2);
        assertThat(xs.get()).isEqualTo(2);
        assertThat(ys.get()).isEqualTo(2);
        assertThat(detaches.get()).isEqualTo(6);
    }

    @Test
    void givenARestoredPage_whenTheDataLabelAndMarkerChangeOverAjax_thenTheScatterShowsThem() {
        // given
        tester.startPage(ScatterPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "Updated team", "New point", "sw-chart-series-3", "M0,-6").doesNotContain("<redirect");
        assertThat(points()).hasSize(1);
    }

    @Test
    void givenSmallCountsAsIntegers_whenTheScatterRenders_thenNoAxisLabelRepeats() {
        // given
        var series = ScatterSeries.of("Team", Model.ofList(List.of(new Row("A", 0, 0), new Row("B", 2, 1))), Row::name, Row::x, Row::y);
        var chart = new SwScatterChart("chart").addSeries(series)
                .setXValueFormat(ValueFormat.INTEGER).setYValueFormat(ValueFormat.INTEGER);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("<span>1</span><span>0</span></div>",
                "<span><span>0</span></span><span><span>1</span></span><span><span>2</span></span></div>");
        assertThat(html()).doesNotContain("<span>1</span><span>1</span>");
    }
}

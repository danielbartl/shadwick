package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.ValueFormat;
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

class SwRadarChartTest {
    private WicketTester tester;

    record Row(String name, Number value) implements Serializable {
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

    public static class RadarPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("A", 50), new Row("B", 60), new Row("C", 70), new Row("D", 80)));
            IModel<Number> maximum = Model.of(100);
            IModel<String> label = Model.of("Current");
            var part = RadarSeries.of(label, Row::value);
            var chart = new SwRadarChart<>("chart", data, Row::name).setMaximum(maximum).addSeries(part);
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(new Row("New dimension", 90), new Row("B", 100), new Row("C", 110)));
                maximum.setObject(120);
                label.setObject("Latest");
                part.setColor(3).setFillOpacity(.2);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    /** One series Current of these rows on a scale up to 100. */
    private static SwRadarChart<Row> chart(List<Row> rows) {
        return new SwRadarChart<>("chart", Model.ofList(rows), Row::name).setMaximum(100).addSeries(RadarSeries.of("Current", Row::value));
    }

    /** A 100, B 50, C 0 and D 25. */
    private static List<Row> rows() {
        return List.of(new Row("A", 100), new Row("B", 50), new Row("C", 0), new Row("D", 25));
    }

    /** A 42, B 70 and C 85. */
    private static List<Row> belowOneHundred() {
        return List.of(new Row("A", 42), new Row("B", 70), new Row("C", 85));
    }

    /** Values below the smallest double: 1e-1000, half and a quarter of it. */
    private static List<Row> tiny() {
        return List.of(new Row("A", new BigDecimal("1e-1000")), new Row("B", new BigDecimal("5e-1001")), new Row("C", new BigDecimal("2.5e-1001")));
    }

    private void render(SwRadarChart<Row> chart) {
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

    private TagTester group(int series) {
        return TagTester.createTagsByAttribute(html(), "data-series", Integer.toString(series), false).get(0);
    }

    private List<TagTester> inGroup(int series, String css) {
        return TagTester.createTagsByAttribute(group(series).getValue(), "class", css, false);
    }

    private String areaPoints() {
        return tags("sw-radar-area").get(0).getAttribute("points");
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

    private static Named<Supplier<SwRadarChart<Row>>> named(String name, Supplier<SwRadarChart<Row>> chart) {
        return Named.of(name, chart);
    }

    static Stream<Arguments> invalidCharts() {
        return Stream.of(
                Arguments.of(named("no series", () -> new SwRadarChart<Row>("chart", Model.ofList(List.of()), Row::name)), "at least one series"),
                Arguments.of(named("a blank title", () -> chart(rows()).setTitle(" ")), "needs a title"),
                Arguments.of(named("a blank dimension header", () -> chart(rows()).setCategoryHeader(" ")), "dimension header"),
                Arguments.of(named("a dimension with a blank label", () -> chart(List.of(new Row(" ", 20)))), "dimension needs a label"),
                Arguments.of(named("a series with a blank label", () -> new SwRadarChart<>("chart", Model.ofList(rows()), Row::name)
                        .addSeries(RadarSeries.of(" ", Row::value))), "series needs a label"),
                Arguments.of(named("a tiny negative decimal", () -> chart(List.of(new Row("A", new BigDecimal("-1e-1000"))))), "nonnegative"),
                Arguments.of(named("a decimal just above the maximum", () -> chart(List.of(new Row("A", new BigDecimal("1.000000000000000000001"))))
                        .setMaximum(1)), "must not exceed the configured maximum"),
                Arguments.of(named("a value above the maximum", () -> chart(belowOneHundred()).setMaximum(50)), "must not exceed the configured maximum"),
                Arguments.of(named("a zero maximum", () -> chart(rows()).setMaximum(0)), "maximum must be positive"),
                Arguments.of(named("a missing maximum", () -> chart(rows()).setMaximum(Model.<Number>of((Number) null))), "maximum must be positive"));
    }

    @Test
    void givenFourDimensions_whenTheRadarRenders_thenValuesAreRadiiInSpokeOrder() {
        // given
        var chart = chart(rows());

        // when
        render(chart);

        // then
        assertThat(tags("sw-radar-area")).hasSize(1);
        assertThat(areaPoints()).isEqualTo("160,40 220,160 160,160 130,160");
        assertThat(tags("sw-radar-name")).extracting(TagTester::getValue).containsExactly("A", "B", "C", "D");
    }

    @Test
    void givenFourDimensions_whenTheRadarRenders_thenItHasAGridRingSpokeAndHitAreaForEach() {
        // given
        var chart = chart(rows());

        // when
        render(chart);

        // then
        assertThat(tags("sw-radar-grid")).hasSize(4);
        assertThat(tags("sw-radar-spoke")).hasSize(4);
        assertThat(tags("sw-chart-hit")).hasSize(4);
        assertThat(tags("sw-radar-points").get(0).getAttribute("viewBox")).isNull();
    }

    @Test
    void givenFourDimensions_whenTheRadarRenders_thenTooltipsScaleAndTableDescribeIt() {
        // given
        var chart = chart(rows());

        // when
        render(chart);

        // then
        assertThat(html()).contains("A; Current: 100", "Scale: 0 – 100", "data-chart-index=\"0\"", "<td>50</td>").doesNotContain("style=", "NaN", "Infinity");
    }

    @Test
    void givenASeriesWithAMissingDimension_whenTheRadarRenders_thenItHasNoAreaAndOnlyEdgesBetweenMeasuredNeighbours() {
        // given
        var data = List.of(new Row("A", 80), new Row("B", 60), new Row("C", 70), new Row("D", null), new Row("E", 50), new Row("F", 40));

        // when
        render(chart(data).addSeries(RadarSeries.<Row>of("Target", row -> 90)));

        // then
        assertThat(inGroup(0, "sw-radar-area")).isEmpty();
        assertThat(inGroup(0, "sw-radar-line")).as("C–B–A–F–E, across the seam").hasSize(4);
        assertThat(inGroup(1, "sw-radar-area")).hasSize(1);
        assertThat(tags("sw-radar-dot")).hasSize(11);
    }

    @Test
    void givenAMissingDimension_whenTheRadarRenders_thenTheTooltipAndTableSayNotMeasured() {
        // given
        var data = List.of(new Row("A", 80), new Row("B", 60), new Row("C", 70), new Row("D", null), new Row("E", 50), new Row("F", 40));

        // when
        render(chart(data).addSeries(RadarSeries.<Row>of("Target", row -> 90)));

        // then
        assertThat(html()).contains("D; Current: Not measured; Target: 90", "<td data-tooltip-value=\"Not measured\"></td>");
    }

    @Test
    void givenAutomaticScaling_whenTheRadarRenders_thenTheScaleRunsFromZeroToARoundNumber() {
        // given
        var chart = chart(belowOneHundred()).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(areaPoints()).startsWith("160,109.6 ");
        assertThat(tags("sw-radar-scale").get(0).getValue()).isEqualTo("Scale: 0 – 100");
    }

    @Test
    void givenAMaximum_whenTheRadarRenders_thenTheScaleRunsFromZeroToItAndTheTableKeepsTheValues() {
        // given
        var chart = chart(belowOneHundred()).setMaximum(200);

        // when
        render(chart);

        // then
        assertThat(areaPoints()).startsWith("160,134.8 ");
        assertThat(html()).contains("<td>85</td>");
    }

    @Test
    void givenDecimalsBelowTheDoubleRangeAndAutomaticScaling_whenTheRadarRenders_thenTheyAreDrawnInProportion() {
        // given
        var chart = chart(tiny()).setAutoScale().setValueFormat((n, locale) -> n.toString());

        // when
        render(chart);

        // then
        assertThat(areaPoints()).startsWith("160,40 ");
        assertThat(html()).contains("1E-1000", "5E-1001").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenDecimalsBelowTheDoubleRangeAndAMaximumAsSmall_whenTheRadarRenders_thenTheyAreDrawnInProportionToIt() {
        // given
        var chart = chart(tiny()).setMaximum(new BigDecimal("2e-1000"));

        // when
        render(chart);

        // then
        assertThat(areaPoints()).startsWith("160,100 ");
    }

    @Test
    void givenOnlyZeros_whenTheRadarRenders_thenTheyAreMeasuredAtTheCentre() {
        // given
        var chart = chart(List.of(new Row("A", 0), new Row("B", 0), new Row("C", 0))).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(areaPoints()).isEqualTo("160,160 160,160 160,160");
        assertThat(tags("sw-radar-dot")).hasSize(3);
        assertThat(html()).contains("Scale: 0 – 1", "<td>0</td>").doesNotContain("No measurements", "NaN");
    }

    @Test
    void givenNoRows_whenTheRadarRenders_thenItSaysThereIsNoDataWithoutATableOrPlot() {
        // given
        var chart = chart(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display").doesNotContain("<table", "sw-radar-plot");
    }

    @Test
    void givenTwoDimensions_whenTheRadarRenders_thenItAsksForThreeAndKeepsTheTable() {
        // given
        var chart = chart(List.of(new Row("Only", 30), new Row("Second", 40)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("At least three dimensions", "<td>30</td>", "<td>40</td>").doesNotContain("sw-radar-plot");
    }

    @Test
    void givenOnlyMissingValues_whenTheRadarRenders_thenItSaysThereIsNothingToPlot() {
        // given
        var chart = chart(List.of(new Row("A", null), new Row("B", null), new Row("C", null)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No measurements to plot", "data-tooltip-value=\"Not measured\"").doesNotContain("sw-radar-plot");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenANegativeNonFiniteOrExcessiveValue_whenTheRadarRenders_thenItFails(double value) {
        // given
        var chart = chart(List.of(new Row("A", value), new Row("B", 20), new Row("C", 30)));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Radar values must be finite, nonnegative");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenANegativeNonFiniteOrExcessiveMaximum_whenTheRadarRenders_thenItFails(double value) {
        // given
        var chart = chart(rows()).setMaximum(value);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("finite, nonnegative");
    }

    @ParameterizedTest
    @MethodSource("invalidCharts")
    void givenAnInvalidSettingLabelOrValue_whenTheRadarRenders_thenItFailsRatherThanClamping(Supplier<SwRadarChart<Row>> chart, String message) {
        // given
        var invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> render(invalid)).hasStackTraceContaining(message);
    }

    @Test
    void givenAMaximumModel_whenAutomaticScalingIsRestored_thenTheModelIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        var chart = chart(rows()).setMaximum(counting((Number) 100, new AtomicInteger(), detaches));

        // when
        chart.setAutoScale();

        // then
        assertThat(detaches.get()).isEqualTo(1);
    }

    @Test
    void givenAutomaticScalingRestoredAfterAMaximumModel_whenTheRadarRenders_thenTheOldModelIsNotUsed() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var chart = chart(rows()).setMaximum(counting((Number) 100, reads, detaches)).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(reads.get()).isZero();
        assertThat(detaches.get()).isEqualTo(1);
    }

    @Test
    void givenSeriesAppearanceAndHiddenGridLegendAndTooltip_whenTheRadarRenders_thenItIsDrawnSoAndTheTableStays() {
        // given
        var series = RadarSeries.of("Current", Row::value).setDots(false).setColor(3).setDashed(true).setFillOpacity(.3).setStrokeWidth(4);
        var chart = new SwRadarChart<>("chart", Model.ofList(rows()), Row::name).addSeries(series)
                .setMaximum(100).setLevels(6).setShowGrid(false).setShowLegend(false).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(tags("sw-radar-grid")).isEmpty();
        assertThat(tags("sw-radar-spoke")).isEmpty();
        assertThat(tags("sw-radar-dot")).isEmpty();
        assertThat(tags("sw-radar-line").get(0).getAttribute("stroke-width")).isEqualTo("4");
        assertThat(group(0).getAttribute("class")).isEqualTo("sw-chart-series-3");
        assertThat(html()).contains("stroke-dasharray=\"5 5\"", "fill-opacity=\"0.3\"", "data-tooltip=\"false\"", "<table")
                .doesNotContain("sw-chart-legend-content", "Use Left and Right");
    }

    @Test
    void givenMarkupInTextsAndAFormat_whenTheRadarRenders_thenTheFormatGetsTheOriginalNumberAndEverythingIsEscaped() {
        // given
        var chart = chart(List.of(new Row("<img src=x>", new BigDecimal("0.123456789123456789")), new Row("B", .5), new Row("C", .75)))
                .setTitle("<Title>").setCategoryHeader("<Dimension>").setMaximum(1).setValueFormat((n, locale) -> "<" + n + ">");

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;img", "&lt;Title&gt;", "&lt;Dimension&gt;", "&lt;0.123456789123456789&gt;").doesNotContain("<img", "<Title>", "style=");
    }

    @ParameterizedTest
    @CsvSource({"de,Dimensionen,Skala,Nicht gemessen", "fr,Dimensions,Échelle,Non mesuré", "ja,項目,目盛,未測定"})
    void givenALanguageAndEuros_whenTheRadarRenders_thenItsTextsAndAmountsAreInThatLanguage(String language, String dimensions, String scale, String missing) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(chart(List.of(new Row("A", 20), new Row("B", null), new Row("C", 30))).setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(tags("sw-radar-dimensions").get(0).getAttribute("aria-label")).isEqualTo(dimensions);
        assertThat(tags("sw-radar-scale").get(0).getValue()).contains(scale, Currency.getInstance("EUR").getSymbol(tester.getSession().getLocale()));
        assertThat(html()).contains(missing);
    }

    @Test
    void givenARadarWithASeries_whenTheSameSeriesIsAddedAgain_thenItIsRefused() {
        // given
        var series = RadarSeries.of("A", Row::value);
        var chart = chart(rows()).addSeries(series);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.addSeries(series));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 11})
    void givenARadar_whenGridLevelsOutsideTwoToTenAreSet_thenTheyAreRefused(int levels) {
        // given
        var chart = chart(rows());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setLevels(levels));
    }

    @Test
    void givenASeries_whenAnInvalidColourOpacityOrStrokeWidthIsSet_thenItIsRefused() {
        // given
        var series = RadarSeries.of("A", Row::value);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> series.setColor(6));
        assertThatIllegalArgumentException().isThrownBy(() -> series.setFillOpacity(Double.NaN));
        assertThatIllegalArgumentException().isThrownBy(() -> series.setStrokeWidth(21));
    }

    @Test
    void givenModelsForDataTextsAndMaximum_whenTheRadarRenders_thenEachExtractorIsCalledOncePerRowAndAllModelsDetach() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger categories = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<String> text = counting("Caption", new AtomicInteger(), detaches);
        var chart = new SwRadarChart<>("chart", counting(rows(), loads, detaches), row -> {
            categories.incrementAndGet();
            return row.name;
        }).setTitle(text).setCategoryHeader(text).setMaximum(counting((Number) 100, new AtomicInteger(), detaches))
                .addSeries(RadarSeries.of(text, row -> {
                    reads.incrementAndGet();
                    return row.value;
                }));

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(categories.get()).isEqualTo(4);
        assertThat(reads.get()).isEqualTo(4);
        assertThat(detaches.get()).isEqualTo(5);
    }

    @Test
    void givenARestoredPage_whenDimensionsMaximumAndAppearanceChangeOverAjax_thenTheRadarShowsThem() {
        // given
        tester.startPage(RadarPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "Latest", "Scale: 0 – 120", "sw-chart-series-3", "New dimension").doesNotContain("<redirect");
        assertThat(tags("sw-chart-hit")).hasSize(3);
    }

    @Test
    void givenIntegersAndThreeLevels_whenTheRadarRenders_thenItsScaleEndsAtTheWholeNumberItNames() {
        // given
        // 7 would put the end of a scale with fractions at 7.5
        var chart = chart(List.of(new Row("A", 7), new Row("B", 5), new Row("C", 0))).setAutoScale()
                .setLevels(3).setValueFormat(ValueFormat.INTEGER);

        // when
        render(chart);

        // then
        assertThat(tags("sw-radar-scale").get(0).getValue()).isEqualTo("Scale: 0 – 10");
    }
}

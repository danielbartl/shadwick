package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.ValueFormat;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class SwChartAppearanceTest {
    private static final double[] SPLINE_POINTS = {2, 14, -3, 8, 4};

    private WicketTester tester;

    record Row(String name, Double value) implements Serializable {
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

    public static class AppearancePage extends WebPage implements IMarkupResourceStreamProvider {
        public AppearancePage() {
            var series = ChartSeries.bar("Value", Row::value).setColors("#123456", "#654321").setBarRadius(8);
            var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("First", 20.0))), Row::name).addSeries(series);
            add(chart);
            add(new AjaxLink<Void>("refresh") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    series.setColor("#abcdef").setBarRadius(8, 0, 0, 8);
                    target.add(chart);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** First 20, a missing value, Negative -10 and Zero 0. */
    private static List<Row> rows() {
        return List.of(new Row("First", 20.0), new Row("Missing", null), new Row("Negative", -10.0), new Row("Zero", 0.0));
    }

    private static SwChart<Row> chart(ChartSeries<Row> series) {
        return new SwChart<>("chart", Model.ofList(rows()), Row::name).addSeries(series);
    }

    private List<TagTester> byClass(String css) {
        return TagTester.createTagsByAttribute(html(), "class", css, false);
    }

    private static ChartSeries<Row> coloured(String light) {
        return ChartSeries.line("Value", Row::value).setColors(light, "#aabbcc");
    }

    static Stream<Arguments> steps() {
        return Stream.of(Arguments.of(ChartSeries.Curve.STEP_AFTER, " H750 V0"),
                Arguments.of(ChartSeries.Curve.STEP_BEFORE, " V0 H750"), Arguments.of(ChartSeries.Curve.STEP_MIDDLE, " H500 V0 H750"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"#abc", "#abcd", "#123456", "#12345678", "rebeccapurple", "oklch(0.55 0.2 260)",
            "hsl(120 50% 30% / 0.5)", "var(--brand)", "color(display-p3 0.4 0.5 0.3)"})
    void givenSafeColours_whenTheSeriesClassIsMade_thenItDependsOnlyOnTheColours(String value) {
        // given
        var series = coloured(value);

        // when
        String identity = ChartAppearance.className(series);

        // then
        assertThat(identity).matches("sw-chart-custom-[a-f0-9]{24}");
        assertThat(ChartAppearance.className(ChartSeries.line("Different label", Row::value).setColors(value, "#aabbcc"))).isEqualTo(identity);
    }

    @ParameterizedTest
    @ValueSource(strings = {"#abc", "#abcd", "#123456", "#12345678", "rebeccapurple", "oklch(0.55 0.2 260)",
            "hsl(120 50% 30% / 0.5)", "var(--brand)", "color(display-p3 0.4 0.5 0.3)"})
    void givenSafeColours_whenTheSeriesRuleIsMade_thenEachColourIsGuardedAndTheDarkOneScopedToItsClass(String value) {
        // given
        var series = coloured(value);

        // when
        String css = ChartAppearance.css(series);

        // then
        assertThat(css).contains("@supports(color:" + value + ")", "@supports(color:#aabbcc)", ".dark .sw-chart ." + ChartAppearance.className(series));
    }

    @ParameterizedTest
    @ValueSource(strings = {"#abc", "#abcd", "#123456", "#12345678", "rebeccapurple", "oklch(0.55 0.2 260)",
            "hsl(120 50% 30% / 0.5)", "var(--brand)", "color(display-p3 0.4 0.5 0.3)"})
    void givenSafeColours_whenTheChartRenders_thenTheSeriesHasItsPaletteAndCustomClassWithoutStyles(String value) {
        // given
        var series = coloured(value);

        // when
        tester.startComponentInPage(chart(series));

        // then
        assertThat(html()).contains("data-color=\"sw-chart-series-1 " + ChartAppearance.className(series) + "\"").doesNotContain("style=");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "#12", "#12345", "url(image.svg)", "red;display:none", "</style><script>alert(1)</script>",
            "var(--color,red)", "rgb(var(--r) 0 0)", "blue!important", "red/*comment*/"})
    void givenASeries_whenAnUnsafeOrUnsupportedColourIsSet_thenItIsRefusedBeforeReachingAStylesheet(String value) {
        // given
        var series = ChartSeries.line("A", Row::value);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> series.setColor(value));
    }

    @Test
    void givenTwoSeriesWithTheSameLightColour_whenTheirClassesAndRulesAreMade_thenTheyAreShared() {
        // given
        var first = ChartSeries.line("A", Row::value).setColor("#123456");
        var second = ChartSeries.line("B", Row::value).setColors("#123456", null);

        // when
        String firstClass = ChartAppearance.className(first);

        // then
        assertThat(firstClass).isEqualTo(ChartAppearance.className(second));
        assertThat(ChartAppearance.css(first)).isEqualTo(ChartAppearance.css(second));
    }

    @Test
    void givenACustomColour_whenAPaletteColourIsSet_thenTheSeriesRendersInThePaletteColourOnly() {
        // given
        var series = ChartSeries.line("A", Row::value).setColor("#123456");

        // when
        series.setColor(3);

        // then
        assertThat(ChartAppearance.className(series)).isEmpty();
        tester.startComponentInPage(chart(series));
        assertThat(html()).contains("data-color=\"sw-chart-series-3\"").doesNotContain("sw-chart-custom-");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenCornerRadiiForEachCorner_whenTheBarChartRenders_thenEachBarHasItsOwnNativePixelMask(SwChart.Orientation orientation) {
        // given
        var chart = chart(ChartSeries.bar("Value", Row::value).setBarRadius(12, 4, 0, 8)).setOrientation(orientation);

        // when
        tester.startComponentInPage(chart);

        // then
        var masks = TagTester.createTags(html(), tag -> tag.getName().equals("mask"), false);
        assertThat(masks).hasSize(4);
        assertThat(masks).extracting(tag -> tag.getAttribute("id")).doesNotHaveDuplicates();
        assertThat(byClass("sw-chart-corner")).hasSize(16);
        assertThat(html()).contains("sw-chart-native-bars", "rx=\"12\" ry=\"12\"", "rx=\"0\" ry=\"0\"").doesNotContain("style=", "NaN", "Infinity");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenCornerRadii_whenTheBarChartRenders_thenTheTableKeepsTheOriginalValues(SwChart.Orientation orientation) {
        // given
        var chart = chart(ChartSeries.bar("Value", Row::value).setBarRadius(12, 4, 0, 8)).setOrientation(orientation);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("<th scope=\"row\">Missing</th><td></td>", "<th scope=\"row\">Zero</th><td>0</td>",
                "<th scope=\"row\">Negative</th><td>-10</td>");
    }

    @Test
    void givenALineSeries_whenABarRadiusIsSet_thenItIsRefusedAsBarsOnly() {
        // given
        var series = ChartSeries.line("A", Row::value);

        // when / then
        assertThatThrownBy(() -> series.setBarRadius(2)).hasMessageContaining("bar series");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1001})
    void givenABarSeries_whenACornerRadiusOutsideZeroTo1000IsSet_thenItIsRefused(double radius) {
        // given
        var series = ChartSeries.bar("A", Row::value);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> series.setBarRadius(1, radius, 2, 3));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 21})
    void givenALineSeries_whenAStrokeWidthOutsideZeroTo20IsSet_thenItIsRefused(double width) {
        // given
        var series = ChartSeries.line("A", Row::value);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> series.setStrokeWidth(width));
    }

    @Test
    void givenAChart_whenInvalidTickSettingsAreSet_thenTheyAreRefused() {
        // given
        var chart = chart(ChartSeries.bar("A", Row::value));

        // when / then
        assertThatThrownBy(() -> chart.setValueTickCount(1)).hasMessageContaining("tick count");
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setValueTickCount(21));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setMaxCategoryTicks(0));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setMinCategoryTickGap(-1));
    }

    @Test
    void whenNaturalSplineControlsAreMade_thenTheSecondDerivativeIsZeroAtBothEnds() {
        // when
        double[][] c = SwChart.naturalControls(SPLINE_POINTS);

        // then
        int last = SPLINE_POINTS.length - 2;
        assertThat(6 * (SPLINE_POINTS[0] - 2 * c[0][0] + c[1][0])).isCloseTo(0, within(1e-10));
        assertThat(6 * (SPLINE_POINTS[last + 1] - 2 * c[1][last] + c[0][last])).isCloseTo(0, within(1e-10));
    }

    @Test
    void whenNaturalSplineControlsAreMade_thenTheFirstAndSecondDerivativesAreContinuousAtEverySample() {
        // when
        double[][] c = SwChart.naturalControls(SPLINE_POINTS);

        // then
        for (int i = 0; i < SPLINE_POINTS.length - 2; i++) {
            assertThat(3 * (SPLINE_POINTS[i + 1] - c[1][i])).isCloseTo(3 * (c[0][i + 1] - SPLINE_POINTS[i + 1]), within(1e-10));
            assertThat(6 * (SPLINE_POINTS[i + 1] - 2 * c[1][i] + c[0][i]))
                    .isCloseTo(6 * (SPLINE_POINTS[i + 1] - 2 * c[0][i + 1] + c[1][i + 1]), within(1e-10));
        }
    }

    @Test
    void whenNaturalSplineControlsAreMadeForTwoSamples_thenTheyAreAStraightLine() {
        // when
        double[][] c = SwChart.naturalControls(new double[]{0, 9});

        // then
        assertThat(c[0]).containsExactly(3);
        assertThat(c[1]).containsExactly(6);
    }

    @ParameterizedTest
    @MethodSource("steps")
    void givenAStepCurve_whenTheChartRenders_thenTheStepIsWhereItSaysWithoutExtraSamples(ChartSeries.Curve curve, String segment) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("First", 0.0), new Row("Last", 10.0))), Row::name)
                .addSeries(ChartSeries.line("Value", Row::value).setCurve(curve));

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("d=\"M250,240" + segment + "\"");
        assertThat(byClass("sw-chart-hit")).hasSize(2);
    }

    @Test
    void givenANaturalAreaWithAGapAndAStrokeWidth_whenTheChartRenders_thenEachRunIsClippedToThePlotAndKeepsTheGapAndWidth() {
        // given
        var chart = chart(ChartSeries.area("Value", Row::value).setCurve(ChartSeries.Curve.NATURAL).setStrokeWidth(3.5));

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("-natural-clip)", "stroke-width=\"3.5\"", "<td></td>").doesNotContain("NaN", "Infinity");
        assertThat(byClass("sw-chart-line")).hasSize(2);
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenLegendAndTooltipOptions_whenTheChartRenders_thenTheyChangeOnlyThePresentation(SwChart.Orientation orientation) {
        // given
        var chart = chart(ChartSeries.bar("Value", Row::value)).setOrientation(orientation)
                .setLegendPosition(SwChart.LegendPosition.TOP).setLegendAlignment(SwChart.LegendAlignment.END)
                .setTooltipIndicator(SwChart.Indicator.DASHED).setShowTooltipIndicator(false).setShowTooltipLabel(false).setShowTooltipCursor(false);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html().indexOf("class=\"sw-chart-legend-content\"")).isLessThan(html().indexOf("class=\"sw-chart-container\""));
        assertThat(html()).contains("data-align=\"end\"", "data-position=\"top\"", "data-tooltip-indicator=\"dashed\"",
                "data-tooltip-cursor=\"false\"", "data-tooltip-label-visible=\"false\"", "First; Value: 20", "<td>20</td>");
    }

    @Test
    void whenNumericTicksAreMade_thenTheyCoverTheDomainEvenForTheSmallestRange() {
        // when / then
        assertThat(SwChart.ticks(-40, 90, 3)).containsExactly(-100, 0, 100);
        assertThat(SwChart.ticks(0, Double.MIN_VALUE, 20)).containsExactly(0, Double.MIN_VALUE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "0 |  1 | 0,1", "0 | 2 | 0,1,2", "0 | 3 | 0,1,2,3", "0 | 10 | 0,5,10", "0 | 100 | 0,25,50,75,100",
            "-1 | 1 | -1,0,1", "0.2 | 0.8 | 0,1"})
    void whenTicksAreMadeForWholeNumbers_thenEachIsAWholeNumberOfItsOwn(double min, double max, String expected) {
        // when
        var ticks = SwChart.ticks(min, max, 5, true);

        // then
        assertThat(ticks).containsExactly(Arrays.stream(expected.split(",")).mapToDouble(Double::parseDouble).toArray());
    }

    @Test
    void givenSmallCountsAsIntegers_whenTheChartRenders_thenNoAxisLabelRepeats() {
        // given
        var counts = Model.ofList(List.of(new Row("Mon", 2.0), new Row("Tue", 1.0)));
        var shared = new SwChart<>("chart", counts, Row::name).addSeries(ChartSeries.bar("Value", Row::value))
                .setValueFormat(ValueFormat.INTEGER);
        var axisOnly = new SwChart<>("chart", counts, Row::name).addSeries(ChartSeries.bar("Value", Row::value))
                .setAxisValueFormat(ValueFormat.INTEGER);
        var horizontal = new SwChart<>("chart", counts, Row::name).addSeries(ChartSeries.bar("Value", Row::value))
                .setValueFormat(ValueFormat.INTEGER).setOrientation(SwChart.Orientation.HORIZONTAL);

        // when / then
        tester.startComponentInPage(shared);
        assertThat(html()).contains("<span>2</span><span>1</span><span>0</span></div>");
        tester.startComponentInPage(axisOnly);
        assertThat(html()).contains("<span>2</span><span>1</span><span>0</span></div>");
        tester.startComponentInPage(horizontal);
        assertThat(html()).contains("<span><span>0</span></span><span><span>1</span></span><span><span>2</span></span></div>");
    }

    @Test
    void givenIntegersWithAnotherFormatForTheAxis_whenTheChartRenders_thenTheAxisKeepsItsFractions() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("Mon", 2.0))), Row::name)
                .addSeries(ChartSeries.bar("Value", Row::value))
                .setValueFormat(ValueFormat.INTEGER).setAxisValueFormat(ValueFormat.NUMBER);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("<span>2</span><span>1.5</span><span>1</span><span>0.5</span><span>0</span></div>");
    }

    @Test
    void givenTwentyFiveDaysAndAtMostFourCategoryTicks_whenTheChartRenders_thenTheOthersAreHiddenNativelyAndKeptInTheTable() {
        // given
        var data = IntStream.range(0, 25).mapToObj(i -> new Row("Day " + i, (double) i)).toList();
        var chart = new SwChart<>("chart", Model.ofList(data), Row::name)
                .addSeries(ChartSeries.bar("Value", Row::value)).setValueTickCount(3).setMaxCategoryTicks(4).setMinCategoryTickGap(12);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).contains("data-max-ticks=\"4\"", "data-tick-gap=\"12\"", "Day 24</span>", "<th scope=\"row\">Day 24</th>");
        assertThat(TagTester.createTagsByAttribute(html(), "data-tick-index", "0", false)).hasSize(1);
        assertThat(TagTester.createTagsByAttribute(html(), "data-native-hidden", "true", false)).hasSize(21);
    }

    @Test
    void givenColoursCornersAndTickSettings_whenTheChartRenders_thenTheValueExtractorIsCalledOncePerRow() {
        // given
        AtomicInteger calls = new AtomicInteger();
        var series = ChartSeries.<Row>bar("Value", row -> {
            calls.incrementAndGet();
            return row.value;
        }).setColors("#123456", "#abcdef").setBarRadius(8);

        // when
        tester.startComponentInPage(chart(series).setValueTickCount(8).setMaxCategoryTicks(2));

        // then
        assertThat(calls.get()).isEqualTo(4);
    }

    @Test
    void givenARestoredPage_whenTheColourAndCornersChangeOverAjax_thenTheResponseRendersTheChartWithThem() {
        // given
        tester.startPage(AppearancePage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "sw-chart-native-bars", "#abcdef", "rx=\"0\" ry=\"0\"").doesNotContain("<redirect");
    }
}

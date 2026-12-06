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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class SwChartPercentTest {
    private WicketTester tester;

    record Row(String category, Number first, Number second) implements Serializable {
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

    public static class PercentPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("Original", 1, 3)));
            var chart = new SwChart<>("chart", data, Row::category).setStackMode(SwChart.StackMode.PERCENT)
                    .setCurrency(Currency.getInstance("EUR"))
                    .addSeries(ChartSeries.bar("First", Row::first).setStack("total"))
                    .addSeries(ChartSeries.bar("Second", Row::second).setStack("total"));
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(new Row("Updated", 40, 60)));
                chart.setStackMode(SwChart.StackMode.ABSOLUTE);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    private static SwChart<Row> chart(List<Row> data) {
        return new SwChart<>("chart", Model.ofList(data), Row::category).setStackMode(SwChart.StackMode.PERCENT);
    }

    private static SwChart<Row> chart(IModel<List<Row>> data) {
        return new SwChart<>("chart", data, Row::category).setStackMode(SwChart.StackMode.PERCENT);
    }

    /** First and Second as bars in the stack "total". */
    private static SwChart<Row> bars(List<Row> data) {
        return chart(data).addSeries(ChartSeries.bar("First", Row::first).setStack("total"))
                .addSeries(ChartSeries.bar("Second", Row::second).setStack("total"));
    }

    /** First and Second as linear areas in the stack "total". */
    private static SwChart<Row> areas(List<Row> data) {
        return chart(data).addSeries(ChartSeries.area("First", Row::first).setStack("total").setCurve(ChartSeries.Curve.LINEAR))
                .addSeries(ChartSeries.area("Second", Row::second).setStack("total").setCurve(ChartSeries.Curve.LINEAR));
    }

    /** Small 1 + 3 and Large 100 + 100 in euros, with value labels on First. */
    private static SwChart<Row> smallAndLarge(SwChart.Orientation orientation) {
        return chart(List.of(new Row("Small", 1, 3), new Row("Large", 100, 100)))
                .setOrientation(orientation).setCurrency(Currency.getInstance("EUR"))
                .addSeries(ChartSeries.bar("First", Row::first).setStack("total").setValueLabels(ChartSeries.ValueLabels.ALL))
                .addSeries(ChartSeries.bar("Second", Row::second).setStack("total"));
    }

    private static boolean vertical(SwChart.Orientation orientation) {
        return orientation == SwChart.Orientation.VERTICAL;
    }

    private void render(SwChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTagsByAttribute(html(), "class", css, false);
    }

    private List<TagTester> bars() {
        return tags("sw-chart-bar");
    }

    private static double number(TagTester tag, String attribute) {
        return Double.parseDouble(tag.getAttribute(attribute));
    }

    private void renderRestoredPage() {
        tester.startPage(PercentPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    /** A model of A 1 + 3 counting its loads and detaches. */
    private static IModel<List<Row>> counting(AtomicInteger loads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<Row> getObject() {
                loads.incrementAndGet();
                return List.of(new Row("A", 1, 3));
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    static Stream<Named<ChartSeries<Row>>> rawSeries() {
        return Stream.of(Named.of("an unstacked bar", ChartSeries.bar("Unstacked", Row::first)),
                Named.of("a bar in a blank stack", ChartSeries.bar("Blank", Row::first).setStack(" ")),
                Named.of("a stacked line", ChartSeries.line("Line", Row::first).setStack("total")));
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenCategoriesWithDifferentTotals_whenThePercentChartRenders_thenEachCategoryFillsTheWholeAxis(SwChart.Orientation orientation) {
        // given
        var chart = smallAndLarge(orientation);

        // when
        render(chart);

        // then
        assertThat(number(bars().get(0), vertical(orientation) ? "height" : "width")).isEqualTo(vertical(orientation) ? 60 : 250);
        assertThat(html()).contains("data-stack-mode=\"percent\"");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenACurrency_whenThePercentChartRenders_thenTheValueAxisShowsPercentages(SwChart.Orientation orientation) {
        // given
        var chart = smallAndLarge(orientation);

        // when
        render(chart);

        // then
        assertThat(tags(vertical(orientation) ? "sw-chart-y-axis" : "sw-chart-value-axis").get(0).getValue()).contains("0%", "100%").doesNotContain("€");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenACurrency_whenThePercentChartRenders_thenTheTableTooltipsAndLabelsKeepTheOriginalAmounts(SwChart.Orientation orientation) {
        // given
        var chart = smallAndLarge(orientation);

        // when
        render(chart);

        // then
        assertThat(html()).contains("<td>€1.00</td>", "<td>€3.00</td>", "First: €1.00", ">€100.00</text>").doesNotContain("NaN", "Infinity", "style=");
    }

    @Test
    void givenTwoNamedStacks_whenThePercentChartRenders_thenEachStackHasItsOwnTotalAndRow() {
        // given
        var chart = chart(List.of(new Row("Period", 1, 3))).setOrientation(SwChart.Orientation.HORIZONTAL)
                .addSeries(ChartSeries.bar("A", Row::first).setStack("one"))
                .addSeries(ChartSeries.bar("B", Row::second).setStack("one"))
                .addSeries(ChartSeries.<Row>bar("C", row -> 100).setStack("two"));

        // when
        render(chart);

        // then
        assertThat(bars()).extracting(bar -> number(bar, "width")).containsExactly(250.0, 750.0, 1000.0);
        assertThat(number(bars().get(2), "y")).isGreaterThan(number(bars().get(0), "y"));
    }

    @Test
    void givenBarsAndAnAreaInOneStack_whenThePercentChartRenders_thenBarsAndAreasHaveTheirOwnTotals() {
        // given
        var chart = bars(List.of(new Row("Period", 1, 3)))
                .addSeries(ChartSeries.<Row>area("Area", row -> 100).setStack("total").setCurve(ChartSeries.Curve.LINEAR));

        // when
        render(chart);

        // then
        assertThat(number(bars().get(0), "height")).isEqualTo(60);
        assertThat(tags("sw-chart-line").get(0).getAttribute("d")).endsWith(",0");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenZeroTotalsAndMissingValues_whenThePercentChartRenders_thenTheyAreNotPlottedAndTheTableTellsThemApart(SwChart.Orientation orientation) {
        // given
        var chart = bars(List.of(new Row("Zero", 0, 0), new Row("Missing", null, null), new Row("Partial", null, 7), new Row("Real zero", 0, 5)))
                .setOrientation(orientation);

        // when
        render(chart);

        // then
        assertThat(bars()).hasSize(3);
        assertThat(bars()).anySatisfy(bar -> assertThat(number(bar, vertical(orientation) ? "height" : "width")).isZero());
        assertThat(html()).contains("<th scope=\"row\">Zero</th><td>0</td><td>0</td>", "<th scope=\"row\">Missing</th><td></td><td></td>",
                "<th scope=\"row\">Partial</th><td></td><td>7</td>").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenAZeroTotalBetweenTwoCategories_whenPercentAreasRender_thenTheAreasHaveAGapThere() {
        // given
        var chart = areas(List.of(new Row("Before", 1, 3), new Row("Zero", 0, 0), new Row("After", 3, 1)));

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-area")).hasSize(4);
        assertThat(tags("sw-chart-line")).extracting(tag -> tag.getAttribute("d"))
                .containsExactly("M166.66667,180", "M833.33333,60", "M166.66667,0", "M833.33333,0");
        assertThat(html()).contains("<th scope=\"row\">Zero</th><td>0</td><td>0</td>");
    }

    @Test
    void givenTinyHugeAndFractionalDecimals_whenThePercentChartRenders_thenTheSharesAreExact() {
        // given
        var chart = bars(List.of(new Row("Tiny", new BigDecimal("1e-1000"), new BigDecimal("3e-1000")),
                new Row("Large", new BigDecimal("1e100"), new BigDecimal("1e100")),
                new Row("Decimals", new BigDecimal("0.1"), new BigDecimal("0.3"))))
                .setOrientation(SwChart.Orientation.HORIZONTAL).setValueFormat((n, locale) -> n.toString());

        // when
        render(chart);

        // then
        assertThat(bars()).extracting(tag -> number(tag, "width")).containsExactly(250.0, 750.0, 500.0, 500.0, 250.0, 750.0);
        assertThat(html()).contains("1E-1000", "3E-1000", "1E+100").doesNotContain("NaN", "Infinity");
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 7, 12, 20})
    void givenATickCount_whenThePercentChartRenders_thenTheAxisRunsFromZeroToOneHundredPercent(int count) {
        // given
        var chart = bars(List.of(new Row("One", 1, 2))).setValueTickCount(count);

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).startsWith("<span>100%</span>").endsWith("<span>0%</span>");
        assertThat(bars().stream().mapToDouble(tag -> number(tag, "height")).sum()).isCloseTo(240, within(.00002));
    }

    @Test
    void givenCustomAxisAndTooltipFormats_whenThePercentChartRenders_thenTheyReplaceThePercentAxisAndTheTableIsUnchanged() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        var chart = bars(List.of(new Row("A", 1, 3))).setAxisValueFormat((n, locale) -> "<" + n.doubleValue() * 100 + ">")
                .setTooltipValueFormat((n, locale) -> "<original " + n + ">");

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).contains("&lt;100.0&gt;");
        assertThat(html()).contains("data-tooltip-value=\"&lt;original 1&gt;\"", ">1</td>").doesNotContain("<original");
    }

    @Test
    void givenAGermanSession_whenThePercentChartRenders_thenTheAxisShowsGermanPercentages() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(bars(List.of(new Row("A", 1, 3))));

        // then
        assertThat(tags("sw-chart-y-axis").get(0).getValue().replace(' ', ' ')).contains("100 %");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-1e-1000"})
    void givenANegativeValue_whenThePercentChartRenders_thenItFailsAskingForNonnegativeValues(String negative) {
        // given
        var chart = bars(List.of(new Row("Bad", new BigDecimal(negative), 5)));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("100% stacks require nonnegative values");
    }

    @ParameterizedTest
    @MethodSource("rawSeries")
    void givenASeriesOutsideABarOrAreaStack_whenThePercentChartRenders_thenItFailsAsItWouldMixRawUnits(ChartSeries<Row> series) {
        // given
        var chart = chart(List.of(new Row("A", 1, 2))).addSeries(series);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("100% stacks require bar/area series with a nonblank stack name");
    }

    @Test
    void givenAChart_whenNoStackModeIsSet_thenItIsRefused() {
        // given
        var chart = bars(List.of());

        // when / then
        assertThatNullPointerException().isThrownBy(() -> chart.setStackMode(null));
    }

    @Test
    void givenCountingModelsAndExtractors_whenThePercentChartRenders_thenTheDataIsReadOnceEachValueOnceAndTheModelDetaches() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var chart = chart(counting(loads, detaches))
                .addSeries(ChartSeries.<Row>bar("A", row -> {
                    reads.incrementAndGet();
                    return row.first;
                }).setStack("total"))
                .addSeries(ChartSeries.<Row>bar("B", row -> {
                    reads.incrementAndGet();
                    return row.second;
                }).setStack("total"));

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(reads.get()).isEqualTo(2);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenNoRows_whenThePercentChartRenders_thenItSaysThereIsNoDataWithoutADrawing() {
        // given
        var chart = bars(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display").doesNotContain("<svg");
    }

    @Test
    void givenOnlyZeros_whenThePercentChartRenders_thenItHasNoBarsAndAValidPercentAxis() {
        // given
        var chart = bars(List.of(new Row("Zero", 0, 0))).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(bars()).isEmpty();
        assertThat(html()).contains("100%", "<td>0</td>", "data-tooltip=\"false\"").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenAForecastAfterAZeroTotal_whenPercentAreasRender_thenItJoinsTheLastRealPointWithoutBridgingTheZero() {
        // given
        var actual = ChartSeries.area("Actual", Row::first).setStack("total").setCurve(ChartSeries.Curve.LINEAR);
        var forecast = ChartSeries.area("Forecast", Row::second).setStack("total").setDashed(true).setJoin(actual).setCurve(ChartSeries.Curve.LINEAR);
        var chart = chart(List.of(new Row("Actual", 1, null), new Row("Zero", 0, 0), new Row("Forecast", null, 2), new Row("Next", null, 3)))
                .addSeries(actual).addSeries(forecast);

        // when
        render(chart);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "data-series", "1", false).get(0).getAttribute("data-join-index")).isEqualTo("0");
        assertThat(tags("sw-chart-line")).extracting(tag -> tag.getAttribute("d")).containsExactly("M125,0", "M625,0 L875,0");
        assertThat(html()).contains("<th scope=\"row\">Actual</th><td>1</td><td></td>");
    }

    @Test
    void givenHighestAndLastLabels_whenThePercentChartRenders_thenTheHighestIsTheLargestAmountNotTheLargestShare() {
        // given
        var chart = chart(List.of(new Row("High share", 100, 1), new Row("Highest amount", 150, 1000), new Row("Latest", 20, 80)))
                .addSeries(ChartSeries.bar("First", Row::first).setStack("total").setValueLabels(ChartSeries.ValueLabels.HIGHEST_AND_LAST))
                .addSeries(ChartSeries.bar("Second", Row::second).setStack("total"));

        // when
        render(chart);

        // then
        var left = TagTester.createTagsByAttribute(tags("sw-chart-value-labels").get(0).getValue(), "data-label-dir", "ltr", false).get(0);
        assertThat(TagTester.createTagsByAttribute(left.getValue(), "class", "sw-chart-value-label", false))
                .extracting(TagTester::getValue).containsExactlyInAnyOrder("150", "20");
    }

    @Test
    void whenAPercentChartPageIsRestored_thenItIsStillAPercentChart() {
        // when
        renderRestoredPage();

        // then
        assertThat(html()).contains("data-stack-mode=\"percent\"");
    }

    @Test
    void givenARestoredPercentChartPage_whenItSwitchesToAbsoluteOverAjax_thenItShowsTheNewAmountsOnACurrencyAxis() {
        // given
        renderRestoredPage();

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "data-stack-mode=\"absolute\"", "Updated", "€40.00").doesNotContain("<redirect");
        assertThat(tags("sw-chart-y-axis").get(0).getValue()).contains("€").doesNotContain("%");
    }
}

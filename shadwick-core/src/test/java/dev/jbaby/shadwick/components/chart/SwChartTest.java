package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class SwChartTest {
    private WicketTester tester;

    record Row(String name, Double actual, Double previous) implements Serializable {
    }

    @BeforeEach
    void setup() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    /** January 12 (previous 10), February missing (20) and March -8 (15). */
    private static List<Row> rows() {
        return List.of(new Row("Jan", 12.0, 10.0), new Row("Feb", null, 20.0), new Row("Mar", -8.0, 15.0));
    }

    private static SwChart<Row> chart() {
        return new SwChart<>("chart", Model.ofList(rows()), Row::name);
    }

    private static ChartSeries<Row> actual(ChartSeries.Type type) {
        return switch (type) {
            case BAR -> ChartSeries.bar("Actual", Row::actual);
            case LINE -> ChartSeries.line("Actual", Row::actual);
            case AREA -> ChartSeries.area("Actual", Row::actual);
        };
    }

    private void render(SwChart<?> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> bars() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-chart-bar", false);
    }

    private static double coordinate(TagTester tag, String attribute) {
        return Double.parseDouble(tag.getAttribute(attribute));
    }

    /** The value labels drawn left to right. */
    private List<TagTester> labels() {
        return TagTester.createTagsByAttribute(html(), "data-label-dir", "ltr", false).stream()
                .flatMap(group -> TagTester.createTagsByAttribute(group.getValue(), "class", "sw-chart-value-label", false).stream()).toList();
    }

    /** A model of the rows counting its loads and detaches. */
    private static IModel<List<Row>> counting(AtomicInteger loads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<Row> getObject() {
                loads.incrementAndGet();
                return rows();
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    /** Horizontal bars: Positive 20 (B 10) and Negative -20 (B missing). */
    private static SwChart<Row> horizontalAroundZero() {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("Positive", 20.0, 10.0), new Row("Negative", -20.0, null))), Row::name)
                .setOrientation(SwChart.Orientation.HORIZONTAL)
                .addSeries(ChartSeries.bar("A", Row::actual))
                .addSeries(ChartSeries.bar("B", Row::previous));
    }

    /** Horizontal rows of a missing, a zero and the smallest positive value, with every axis, grid, legend and tooltip hidden. */
    private static SwChart<Row> horizontalWithoutParts() {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("Missing", null, null), new Row("Zero", 0.0, null),
                new Row("Tiny", Double.MIN_VALUE, null))), Row::name)
                .setOrientation(SwChart.Orientation.HORIZONTAL)
                .setShowGrid(false).setShowXAxis(false).setShowYAxis(false).setShowLegend(false).setShowTooltip(false)
                .addSeries(ChartSeries.bar("Actual", Row::actual));
    }

    @ParameterizedTest
    @EnumSource(ChartSeries.Type.class)
    void givenASeriesOfEachType_whenTheChartRenders_thenItHasNativeMarksAndTheExactDataWithoutScript(ChartSeries.Type type) {
        // given
        var chart = chart().addSeries(actual(type)).setTitle("Revenue");

        // when
        render(chart);

        // then
        assertThat(html()).contains("<svg", "<details", "<caption", "Revenue", "Jan", "-8", "View data", "sw-chart-" + type.name().toLowerCase(Locale.ROOT))
                .doesNotContain("style=", "NaN", "Infinity");
    }

    @Test
    void givenAMissingValueAndADashedSeries_whenTheLinesRender_thenTheGapSplitsTheLineAndTheDashedSeriesIsDashedInTheLegend() {
        // given
        var chart = chart().addSeries(ChartSeries.line("Actual", Row::actual)).addSeries(ChartSeries.line("Forecast", Row::previous).setDashed(true));

        // when
        render(chart);

        // then
        assertThat(html().split("class=\"sw-chart-line\"", -1)).as("two runs of Actual and one of Forecast").hasSize(4);
        assertThat(html()).contains("stroke-dasharray=\"5 5\"", "data-dashed=\"true\"", "Forecast");
    }

    @Test
    void givenAStackWithNegativeValues_whenTheChartRenders_thenBothSeriesHaveTheirColoursAndValidGeometry() {
        // given
        var chart = chart().addSeries(ChartSeries.bar("A", Row::actual).setStack("total")).addSeries(ChartSeries.bar("B", Row::previous).setStack("total"));

        // when
        render(chart);

        // then
        assertThat(html()).contains("sw-chart-series-1", "sw-chart-series-2").doesNotContain("NaN");
    }

    @Test
    void whenTicksAreMadeForARangeAroundZero_thenTheyAreRoundNumbersCoveringIt() {
        // when / then
        assertThat(SwChart.ticks(-40, 90)).containsExactly(-50, 0, 50, 100);
    }

    @Test
    void whenTicksAreMadeForTheSmallestRange_thenTheyAreItsEnds() {
        // when / then
        assertThat(SwChart.ticks(0, Double.MIN_VALUE)).containsExactly(0, Double.MIN_VALUE);
    }

    @Test
    void givenCountingModelsAndExtractors_whenTheChartRenders_thenTheDataIsReadOnceEachValueOnceAndTheModelDetaches() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var chart = new SwChart<>("chart", counting(loads, detaches), Row::name).addSeries(ChartSeries.line("A", r -> {
            reads.incrementAndGet();
            return r.actual;
        }));

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(reads.get()).isEqualTo(3);
        assertThat(detaches.get()).isPositive();
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenMarkupInLabelsAndNumbers_whenTheChartRenders_thenItIsEscaped(SwChart.Orientation orientation) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("</script><img src=x onerror=alert(1)>", 2.0, null))), Row::name)
                .addSeries(ChartSeries.bar("<Series>", Row::actual)).setOrientation(orientation).setTitle("<Title>")
                .setValueFormat((v, l) -> "<Value>");

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;Title&gt;", "&lt;Series&gt;", "&lt;Value&gt;").doesNotContain("<img", "</script><img");
    }

    @Test
    void givenAGermanSessionAndEuros_whenTheChartRenders_thenAmountsAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(chart().addSeries(ChartSeries.bar("Actual", Row::actual)).setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(html()).contains("12,00", "€");
    }

    @Test
    void givenALeapDayInYearFour_whenTheChartRenders_thenTheDateIsShownAsIs() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(LocalDate.of(4, 2, 29))), d -> d).addSeries(ChartSeries.bar("A", d -> 1));

        // when
        render(chart);

        // then
        assertThat(html()).contains("Feb 29, 4");
    }

    @Test
    void givenAnInstantAndTheTokyoZone_whenTheChartRenders_thenTheTokyoDateIsShown() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(Instant.parse("2026-11-05T23:00:00Z"))), d -> d)
                .setTimeZone(ZoneId.of("Asia/Tokyo")).addSeries(ChartSeries.bar("A", d -> 1));

        // when
        render(chart);

        // then
        assertThat(html()).contains("11/6/26");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenNoRows_whenTheChartRenders_thenItSaysThereIsNoDataWithoutADrawing(SwChart.Orientation orientation) {
        // given
        var chart = new SwChart<Row>("chart", Model.ofList(List.of()), Row::name).setOrientation(orientation).addSeries(ChartSeries.bar("A", Row::actual));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display.").doesNotContain("<svg", "NaN");
    }

    @Test
    void givenNoSeries_whenTheChartRenders_thenItFailsAskingForOne() {
        // given
        var chart = chart();

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("at least one series");
    }

    @Test
    void givenAnEmptyTitle_whenTheChartRenders_thenItFailsAskingForAnAccessibleName() {
        // given
        var chart = chart().setTitle("").addSeries(ChartSeries.bar("A", Row::actual));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("accessible name");
    }

    @Test
    void givenANanValue_whenTheChartRenders_thenItFailsAskingForFiniteValues() {
        // given
        var chart = chart().addSeries(ChartSeries.bar("A", r -> Double.NaN));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("finite");
    }

    @Test
    void givenTheSmallestValuesAndEveryOptionalPartHidden_whenAnAreaChartRenders_thenItHasValidGeometryAndNoneOfTheParts() {
        // given
        var chart = chart().addSeries(ChartSeries.area("A", r -> Double.MIN_VALUE))
                .setShowGrid(false).setShowXAxis(false).setShowYAxis(false).setShowLegend(false).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-tooltip=\"false\"")
                .doesNotContain("NaN", "sw-chart-grid", "sw-chart-x-axis", "sw-chart-y-axis", "sw-chart-legend-content", "Use Left and Right");
    }

    @Test
    void givenHorizontalBarsAroundZero_whenTheyRender_thenEqualMagnitudesHaveEqualWidthsOnEitherSideOfOneZeroLine() {
        // given
        var chart = horizontalAroundZero();

        // when
        render(chart);

        // then
        var bars = bars();
        assertThat(bars).hasSize(3);
        assertThat(coordinate(bars.get(0), "width")).isEqualTo(500).isEqualTo(coordinate(bars.get(2), "width"));
        assertThat(coordinate(bars.get(1), "width")).isEqualTo(250);
        assertThat(coordinate(bars.get(2), "x") + coordinate(bars.get(2), "width")).isEqualTo(coordinate(bars.get(0), "x"));
    }

    @Test
    void givenTwoHorizontalSeries_whenTheyRender_thenEachHasItsOwnSlotInTheRow() {
        // given
        var chart = horizontalAroundZero();

        // when
        render(chart);

        // then
        assertThat(coordinate(bars().get(1), "y")).isGreaterThan(coordinate(bars().get(0), "y"));
    }

    @Test
    void givenHorizontalBars_whenTheyRender_thenTheKeyboardHintSaysUpAndDownAndTheTableKeepsTheMissingValue() {
        // given
        var chart = horizontalAroundZero();

        // when
        render(chart);

        // then
        assertThat(html()).contains("Use Up and Down", "Positive", "Negative", "<td></td>").doesNotContain("style=", "NaN", "Infinity");
    }

    @Test
    void givenAHorizontalStackWithPositiveAndNegativeValuesAndAnotherStack_whenItRenders_thenEachSignStacksOnItsOwnSideAndTheOtherStackHasItsOwnSlot() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("Team", 10.0, -5.0))), Row::name)
                .setOrientation(SwChart.Orientation.HORIZONTAL)
                .addSeries(ChartSeries.bar("A", Row::actual).setStack("total"))
                .addSeries(ChartSeries.<Row>bar("B", r -> 20).setStack("total"))
                .addSeries(ChartSeries.bar("C", Row::previous).setStack("total"))
                .addSeries(ChartSeries.<Row>bar("D", r -> -10).setStack("total"))
                .addSeries(ChartSeries.<Row>bar("Other", r -> 4).setStack("other"));

        // when
        render(chart);

        // then
        var bars = bars();
        assertThat(bars).hasSize(5);
        assertThat(coordinate(bars.get(0), "x") + coordinate(bars.get(0), "width")).isCloseTo(coordinate(bars.get(1), "x"), within(.00002));
        assertThat(coordinate(bars.get(3), "x") + coordinate(bars.get(3), "width")).isCloseTo(coordinate(bars.get(2), "x"), within(.00002));
        assertThat(coordinate(bars.get(2), "x") + coordinate(bars.get(2), "width")).isCloseTo(coordinate(bars.get(0), "x"), within(.00002));
        assertThat(bars.subList(0, 4)).extracting(t -> t.getAttribute("y")).containsOnly("8");
        assertThat(coordinate(bars.get(4), "y")).isGreaterThan(8);
    }

    @Test
    void givenMissingZeroAndTinyValues_whenHorizontalBarsRender_thenTheMissingOneHasNoBarAndTheOthersHaveFiniteWidths() {
        // given
        var chart = horizontalWithoutParts();

        // when
        render(chart);

        // then
        assertThat(bars()).hasSize(2);
        assertThat(coordinate(bars().get(0), "width")).isZero();
        assertThat(coordinate(bars().get(1), "width")).isEqualTo(1000);
        assertThat(html()).contains("Missing", "Zero", "Tiny").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenEveryOptionalPartHidden_whenHorizontalBarsRender_thenNoneOfThePartsIsThere() {
        // given
        var chart = horizontalWithoutParts();

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-tooltip=\"false\"")
                .doesNotContain("sw-chart-category", "sw-chart-value-axis", "sw-chart-grid", "sw-chart-legend-content", "Use Up and Down");
    }

    @ParameterizedTest
    @EnumSource(value = ChartSeries.Type.class, names = {"LINE", "AREA"})
    void givenALineOrAreaSeries_whenAHorizontalChartRenders_thenItFailsRatherThanChangingItsMeaning(ChartSeries.Type type) {
        // given
        var chart = chart().addSeries(actual(type)).setOrientation(SwChart.Orientation.HORIZONTAL);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Horizontal charts support bar series only");
    }

    @Test
    void givenAChart_whenNoOrientationIsSet_thenItIsRefused() {
        // given
        var chart = chart();

        // when / then
        assertThatNullPointerException().isThrownBy(() -> chart.setOrientation(null));
    }

    @ParameterizedTest
    @EnumSource(ChartSeries.Type.class)
    void givenHighestAndLastLabels_whenTheChartRenders_thenTheHighestAndTheLastNonMissingValuesAreLabelled(ChartSeries.Type type) {
        // given
        var chart = chart().addSeries(actual(type).setValueLabels(ChartSeries.ValueLabels.HIGHEST_AND_LAST));

        // when
        render(chart);

        // then
        assertThat(labels()).extracting(t -> t.getAttribute("data-index")).containsExactlyInAnyOrder("0", "2");
        assertThat(labels()).extracting(TagTester::getValue).containsExactlyInAnyOrder("12", "-8");
    }

    @Test
    void givenLabelsOnStackedBars_whenTheChartRenders_thenTheyShowEachSeriesOwnValueNotTheStackedSum() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("High", 20.0, 10.0), new Row("Missing", null, null))), Row::name)
                .addSeries(ChartSeries.bar("A", Row::actual).setStack("total").setValueLabels(ChartSeries.ValueLabels.HIGHEST_AND_LAST))
                .addSeries(ChartSeries.bar("B", Row::previous).setStack("total").setValueLabels(ChartSeries.ValueLabels.LAST));

        // when
        render(chart);

        // then
        assertThat(labels()).extracting(TagTester::getValue).containsExactlyInAnyOrder("20", "10");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenLabelsOnEveryValueAndAFormat_whenTheChartRenders_thenZeroIsLabelledTooInTheEscapedFormat(SwChart.Orientation orientation) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("Zero", 0.0, null), new Row("Actual", 10.0, null))), Row::name)
                .setOrientation(orientation).setValueFormat((n, l) -> "<" + n.intValue() + ">")
                .addSeries(ChartSeries.bar("A", Row::actual).setValueLabels(ChartSeries.ValueLabels.ALL));

        // when
        render(chart);

        // then
        assertThat(labels()).extracting(TagTester::getValue).containsExactly("&lt;0&gt;", "&lt;10&gt;");
        assertThat(html()).contains("data-label-dir=\"rtl\"").doesNotContain("<0>", "style=", "NaN");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenValueLabels_whenTheChartRenders_thenTheyAreInAnUnscaledOverlay(SwChart.Orientation orientation) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("Actual", 10.0, null))), Row::name)
                .setOrientation(orientation).addSeries(ChartSeries.bar("A", Row::actual).setValueLabels(ChartSeries.ValueLabels.ALL));

        // when
        render(chart);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-chart-value-labels", false))
                .isNotEmpty().allSatisfy(tag -> assertThat(tag.getAttribute("viewBox")).isNull());
    }

    @Test
    void givenNoLabelSetting_whenTheChartRenders_thenNoValueIsLabelled() {
        // given
        var chart = chart().addSeries(ChartSeries.bar("A", Row::actual));

        // when
        render(chart);

        // then
        assertThat(labels()).isEmpty();
    }

    @Test
    void givenTrailingMissingValues_whenTheLastValueIsLabelled_thenItIsTheLastNonMissingValue() {
        // given
        var chart = new SwChart<>("chart", Model.ofList(Arrays.asList(4, 8, null, null)), n -> "Month")
                .addSeries(ChartSeries.<Integer>line("A", n -> n).setValueLabels(ChartSeries.ValueLabels.LAST));

        // when
        render(chart);

        // then
        assertThat(labels()).singleElement().satisfies(tag -> {
            assertThat(tag.getValue()).isEqualTo("8");
            assertThat(tag.getAttribute("data-index")).isEqualTo("1");
        });
    }

    @Test
    void givenASeries_whenNoLabelSettingIsSet_thenItIsRefused() {
        // given
        var series = ChartSeries.bar("A", Row::actual);

        // when / then
        assertThatNullPointerException().isThrownBy(() -> series.setValueLabels(null));
    }
}

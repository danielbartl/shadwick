package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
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
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwForecastTest {
    private WicketTester tester;

    record Row(String name, Double actual, Double forecast) implements Serializable {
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

    public static class ForecastPage extends WebPage implements IMarkupResourceStreamProvider {
        final IModel<String> actualLabel = Model.of("Actual");
        final ChartSeries<Row> actual = ChartSeries.line(actualLabel, Row::actual);
        final ChartSeries<Row> forecast = ChartSeries.line("Forecast", Row::forecast).setDashed(true).setJoin(actual);

        public ForecastPage() {
            var chart = new SwChart<>("chart", Model.ofList(data()), Row::name).addSeries(actual).addSeries(forecast);
            add(chart);
            add(new AjaxLink<Void>("rename") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    actualLabel.setObject("Ist-Werte");
                    target.add(chart);
                }
            });
            add(new AjaxLink<Void>("clear") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    forecast.setJoin(null);
                    target.add(chart);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='rename'>Rename</a><a wicket:id='clear'>Clear</a></body></html>");
        }
    }
    /** Actual values for January and February, forecast ones for March and April. */
    static List<Row> data() {
        return List.of(new Row("Jan", 10.0, null), new Row("Feb", 20.0, null), new Row("Mar", null, 30.0), new Row("Apr", null, 40.0));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester group(int index) {
        return TagTester.createTagsByAttribute(html(), "data-series", String.valueOf(index), false).stream()
                .filter(tag -> tag.getAttribute("class").startsWith("sw-chart-series-")).findFirst().orElseThrow();
    }

    private List<TagTester> marks(int index, String css) {
        return TagTester.createTagsByAttribute(group(index).getValue(), "class", css, false);
    }

    private void render(List<Row> rows, ChartSeries<Row> actual, ChartSeries<Row> projected) {
        tester.startComponentInPage(chart(rows, actual, projected));
    }

    @SafeVarargs
    private static SwChart<Row> chart(List<Row> rows, ChartSeries<Row>... series) {
        var chart = new SwChart<>("chart", Model.ofList(rows), Row::name);
        Arrays.stream(series).forEach(chart::addSeries);
        return chart;
    }

    /** Actual and a dashed forecast of this type joined to it, both with dots, the forecast with this curve and value labels. */
    private void renderJoined(ChartSeries.Type type, ChartSeries.Curve curve) {
        var actual = type == ChartSeries.Type.LINE ? ChartSeries.line("Actual", Row::actual) : ChartSeries.area("Actual", Row::actual);
        var forecast = type == ChartSeries.Type.LINE ? ChartSeries.line("Forecast", Row::forecast) : ChartSeries.area("Forecast", Row::forecast);
        render(data(), actual.setDots(true), forecast.setDashed(true).setDots(true).setJoin(actual).setCurve(curve)
                .setValueLabels(ChartSeries.ValueLabels.ALL));
    }

    private static ChartSeries<Row> dashedForecast() {
        return ChartSeries.line("Forecast", Row::forecast).setDashed(true);
    }

    private static Named<Supplier<SwChart<Row>>> named(String name, Supplier<SwChart<Row>> chart) {
        return Named.of(name, chart);
    }

    private static SwChart<Row> forecastJoinedToItself() {
        var cycle = dashedForecast();
        cycle.setJoin(cycle);
        return chart(data(), ChartSeries.line("Actual", Row::actual), cycle);
    }

    private static SwChart<Row> forecastsJoinedToEachOther() {
        var cycle = dashedForecast();
        var other = ChartSeries.line("Other", Row::actual).setDashed(true).setJoin(cycle);
        cycle.setJoin(other);
        return chart(data(), other, cycle);
    }

    private static SwChart<Row> sourceRegisteredTwice() {
        var source = ChartSeries.line("Actual", Row::actual);
        return chart(data(), source, source, dashedForecast().setJoin(source));
    }

    private static SwChart<Row> joinedFrom(ChartSeries<Row> source, ChartSeries<Row> forecast) {
        return chart(data(), source, forecast.setJoin(source));
    }

    static Stream<Arguments> curves() {
        return Stream.of(ChartSeries.Type.LINE, ChartSeries.Type.AREA)
                .flatMap(type -> Arrays.stream(ChartSeries.Curve.values()).map(curve -> Arguments.of(type, curve)));
    }

    static Stream<Named<List<Row>>> noAnchors() {
        return Stream.of(Named.of("no actual values", List.of(new Row("Jan", null, 10.0))),
                Named.of("no forecast values", List.of(new Row("Jan", 10.0, null))),
                Named.of("a forecast that started already", List.of(new Row("Jan", 10.0, 20.0), new Row("Feb", 30.0, 40.0))));
    }

    static Stream<Arguments> invalidJoins() {
        return Stream.of(
                Arguments.of(named("a solid forecast", () -> joinedFrom(ChartSeries.line("Actual", Row::actual),
                        ChartSeries.line("Forecast", Row::forecast))), "requires a dashed line or area"),
                Arguments.of(named("a bar forecast", () -> joinedFrom(ChartSeries.line("Actual", Row::actual),
                        ChartSeries.bar("Forecast", Row::forecast).setDashed(true))), "requires a dashed line or area"),
                Arguments.of(named("a source of another chart", () -> chart(data(), ChartSeries.line("Actual", Row::actual),
                        dashedForecast().setJoin(ChartSeries.line("Foreign", Row::actual)))), "must belong to the same chart"),
                Arguments.of(named("a bar source", () -> joinedFrom(ChartSeries.bar("Actual", Row::actual), dashedForecast())),
                        "source must be a line or area"),
                Arguments.of(named("a forecast joined to itself", SwForecastTest::forecastJoinedToItself), "must not contain a cycle"),
                Arguments.of(named("forecasts joined to each other", SwForecastTest::forecastsJoinedToEachOther), "must not contain a cycle"),
                Arguments.of(named("a source registered twice", SwForecastTest::sourceRegisteredTwice), "registered exactly once"),
                Arguments.of(named("areas in different stacks", () -> joinedFrom(ChartSeries.area("Actual", Row::actual).setStack("one"),
                        ChartSeries.area("Forecast", Row::forecast).setDashed(true).setStack("two"))), "must share the same stack"));
    }

    @ParameterizedTest
    @MethodSource("curves")
    void whenAForecastJoinedToActualValuesRenders_thenItsGeometryStartsAtTheLastActualPoint(ChartSeries.Type type, ChartSeries.Curve curve) {
        // when
        renderJoined(type, curve);

        // then
        var point = marks(0, "sw-chart-dot").get(1);
        assertThat(group(1).getAttribute("data-join-index")).isEqualTo("1");
        assertThat(marks(1, "sw-chart-line")).singleElement()
                .satisfies(path -> assertThat(path.getAttribute("d")).startsWith("M" + point.getAttribute("cx") + "," + point.getAttribute("cy")));
    }

    @ParameterizedTest
    @MethodSource("curves")
    void whenAForecastJoinedToActualValuesRenders_thenOnlyItsRealValuesHaveDotsAndLabels(ChartSeries.Type type, ChartSeries.Curve curve) {
        // when
        renderJoined(type, curve);

        // then
        assertThat(marks(1, "sw-chart-dot")).hasSize(2);
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-chart-value-label", false).stream()
                .filter(tag -> tag.getAttribute("data-series").equals("1")))
                .extracting(tag -> tag.getAttribute("data-index")).containsOnly("2", "3");
    }

    @ParameterizedTest
    @MethodSource("curves")
    void whenAForecastJoinedToActualValuesRenders_thenTheTableAndTooltipsInventNoForecastValue(ChartSeries.Type type, ChartSeries.Curve curve) {
        // when
        renderJoined(type, curve);

        // then
        assertThat(html()).contains("<th scope=\"row\">Feb</th><td>20</td><td></td>")
                .doesNotContain("Feb; Actual: 20; Forecast", "NaN", "Infinity", "style=");
    }

    @Test
    void givenGapsBeforeAndInsideTheForecast_whenTheChartRenders_thenTheyAreNotFilled() {
        // given
        var actual = ChartSeries.line("Actual", Row::actual);
        var forecast = dashedForecast().setJoin(actual).setDots(true);
        var rows = List.of(new Row("Jan", 10.0, null), new Row("Feb", null, null), new Row("Mar", null, 30.0),
                new Row("Apr", null, null), new Row("May", null, 50.0));

        // when
        render(rows, actual, forecast);

        // then
        assertThat(marks(1, "sw-chart-line")).hasSize(2);
        assertThat(marks(1, "sw-chart-dot")).hasSize(2);
        assertThat(marks(1, "sw-chart-line").get(0).getAttribute("d")).startsWith("M500,");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -10})
    void givenAZeroOrNegativeActualValueAndOneForecastValue_whenTheChartRenders_thenTheForecastJoinsItWithoutAnInventedDot(double value) {
        // given
        var actual = ChartSeries.line("Actual", Row::actual).setDots(true);
        var forecast = dashedForecast().setJoin(actual).setDots(true);

        // when
        render(List.of(new Row("Jan", value, null), new Row("Feb", null, 5.0)), actual, forecast);

        // then
        assertThat(group(1).getAttribute("data-join-index")).isEqualTo("0");
        assertThat(marks(1, "sw-chart-dot")).hasSize(1);
        assertThat(marks(1, "sw-chart-line").get(0).getAttribute("d")).startsWith("M250,");
    }

    @ParameterizedTest
    @MethodSource("noAnchors")
    void givenNothingToJoin_whenTheChartRenders_thenTheForecastHasNoAnchor(List<Row> rows) {
        // given
        var actual = ChartSeries.line("Actual", Row::actual);

        // when
        render(rows, actual, dashedForecast().setJoin(actual));

        // then
        assertThat(group(1).getAttribute("data-join-index")).isNull();
    }

    @Test
    void givenAForecastStackedOnActualValues_whenTheChartRenders_thenItStartsAtTheStackedPointWithoutCountingItTwice() {
        // given
        var actual = ChartSeries.area("Actual", Row::actual).setStack("total").setDots(true);
        var forecast = ChartSeries.area("Forecast", Row::forecast).setStack("total").setDashed(true).setJoin(actual);

        // when
        tester.startComponentInPage(chart(data(), ChartSeries.<Row>area("Base", row -> 5).setStack("total"), actual, forecast));

        // then
        var point = marks(1, "sw-chart-dot").get(1);
        assertThat(marks(2, "sw-chart-line").get(0).getAttribute("d")).startsWith("M" + point.getAttribute("cx") + "," + point.getAttribute("cy"));
        assertThat(html()).contains("<th scope=\"row\">Feb</th><td>5</td><td>20</td><td></td>");
    }

    @Test
    void givenARestoredPage_whenItRenders_thenTheForecastIsStillJoined() {
        // given
        tester.startPage(ForecastPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (ForecastPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));

        // when
        tester.startPage(restored);

        // then
        assertThat(group(1).getAttribute("data-join-index")).isEqualTo("1");
    }

    @Test
    void givenARestoredPage_whenTheSourceIsRenamed_thenTheChartShowsTheNewNameAndStaysJoined() {
        // given
        tester.startPage(ForecastPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((ForecastPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("rename");

        // then
        assertThat(html()).contains("Ist-Werte", "data-join-index=\"1\"");
    }

    @Test
    void givenARestoredPage_whenTheJoinIsCleared_thenTheForecastStartsAtItsOwnFirstValue() {
        // given
        tester.startPage(ForecastPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((ForecastPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("clear");

        // then
        assertThat(html()).doesNotContain("data-join-index").contains("d=\"M625,");
    }

    @Test
    void givenAJoinedForecast_whenTheChartRenders_thenEachExtractorIsCalledOncePerRowAndTheRowsAreUnchanged() {
        // given
        AtomicInteger actualReads = new AtomicInteger();
        AtomicInteger futureReads = new AtomicInteger();
        var rows = data();
        var actual = ChartSeries.<Row>line("Actual", row -> {
            actualReads.incrementAndGet();
            return row.actual;
        });
        var forecast = ChartSeries.<Row>line("Forecast", row -> {
            futureReads.incrementAndGet();
            return row.forecast;
        }).setDashed(true).setJoin(actual);

        // when
        render(rows, actual, forecast);

        // then
        assertThat(actualReads.get()).isEqualTo(4);
        assertThat(futureReads.get()).isEqualTo(4);
        assertThat(rows.get(1).forecast).isNull();
    }

    @Test
    void givenAChainOfJoinsAddedInReverse_whenTheChartRenders_thenEachJoinsTheRealValuesOfItsSource() {
        // given
        var actual = ChartSeries.line("Actual", Row::actual);
        var forecast = dashedForecast().setJoin(actual);
        var later = ChartSeries.<Row>line("Later", row -> row.name.equals("Apr") ? 50 : null).setDashed(true).setJoin(forecast);

        // when
        tester.startComponentInPage(chart(data(), later, forecast, actual));

        // then
        assertThat(group(0).getAttribute("data-join-index")).isEqualTo("2");
        assertThat(group(1).getAttribute("data-join-index")).isEqualTo("1");
        assertThat(html()).contains("<th scope=\"row\">Feb</th><td></td><td></td><td>20</td>");
    }

    @ParameterizedTest
    @MethodSource("invalidJoins")
    void givenAnInvalidJoin_whenTheChartRenders_thenItFailsSayingWhy(Supplier<SwChart<Row>> chart, String message) {
        // given
        SwChart<Row> invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(invalid)).hasStackTraceContaining(message);
    }
}

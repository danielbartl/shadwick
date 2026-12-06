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
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwPieChartTest {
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

    public static class PiePage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("Original", 10)));
            var chart = new SwDonutChart<>("chart", data, Row::name, Row::value);
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(new Row("Updated", 20)));
                chart.setShape(SwDonutChart.Shape.PIE);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    private static SwDonutChart<Row> pie(List<Row> rows) {
        return new SwDonutChart<>("chart", Model.ofList(rows), Row::name, Row::value).setShape(SwDonutChart.Shape.PIE).setTitle("Revenue shares");
    }

    private void render(SwDonutChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> slices() {
        return TagTester.createTags(html(), tag -> tag.getName().equals("path"), false);
    }

    /** A model of A 1 counting its reads and detaches. */
    private static IModel<List<Row>> counting(AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<Row> getObject() {
                reads.incrementAndGet();
                return List.of(new Row("A", 1));
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @Test
    void givenTwoRegions_whenThePieRenders_thenEachIsAFilledSectorOfItsShare() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("North", 75), new Row("South", 25)));

        // when
        render(chart);

        // then
        assertThat(slices()).hasSize(2);
        assertThat(slices().get(0).getAttribute("d")).startsWith("M120 120 L120.0 8.0 A112 112 0 1 1");
        assertThat(slices().get(1).getAttribute("d")).contains(" A112 112 0 0 1 ");
    }

    @Test
    void givenTwoRegions_whenThePieRenders_thenTheSharesAndExactTotalAreOutsideThePlotWithoutDonutParts() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("North", 75), new Row("South", 25)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-shape=\"pie\"", "75%", "25%", "<tfoot>", "<td>100</td>", "scope=\"row\"")
                .doesNotContain("sw-donut-center", "sw-donut-track", "stroke-dasharray", "style=", "NaN", "Infinity");
    }

    @Test
    void givenOnePositiveValueAmongZeroAndMissing_whenThePieRenders_thenItIsAWholeDiskOfTwoArcs() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("Only region", 1), new Row("Zero", 0), new Row("Missing", null)));

        // when
        render(chart);

        // then
        assertThat(slices()).hasSize(1);
        assertThat(slices().get(0).getAttribute("d")).isEqualTo("M120 8 A112 112 0 1 1 120 232 A112 112 0 1 1 120 8 Z");
        assertThat(html()).contains("100%", "<th scope=\"row\">Missing</th><td></td><td></td>");
    }

    @Test
    void givenOnlyZeroAndMissingValues_whenThePieRenders_thenItIsAnEmptyDiskWithTheTableAndNoSlices() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("Zero", 0), new Row("Missing", null)));

        // when
        render(chart);

        // then
        assertThat(slices()).isEmpty();
        assertThat(html()).contains("sw-pie-track", "No positive values", "<tfoot>", "<td>0%</td>").doesNotContain("sw-donut-center", "NaN", "Infinity");
    }

    @Test
    void givenNoRows_whenThePieRenders_thenItSaysThereIsNoDataWithoutADrawing() {
        // given
        SwDonutChart<Row> chart = pie(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display.").doesNotContain("sw-pie-track", "<svg");
    }

    @Test
    void givenThreeDecimalEuroAmountsAndTwoSegments_whenThePieRenders_thenTheSmallerAreOtherTheTableKeepsThemAndTheTotalIsExact() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("A", new BigDecimal("0.10")), new Row("B", new BigDecimal("0.20")),
                new Row("C", new BigDecimal("0.30")))).setMaxSegments(2).setCurrency(Currency.getInstance("EUR"));

        // when
        render(chart);

        // then
        assertThat(slices()).hasSize(2);
        assertThat(html()).contains("Other", "€0.60", "<th scope=\"row\">A</th>", "<th scope=\"row\">B</th>");
    }

    @Test
    void givenAHugeAndATinyShare_whenThePieRenders_thenTheHugeOneIsAWholeDiskAndTheTinyOneNoRadialLine() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("Large", new BigDecimal("1e100")), new Row("Tiny", new BigDecimal("1e-1000"))))
                .setGroupSmallSegments(false);

        // when
        render(chart);

        // then
        assertThat(slices()).hasSize(2);
        assertThat(slices().get(0).getAttribute("d")).startsWith("M120 8 A112");
        assertThat(slices().get(1).getAttribute("d")).isEqualTo("M120 120");
        assertThat(html()).contains("Tiny").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenMarkupInLabelsAndValuesAndNoTooltipOrLegend_whenThePieRenders_thenTheyAreEscapedWithoutTooltips() {
        // given
        SwDonutChart<Row> chart = pie(List.of(new Row("<img src=x>", 10))).setValueFormat((n, locale) -> "<value>")
                .setShowTooltip(false).setShowLegend(false);

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;img", "&lt;value&gt;", "data-tooltip=\"false\"", " hidden").doesNotContain("<img", "Use the arrow keys");
    }

    @Test
    void givenTheShapeChangedSeveralTimesBeforeTheChartIsAdded_whenItRenders_thenItHasTheLastShape() {
        // given
        var chart = new SwDonutChart<>("chart", Model.ofList(List.of(new Row("A", 1))), Row::name, Row::value)
                .setShape(SwDonutChart.Shape.PIE).setShape(SwDonutChart.Shape.DONUT).setShape(SwDonutChart.Shape.PIE);

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-shape=\"pie\"");
    }

    @Test
    void givenAChart_whenNoShapeIsSet_thenItIsRefused() {
        // given
        var chart = pie(List.of());

        // when / then
        assertThatNullPointerException().isThrownBy(() -> chart.setShape(null));
    }

    @Test
    void givenADataModel_whenThePieRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();

        // when
        render(new SwDonutChart<>("chart", counting(reads, detaches), Row::name, Row::value).setShape(SwDonutChart.Shape.PIE));

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void whenThePageRenders_thenTheChartIsADonut() {
        // when
        tester.startPage(PiePage.class);

        // then
        assertThat(html()).contains("data-shape=\"donut\"");
    }

    @Test
    void givenARestoredPage_whenTheChartIsSwitchedToAPieWithNewDataOverAjax_thenThePieShowsTheNewData() {
        // given
        tester.startPage(PiePage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "data-shape=\"pie\"", "Updated", "100%").doesNotContain("<redirect", "sw-donut-center");
    }
}

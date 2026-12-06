package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Category grid lines, tick margins and the plot margin. */
class SwChartLayoutTest {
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
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    public static class ChartPage extends WebPage implements IMarkupResourceStreamProvider {
        public ChartPage(SwChart<?> chart) {
            add(chart);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><div wicket:id='chart'></div></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** Sales bars for January to March. */
    private static SwChart<Row> chart() {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("Jan", 4.0), new Row("Feb", 7.0), new Row("Mar", 5.0))), Row::name)
                .addSeries(ChartSeries.bar("Sales", Row::value));
    }

    private long categoryLines() {
        return Pattern.compile("data-category-grid").matcher(html()).results().count();
    }

    @Test
    void whenAChartRenders_thenItHasNoCategoryGridLines() {
        // when
        tester.startComponentInPage(chart());

        // then
        assertThat(categoryLines()).isZero();
    }

    @Test
    void givenTheCategoryGrid_whenTheChartRenders_thenOneLineRunsThroughEachCategorysCentre() {
        // given
        SwChart<Row> chart = chart().setShowCategoryGrid(true);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(categoryLines()).isEqualTo(3);
        assertThat(html()).contains("data-category-grid=\"\" x1=\"166.66667\"", "x1=\"500\"", "x1=\"833.33333\"");
    }

    @Test
    void givenTheCategoryGridWithoutTheValueGrid_whenTheChartRenders_thenItHasOneLinePerCategory() {
        // given
        SwChart<Row> chart = chart().setShowCategoryGrid(true).setShowGrid(false);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(categoryLines()).isEqualTo(3);
    }

    @Test
    void givenTheCategoryGridOnAHorizontalChart_whenItRenders_thenItHasOneLinePerCategory() {
        // given
        SwChart<Row> chart = chart().setShowCategoryGrid(true).setOrientation(SwChart.Orientation.HORIZONTAL);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(categoryLines()).isEqualTo(3);
    }

    @Test
    void givenAChart_whenAMarginOutsideZeroTo64IsSet_thenItIsRefused() {
        // given
        var chart = chart();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setCategoryTickMargin(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setValueTickMargin(65));
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setPlotMargin(100)).withMessageContaining("Plot margin");
    }

    @Test
    void givenMarginsAtTheirLimitsSetBackToNull_whenTheChartRenders_thenItHasTheDefaultLayout() {
        // given
        var chart = chart().setCategoryTickMargin(0).setValueTickMargin(64).setPlotMargin(12)
                .setPlotMargin(null).setCategoryTickMargin(null).setValueTickMargin(null);

        // when
        tester.startComponentInPage(chart);

        // then
        assertThat(html()).doesNotContain("sw-chart-layout-");
    }

    @Test
    void whenLayoutClassesAreMadeForMargins_thenTheyAreAddressedByTheirContent() {
        // when
        String layout = ChartAppearance.layoutClass(4, 8, 12);

        // then
        assertThat(layout).matches("sw-chart-layout-[a-f0-9]{24}").isEqualTo(ChartAppearance.layoutClass(4, 8, 12))
                .isNotEqualTo(ChartAppearance.layoutClass(8, 4, 12));
        assertThat(ChartAppearance.layoutClass(null, null, null)).isEmpty();
    }

    @Test
    void whenTheLayoutRuleIsMadeForSomeMargins_thenItSetsOnlyThoseOnItsClass() {
        // when
        String css = ChartAppearance.layoutCss(4, null, 12);

        // then
        assertThat(css).isEqualTo(".sw-chart ." + ChartAppearance.layoutClass(4, null, 12)
                + "{--sw-chart-category-tick-margin:4px;--sw-chart-plot-margin:12px;}");
    }

    @Test
    void givenMargins_whenTheChartsPageRenders_thenTheContainerHasTheLayoutClassAndTheHeadHasItsRule() {
        // given
        String layout = ChartAppearance.layoutClass(4, 8, 12);
        SwChart<Row> chart = chart().setCategoryTickMargin(4).setValueTickMargin(8).setPlotMargin(12);

        // when
        tester.startPage(new ChartPage(chart));

        // then
        assertThat(html()).contains("class=\"sw-chart-container " + layout + "\"",
                "--sw-chart-category-tick-margin:4px;--sw-chart-value-tick-margin:8px;--sw-chart-plot-margin:12px;",
                "<style type=\"text/css\" id=\"" + layout + "\">");
    }

    @Test
    void givenAPlotMarginOnAHorizontalChart_whenItsPageRenders_thenTheContainerHasTheLayoutClassAndTheOrientation() {
        // given
        SwChart<Row> chart = chart().setOrientation(SwChart.Orientation.HORIZONTAL).setPlotMargin(12);

        // when
        tester.startPage(new ChartPage(chart));

        // then
        assertThat(html()).contains("class=\"sw-chart-container " + ChartAppearance.layoutClass(null, null, 12)
                + "\" data-orientation=\"horizontal\"");
    }

    @Test
    void givenNoMargins_whenTheChartsPageRenders_thenThereIsNoLayoutClassOrRule() {
        // given
        SwChart<Row> chart = chart();

        // when
        tester.startPage(new ChartPage(chart));

        // then
        assertThat(html()).contains("class=\"sw-chart-container\"").doesNotContain("sw-chart-layout-");
    }
}

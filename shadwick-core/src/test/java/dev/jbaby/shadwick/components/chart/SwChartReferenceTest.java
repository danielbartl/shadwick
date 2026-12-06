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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwChartReferenceTest {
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

    public static class ReferencePage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("Original", 20)));
            IModel<String> label = Model.of("Target");
            IModel<Integer> value = Model.of(40);
            var chart = new SwChart<>("chart", data, Row::name).addSeries(ChartSeries.bar("Value", Row::value))
                    .addReference(ChartReference.line(label, value));
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                label.setObject("Updated target");
                value.setObject(80);
                data.setObject(List.of(new Row("Updated data", 20)));
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    /** Bars of First 20 and Second 40. */
    private static SwChart<Row> chart() {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("First", 20), new Row("Second", 40))), Row::name)
                .addSeries(ChartSeries.bar("Value", Row::value));
    }

    /** Lines at 80 (outside) and 40 (the edge), bands from -10 to 20 (clipped) and 50 to 70 (outside), none extending the scale. */
    private static SwChart<Row> clipped(SwChart.Orientation orientation) {
        return chart().setOrientation(orientation)
                .addReference(ChartReference.line("Outside", 80).setExtendDomain(false))
                .addReference(ChartReference.line("Boundary", 40).setExtendDomain(false))
                .addReference(ChartReference.band("Clipped", -10, 20).setExtendDomain(false))
                .addReference(ChartReference.band("Outside range", 50, 70).setExtendDomain(false));
    }

    /** Horizontal rounded bars A 20 and B 40, a solid line at 20 and a band from 10 to 30, in their own colours. */
    private static SwChart<Row> horizontalGuides() {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("A", 20), new Row("B", 40))), Row::name)
                .setOrientation(SwChart.Orientation.HORIZONTAL)
                .addSeries(ChartSeries.bar("Value", Row::value).setBarRadius(5))
                .addReference(ChartReference.line("Middle", 20).setExtendDomain(false).setColor(3).setDashed(false))
                .addReference(ChartReference.band("Middle range", 10, 30).setExtendDomain(false).setColor(2).setFillOpacity(.2));
    }

    /** A 100% stack of A 40 and Other 20 in euros, a target at half and a band from a quarter to three quarters. */
    private static SwChart<Row> percentWithReferences(SwChart.Orientation orientation) {
        return new SwChart<>("chart", Model.ofList(List.of(new Row("A", 40))), Row::name)
                .addSeries(ChartSeries.bar("Value", Row::value).setStack("total"))
                .setStackMode(SwChart.StackMode.PERCENT).setOrientation(orientation)
                .setCurrency(Currency.getInstance("EUR"))
                .addReference(ChartReference.line("Target", .5))
                .addReference(ChartReference.band("Range", .25, .75))
                .addSeries(ChartSeries.<Row>bar("Other", row -> 20).setStack("total"));
    }

    private void render(SwChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTags(html(), tag -> Arrays.asList(Objects.toString(tag.getAttributes().get("class"), "").split(" ")).contains(css), false);
    }

    private static double number(TagTester tag, String key) {
        return Double.parseDouble(tag.getAttribute(key));
    }

    private static boolean vertical(SwChart.Orientation orientation) {
        return orientation == SwChart.Orientation.VERTICAL;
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

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenATargetAboveTheData_whenTheChartRenders_thenTheScaleExtendsToADashedLineAtTheEnd(SwChart.Orientation orientation) {
        // given
        var chart = chart().setOrientation(orientation).addReference(ChartReference.line("Target", 80));

        // when
        render(chart);

        // then
        var line = tags("sw-chart-reference-line").get(0);
        assertThat(number(line, vertical(orientation) ? "y1" : "x1")).isEqualTo(vertical(orientation) ? 0 : 1000);
        assertThat(line.getAttribute("stroke-dasharray")).isEqualTo("5 5");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenATarget_whenTheChartRenders_thenThePlotIsDescribedByAListOfReferenceValues(SwChart.Orientation orientation) {
        // given
        var chart = chart().setOrientation(orientation).addReference(ChartReference.line("Target", 80));

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-value")).extracting(TagTester::getValue).containsExactly("80");
        assertThat(tags("sw-chart-plot").get(0).getAttribute("aria-describedby")).endsWith("-references");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenATarget_whenTheChartRenders_thenTheTableHasOnlyTheData(SwChart.Orientation orientation) {
        // given
        var chart = chart().setOrientation(orientation).addReference(ChartReference.line("Target", 80));

        // when
        render(chart);

        // then
        assertThat(html()).contains("<th scope=\"row\">First</th><td>20</td>", "<th scope=\"row\">Second</th><td>40</td>")
                .doesNotContain("<th scope=\"col\">Target", "style=", "NaN", "Infinity");
    }

    @Test
    void givenABandBelowZero_whenTheChartRenders_thenTheScaleExtendsToBothEndsOfIt() {
        // given
        var chart = chart().addReference(ChartReference.band("Range", -20, 60));

        // when
        render(chart);

        // then
        var band = tags("sw-chart-reference-band").get(0);
        assertThat(number(band, "y")).isZero();
        assertThat(number(band, "height")).isEqualTo(240);
        assertThat(html()).contains("-20 – 60");
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenReferencesThatDoNotExtendTheScale_whenTheChartRenders_thenOnlyThoseInsideTheDataAreDrawn(SwChart.Orientation orientation) {
        // given
        int rows = vertical(orientation) ? 1 : 2;

        // when
        render(clipped(orientation));

        // then
        assertThat(tags("sw-chart-reference-line")).hasSize(rows);
        assertThat(tags("sw-chart-reference-band")).hasSize(rows);
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenABandPartlyOutsideTheData_whenTheChartRenders_thenItIsTrimmedToThePlot(SwChart.Orientation orientation) {
        // given
        var chart = clipped(orientation);

        // when
        render(chart);

        // then
        assertThat(number(tags("sw-chart-reference-band").get(0), vertical(orientation) ? "height" : "width"))
                .isEqualTo(vertical(orientation) ? 120 : 500);
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenReferencesOutsideTheData_whenTheChartRenders_thenTheyAreStillListed(SwChart.Orientation orientation) {
        // given
        var chart = clipped(orientation);

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-name")).extracting(TagTester::getValue).containsExactly("Outside", "Boundary", "Clipped", "Outside range");
    }

    @Test
    void givenASolidLineInAHorizontalChart_whenItRenders_thenTheLineRepeatsAcrossEachRow() {
        // given
        var chart = horizontalGuides();

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-line")).hasSize(2).allSatisfy(line -> {
            assertThat(number(line, "x1")).isEqualTo(500);
            assertThat(number(line, "y2")).isEqualTo(36);
            assertThat(line.getAttribute("stroke-dasharray")).isNull();
        });
    }

    @Test
    void givenABandWithAFillOpacityInAHorizontalChart_whenItRenders_thenTheBandRepeatsAcrossEachRow() {
        // given
        var chart = horizontalGuides();

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-band")).allSatisfy(band -> {
            assertThat(number(band, "x")).isEqualTo(250);
            assertThat(number(band, "width")).isEqualTo(500);
            assertThat(band.getAttribute("fill-opacity")).isEqualTo("0.2");
        });
    }

    @Test
    void givenRoundedBars_whenReferencesRender_thenBandsAreBehindTheBarsAndLinesAboveThemInTheirColours() {
        // given
        var chart = horizontalGuides();

        // when
        render(chart);

        // then
        assertThat(html().indexOf("sw-chart-reference-band")).isLessThan(html().indexOf("sw-chart-native-bars"));
        assertThat(html().indexOf("sw-chart-reference-overlay")).isGreaterThan(html().indexOf("sw-chart-native-bars"));
        assertThat(tags("sw-chart-reference-item")).allSatisfy(item -> assertThat(item.getAttribute("class")).contains("sw-chart-series-"));
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenAPercentChart_whenAReferenceOfAHalfRenders_thenItIsInTheMiddle(SwChart.Orientation orientation) {
        // given
        var chart = percentWithReferences(orientation);

        // when
        render(chart);

        // then
        assertThat(number(tags("sw-chart-reference-line").get(0), vertical(orientation) ? "y1" : "x1")).isEqualTo(vertical(orientation) ? 120 : 500);
    }

    @ParameterizedTest
    @EnumSource(SwChart.Orientation.class)
    void givenAPercentChartWithACurrency_whenReferencesRender_thenTheyArePercentagesAndTheTableKeepsTheAmounts(SwChart.Orientation orientation) {
        // given
        var chart = percentWithReferences(orientation);

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-value")).extracting(TagTester::getValue).containsExactly("50%", "25% – 75%");
        assertThat(html()).contains("<td>€40.00</td>", "<td>€20.00</td>");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.1", "1.01", "-1e-1000", "1.000000000000000000000000001"})
    void givenAPercentReferenceOutsideZeroToOne_whenTheChartRenders_thenItFailsEvenWhenItsDoubleWouldRoundInside(String value) {
        // given
        var chart = new SwChart<>("chart", Model.ofList(List.of(new Row("A", 1))), Row::name)
                .setStackMode(SwChart.StackMode.PERCENT).addSeries(ChartSeries.bar("Value", Row::value).setStack("total"))
                .addReference(ChartReference.line("Bad", new BigDecimal(value)).setExtendDomain(false));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Percent chart references must be between 0 and 1");
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenANonFiniteOrExcessiveReference_whenTheChartRenders_thenItFails(double value) {
        // given
        var chart = chart().addReference(ChartReference.line("Bad", value));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Reference values must be finite");
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 20})
    void givenABandWhoseUpperValueIsNotAboveItsLowerOne_whenTheChartRenders_thenItFails(int upper) {
        // given
        var chart = chart().addReference(ChartReference.band("Bad", 20, upper));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("lower value must be less than its upper value");
    }

    @Test
    void givenAReferenceWithABlankLabel_whenTheChartRenders_thenItFailsAskingForALabel() {
        // given
        var chart = chart().addReference(ChartReference.line(" ", 20));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("needs a label");
    }

    @Test
    void givenAReference_whenASixthColourIsSet_thenItIsRefused() {
        // given
        var reference = ChartReference.line("A", 1);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> reference.setColor(6));
    }

    @Test
    void givenABand_whenANanFillOpacityIsSet_thenItIsRefused() {
        // given
        var band = ChartReference.band("A", 1, 2);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> band.setFillOpacity(Double.NaN));
    }

    @Test
    void givenALine_whenAFillOpacityIsSet_thenItIsRefusedAsBandsOnly() {
        // given
        var line = ChartReference.line("A", 1);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> line.setFillOpacity(.5));
    }

    @Test
    void givenABand_whenItsDashingIsSet_thenItIsRefusedAsLinesOnly() {
        // given
        var band = ChartReference.band("A", 1, 2);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> band.setDashed(false));
    }

    @Test
    void givenAChartWithAReference_whenTheSameReferenceIsAddedAgain_thenItIsRefused() {
        // given
        var reference = ChartReference.line("A", 1);
        var chart = chart().addReference(reference);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.addReference(reference));
    }

    @Test
    void givenHiddenAndMissingReferenceValues_whenTheChartRenders_thenTheyHaveNoGuidesOrDescriptions() {
        // given
        var chart = chart().addReference(ChartReference.line("Hidden", Double.NaN).setVisible(false))
                .addReference(ChartReference.line("Missing", Model.<Number>of((Number) null)))
                .addReference(ChartReference.band("Incomplete", Model.of(10), Model.<Number>of((Number) null)));

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-references")).isEmpty();
        assertThat(tags("sw-chart-reference-line")).isEmpty();
        assertThat(tags("sw-chart-plot").get(0).getAttribute("aria-describedby")).doesNotContain("-references");
    }

    @Test
    void givenNoRows_whenAChartWithATargetRenders_thenTheTargetIsStillListed() {
        // given
        var chart = new SwChart<Row>("chart", Model.ofList(List.of()), Row::name)
                .addSeries(ChartSeries.bar("Value", Row::value)).addReference(ChartReference.line("Known target", 100));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display", "Known target", ">100</span>").doesNotContain("<svg");
    }

    @Test
    void givenHiddenAxesGridLegendAndTooltip_whenAChartWithATargetRenders_thenTheTargetIsDrawnAndListed() {
        // given
        var chart = chart().setShowGrid(false).setShowLegend(false).setShowXAxis(false).setShowYAxis(false)
                .setShowTooltip(false).addReference(ChartReference.line("Still a target", 30));

        // when
        render(chart);

        // then
        assertThat(tags("sw-chart-reference-line")).hasSize(1);
        assertThat(html()).contains("Still a target").doesNotContain("sw-chart-grid", "sw-chart-legend-content");
    }

    @Test
    void givenMarkupInALabelAndFormatAndCompactTicks_whenAReferenceRenders_thenItShowsTheEscapedOriginalNumbers() {
        // given
        var chart = chart().setAxisValueFormat(ValueFormat.COMPACT).setValueFormat((number, locale) -> "<" + number + ">")
                .addReference(ChartReference.band("<range>", new BigDecimal("1000.123456"), new BigDecimal("2000.654321")));

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;range&gt;", "&lt;1000.123456&gt; – &lt;2000.654321&gt;").doesNotContain("<range>", "<1000.123456>", "style=");
    }

    @ParameterizedTest
    @CsvSource({"de,Referenzwerte", "fr,Repères", "ja,基準値"})
    void givenALanguageAndACurrency_whenAReferenceRenders_thenTheListIsLabelledInThatLanguageAndTheValueIsAnAmount(String language, String label) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(chart().setCurrency(Currency.getInstance("EUR")).addReference(ChartReference.line("Target", 30)));

        // then
        assertThat(tags("sw-chart-references").get(0).getAttribute("aria-label")).isEqualTo(label);
        assertThat(tags("sw-chart-reference-value").get(0).getValue()).contains(Currency.getInstance("EUR").getSymbol(tester.getSession().getLocale()));
    }

    @Test
    void givenReferenceModels_whenAHorizontalChartRenders_thenEachIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var reference = ChartReference.line(counting("Target", reads, detaches), counting((Number) 30, reads, detaches));

        // when
        render(chart().setOrientation(SwChart.Orientation.HORIZONTAL).addReference(reference));

        // then
        assertThat(reads.get()).isEqualTo(2);
        assertThat(detaches.get()).isEqualTo(2);
    }

    @Test
    void givenAHiddenReferenceWithModels_whenTheChartRenders_thenTheyAreNotReadButDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var reference = ChartReference.line(counting("Target", reads, detaches), counting((Number) 30, reads, detaches)).setVisible(false);

        // when
        render(chart().addReference(reference));

        // then
        assertThat(reads.get()).isZero();
        assertThat(detaches.get()).isEqualTo(2);
    }

    @Test
    void givenARestoredPage_whenTheReferenceAndDataChangeOverAjax_thenTheChartShowsTheNewLabelAndPosition() {
        // given
        tester.startPage(ReferencePage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "Updated target", ">80</span>", "Updated data").doesNotContain("<redirect");
        assertThat(number(tags("sw-chart-reference-line").get(0), "y1")).isZero();
    }
}

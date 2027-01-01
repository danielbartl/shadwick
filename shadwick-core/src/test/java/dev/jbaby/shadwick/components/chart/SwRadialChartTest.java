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
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwRadialChartTest {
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

    public static class RadialPage extends WebPage implements IMarkupResourceStreamProvider {
        @Override
        protected void onInitialize() {
            super.onInitialize();
            IModel<List<Row>> data = Model.ofList(List.of(new Row("A", 50), new Row("B", 60), new Row("C", 70)));
            IModel<Integer> maximum = Model.of(100);
            IModel<String> label = Model.of("Current");
            var chart = new SwRadialChart<>("chart", data, Row::name, Row::value).setValueHeader(label).setMaximum(maximum);
            add(chart);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                data.setObject(List.of(new Row("New category", 90), new Row("Second", 110)));
                maximum.setObject(120);
                label.setObject("Latest");
                chart.setRounded(true).setSweepAngle(270).setColor(row -> 4);
                target.add(chart);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='chart'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    /** Rings of these rows on a scale up to 100. */
    private static SwRadialChart<Row> chart(List<Row> rows) {
        return new SwRadialChart<>("chart", Model.ofList(rows), Row::name, Row::value).setMaximum(100);
    }

    /** Delivery 75, Quality 50 and Research 100. */
    private static List<Row> rows() {
        return List.of(new Row("Delivery", 75), new Row("Quality", 50), new Row("Research", 100));
    }

    /** Observed 40, Zero 0, Unknown missing and Observed again 70. */
    private static SwRadialChart<Row> withGaps() {
        return chart(List.of(new Row("Observed", 40), new Row("Zero", 0), new Row("Unknown", null), new Row("Observed", 70)));
    }

    /** Values below the smallest double: 1e-1000 and half of it. */
    private static List<Row> tiny() {
        return List.of(new Row("Tiny", new BigDecimal("1e-1000")), new Row("Half", new BigDecimal("5e-1001")));
    }

    /** The rings, with Quality in colour 5, and no tracks, legend or tooltip. */
    private static SwRadialChart<Row> qualityHighlighted() {
        return chart(rows()).setColor(row -> row.name.equals("Quality") ? 5 : 0).setShowTracks(false).setShowLegend(false).setShowTooltip(false);
    }

    private void render(SwRadialChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTags(html(), tag -> {
            CharSequence classes = tag.getAttribute("class");
            return classes != null && Arrays.asList(classes.toString().split(" ")).contains(css);
        }, false);
    }

    private TagTester ring(int index) {
        return TagTester.createTagsByAttribute(html(), "data-ring", Integer.toString(index), false).get(0);
    }

    private TagTester bar(int index) {
        return TagTester.createTagsByAttribute(ring(index).getValue(), "class", "sw-radial-bar", false).get(0);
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

    private static Named<Supplier<SwRadialChart<Row>>> named(String name, Supplier<SwRadialChart<Row>> chart) {
        return Named.of(name, chart);
    }

    private static Named<Consumer<SwRadialChart<Row>>> setting(String name, Consumer<SwRadialChart<Row>> setter) {
        return Named.of(name, setter);
    }

    static Stream<Arguments> invalidCharts() {
        return Stream.of(
                Arguments.of(named("a blank title", () -> chart(rows()).setTitle(" ")), "needs a title"),
                Arguments.of(named("a blank category header", () -> chart(rows()).setCategoryHeader(" ")), "category header"),
                Arguments.of(named("a blank value header", () -> chart(rows()).setValueHeader(" ")), "value header"),
                Arguments.of(named("a category with a blank label", () -> chart(List.of(new Row(" ", 30)))), "category needs a label"),
                Arguments.of(named("a missing maximum", () -> chart(rows()).setMaximum(Model.<Number>of((Number) null))), "maximum must be positive"),
                Arguments.of(named("a zero maximum", () -> chart(rows()).setMaximum(0)), "maximum must be positive"),
                Arguments.of(named("a tiny negative decimal", () -> chart(List.of(new Row("Negative", new BigDecimal("-1e-1000"))))), "nonnegative"),
                Arguments.of(named("a decimal just above the maximum", () -> chart(List.of(new Row("Above", new BigDecimal("1.0000000000000000001"))))
                        .setMaximum(1)), "must not exceed the configured maximum"),
                Arguments.of(named("a sixth colour", () -> chart(rows()).setColor(row -> 6)), "color must be between 0 and 5"));
    }

    static Stream<Named<Consumer<SwRadialChart<Row>>>> invalidGeometry() {
        return Stream.of(setting("a start angle over 360", chart -> chart.setStartAngle(361)),
                setting("a NaN start angle", chart -> chart.setStartAngle(Double.NaN)),
                setting("a zero sweep", chart -> chart.setSweepAngle(0)),
                setting("a sweep over 360", chart -> chart.setSweepAngle(361)),
                setting("a NaN sweep", chart -> chart.setSweepAngle(Double.NaN)),
                setting("an inner radius of .9", chart -> chart.setInnerRadius(.9)),
                setting("a negative inner radius", chart -> chart.setInnerRadius(-.1)),
                setting("a gap of .9", chart -> chart.setGap(.9)),
                setting("a negative gap", chart -> chart.setGap(-.1)));
    }

    @Test
    void givenAHalfAndAFullValueWithoutInnerRadiusOrGap_whenTheRingsRender_thenTheirArcsAreOnTheSharedScaleAndAFullCircleIsTwoArcs() {
        // given
        var chart = chart(List.of(new Row("Half", 50), new Row("Full", 100))).setInnerRadius(0).setGap(0);

        // when
        render(chart);

        // then
        assertThat(bar(0).getAttribute("d")).isEqualTo("M160,58 A102,102 0 0 1 262,160 A102,102 0 0 1 160,262");
        assertThat(bar(1).getAttribute("d")).isEqualTo("M160,126 A34,34 0 0 1 160,194 A34,34 0 0 1 160,126");
        assertThat(bar(0).getAttribute("stroke-width")).isEqualTo("68");
    }

    @Test
    void givenTwoRings_whenTheyRender_thenEachHasATrackHitAreaNameTooltipAndTheScale() {
        // given
        var chart = chart(List.of(new Row("Half", 50), new Row("Full", 100))).setInnerRadius(0).setGap(0);

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-track")).hasSize(2);
        assertThat(tags("sw-radial-hit")).hasSize(2);
        assertThat(tags("sw-radial-name")).extracting(TagTester::getValue).containsExactly("Half", "Full");
        assertThat(html()).contains("Scale: 0 – 100", "Half; Value: 50", "data-orientation=\"radial\"").doesNotContain("NaN", "Infinity", "style=", "tfoot");
    }

    @Test
    void givenAHalfSweepStartingAtThreeOClockWithRoundedEnds_whenTheRingRenders_thenBarTrackAndHitAreaFollowIt() {
        // given
        var chart = chart(List.of(new Row("Half", 50))).setInnerRadius(0).setGap(.5).setStartAngle(0).setSweepAngle(180).setRounded(true);

        // when
        render(chart);

        // then
        assertThat(bar(0).getAttribute("d")).isEqualTo("M228,160 A68,68 0 0 1 208.08326,208.08326 A68,68 0 0 1 160,228");
        assertThat(bar(0).getAttribute("stroke-width")).isEqualTo("68");
        assertThat(bar(0).getAttribute("stroke-linecap")).isEqualTo("round");
        assertThat(tags("sw-radial-track").get(0).getAttribute("d")).endsWith("92,160");
        assertThat(tags("sw-radial-hit").get(0).getAttribute("stroke-width")).isEqualTo("136");
    }

    @Test
    void givenAZeroAndAMissingRow_whenTheRingsRender_thenTheyHaveTracksButNoBars() {
        // given
        var chart = withGaps();

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-bar")).hasSize(2);
        assertThat(tags("sw-radial-track")).hasSize(4);
        assertThat(tags("sw-radial-hit")).hasSize(4);
    }

    @Test
    void givenAZeroAndAMissingRow_whenTheRingsRender_thenEveryRowKeepsItsPlaceColourAndExactCell() {
        // given
        var chart = withGaps();

        // when
        render(chart);

        // then
        assertThat(ring(3).getAttribute("class")).isEqualTo("sw-chart-series-4");
        assertThat(tags("sw-radial-name")).extracting(TagTester::getValue).containsExactly("Observed", "Zero", "Unknown", "Observed");
        assertThat(html()).contains("Unknown; Value: Not measured", "data-tooltip-value=\"Not measured\"", "<td data-color=\"sw-chart-series-2\">0</td>");
    }

    @Test
    void givenAutomaticScaling_whenTheRingsRender_thenTheScaleRunsFromZeroToARoundNumber() {
        // given
        var chart = chart(rows()).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-scale").get(0).getValue()).isEqualTo("Scale: 0 – 100");
    }

    @Test
    void givenAMaximumModel_whenTheRingsRender_thenTheScaleRunsToItAndTheTableKeepsTheValues() {
        // given
        var chart = chart(rows()).setMaximum(Model.of(200));

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-scale").get(0).getValue()).isEqualTo("Scale: 0 – 200");
        assertThat(html()).contains(">75</td>");
    }

    @Test
    void givenARenderedChartWhoseMaximumModelDropsBelowAValue_whenItRendersAgain_thenItFailsRatherThanClamping() {
        // given
        IModel<Number> maximum = Model.of(200);
        var chart = chart(rows()).setMaximum(maximum);
        render(chart);
        maximum.setObject(50);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("must not exceed the configured maximum");
    }

    @Test
    void givenDecimalsBelowTheDoubleRangeAndAutomaticScaling_whenTheRingsRender_thenTheyAreShownExactly() {
        // given
        var chart = chart(tiny()).setAutoScale().setValueFormat((n, locale) -> n.toString());

        // when
        render(chart);

        // then
        assertThat(html()).contains("1E-1000", "5E-1001").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenDecimalsBelowTheDoubleRange_whenTheMaximumIsTwiceTheLargest_thenItsRingIsShorterThanOnAnAutomaticScale() {
        // given
        render(chart(tiny()).setAutoScale());
        String automatic = bar(0).getAttribute("d");

        // when
        render(chart(tiny()).setMaximum(new BigDecimal("2e-1000")));

        // then
        assertThat(bar(0).getAttribute("d")).isNotEqualTo(automatic);
    }

    @Test
    void givenOnlyZeroAndAutomaticScaling_whenTheRingsRender_thenItIsMeasuredWithATrackAndNoBar() {
        // given
        var chart = chart(List.of(new Row("Zero", 0))).setAutoScale();

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-bar")).isEmpty();
        assertThat(tags("sw-radial-track")).hasSize(1);
        assertThat(html()).contains("Scale: 0 – 1").doesNotContain("No measurements");
    }

    @Test
    void givenOnlyAMissingValue_whenTheRingsRender_thenItSaysThereIsNothingToPlotAndKeepsTheTable() {
        // given
        var chart = chart(List.of(new Row("Unknown", null)));

        // when
        render(chart);

        // then
        assertThat(html()).contains("No measurements to plot", "<table", "data-tooltip-value=\"Not measured\"").doesNotContain("sw-radial-plot");
    }

    @Test
    void givenNoRows_whenTheRingsRender_thenItSaysThereIsNoDataWithoutATableOrPlot() {
        // given
        var chart = chart(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display").doesNotContain("sw-radial-plot", "<table");
    }

    @Test
    void givenAModelWithoutRows_whenTheRingsRender_thenItSaysThereIsNoData() {
        // given
        var chart = new SwRadialChart<Row>("chart", Model.ofList(null), Row::name, Row::value);

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display");
    }

    @Test
    void givenAColourPerRow_whenTheRingsRender_thenThatRowHasItsColourInTheRingAndTheTable() {
        // given
        var chart = qualityHighlighted();

        // when
        render(chart);

        // then
        assertThat(ring(1).getAttribute("class")).isEqualTo("sw-chart-series-5");
        assertThat(html()).contains("data-color=\"sw-chart-series-5\"");
    }

    @Test
    void givenHiddenTracksLegendAndTooltip_whenTheRingsRender_thenTheBarsAndTableStay() {
        // given
        var chart = qualityHighlighted();

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-track")).isEmpty();
        assertThat(tags("sw-radial-legend")).isEmpty();
        assertThat(tags("sw-radial-bar")).hasSize(3);
        assertThat(html()).contains("data-tooltip=\"false\"", "<table").doesNotContain("Use arrow keys");
    }

    @Test
    void givenAColourPerRowThatIsCleared_whenTheRingsRender_thenEachRowHasThePaletteColourOfItsPlace() {
        // given
        var chart = qualityHighlighted().setColor(null);

        // when
        render(chart);

        // then
        assertThat(ring(1).getAttribute("class")).isEqualTo("sw-chart-series-2");
    }

    @Test
    void givenMarkupInTextsAndAFormat_whenTheRingsRender_thenTheFormatGetsTheOriginalNumberAndEverythingIsEscaped() {
        // given
        var chart = chart(List.of(new Row("<img src=x>", new BigDecimal("0.123456789123456789"))))
                .setTitle("<Title>").setCategoryHeader("<Category>").setValueHeader("<Value>").setMaximum(1).setValueFormat((n, locale) -> "<" + n + ">");

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;img", "&lt;Title&gt;", "&lt;Category&gt;", "&lt;Value&gt;", "&lt;0.123456789123456789&gt;")
                .doesNotContain("<img", "<Title>", "style=");
    }

    @Test
    void givenAFormatReturningNothing_whenTheRingsRender_thenTheBarsAreDrawnWithoutTooltipValues() {
        // given
        var chart = chart(rows()).setValueFormat((n, locale) -> "");

        // when
        render(chart);

        // then
        assertThat(tags("sw-radial-bar")).hasSize(3);
        assertThat(html()).doesNotContain("data-tooltip-value=");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenANegativeNonFiniteOrExcessiveValue_whenTheRingsRender_thenItFails(double value) {
        // given
        var chart = chart(List.of(new Row("Bad", value)));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("Radial values must be finite, nonnegative");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenANegativeNonFiniteOrExcessiveMaximum_whenTheRingsRender_thenItFails(double value) {
        // given
        var chart = chart(rows()).setMaximum(value);

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("finite, nonnegative");
    }

    @ParameterizedTest
    @MethodSource("invalidCharts")
    void givenAnInvalidLabelMaximumValueOrColour_whenTheRingsRender_thenItFails(Supplier<SwRadialChart<Row>> chart, String message) {
        // given
        var invalid = chart.get();

        // when / then
        assertThatThrownBy(() -> render(invalid)).hasStackTraceContaining(message);
    }

    @ParameterizedTest
    @MethodSource("invalidGeometry")
    void givenARadialChart_whenAnAngleRadiusOrGapOutOfRangeIsSet_thenItIsRefused(Consumer<SwRadialChart<Row>> setter) {
        // given
        var chart = chart(rows());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> setter.accept(chart));
    }

    @ParameterizedTest
    @CsvSource({"de,Kategorien,Skala,Nicht gemessen", "fr,Catégories,Échelle,Non mesuré", "ja,項目,目盛,未測定"})
    void givenALanguageAndEuros_whenTheRingsRender_thenTheirTextsAndAmountsAreInThatLanguage(String language, String legend, String scale, String missing) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(chart(List.of(new Row("A", 20), new Row("B", null))).setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(tags("sw-radial-legend").get(0).getAttribute("aria-label")).isEqualTo(legend);
        assertThat(tags("sw-radial-scale").get(0).getValue()).contains(scale, Currency.getInstance("EUR").getSymbol(tester.getSession().getLocale()));
        assertThat(html()).contains(missing);
    }

    @Test
    void givenModelsForDataTextsAndMaximum_whenTheRingsRender_thenEachExtractorIsCalledOncePerRowAndAllModelsDetach() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger categories = new AtomicInteger();
        AtomicInteger values = new AtomicInteger();
        AtomicInteger colors = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<String> text = counting("Caption", new AtomicInteger(), detaches);
        var chart = new SwRadialChart<>("chart", counting(rows(), loads, detaches), row -> {
            categories.incrementAndGet();
            return row.name;
        }, row -> {
            values.incrementAndGet();
            return row.value;
        }).setTitle(text).setCategoryHeader(text).setValueHeader(text).setMaximum(counting((Number) 100, new AtomicInteger(), detaches))
                .setColor(row -> {
                    colors.incrementAndGet();
                    return 3;
                });

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(categories.get()).isEqualTo(3);
        assertThat(values.get()).isEqualTo(3);
        assertThat(colors.get()).isEqualTo(3);
        assertThat(detaches.get()).isEqualTo(5);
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
    void givenARestoredPage_whenTheReportAndAppearanceChangeOverAjax_thenTheRingsShowThem() {
        // given
        tester.startPage(RadialPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component", "Latest", "Scale: 0 – 120", "sw-chart-series-4", "New category", "stroke-linecap=\"round\"")
                .doesNotContain("<redirect");
        assertThat(tags("sw-radial-hit")).hasSize(2);
    }

    @Test
    void givenIntegers_whenTheRingsRender_thenTheirScaleEndsAtTheWholeNumberItNames() {
        // given
        // 1.1 would put the end of a scale with fractions at 1.5
        var rows = List.of(new Row("A", 1.1));
        render(chart(rows).setMaximum(2).setValueFormat(ValueFormat.INTEGER));
        String ofTwo = bar(0).getAttribute("d");

        // when
        render(chart(rows).setAutoScale().setValueFormat(ValueFormat.INTEGER));

        // then
        assertThat(tags("sw-radial-scale").get(0).getValue()).isEqualTo("Scale: 0 – 2");
        assertThat(bar(0).getAttribute("d")).isEqualTo(ofTwo);
    }
}

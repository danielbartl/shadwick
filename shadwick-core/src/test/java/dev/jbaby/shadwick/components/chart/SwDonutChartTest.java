package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class SwDonutChartTest {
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

    private static SwDonutChart<Row> chart(List<Row> rows) {
        return new SwDonutChart<>("chart", Model.ofList(rows), Row::name, Row::value);
    }

    /** North 75 and South 25. */
    private static SwDonutChart<Row> regions() {
        return chart(List.of(new Row("North", 75), new Row("South", 25))).setTitle("Regions");
    }

    private void render(SwDonutChart<Row> chart) {
        tester.startComponentInPage(chart);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<String> values(String css) {
        return TagTester.createTagsByAttribute(html(), "class", css, false).stream().map(TagTester::getValue).toList();
    }

    private List<TagTester> segments() {
        return TagTester.createTagsByAttribute(html(), "cx", "120", false).stream()
                .filter(tag -> tag.getAttribute("class").startsWith("sw-donut-segment")).toList();
    }

    private double dash(int segment) {
        return Double.parseDouble(segments().get(segment).getAttribute("stroke-dasharray").split(" ")[0]);
    }

    /** A model of A 1 and B 2 counting its loads and detaches. */
    private static IModel<List<Row>> countingRows(AtomicInteger loads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<Row> getObject() {
                loads.incrementAndGet();
                return List.of(new Row("A", 1), new Row("B", 2));
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static IModel<String> countingText(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                return "Custom";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @Test
    void givenTwoRegions_whenTheDonutRenders_thenItHasASegmentAndAShareForEachAndTheExactTotal() {
        // given
        SwDonutChart<Row> chart = regions();

        // when
        render(chart);

        // then
        assertThat(segments()).hasSize(2);
        assertThat(values("sw-donut-share")).containsExactly("75%", "25%");
        assertThat(values("sw-donut-total")).containsExactly("100");
    }

    @Test
    void givenTwoRegions_whenTheDonutRenders_thenEachDashFitsItsShareLessAGapAndTheOffsetsKeepThemApart() {
        // given
        SwDonutChart<Row> chart = regions();

        // when
        render(chart);

        // then
        assertThat(dash(0)).isCloseTo(74.4, within(.000001));
        assertThat(dash(1)).isCloseTo(24.4, within(.000001));
        assertThat(Double.parseDouble(segments().get(1).getAttribute("stroke-dashoffset"))).isCloseTo(-75.3, within(.000001));
    }

    @Test
    void givenTwoRegions_whenTheDonutRenders_thenItHasAFocusableDataTableWithATotalRowAndNoStylesOrInvalidNumbers() {
        // given
        SwDonutChart<Row> chart = regions();

        // when
        render(chart);

        // then
        assertThat(html()).contains("<tfoot>", "scope=\"row\"", "View data", "tabindex=\"0\"", "role=\"region\"")
                .doesNotContain("style=", "NaN", "Infinity");
    }

    @Test
    void givenSevenParts_whenTheDonutRenders_thenTheLargestKeepTheirOrderTheRestAreOtherAndTheTableKeepsEveryRow() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Small", 1), new Row("North", 40), new Row("South", 25),
                new Row("East", 15), new Row("West", 10), new Row("Island", 4), new Row("Overseas", 5)));

        // when
        render(chart);

        // then
        assertThat(values("sw-donut-name")).containsExactly("North", "South", "East", "West", "Other");
        assertThat(values("sw-donut-value")).containsExactly("40", "25", "15", "10", "10");
        assertThat(html()).contains("<th scope=\"row\">Small</th>", "<th scope=\"row\">Island</th>", "<th scope=\"row\">Overseas</th>");
        assertThat(segments()).hasSize(5);
    }

    @Test
    void givenEqualRowsAndThreeSegments_whenTheDonutRenders_thenTheFirstOfTheTiesIsKeptAndEachRowCountsOnce() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Large", 50), new Row("Same", 10), new Row("Same", 10),
                new Row("Same", 10), new Row("Small", 5))).setMaxSegments(3);

        // when
        render(chart);

        // then
        assertThat(values("sw-donut-name")).containsExactly("Large", "Same", "Other");
        assertThat(values("sw-donut-value")).containsExactly("50", "10", "25");
        assertThat(values("sw-donut-total")).containsExactly("85");
    }

    @Test
    void givenGroupingTurnedOff_whenTheDonutRendersMorePartsThanSegments_thenEachPartHasItsSegment() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("A", 5), new Row("B", 4), new Row("C", 3))).setMaxSegments(2).setGroupSmallSegments(false);

        // when
        render(chart);

        // then
        assertThat(segments()).hasSize(3);
        assertThat(values("sw-donut-name")).doesNotContain("Other");
    }

    @Test
    void givenASinglePart_whenTheDonutRenders_thenItIsAFullRing() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Only", 9)));

        // when
        render(chart);

        // then
        assertThat(segments().get(0).getAttribute("stroke-dasharray")).isEqualTo("100.0 0");
        assertThat(values("sw-donut-share")).containsExactly("100%");
    }

    @Test
    void givenAMissingAndAZeroValue_whenTheDonutRenders_thenNeitherIsASliceAndTheTableTellsThemApart() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Missing", null), new Row("Zero", 0), new Row("Actual", 2)));

        // when
        render(chart);

        // then
        assertThat(segments()).hasSize(1);
        assertThat(html()).contains("<th scope=\"row\">Missing</th><td></td><td></td>", "<th scope=\"row\">Zero</th><td>0</td><td>0%</td>");
    }

    @Test
    void givenOnlyMissingAndZeroValues_whenTheDonutRenders_thenItShowsAnEmptyTrackSayingThereAreNoPositiveValues() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Missing", null), new Row("Zero", 0)));

        // when
        render(chart);

        // then
        assertThat(segments()).isEmpty();
        assertThat(html()).contains("No positive values", "sw-donut-track").doesNotContain("NaN", "Infinity");
    }

    @Test
    void givenNoRows_whenTheDonutRenders_thenItSaysThereIsNoDataWithoutADrawing() {
        // given
        SwDonutChart<Row> chart = chart(List.of());

        // when
        render(chart);

        // then
        assertThat(html()).contains("No data to display.").doesNotContain("<svg");
    }

    @Test
    void givenDecimalEuroAmounts_whenTheDonutRenders_thenTheTotalIsExact() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("A", new BigDecimal("0.10")), new Row("B", new BigDecimal("0.20"))))
                .setCurrency(Currency.getInstance("EUR"));

        // when
        render(chart);

        // then
        assertThat(values("sw-donut-total")).containsExactly("€0.30");
    }

    @Test
    void givenLargeIntegers_whenTheDonutRenders_thenTheTotalIsExact() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("A", 9007199254740993L), new Row("B", 2L)));

        // when
        render(chart);

        // then
        assertThat(values("sw-donut-total")).containsExactly("9,007,199,254,740,995");
    }

    @Test
    void givenVerySmallPositiveNumbers_whenTheDonutRenders_thenTheirSharesAreCorrect() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("A", new BigDecimal("1e-1000")), new Row("B", new BigDecimal("1e-1000"))));

        // when
        render(chart);

        // then
        assertThat(values("sw-donut-share")).containsExactly("50%", "50%");
        assertThat(segments()).hasSize(2);
        assertThat(html()).doesNotContain("NaN", "Infinity");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, 1e101})
    void givenAnAmountThatIsNegativeNotFiniteOrTooLarge_whenTheDonutRenders_thenItFailsInsteadOfChangingTheData(double number) {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Bad", number)));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("finite, nonnegative and at most 1e100");
    }

    @Test
    void givenATinyNegativeDecimal_whenTheDonutRenders_thenItFailsRatherThanHidingBehindUnderflow() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("Bad", new BigDecimal("-1e-1000"))));

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("nonnegative");
    }

    @Test
    void givenADonut_whenOneSegmentIsAllowed_thenItIsRefused() {
        // given
        SwDonutChart<Row> chart = chart(List.of());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> chart.setMaxSegments(1));
    }

    @Test
    void givenABlankTitle_whenTheDonutRenders_thenItFailsAskingForAnAccessibleName() {
        // given
        SwDonutChart<Row> chart = chart(List.of()).setTitle(" ");

        // when / then
        assertThatThrownBy(() -> render(chart)).hasStackTraceContaining("accessible name");
    }

    @Test
    void givenMarkupInLabelsAndCustomNumbers_whenTheDonutRenders_thenItIsEscapedEverywhere() {
        // given
        SwDonutChart<Row> chart = chart(List.of(new Row("<img src=x onerror=alert(1)>", 1)))
                .setTitle("<Title>").setTotalLabel("<Total>").setValueHeader("<Value>").setValueFormat((n, l) -> "<Number>");

        // when
        render(chart);

        // then
        assertThat(html()).contains("&lt;img", "&lt;Title&gt;", "&lt;Total&gt;", "&lt;Value&gt;", "&lt;Number&gt;").doesNotContain("<img", "style=");
    }

    @ParameterizedTest
    @CsvSource({"de,Sonstige,Gesamt,Anteil", "hr,Ostalo,Ukupno,Udio", "ja,その他,合計,割合"})
    void givenALanguage_whenAGroupedEuroDonutRenders_thenTheGroupHeadersAndCurrencyAreInIt(String language, String other, String total, String share) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));
        SwDonutChart<Row> chart = chart(List.of(new Row("A", 1), new Row("B", 2), new Row("C", 3))).setMaxSegments(2).setCurrency(Currency.getInstance("EUR"));

        // when
        render(chart);

        // then
        assertThat(html()).contains(other, total, share, Currency.getInstance("EUR").getSymbol(tester.getSession().getLocale()));
    }

    @Test
    void givenAGermanSession_whenAEuroDonutRenders_thenTheTotalIsAGermanAmount() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        render(chart(List.of(new Row("A", 1), new Row("B", 2), new Row("C", 3))).setMaxSegments(2).setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(values("sw-donut-total").get(0)).contains("6,00");
    }

    @Test
    void givenModelsForTheDataAndTexts_whenTheDonutRenders_thenTheDataIsReadOnceEachValueOnceAndEveryModelDetaches() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<String> text = countingText(detaches);
        SwDonutChart<Row> chart = new SwDonutChart<>("chart", countingRows(loads, detaches), Row::name, row -> {
            reads.incrementAndGet();
            return row.value();
        }).setTitle(text).setCategoryHeader(text).setValueHeader(text).setTotalLabel(text);

        // when
        render(chart);

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(reads.get()).isEqualTo(2);
        assertThat(detaches.get()).isGreaterThanOrEqualTo(5);
    }

    @Test
    void givenNoLegendAndNoTooltip_whenTheDonutRenders_thenItHasNoTooltipOrKeyboardHint() {
        // given
        SwDonutChart<Row> chart = regions().setShowLegend(false).setShowTooltip(false);

        // when
        render(chart);

        // then
        assertThat(html()).contains("data-tooltip=\"false\"").doesNotContain("Use the arrow keys");
    }
}

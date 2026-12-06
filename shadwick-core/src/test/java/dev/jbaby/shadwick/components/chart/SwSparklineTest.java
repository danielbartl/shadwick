package dev.jbaby.shadwick.components.chart;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwSparklineTest {
    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private void render(List<? extends Number> values) {
        render(new SwSparkline("trend", Model.ofList(values)));
    }

    private void render(SwSparkline spark) {
        tester.startComponentInPage(spark, Markup.of("<span wicket:id='trend'></span>"));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String css) {
        return TagTester.createTagsByAttribute(html(), "class", css, false);
    }

    private TagTester lastPoint() {
        return tags("sw-sparkline-last").get(0);
    }

    /** A number that counts how often its value is read. */
    static class CountedNumber extends Number {
        private final AtomicInteger reads;

        CountedNumber(AtomicInteger reads) {
            this.reads = reads;
        }

        @Override
        public int intValue() {
            return 1;
        }

        @Override
        public long longValue() {
            return 1;
        }

        @Override
        public float floatValue() {
            return 1;
        }

        @Override
        public double doubleValue() {
            reads.incrementAndGet();
            return 1;
        }
    }

    /** Two counted numbers, counting the model's loads and detaches. */
    private static IModel<List<Number>> counting(AtomicInteger loads, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<Number> getObject() {
                loads.incrementAndGet();
                return List.of(new CountedNumber(reads), new CountedNumber(reads));
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    static Stream<Named<List<Integer>>> noTrends() {
        return Stream.of(Named.of("no values", List.of()), Named.of("only missing values", Arrays.asList(null, null)),
                Named.of("no list", null));
    }

    @Test
    void whenASparklineRenders_thenItIsADecorativeNativeSvgWithoutStylesOrFocus() {
        // when
        render(Arrays.asList(3, 5, 4, 8, null));

        // then
        assertThat(html()).contains("aria-hidden=\"true\"", "sw-sparkline", "focusable=\"false\"").doesNotContain("style=", "tabindex");
    }

    @Test
    void givenValuesEndingInAMissingOne_whenTheSparklineRenders_thenOneLineEndsAtTheLastKnownPointWhichIsMarked() {
        // given
        List<Integer> values = Arrays.asList(3, 5, 4, 8, null);

        // when
        render(values);

        // then
        assertThat(tags("sw-sparkline-line")).hasSize(1);
        assertThat(lastPoint().getAttribute("cx")).isEqualTo("75.0%");
        assertThat(lastPoint().getAttribute("cy")).isEqualTo("3.0");
    }

    @Test
    void givenAMissingValueInTheMiddleAndAFill_whenTheSparklineRenders_thenLineAndAreaSplitWithoutShiftingPositions() {
        // given
        SwSparkline spark = new SwSparkline("trend", Model.ofList(Arrays.asList(1, 2, null, 3, 4))).setFilled(true);

        // when
        render(spark);

        // then
        assertThat(tags("sw-sparkline-line")).hasSize(2);
        assertThat(tags("sw-sparkline-area")).hasSize(2);
        assertThat(tags("sw-sparkline-line").get(0).getAttribute("points")).startsWith("0,29.0 ");
        assertThat(tags("sw-sparkline-line").get(1).getAttribute("points")).startsWith("75.0,");
    }

    @Test
    void givenIsolatedValues_whenTheSparklineRenders_thenTheyArePointsInsteadOfLines() {
        // given
        List<Integer> values = Arrays.asList(1, null, 3);

        // when
        render(values);

        // then
        assertThat(tags("sw-sparkline-line")).isEmpty();
        assertThat(tags("sw-sparkline-point")).hasSize(1);
        assertThat(tags("sw-sparkline-last")).hasSize(1);
    }

    @Test
    void givenAFlatNegativeTrend_whenTheSparklineRenders_thenTheLastPointIsInTheMiddle() {
        // given
        List<Integer> values = List.of(-4, -4);

        // when
        render(values);

        // then
        assertThat(lastPoint().getAttribute("cy")).isEqualTo("16.0");
    }

    @Test
    void givenASingleValue_whenTheSparklineRenders_thenItsPointIsCentred() {
        // given
        List<Integer> values = List.of(8);

        // when
        render(values);

        // then
        assertThat(lastPoint().getAttribute("cx")).isEqualTo("50.0%");
    }

    @Test
    void givenATinyRangeAroundZero_whenTheSparklineRenders_thenItsGeometryIsFinite() {
        // given
        List<Double> values = List.of(-Double.MIN_VALUE, 0.0, Double.MIN_VALUE);

        // when
        render(values);

        // then
        assertThat(html()).doesNotContain("NaN", "Infinity");
        assertThat(lastPoint().getAttribute("cy")).isEqualTo("3.0");
    }

    @ParameterizedTest
    @MethodSource("noTrends")
    void givenNoKnownValue_whenTheSparklineRenders_thenNoTrendIsInvented(List<Integer> values) {
        // given
        SwSparkline spark = new SwSparkline("trend", Model.ofList(values));

        // when
        render(spark);

        // then
        assertThat(html()).doesNotContain("<svg");
    }

    @Test
    void givenAColourAFillAndNoLastPoint_whenTheSparklineRenders_thenItIsAccentedAndFilledWithoutAnEndpoint() {
        // given
        SwSparkline spark = new SwSparkline("trend", Model.ofList(List.of(2, 3))).setColor(4).setFilled(true).setShowLastPoint(false);

        // when
        render(spark);

        // then
        assertThat(html()).contains("sw-chart-series-4", "sw-sparkline-area").doesNotContain("sw-sparkline-last");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void givenASparkline_whenAColourOutsideOneToFiveIsSet_thenItIsRefused(int colour) {
        // given
        SwSparkline spark = new SwSparkline("trend", Model.ofList(List.of()));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> spark.setColor(colour));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, -1e101, 1e101})
    void givenAValueThatIsntFiniteOrTooLarge_whenTheSparklineRenders_thenItFailsSayingWhatIsAllowed(double number) {
        // given
        List<Double> values = List.of(1.0, number);

        // when / then
        assertThatThrownBy(() -> render(values)).hasStackTraceContaining("finite, with magnitude at most 1e100");
    }

    @Test
    void givenAValuesModel_whenTheSparklineRenders_thenTheModelAndEachNumberAreReadOnceAndTheModelIsDetached() {
        // given
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();

        // when
        render(new SwSparkline("trend", counting(loads, reads, detaches)));

        // then
        assertThat(loads.get()).isEqualTo(1);
        assertThat(reads.get()).isEqualTo(2);
        assertThat(detaches.get()).isPositive();
    }
}

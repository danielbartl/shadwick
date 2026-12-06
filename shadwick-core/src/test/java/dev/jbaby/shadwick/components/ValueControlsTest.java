package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.*;
import org.apache.wicket.Component;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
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

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValueControlsTest {
    private WicketTester tester;

    @BeforeEach
    void setup() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void cleanup() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester tag() {
        return tester.getTagByWicketId("value");
    }

    private void progress(SwProgress value) {
        tester.startComponentInPage(value, Markup.of("<progress wicket:id='value' aria-label='Task'></progress>"));
    }

    private void meter(SwMeter value) {
        tester.startComponentInPage(value, Markup.of("<meter wicket:id='value' aria-label='Storage'></meter>"));
    }

    private void ring(SwRadialProgress value) {
        tester.startComponentInPage(value, Markup.of("<div wicket:id='value' aria-label='Task'></div>"));
    }

    private void rating(SwRating value) {
        tester.startComponentInPage(value, Markup.of("<span wicket:id='value'></span>"));
    }

    private void renderOn(Component container, String markup) {
        tester.startComponentInPage(container, Markup.of(markup));
    }

    /** A model of 25 that counts its detaches. */
    private static IModel<Number> detachCounting(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public Number getObject() {
                return 25;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @ParameterizedTest
    @CsvSource({"-5,0", "37.5,37.5", "140,100"})
    void givenAValue_whenTheProgressRenders_thenItIsANativeProgressClampedToItsMaximum(double current, String expected) {
        // given
        SwProgress progress = new SwProgress("value", current);

        // when
        progress(progress);

        // then
        assertThat(tag().getName()).isEqualTo("progress");
        assertThat(tag().getAttribute("value")).isEqualTo(expected);
        assertThat(tag().getAttribute("max")).isEqualTo("100");
    }

    @Test
    void givenModels_whenTheProgressRenders_thenItShowsTheirValueAndMaximum() {
        // given
        SwProgress progress = new SwProgress("value", Model.of(12), Model.of(24));

        // when
        progress(progress);

        // then
        assertThat(tag().getAttribute("value")).isEqualTo("12");
        assertThat(tag().getAttribute("max")).isEqualTo("24");
    }

    @Test
    void givenANullValueOnMarkupWithAValue_whenTheProgressRenders_thenTheValueIsRemovedAndTheLabelSet() {
        // given
        SwProgress progress = new SwProgress("value", Model.of((Integer) null), Model.of(24)).setLabel("Updated work");

        // when
        tester.startComponentInPage(progress, Markup.of("<progress wicket:id='value' value='99'></progress>"));

        // then
        assertThat(tag().getAttribute("value")).isNull();
        assertThat(tag().getAttribute("aria-label")).isEqualTo("Updated work");
    }

    @Test
    void givenARenderedProgressWhoseModelsChanged_whenItRendersAgain_thenItShowsTheNewValueAndMaximum() {
        // given
        Model<Integer> value = Model.of(12);
        Model<Integer> max = Model.of(24);
        SwProgress progress = new SwProgress("value", value, max);
        progress(progress);
        value.setObject(48);
        max.setObject(60);

        // when
        progress(progress);

        // then
        assertThat(tag().getAttribute("max")).isEqualTo("60");
        assertThat(tag().getAttribute("value")).isEqualTo("48");
    }

    @Test
    void givenTheApplicationsProgressMarkup_whenTheBehaviorStylesIt_thenItsValuesAndOtherAttributesStay() {
        // given
        var progress = new WebMarkupContainer("value").add(new ProgressBehavior());

        // when
        renderOn(progress, "<progress wicket:id='value' value='3' max='8' aria-labelledby='task' class='host'></progress>");

        // then
        assertThat(tag().getAttribute("max")).isEqualTo("8");
        assertThat(tag().getAttribute("value")).isEqualTo("3");
        assertThat(tag().getAttribute("aria-labelledby")).isEqualTo("task");
        assertThat(tag().getAttribute("class")).contains("host", "sw-progress");
    }

    @Test
    void givenTheApplicationsMeterMarkup_whenTheBehaviorStylesIt_thenItsValueStaysAndItsQualityIsComputed() {
        // given
        var meter = new WebMarkupContainer("value").add(new MeterBehavior());

        // when
        renderOn(meter, "<meter wicket:id='value' min='10' max='50' value='30' low='20' high='40' optimum='15'></meter>");

        // then
        assertThat(tag().getAttribute("value")).isEqualTo("30");
        assertThat(tag().getAttribute("data-state")).isEqualTo("suboptimum");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void givenAZeroNegativeOrNonFiniteMaximum_whenTheProgressRenders_thenItFailsInsteadOfWritingIt(double max) {
        // given
        SwProgress progress = new SwProgress("value", Model.of(1), Model.of(max));

        // when / then
        assertThatThrownBy(() -> progress(progress)).hasStackTraceContaining("Progress maximum");
    }

    @Test
    void givenANonFiniteValue_whenAProgressOrMeterRenders_thenItFails() {
        // given
        SwProgress progress = new SwProgress("value", Double.NaN);
        SwMeter meter = new SwMeter("value", Double.POSITIVE_INFINITY);

        // when / then
        assertThatThrownBy(() -> progress(progress)).hasStackTraceContaining("must be finite");
        assertThatThrownBy(() -> meter(meter)).hasStackTraceContaining("must be finite");
    }

    @Test
    void givenADiv_whenAProgressOrMeterRendersOnIt_thenItFailsNamingTheNativeTag() {
        // given
        Markup div = Markup.of("<div wicket:id='value'></div>");

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(new SwProgress("value", 1), div)).hasStackTraceContaining("requires <progress>");
        assertThatThrownBy(() -> tester.startComponentInPage(new SwMeter("value", 1), div)).hasStackTraceContaining("requires <meter>");
    }

    @ParameterizedTest
    @CsvSource({"15,20,70,10,optimum", "40,20,70,10,suboptimum", "90,20,70,10,critical", "90,20,70,90,optimum",
            "40,20,70,90,suboptimum", "10,20,70,90,critical", "40,20,70,40,optimum", "10,20,70,40,suboptimum"})
    void givenThresholds_whenTheMeterRenders_thenItsQualityMatchesTheNativeBandsAndTheThresholdsAreWritten(
            int value, int low, int high, int optimum, String state) {
        // given
        SwMeter meter = new SwMeter("value", value).setMax(100).setLow(low).setHigh(high).setOptimum(optimum);

        // when
        meter(meter);

        // then
        assertThat(tag().getAttribute("data-state")).isEqualTo(state);
        assertThat(tag().getAttribute("low")).isEqualTo(String.valueOf(low));
        assertThat(tag().getAttribute("optimum")).isEqualTo(String.valueOf(optimum));
    }

    @Test
    void givenNoValue_whenTheMeterRenders_thenItShowsItsMinimum() {
        // given
        SwMeter meter = new SwMeter("value", (Number) null).setMin(10).setMax(20);

        // when
        meter(meter);

        // then
        assertThat(tag().getAttribute("value")).isEqualTo("10");
    }

    @Test
    void givenAValueAboveTheMaximum_whenTheMeterRenders_thenItShowsTheMaximum() {
        // given
        SwMeter meter = new SwMeter("value", 40).setMin(10).setMax(20);

        // when
        meter(meter);

        // then
        assertThat(tag().getAttribute("value")).isEqualTo("20");
    }

    @Test
    void givenAMinimumAboveTheMaximum_whenTheMeterRenders_thenItFails() {
        // given
        SwMeter meter = new SwMeter("value", 1).setMin(10).setMax(5);

        // when / then
        assertThatThrownBy(() -> meter(meter)).hasStackTraceContaining("greater than");
    }

    @Test
    void givenALowThresholdAboveTheHighOne_whenTheMeterRenders_thenItFails() {
        // given
        SwMeter meter = new SwMeter("value", .5).setLow(.8).setHigh(.2);

        // when / then
        assertThatThrownBy(() -> meter(meter)).hasStackTraceContaining("thresholds");
    }

    @Test
    void givenAValueAboveTheMaximum_whenTheRadialProgressRenders_thenItsAccessibleValueAndRingAreFull() {
        // given
        SwRadialProgress progress = new SwRadialProgress("value", Model.of(130), Model.of(100));

        // when
        ring(progress);

        // then
        assertThat(tag().getAttribute("aria-valuenow")).isEqualTo("100");
        assertThat(html()).contains("stroke-dasharray=\"100 100\"");
    }

    @Test
    void givenAValue_whenTheRadialProgressRenders_thenItsAccessibleTextIsAPercentage() {
        // given
        SwRadialProgress progress = new SwRadialProgress("value", 29);

        // when
        ring(progress);

        // then
        assertThat(tag().getAttribute("aria-valuetext")).isEqualTo("29%");
    }

    @Test
    void givenZero_whenTheRadialProgressRenders_thenTheRingDrawsNoArc() {
        // given
        SwRadialProgress progress = new SwRadialProgress("value", 0);

        // when
        ring(progress);

        // then
        assertThat(html()).doesNotContain("stroke-dasharray=");
    }

    @Test
    void givenNoValue_whenTheRadialProgressRenders_thenItIsIndeterminateWithoutAValue() {
        // given
        SwRadialProgress progress = new SwRadialProgress("value", Model.of());

        // when
        ring(progress);

        // then
        assertThat(tag().getAttribute("aria-valuenow")).isNull();
        assertThat(tag().getAttribute("data-indeterminate")).isEqualTo("true");
    }

    @Test
    void givenAValueModelAndTextWithMarkupCharacters_whenTheRadialProgressRenders_thenTheValueIsReadOnceAndTheTextEscaped() {
        // given
        AtomicInteger reads = new AtomicInteger();
        IModel<Number> value = () -> {
            reads.incrementAndGet();
            return 3;
        };
        SwRadialProgress progress = new SwRadialProgress("value", value, Model.of(5)).setText(Model.of("<3 & 5>"));

        // when
        ring(progress);

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(html()).contains("&lt;3 &amp; 5&gt;");
        assertThat(tag().getAttribute("aria-valuetext")).isEqualTo("<3 & 5>");
    }

    @ParameterizedTest
    @CsvSource({"4.3,4.5,4,1", "3,3,3,0", "8,5,5,0", "-1,0,0,0"})
    void givenAValue_whenTheRatingRenders_thenItIsClampedAndRoundedToHalfStars(double value, String shown, int full, int half) {
        // given
        SwRating rating = new SwRating("value", value);

        // when
        rating(rating);

        // then
        assertThat(tag().getAttribute("aria-label")).isEqualTo(shown + " out of 5 stars");
        assertThat(TagTester.createTagsByAttribute(html(), "data-fill", "full", false)).hasSize(full);
        assertThat(TagTester.createTagsByAttribute(html(), "data-fill", "half", false)).hasSize(half);
    }

    @Test
    void givenACroatianSession_whenARatingRenders_thenItsLabelIsCroatianWithItsDecimalComma() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr-HR"));

        // when
        rating(new SwRating("value", 3.5));

        // then
        assertThat(tag().getAttribute("aria-label")).isEqualTo("3,5 od 5 zvjezdica");
    }

    @Test
    void givenACroatianSessionAndNoRating_whenItRenders_thenItSaysNotYetRatedRatherThanZero() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr-HR"));

        // when
        rating(new SwRating("value", Model.of()));

        // then
        assertThat(tag().getAttribute("aria-label")).isEqualTo("Još nije ocijenjeno");
    }

    @Test
    void givenARating_whenItsMaximumIsSetAboveTen_thenItIsRefused() {
        // given
        SwRating rating = new SwRating("value", 1);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> rating.setMax(11));
    }

    @Test
    void givenANonFiniteRating_whenItRenders_thenItFails() {
        // given
        SwRating rating = new SwRating("value", Double.NaN);

        // when / then
        assertThatThrownBy(() -> rating(rating)).hasStackTraceContaining("must be finite");
    }

    @Test
    void givenAValueModel_whenTheProgressRenders_thenTheModelIsDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        SwProgress progress = new SwProgress("value", detachCounting(detaches));

        // when
        progress(progress);

        // then
        assertThat(detaches.get()).isPositive();
    }
}

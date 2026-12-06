package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Sw;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class TooltipBehaviorTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private static Label labelWith(TooltipBehavior tooltip) {
        Label label = new Label("hint", "Help");
        label.add(tooltip);
        return label;
    }

    /** Renders the label and returns its tag. */
    private TagTester render(Label label) {
        tester.startComponentInPage(label);
        return tester.getTagByWicketId("hint");
    }

    @Test
    void givenATooltip_whenItsTriggerRenders_thenTheTriggerHasAnIdAndTheTextAsANativeTitle() {
        // given
        Label label = labelWith(Sw.Behaviors.tooltip("Read the guide"));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("id")).isNotEmpty();
        assertThat(tag.getAttribute("data-sw-tooltip")).isEqualTo("Read the guide");
        assertThat(tag.getAttribute("title")).isEqualTo("Read the guide");
    }

    @Test
    void givenATooltip_whenItsTriggerRenders_thenItShowsAboveAfter300MillisecondsAsADescription() {
        // given
        Label label = labelWith(Sw.Behaviors.tooltip("Read the guide"));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("data-tooltip-placement")).isEqualTo("top");
        assertThat(tag.getAttribute("data-tooltip-delay")).isEqualTo("300");
        assertThat(tag.getAttribute("data-tooltip-mode")).isEqualTo("description");
    }

    @Test
    void givenATooltipWithMarkupCharacters_whenItsTriggerRenders_thenTheTextIsEscapedWithoutInlineScript() {
        // given
        Label label = labelWith(Sw.Behaviors.tooltip("Read <this> & \"that\""));

        // when
        render(label);

        // then
        assertThat(tester.getLastResponseAsString()).contains("&lt;this&gt;", "&amp;", "&quot;that&quot;")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenATooltip_whenItsTriggerRenders_thenItLeavesAriaDescribedbyToTheScriptThatKeepsOtherReferences() {
        // given
        Label label = labelWith(Sw.Behaviors.tooltip("Read the guide"));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("aria-describedby")).isNull();
    }

    @Test
    void givenATooltipWithoutAnAlignment_whenItsTriggerRenders_thenItIsCentred() {
        // given
        Label label = labelWith(new TooltipBehavior("Details"));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("data-tooltip-align")).isNull();
    }

    @ParameterizedTest
    @CsvSource(value = {"START, start", "END, end", "CENTER, null"}, nullValues = "null")
    void givenAnAlignment_whenTheTriggerRenders_thenOnlyStartAndEndAreWritten(TooltipBehavior.Align align, String written) {
        // given
        Label label = labelWith(new TooltipBehavior("Details").setAlign(align));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("data-tooltip-align")).isEqualTo(written);
    }

    @ParameterizedTest
    @EnumSource(TooltipBehavior.Placement.class)
    void givenOatsPlacementDelayAndMode_whenTheTriggerRenders_thenTheyAreDataAttributes(TooltipBehavior.Placement placement) {
        // given
        Label label = labelWith(new TooltipBehavior("Details").setPlacement(placement).setDelay(Duration.ZERO)
                .setMode(TooltipBehavior.Mode.LABEL));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("data-tooltip-placement")).isEqualTo(placement.name().toLowerCase(Locale.ROOT));
        assertThat(tag.getAttribute("data-tooltip-delay")).isEqualTo("0");
        assertThat(tag.getAttribute("data-tooltip-mode")).isEqualTo("label");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void givenNoText_whenTheTriggerRenders_thenItHasNoTooltipAndNoTitle(String text) {
        // given
        Label label = labelWith(new TooltipBehavior(text));

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("data-sw-tooltip")).isNull();
        assertThat(tag.getAttribute("title")).isNull();
    }

    @Test
    void givenATooltipFromAModelThatChanged_whenTheTriggerRendersAgain_thenItShowsTheNewText() {
        // given
        Model<String> text = Model.of("Before");
        Label label = labelWith(Sw.Behaviors.tooltip(text));
        render(label);
        text.setObject("After");

        // when
        TagTester tag = render(label);

        // then
        assertThat(tag.getAttribute("title")).isEqualTo("After");
    }

    @Test
    void givenATooltipFromAModel_whenTheTriggerHasRendered_thenTheModelIsDetached() {
        // given
        int[] detached = {0};
        Model<String> text = new Model<>("Before") {
            @Override
            public void detach() {
                detached[0]++;
            }
        };
        Label label = labelWith(Sw.Behaviors.tooltip(text));

        // when
        render(label);

        // then
        assertThat(detached[0]).isPositive();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 100L * 24 * 60 * 60 * 1000})
    void givenATooltip_whenTheDelayIsNegativeOrDays_thenItIsRefused(long millis) {
        // given
        TooltipBehavior tooltip = new TooltipBehavior("Details");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> tooltip.setDelay(Duration.ofMillis(millis)));
    }

    @Test
    void givenATooltip_whenThePlacementModeOrAlignmentIsNull_thenItIsRefused() {
        // given
        TooltipBehavior tooltip = new TooltipBehavior("Details");

        // when / then
        assertThatNullPointerException().isThrownBy(() -> tooltip.setPlacement(null));
        assertThatNullPointerException().isThrownBy(() -> tooltip.setMode(null));
        assertThatNullPointerException().isThrownBy(() -> tooltip.setAlign(null));
    }

    @Test
    void givenATooltip_whenItIsAligned_thenTheSameTooltipIsReturnedForChaining() {
        // given
        TooltipBehavior tooltip = new TooltipBehavior("Details");

        // when
        TooltipBehavior aligned = tooltip.setAlign(TooltipBehavior.Align.START);

        // then
        assertThat(aligned).isSameAs(tooltip);
    }
}

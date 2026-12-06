package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Sw;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Roadmap O4: layout helpers as behaviors that write the same classes a template can use directly. */
class LayoutHelpersTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    /** Renders a container with the behavior on markup that already has a class and stale options. */
    private TagTester render(Behavior behavior) {
        tester.startComponentInPage(new WebMarkupContainer("box").add(behavior), Markup.of(
                "<div wicket:id='box' class='page' data-gap='lg' data-justify='end' data-min='sm'><p>One</p></div>"));
        return tester.getTagByWicketId("box");
    }

    @Test
    void givenADefaultRow_whenItRenders_thenItAddsItsClassAndDropsTheTemplatesStaleOptions() {
        // given
        StackBehavior row = Sw.Behaviors.hstack();

        // when
        TagTester tag = render(row);

        // then
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-hstack");
        assertThat(tag.getAttribute("data-gap")).isNull();
        assertThat(tag.getAttribute("data-justify")).isNull();
    }

    @Test
    void givenADefaultColumn_whenItRenders_thenItAddsItsClass() {
        // given
        StackBehavior column = Sw.Behaviors.vstack();

        // when
        TagTester tag = render(column);

        // then
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-vstack");
    }

    @Test
    void whenStacksAreCreated_thenAColumnIsVerticalAndBothHaveTheDefaultGapAtTheStart() {
        // when
        StackBehavior row = Sw.Behaviors.hstack();
        StackBehavior column = Sw.Behaviors.vstack();

        // then
        assertThat(column.getDirection()).isEqualTo(StackBehavior.Direction.VERTICAL);
        assertThat(row.getGap()).isEqualTo(StackBehavior.Gap.DEFAULT);
        assertThat(row.getJustify()).isEqualTo(StackBehavior.Justify.START);
    }

    @ParameterizedTest
    @CsvSource({"SMALL, BETWEEN, sm, between", "LARGE, CENTER, lg, center"})
    void givenAGapAndAJustification_whenTheRowRenders_thenBothAreDataAttributes(
            StackBehavior.Gap gap, StackBehavior.Justify justify, String dataGap, String dataJustify) {
        // given
        StackBehavior row = Sw.Behaviors.hstack().setGap(gap).setJustify(justify);

        // when
        TagTester tag = render(row);

        // then
        assertThat(tag.getAttribute("data-gap")).isEqualTo(dataGap);
        assertThat(tag.getAttribute("data-justify")).isEqualTo(dataJustify);
    }

    @Test
    void givenAColumnJustifiedToTheEnd_whenItRenders_thenItsJustificationIsADataAttribute() {
        // given
        StackBehavior column = Sw.Behaviors.vstack().setJustify(StackBehavior.Justify.END);

        // when
        TagTester tag = render(column);

        // then
        assertThat(tag.getAttribute("data-justify")).isEqualTo("end");
    }

    @Test
    void givenADefaultGrid_whenItRenders_thenItAddsItsClassAndDropsTheTemplatesStaleGridOptions() {
        // given
        GridBehavior grid = Sw.Behaviors.grid();

        // when
        TagTester tag = render(grid);

        // then
        assertThat(grid.getMinColumnWidth()).isEqualTo(GridBehavior.ColumnWidth.DEFAULT);
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-grid");
        assertThat(tag.getAttribute("data-gap")).isNull();
        assertThat(tag.getAttribute("data-min")).isNull();
    }

    @Test
    void givenAGrid_whenItRenders_thenTheTemplatesJustificationStaysAsAGridHasNone() {
        // given
        GridBehavior grid = Sw.Behaviors.grid();

        // when
        TagTester tag = render(grid);

        // then
        assertThat(tag.getAttribute("data-justify")).isEqualTo("end");
    }

    @Test
    void givenAGridWithAMinimumColumnWidthAndAGap_whenItRenders_thenBothAreDataAttributes() {
        // given
        GridBehavior grid = Sw.Behaviors.grid().setMinColumnWidth(GridBehavior.ColumnWidth.LARGE).setGap(GridBehavior.Gap.SMALL);

        // when
        TagTester tag = render(grid);

        // then
        assertThat(tag.getAttribute("data-min")).isEqualTo("lg");
        assertThat(tag.getAttribute("data-gap")).isEqualTo("sm");
    }

    @Test
    void givenAGridWithSmallColumns_whenItRenders_thenItsMinimumIsSmall() {
        // given
        GridBehavior grid = Sw.Behaviors.grid().setMinColumnWidth(GridBehavior.ColumnWidth.SMALL);

        // when
        TagTester tag = render(grid);

        // then
        assertThat(tag.getAttribute("data-min")).isEqualTo("sm");
    }

    @Test
    void givenMutedText_whenItRenders_thenItIsAClassOnlyAndTheTemplatesOptionsStay() {
        // given
        Behavior muted = Sw.Behaviors.muted();

        // when
        TagTester tag = render(muted);

        // then
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-muted");
        assertThat(tag.getAttribute("data-gap")).isEqualTo("lg");
    }

    @Test
    void givenNumericText_whenItRenders_thenItIsAClassOnly() {
        // given
        Behavior numeric = Sw.Behaviors.numeric();

        // when
        TagTester tag = render(numeric);

        // then
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-numeric");
    }

    static Stream<Arguments> nullOptions() {
        return Stream.of(
                Arguments.of("a row's gap", (ThrowingCallable) () -> Sw.Behaviors.hstack().setGap(null)),
                Arguments.of("a row's justification", (ThrowingCallable) () -> Sw.Behaviors.hstack().setJustify(null)),
                Arguments.of("a grid's minimum column width", (ThrowingCallable) () -> Sw.Behaviors.grid().setMinColumnWidth(null)),
                Arguments.of("a grid's gap", (ThrowingCallable) () -> Sw.Behaviors.grid().setGap(null)),
                Arguments.of("a stack's direction", (ThrowingCallable) () -> new StackBehavior(null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullOptions")
    void whenAnOptionIsSetToNull_thenItIsRefused(String option, ThrowingCallable setNull) {
        // when / then
        assertThatNullPointerException().isThrownBy(setNull);
    }
}

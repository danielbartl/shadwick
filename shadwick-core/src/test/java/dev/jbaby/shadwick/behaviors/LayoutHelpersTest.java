package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Sw;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/** Roadmap O4: layout helpers as behaviors that write the same classes a template can use directly. */
class LayoutHelpersTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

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
    void stacksAddTheirClassAndKeepTheTemplatesClasses() {
        TagTester row = render(Sw.Behaviors.hstack());
        assertThat(row.getAttribute("class")).isEqualTo("page sw-hstack");
        // The defaults write nothing, so the template's stale options are gone
        assertThat(row.getAttribute("data-gap")).isNull();
        assertThat(row.getAttribute("data-justify")).isNull();

        assertThat(render(Sw.Behaviors.vstack()).getAttribute("class")).isEqualTo("page sw-vstack");
        assertThat(Sw.Behaviors.vstack().getDirection()).isEqualTo(StackBehavior.Direction.VERTICAL);
    }

    @Test
    void aStackWritesEveryGapAndJustification() {
        StackBehavior stack = Sw.Behaviors.hstack();
        assertThat(stack.getGap()).isEqualTo(StackBehavior.Gap.DEFAULT);
        assertThat(stack.getJustify()).isEqualTo(StackBehavior.Justify.START);

        TagTester tag = render(stack.setGap(StackBehavior.Gap.SMALL).setJustify(StackBehavior.Justify.BETWEEN));
        assertThat(tag.getAttribute("data-gap")).isEqualTo("sm");
        assertThat(tag.getAttribute("data-justify")).isEqualTo("between");

        tag = render(stack.setGap(StackBehavior.Gap.LARGE).setJustify(StackBehavior.Justify.CENTER));
        assertThat(tag.getAttribute("data-gap")).isEqualTo("lg");
        assertThat(tag.getAttribute("data-justify")).isEqualTo("center");

        assertThat(render(Sw.Behaviors.vstack().setJustify(StackBehavior.Justify.END)).getAttribute("data-justify"))
                .isEqualTo("end");
    }

    @Test
    void aGridWritesItsGapAndMinimumColumnWidth() {
        GridBehavior grid = Sw.Behaviors.grid();
        assertThat(grid.getMinColumnWidth()).isEqualTo(GridBehavior.ColumnWidth.DEFAULT);
        TagTester tag = render(grid);
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-grid");
        assertThat(tag.getAttribute("data-gap")).isNull();
        assertThat(tag.getAttribute("data-min")).isNull();
        // A grid has no justification; the template's own attribute stays
        assertThat(tag.getAttribute("data-justify")).isEqualTo("end");

        tag = render(grid.setMinColumnWidth(GridBehavior.ColumnWidth.LARGE).setGap(GridBehavior.Gap.SMALL));
        assertThat(tag.getAttribute("data-min")).isEqualTo("lg");
        assertThat(tag.getAttribute("data-gap")).isEqualTo("sm");
        assertThat(render(grid.setMinColumnWidth(GridBehavior.ColumnWidth.SMALL)).getAttribute("data-min")).isEqualTo("sm");
    }

    @Test
    void mutedAndNumericTextAreClassesOnly() {
        TagTester tag = render(Sw.Behaviors.muted());
        assertThat(tag.getAttribute("class")).isEqualTo("page sw-muted");
        assertThat(tag.getAttribute("data-gap")).isEqualTo("lg");
        assertThat(render(Sw.Behaviors.numeric()).getAttribute("class")).isEqualTo("page sw-numeric");
    }

    @Test
    void optionsAreRequired() {
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.hstack().setGap(null));
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.hstack().setJustify(null));
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.grid().setMinColumnWidth(null));
        assertThatNullPointerException().isThrownBy(() -> Sw.Behaviors.grid().setGap(null));
        assertThatNullPointerException().isThrownBy(() -> new StackBehavior(null));
    }
}

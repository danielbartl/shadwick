package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.components.form.SwFileDropzone;
import org.apache.wicket.Component;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Roadmap O7: the heading level of dialog, sheet, confirm-dialog, popover, empty-state and dropzone titles. */
class HeadingLevelTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester title() {
        return tester.getTagByWicketId("title");
    }

    private void assertHeading(Integer level) {
        assertThat(title().getAttribute("role")).isEqualTo(level != null ? "heading" : null);
        assertThat(title().getAttribute("aria-level")).isEqualTo(level != null ? level.toString() : null);
    }

    private static SwPopover popover() {
        return new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue")).setTitle("Filters");
    }

    private static SwFileDropzone dropzone() {
        return new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>()));
    }

    private void renderInForm(SwFileDropzone files) {
        Form<Void> form = new Form<>("form");
        form.setMultiPart(true);
        form.add(files);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='files'></div></form>"));
    }

    /** Each overlay with a title, as made by its own API. */
    static Stream<Arguments> overlays() {
        return Stream.of(
                Arguments.of("dialog", (Supplier<Component>) () -> new SwDialog("dialog", "Edit")),
                Arguments.of("sheet", (Supplier<Component>) () -> new SwSheet("dialog", "Edit")),
                Arguments.of("confirm dialog", (Supplier<Component>) () -> new SwConfirmDialog("dialog").setTitle("Delete?")),
                Arguments.of("popover", (Supplier<Component>) HeadingLevelTest::popover));
    }

    /** The sheet, confirm dialog and popover at a heading level. */
    static Stream<Arguments> overlaysAtLevels() {
        return IntStream.of(1, 3, 6).boxed().flatMap(level -> Stream.of(
                Arguments.of("sheet", level, (Supplier<Component>) () -> new SwSheet("dialog", "Edit").setHeadingLevel(level)),
                Arguments.of("confirm dialog", level,
                        (Supplier<Component>) () -> new SwConfirmDialog("dialog").setTitle("Delete?").setHeadingLevel(level)),
                Arguments.of("popover", level, (Supplier<Component>) () -> popover().setHeadingLevel(level))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("overlays")
    void givenAnOverlayWithATitle_whenItRenders_thenTheTitleIsALevelTwoHeading(String overlay, Supplier<Component> titled) {
        // given
        Component component = titled.get();

        // when
        tester.startComponentInPage(component);

        // then
        assertHeading(2);
    }

    @ParameterizedTest(name = "{0} at level {1}")
    @MethodSource("overlaysAtLevels")
    void givenAnOverlayWithAHeadingLevel_whenItRenders_thenTheTitleIsAHeadingOfThatLevel(
            String overlay, int level, Supplier<Component> titled) {
        // given
        Component component = titled.get();

        // when
        tester.startComponentInPage(component);

        // then
        assertHeading(level);
    }

    @Test
    void givenADialogWithoutAHeadingLevel_whenItRenders_thenItsTitleIsPlainTextThatStillNamesTheDialog() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Edit").setHeadingLevel(null);

        // when
        tester.startComponentInPage(dialog);

        // then
        assertHeading(null);
        assertThat(TagTester.createTagByName(html(), "dialog").getAttribute("aria-labelledby")).isEqualTo(title().getAttribute("id"));
    }

    @Test
    void givenAPopoverWithoutAHeadingLevel_whenItRenders_thenItsTitleIsPlainText() {
        // given
        SwPopover popover = popover().setHeadingLevel(null);

        // when
        tester.startComponentInPage(popover);

        // then
        assertHeading(null);
    }

    @Test
    void givenAnEmptyState_whenItRenders_thenItsTitleIsAnH3() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No projects");

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(title().getName()).isEqualTo("h3");
        assertThat(html()).contains("</h3>");
    }

    @Test
    void givenAnEmptyStateAtLevelTwo_whenItRenders_thenItsTitleIsAnH2() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No projects").setHeadingLevel(2);

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(title().getName()).isEqualTo("h2");
        assertThat(html()).contains("No projects</h2>").doesNotContain("</h3>");
    }

    @Test
    void givenAnEmptyStateWithoutAHeadingLevel_whenItRenders_thenItsTitleIsAParagraph() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No projects").setHeadingLevel(null);

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(title().getName()).isEqualTo("p");
        assertThat(title().getAttribute("class")).isEqualTo("sw-empty-title");
        assertThat(html()).contains("No projects</p>");
    }

    @Test
    void givenADropzone_whenItRenders_thenItsTitleIsPlainText() {
        // given
        SwFileDropzone files = dropzone();

        // when
        renderInForm(files);

        // then
        assertHeading(null);
    }

    @Test
    void givenADropzoneAtLevelThree_whenItRenders_thenItsTitleIsALevelThreeHeading() {
        // given
        SwFileDropzone files = dropzone().setHeadingLevel(3);

        // when
        renderInForm(files);

        // then
        assertHeading(3);
    }

    @Test
    void whenAHeadingLevelOutsideOneToSixIsSet_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwDialog("dialog", "Edit").setHeadingLevel(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwSheet("dialog", "Edit").setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwPopover("p", "Open", id -> new Label(id, "x")).setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwEmptyState("empty", "None").setHeadingLevel(0));
        assertThatIllegalArgumentException().isThrownBy(() -> dropzone().setHeadingLevel(7));
    }
}

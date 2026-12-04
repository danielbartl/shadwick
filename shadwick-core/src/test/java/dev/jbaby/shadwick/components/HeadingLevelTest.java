package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.components.form.SwFileDropzone;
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
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.*;

/** Roadmap O7: the heading level of dialog, sheet, confirm-dialog, popover, empty-state and dropzone titles. */
class HeadingLevelTest {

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

    private TagTester title() { return tester.getTagByWicketId("title"); }

    private void assertHeading(Integer level) {
        assertThat(title().getAttribute("role")).isEqualTo(level != null ? "heading" : null);
        assertThat(title().getAttribute("aria-level")).isEqualTo(level != null ? level.toString() : null);
    }

    @Test
    void overlayTitlesAreLevelTwoHeadingsByDefault() {
        tester.startComponentInPage(new SwDialog("dialog", "Edit"));
        assertHeading(2);
        tester.startComponentInPage(new SwSheet("dialog", "Edit"));
        assertHeading(2);
        tester.startComponentInPage(new SwConfirmDialog("dialog").setTitle("Delete?"));
        assertHeading(2);
        tester.startComponentInPage(new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue")).setTitle("Filters"));
        assertHeading(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 6})
    void anOverlayTitleTakesAnyLevel(int level) {
        SwSheet sheet = new SwSheet("dialog", "Edit").setHeadingLevel(level);
        tester.startComponentInPage(sheet);
        assertHeading(level);
        SwConfirmDialog confirm = new SwConfirmDialog("dialog").setTitle("Delete?").setHeadingLevel(level);
        tester.startComponentInPage(confirm);
        assertHeading(level);
        tester.startComponentInPage(new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue"))
                .setTitle("Filters").setHeadingLevel(level));
        assertHeading(level);
    }

    @Test
    void withoutALevelATitleIsPlainTextThatStillNamesItsOverlay() {
        tester.startComponentInPage(new SwDialog("dialog", "Edit").setHeadingLevel(null));
        assertHeading(null);
        assertThat(TagTester.createTagByName(tester.getLastResponseAsString(), "dialog").getAttribute("aria-labelledby")).isEqualTo(title().getAttribute("id"));

        tester.startComponentInPage(new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue"))
                .setTitle("Filters").setHeadingLevel(null));
        assertHeading(null);
    }

    @Test
    void anEmptyStateTitleChangesItsElement() {
        tester.startComponentInPage(new SwEmptyState("empty", "No projects"));
        assertThat(title().getName()).isEqualTo("h3");
        assertThat(tester.getLastResponseAsString()).contains("</h3>");

        tester.startComponentInPage(new SwEmptyState("empty", "No projects").setHeadingLevel(2));
        assertThat(title().getName()).isEqualTo("h2");
        assertThat(tester.getLastResponseAsString()).contains("No projects</h2>").doesNotContain("</h3>");

        tester.startComponentInPage(new SwEmptyState("empty", "No projects").setHeadingLevel(null));
        assertThat(title().getName()).isEqualTo("p");
        assertThat(title().getAttribute("class")).isEqualTo("sw-empty-title");
        assertThat(tester.getLastResponseAsString()).contains("No projects</p>");
    }

    @Test
    void aDropzoneTitleIsPlainTextUnlessGivenALevel() {
        SwFileDropzone files = new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>()));
        Form<Void> form = new Form<>("form");
        form.setMultiPart(true);
        form.add(files);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='files'></div></form>"));
        assertHeading(null);

        files.setHeadingLevel(3);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='files'></div></form>"));
        assertHeading(3);
    }

    @Test
    void levelsOutsideOneToSixAreRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SwDialog("dialog", "Edit").setHeadingLevel(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwSheet("dialog", "Edit").setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwPopover("p", "Open", id -> new Label(id, "x")).setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwEmptyState("empty", "None").setHeadingLevel(0));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>())).setHeadingLevel(7));
    }
}

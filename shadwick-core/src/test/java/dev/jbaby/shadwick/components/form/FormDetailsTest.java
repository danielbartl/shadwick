package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.components.SwFieldset;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

/** Roadmap O6: a fieldset legend drawn as a label, the dropzone's own texts, a combobox without its chevron. */
class FormDetailsTest {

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

    private void renderFieldset(SwFieldset group) {
        tester.startComponentInPage(group, Markup.of("<fieldset wicket:id='group'></fieldset>"));
    }

    private void renderInForm(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.setMultiPart(true);
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='" + field.getId() + "'></div></form>"));
    }

    @Test
    void aFieldsetLegendIsAHeadingUnlessDrawnAsALabel() {
        SwFieldset group = new SwFieldset("group", "Notifications");
        assertThat(group.getLegendVariant()).isEqualTo(SwFieldset.LegendVariant.LEGEND);
        renderFieldset(group);
        assertThat(tester.getTagByWicketId("legend").getAttribute("data-variant")).isNull();

        assertThat(group.setLegendVariant(SwFieldset.LegendVariant.LABEL)).isSameAs(group);
        renderFieldset(group);
        assertThat(tester.getTagByWicketId("legend").getAttribute("data-variant")).isEqualTo("label");
        assertThat(tester.getTagByWicketId("legend").getAttribute("class")).isEqualTo("sw-field-legend");

        group.setLegendVariant(SwFieldset.LegendVariant.LEGEND);
        renderFieldset(group);
        assertThat(tester.getTagByWicketId("legend").getAttribute("data-variant")).isNull();
        assertThatNullPointerException().isThrownBy(() -> group.setLegendVariant(null));
    }

    @Test
    void aDropzoneHasItsOwnTitleAndBrowseLabelOrTheResources() {
        SwFileDropzone files = new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>()));
        renderInForm(files);
        assertThat(tester.getTagByWicketId("title").getValue()).isEqualTo("Choose files or drag and drop");
        assertThat(tester.getTagByWicketId("browse").getValue()).isEqualTo("Browse files");

        AtomicInteger detaches = new AtomicInteger();
        IModel<String> title = new IModel<>() {
            @Override public String getObject() { return "Drop <invoices> here"; }
            @Override public void detach() { detaches.incrementAndGet(); }
        };
        files.setTitle(title).setBrowseLabel("Pick invoices");
        renderInForm(files);
        assertThat(tester.getTagByWicketId("title").getValue()).isEqualTo("Drop &lt;invoices&gt; here");
        assertThat(tester.getTagByWicketId("browse").getValue()).isEqualTo("Pick invoices");
        assertThat(detaches.get()).isPositive();

        files.setTitle((String) null).setBrowseLabel((String) null).setMultiple(false);
        renderInForm(files);
        assertThat(tester.getTagByWicketId("title").getValue()).isEqualTo("Choose files or drag and drop");
        assertThat(tester.getTagByWicketId("browse").getValue()).isEqualTo("Browse");
    }

    @Test
    void aSingleComboboxCanLeaveOutItsChevron() {
        IModel<List<String>> choices = Model.ofList(List.of("One", "Two"));
        SwCombobox<String> choice = new SwCombobox<>("choice", "Choice", Model.of(), choices);
        renderInForm(choice);
        assertThat(org.apache.wicket.util.tester.TagTester.createTagByAttribute(tester.getLastResponseAsString(), "data-show-clear", "false").getAttribute("data-show-trigger")).isNull();

        assertThat(choice.setShowTrigger(false)).isSameAs(choice);
        renderInForm(choice);
        assertThat(org.apache.wicket.util.tester.TagTester.createTagByAttribute(tester.getLastResponseAsString(), "data-show-clear", "false").getAttribute("data-show-trigger")).isEqualTo("false");

        choice.setShowTrigger(true);
        renderInForm(choice);
        assertThat(org.apache.wicket.util.tester.TagTester.createTagByAttribute(tester.getLastResponseAsString(), "data-show-clear", "false").getAttribute("data-show-trigger")).isNull();
    }
}

package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.components.SwFieldset;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Roadmap O6: a fieldset legend drawn as a label, the dropzone's own texts, a combobox without its chevron. */
class FormDetailsTest {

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

    private void renderFieldset(SwFieldset group) {
        tester.startComponentInPage(group, Markup.of("<fieldset wicket:id='group'></fieldset>"));
    }

    private void renderInForm(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.setMultiPart(true);
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='" + field.getId() + "'></div></form>"));
    }

    private TagTester legend() {
        return tester.getTagByWicketId("legend");
    }

    private String text(String wicketId) {
        return tester.getTagByWicketId(wicketId).getValue();
    }

    private static SwFileDropzone dropzone() {
        return new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>()));
    }

    /** The combobox's trigger setting, read from its markup. */
    private String showTrigger() {
        return TagTester.createTagByAttribute(tester.getLastResponseAsString(), "data-show-clear", "false").getAttribute("data-show-trigger");
    }

    private static SwCombobox<String> combobox() {
        IModel<List<String>> choices = Model.ofList(List.of("One", "Two"));
        return new SwCombobox<>("choice", "Choice", Model.of(), choices);
    }

    private static IModel<String> countingTitle(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                return "Drop <invoices> here";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @Test
    void whenAFieldsetIsMade_thenItsLegendIsAHeading() {
        // when
        SwFieldset group = new SwFieldset("group", "Notifications");

        // then
        assertThat(group.getLegendVariant()).isEqualTo(SwFieldset.LegendVariant.LEGEND);
    }

    @Test
    void givenAFieldsetWithAHeadingLegend_whenItRenders_thenTheLegendHasNoVariant() {
        // given
        SwFieldset group = new SwFieldset("group", "Notifications");

        // when
        renderFieldset(group);

        // then
        assertThat(legend().getAttribute("data-variant")).isNull();
    }

    @Test
    void givenAFieldsetWhoseLegendIsDrawnAsALabel_whenItRenders_thenTheLegendIsALabelVariantOfTheFieldLegend() {
        // given
        SwFieldset group = new SwFieldset("group", "Notifications").setLegendVariant(SwFieldset.LegendVariant.LABEL);

        // when
        renderFieldset(group);

        // then
        assertThat(legend().getAttribute("data-variant")).isEqualTo("label");
        assertThat(legend().getAttribute("class")).isEqualTo("sw-field-legend");
    }

    @Test
    void givenALabelLegendSetBackToAHeading_whenTheFieldsetRenders_thenTheLegendHasNoVariant() {
        // given
        SwFieldset group = new SwFieldset("group", "Notifications").setLegendVariant(SwFieldset.LegendVariant.LABEL)
                .setLegendVariant(SwFieldset.LegendVariant.LEGEND);

        // when
        renderFieldset(group);

        // then
        assertThat(legend().getAttribute("data-variant")).isNull();
    }

    @Test
    void givenAFieldset_whenItsLegendVariantIsSet_thenTheSameFieldsetIsReturnedForChaining() {
        // given
        SwFieldset group = new SwFieldset("group", "Notifications");

        // when
        SwFieldset returned = group.setLegendVariant(SwFieldset.LegendVariant.LABEL);

        // then
        assertThat(returned).isSameAs(group);
    }

    @Test
    void givenAFieldset_whenNoLegendVariantIsSet_thenItIsRefused() {
        // given
        SwFieldset group = new SwFieldset("group", "Notifications");

        // when / then
        assertThatNullPointerException().isThrownBy(() -> group.setLegendVariant(null));
    }

    @Test
    void givenADropzone_whenItRenders_thenItsTitleAndBrowseLabelComeFromTheResources() {
        // given
        SwFileDropzone files = dropzone();

        // when
        renderInForm(files);

        // then
        assertThat(text("title")).isEqualTo("Choose files or drag and drop");
        assertThat(text("browse")).isEqualTo("Browse files");
    }

    @Test
    void givenADropzoneWithItsOwnTitleModelAndBrowseLabel_whenItRenders_thenItShowsThemEscapedAndDetachesTheModel() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        SwFileDropzone files = dropzone().setTitle(countingTitle(detaches)).setBrowseLabel("Pick invoices");

        // when
        renderInForm(files);

        // then
        assertThat(text("title")).isEqualTo("Drop &lt;invoices&gt; here");
        assertThat(text("browse")).isEqualTo("Pick invoices");
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenADropzoneForOneFileWhoseOwnTextsAreCleared_whenItRenders_thenItShowsTheResourceTextsForOneFile() {
        // given
        SwFileDropzone files = dropzone().setTitle("Drop invoices here").setBrowseLabel("Pick invoices");
        files.setTitle((String) null).setBrowseLabel((String) null).setMultiple(false);

        // when
        renderInForm(files);

        // then
        assertThat(text("title")).isEqualTo("Choose files or drag and drop");
        assertThat(text("browse")).isEqualTo("Browse");
    }

    @Test
    void givenACombobox_whenItRenders_thenItShowsItsChevron() {
        // given
        SwCombobox<String> choice = combobox();

        // when
        renderInForm(choice);

        // then
        assertThat(showTrigger()).isNull();
    }

    @Test
    void givenAComboboxWithoutItsChevron_whenItRenders_thenItSaysToHideIt() {
        // given
        SwCombobox<String> choice = combobox().setShowTrigger(false);

        // when
        renderInForm(choice);

        // then
        assertThat(showTrigger()).isEqualTo("false");
    }

    @Test
    void givenAComboboxWhoseChevronIsShownAgain_whenItRenders_thenItShowsItsChevron() {
        // given
        SwCombobox<String> choice = combobox().setShowTrigger(false).setShowTrigger(true);

        // when
        renderInForm(choice);

        // then
        assertThat(showTrigger()).isNull();
    }

    @Test
    void givenACombobox_whenItsChevronSettingIsSet_thenTheSameComboboxIsReturnedForChaining() {
        // given
        SwCombobox<String> choice = combobox();

        // when
        SwCombobox<String> returned = choice.setShowTrigger(false);

        // then
        assertThat(returned).isSameAs(choice);
    }
}

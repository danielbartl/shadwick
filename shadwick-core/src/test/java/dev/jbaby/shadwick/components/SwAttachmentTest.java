package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.*;
import org.apache.wicket.Component;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwAttachmentTest {
    private static final String STATE = "data-state=";
    private static final String BUSY = "aria-busy=";

    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                getMarkupSettings().setStripWicketTags(true);
            }
        });
    }

    @AfterEach
    void after() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwAttachment file) {
        tester.startComponentInPage(file, Markup.of("<div wicket:id='file'></div>"));
    }

    private void renderOn(Component component, String markup) {
        tester.startComponentInPage(component, Markup.of(markup));
    }

    private static SwAttachment thumbnail() {
        return new SwAttachment("file", "Green hills").setImageUrl("/hills.svg");
    }

    private static SwAttachment linked() {
        return new SwAttachment("file", "Notes").setLink("/files/notes?download=1&v=2", "Open Notes");
    }

    private static SwAttachmentGroup group(IModel<String> label) {
        return new SwAttachmentGroup("group").setLabel(label);
    }

    private static IModel<String> tracked(String value, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                reads.incrementAndGet();
                return value;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static SwAttachment withTrackedModels(AtomicInteger reads, AtomicInteger detaches) {
        return new SwAttachment("file", "Landscape").setDescription(tracked("Illustration", reads, detaches))
                .setImageUrl(tracked("/picture.svg", reads, detaches)).setImageAlt(tracked("Green hills", reads, detaches));
    }

    @Test
    void givenATitleAndDescriptionWithMarkupCharacters_whenTheAttachmentRenders_thenTheyAreEscapedAndUnusedPartsLeftOut() {
        // given
        SwAttachment file = new SwAttachment("file", "<Notes>.txt").setDescription("A <file>");

        // when
        render(file);

        // then
        assertThat(html()).contains("sw-attachment", "&lt;Notes&gt;.txt", "A &lt;file&gt;")
                .doesNotContain(STATE, BUSY, "data-size=", "data-orientation=", "sw-attachment-actions", "sw-attachment-trigger",
                        "<img", "style=", "role=\"alert\"", "aria-live=");
    }

    @ParameterizedTest
    @EnumSource(AttachmentBehavior.State.class)
    void givenAState_whenItIsSet_thenTheAttachmentReportsIt(AttachmentBehavior.State state) {
        // given
        SwAttachment file = new SwAttachment("file", "Notes.txt");

        // when
        file.setState(state);

        // then
        assertThat(file.getState()).isEqualTo(state);
    }

    @ParameterizedTest
    @EnumSource(value = AttachmentBehavior.State.class, names = {"UPLOADING", "PROCESSING"})
    void givenAWorkingState_whenTheAttachmentRenders_thenItHasTheStateAndIsBusyWithoutAnnouncing(AttachmentBehavior.State state) {
        // given
        SwAttachment file = new SwAttachment("file", "Notes.txt").setDescription("Status in text").setState(state);

        // when
        render(file);

        // then
        assertThat(html()).contains("data-state=\"" + state.name().toLowerCase(Locale.ROOT) + "\"", "aria-busy=\"true\"")
                .doesNotContain("aria-live=", "role=\"alert\"");
    }

    @ParameterizedTest
    @EnumSource(value = AttachmentBehavior.State.class, names = {"IDLE", "ERROR"})
    void givenAStateWithoutWork_whenTheAttachmentRenders_thenItHasTheStateButIsntBusyOrAnnounced(AttachmentBehavior.State state) {
        // given
        SwAttachment file = new SwAttachment("file", "Notes.txt").setDescription("Status in text").setState(state);

        // when
        render(file);

        // then
        assertThat(html()).contains("data-state=\"" + state.name().toLowerCase(Locale.ROOT) + "\"")
                .doesNotContain(BUSY, "aria-live=", "role=\"alert\"");
    }

    @Test
    void givenTheDoneState_whenTheAttachmentRenders_thenItHasNoStateAndIsntBusy() {
        // given
        SwAttachment file = new SwAttachment("file", "Notes.txt").setDescription("Status in text").setState(AttachmentBehavior.State.DONE);

        // when
        render(file);

        // then
        assertThat(html()).doesNotContain(STATE, BUSY, "aria-live=", "role=\"alert\"");
    }

    @ParameterizedTest
    @EnumSource(AttachmentBehavior.State.class)
    void givenARenderedStateSetBackToDone_whenTheAttachmentRendersAgain_thenTheStateAndBusyAreGone(AttachmentBehavior.State state) {
        // given
        SwAttachment file = new SwAttachment("file", "Notes.txt").setDescription("Status in text").setState(state);
        render(file);
        file.setState(AttachmentBehavior.State.DONE);

        // when
        render(file);

        // then
        assertThat(html()).doesNotContain(STATE, BUSY);
    }

    @ParameterizedTest
    @CsvSource({"SMALL, sm", "EXTRA_SMALL, xs"})
    void givenASizeWithVerticalFullWidth_whenTheAttachmentRenders_thenAllThreeAreWritten(AttachmentBehavior.Size size, String value) {
        // given
        SwAttachment file = new SwAttachment("file", "Notes").setSize(size)
                .setOrientation(AttachmentBehavior.Orientation.VERTICAL).setFullWidth(true);

        // when
        render(file);

        // then
        assertThat(html()).contains("data-size=\"" + value + "\"", "data-orientation=\"vertical\"", "data-width=\"full\"");
    }

    @Test
    void givenTheDefaultSizeWithVerticalFullWidth_whenTheAttachmentRenders_thenOnlyTheOrientationAndWidthAreWritten() {
        // given
        SwAttachment file = new SwAttachment("file", "Notes").setSize(AttachmentBehavior.Size.DEFAULT)
                .setOrientation(AttachmentBehavior.Orientation.VERTICAL).setFullWidth(true);

        // when
        render(file);

        // then
        assertThat(html()).contains("data-orientation=\"vertical\"", "data-width=\"full\"").doesNotContain("data-size=");
    }

    @Test
    void givenAnImageBesideTheFilename_whenTheAttachmentRenders_thenTheThumbnailIsDecorativeWithAFallback() {
        // given
        SwAttachment file = thumbnail();

        // when
        render(file);

        // then
        assertThat(html()).contains("data-variant=\"image\"", "src=\"/hills.svg\"", "alt=\"\"", "sw-attachment-fallback");
    }

    @Test
    void givenAnImageWithoutTheFilename_whenTheAttachmentRenders_thenTheMediaIsNamedByTheTitle() {
        // given
        SwAttachment file = thumbnail().setShowContent(false);

        // when
        render(file);

        // then
        assertThat(html()).contains("alt=\"Green hills\"", "role=\"img\"", "aria-label=\"Green hills\"")
                .doesNotContain("sw-attachment-content");
    }

    @Test
    void givenAnImageWithoutTheFilenameAndWithAnAlt_whenTheAttachmentRenders_thenTheMediaIsNamedByTheAlt() {
        // given
        SwAttachment file = thumbnail().setShowContent(false).setImageAlt("A winding trail");

        // when
        render(file);

        // then
        assertThat(html()).contains("alt=\"A winding trail\"", "aria-label=\"A winding trail\"");
    }

    @Test
    void givenABlankImageAddress_whenTheAttachmentRenders_thenThereIsNoImage() {
        // given
        SwAttachment file = thumbnail().setImageUrl(" ");

        // when
        render(file);

        // then
        assertThat(html()).doesNotContain("<img", "data-variant=\"image\"");
    }

    @Test
    void givenALink_whenTheAttachmentRenders_thenItIsANativeNamedLinkAfterTheTitle() {
        // given
        SwAttachment file = linked();

        // when
        render(file);

        // then
        assertThat(html()).contains("href=\"/files/notes?download=1&amp;v=2\"", "aria-label=\"Open Notes\"");
        assertThat(html().indexOf("sw-attachment-trigger")).isGreaterThan(html().indexOf("sw-attachment-title"));
    }

    @Test
    void givenADisabledAttachmentWithALink_whenItRenders_thenTheLinkHasNoAddressAndIsOutOfTheTabOrder() {
        // given
        SwAttachment file = linked();
        file.setEnabled(false);

        // when
        render(file);

        // then
        assertThat(html()).contains("aria-disabled=\"true\"", "tabindex=\"-1\"").doesNotContain("href=\"/files/");
    }

    @Test
    void givenAPreviewDialog_whenTheAttachmentRenders_thenANamedButtonOpensThatDialogNativelyWithoutSubmitting() {
        // given
        var dialog = new WebMarkupContainer("dialog");
        dialog.setMarkupId("preview-dialog");

        // when
        render(new SwAttachment("file", "Picture").setPreview(dialog, "Preview Picture"));

        // then
        assertThat(html()).contains("<button", "commandfor=\"preview-dialog\"", "command=\"show-modal\"", "type=\"button\"",
                "aria-label=\"Preview Picture\"");
    }

    @Test
    void givenOwnMediaAndActions_whenTheAttachmentRenders_thenTheyReplaceTheFallback() {
        // given
        SwAttachment file = new SwAttachment("file", "Notes").setMedia(new Label(SwAttachment.MEDIA_ID, "Custom media"))
                .setActions(new Label(SwAttachment.ACTIONS_ID, "Download actions"));

        // when
        render(file);

        // then
        assertThat(html()).contains("Custom media", "Download actions", "sw-attachment-actions").doesNotContain("sw-attachment-fallback");
    }

    @Test
    void givenAnAttachment_whenMediaActionsOrATriggerHaveAnotherId_thenTheyAreRefused() {
        // given
        SwAttachment file = new SwAttachment("file", "Notes");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> file.setMedia(new Label("wrong")));
        assertThatIllegalArgumentException().isThrownBy(() -> file.setActions(new Label("wrong")));
        assertThatIllegalArgumentException().isThrownBy(() -> file.setTrigger(new Label("wrong")));
    }

    @Test
    void givenATitleModel_whenTheAttachmentRendersTwice_thenItIsReadAndDetachedOncePerRender() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        SwAttachment file = new SwAttachment("file", tracked("Notes", reads, detaches)).setShowContent(false);
        render(file);
        int readsAfterFirst = reads.get();
        int detachesAfterFirst = detaches.get();

        // when
        render(file);

        // then
        assertThat(readsAfterFirst).isEqualTo(1);
        assertThat(detachesAfterFirst).isEqualTo(1);
        assertThat(reads.get()).isEqualTo(2);
        assertThat(detaches.get()).isEqualTo(2);
    }

    @Test
    void givenALinkWithoutAName_whenTheAttachmentRenders_thenTheDevelopmentAccessibilityCheckFails() {
        // given
        SwAttachment file = new SwAttachment("file", "Notes").setLink("/notes", "");

        // when / then
        assertThatThrownBy(() -> render(file)).hasStackTraceContaining("has no accessible name");
    }

    @Test
    void givenAnOutlinedDisabledButton_whenTheActionBehaviorStylesIt_thenItKeepsItsLookAndNativeDisabledState() {
        // given
        var action = new WebMarkupContainer("action");
        action.add(new ButtonBehavior(ButtonBehavior.Variant.OUTLINE), Sw.Behaviors.attachmentAction().setLabel("Remove Notes"));
        action.setEnabled(false);

        // when
        renderOn(action, "<button wicket:id='action'></button>");

        // then
        assertThat(html()).contains("sw-attachment-action", "aria-label=\"Remove Notes\"", "disabled=\"disabled\"", "type=\"button\"",
                "data-variant=\"outline\"").doesNotContain("data-size=\"icon\"");
    }

    @Test
    void givenAPlainDownloadLink_whenTheActionBehaviorStylesIt_thenItIsACompactGhostButtonKeepingItsDownload() {
        // given
        var action = new WebMarkupContainer("action");
        action.add(Sw.Behaviors.attachmentAction().setLabel("Download Notes"));

        // when
        renderOn(action, "<a wicket:id='action' href='/notes' download='notes.txt'></a>");

        // then
        assertThat(html()).contains("data-variant=\"ghost\"", "data-size=\"icon\"", "download=\"notes.txt\"");
    }

    @Test
    void givenAnActionWithoutAName_whenItRenders_thenTheDevelopmentAccessibilityCheckFails() {
        // given
        var unnamed = new WebMarkupContainer("action");
        unnamed.add(Sw.Behaviors.attachmentAction());

        // when / then
        assertThatThrownBy(() -> renderOn(unnamed, "<button wicket:id='action'></button>")).hasStackTraceContaining("has no accessible name");
    }

    @Test
    void givenALabelledListGroup_whenItRenders_thenItIsANamedFocusableGroup() {
        // given
        SwAttachmentGroup group = group(Model.of("Project files"));

        // when
        renderOn(group, "<div wicket:id='group'></div>");

        // then
        assertThat(html()).contains("role=\"group\"", "aria-label=\"Project files\"", "tabindex=\"0\"").doesNotContain("data-layout=");
    }

    @Test
    void givenARenderedGroupChangedToAGridWithANewLabel_whenItRendersAgain_thenItIsANamedGridWhoseRowsArentFocusable() {
        // given
        var label = Model.of("Project files");
        SwAttachmentGroup group = group(label);
        renderOn(group, "<div wicket:id='group'></div>");
        group.setLayout(AttachmentGroupBehavior.Layout.GRID);
        label.setObject("Gallery");

        // when
        renderOn(group, "<div wicket:id='group'></div>");

        // then
        assertThat(html()).contains("data-layout=\"grid\"", "aria-label=\"Gallery\"").doesNotContain("tabindex=");
    }

    @Test
    void givenAGroupWhoseLabelBecameBlank_whenItRendersAgain_thenItIsNoGroupAndNotFocusable() {
        // given
        var label = Model.of("Project files");
        SwAttachmentGroup group = group(label);
        renderOn(group, "<div wicket:id='group'></div>");
        label.setObject(" ");

        // when
        renderOn(group, "<div wicket:id='group'></div>");

        // then
        assertThat(html()).doesNotContain("role=\"group\"", "tabindex=");
    }

    @Test
    void givenMarkupLabelledByAHeading_whenTheGroupBehaviorStylesIt_thenItIsAFocusableGroupKeepingThatName() {
        // given
        var group = new WebMarkupContainer("group");
        group.add(Sw.Behaviors.attachmentGroup());

        // when
        renderOn(group, "<div wicket:id='group' aria-labelledby='files-title'></div>");

        // then
        assertThat(html()).contains("role=\"group\"", "tabindex=\"0\"", "aria-labelledby=\"files-title\"");
    }

    @Test
    void givenAnArticle_whenTheAttachmentBehaviorStylesItWithTheErrorState_thenItKeepsItsContentAndHasTheState() {
        // given
        var file = new WebMarkupContainer("file");
        file.add(Sw.Behaviors.attachment().setState(AttachmentBehavior.State.ERROR));

        // when
        renderOn(file, "<article wicket:id='file'><p>Upload failed</p></article>");

        // then
        assertThat(html()).contains("<article", "sw-attachment", "data-state=\"error\"", "Upload failed");
    }

    @Test
    void givenDescriptionImageAndAltModels_whenTheAttachmentRendersTwice_thenEachIsReadAndDetachedOncePerRender() {
        // given
        var reads = new AtomicInteger();
        var detaches = new AtomicInteger();
        SwAttachment file = withTrackedModels(reads, detaches);
        render(file);
        int readsAfterFirst = reads.get();
        int detachesAfterFirst = detaches.get();

        // when
        render(file);

        // then
        assertThat(readsAfterFirst).isEqualTo(3);
        assertThat(detachesAfterFirst).isEqualTo(3);
        assertThat(reads.get()).isEqualTo(6);
        assertThat(detaches.get()).isEqualTo(6);
    }

    @Test
    void givenANullAltModel_whenAThumbnailBesideTheFilenameRenders_thenItIsDecorative() {
        // given
        SwAttachment file = new SwAttachment("file", "Landscape").setImageUrl("/picture.svg").setImageAlt(Model.of((String) null));

        // when
        render(file);

        // then
        assertThat(html()).contains("alt=\"\"");
    }

    @Test
    void givenANullAltModel_whenTheImageRendersWithoutTheFilename_thenTheMediaIsNamedByTheTitle() {
        // given
        SwAttachment file = new SwAttachment("file", "Landscape").setImageUrl("/picture.svg").setImageAlt(Model.of((String) null))
                .setShowContent(false);

        // when
        render(file);

        // then
        assertThat(html()).contains("alt=\"Landscape\"", "aria-label=\"Landscape\"", "aria-hidden=\"true\"");
    }
}

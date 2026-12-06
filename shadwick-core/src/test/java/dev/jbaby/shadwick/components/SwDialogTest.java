package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.components.form.SwTextField;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.feedback.DefaultCleanupFeedbackMessageFilter;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SwDialogTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** An edit dialog with a required field, opened from the server, optionally inside an outer form. */
    public static class DialogPage extends WebPage implements IMarkupResourceStreamProvider {

        public final Model<String> name = Model.of("Ada");
        public final SwTextField<String> nameField;
        public final SwDialog dialog;
        public int confirmed;
        public int closed;
        public int outerSubmitted;
        public String rejectName;
        public boolean reopenOnConfirm;
        public boolean rejectOnDialog;
        private final boolean nested;

        public DialogPage(boolean nested) {
            this.nested = nested;
            MarkupContainer parent = this;
            if (nested) {
                Form<Void> outer = new Form<Void>("outer") {
                    @Override
                    protected void onSubmit() {
                        outerSubmitted++;
                    }
                };
                add(outer);
                parent = outer;
            }

            dialog = new SwDialog("dialog", Model.of("Edit")) {
                @Override
                protected void onConfirm(AjaxRequestTarget target) {
                    if (rejectOnDialog) {
                        error("Something went wrong.");
                        return;
                    }
                    if (name.getObject().equals(rejectName)) {
                        nameField.getInput().error("That name is taken.");
                        return;
                    }
                    confirmed++;
                    if (reopenOnConfirm) {
                        open(target); // e.g. for the next record
                    }
                }

                @Override
                protected void onClose(AjaxRequestTarget target) {
                    closed++;
                }
            };
            nameField = new SwTextField<String>("name", "Name", name).setRequired(true);
            Fragment body = new Fragment(SwDialog.CONTENT_ID, "fields", this);
            body.add(nameField);
            dialog.setContent(body);
            parent.add(dialog);

            add(new AjaxLink<Void>("open") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    dialog.open(target);
                }
            });
            add(new AjaxLink<Void>("openOnce") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    dialog.open(new Label(SwDialog.CONTENT_ID, "Just this once"), target);
                }
            });
            add(new AjaxLink<Void>("refresh") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    target.add(dialog);
                }
            });
            add(new AjaxLink<Void>("close") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    dialog.close(target);
                }
            });
            add(new AjaxLink<Void>("closeAndOpen") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    dialog.close(target);
                    dialog.open(target); // e.g. the next record
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            String dialogTag = "<div wicket:id='dialog'></div>";
            return new StringResourceStream("<html><body>"
                    + (nested ? "<form wicket:id='outer'>" + dialogTag + "</form>" : dialogTag)
                    + "<a wicket:id='open'>Edit</a><a wicket:id='openOnce'>Once</a>"
                    + "<a wicket:id='refresh'>Refresh</a><a wicket:id='close'>Close</a><a wicket:id='closeAndOpen'>Next</a>"
                    + "<wicket:fragment wicket:id='fields'><div wicket:id='name'></div></wicket:fragment>"
                    + "</body></html>");
        }
    }

    /** A dialog on a tag that deployment mode leaves out, opened from the server. */
    public static class ContainerPage extends WebPage implements IMarkupResourceStreamProvider {
        public final SwDialog dialog = new SwDialog("dialog", "Title");

        public ContainerPage() {
            add(dialog);
            add(new AjaxLink<Void>("open") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    dialog.open(target);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><wicket:container wicket:id='dialog'></wicket:container>"
                    + "<a wicket:id='open'>Open</a></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester dialogTag() {
        return TagTester.createTagByName(html(), "dialog");
    }

    /** The id of the panel around the dialog element. */
    private String rootId() {
        return tester.getTagByWicketId("dialog").getAttribute("id");
    }

    private String formId() {
        return tester.getTagByWicketId("form").getAttribute("id");
    }

    private String rendered(String id) {
        return "<component id=\"" + id + "\"";
    }

    private void confirmWithName(String name) {
        tester.newFormTester("dialog:dialog:form").setValue("content:name:input", name);
        confirm();
    }

    private void confirm() {
        tester.executeAjaxEvent("dialog:dialog:form:confirm", "click");
    }

    private void closeInTheBrowser() {
        tester.executeAjaxEvent("dialog:dialog", "close");
    }

    @Test
    void whenTheDialogRenders_thenItsFormIsADirectChildOfTheDialogElement() {
        // when
        tester.startPage(new DialogPage(false));

        // then
        TagTester form = dialogTag().getChild("form");
        assertThat(form).isNotNull();
        assertThat(form.getAttribute("class")).isEqualTo("sw-dialog-form");
    }

    @Test
    void givenNoTriggerLabel_whenTheDialogRenders_thenThereIsNoTriggerButton() {
        // given
        DialogPage page = new DialogPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(html()).doesNotContain("command=\"show-modal\"");
    }

    @Test
    void givenAChangedModel_whenTheDialogIsOpened_thenItIsRenderedAgainWithTheModelAndShown() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        String root = rootId();
        page.name.setObject("Grace");

        // when
        tester.clickLink("open");

        // then
        assertThat(page.dialog.isOpen()).isTrue();
        assertThat(html()).contains(rendered(root), "value=\"Grace\"", "Shadwick.showDialog(");
    }

    @Test
    void givenAnOpenDialog_whenItIsClosedAndOpenedAgainInOneRequest_thenItStaysOpen() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        tester.clickLink("closeAndOpen");

        // then
        assertThat(page.closed).isEqualTo(1);
        assertThat(page.dialog.isOpen()).isTrue();
        assertThat(html()).contains("Shadwick.showDialog(").doesNotContain(".close()");
    }

    @Test
    void whenTheDialogRenders_thenThePanelRendersItsOwnTagWithAnIdSoItCanBeRenderedAgain() {
        // when
        tester.startPage(new DialogPage(false));

        // then
        TagTester panel = tester.getTagByWicketId("dialog");
        assertThat(panel.getName()).isEqualTo("div");
        assertThat(panel.getAttribute("class")).isEqualTo("sw-dialog-root");
        assertThat(panel.getAttribute("id")).isNotBlank();
    }

    @Test
    void givenADialog_whenItIsOpenedWithoutATarget_thenItIsOpen() {
        // given
        DialogPage page = new DialogPage(false);

        // when
        SwDialog opened = page.dialog.open();

        // then
        assertThat(opened).isSameAs(page.dialog);
        assertThat(page.dialog.isOpen()).isTrue();
    }

    @Test
    void givenADialogOpenedWithoutATarget_whenThePageRenders_thenTheDialogIsShownFadingIn() {
        // given
        DialogPage page = new DialogPage(false);
        page.dialog.open();

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("Shadwick.showDialog(\"" + dialogTag().getAttribute("id") + "\")");
        assertThat(dialogTag().getAttribute("data-sw-instant")).isNull();
    }

    @Test
    void givenAClosedDialog_whenThePageRenders_thenItIsNotShown() {
        // given
        DialogPage page = new DialogPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(html()).doesNotContain("Shadwick.showDialog(");
    }

    @Test
    void whenASheetAndAConfirmDialogAreOpenedWithoutATarget_thenTheyAreOpen() {
        // when
        SwSheet sheet = new SwSheet("sheet", "Edit").open();
        SwConfirmDialog confirm = new SwConfirmDialog("confirm").open();

        // then
        assertThat(sheet.isOpen()).isTrue();
        assertThat(confirm.isOpen()).isTrue();
    }

    @Test
    void givenAClosedDialog_whenItIsRenderedAgain_thenItIsNotShown() {
        // given
        tester.startPage(new DialogPage(false));
        String root = rootId();

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains(rendered(root)).doesNotContain("Shadwick.showDialog(");
    }

    @Test
    void givenAnOpenDialog_whenItIsRenderedAgain_thenItStaysOpen() {
        // given
        tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("Shadwick.showDialog(");
    }

    @Test
    void whenTheDialogRenders_thenTheBrowserReportsOnlyClosesTheServerDidntAskForOnTheElementTheyHappenedTo() {
        // when
        tester.startPage(new DialogPage(false));

        // then
        assertThat(html()).contains("data-sw-closing").contains("var d=attrs.event&&attrs.event.target;if(!d||!d.isConnected)");
    }

    @Test
    void givenAnOpenDialog_whenItIsClosedInTheBrowser_thenTheServerKnowsAndOnCloseRuns() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        closeInTheBrowser();

        // then
        assertThat(page.dialog.isOpen()).isFalse();
        assertThat(page.closed).isEqualTo(1);
    }

    @Test
    void givenAClosedDialog_whenTheServerClosesIt_thenOnCloseDoesntRun() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));

        // when
        tester.clickLink("close");

        // then
        assertThat(page.closed).isZero();
    }

    @Test
    void givenAnOpenDialog_whenTheServerClosesIt_thenOnCloseRunsAndTheBrowserClosesItMarkedSoItIsntReportedBack() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        tester.clickLink("close");

        // then
        assertThat(page.closed).isEqualTo(1);
        assertThat(page.dialog.isOpen()).isFalse();
        assertThat(html()).contains("setAttribute('data-sw-closing','')").contains(".close()");
    }

    @Test
    void givenADialogTheServerClosed_whenItClosesItAgain_thenOnCloseDoesntRunAgain() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        tester.clickLink("open");
        tester.clickLink("close");

        // when
        tester.clickLink("close");

        // then
        assertThat(page.closed).isEqualTo(1);
    }

    @Test
    void givenADialog_whenItIsOpenedWithContentOfItsOwn_thenItShowsThatContent() {
        // given
        tester.startPage(new DialogPage(false));

        // when
        tester.clickLink("openOnce");

        // then
        assertThat(tester.getTagByWicketId("content").getValue()).isEqualTo("Just this once");
    }

    @Test
    void givenContentOpenedWithTheDialog_whenItIsClosedInTheBrowser_thenTheFormIsRenderedAgainWithoutThatContent() {
        // given
        tester.startPage(new DialogPage(false));
        String form = formId();
        tester.clickLink("openOnce");

        // when
        closeInTheBrowser();

        // then
        assertThat(html()).contains(rendered(form)).doesNotContain("Just this once");
    }

    @Test
    void givenContentOpenedWithTheDialog_whenTheServerClosesIt_thenTheFormIsNotRenderedSoTheContentFadesOutWithTheDialog() {
        // given
        tester.startPage(new DialogPage(false));
        String form = formId();
        tester.clickLink("openOnce");

        // when
        tester.clickLink("close");

        // then
        assertThat(html()).doesNotContain(rendered(form));
    }

    @Test
    void givenContentOpenedWithTheDialogThatTheServerClosed_whenTheDialogOpensAgain_thenThatContentIsGone() {
        // given
        tester.startPage(new DialogPage(false));
        tester.clickLink("openOnce");
        tester.clickLink("close");

        // when
        tester.clickLink("open");

        // then
        assertThat(html()).doesNotContain("Just this once");
    }

    @Test
    void givenAFailedConfirm_whenTheDialogIsClosedInTheBrowser_thenTheFormShowsTheModelsWithoutTheInputOrItsError() {
        // given
        tester.getApplication().getApplicationSettings().setFeedbackMessageCleanupFilter(new DefaultCleanupFeedbackMessageFilter());
        tester.startPage(new DialogPage(false));
        String form = formId();
        tester.clickLink("open");
        confirmWithName("");

        // when
        closeInTheBrowser();

        // then
        assertThat(html()).contains(rendered(form), "value=\"Ada\"").doesNotContain("is required");
    }

    @Test
    void whenTheDialogRenders_thenTheBrowserReportsItOutOfSightAfterTheTransitionUnlessItWasOpenedAgain() {
        // when
        tester.startPage(new DialogPage(false));

        // then
        assertThat(html()).contains("\"tr\":{").contains("\"d\":150").contains("return !d.open;");
    }

    @Test
    void givenAClosedDialog_whenItIsOpened_thenItFadesIn() {
        // given
        tester.startPage(new DialogPage(false));

        // when
        tester.clickLink("open");

        // then
        assertThat(dialogTag().getAttribute("data-sw-instant")).isNull();
    }

    @Test
    void givenAnOpenDialog_whenItIsRenderedAgain_thenItShowsAtOnce() {
        // given
        tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        tester.clickLink("refresh");

        // then
        assertThat(dialogTag().hasAttribute("data-sw-instant")).isTrue();
    }

    @Test
    void givenAnOpenDialog_whenItIsOpenedAgain_thenItShowsAtOnce() {
        // given
        tester.startPage(new DialogPage(false));
        tester.clickLink("open");

        // when
        tester.clickLink("open");

        // then
        assertThat(dialogTag().hasAttribute("data-sw-instant")).isTrue();
    }

    @Test
    void givenATrigger_whenTheDialogRenders_thenItIsNotOpen() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setTrigger("Open");

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(dialog.isOpen()).isFalse();
    }

    @Test
    void givenATrigger_whenItIsClicked_thenTheServerKnowsTheDialogIsOpen() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setTrigger("Open");
        tester.startComponentInPage(dialog);

        // when
        tester.executeAjaxEvent("dialog:trigger", "click");

        // then
        assertThat(dialog.isOpen()).isTrue();
    }

    @Test
    void givenValidInput_whenConfirmed_thenTheModelIsUpdatedOnConfirmRunsAndTheDialogCloses() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));

        // when
        confirmWithName("Grace");

        // then
        assertThat(page.confirmed).isEqualTo(1);
        assertThat(page.closed).isEqualTo(1);
        assertThat(page.dialog.isOpen()).isFalse();
        assertThat(page.name.getObject()).isEqualTo("Grace");
        assertThat(html()).contains(".close()");
    }

    @Test
    void givenOnConfirmOpensTheDialogAgain_whenConfirmed_thenItStaysOpen() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        page.reopenOnConfirm = true;
        tester.clickLink("open");

        // when
        confirm();

        // then
        assertThat(page.confirmed).isEqualTo(1);
        assertThat(page.closed).isZero();
        assertThat(page.dialog.isOpen()).isTrue();
        assertThat(html()).contains("Shadwick.showDialog(").doesNotContain(".close()");
    }

    @Test
    void givenInvalidInput_whenConfirmed_thenTheDialogStaysOpenWithTheErrorShownInPlaceByTheField() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        String form = formId();

        // when
        confirmWithName("");

        // then
        assertThat(page.confirmed).isZero();
        assertThat(html()).doesNotContain(".close()").doesNotContain(rendered(form))
                .contains("Shadwick.fieldFeedback(").contains("'Name' is required.");
    }

    @Test
    void givenOnConfirmReportsAnErrorOnTheDialog_whenConfirmed_thenTheFormIsRenderedAgainAndTheDialogStaysOpen() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        String form = formId();
        page.rejectOnDialog = true;

        // when
        confirm();

        // then
        assertThat(html()).contains(rendered(form)).doesNotContain(".close()");
    }

    @Test
    void givenOnConfirmReportsAnErrorOnTheField_whenConfirmed_thenTheDialogStaysOpenShowingIt() {
        // given
        DialogPage page = tester.startPage(new DialogPage(false));
        page.rejectName = "Taken";

        // when
        confirmWithName("Taken");

        // then
        assertThat(html()).doesNotContain(".close()").contains("That name is taken.");
    }

    @Test
    void givenInputLeftFromAFailedConfirm_whenTheDialogIsOpened_thenItShowsTheModelWithoutTheError() {
        // given
        tester.startPage(new DialogPage(false));
        confirmWithName("");
        tester.cleanupFeedbackMessages();

        // when
        tester.clickLink("open");

        // then
        assertThat(html()).contains("value=\"Ada\"").doesNotContain("is required");
    }

    @Test
    void givenADialogInsideAnotherForm_whenItRenders_thenItsFormIsANestedFormDiv() {
        // given
        DialogPage page = new DialogPage(true);

        // when
        tester.startPage(page);

        // then
        TagTester nested = tester.getTagByWicketId("form");
        assertThat(nested.getName()).isEqualTo("div");
        assertThat(nested.getAttribute("class")).isEqualTo("sw-dialog-form");
    }

    @Test
    void givenADialogInsideAnotherForm_whenItIsConfirmed_thenOnlyItsOwnFormIsSubmitted() {
        // given
        DialogPage page = tester.startPage(new DialogPage(true));
        tester.newFormTester("outer:dialog:dialog:form").setValue("content:name:input", "Grace");

        // when
        tester.executeAjaxEvent("outer:dialog:dialog:form:confirm", "click");

        // then
        assertThat(page.confirmed).isEqualTo(1);
        assertThat(page.outerSubmitted).isZero();
        assertThat(page.name.getObject()).isEqualTo("Grace");
    }

    @Test
    void givenADialogInsideAnotherForm_whenItRenders_thenConfirmIsNoSubmitButtonEnterInThatFormCouldClick() {
        // given
        DialogPage page = new DialogPage(true);

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("confirm").getAttribute("type")).isEqualTo("button");
    }

    @Test
    void givenADialogInItsOwnForm_whenItRenders_thenConfirmIsASubmitButton() {
        // given
        DialogPage page = new DialogPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("confirm").getAttribute("type")).isEqualTo("submit");
    }

    @Test
    void givenADialogOnAWicketContainerInDeploymentMode_whenThePageRenders_thenTheDialogElementHasAnIdOfItsOwn() {
        // given
        tester.getApplication().getMarkupSettings().setStripWicketTags(true);

        // when
        tester.startPage(ContainerPage.class);

        // then
        assertThat(html()).doesNotContain("wicket:container");
        assertThat(dialogTag().getAttribute("id")).isNotBlank();
    }

    @Test
    void givenADialogOnAWicketContainerInDeploymentMode_whenItIsOpened_thenTheDialogElementIsRenderedAgainByItsIdAndShown() {
        // given
        tester.getApplication().getMarkupSettings().setStripWicketTags(true);
        tester.startPage(ContainerPage.class);
        String dialog = dialogTag().getAttribute("id");

        // when
        tester.clickLink("open");

        // then
        assertThat(html()).contains(rendered(dialog), "Shadwick.showDialog(");
    }

    @Test
    void givenAClosedDialogWithAnEmptyRequiredFieldInsideAnotherForm_whenThatFormIsSubmitted_thenTheDialogsFieldsAreLeftOut() {
        // given
        DialogPage page = tester.startPage(new DialogPage(true));
        FormTester formTester = tester.newFormTester("outer");
        formTester.setValue("dialog:dialog:form:content:name:input", "");

        // when
        formTester.submit();

        // then
        assertThat(page.outerSubmitted).isEqualTo(1);
        assertThat(page.name.getObject()).isEqualTo("Ada");
        assertThat(html()).doesNotContain("is required");
    }

    @Test
    void whenADialogRenders_thenItsButtonsAreLabelledFromTheResources() {
        // when
        tester.startComponentInPage(new SwDialog("dialog", "Delete item"));

        // then
        assertThat(tester.getTagByWicketId("cancelLabel").getValue()).isEqualTo("Cancel");
        assertThat(tester.getTagByWicketId("confirmLabel").getValue()).isEqualTo("Confirm");
    }

    @Test
    void givenButtonLabelsAndADestructiveConfirm_whenTheDialogRenders_thenTheButtonsHaveThem() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Delete item")
                .setCancelLabel("Keep it")
                .setConfirmLabel("Delete")
                .setConfirmVariant(ButtonBehavior.Variant.DESTRUCTIVE);

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(tester.getTagByWicketId("cancelLabel").getValue()).isEqualTo("Keep it");
        assertThat(tester.getTagByWicketId("confirmLabel").getValue()).isEqualTo("Delete");
        assertThat(tester.getTagByWicketId("confirm").getAttribute("data-variant")).isEqualTo("destructive");
    }

    @Test
    void givenADialog_whenContentWithAnotherIdIsSet_thenItIsRefusedNamingTheContentId() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title");

        // when / then
        assertThatIllegalArgumentException()
                .isThrownBy(() -> dialog.setContent(new Label("body", "Hi")))
                .withMessageContaining("SwDialog.CONTENT_ID");
    }

    @Test
    void whenTheDialogRenders_thenItIsShadcnsDialogNamedByItsTitleHeading() {
        // when
        tester.startPage(new DialogPage(false));

        // then
        assertThat(dialogTag().getAttribute("class")).isEqualTo("sw-dialog");
        assertThat(dialogTag().getAttribute("closedby")).isEqualTo("any");
        TagTester title = TagTester.createTagByAttribute(html(), "class", "sw-dialog-title");
        assertThat(title.getAttribute("role")).isEqualTo("heading");
        assertThat(title.getAttribute("aria-level")).isEqualTo("2");
        assertThat(title.getValue()).isEqualTo("Edit");
        assertThat(dialogTag().getAttribute("aria-labelledby")).isEqualTo(title.getAttribute("id"));
    }

    @Test
    void givenNoDescription_whenTheDialogRenders_thenItHasNoneAndNothingPointsToOne() {
        // given
        DialogPage page = new DialogPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(dialogTag().getAttribute("aria-describedby")).isNull();
        assertThat(html()).doesNotContain("sw-dialog-description");
    }

    @Test
    void givenADescription_whenTheDialogRenders_thenItIsAParagraphDescribingTheDialog() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Delete item").setDescription("This action cannot be undone.");

        // when
        tester.startComponentInPage(dialog);

        // then
        TagTester description = TagTester.createTagByAttribute(html(), "class", "sw-dialog-description");
        assertThat(description.getName()).isEqualTo("p");
        assertThat(description.getValue()).isEqualTo("This action cannot be undone.");
        assertThat(dialogTag().getAttribute("aria-describedby")).isEqualTo(description.getAttribute("id"));
    }

    @Test
    void whenADialogRenders_thenItHasANamedGhostCloseButtonThatClosesIt() {
        // when
        tester.startComponentInPage(new SwDialog("dialog", "Title"));

        // then
        TagTester close = tester.getTagByWicketId("close");
        assertThat(close.getAttribute("class")).isEqualTo("sw-dialog-close sw-button");
        assertThat(close.getAttribute("data-variant")).isEqualTo("ghost");
        assertThat(close.getAttribute("aria-label")).isEqualTo("Close");
        assertThat(close.getAttribute("command")).isEqualTo("close");
        assertThat(close.getAttribute("commandfor")).isEqualTo(dialogTag().getAttribute("id"));
    }

    @Test
    void whenADialogRenders_thenTheCloseButtonComesLastSoOpeningFocusesTheFirstFieldOrButton() {
        // when
        tester.startComponentInPage(new SwDialog("dialog", "Title"));

        // then
        assertThat(html().indexOf("sw-dialog-close")).isGreaterThan(html().indexOf("sw-dialog-footer"));
    }

    @Test
    void givenNoCloseButton_whenTheDialogRenders_thenItHasNone() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setCloseButton(false);

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(tester.getTagByWicketId("close")).isNull();
    }

    @Test
    void givenATrigger_whenTheDialogRenders_thenItsButtonsAreShadcnButtonsAndTheTriggerOpensTheDialog() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setTrigger("Open");

        // when
        tester.startComponentInPage(dialog);

        // then
        TagTester trigger = tester.getTagByWicketId("trigger");
        assertThat(trigger.getAttribute("class")).isEqualTo("sw-button");
        assertThat(trigger.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(trigger.getAttribute("command")).isEqualTo("show-modal");
        assertThat(trigger.getAttribute("commandfor")).isEqualTo(dialogTag().getAttribute("id"));
        assertThat(tester.getTagByWicketId("cancel").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(tester.getTagByWicketId("confirm").getAttribute("data-variant")).isNull();
        assertThat(tester.getTagByWicketId("confirm").getAttribute("class")).isEqualTo("sw-button");
    }

    @Test
    void givenATriggerLabel_whenTheDialogRenders_thenTheTriggerShowsIt() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setTrigger("Open");

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(tester.getTagByWicketId("trigger").getValue()).contains("Open");
    }

    @Test
    void givenATriggerRemovedAgain_whenTheDialogRenders_thenThereIsNoTrigger() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title").setTrigger("Open");
        tester.startComponentInPage(dialog);
        dialog.setTrigger((IModel<String>) null);

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(tester.getTagByWicketId("trigger")).isNull();
    }

    @Test
    void givenADialog_whenItIsOpened_thenTheResponseHasNoInlineStylesOrHandlers() {
        // given
        tester.startPage(new DialogPage(false));

        // when
        tester.clickLink("open");

        // then
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }
}

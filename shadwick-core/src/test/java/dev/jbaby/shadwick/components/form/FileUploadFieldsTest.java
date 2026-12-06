package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwSubmitButton;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.upload.FileUpload;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.file.File;
import org.apache.wicket.util.lang.Bytes;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class FileUploadFieldsTest {
    private WicketTester tester;

    @TempDir
    Path directory;

    enum Kind { NATIVE, DROPZONE }

    /** An upload field and the model it writes the request's files to. */
    record Subject(BaseSwFileUpload<?> field, IModel<List<FileUpload>> model) {
    }

    /** A multipart form that records "name:content" of every file its upload model holds while it is submitted. */
    static class ReceivingForm extends Form<Void> {
        private final IModel<List<FileUpload>> files;
        private final List<String> received;

        ReceivingForm(IModel<List<FileUpload>> files, List<String> received) {
            super("form");
            this.files = files;
            this.received = received;
            setMultiPart(true);
        }

        @Override
        protected void onSubmit() {
            if (files.getObject() != null) {
                files.getObject().forEach(file -> received.add(file.getClientFileName() + ":" + new String(file.getBytes(), StandardCharsets.UTF_8)));
            }
        }
    }

    public static class Settings implements Serializable {
        public List<FileUpload> files;
    }

    /** A multipart form whose submit receives the first file of an inherited upload model. */
    static class InheritingForm extends Form<Settings> {
        private final Settings settings;
        private final List<String> received;

        InheritingForm(Settings settings, List<String> received) {
            super("form", new CompoundPropertyModel<>(settings));
            this.settings = settings;
            this.received = received;
            setMultiPart(true);
            add(new SwFileUpload("files", "Documents"));
        }

        @Override
        protected void onSubmit() {
            received.add(settings.files.get(0).getClientFileName());
        }
    }

    /** A required dropzone whose Ajax save clears the selection, and an unrelated Ajax button. */
    public static class AjaxPage extends WebPage implements IMarkupResourceStreamProvider {
        public AjaxPage() {
            SwFileDropzone files = new SwFileDropzone("files", "Documents", Model.ofList(new ArrayList<>())).setRequired(true);
            Form<Void> form = new Form<>("form");
            form.setMultiPart(true);
            form.add(files);
            form.add(SwSubmitButton.onSubmit("save", "Save", files::clearSelection));
            add(form);
            add(SwButton.onClick("elsewhere", "Elsewhere", target -> {
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><form wicket:id='form'><div wicket:id='files'></div>"
                    + "<button wicket:id='save'></button></form><button wicket:id='elsewhere'></button></body></html>");
        }
    }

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

    private TagTester tag(String wicketId) {
        return tester.getTagByWicketId(wicketId);
    }

    private static Subject subject(Kind kind) {
        IModel<List<FileUpload>> model = Model.ofList(new ArrayList<>());
        return new Subject(kind == Kind.NATIVE ? new SwFileUpload("files", "Attachments", model) : new SwFileDropzone("files", "Attachments", model), model);
    }

    private static SwFileDropzone dropzone(String label) {
        return new SwFileDropzone("files", label, Model.ofList(new ArrayList<>()));
    }

    private FormTester form(Subject subject, List<String> received) {
        return render(new ReceivingForm(subject.model(), received), subject.field());
    }

    private FormTester form(BaseSwFileUpload<?> field) {
        return form(new Subject(field, Model.ofList(new ArrayList<>())), new ArrayList<>());
    }

    private FormTester render(Form<?> form, BaseSwFileUpload<?> field) {
        if (field != null) {
            form.add(field);
        }
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='files'></div></form>"));
        return tester.newFormTester("form");
    }

    private File file(String name, String content) throws IOException {
        Path path = directory.resolve(name);
        Files.writeString(path, content);
        return new File(path.toString());
    }

    private void attach(FormTester form, String name, String content) throws IOException {
        form.setFile("files:input", file(name, content), "text/plain");
    }

    private static BaseSwFileUpload<?> described(Kind kind) {
        return subject(kind).field().setDescription("Up to three documents.").setAccept(".txt").setMaxFiles(3);
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnUploadOfUpToThreeTextFiles_whenItRenders_thenItIsALabelledDescribedNativeMultipleFileInputInAMultipartForm(Kind kind) {
        // given
        var field = described(kind);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("type")).isEqualTo("file");
        assertThat(tag("input").getAttribute("multiple")).isNotNull();
        assertThat(tag("input").getAttribute("accept")).isEqualTo(".txt");
        assertThat(tag("input").getAttribute("value")).isNull();
        assertThat(tag("label").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
        assertThat(tag("input").getAttribute("aria-describedby")).contains(tag("description").getAttribute("id"));
        assertThat(tag("form").getAttribute("enctype")).isEqualTo("multipart/form-data");
    }

    @Test
    void givenADropzoneOfUpToThreeFiles_whenItRenders_thenItsVisibleInputHasABrowseLabelAndTheLimitWithoutScriptUrls() {
        // given
        var field = described(Kind.DROPZONE);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("class")).isEqualTo("sw-file-upload-input");
        assertThat(tag("input").getAttribute("hidden")).isNull();
        assertThat(tag("browse").getName()).isEqualTo("label");
        assertThat(tag("browse").getAttribute("for")).isEqualTo(tag("input").getAttribute("id"));
        assertThat(tag("upload").getAttribute("data-max-files")).isEqualTo("3");
        assertThat(html()).doesNotContain("blob:", "x-data=");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnUpload_whenTwoFilesAreSubmitted_thenTheSubmitReadsBothAndTheModelIsEmptiedAfterTheRequest(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "one.txt", "alpha");
        attach(form, "two.txt", "beta");

        // when
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(received).containsExactly("one.txt:alpha", "two.txt:beta");
        assertThat(subject.model().getObject()).isNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredUpload_whenNoFileIsSubmitted_thenItIsInvalidAndRequired(Kind kind) {
        // given
        FormTester form = form(subject(kind).field().setRequired(true));

        // when
        form.submit();

        // then
        assertThat(tag("input").getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tag("error").getValue()).contains("required");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnOptionalUpload_whenNoFileIsSubmitted_thenThereIsNoError(Kind kind) {
        // given
        FormTester form = form(subject(kind).field());

        // when
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(tag("error").getValue()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenASingleFileUpload_whenItRenders_thenTheInputIsNotMultiple(Kind kind) {
        // given
        var field = subject(kind).field().setMultiple(false);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("multiple")).isNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenASingleFileUpload_whenTwoFilesAreForgedIntoTheRequest_thenTheServerRefusesThem(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        subject.field().setMultiple(false);
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "one.txt", "a");
        attach(form, "two.txt", "b");

        // when
        form.submit();

        // then
        assertThat(received).isEmpty();
        assertThat(tag("error").getValue()).contains("at most 1");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAThreeByteLimit_whenALargerFileIsSubmitted_thenTheServerRefusesIt(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        subject.field().setMaxFiles(1).setMaxFileSize(Bytes.bytes(3));
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "large.txt", "large");

        // when
        form.submit();

        // then
        assertThat(received).isEmpty();
        assertThat(tag("error").getValue()).contains("at most 3 bytes");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAOneFileLimit_whenTwoSmallFilesAreSubmitted_thenTheServerRefusesThem(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        subject.field().setMaxFiles(1).setMaxFileSize(Bytes.bytes(3));
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "one.txt", "a");
        attach(form, "two.txt", "b");

        // when
        form.submit();

        // then
        assertThat(tag("error").getValue()).contains("at most 1");
        assertThat(received).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredUpload_whenANamedEmptyFileIsSubmitted_thenItIsAccepted(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        subject.field().setRequired(true);
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "empty.txt", "");

        // when
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(received).containsExactly("empty.txt:");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledUpload_whenItRenders_thenTheInputIsDisabled(Kind kind) {
        // given
        var field = subject(kind).field();
        field.setEnabled(false);

        // when
        form(field);

        // then
        assertThat(tag("input").getAttribute("disabled")).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledUpload_whenAFileIsForgedIntoTheRequest_thenItIsIgnored(Kind kind) throws Exception {
        // given
        Subject subject = subject(kind);
        subject.field().setEnabled(false);
        List<String> received = new ArrayList<>();
        FormTester form = form(subject, received);
        attach(form, "one.txt", "a");

        // when
        form.submit();

        // then
        assertThat(received).isEmpty();
    }

    @Test
    void givenAnUploadOnACompoundPropertyModel_whenAFileIsSubmitted_thenThePropertyHoldsItOnlyDuringTheRequest() throws Exception {
        // given
        Settings settings = new Settings();
        List<String> received = new ArrayList<>();
        FormTester form = render(new InheritingForm(settings, received), null);
        attach(form, "inherited.txt", "data");

        // when
        form.submit();

        // then
        assertThat(received).containsExactly("inherited.txt");
        assertThat(settings.files).isNull();
    }

    @Test
    void givenUploadErrorsShownAfterAnAjaxSave_whenAnUnrelatedAjaxRequestFollows_thenItDoesNotTouchTheErrors() {
        // given
        tester.startPage(new AjaxPage());
        tester.executeAjaxEvent("form:save", "click");

        // when
        tester.clickLink("elsewhere");

        // then
        assertThat(html()).doesNotContain("Shadwick.fieldFeedback(");
    }

    @Test
    void givenARequiredDropzone_whenItIsSavedEmptyWithAjax_thenTheErrorIsShownInPlace() {
        // given
        tester.startPage(new AjaxPage());

        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "required");
    }

    @Test
    void givenADropzoneWhoseSaveClearsTheSelection_whenAFileIsSavedWithAjax_thenTheBrowserIsToldToClearIt() throws Exception {
        // given
        tester.startPage(new AjaxPage());
        attach(tester.newFormTester("form"), "x.txt", "data");

        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        assertThat(html()).contains("Shadwick.clearFileSelection(");
    }

    @Test
    void givenAnUpload_whenAMaximumOfZeroFilesIsSet_thenItIsRefused() {
        // given
        var field = new SwFileUpload("files", Model.ofList(new ArrayList<>()));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setMaxFiles(0));
    }

    @Test
    void givenAnUpload_whenAMaximumSizeOfZeroBytesIsSet_thenItIsRefused() {
        // given
        var field = new SwFileUpload("files", Model.ofList(new ArrayList<>()));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> field.setMaxFileSize(Bytes.bytes(0)));
    }

    @Test
    void givenASizeLimitRemovedWithNull_whenALargerFileIsSubmitted_thenItIsAccepted() throws Exception {
        // given
        IModel<List<FileUpload>> model = Model.ofList(new ArrayList<>());
        var field = new SwFileUpload("files", model).setMaxFileSize(Bytes.bytes(1)).setMaxFileSize(null);
        List<String> received = new ArrayList<>();
        FormTester form = form(new Subject(field, model), received);
        attach(form, "large.txt", "large");

        // when
        form.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(received).containsExactly("large.txt:large");
    }

    @Test
    void givenADropzone_whenItRenders_thenItHasFileAndRejectedAttachmentTemplatesInAListWithoutPreviews() {
        // given
        var dropzone = dropzone("Attachments");

        // when
        form(dropzone);

        // then
        assertThat(dropzone.getLayout()).isEqualTo(SwFileDropzone.Layout.LIST);
        assertThat(dropzone.isPreviews()).isFalse();
        assertThat(html()).contains("data-kind=\"file\"", "data-kind=\"rejected\"", "class=\"sw-attachment\" data-state=\"idle\"",
                "class=\"sw-attachment\" data-state=\"error\"", "sw-attachment-action", "sw-file-upload-cancel", "Cancel upload");
        assertThat(html()).doesNotContain("data-kind=\"image\"", "data-layout=", "data-previews", "sw-file-upload-name");
    }

    @Test
    void givenADropzone_whenItRenders_thenItCarriesTheUploadStateMessagesForItsScript() {
        // given
        var dropzone = dropzone("Attachments");

        // when
        form(dropzone);

        // then
        assertThat(tag("upload").getAttribute("data-message-uploading")).isEqualTo("Uploading · {0}");
        assertThat(tag("upload").getAttribute("data-message-uploading-indeterminate")).isEqualTo("Uploading");
        assertThat(tag("upload").getAttribute("data-message-processing")).isEqualTo("Processing");
        assertThat(tag("upload").getAttribute("data-message-failed")).isEqualTo("Upload failed");
        assertThat(tag("upload").getAttribute("data-message-done")).isEqualTo("Uploaded");
        assertThat(tag("upload").getAttribute("data-message-announce-uploading")).isEqualTo("Uploading {0} file(s).");
        assertThat(tag("upload").getAttribute("data-message-announce-cancelled")).isEqualTo("Upload cancelled.");
    }

    @Test
    void givenADropzone_whenItRenders_thenItsCancelButtonNeverSubmitsTheForm() {
        // given
        var dropzone = dropzone("Attachments");

        // when
        form(dropzone);

        // then
        assertThat(tag("cancel").getAttribute("type")).isEqualTo("button");
    }

    @Test
    void givenADropzoneWithAGridAndPreviews_whenItRenders_thenPreviewsAreCanvasesWithoutImageUrls() {
        // given
        var dropzone = dropzone("Photos").setLayout(SwFileDropzone.Layout.GRID).setPreviews(true);

        // when
        form(dropzone);

        // then
        assertThat(tag("upload").getAttribute("data-layout")).isEqualTo("grid");
        assertThat(tag("upload").getAttribute("data-previews")).isNotNull();
        assertThat(html()).contains("data-kind=\"image\"", "<canvas aria-hidden=\"true\"></canvas>").doesNotContain("blob:");
    }

    @Test
    void givenADropzone_whenANullLayoutIsSet_thenItIsRefused() {
        // given
        var dropzone = dropzone("Photos");

        // when / then
        assertThatNullPointerException().isThrownBy(() -> dropzone.setLayout(null));
    }

    @Test
    void givenAGermanSession_whenADropzoneRenders_thenItsUploadMessagesAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        form(dropzone("Anhänge"));

        // then
        assertThat(tag("upload").getAttribute("data-message-processing")).isEqualTo("Wird verarbeitet");
        assertThat(html()).contains("Hochladen abbrechen");
    }
}

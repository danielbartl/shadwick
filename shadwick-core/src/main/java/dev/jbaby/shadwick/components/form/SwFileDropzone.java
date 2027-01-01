package dev.jbaby.shadwick.components.form;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.upload.FileUpload;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.List;
import java.util.Objects;

/**
 * A native multipart file field enhanced with Shadleaf-style drag/drop, file listing and removal. Each chosen file is
 * shown as an attachment, in a list or, with {@link Layout#GRID}, as cards in columns; with
 * {@link #setPreviews(boolean)} an image shows a thumbnail. While an Ajax submit sends the files, each shows how far
 * its upload is, and a Cancel button aborts the request; see the file upload guide.
 */
public class SwFileDropzone extends BaseSwFileUpload<SwFileDropzone> {

    /** How the chosen files are laid out. */
    public enum Layout {
        /** Small attachments one below the other. */
        LIST,
        /** Vertical attachment cards in columns that fill the width, as an attachment group's grid. */
        GRID
    }

    private static final List<String> MESSAGES = List.of("remove", "dismiss", "selected", "removed", "cleared", "type",
            "size", "count", "uploading", "uploading.indeterminate", "processing", "failed", "done",
            "announce.uploading", "announce.uploaded", "announce.failed", "announce.cancelled");

    private Layout layout = Layout.LIST;
    private boolean previews;
    private IModel<String> title;
    private IModel<String> browseLabel;
    private Integer headingLevel;

    /**
     * Label looked up by {@code id} in the {@code .properties} files, model inherited
     * from a parent {@code CompoundPropertyModel}.
     */
    public SwFileDropzone(String id) {
        this(id, null, null, null);
    }

    /** Label looked up by {@code id} in the {@code .properties} files. */
    public SwFileDropzone(String id, IModel<List<FileUpload>> model) {
        this(id, null, model, null);
    }

    /** Label supplied explicitly; upload model inherited from a CompoundPropertyModel. */
    public SwFileDropzone(String id, String label) {
        this(id, Model.of(label), null, null);
    }

    public SwFileDropzone(String id, String label, IModel<List<FileUpload>> model) {
        this(id, Model.of(label), model, null);
    }

    public SwFileDropzone(String id, IModel<String> label, IModel<List<FileUpload>> model) {
        this(id, label, model, null);
    }

    public SwFileDropzone(String id, IModel<String> label, IModel<List<FileUpload>> model, IModel<String> description) {
        super(id, label, model, description);
        TransparentWebMarkupContainer upload = new TransparentWebMarkupContainer("upload");
        upload.add(AttributeModifier.replace("data-max-files", (IModel<Integer>) this::maximumFileCount));
        upload.add(AttributeModifier.replace("data-max-size", (IModel<Long>) () -> maximumFileSize() != null ? maximumFileSize().bytes() : null));
        upload.add(AttributeModifier.replace("data-layout", (IModel<String>) () -> layout == Layout.GRID ? "grid" : null));
        upload.add(AttributeModifier.replace("data-previews", (IModel<String>) () -> previews ? "" : null));
        for (String key : MESSAGES) {
            upload.add(AttributeModifier.replace("data-message-" + key.replace('.', '-'),
                    (IModel<String>) () -> getString("SwFileDropzone." + key)));
        }
        add(upload);
        WebMarkupContainer cancel = new WebMarkupContainer("cancel");
        cancel.add(new Label("cancelLabel", (IModel<String>) () -> getString("SwFileDropzone.cancel")));
        add(cancel);
        add(new WebMarkupContainer("imageTemplate") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(previews);
            }
        });
        Label titleLabel = new Label("title", (IModel<String>) () -> textOr(title, "SwFileDropzone.title"));
        titleLabel.add(AttributeModifier.replace("role", (IModel<String>) () -> headingLevel != null ? "heading" : null));
        titleLabel.add(AttributeModifier.replace("aria-level", (IModel<String>) () -> headingLevel != null ? headingLevel.toString() : null));
        add(titleLabel);
        Label browse = new Label("browse", (IModel<String>) () -> textOr(browseLabel, isMultiple()
                ? "SwFileDropzone.browse" : "SwFileDropzone.browse.one"));
        browse.add(AttributeModifier.replace("for", (IModel<String>) () -> getInput().getMarkupId()));
        add(browse);
    }

    // A field's own text, or the resource when it has none
    private String textOr(IModel<String> text, String key) {
        String value = text != null ? wrap(text).getObject() : null;
        return value != null ? value : getString(key);
    }

    /** The drop zone's title, in place of the {@code SwFileDropzone.title} resource; {@code null} restores it. */
    public SwFileDropzone setTitle(String title) {
        return setTitle(title != null ? Model.of(title) : null);
    }

    public SwFileDropzone setTitle(IModel<String> title) {
        this.title = title;
        return this;
    }

    /** Makes the title a heading of this level (1 to 6); {@code null}, the default, keeps it plain text. */
    public SwFileDropzone setHeadingLevel(Integer level) {
        if (level != null && (level < 1 || level > 6)) throw new IllegalArgumentException("A heading level is 1 to 6, not " + level);
        this.headingLevel = level;
        return this;
    }

    /**
     * The Browse button's text, in place of the {@code SwFileDropzone.browse} resource ({@code SwFileDropzone.browse.one}
     * for a single file); {@code null} restores it.
     */
    public SwFileDropzone setBrowseLabel(String label) {
        return setBrowseLabel(label != null ? Model.of(label) : null);
    }

    public SwFileDropzone setBrowseLabel(IModel<String> label) {
        this.browseLabel = label;
        return this;
    }

    /** How the chosen files are laid out; {@link Layout#LIST} unless set. */
    public SwFileDropzone setLayout(Layout layout) {
        this.layout = Objects.requireNonNull(layout, "layout");
        return this;
    }

    public Layout getLayout() { return layout; }

    /**
     * Shows a thumbnail for each chosen image the browser can decode (not SVG, at most 20 MB) in place of the file
     * icon. The image is drawn from the file in the browser, into a canvas: it is not sent for this and no URL is
     * made, so it works under Wicket's default Content-Security-Policy. Off by default.
     */
    public SwFileDropzone setPreviews(boolean previews) {
        this.previews = previews;
        return this;
    }

    public boolean isPreviews() { return previews; }

    @Override
    protected void onDetach() {
        if (title != null) title.detach();
        if (browseLabel != null) browseLabel.detach();
        super.onDetach();
    }
}

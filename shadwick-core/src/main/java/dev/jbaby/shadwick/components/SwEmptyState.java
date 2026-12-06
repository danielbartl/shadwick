package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.ComponentIds;
import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

/**
 * An empty state with title, optional description, an icon or other media, and caller-supplied actions. A dashed outline marks out its
 * area by default; {@link #setBorder(boolean) setBorder(false)} leaves it out, for example inside a card or table.
 */
public class SwEmptyState extends Panel {
    public static final String CONTENT_ID = "content";
    /** The id of the component {@link #setMedia} takes. */
    public static final String MEDIA_ID = "media";
    private final WebMarkupContainer media;
    private Integer headingLevel = 3;
    private boolean border = true;

    public SwEmptyState(String id, String title) { this(id, title, null); }
    public SwEmptyState(String id, String title, String message) { this(id, Model.of(title), Model.of(message)); }
    public SwEmptyState(String id, IModel<String> title, IModel<String> message) {
        super(id);
        // Transparent, so the title, message, media and content keep their paths directly under the panel.
        add(new TransparentWebMarkupContainer("empty") {
            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                if (border) tag.put("data-border", "");
                else tag.remove("data-border");
            }
        });
        // The title's own element: <h3> by default, another heading level, or a paragraph
        add(new Label("title", title) {
            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                tag.setName(headingLevel != null ? "h" + headingLevel : "p");
            }
        });
        add(new Label("message", message) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                Object value = getDefaultModelObject();
                setVisible(value != null && !value.toString().isBlank());
            }
        });
        // The icon on a muted square, or the caller's media as it is
        media = new WebMarkupContainer("mediaFrame") {
            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                if (get("icon").isVisible()) tag.put("data-variant", "icon");
            }

            // The children decide first: media that hides itself in its own onConfigure leaves no empty frame
            @Override
            protected void onConfigure() {
                super.onConfigure();
                Component icon = get("icon");
                Component content = get(MEDIA_ID);
                icon.configure();
                content.configure();
                setVisible(icon.isVisible() || content.isVisible());
            }
        };
        media.add(new WebMarkupContainer("icon").setVisible(false));
        media.add(new WebMarkupContainer(MEDIA_ID).setVisible(false));
        add(media);
        add(new WebMarkupContainer(CONTENT_ID).setVisible(false));
    }

    /** An icon on a muted square above the title; {@code null} for none. Replaces media set with {@link #setMedia}. */
    public SwEmptyState setIcon(String name) {
        media.addOrReplace(SwIcon.ofNullable("icon", name));
        if (name != null) media.addOrReplace(new WebMarkupContainer(MEDIA_ID).setVisible(false));
        return this;
    }

    /**
     * Media above the title, shown as it is: an avatar, an illustration. The component must have id {@link #MEDIA_ID};
     * it renders into a {@code <div>}, so use a Panel such as {@code SwAvatar} or a Fragment. {@code null} for none.
     * Replaces an icon set with {@link #setIcon}.
     */
    public SwEmptyState setMedia(Component media) {
        if (media != null) {
            ComponentIds.forSlot(media, MEDIA_ID, "The empty state's media (SwEmptyState.MEDIA_ID)");
            this.media.addOrReplace(media);
            this.media.addOrReplace(new WebMarkupContainer("icon").setVisible(false));
        } else {
            this.media.addOrReplace(new WebMarkupContainer(MEDIA_ID).setVisible(false));
        }
        return this;
    }

    /**
     * The title's heading level, 1 to 6: an {@code <h3>} by default, the element of that level otherwise; {@code null}
     * makes it a paragraph, for an empty state that isn't a section of the page.
     */
    public SwEmptyState setHeadingLevel(Integer level) {
        if (level != null && (level < 1 || level > 6)) {
            throw new IllegalArgumentException("A heading level is 1 to 6, not " + level);
        }
        this.headingLevel = level;
        return this;
    }

    /** Whether a dashed outline marks out the empty state's area; on by default. */
    public SwEmptyState setBorder(boolean border) {
        this.border = border;
        return this;
    }

    public boolean isBorder() {
        return border;
    }

    /** The component must have id CONTENT_ID; a Fragment or Panel can contain arbitrary actions. */
    public SwEmptyState setContent(Component content) {
        ComponentIds.forSlot(content, CONTENT_ID, "The empty state's content (SwEmptyState.CONTENT_ID)");
        addOrReplace(content);
        return this;
    }

    @Override
    public void renderHead(IHeaderResponse response) { super.renderHead(response); Shadwick.renderResources(response); }
}

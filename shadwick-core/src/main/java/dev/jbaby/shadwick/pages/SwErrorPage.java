package dev.jbaby.shadwick.pages;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ModeBehavior;
import dev.jbaby.shadwick.components.SwEmptyState;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.request.http.WebResponse;

import java.util.Objects;

/**
 * A page for an error, in the current skin, theme and light or dark mode: an icon, a title, a short text and a link to
 * the home page, centred on the page. It doesn't use the application's layout, so it still renders when that layout
 * fails, and it sends its HTTP status. The subclasses are the pages {@link dev.jbaby.shadwick.Shadwick#install} puts
 * in place of Wicket's own ({@link SwAccessDeniedPage}, {@link SwPageExpiredPage}, {@link SwInternalErrorPage}), and
 * {@link SwNotFoundPage} for the servlet container's 404 mapping.
 * <p>
 * Subclass it for another error, e.g. a 429 page:
 * <pre>{@code
 * public class TooManyRequestsPage extends SwErrorPage {
 *     public TooManyRequestsPage() {
 *         super(429, "timer", new ResourceModel("tooManyRequests.title"), new ResourceModel("tooManyRequests.text"));
 *     }
 * }
 * }</pre>
 * The texts are the {@code SwErrorPage.*} resources, in Shadwick's nine languages; override them in your application's
 * properties.
 */
public abstract class SwErrorPage extends WebPage {

    private final int status;
    private final String icon;
    private final IModel<String> title;
    private final IModel<String> description;
    private TransparentWebMarkupContainer html;

    /**
     * @param status the HTTP status the page sends, e.g. 429
     * @param icon   an {@link dev.jbaby.shadwick.components.SwIcon} name
     */
    protected SwErrorPage(int status, String icon, IModel<String> title, IModel<String> description) {
        this.status = checkStatus(status);
        this.icon = Objects.requireNonNull(icon);
        this.title = Objects.requireNonNull(title);
        this.description = Objects.requireNonNull(description);
    }

    // Shadwick's own pages: the texts SwErrorPage.<kind>.title and .description
    SwErrorPage(int status, String icon, String kind) {
        this.status = checkStatus(status);
        this.icon = icon;
        this.title = new StringResourceModel("SwErrorPage." + kind + ".title", this);
        this.description = new StringResourceModel("SwErrorPage." + kind + ".description", this);
    }

    private static int checkStatus(int status) {
        if (status < 400 || status > 599) {
            throw new IllegalArgumentException("An error page sends a 4xx or 5xx status, not " + status);
        }
        return status;
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addDocument();
        addState();
    }

    private void addDocument() {
        html = new TransparentWebMarkupContainer("html");
        html.add(AttributeModifier.replace("lang", (IModel<String>) () -> getLocale().toLanguageTag()));
        html.add(new ModeBehavior());
        add(html);
        add(new Label("pageTitle", title));
    }

    private void addState() {
        SwEmptyState state = new SwEmptyState("state", title, description)
                .setIcon(icon)
                .setHeadingLevel(1)
                .setBorder(false);
        state.setContent(newActions(SwEmptyState.CONTENT_ID));
        add(state);
    }

    private Fragment newActions(String id) {
        // The fragment's markup is inside <html wicket:id="html">
        Fragment actions = new Fragment(id, "actions", html);
        BookmarkablePageLink<Void> home = new BookmarkablePageLink<>("home", getApplication().getHomePage());
        home.setBody(new StringResourceModel("SwErrorPage.home", this));
        home.add(Sw.Behaviors.button());
        actions.add(home);
        return actions;
    }

    /** The HTTP status the page sends. */
    public int getStatus() {
        return status;
    }

    @Override
    protected void setHeaders(WebResponse response) {
        super.setHeaders(response);
        response.setStatus(status);
    }

    @Override
    public boolean isErrorPage() {
        return true;
    }

    @Override
    public boolean isVersioned() {
        return false;
    }

    @Override
    protected void onDetach() {
        title.detach();
        description.detach();
        super.onDetach();
    }
}

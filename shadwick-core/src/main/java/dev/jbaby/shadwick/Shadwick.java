package dev.jbaby.shadwick;

import org.apache.wicket.MetaDataKey;
import org.apache.wicket.Page;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.core.request.handler.IPageRequestHandler;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.head.PriorityHeaderItem;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.resource.CssResourceReference;
import org.apache.wicket.request.resource.JavaScriptResourceReference;

import java.util.EnumMap;
import java.util.Map;

/**
 * Installs Shadwick in a WebApplication, and holds its resources.
 * <p>
 * The resource references are public so they can be swapped with Wicket's own mechanism, e.g. to serve the
 * stylesheet from a CDN:
 * {@code addResourceReplacement(Shadwick.css(Skin.VEGA), new UrlResourceReference(Url.parse("https://.../shadwick-vega.css")))}.
 */
public final class Shadwick {

    private static final Map<Skin, Map<Bundle, CssResourceReference>> CSS = new EnumMap<>(Skin.class);

    /** The skin and theme of the page this request renders, worked out once. */
    private static final MetaDataKey<Look> REQUEST_LOOK = new MetaDataKey<>() {};

    /** The skin and theme a page was last rendered with as a whole, which its Ajax updates keep. */
    private static final MetaDataKey<Look> PAGE_LOOK = new MetaDataKey<>() {};

    /** A page's skin and its theme, or {@code null} for none. */
    private record Look(Skin skin, Theme theme) implements java.io.Serializable {
        static Look current() {
            ShadwickSettings settings = ShadwickSettings.get();
            return new Look(settings.getCurrentSkin(), settings.getCurrentTheme());
        }
    }

    static {
        for (Skin skin : Skin.values()) {
            Map<Bundle, CssResourceReference> bundles = new EnumMap<>(Bundle.class);
            for (Bundle bundle : Bundle.values()) {
                bundles.put(bundle, new CssResourceReference(Shadwick.class,
                        "css/shadwick-" + skin.id() + bundle.suffix() + ".css"));
            }
            CSS.put(skin, bundles);
        }
    }

    /**
     * Shadwick's script, for the components that need one (form fields, dialogs, avatars and feedback). They render it themselves; it
     * isn't added to every page.
     */
    public static final JavaScriptResourceReference SHADWICK_JS = new JavaScriptResourceReference(Shadwick.class, "js/shadwick.js");

    /** Parser-blocking color-preference bootstrap; priority puts it before styles and the page body. */
    public static final JavaScriptResourceReference MODE_JS = new JavaScriptResourceReference(Shadwick.class, "js/mode.js");

    public static void renderModeScript(IHeaderResponse response) {
        response.render(new PriorityHeaderItem(JavaScriptHeaderItem.forReference(MODE_JS)));
    }

    private Shadwick() {
    }

    /**
     * Installs Shadwick into the given application: adds the stylesheet of the configured skin, and of the theme if
     * there is one, to every page, and once {@code init()} has ended puts Shadwick's error pages where Wicket's own are
     * still set ({@link ShadwickSettings#setErrorPages}). Shadwick's texts can be worded in the application's own
     * properties ({@link ShadwickSettings#setTexts}). Call it in {@code Application.init()}. Nothing
     * is added to Wicket's strict, nonce-based Content Security Policy, as Shadwick renders no inline scripts, event
     * handlers or style attributes. Avatar pictures follow the application's image policy; no external sources,
     * fonts or data: URLs are added to the policy.
     *
     * @param app the application to configure
     * @return the application's {@link ShadwickSettings}, to choose the skin
     */
    public static ShadwickSettings install(WebApplication app) {
        boolean busyListenerAdded = false;
        for (AjaxRequestTarget.IListener listener : app.getAjaxRequestTargetListeners())
            busyListenerAdded |= listener instanceof dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.Listener;
        if (!busyListenerAdded) app.getAjaxRequestTargetListeners().add(new dev.jbaby.shadwick.behaviors.AjaxBusyBehavior.Listener());
        // Let the application word Shadwick's texts: its properties come before the components' own (setTexts)
        if (!app.getResourceSettings().getStringResourceLoaders().contains(ApplicationTexts.INSTANCE)) {
            app.getResourceSettings().getStringResourceLoaders().addFirst(ApplicationTexts.INSTANCE);
        }
        // Once init() has ended, put Shadwick's error pages where Wicket's own defaults are still set
        app.getApplicationListeners().add(ErrorPages.INSTANCE);
        // Add the stylesheet to every page, unless the application opted out
        app.getHeaderContributorListeners().add(response -> {
            if (ShadwickSettings.get(app).isAddResources()) {
                renderResources(response);
            }
        });
        return ShadwickSettings.get(app);
    }

    /**
     * Renders the stylesheet of the page's skin and, right after it, its theme's. {@link #install} does this on every
     * page, and every Shadwick component or behavior on the pages it renders on; Wicket adds each once.
     */
    public static void renderResources(IHeaderResponse response) {
        Look look = pageLook();
        response.render(CssHeaderItem.forReference(css(look.skin(), ShadwickSettings.get().getBundle())));
        if (look.theme() != null) {
            response.render(CssHeaderItem.forReference(look.theme().stylesheet()));
        }
    }

    /**
     * The skin and theme of the page being rendered, worked out once per request: the current user's when the page
     * renders as a whole, and the ones it was rendered with for an Ajax update, whose stylesheets the browser has
     * already.
     */
    private static Look pageLook() {
        RequestCycle cycle = RequestCycle.get();
        if (cycle == null) {
            return Look.current();
        }
        Look look = cycle.getMetaData(REQUEST_LOOK);
        if (look == null) {
            look = resolvePageLook(cycle);
            cycle.setMetaData(REQUEST_LOOK, look);
        }
        return look;
    }

    private static Look resolvePageLook(RequestCycle cycle) {
        Page page = cycle.getActiveRequestHandler() instanceof IPageRequestHandler handler
                && handler.isPageInstanceCreated() && handler.getPage() instanceof Page p ? p : null;
        if (page != null && cycle.find(AjaxRequestTarget.class).isPresent()) {
            Look rendered = page.getMetaData(PAGE_LOOK);
            if (rendered != null) {
                return rendered;
            }
        }
        Look current = Look.current();
        if (page != null) {
            page.setMetaData(PAGE_LOOK, current);
        }
        return current;
    }

    /** Forgets the skin and theme worked out for this request, after the user switched to another one in it. */
    static void lookChanged() {
        RequestCycle cycle = RequestCycle.get();
        if (cycle != null) {
            cycle.setMetaData(REQUEST_LOOK, null);
        }
    }

    /** The stylesheet of a skin: Tailwind's preflight, the page's base styles, the tokens and every component. */
    public static CssResourceReference css(Skin skin) {
        return css(skin, Bundle.STANDALONE);
    }

    /** A skin's standalone or embedded stylesheet; both can be replaced through Wicket's resource mechanism. */
    public static CssResourceReference css(Skin skin, Bundle bundle) {
        return CSS.get(skin).get(bundle);
    }
}

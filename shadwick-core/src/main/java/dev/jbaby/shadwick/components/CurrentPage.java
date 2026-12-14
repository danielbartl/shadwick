package dev.jbaby.shadwick.components;

import org.apache.wicket.Page;
import org.apache.wicket.markup.html.link.AbstractLink;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/** The route-matching rule shared by native sidebar links and their disclosure groups, and the links themselves. */
final class CurrentPage {

    private CurrentPage() {
    }

    /** The same page class and, if the link has parameters, the same parameters. */
    static boolean isLinkedBy(Page page, Class<? extends Page> pageClass, PageParameters parameters) {
        return page.getClass().equals(pageClass)
                && (parameters == null || parameters.equals(page.getPageParameters()));
    }

    /** A page link as {@link #isLinkedBy}, a URL while the browser is at its path. */
    static boolean isCurrent(Page page, Class<? extends Page> pageClass, PageParameters parameters, IModel<String> url) {
        return url != null ? ContextUrls.isCurrent(url.getObject()) : isLinkedBy(page, pageClass, parameters);
    }

    /** A bookmarkable link to the page, or a link to the URL, a path relative to the servlet context. */
    static AbstractLink link(String id, Class<? extends Page> pageClass, PageParameters parameters, IModel<String> url) {
        return url != null ? new ExternalLink(id, url.map(ContextUrls::href)) : new BookmarkablePageLink<Void>(id, pageClass, parameters);
    }
}

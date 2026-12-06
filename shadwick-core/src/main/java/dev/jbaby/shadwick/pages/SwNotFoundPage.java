package dev.jbaby.shadwick.pages;

/** Shown for an address that leads nowhere (HTTP 404). Wicket doesn't produce one: mount this page and map the servlet container's 404 to it, see the error pages guide. */
public class SwNotFoundPage extends SwErrorPage {

    public SwNotFoundPage() {
        super(404, "file-question-mark", "notFound");
    }
}

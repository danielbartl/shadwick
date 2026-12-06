package dev.jbaby.shadwick.pages;

/** Shown when a page is no longer in the session, e.g. after a long pause or a restart (HTTP 410, as Wicket's), in place of Wicket's {@code PageExpiredErrorPage}. */
public class SwPageExpiredPage extends SwErrorPage {

    public SwPageExpiredPage() {
        super(410, "clock", "pageExpired");
    }
}

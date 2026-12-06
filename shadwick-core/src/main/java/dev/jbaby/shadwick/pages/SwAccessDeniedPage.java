package dev.jbaby.shadwick.pages;

/** Shown when the user may not open a page or use a component (HTTP 403), in place of Wicket's {@code AccessDeniedPage}. */
public class SwAccessDeniedPage extends SwErrorPage {

    public SwAccessDeniedPage() {
        super(403, "lock", "accessDenied");
    }
}

package dev.jbaby.shadwick.pages;

/** Shown for an unexpected error in deployment (HTTP 500), in place of Wicket's {@code InternalErrorPage}. Without a stack trace: in development Wicket still shows its page with the exception, as {@code ExceptionSettings} says. */
public class SwInternalErrorPage extends SwErrorPage {

    public SwInternalErrorPage() {
        super(500, "server-crash", "internalError");
    }
}

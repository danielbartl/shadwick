package dev.jbaby.shadwick;

import dev.jbaby.shadwick.pages.SwAccessDeniedPage;
import dev.jbaby.shadwick.pages.SwInternalErrorPage;
import dev.jbaby.shadwick.pages.SwPageExpiredPage;
import org.apache.wicket.Application;
import org.apache.wicket.IApplicationListener;
import org.apache.wicket.markup.html.pages.AccessDeniedPage;
import org.apache.wicket.markup.html.pages.InternalErrorPage;
import org.apache.wicket.markup.html.pages.PageExpiredErrorPage;
import org.apache.wicket.settings.ApplicationSettings;

/**
 * Puts Shadwick's error pages in place of Wicket's own once {@code Application.init()} has ended, so an application
 * that sets its own error pages anywhere in {@code init()}, or turns {@link ShadwickSettings#setErrorPages} off,
 * keeps them.
 */
enum ErrorPages implements IApplicationListener {
    INSTANCE;

    @Override
    public void onAfterInitialized(Application application) {
        if (!ShadwickSettings.get(application).isErrorPages()) {
            return;
        }
        ApplicationSettings pages = application.getApplicationSettings();
        if (pages.getAccessDeniedPage() == AccessDeniedPage.class) {
            pages.setAccessDeniedPage(SwAccessDeniedPage.class);
        }
        if (pages.getPageExpiredErrorPage() == PageExpiredErrorPage.class) {
            pages.setPageExpiredErrorPage(SwPageExpiredPage.class);
        }
        if (pages.getInternalErrorPage() == InternalErrorPage.class) {
            pages.setInternalErrorPage(SwInternalErrorPage.class);
        }
    }
}

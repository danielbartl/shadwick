package dev.jbaby.shadwick.examples;

import org.apache.wicket.Component;
import org.apache.wicket.authorization.UnauthorizedActionException;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.protocol.http.PageExpiredException;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/**
 * Shadwick's error pages, reached the way an application reaches them: an action the user may not take, a page that
 * has expired, an address that leads nowhere (the servlet container's 404, mapped in
 * {@link ShadwickExamplesApplication}), and a preview of the internal error page, which development mode replaces
 * with Wicket's page with the exception.
 */
public class ErrorPagesPage extends BasePage {

    public ErrorPagesPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(new Link<Void>("denied") {
            @Override
            public void onClick() {
                throw new UnauthorizedActionException(this, Component.ENABLE);
            }
        });
        add(new Link<Void>("expired") {
            @Override
            public void onClick() {
                throw new PageExpiredException("The example page expired on purpose");
            }
        });
    }

    @Override
    protected String getTitle() {
        return "Error pages";
    }
}

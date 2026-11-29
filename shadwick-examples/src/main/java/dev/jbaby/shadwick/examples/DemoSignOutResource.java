package dev.jbaby.shadwick.examples;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.flow.RedirectToUrlException;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.AbstractResource;

/**
 * Stands in for an application's own sign-out URL, such as Spring Security's POST /logout: it accepts only a POST
 * carrying the session's token, signs the demo identity out and returns to the user menu page.
 */
class DemoSignOutResource extends AbstractResource {

    @Override
    protected ResourceResponse newResourceResponse(Attributes attributes) {
        WebRequest request = (WebRequest) attributes.getRequest();
        boolean post = "POST".equalsIgnoreCase(((HttpServletRequest) request.getContainerRequest()).getMethod());
        String token = request.getPostParameters().getParameterValue("token").toOptionalString();
        if (!post || token == null || !token.equals(UserMenuPage.signOutToken())) {
            ResourceResponse refused = new ResourceResponse();
            refused.setError(HttpServletResponse.SC_FORBIDDEN, "Sign out needs a POST with the session's token");
            return refused;
        }
        UserMenuPage.signOutElsewhere();
        throw new RedirectToUrlException(RequestCycle.get()
                .urlFor(UserMenuPage.class, new PageParameters().set("signedOut", "elsewhere")).toString());
    }
}

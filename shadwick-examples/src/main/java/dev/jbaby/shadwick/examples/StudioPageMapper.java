package dev.jbaby.shadwick.examples;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.wicket.core.request.handler.RenderPageRequestHandler;
import org.apache.wicket.core.request.mapper.MountedMapper;
import org.apache.wicket.request.IRequestHandler;
import org.apache.wicket.request.component.IRequestablePage;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/** Direct responses for Studio navigations; listener and mutation requests keep Wicket defaults. */
final class StudioPageMapper extends MountedMapper {
    private final int segments;

    StudioPageMapper(String path) {
        super(path, StudioPage.class);
        segments = (int) java.util.Arrays.stream(path.split("/")).filter(segment -> !segment.isEmpty()).count();
    }

    // Studio has no path segments of its own, so an address below its mount is another page's or nobody's: without
    // this, the root mount would answer every unknown address and nothing would ever be "not found"
    @Override
    public IRequestHandler mapRequest(org.apache.wicket.request.Request request) {
        long requested = request.getUrl().getSegments().stream().filter(segment -> !segment.isEmpty()).count();
        return requested > segments ? null : super.mapRequest(request);
    }

    @Override
    protected IRequestHandler processBookmarkable(Class<? extends IRequestablePage> pageClass, PageParameters parameters) {
        IRequestHandler handler = super.processBookmarkable(pageClass, parameters);
        var request = RequestCycle.get().getRequest();
        if (request instanceof WebRequest web && !web.isAjax()
                && request.getContainerRequest() instanceof HttpServletRequest servlet
                && "GET".equals(servlet.getMethod())
                && handler instanceof RenderPageRequestHandler render) {
            return new RenderPageRequestHandler(render.getPageProvider(), RenderPageRequestHandler.RedirectPolicy.NEVER_REDIRECT);
        }
        return handler;
    }
}

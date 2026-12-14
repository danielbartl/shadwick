package dev.jbaby.shadwick.components;

import org.apache.wicket.protocol.http.servlet.ServletWebRequest;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.cycle.RequestCycle;

import java.util.ArrayList;
import java.util.List;

/** Addresses an application gives as text: paths relative to the servlet context, and whether the browser is at one. */
final class ContextUrls {

    private ContextUrls() {
    }

    /** A path starting with {@code /} gets the servlet context path, so it works under any; other URLs stay as they are. */
    static String href(String url) {
        if (url == null || !isPath(url)) return url;
        return RequestCycle.get().getRequest().getContextPath() + url;
    }

    /**
     * Whether the browser's path is this path, relative to the servlet context, whatever the query string, fragment and
     * a trailing slash. During an Ajax request the browser's path is the page's, not the Ajax request's; while Wicket
     * renders a page before redirecting to it, it is the page's address, not the request's. Only paths starting with
     * {@code /} can be current.
     */
    static boolean isCurrent(String url) {
        if (url == null || !isPath(url)) return false;
        return segments(Url.parse(withoutQuery(url)).getSegments()).equals(browserPath());
    }

    private static boolean isPath(String url) {
        return url.startsWith("/") && !url.startsWith("//");
    }

    private static String withoutQuery(String url) {
        int end = url.length();
        int query = url.indexOf('?');
        int fragment = url.indexOf('#');
        if (query >= 0) end = query;
        if (fragment >= 0) end = Math.min(end, fragment);
        return url.substring(0, end);
    }

    // The browser's path relative to the servlet context: Wicket's filter path, then the path below it. The URL
    // renderer's base URL is the client URL (the page's during Ajax), or the target's in a render before a redirect.
    private static List<String> browserPath() {
        RequestCycle cycle = RequestCycle.get();
        Request request = cycle.getRequest();
        List<String> path = new ArrayList<>();
        if (request instanceof ServletWebRequest servlet) {
            path.addAll(Url.parse(servlet.getFilterPrefix()).getSegments());
        }
        path.addAll(cycle.getUrlRenderer().getBaseUrl().getSegments());
        return segments(path);
    }

    private static List<String> segments(List<String> segments) {
        return segments.stream().filter(segment -> !segment.isEmpty()).toList();
    }
}

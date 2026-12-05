package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.SwCodeBlock;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/** Code blocks: a command, a snippet with its language, a stack trace, wrapped lines, and your own {@code <pre>}. */
public class CodeBlockPage extends BasePage {

    static final String COMMAND = "./mvnw -B verify";
    static final String SNIPPET = """
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this).setSkin(Skin.SERA);
            }""";
    static final String TRACE = """
            org.apache.wicket.WicketRuntimeException: Unable to find component with id 'total' in [Panel [Component id = summary]]. Expected: 'summary:total'. Found with similar names: 'summary:totals', 'summary:subtotal'.
                at org.apache.wicket.markup.MarkupStream.throwMarkupException(MarkupStream.java:526)
                at org.apache.wicket.MarkupContainer.renderNext(MarkupContainer.java:1438)
                at org.apache.wicket.MarkupContainer.renderAll(MarkupContainer.java:1557)""";
    static final String LOG = "2026-12-05T09:14:02Z INFO  Imported 1,284 tickets from the support mailbox in 3.2 s;"
            + " 12 duplicates skipped, 3 attachments over the size limit moved to the review queue for an agent to check.";

    public CodeBlockPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(new SwCodeBlock("command", COMMAND));
        add(new SwCodeBlock("snippet", SNIPPET).setLanguage("java"));
        add(new SwCodeBlock("trace", TRACE));
        add(new SwCodeBlock("log", LOG).setWrap(true));
        add(new SwCodeBlock("key", "SW-7F3K-Q9LM-2XPA").setCopyable(false));
        add(new Label("own", "SELECT id, subject FROM ticket WHERE status = 'OPEN';").add(Sw.Behaviors.codeBlock()));
    }

    @Override
    protected String getTitle() {
        return "Code block";
    }
}

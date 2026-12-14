package org.example.shadwick;

import dev.jbaby.shadwick.components.SwDialog;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;

/**
 * An application's page whose own properties word the dialog's cancel button. {@code ApplicationTextsTest} loads it as
 * if it came from the same jar as Shadwick, as in an application shaded into one jar.
 */
public class ShadedDialogPage extends WebPage implements IMarkupResourceStreamProvider {

    public ShadedDialogPage() {
        add(new SwDialog("dialog", "Edit"));
    }

    @Override
    public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
        return new StringResourceStream("<html><body><div wicket:id='dialog'></div></body></html>");
    }
}

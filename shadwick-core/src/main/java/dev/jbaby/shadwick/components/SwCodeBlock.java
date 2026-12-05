package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import dev.jbaby.shadwick.behaviors.TooltipBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Multiline text in a monospace font, such as code, a command or a stack trace, with its whitespace and line breaks
 * kept. Bind to a {@code <div>}. The text is escaped. Long lines scroll inside the block ({@link #setWrap} wraps them);
 * the block takes the keyboard focus, so arrow keys scroll it too.
 * <p>
 * A copy button in the block's corner puts the text on the clipboard, shows a check mark for a moment and announces
 * "Copied". It shows while the pointer is over the block or the keyboard focuses it, and always on a touch screen.
 * It needs JavaScript and the browser's Clipboard API (HTTPS or {@code localhost}); without them it is not shown.
 * {@link #setCopyable(boolean) setCopyable(false)} leaves it out. The button's name and the announcement are the
 * resources {@code SwCodeBlock.copy} and {@code SwCodeBlock.copied}.
 * <p>
 * Shadwick ships no syntax highlighter. {@link #setLanguage} writes {@code class="language-…"} on the {@code <code>}
 * element, which highlighters such as highlight.js and Prism look for.
 */
public class SwCodeBlock extends Panel {
    private static final Pattern LANGUAGE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_+#.-]*");

    private final IModel<String> text;
    private boolean wrap;
    private boolean copyable = true;
    private String language;

    public SwCodeBlock(String id, String text) { this(id, Model.of(text)); }

    public SwCodeBlock(String id, IModel<String> text) {
        super(id);
        this.text = Objects.requireNonNull(text);
        add(new StyledBehavior("sw-code-block"));
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addContent();
        addCopyButton();
    }

    /** Wraps long lines instead of scrolling them horizontally. */
    public SwCodeBlock setWrap(boolean wrap) { this.wrap = wrap; return this; }
    public boolean isWrap() { return wrap; }

    /** Whether the copy button is rendered; {@code true} by default. */
    public SwCodeBlock setCopyable(boolean copyable) { this.copyable = copyable; return this; }
    public boolean isCopyable() { return copyable; }

    /**
     * The text's language for an application's highlighter, written as {@code class="language-<language>"} on the
     * {@code <code>} element, such as {@code "java"} or {@code "c++"}; {@code null} writes none.
     */
    public SwCodeBlock setLanguage(String language) {
        if (language != null && !LANGUAGE.matcher(language).matches()) {
            throw new IllegalArgumentException("A code block's language is a single word such as \"java\": " + language);
        }
        this.language = language;
        return this;
    }
    public String getLanguage() { return language; }

    @Override
    protected void onComponentTag(ComponentTag tag) {
        super.onComponentTag(tag);
        if (wrap) tag.put("data-wrap", "true"); else tag.remove("data-wrap");
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        if (copyable) response.render(JavaScriptHeaderItem.forReference(Shadwick.SHADWICK_JS));
    }

    @Override
    protected void onDetach() {
        text.detach();
        super.onDetach();
    }

    private void addContent() {
        WebMarkupContainer content = new WebMarkupContainer("content");
        Label code = new Label("code", text);
        code.add(AttributeModifier.replace("class", (IModel<String>) () -> language == null ? null : "language-" + language));
        content.add(code);
        add(content);
    }

    private void addCopyButton() {
        IModel<String> copy = () -> getString("SwCodeBlock.copy");
        WebMarkupContainer button = new WebMarkupContainer("copy") {
            @Override protected void onConfigure() { super.onConfigure(); setVisible(copyable); }
        };
        button.add(new ButtonBehavior(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.ICON_SMALL));
        button.add(AttributeModifier.replace("aria-label", copy));
        button.add(new TooltipBehavior(copy).setMode(TooltipBehavior.Mode.LABEL));
        button.add(new SwIcon("copyIcon", "copy"), new SwIcon("copiedIcon", "check"));
        add(button);
        WebMarkupContainer status = new WebMarkupContainer("status") {
            @Override protected void onConfigure() { super.onConfigure(); setVisible(copyable); }
        };
        status.add(AttributeModifier.replace("data-sw-message", (IModel<String>) () -> getString("SwCodeBlock.copied")));
        add(status);
    }
}

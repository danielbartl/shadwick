package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class SwCodeBlockTest {
    WicketTester tester;

    @BeforeEach void before() {
        tester = new WicketTester(new MockApplication() {
            @Override protected void init() { super.init(); Shadwick.install(this); getCspSettings().blocking().strict(); }
        });
    }

    @AfterEach void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    String html() { return tester.getLastResponseAsString(); }

    void render(SwCodeBlock block) { tester.startComponentInPage(block, Markup.of("<div wicket:id='block'></div>")); }

    @Test void keepsTheEscapedTextAsWrittenInAFocusablePre() {
        render(new SwCodeBlock("block", "if (a < b) {\n    return \"<b>\";\n}"));
        var root = tester.getTagByWicketId("block");
        assertThat(root.getAttribute("class")).isEqualTo("sw-code-block");
        assertThat(root.getAttribute("data-wrap")).isNull();
        var pre = tester.getTagByWicketId("content");
        assertThat(pre.getName()).isEqualTo("pre");
        assertThat(pre.getAttribute("class")).isEqualTo("sw-code-block-content");
        assertThat(pre.getAttribute("tabindex")).isEqualTo("0");
        assertThat(root.getValue()).contains("<code");
        assertThat(html()).contains(">if (a &lt; b) {\n    return &quot;&lt;b&gt;&quot;;\n}</code></pre>");
        assertThat(root.getValue()).doesNotContain("language-");
    }

    @Test void hasAHiddenLabelledCopyButtonAndAnEmptyStatusThatTheScriptFills() {
        render(new SwCodeBlock("block", "mvn verify"));
        var button = tester.getTagByWicketId("copy");
        assertThat(button.getName()).isEqualTo("button");
        assertThat(button.getAttribute("type")).isEqualTo("button");
        assertThat(button.getAttribute("hidden")).isNotNull();
        assertThat(button.getAttribute("class")).contains("sw-code-block-copy", "sw-button");
        assertThat(button.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(button.getAttribute("data-size")).isEqualTo("icon-sm");
        assertThat(button.getAttribute("aria-label")).isEqualTo("Copy");
        assertThat(button.getAttribute("data-sw-tooltip")).isEqualTo("Copy");
        assertThat(button.getAttribute("data-tooltip-mode")).isEqualTo("label");
        assertThat(button.getValue()).contains("sw-code-block-copy-icon", "sw-code-block-copied-icon");
        var status = tester.getTagByWicketId("status");
        assertThat(status.getAttribute("role")).isEqualTo("status");
        assertThat(status.getAttribute("data-sw-message")).isEqualTo("Copied");
        assertThat(status.getValue()).isEmpty();
    }

    @Test void translatesTheButtonAndTheAnnouncement() {
        tester.getSession().setLocale(Locale.GERMAN);
        render(new SwCodeBlock("block", "mvn verify"));
        assertThat(tester.getTagByWicketId("copy").getAttribute("aria-label")).isEqualTo("Kopieren");
        assertThat(tester.getTagByWicketId("status").getAttribute("data-sw-message")).isEqualTo("Kopiert");
    }

    @Test void wrapsLeavesOutTheCopyButtonAndNamesTheLanguage() {
        var block = new SwCodeBlock("block", "x").setWrap(true).setCopyable(false).setLanguage("java");
        render(block);
        assertThat(block.isWrap()).isTrue();
        assertThat(block.isCopyable()).isFalse();
        assertThat(block.getLanguage()).isEqualTo("java");
        assertThat(tester.getTagByWicketId("block").getAttribute("data-wrap")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("copy")).isNull();
        assertThat(tester.getTagByWicketId("status")).isNull();
        assertThat(html()).contains("class=\"language-java\">x</code>");

        render(new SwCodeBlock("block", "x").setLanguage("c++").setLanguage(null));
        assertThat(html()).contains("<code wicket:id=\"code\">x</code>");
        render(new SwCodeBlock("block", "x").setLanguage("objective-c"));
        assertThat(html()).contains("class=\"language-objective-c\"");
        assertThatIllegalArgumentException().isThrownBy(() -> new SwCodeBlock("block", "x").setLanguage("java script"));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwCodeBlock("block", "x").setLanguage("\"><b"));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwCodeBlock("block", "x").setLanguage(""));
    }

    @Test void readsAndDetachesTheTextModel() {
        var reads = new AtomicInteger();
        var detaches = new AtomicInteger();
        IModel<String> text = new IModel<>() {
            @Override public String getObject() { reads.incrementAndGet(); return "Stack trace"; }
            @Override public void detach() { detaches.incrementAndGet(); }
        };
        render(new SwCodeBlock("block", text));
        assertThat(html()).contains("Stack trace");
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
        assertThatNullPointerException().isThrownBy(() -> new SwCodeBlock("block", (IModel<String>) null));
    }

    @Test void behaviorStylesYourOwnPreAndKeepsItsTabindex() {
        var pre = new Label("cmd", "mvn verify").add(Sw.Behaviors.codeBlock().setWrap(true));
        tester.startComponentInPage(pre, Markup.of("<pre wicket:id='cmd' class='mine'></pre>"));
        var tag = tester.getTagByWicketId("cmd");
        assertThat(tag.getAttribute("class")).isEqualTo("mine sw-code-block sw-code-block-content");
        assertThat(tag.getAttribute("tabindex")).isEqualTo("0");
        assertThat(tag.getAttribute("data-wrap")).isEqualTo("true");

        var own = new Label("cmd", "mvn verify").add(Sw.Behaviors.codeBlock());
        tester.startComponentInPage(own, Markup.of("<pre wicket:id='cmd' tabindex='-1' data-wrap='true'></pre>"));
        assertThat(tester.getTagByWicketId("cmd").getAttribute("tabindex")).isEqualTo("-1");
        assertThat(tester.getTagByWicketId("cmd").getAttribute("data-wrap")).isNull();

        var div = new WebMarkupContainer("cmd").add(Sw.Behaviors.codeBlock());
        assertThatThrownBy(() -> tester.startComponentInPage(div, Markup.of("<div wicket:id='cmd'></div>")))
                .hasStackTraceContaining("A code block behavior requires <pre> markup");
    }
}

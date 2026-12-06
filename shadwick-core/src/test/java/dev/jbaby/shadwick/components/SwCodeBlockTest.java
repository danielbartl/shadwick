package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import org.apache.wicket.Component;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwCodeBlockTest {
    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                getCspSettings().blocking().strict();
            }
        });
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwCodeBlock block) {
        tester.startComponentInPage(block, Markup.of("<div wicket:id='block'></div>"));
    }

    private void renderOn(Component component, String markup) {
        tester.startComponentInPage(component, Markup.of(markup));
    }

    /** A model of "Stack trace" that counts its reads and detaches. */
    private static IModel<String> counting(AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                reads.incrementAndGet();
                return "Stack trace";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @Test
    void givenCode_whenTheBlockRenders_thenItIsAFocusablePreWithTheCodeEscapedAsWritten() {
        // given
        SwCodeBlock block = new SwCodeBlock("block", "if (a < b) {\n    return \"<b>\";\n}");

        // when
        render(block);

        // then
        var root = tester.getTagByWicketId("block");
        assertThat(root.getAttribute("class")).isEqualTo("sw-code-block");
        assertThat(root.getAttribute("data-wrap")).isNull();
        var pre = tester.getTagByWicketId("content");
        assertThat(pre.getName()).isEqualTo("pre");
        assertThat(pre.getAttribute("class")).isEqualTo("sw-code-block-content");
        assertThat(pre.getAttribute("tabindex")).isEqualTo("0");
        assertThat(root.getValue()).contains("<code").doesNotContain("language-");
        assertThat(html()).contains(">if (a &lt; b) {\n    return &quot;&lt;b&gt;&quot;;\n}</code></pre>");
    }

    @Test
    void givenACodeBlock_whenItRenders_thenItHasAHiddenLabelledCopyButtonForTheScriptToShow() {
        // given
        SwCodeBlock block = new SwCodeBlock("block", "mvn verify");

        // when
        render(block);

        // then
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
    }

    @Test
    void givenACodeBlock_whenItRenders_thenItHasAnEmptyStatusWithTheMessageTheScriptAnnounces() {
        // given
        SwCodeBlock block = new SwCodeBlock("block", "mvn verify");

        // when
        render(block);

        // then
        var status = tester.getTagByWicketId("status");
        assertThat(status.getAttribute("role")).isEqualTo("status");
        assertThat(status.getAttribute("data-sw-message")).isEqualTo("Copied");
        assertThat(status.getValue()).isEmpty();
    }

    @Test
    void givenAGermanSession_whenACodeBlockRenders_thenTheButtonAndTheAnnouncementAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        render(new SwCodeBlock("block", "mvn verify"));

        // then
        assertThat(tester.getTagByWicketId("copy").getAttribute("aria-label")).isEqualTo("Kopieren");
        assertThat(tester.getTagByWicketId("status").getAttribute("data-sw-message")).isEqualTo("Kopiert");
    }

    @Test
    void givenAWrappingUncopyableJavaBlock_whenItIsAsked_thenItReportsTheseOptions() {
        // given
        var block = new SwCodeBlock("block", "x");

        // when
        block.setWrap(true).setCopyable(false).setLanguage("java");

        // then
        assertThat(block.isWrap()).isTrue();
        assertThat(block.isCopyable()).isFalse();
        assertThat(block.getLanguage()).isEqualTo("java");
    }

    @Test
    void givenAWrappingUncopyableJavaBlock_whenItRenders_thenItWrapsHasNoCopyButtonAndNamesTheLanguage() {
        // given
        var block = new SwCodeBlock("block", "x").setWrap(true).setCopyable(false).setLanguage("java");

        // when
        render(block);

        // then
        assertThat(tester.getTagByWicketId("block").getAttribute("data-wrap")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("copy")).isNull();
        assertThat(tester.getTagByWicketId("status")).isNull();
        assertThat(html()).contains("class=\"language-java\">x</code>");
    }

    @Test
    void givenALanguageRemovedAgain_whenTheBlockRenders_thenTheCodeHasNoLanguageClass() {
        // given
        var block = new SwCodeBlock("block", "x").setLanguage("c++").setLanguage(null);

        // when
        render(block);

        // then
        assertThat(html()).contains("<code wicket:id=\"code\">x</code>");
    }

    @Test
    void givenALanguageWithAHyphen_whenTheBlockRenders_thenItIsTheLanguageClass() {
        // given
        var block = new SwCodeBlock("block", "x").setLanguage("objective-c");

        // when
        render(block);

        // then
        assertThat(html()).contains("class=\"language-objective-c\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"java script", "\"><b", ""})
    void givenACodeBlock_whenTheLanguageIsNoPlainName_thenItIsRefused(String language) {
        // given
        var block = new SwCodeBlock("block", "x");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> block.setLanguage(language));
    }

    @Test
    void givenATextModel_whenTheBlockRenders_thenItIsReadOnceShownAndDetached() {
        // given
        var reads = new AtomicInteger();
        var detaches = new AtomicInteger();

        // when
        render(new SwCodeBlock("block", counting(reads, detaches)));

        // then
        assertThat(html()).contains("Stack trace");
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void whenACodeBlockHasNoTextModel_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new SwCodeBlock("block", (IModel<String>) null));
    }

    @Test
    void givenTheApplicationsPre_whenTheWrappingBehaviorStylesIt_thenItHasBothClassesAndIsFocusableAndWraps() {
        // given
        var pre = new Label("cmd", "mvn verify").add(Sw.Behaviors.codeBlock().setWrap(true));

        // when
        renderOn(pre, "<pre wicket:id='cmd' class='mine'></pre>");

        // then
        var tag = tester.getTagByWicketId("cmd");
        assertThat(tag.getAttribute("class")).isEqualTo("mine sw-code-block sw-code-block-content");
        assertThat(tag.getAttribute("tabindex")).isEqualTo("0");
        assertThat(tag.getAttribute("data-wrap")).isEqualTo("true");
    }

    @Test
    void givenAPreWithItsOwnTabindexAndAStaleWrap_whenTheBehaviorStylesIt_thenItsTabindexStaysAndTheWrapGoes() {
        // given
        var pre = new Label("cmd", "mvn verify").add(Sw.Behaviors.codeBlock());

        // when
        renderOn(pre, "<pre wicket:id='cmd' tabindex='-1' data-wrap='true'></pre>");

        // then
        assertThat(tester.getTagByWicketId("cmd").getAttribute("tabindex")).isEqualTo("-1");
        assertThat(tester.getTagByWicketId("cmd").getAttribute("data-wrap")).isNull();
    }

    @Test
    void givenADiv_whenTheBehaviorStylesIt_thenItFailsAskingForAPre() {
        // given
        var div = new WebMarkupContainer("cmd").add(Sw.Behaviors.codeBlock());

        // when / then
        assertThatThrownBy(() -> renderOn(div, "<div wicket:id='cmd'></div>"))
                .hasStackTraceContaining("A code block behavior requires <pre> markup");
    }
}

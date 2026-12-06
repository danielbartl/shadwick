package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.ShadwickSettings;
import dev.jbaby.shadwick.Mode;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuBehavior;
import dev.jbaby.shadwick.behaviors.ModeBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.settings.RequestCycleSettings;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SwModeToggleTest {
    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                getCspSettings().blocking().strict();
                Shadwick.install(this);
                getRequestCycleSettings().setRenderStrategy(RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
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

    private TagTester trigger() {
        return tester.getTagByWicketId("trigger");
    }

    private TagTester menu() {
        return tester.getTagByWicketId("menu");
    }

    private List<TagTester> choices() {
        return TagTester.createTagsByAttribute(html(), "role", "menuitemradio", false);
    }

    private void renderRoot(ModeBehavior mode, String markup) {
        var root = new WebMarkupContainer("root");
        root.add(mode);
        tester.startComponentInPage(root, Markup.of(markup));
    }

    /** A label model that counts its reads and detaches. */
    private static IModel<String> counting(AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                reads.incrementAndGet();
                return "Appearance";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    public static class ThemeTestPage extends WebPage implements IMarkupResourceStreamProvider {
        public ThemeTestPage() {
            var root = new WebMarkupContainer("html");
            root.add(new ModeBehavior());
            add(root);
            root.add(new SwModeToggle("one"), new SwModeToggle("two").setPresentation(SwModeToggle.Presentation.BUTTON));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html wicket:id='html'><head></head><body><div wicket:id='one'></div><div wicket:id='two'></div></body></html>");
        }
    }

    /** A toggle that switches the mode of a preview area beside it. */
    public static class TargetPage extends WebPage implements IMarkupResourceStreamProvider {
        public TargetPage() {
            var preview = new WebMarkupContainer("preview");
            add(preview, new SwModeToggle("theme").setTarget(preview));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><head></head><body><div wicket:id='theme'></div><div wicket:id='preview'></div></body></html>");
        }
    }

    @Test
    void whenAToggleRenders_thenItsTriggerOpensTheMenuNativelyAndIsNamedAppearance() {
        // when
        tester.startComponentInPage(new SwModeToggle("theme"));

        // then
        assertThat(trigger().getAttribute("type")).isEqualTo("button");
        assertThat(trigger().getAttribute("aria-label")).isEqualTo("Appearance");
        assertThat(trigger().getAttribute("aria-haspopup")).isEqualTo("menu");
        assertThat(trigger().getAttribute("popovertarget")).isEqualTo(menu().getAttribute("id"));
        assertThat(trigger().getAttribute("aria-pressed")).isNull();
        assertThat(menu().getAttribute("role")).isEqualTo("menu");
        assertThat(menu().getAttribute("data-align")).isEqualTo("end");
    }

    @Test
    void whenAToggleRenders_thenItsMenuHasThreeUncheckedRadioItemsForTheModes() {
        // when
        tester.startComponentInPage(new SwModeToggle("theme"));

        // then
        assertThat(choices()).extracting(item -> item.getAttribute("data-sw-mode-choice")).containsExactly("light", "dark", "system");
        assertThat(choices()).allSatisfy(item -> {
            assertThat(item.getAttribute("type")).isEqualTo("button");
            assertThat(item.getAttribute("aria-checked")).isEqualTo("false");
        });
        assertThat(tester.getTagsByWicketId("label").get(2).getValue()).isEqualTo("System");
    }

    @Test
    void givenTheButtonPresentation_whenTheToggleRenders_thenItIsOneNamedButtonWithoutMenuOrPressedState() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme").setPresentation(SwModeToggle.Presentation.BUTTON);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(menu()).isNull();
        var button = tester.getTagByWicketId("button");
        assertThat(button.getAttribute("aria-label")).isEqualTo("Dark mode");
        assertThat(button.getAttribute("popovertarget")).isNull();
        assertThat(button.getAttribute("aria-pressed")).isNull();
    }

    @Test
    void givenALabelVariantSideAndAlignment_whenTheToggleRenders_thenTheTriggerAndMenuUseThem() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme").setLabel("Appearance <choice>").setVariant(ButtonBehavior.Variant.GHOST)
                .setSide(DropdownMenuBehavior.Side.START).setAlign(DropdownMenuBehavior.Align.CENTER);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(trigger().getAttribute("aria-label")).isEqualTo("Appearance <choice>");
        assertThat(html()).contains("Appearance &lt;choice&gt;");
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("ghost");
        assertThat(menu().getAttribute("data-side")).isEqualTo("left");
        assertThat(menu().getAttribute("data-align")).isEqualTo("center");
    }

    @Test
    void givenADisabledMenuToggle_whenItRenders_thenItsTriggerIsDisabled() {
        // given
        var toggle = new SwModeToggle("theme");
        toggle.setEnabled(false);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(trigger().getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenADisabledButtonToggle_whenItRenders_thenTheButtonIsDisabled() {
        // given
        var toggle = new SwModeToggle("theme").setPresentation(SwModeToggle.Presentation.BUTTON);
        toggle.setEnabled(false);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(tester.getTagByWicketId("button").getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenALabelModel_whenTheToggleRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();

        // when
        tester.startComponentInPage(new SwModeToggle("theme").setLabel(counting(reads, detaches)));

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void whenTheSettingsAreRead_thenTheDefaultModeIsSystem() {
        // when
        Mode mode = ShadwickSettings.get().getDefaultMode();

        // then
        assertThat(mode).isEqualTo(Mode.SYSTEM);
    }

    @Test
    void givenADarkDefaultAndAStorageKeyInTheSettings_whenAModeRootRenders_thenItUsesThemAndRemembersTheChoice() {
        // given
        ShadwickSettings.get().setDefaultMode(Mode.DARK).setModeStorageKey("app:appearance");

        // when
        renderRoot(new ModeBehavior(), "<div wicket:id='root' class='workspace custom'></div>");

        // then
        var tag = tester.getTagByWicketId("root");
        assertThat(tag.getAttribute("class")).isEqualTo("workspace custom dark");
        assertThat(tag.getAttribute("data-sw-mode-default")).isEqualTo("dark");
        assertThat(tag.getAttribute("data-sw-mode-storage-key")).isEqualTo("app:appearance");
        assertThat(tag.getAttribute("data-sw-mode-remember")).isEqualTo("true");
    }

    @Test
    void givenARootWithItsOwnLightDefaultKeyAndNoMemory_whenItRenders_thenItUsesThemAndDropsAStaleDarkClass() {
        // given
        var mode = new ModeBehavior().setDefaultMode(Mode.LIGHT).setStorageKey("preview-mode").setRememberChoice(false);

        // when
        renderRoot(mode, "<div wicket:id='root' class='workspace dark'></div>");

        // then
        var tag = tester.getTagByWicketId("root");
        assertThat(tag.getAttribute("class")).isEqualTo("workspace");
        assertThat(tag.getAttribute("data-sw-mode-default")).isEqualTo("light");
        assertThat(tag.getAttribute("data-sw-mode-storage-key")).isEqualTo("preview-mode");
        assertThat(tag.getAttribute("data-sw-mode-remember")).isEqualTo("false");
    }

    @Test
    void whenAStorageKeyIsNoPlainName_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new ModeBehavior().setStorageKey("x\" onclick=\"y"));
        assertThatIllegalArgumentException().isThrownBy(() -> ShadwickSettings.get().setModeStorageKey(""));
    }

    @Test
    void givenAPageWithAModeRootAndTwoToggles_whenItRenders_thenItIsStatelessAndTheModeScriptLoadsOnceBeforeTheStyles() {
        // given
        ThemeTestPage page = new ThemeTestPage();

        // when
        tester.startPage(page);

        // then
        assertThat(page.isPageStateless()).isTrue();
        assertThat(html()).containsOnlyOnce("js/mode");
        assertThat(html().indexOf("js/mode")).isLessThan(html().indexOf("css/shadwick"));
    }

    @Test
    void givenAPageWithAModeRootAndTwoToggles_whenItRenders_thenItHasNoInlineScriptAndAStrictPolicy() {
        // given
        ThemeTestPage page = new ThemeTestPage();

        // when
        tester.startPage(page);

        // then
        assertThat(html()).doesNotContain("localStorage", "classList.toggle");
        assertThat(tester.getLastResponse().getHeader("Content-Security-Policy"))
                .contains("script-src 'strict-dynamic' 'nonce-").doesNotContain("unsafe-inline", "unsafe-eval");
    }

    @Test
    void givenAToggleTargetingAPreviewArea_whenThePageRenders_thenTheToggleNamesTheAreasId() {
        // given
        TargetPage page = new TargetPage();

        // when
        tester.startPage(page);

        // then
        String id = tester.getTagByWicketId("preview").getAttribute("id");
        assertThat(id).isNotBlank();
        assertThat(tester.getTagByWicketId("theme").getAttribute("data-sw-mode-target")).isEqualTo(id);
    }
}

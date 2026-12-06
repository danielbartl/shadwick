package dev.jbaby.shadwick;

import org.apache.wicket.RuntimeConfigurationType;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.resource.ResourceReference;
import org.apache.wicket.request.resource.UrlResourceReference;
import org.apache.wicket.settings.RequestCycleSettings;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ShadwickTest {

    private WicketTester tester;
    private WicketTester other;

    @BeforeEach
    void setUp() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                // MockApplication disables CSP for tests; restore WebApplication's real default
                getCspSettings().blocking().strict();
                Shadwick.install(this);
                // Render in one pass so the CSP header is on the page response, not a redirect
                getRequestCycleSettings().setRenderStrategy(RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
            }
        });
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
        if (other != null) other.destroy();
    }

    private ShadwickSettings settings() {
        return ShadwickSettings.get(tester.getApplication());
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String csp() {
        return tester.getLastResponse().getHeader("Content-Security-Policy");
    }

    /** A skin store holding one skin for every request, as a session would for one user. */
    private static SkinStore memoryStore(Skin initial) {
        return new SkinStore() {
            private Skin skin = initial;

            @Override
            public Skin load() {
                return skin;
            }

            @Override
            public void save(Skin skin) {
                this.skin = skin;
            }
        };
    }

    /** A theme store holding one theme name for every request, as a session would for one user. */
    private static ThemeStore memoryThemeStore(String initial) {
        return new ThemeStore() {
            private String name = initial;

            @Override
            public String load() {
                return name;
            }

            @Override
            public void save(String name) {
                this.name = name;
            }
        };
    }

    /** Fern by default, ocean selectable, chosen per user by a theme store holding this name. */
    private ShadwickSettings fernAndOcean(String stored) {
        return settings().setDefaultTheme(ThemeSwitchPage.FERN).addTheme(ThemeSwitchPage.OCEAN)
                .setThemeStore(memoryThemeStore(stored));
    }

    private static byte[] serialized(Object object) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(object);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return bytes.toByteArray();
    }

    @Test
    void givenShadwickInstalled_whenAPageRenders_thenWicketsStrictCspIsUnchanged() {
        // given
        Class<PlainPage> page = PlainPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(csp())
                .contains("script-src 'strict-dynamic' 'nonce-")
                .contains("style-src 'nonce-")
                .contains("img-src 'self';")
                .doesNotContain("data:")
                .doesNotContain("unsafe-inline")
                .doesNotContain("unsafe-eval");
    }

    @Test
    void givenAnApplicationThatTurnedItsPolicyOff_whenAPageRenders_thenShadwickLeavesItOff() {
        // given
        other = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init(); // turns the policy off, as an application can
                Shadwick.install(this);
                getRequestCycleSettings().setRenderStrategy(RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
            }
        });

        // when
        other.startPage(PlainPage.class);

        // then
        assertThat(other.getLastResponse().getHeader("Content-Security-Policy")).isNull();
    }

    @Test
    void givenShadwickInstalled_whenAPageWithoutComponentsRenders_thenItHasTheDefaultSkinsStylesheet() {
        // given
        Class<PlainPage> page = PlainPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsPattern("css/shadwick-vega[^\"]*\\.css").doesNotContain("shadwick-lyra");
    }

    @Test
    void givenAConfiguredSkin_whenAPageRenders_thenItHasThatSkinsStylesheet() {
        // given
        settings().setSkin(Skin.LYRA);

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).containsPattern("css/shadwick-lyra[^\"]*\\.css").doesNotContain("shadwick-vega");
    }

    @Test
    void givenASkinAndTheEmbeddedBundle_whenAPageWithAButtonRenders_thenItHasThatSkinsEmbeddedStylesheetOnce() {
        // given
        settings().setSkin(Skin.LYRA).setBundle(Bundle.EMBEDDED);

        // when
        tester.startPage(ButtonPage.class);

        // then
        assertThat(html()).containsOnlyOnce("shadwick-lyra-embedded").doesNotContain("shadwick-vega");
    }

    @Test
    void givenTheEmbeddedStylesheetReplacedThroughWicket_whenAPageRenders_thenItLinksTheReplacement() {
        // given
        settings().setBundle(Bundle.EMBEDDED);
        tester.getApplication().addResourceReplacement(Shadwick.css(Skin.VEGA, Bundle.EMBEDDED),
                new UrlResourceReference(Url.parse("https://cdn.example.com/embedded.css")));

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("https://cdn.example.com/embedded.css");
    }

    @Test
    void givenTheStylesheetReplacedWithACdnsCopy_whenAPageRenders_thenItLinksTheCdnOnly() {
        // given
        tester.getApplication().addResourceReplacement(Shadwick.css(Skin.VEGA),
                new UrlResourceReference(Url.parse("https://cdn.example.com/shadwick-vega.css")));

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("https://cdn.example.com/shadwick-vega.css")
                .doesNotContainPattern("Shadwick/css/shadwick-vega[^\"]*\\.css");
    }

    @Test
    void givenASkinStoreHoldingASkin_whenAPageRenders_thenItHasThatSkin() {
        // given
        settings().setSkinStore(memoryStore(Skin.LYRA));

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("shadwick-lyra").doesNotContain("shadwick-vega");
    }

    @Test
    void givenASkinStoreHoldingNothing_whenAPageRenders_thenItHasTheApplicationsSkin() {
        // given
        settings().setSkinStore(memoryStore(null));

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("shadwick-vega").doesNotContain("shadwick-lyra");
    }

    @Test
    void givenAPageRenderedWithASkin_whenAnAjaxClickSwitchesTheSkin_thenTheResponseKeepsTheSkinTheBrowserHas() {
        // given
        settings().setSkinStore(memoryStore(null));
        tester.startPage(SkinSwitchPage.class);

        // when
        tester.clickLink("switch");

        // then
        // The browser has vega's stylesheet: lyra's on top would mix the two
        assertThat(html()).containsPattern("<component id=\"switch\\w*\"")
                .contains("shadwick-vega").doesNotContain("shadwick-lyra");
    }

    @Test
    void givenASkinSwitchedOverAjax_whenThePageRendersAsAWholeAgain_thenItHasTheNewSkin() {
        // given
        settings().setSkinStore(memoryStore(null));
        SkinSwitchPage page = tester.startPage(SkinSwitchPage.class);
        tester.clickLink("switch");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("shadwick-lyra").doesNotContain("shadwick-vega");
    }

    @Test
    void givenNoSkinStore_whenTheSkinIsSwitched_thenItFailsNamingTheSetting() {
        // given
        tester.startPage(PlainPage.class);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> settings().setCurrentSkin(Skin.LYRA))
                .withMessageContaining("setSkinStore");
    }

    @Test
    void whenAnApplicationStarts_thenItHasNoDefaultTheme() {
        // when
        Theme theme = settings().getDefaultTheme();

        // then
        assertThat(theme).isNull();
    }

    @Test
    void givenNoTheme_whenAPageRenders_thenOnlyTheSkinsStylesheetIsAdded() {
        // given
        Class<PlainPage> page = PlainPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("shadwick-vega").doesNotContain("themes/");
    }

    @Test
    void givenADefaultTheme_whenAPageRenders_thenItsStylesheetFollowsTheSkinsWithTheNonce() {
        // given
        settings().setDefaultTheme(ThemeSwitchPage.FERN);

        // when
        tester.startPage(ButtonPage.class);

        // then
        assertThat(html()).containsOnlyOnce("themes/fern").containsOnlyOnce("shadwick-vega");
        assertThat(html().indexOf("themes/fern")).isGreaterThan(html().indexOf("shadwick-vega"));
        assertThat(html()).containsPattern("<link [^>]*themes/fern[^>]*nonce=\"[^\"]+\"");
        assertThat(csp()).doesNotContain("unsafe-inline");
    }

    @Test
    void givenAThemeAndStylesheetsAddedOnlyByComponents_whenAPageWithoutComponentsRenders_thenItHasNoTheme() {
        // given
        settings().setDefaultTheme(ThemeSwitchPage.FERN).setBundle(Bundle.EMBEDDED).setAddResources(false);

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).doesNotContain("themes/fern");
    }

    @Test
    void givenAThemeAndStylesheetsAddedOnlyByComponents_whenAPageWithAButtonRenders_thenTheThemeFollowsTheEmbeddedSkin() {
        // given
        settings().setDefaultTheme(ThemeSwitchPage.FERN).setBundle(Bundle.EMBEDDED).setAddResources(false);

        // when
        tester.startPage(ButtonPage.class);

        // then
        assertThat(html()).containsOnlyOnce("shadwick-vega-embedded").containsOnlyOnce("themes/fern");
        assertThat(html().indexOf("themes/fern")).isGreaterThan(html().indexOf("shadwick-vega-embedded"));
    }

    @Test
    void givenAThemeStoreHoldingNothing_whenAPageRenders_thenItHasTheDefaultTheme() {
        // given
        fernAndOcean(null);

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("themes/fern").doesNotContain("themes/ocean");
    }

    @Test
    void givenAThemeStoreHoldingAnAddedTheme_whenAPageRenders_thenItHasThatTheme() {
        // given
        ShadwickSettings settings = fernAndOcean("ocean");

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("themes/ocean").doesNotContain("themes/fern");
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.OCEAN);
    }

    @Test
    void givenAThemeStoreHoldingANameNoThemeHasAnyMore_whenAPageRenders_thenItHasTheDefaultTheme() {
        // given
        ShadwickSettings settings = fernAndOcean("retired");

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).contains("themes/fern");
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.FERN);
    }

    @Test
    void givenAChosenTheme_whenTheCurrentThemeIsSetToNull_thenTheStoreIsClearedAndTheDefaultIsCurrent() {
        // given
        ShadwickSettings settings = fernAndOcean(null).setCurrentTheme(ThemeSwitchPage.OCEAN);

        // when
        settings.setCurrentTheme(null);

        // then
        assertThat(settings.getThemeStore().load()).isNull();
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.FERN);
    }

    @Test
    void givenAPageRenderedWithATheme_whenAnAjaxClickSwitchesTheTheme_thenTheResponseKeepsTheThemeTheBrowserHas() {
        // given
        fernAndOcean(null);
        tester.startPage(ThemeSwitchPage.class);

        // when
        tester.clickLink("switch");

        // then
        assertThat(html()).containsPattern("<component id=\"switch\\w*\"").doesNotContain("themes/ocean");
    }

    @Test
    void givenAThemeSwitchedOverAjax_whenThePageRendersAsAWholeAgain_thenItHasTheNewTheme() {
        // given
        fernAndOcean(null);
        ThemeSwitchPage page = tester.startPage(ThemeSwitchPage.class);
        tester.clickLink("switch");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("themes/ocean").doesNotContain("themes/fern");
    }

    @Test
    void givenAPageThatSwitchedItsTheme_whenItIsStored_thenItSerializesWithItsTheme() {
        // given
        fernAndOcean(null);
        ThemeSwitchPage page = tester.startPage(ThemeSwitchPage.class);
        tester.clickLink("switch");

        // when
        byte[] stored = serialized(page);

        // then
        assertThat(stored).isNotEmpty();
    }

    @Test
    void givenNoThemeStore_whenTheThemeIsSwitched_thenItFailsNamingTheSetting() {
        // given
        tester.startPage(PlainPage.class);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> settings().setCurrentTheme(ThemeSwitchPage.OCEAN))
                .withMessageContaining("setThemeStore");
    }

    @Test
    void givenAThemeStore_whenSwitchingToAThemeThatWasNotAdded_thenItFailsNamingAddTheme() {
        // given
        settings().setThemeStore(memoryThemeStore(null));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings().setCurrentTheme(ThemeSwitchPage.OCEAN))
                .withMessageContaining("addTheme");
    }

    @Test
    void givenAThemeAddedTwice_whenTheThemesAreListed_thenItIsListedOnce() {
        // given
        settings().addTheme(ThemeSwitchPage.OCEAN).addTheme(ThemeSwitchPage.OCEAN);

        // when
        var themes = settings().getThemes();

        // then
        assertThat(themes).containsExactly(ThemeSwitchPage.OCEAN);
    }

    @Test
    void givenAnAddedTheme_whenSwitchingToAnotherThemeWithItsName_thenItIsRefused() {
        // given
        settings().setThemeStore(memoryThemeStore(null)).addTheme(ThemeSwitchPage.OCEAN);
        Theme impostor = new Theme("ocean", "Other ocean", ThemeSwitchPage.FERN.stylesheet());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings().setCurrentTheme(impostor));
    }

    @Test
    void givenAnAddedTheme_whenAnotherThemeWithItsNameIsAdded_thenItIsRefusedNamingIt() {
        // given
        settings().addTheme(ThemeSwitchPage.OCEAN);
        Theme impostor = new Theme("ocean", "Other ocean", ThemeSwitchPage.FERN.stylesheet());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings().addTheme(impostor)).withMessageContaining("ocean");
    }

    @Test
    void givenAnAddedTheme_whenThemesAreFoundByName_thenOnlyThatOneIsFound() {
        // given
        settings().addTheme(ThemeSwitchPage.OCEAN);

        // when
        Theme ocean = settings().findTheme("ocean");
        Theme fern = settings().findTheme("fern");

        // then
        assertThat(ocean).isEqualTo(ThemeSwitchPage.OCEAN);
        assertThat(fern).isNull();
    }

    @Test
    void givenADefaultTheme_whenItIsFoundByName_thenItIsFound() {
        // given
        settings().setDefaultTheme(ThemeSwitchPage.FERN);

        // when
        Theme fern = settings().findTheme("fern");

        // then
        assertThat(fern).isEqualTo(ThemeSwitchPage.FERN);
    }

    @Test
    void givenAPlainName_whenAThemeIsMade_thenItHasThatName() {
        // given
        String name = "brand-2";

        // when
        Theme theme = new Theme(name, "Brand", ThemeSwitchPage.FERN.stylesheet());

        // then
        assertThat(theme.name()).isEqualTo("brand-2");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Brand", "brand theme", "-brand", "brand-", "", "brand_2"})
    void givenANameThatIsNotPlain_whenAThemeIsMade_thenItIsRefused(String name) {
        // given
        ResourceReference css = ThemeSwitchPage.FERN.stylesheet();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new Theme(name, "Brand", css));
    }

    @Test
    void givenABlankLabel_whenAThemeIsMade_thenItIsRefused() {
        // given
        ResourceReference css = ThemeSwitchPage.FERN.stylesheet();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new Theme("brand", " ", css));
    }

    @Test
    void whenAThemeIsMadeWithoutAStylesheet_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new Theme("brand", "Brand", null));
    }

    @Test
    void givenStylesheetsNotAddedToEveryPage_whenAPageWithoutComponentsRenders_thenItHasNoStylesheet() {
        // given
        settings().setAddResources(false);

        // when
        tester.startPage(PlainPage.class);

        // then
        assertThat(html()).doesNotContain("shadwick-vega");
    }

    @Test
    void givenStylesheetsNotAddedToEveryPage_whenAPageWithAButtonRenders_thenTheButtonAddsTheStylesheetOnce() {
        // given
        settings().setAddResources(false);

        // when
        tester.startPage(ButtonPage.class);

        // then
        assertThat(html()).containsOnlyOnce("shadwick-vega");
    }

    @Test
    void givenShadwickInstalled_whenAPageWithAButtonRenders_thenTheStylesheetIsAddedOnce() {
        // given
        Class<ButtonPage> page = ButtonPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsOnlyOnce("shadwick-vega");
    }

    @Test
    void whenAnApplicationRunsInDevelopment_thenAccessibilityChecksFail() {
        // when
        // WicketTester's MockApplication runs in development mode
        AccessibilityChecks checks = settings().getAccessibilityChecks();

        // then
        assertThat(checks).isEqualTo(AccessibilityChecks.FAIL);
    }

    @Test
    void whenAnApplicationRunsInDeployment_thenAccessibilityChecksOnlyWarn() {
        // when
        other = new WicketTester(new MockApplication() {
            @Override
            public RuntimeConfigurationType getConfigurationType() {
                return RuntimeConfigurationType.DEPLOYMENT;
            }
        });

        // then
        assertThat(ShadwickSettings.get(other.getApplication()).getAccessibilityChecks()).isEqualTo(AccessibilityChecks.WARN);
    }
}

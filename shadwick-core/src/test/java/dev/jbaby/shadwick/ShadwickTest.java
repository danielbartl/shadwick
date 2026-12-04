package dev.jbaby.shadwick;

import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.resource.UrlResourceReference;
import org.apache.wicket.settings.RequestCycleSettings;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ShadwickTest {

    private WicketTester tester;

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
    }

    @Test
    void installKeepsWicketsStrictCspUnchanged() {
        tester.startPage(PlainPage.class);
        String csp = tester.getLastResponse().getHeader("Content-Security-Policy");

        assertThat(csp)
                .contains("script-src 'strict-dynamic' 'nonce-")
                .contains("style-src 'nonce-")
                .contains("img-src 'self';")
                .doesNotContain("data:")
                .doesNotContain("unsafe-inline")
                .doesNotContain("unsafe-eval");
    }

    @Test
    void installLeavesAPolicyTheApplicationTurnedOffOff() {
        WicketTester withoutCsp = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init(); // turns the policy off, as an application can
                Shadwick.install(this);
                getRequestCycleSettings().setRenderStrategy(RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
            }
        });
        withoutCsp.startPage(PlainPage.class);

        assertThat(withoutCsp.getLastResponse().getHeader("Content-Security-Policy")).isNull();
        withoutCsp.destroy();
    }

    @Test
    void installAddsTheDefaultSkinsStylesheetToEveryPage() {
        tester.startPage(PlainPage.class);

        assertThat(tester.getLastResponseAsString()).containsPattern("css/shadwick-vega[^\"]*\\.css").doesNotContain("shadwick-lyra");
    }

    @Test
    void theConfiguredSkinsStylesheetIsAdded() {
        ShadwickSettings.get(tester.getApplication()).setSkin(Skin.LYRA);
        tester.startPage(PlainPage.class);

        assertThat(tester.getLastResponseAsString()).containsPattern("css/shadwick-lyra[^\"]*\\.css").doesNotContain("shadwick-vega");
    }

    @Test
    void anApplicationCanChooseTheEmbeddedBundleIndependentlyOfItsSkin() {
        ShadwickSettings.get(tester.getApplication()).setSkin(Skin.LYRA).setBundle(Bundle.EMBEDDED);
        tester.startPage(ButtonPage.class);
        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("shadwick-lyra-embedded").doesNotContain("shadwick-vega");
    }

    @Test
    void embeddedResourceReferencesCanBeReplacedThroughWicket() {
        ShadwickSettings.get(tester.getApplication()).setBundle(Bundle.EMBEDDED);
        tester.getApplication().addResourceReplacement(Shadwick.css(Skin.VEGA, Bundle.EMBEDDED),
                new UrlResourceReference(Url.parse("https://cdn.example.com/embedded.css")));
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("https://cdn.example.com/embedded.css");
    }

    @Test
    void theSkinStoreChoosesTheSkinPerRequest() {
        Skin[] stored = {Skin.LYRA};
        ShadwickSettings.get(tester.getApplication()).setSkinStore(new SkinStore() {
            @Override
            public Skin load() {
                return stored[0];
            }

            @Override
            public void save(Skin skin) {
                stored[0] = skin;
            }
        });

        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("shadwick-lyra").doesNotContain("shadwick-vega");

        // Nothing stored: the app-wide skin
        stored[0] = null;
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("shadwick-vega").doesNotContain("shadwick-lyra");
    }

    /** A skin store holding one skin for every request, as a session would for one user. */
    private static SkinStore memoryStore() {
        return new SkinStore() {
            private Skin skin;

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

    @Test
    void anAjaxUpdateKeepsTheSkinThePageWasRenderedWith() {
        ShadwickSettings.get(tester.getApplication()).setSkinStore(memoryStore());
        SkinSwitchPage page = tester.startPage(SkinSwitchPage.class);
        assertThat(tester.getLastResponseAsString()).contains("shadwick-vega");

        tester.clickLink("switch");

        // The browser has vega's stylesheet: lyra's on top would mix the two
        tester.assertComponentOnAjaxResponse("switch");
        assertThat(tester.getLastResponseAsString()).contains("shadwick-vega").doesNotContain("shadwick-lyra");

        // Rendered as a whole again, the page has the new skin
        tester.startPage(page);
        assertThat(tester.getLastResponseAsString()).contains("shadwick-lyra").doesNotContain("shadwick-vega");
    }

    @Test
    void switchingTheSkinNeedsASkinStore() {
        tester.startPage(PlainPage.class);

        assertThatIllegalStateException()
                .isThrownBy(() -> ShadwickSettings.get(tester.getApplication()).setCurrentSkin(Skin.LYRA))
                .withMessageContaining("setSkinStore");
    }

    /** A theme store holding one theme name for every request, as a session would for one user. */
    private static ThemeStore memoryThemeStore() {
        return new ThemeStore() {
            private String name;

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

    @Test
    void withoutAThemeOnlyTheSkinsStylesheetIsAdded() {
        assertThat(ShadwickSettings.get(tester.getApplication()).getDefaultTheme()).isNull();
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("shadwick-vega").doesNotContain("themes/");
    }

    @Test
    void theDefaultThemesStylesheetComesRightAfterTheSkinsWithTheNonce() {
        ShadwickSettings.get(tester.getApplication()).setDefaultTheme(ThemeSwitchPage.FERN);
        tester.startPage(ButtonPage.class);

        String html = tester.getLastResponseAsString();
        assertThat(html).containsOnlyOnce("themes/fern").containsOnlyOnce("shadwick-vega");
        assertThat(html.indexOf("themes/fern")).isGreaterThan(html.indexOf("shadwick-vega"));
        assertThat(html).containsPattern("<link [^>]*themes/fern[^>]*nonce=\"[^\"]+\"");
        assertThat(tester.getLastResponse().getHeader("Content-Security-Policy")).doesNotContain("unsafe-inline");
    }

    @Test
    void theThemeComesWithTheEmbeddedBundleAndWhereAComponentAddsTheStylesheet() {
        ShadwickSettings.get(tester.getApplication()).setDefaultTheme(ThemeSwitchPage.FERN)
                .setBundle(Bundle.EMBEDDED).setAddResources(false);
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).doesNotContain("themes/fern");

        tester.startPage(ButtonPage.class);
        String html = tester.getLastResponseAsString();
        assertThat(html).containsOnlyOnce("shadwick-vega-embedded").containsOnlyOnce("themes/fern");
        assertThat(html.indexOf("themes/fern")).isGreaterThan(html.indexOf("shadwick-vega-embedded"));
    }

    @Test
    void theThemeStoreChoosesTheThemePerUser() {
        ShadwickSettings settings = ShadwickSettings.get(tester.getApplication())
                .setDefaultTheme(ThemeSwitchPage.FERN).addTheme(ThemeSwitchPage.OCEAN).setThemeStore(memoryThemeStore());
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("themes/fern").doesNotContain("themes/ocean");

        settings.getThemeStore().save("ocean");
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("themes/ocean").doesNotContain("themes/fern");
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.OCEAN);

        // A name no theme has any more falls back to the default
        settings.getThemeStore().save("retired");
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.FERN);
        tester.startPage(PlainPage.class);
        assertThat(tester.getLastResponseAsString()).contains("themes/fern");

        // null goes back to the default
        settings.setCurrentTheme(ThemeSwitchPage.OCEAN).setCurrentTheme(null);
        assertThat(settings.getThemeStore().load()).isNull();
        assertThat(settings.getCurrentTheme()).isEqualTo(ThemeSwitchPage.FERN);
    }

    @Test
    void anAjaxUpdateKeepsTheThemeThePageWasRenderedWith() {
        ShadwickSettings.get(tester.getApplication()).setDefaultTheme(ThemeSwitchPage.FERN)
                .addTheme(ThemeSwitchPage.OCEAN).setThemeStore(memoryThemeStore());
        ThemeSwitchPage page = tester.startPage(ThemeSwitchPage.class);
        assertThat(tester.getLastResponseAsString()).contains("themes/fern");

        tester.clickLink("switch");
        tester.assertComponentOnAjaxResponse("switch");
        assertThat(tester.getLastResponseAsString()).doesNotContain("themes/ocean");

        tester.startPage(page);
        assertThat(tester.getLastResponseAsString()).contains("themes/ocean").doesNotContain("themes/fern");

        // The page keeps its theme with it when it is stored
        var bytes = new java.io.ByteArrayOutputStream();
        try (var out = new java.io.ObjectOutputStream(bytes)) {
            out.writeObject(page);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        assertThat(bytes.size()).isPositive();
    }

    @Test
    void switchingTheThemeNeedsAStoreAndASelectableTheme() {
        ShadwickSettings settings = ShadwickSettings.get(tester.getApplication());
        tester.startPage(PlainPage.class);
        assertThatIllegalStateException().isThrownBy(() -> settings.setCurrentTheme(ThemeSwitchPage.OCEAN))
                .withMessageContaining("setThemeStore");

        settings.setThemeStore(memoryThemeStore());
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setCurrentTheme(ThemeSwitchPage.OCEAN))
                .withMessageContaining("addTheme");
        Theme impostor = new Theme("ocean", "Other ocean", ThemeSwitchPage.FERN.stylesheet());
        settings.addTheme(ThemeSwitchPage.OCEAN).addTheme(ThemeSwitchPage.OCEAN);
        assertThat(settings.getThemes()).containsExactly(ThemeSwitchPage.OCEAN);
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setCurrentTheme(impostor));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.addTheme(impostor)).withMessageContaining("ocean");
        assertThat(settings.findTheme("ocean")).isEqualTo(ThemeSwitchPage.OCEAN);
        assertThat(settings.findTheme("fern")).isNull();
        settings.setDefaultTheme(ThemeSwitchPage.FERN);
        assertThat(settings.findTheme("fern")).isEqualTo(ThemeSwitchPage.FERN);
    }

    @Test
    void aThemeHasAPlainNameALabelAndAStylesheet() {
        var css = ThemeSwitchPage.FERN.stylesheet();
        assertThat(new Theme("brand-2", "Brand", css).name()).isEqualTo("brand-2");
        for (String bad : new String[] {"Brand", "brand theme", "-brand", "brand-", "", "brand_2"}) {
            assertThatIllegalArgumentException().as(bad).isThrownBy(() -> new Theme(bad, "Brand", css));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> new Theme("brand", " ", css));
        assertThatNullPointerException().isThrownBy(() -> new Theme("brand", "Brand", null));
    }

    @Test
    void theStylesheetCanBeReplacedForExampleWithACdn() {
        tester.getApplication().addResourceReplacement(Shadwick.css(Skin.VEGA),
                new UrlResourceReference(Url.parse("https://cdn.example.com/shadwick-vega.css")));
        tester.startPage(PlainPage.class);

        assertThat(tester.getLastResponseAsString())
                .contains("https://cdn.example.com/shadwick-vega.css")
                .doesNotContainPattern("Shadwick/css/shadwick-vega[^\"]*\\.css");
    }

    @Test
    void addingTheStylesheetToEveryPageCanBeTurnedOff() {
        ShadwickSettings.get(tester.getApplication()).setAddResources(false);
        tester.startPage(PlainPage.class);

        assertThat(tester.getLastResponseAsString()).doesNotContain("shadwick-vega");
    }

    @Test
    void turnedOffTheStylesheetIsStillAddedWhereAComponentIsUsed() {
        ShadwickSettings.get(tester.getApplication()).setAddResources(false);
        tester.startPage(ButtonPage.class);

        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("shadwick-vega");
    }

    @Test
    void theStylesheetIsAddedOnceWithComponentsAndInstall() {
        tester.startPage(ButtonPage.class);

        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("shadwick-vega");
    }

    @Test
    void accessibilityChecksFailInDevelopmentAndWarnInDeployment() {
        // WicketTester's MockApplication runs in development mode
        assertThat(ShadwickSettings.get(tester.getApplication()).getAccessibilityChecks()).isEqualTo(AccessibilityChecks.FAIL);

        WicketTester deployment = new WicketTester(new MockApplication() {
            @Override
            public org.apache.wicket.RuntimeConfigurationType getConfigurationType() {
                return org.apache.wicket.RuntimeConfigurationType.DEPLOYMENT;
            }
        });
        assertThat(ShadwickSettings.get(deployment.getApplication()).getAccessibilityChecks()).isEqualTo(AccessibilityChecks.WARN);
        deployment.destroy();
    }
}

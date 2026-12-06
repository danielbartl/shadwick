package dev.jbaby.shadwick.behaviors;

import com.github.openjson.JSONObject;
import dev.jbaby.shadwick.ShadwickSettings;
import dev.jbaby.shadwick.Sw;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.OnDomReadyHeaderItem;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.resource.loader.ComponentStringResourceLoader;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ToastBehaviorTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** The options object of the first toast in a script or response. */
    private static JSONObject options(String script) {
        int call = script.indexOf("Shadwick.toast(");
        return new JSONObject(script.substring(script.indexOf(",{", call) + 1, script.indexOf(");", call)));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private ShadwickSettings settings() {
        return ShadwickSettings.get(tester.getApplication());
    }

    /** A page with toasts and two links: one shows a success toast for 8 seconds, the other two plain toasts. */
    public static class ToastPage extends WebPage implements IMarkupResourceStreamProvider {
        public ToastPage() {
            add(Sw.Behaviors.toasts());
            add(new AjaxLink<Void>("notify") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    Sw.toast(target, "Saved", ToastBehavior.Variant.SUCCESS, "Done", Duration.ofSeconds(8));
                }
            });
            add(new AjaxLink<Void>("plain") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    Sw.toast(target, "One");
                    Sw.toast(target, "Two", ToastBehavior.Variant.INFO);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><a wicket:id='notify'>Notify</a>"
                    + "<a wicket:id='plain'>Plain</a></body></html>");
        }
    }

    /** Both toast behaviors on one page: the same configuration script, so it is rendered once. */
    public static class BothBehaviorsPage extends ToastPage {
        public BothBehaviorsPage() {
            add(Sw.Behaviors.feedbackToasts());
        }
    }

    /** A toast page with a link that moves its toasts to the top start, two at a time. */
    public static class ConfigurePage extends ToastPage {
        public ConfigurePage() {
            add(new AjaxLink<Void>("configure") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    ToastBehavior.configure(target, ToastBehavior.Position.TOP_START, 2);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><a wicket:id='notify'>Notify</a><a wicket:id='plain'>Plain</a>"
                    + "<a wicket:id='configure'>Configure</a></body></html>");
        }
    }

    /** A toast page that shows a toast when it renders. */
    public static class InitialPage extends ToastPage {
        @Override
        public void renderHead(IHeaderResponse response) {
            super.renderHead(response);
            response.render(OnDomReadyHeaderItem.forScript(ToastBehavior.script(this, "Full render", null, null, Duration.ZERO)));
        }
    }

    private void useGermanToastLabels() {
        tester.getApplication().getResourceSettings().getStringResourceLoaders().add(0, new ComponentStringResourceLoader() {
            @Override
            public String loadStringResource(Component component, String key, Locale locale, String style, String variation) {
                return switch (key) {
                    case "ToastBehavior.close" -> "Schließen";
                    case "ToastBehavior.label" -> "Mitteilungen (Alt+T)";
                    default -> null;
                };
            }
        });
    }

    @ParameterizedTest
    @EnumSource(ToastBehavior.Variant.class)
    void givenAVariantAndATitle_whenAToastScriptIsMade_thenItCarriesThemTheDefaultDurationAndTheControlLabels(ToastBehavior.Variant variant) {
        // given
        String title = "Title";

        // when
        String script = ToastBehavior.script("Body", variant, title);

        // then
        assertThat(script).startsWith("Shadwick.toast(\"Body\",").endsWith(");");
        JSONObject options = options(script);
        assertThat(options.getString("variant")).isEqualTo(variant.name().toLowerCase(Locale.ROOT));
        assertThat(options.getString("title")).isEqualTo("Title");
        assertThat(options.getLong("duration")).isEqualTo(5000);
        assertThat(options.getString("dismissLabel")).isEqualTo("Dismiss notification");
        assertThat(options.getString("regionLabel")).isEqualTo("Notifications (Alt+T)");
    }

    @Test
    void givenNoVariantABlankTitleAndADurationOfZero_whenTheScriptIsMade_thenItIsADefaultToastWithoutATitleThatStays() {
        // given
        String blankTitle = "  ";

        // when
        String script = ToastBehavior.script("Body", null, blankTitle, Duration.ZERO);

        // then
        JSONObject options = options(script);
        assertThat(options.getString("variant")).isEqualTo("default");
        assertThat(options.has("title")).isFalse();
        assertThat(options.getLong("duration")).isZero();
    }

    @Test
    void givenTextWithMarkupQuotesControlCharactersAndSeparators_whenTheScriptIsMade_thenTheyAreEscapedAndTheTextSurvives() {
        // given
        String text = "</script><script>window.unsafe=true</script>\"\\\n   Zoë & 李";

        // when
        String script = ToastBehavior.script(text, ToastBehavior.Variant.ERROR, text);

        // then
        assertThat(script).doesNotContain("<", "\n", " ", " ").contains("\\u003c", "\\u2028", "\\u2029", "Zoë & 李");
        assertThat(options(script).getString("title")).isEqualTo(text);
    }

    static Stream<Duration> invalidDurations() {
        return Stream.of(Duration.ofMillis(-1), Duration.ofNanos(1), Duration.ofMillis(2147483648L), Duration.ofSeconds(Long.MAX_VALUE));
    }

    @ParameterizedTest
    @MethodSource("invalidDurations")
    void givenANegativeFractionalOrTooLongDuration_whenTheScriptIsMade_thenItIsRefusedRatherThanOverflowingBrowserTimers(Duration duration) {
        // given
        String text = "Body";

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> ToastBehavior.script(text, null, null, duration));
    }

    @Test
    void whenTheTextOrTheDurationIsNull_thenTheScriptIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> ToastBehavior.script(null, null, null));
        assertThatNullPointerException().isThrownBy(() -> ToastBehavior.script("Body", null, null, null));
    }

    @Test
    void whenAPageWithToastsRenders_thenItLoadsShadwicksScriptAndStylesheet() {
        // when
        tester.startPage(ToastPage.class);

        // then
        assertThat(html()).contains("shadwick.js", "shadwick-vega");
    }

    @Test
    void givenAToastPage_whenALinkShowsAToast_thenTheResponseShowsItForItsDurationWithoutAFeedbackMessage() {
        // given
        ToastPage page = tester.startPage(ToastPage.class);

        // when
        tester.clickLink("notify");

        // then
        assertThat(html()).contains("Shadwick.toast(\"Saved\",").doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        assertThat(options(html()).getLong("duration")).isEqualTo(8000);
        assertThat(page.getFeedbackMessages().isEmpty()).isTrue();
    }

    @Test
    void givenAToastPage_whenALinkShowsTwoToasts_thenTheResponseShowsBoth() {
        // given
        tester.startPage(ToastPage.class);

        // when
        tester.clickLink("plain");

        // then
        assertThat(html()).contains("Shadwick.toast(\"One\",", "Shadwick.toast(\"Two\",");
    }

    @Test
    void whenAnApplicationStarts_thenItsToastsStackThreeAtTheBottomEndWithoutRichColours() {
        // when
        ShadwickSettings settings = settings();

        // then
        assertThat(settings.getToastPosition()).isEqualTo(ToastBehavior.Position.BOTTOM_END);
        assertThat(settings.getVisibleToasts()).isEqualTo(3);
        assertThat(settings.isToastRichColors()).isFalse();
    }

    @Test
    void givenBothToastBehaviorsOnAPage_whenItRenders_thenTheApplicationsToastConfigurationIsRenderedOnce() {
        // given
        Class<BothBehaviorsPage> page = BothBehaviorsPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.configureToasts(")
                .contains("Shadwick.configureToasts({\"position\":\"bottom-end\",\"visibleToasts\":3,\"richColors\":false});");
    }

    @Test
    void givenOtherToastSettings_whenAPageRenders_thenItsToastConfigurationFollowsThem() {
        // given
        settings().setToastPosition(ToastBehavior.Position.TOP_CENTER).setVisibleToasts(5).setToastRichColors(true);

        // when
        tester.startPage(BothBehaviorsPage.class);

        // then
        assertThat(html()).contains("Shadwick.configureToasts({\"position\":\"top-center\",\"visibleToasts\":5,\"richColors\":true});")
                .doesNotContain("style=");
    }

    @Test
    void whenThePositionsAreListed_thenTheirValuesAreLogical() {
        // when
        Stream<String> values = Arrays.stream(ToastBehavior.Position.values()).map(ToastBehavior.Position::value);

        // then
        assertThat(values).containsExactly("top-start", "top-center", "top-end", "bottom-start", "bottom-center", "bottom-end");
    }

    @ParameterizedTest
    @CsvSource({"BOTTOM_START, 1, bottom-start", "TOP_END, 10, top-end"})
    void givenAPositionAndAStackSize_whenTheConfigurationScriptIsMade_thenItCarriesBoth(
            ToastBehavior.Position position, int visible, String value) {
        // given
        String expected = "Shadwick.configureToasts({\"position\":\"" + value + "\",\"visibleToasts\":" + visible + "});";

        // when
        String script = ToastBehavior.configureScript(position, visible);

        // then
        assertThat(script).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 11})
    void givenAStackSizeOutsideOneToTen_whenTheConfigurationScriptIsMade_thenItIsRefused(int visible) {
        // given
        ToastBehavior.Position position = ToastBehavior.Position.TOP_END;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> ToastBehavior.configureScript(position, visible));
    }

    @Test
    void whenTheConfigurationScriptHasNoPosition_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> ToastBehavior.configureScript(null, 3));
    }

    @Test
    void givenTheApplicationsSettings_whenNoToastsOrNoPositionAreSet_thenTheyAreRefused() {
        // given
        ShadwickSettings settings = settings();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setVisibleToasts(0));
        assertThatNullPointerException().isThrownBy(() -> settings.setToastPosition(null));
    }

    @Test
    void givenAToastPage_whenALinkMovesItsToasts_thenTheResponseConfiguresThem() {
        // given
        tester.startPage(ConfigurePage.class);

        // when
        tester.clickLink("configure");

        // then
        assertThat(html()).contains("Shadwick.configureToasts({\"position\":\"top-start\",\"visibleToasts\":2});");
    }

    @Test
    void givenGermanControlLabels_whenAPageShowsAToastAsItRenders_thenTheScriptIsLoadedAndHasTheLabels() {
        // given
        useGermanToastLabels();

        // when
        tester.startPage(InitialPage.class);

        // then
        assertThat(html()).contains("shadwick.js", "Shadwick.toast(\"Full render\",", "Schließen", "Mitteilungen (Alt+T)")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenGermanControlLabels_whenALinkShowsAToast_thenTheAjaxScriptHasTheLabelsToo() {
        // given
        useGermanToastLabels();
        tester.startPage(InitialPage.class);

        // when
        tester.clickLink("notify");

        // then
        assertThat(html()).contains("Schließen", "Mitteilungen (Alt+T)");
    }
}

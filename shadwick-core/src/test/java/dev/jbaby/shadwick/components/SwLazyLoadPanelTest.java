package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.SkeletonBehavior;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.AjaxLazyLoadPanel;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwLazyLoadPanelTest {
    private static final Pattern TIMER = Pattern.compile("Wicket\\.Timer\\.set\\('[^']*', function\\(\\)\\{.*?\\}, (\\d+)\\)");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String attribute, String value) {
        return TagTester.createTagsByAttribute(html(), attribute, value, false);
    }

    /** The delays in milliseconds of the timers the last response (re)schedules in the browser. */
    private List<Long> timers() {
        return TIMER.matcher(html()).results().map(timer -> Long.parseLong(timer.group(1))).toList();
    }

    private void runTimers() {
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());
    }

    private void render(SwLazyLoadPanel<?> panel) {
        tester.startComponentInPage(panel);
    }

    private static SwLazyLoadPanel<Component> counting(int[] loads) {
        return Sw.Components.lazyLoad("lazy", id -> {
            loads[0]++;
            return new Label(id, "Loaded content");
        });
    }

    /** A label model that counts its reads in counts[0] and its detaches in counts[1]. */
    private static IModel<String> countingLabel(int[] counts) {
        return new IModel<>() {
            @Override
            public String getObject() {
                counts[0]++;
                return "Loading <report>";
            }

            @Override
            public void detach() {
                counts[1]++;
            }
        };
    }

    private LazyPage restore(LazyPage page) {
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (LazyPage) serializer.deserialize(serializer.serialize(page));
    }

    /** A panel whose content is ready when {@link #ready} is set, counting its loads and completions. */
    public static class Deferred extends SwLazyLoadPanel<Component> {
        boolean ready;
        int loads;
        int completions;
        Duration interval = Duration.ofSeconds(1);

        Deferred(String id) {
            super(id);
        }

        @Override
        protected boolean isContentReady() {
            return ready;
        }

        @Override
        public Duration getUpdateInterval() {
            return interval;
        }

        @Override
        public Component getLazyLoadComponent(String id) {
            loads++;
            return new Label(id, "Report ready");
        }

        @Override
        protected void onContentLoaded(Component content, Optional<AjaxRequestTarget> target) {
            super.onContentLoaded(content, target);
            completions++;
        }
    }

    /** Two pending panels and buttons that make both ready, replace the first, add a second and show the first. */
    public static class LazyPage extends WebPage implements IMarkupResourceStreamProvider {
        Deferred first = new Deferred("first");
        Deferred second = new Deferred("second");
        int replacements;

        public LazyPage() {
            add(first, second, SwButton.onClick("ready", "Ready", target -> {
                first.ready = true;
                second.ready = true;
            }));
            add(SwButton.onClick("replace", "Replace pending", target -> {
                first = new Deferred("first");
                first.ready = true;
                first.setLoadingLabel("Replacement " + ++replacements);
                addOrReplace(first);
                target.add(first);
            }));
            add(SwButton.onClick("add", "Add panel", target -> {
                second = new Deferred("second");
                second.ready = true;
                addOrReplace(second);
                target.add(second);
            }));
            add(SwButton.onClick("show", "Show", target -> {
                first.setVisible(true);
                target.add(first);
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='first'></div><div wicket:id='second'></div><button wicket:id='ready'></button>"
                    + "<button wicket:id='replace'></button><button wicket:id='add'></button><button wicket:id='show'></button></body></html>");
        }
    }

    /** One panel made by the factory. */
    public static class FactoryPage extends WebPage implements IMarkupResourceStreamProvider {
        public FactoryPage() {
            add(Sw.Components.lazyLoad("lazy", id -> new Label(id, "Loaded content")));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='lazy'></div></body></html>");
        }
    }

    /** Wicket's own lazy panel beside Shadwick's. */
    public static class MixedPage extends WebPage implements IMarkupResourceStreamProvider {
        final AjaxLazyLoadPanel<Component> standard = new AjaxLazyLoadPanel<>("standard") {
            @Override
            public Component getLazyLoadComponent(String id) {
                return new Label(id, "Standard loaded");
            }
        };
        final SwLazyLoadPanel<Component> shadwick = SwLazyLoadPanel.of("shadwick", id -> new Label(id, "Shadwick loaded"));

        public MixedPage() {
            add(standard, shadwick);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> t) {
            return new StringResourceStream("<html><body><div wicket:id='standard'></div><div wicket:id='shadwick'></div></body></html>");
        }
    }

    static Stream<Duration> intervals() {
        return Stream.of(null, Duration.ZERO, Duration.ofNanos(1), Duration.ofMillis(-1), Duration.ofDays(100), Duration.ofSeconds(Long.MAX_VALUE));
    }

    @Test
    void givenAFactoryPanel_whenItRenders_thenItsContentIsntLoadedYetAndItIsBusy() {
        // given
        int[] loads = {0};

        // when
        render(counting(loads));

        // then
        assertThat(loads[0]).isZero();
        assertThat(tester.getTagByWicketId("lazy").getAttribute("aria-busy")).isEqualTo("true");
    }

    @Test
    void whenAPanelRenders_thenItHasOneNamedStatusAndThreeDecorativeLineSkeletons() {
        // when
        render(counting(new int[1]));

        // then
        assertThat(tags("role", "status")).hasSize(1);
        assertThat(tester.getTagByWicketId("status").getValue()).isEqualTo("Loading content…");
        assertThat(tags("data-shape", "line")).hasSize(3).allMatch(tag -> "true".equals(tag.getAttribute("aria-hidden")));
    }

    @Test
    void whenAPanelRenders_thenItHasALoadLinkForBrowsersWithoutJavaScript() {
        // when
        render(counting(new int[1]));

        // then
        assertThat(html()).contains("<noscript>", "Load content").doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void whenAPageWithAPanelRenders_thenOneTimerChecksAfterATenthOfASecond() {
        // when
        tester.startPage(FactoryPage.class);

        // then
        assertThat(timers()).containsExactly(100L);
    }

    @Test
    void givenARenderedPanel_whenTheTimerRuns_thenTheContentIsLoadedOnceAndReplacesTheSkeletons() {
        // given
        int[] loads = {0};
        var panel = counting(loads);
        render(panel);

        // when
        runTimers();

        // then
        assertThat(loads[0]).isEqualTo(1);
        assertThat(panel.isLoaded()).isTrue();
        assertThat(tester.getTagByWicketId("lazy").getAttribute("aria-busy")).isEqualTo("false");
        assertThat(html()).contains("Loaded content").doesNotContain("sw-skeleton");
    }

    @Test
    void givenAPageWithAPanel_whenTheTimerLoadsIt_thenTheTimerStops() {
        // given
        tester.startPage(FactoryPage.class);

        // when
        runTimers();

        // then
        assertThat(timers()).isEmpty();
    }

    @Test
    void givenTwoPendingPanelsCheckingEvery750msAnd2s_whenTheTimerRuns_thenNeitherLoadsAndTheTimerChecksAgainAfter750ms() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        page.first.interval = Duration.ofMillis(750);
        page.second.interval = Duration.ofSeconds(2);

        // when
        runTimers();

        // then
        assertThat(page.first.loads).isZero();
        assertThat(page.second.loads).isZero();
        assertThat(timers()).containsExactly(750L);
    }

    @Test
    void givenTheFasterPanelReady_whenTheTimerRuns_thenOnlyItLoadsAndTheTimerChecksAgainAfter2s() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        page.first.interval = Duration.ofMillis(750);
        page.second.interval = Duration.ofSeconds(2);
        runTimers();
        page.first.ready = true;

        // when
        runTimers();

        // then
        assertThat(page.first.loads).isEqualTo(1);
        assertThat(page.first.completions).isEqualTo(1);
        assertThat(page.second.loads).isZero();
        assertThat(timers()).containsExactly(2000L);
    }

    @Test
    void givenTheLastPendingPanelReady_whenTheTimerRuns_thenItLoadsAndTheTimerStops() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        page.first.ready = true;
        runTimers();
        page.second.ready = true;

        // when
        runTimers();

        // then
        assertThat(page.second.loads).isEqualTo(1);
        assertThat(timers()).isEmpty();
    }

    @Test
    void givenAPendingPanel_whenItIsReplacedOverAjax_thenTheNewPanelIsShownPending() {
        // given
        tester.startPage(LazyPage.class);

        // when
        tester.clickLink("replace");

        // then
        assertThat(html()).contains("Replacement 1");
    }

    @Test
    void givenAPendingPanelReplacedByAReadyOne_whenTheTimerRuns_thenOnlyTheNewOneLoads() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        Deferred old = page.first;
        tester.clickLink("replace");

        // when
        runTimers();

        // then
        assertThat(old.loads).isZero();
        assertThat(page.first.loads).isEqualTo(1);
    }

    @Test
    void givenEveryPanelLoadedAndTheTimerStopped_whenAPanelIsAddedOverAjax_thenTheTimerStartsAgain() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        page.first.ready = true;
        page.second.ready = true;
        runTimers();

        // when
        tester.clickLink("add");

        // then
        assertThat(timers()).containsExactly(100L);
    }

    @Test
    void givenAPanelAddedAfterTheTimerStopped_whenTheTimerRuns_thenItLoadsAndTheTimerStopsAgain() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        page.first.ready = true;
        page.second.ready = true;
        runTimers();
        tester.clickLink("add");

        // when
        runTimers();

        // then
        assertThat(page.second.loads).isEqualTo(1);
        assertThat(timers()).isEmpty();
    }

    @Test
    void givenAHiddenReadyPanelBesideAVisibleReadyOne_whenTheTimerRuns_thenOnlyTheVisibleOneLoadsAndTheTimerStops() {
        // given
        var page = new LazyPage();
        page.first.ready = true;
        page.first.setVisible(false);
        page.second.ready = true;
        tester.startPage(page);

        // when
        runTimers();

        // then
        assertThat(page.first.loads).isZero();
        assertThat(page.second.loads).isEqualTo(1);
        assertThat(timers()).isEmpty();
    }

    @Test
    void givenAHiddenReadyPanel_whenItIsShownOverAjax_thenItIsntLoadedYet() {
        // given
        var page = new LazyPage();
        page.first.ready = true;
        page.first.setVisible(false);
        page.second.ready = true;
        tester.startPage(page);
        runTimers();

        // when
        tester.clickLink("show");

        // then
        assertThat(page.first.loads).isZero();
    }

    @Test
    void givenAPanelShownAfterTheTimerStopped_whenTheTimerRuns_thenItLoads() {
        // given
        var page = new LazyPage();
        page.first.ready = true;
        page.first.setVisible(false);
        page.second.ready = true;
        tester.startPage(page);
        runTimers();
        tester.clickLink("show");

        // when
        runTimers();

        // then
        assertThat(page.first.loads).isEqualTo(1);
    }

    @Test
    void givenAPendingPanel_whenItsLoadLinkIsFollowedWithoutJavaScript_thenNothingLoads() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);

        // when
        tester.clickLink("first:content:load");

        // then
        assertThat(page.first.loads).isZero();
    }

    @Test
    void givenAReadyPanel_whenItsLoadLinkIsFollowedWithoutJavaScript_thenThePageShowsTheLoadedContent() {
        // given
        LazyPage page = tester.startPage(LazyPage.class);
        tester.clickLink("first:content:load");
        page.first.ready = true;

        // when
        tester.clickLink("first:content:load");

        // then
        assertThat(page.first.loads).isEqualTo(1);
        assertThat(page.first.completions).isEqualTo(1);
        assertThat(tester.getTagByWicketId("first").getAttribute("aria-busy")).isEqualTo("false");
        assertThat(html()).contains("Report ready");
    }

    @Test
    void givenOneBoxAsThePlaceholder_whenThePanelRenders_thenItHasOneBoxSkeleton() {
        // given
        var panel = SwLazyLoadPanel.of("lazy", id -> new Label(id, "Loaded")).setPlaceholder(SkeletonBehavior.Shape.BOX, 1);

        // when
        render(panel);

        // then
        assertThat(tags("data-shape", "box")).hasSize(1);
    }

    @Test
    void givenAPanel_whenAPlaceholderOfNoSkeletonsOrNoShapeIsSet_thenItIsRefused() {
        // given
        var panel = SwLazyLoadPanel.of("lazy", id -> new Label(id, "Loaded"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> panel.setPlaceholder(SkeletonBehavior.Shape.LINE, 0));
        assertThatNullPointerException().isThrownBy(() -> panel.setPlaceholder(null, 1));
    }

    @Test
    void givenALabelModel_whenThePanelRenders_thenItIsReadOnceDetachedAndShownEscaped() {
        // given
        int[] counts = {0, 0};
        var panel = new Deferred("lazy");
        panel.setLoadingLabel(countingLabel(counts));

        // when
        render(panel);

        // then
        assertThat(counts).containsExactly(1, 1);
        assertThat(tester.getTagByWicketId("status").getValue()).isEqualTo("Loading &lt;report&gt;");
    }

    @Test
    void givenARenderedPanelWithALabelModel_whenItLoads_thenTheModelIsDetachedWithoutBeingReadAgain() {
        // given
        int[] counts = {0, 0};
        var panel = new Deferred("lazy");
        panel.setLoadingLabel(countingLabel(counts));
        render(panel);
        panel.ready = true;

        // when
        runTimers();

        // then
        assertThat(counts[0]).isEqualTo(1);
        assertThat(counts[1]).isGreaterThan(1);
    }

    @Test
    void givenALoadedPanelWithALabelModelHidden_whenThePageRendersAgain_thenTheModelIsDetachedWithoutBeingRead() {
        // given
        int[] counts = {0, 0};
        var panel = new Deferred("lazy");
        panel.setLoadingLabel(countingLabel(counts));
        render(panel);
        panel.ready = true;
        runTimers();
        int detached = counts[1];
        panel.setVisible(false);

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(counts[0]).isEqualTo(1);
        assertThat(counts[1]).isGreaterThan(detached);
    }

    @ParameterizedTest
    @CsvSource({"en-US,Loading content…,Load content", "de-AT,Inhalt wird geladen…,Inhalt laden",
            "fr,Chargement du contenu…,Charger le contenu", "es,Cargando contenido…,Cargar contenido", "it,Caricamento del contenuto…,Carica contenuto",
            "ja,コンテンツを読み込み中…,コンテンツを読み込む", "nl,Inhoud laden…,Inhoud laden", "pt-BR,A carregar conteúdo…,Carregar conteúdo",
            "hr,Učitavanje sadržaja…,Učitaj sadržaj", "fi,Loading content…,Load content"})
    void givenASessionLanguage_whenAPanelRenders_thenTheStatusAndTheLoadLinkAreInIt(String language, String status, String link) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        render(SwLazyLoadPanel.of("lazy", id -> new Label(id, "Loaded")));

        // then
        assertThat(tester.getTagByWicketId("status").getValue()).isEqualTo(status);
        assertThat(tester.getTagByWicketId("label").getValue()).isEqualTo(link);
    }

    @Test
    void givenARestoredPendingPage_whenItRenders_thenNothingIsLoaded() {
        // given
        var restored = restore(tester.startPage(LazyPage.class));

        // when
        tester.startPage(restored);

        // then
        assertThat(restored.first.loads).isZero();
    }

    @Test
    void givenARestoredPendingPage_whenItsPanelsBecomeReadyAndTheTimerRuns_thenBothLoad() {
        // given
        var restored = restore(tester.startPage(LazyPage.class));
        tester.startPage(restored);
        tester.clickLink("ready");

        // when
        tester.executeAllTimerBehaviors(restored);

        // then
        assertThat(restored.first.loads).isEqualTo(1);
        assertThat(restored.second.loads).isEqualTo(1);
    }

    @Test
    void givenARestoredLoadedPage_whenItRenders_thenItIsntLoadedAgainAndHasNoTimer() {
        // given
        var restored = restore(tester.startPage(LazyPage.class));
        tester.startPage(restored);
        tester.clickLink("ready");
        tester.executeAllTimerBehaviors(restored);
        var loaded = restore(restored);

        // when
        tester.startPage(loaded);

        // then
        assertThat(loaded.first.loads).isEqualTo(1);
        assertThat(timers()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("intervals")
    void givenAnIntervalThatIsMissingOrOutOfRange_whenThePanelRenders_thenItFailsBeforeInstallingATimer(Duration interval) {
        // given
        var panel = new Deferred("lazy");
        panel.interval = interval;

        // when / then
        assertThatThrownBy(() -> render(panel)).hasStackTraceContaining("update interval must be between");
    }

    @Test
    void whenTheFactoryHasNoContent_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> SwLazyLoadPanel.of("x", null));
    }

    @Test
    void givenAFactoryReturningAnotherId_whenTheTimerLoadsTheContent_thenItFails() {
        // given
        render(SwLazyLoadPanel.of("lazy", id -> new Label("wrong", "Bad")));

        // when / then
        assertThatThrownBy(this::runTimers).hasStackTraceContaining("Lazy content must use the id its factory is given");
    }

    @Test
    void givenAStandardWicketPanelBesideAShadwickOne_whenThePageRenders_thenOneTimerKeepsWicketsSecond() {
        // given
        var page = new MixedPage();

        // when
        tester.startPage(page);

        // then
        assertThat(timers()).containsExactly(1000L);
    }

    @Test
    void givenAStandardWicketPanelBesideAShadwickOne_whenTheTimerRuns_thenBothLoadAndTheTimerStops() {
        // given
        tester.startPage(MixedPage.class);

        // when
        runTimers();

        // then
        assertThat(html()).contains("Standard loaded", "Shadwick loaded");
        assertThat(timers()).isEmpty();
    }
}

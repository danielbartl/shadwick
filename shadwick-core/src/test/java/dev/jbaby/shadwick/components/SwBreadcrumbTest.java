package dev.jbaby.shadwick.components;

import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.resource.loader.ComponentStringResourceLoader;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SwBreadcrumbTest {

    private static final List<String> FOLDERS = List.of("Home", "Projects", "2026", "Shadwick", "Docs", "Breadcrumb");

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private static SwBreadcrumb<String> breadcrumb(IModel<List<String>> levels) {
        return SwBreadcrumb.of("breadcrumb", levels, (item, folder) -> item.add(new Link<Void>("link") {
            @Override
            public void onClick() {
            }
        }.add(new Label("label", folder))));
    }

    /** A collapsed trail whose links record the level they were clicked for. */
    private static SwBreadcrumb<String> recording(List<String> folders, List<String> clicked) {
        return SwBreadcrumb.of("breadcrumb", () -> folders, (item, folder) -> item.add(new Link<String>("link", item.getModel()) {
            @Override
            public void onClick() {
                clicked.add(getModelObject());
            }
        }.add(new Label("label", folder)))).setMaxItems(3);
    }

    private void render(SwBreadcrumb<String> breadcrumb) {
        tester.startComponentInPage(breadcrumb, Markup.of("<nav wicket:id='breadcrumb'></nav>"));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String attribute, String value) {
        return TagTester.createTagsByAttribute(html(), attribute, value, false);
    }

    /** The labels of the links on the trail and, separately, in the "…" menu. */
    private List<String> labels(String wicketId) {
        return tags("wicket:id", wicketId).stream().map(item -> item.getChild("wicket:id", "label").getValue()).toList();
    }

    /** For each item of this list, whether a separator follows it. */
    private List<Boolean> separated(String wicketId) {
        return tags("wicket:id", wicketId).stream().map(item -> item.getValue().contains("wicket:id=\"separator\"")).toList();
    }

    private TagTester nav() {
        return tester.getTagByWicketId("breadcrumb");
    }

    private void localize(String label, String more) {
        tester.getApplication().getResourceSettings().getStringResourceLoaders().addFirst(new ComponentStringResourceLoader() {
            @Override
            public String loadStringResource(Component component, String key, Locale locale, String style, String variation) {
                return switch (key) {
                    case "SwBreadcrumb.label" -> label;
                    case "SwBreadcrumb.more" -> more;
                    default -> null;
                };
            }
        });
    }

    private static <T> IModel<T> counting(T value, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public T getObject() {
                reads.incrementAndGet();
                return value;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    /** A collapsed trail whose levels the test changes, and a button that re-renders it. */
    public static class AjaxPage extends WebPage implements IMarkupResourceStreamProvider {
        final IModel<List<String>> levels = Model.ofList(new ArrayList<>(FOLDERS));
        final SwBreadcrumb<String> trail = breadcrumb(levels).setMaxItems(3);

        public AjaxPage() {
            add(trail);
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(trail)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><nav wicket:id='breadcrumb'></nav><button wicket:id='refresh'></button></body></html>");
        }
    }

    @Test
    void givenSixLevels_whenTheBreadcrumbRenders_thenAllAreShownInANamedNavWithoutMenuOrCurrentText() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS));

        // when
        render(breadcrumb);

        // then
        assertThat(labels("items")).containsExactlyElementsOf(FOLDERS);
        assertThat(tester.getTagByWicketId("more")).isNull();
        assertThat(tester.getTagByWicketId("currentItem")).isNull();
        assertThat(nav().getAttribute("aria-label")).isEqualTo("Breadcrumb");
    }

    @Test
    void givenSixLevelsAndAtMostThree_whenTheBreadcrumbRenders_thenItShowsTheFirstAMenuOfTheMiddleOnesAndTheLastTwo() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setMaxItems(3);

        // when
        render(breadcrumb);

        // then
        assertThat(labels("items")).containsExactly("Home");
        assertThat(labels("hidden")).containsExactly("Projects", "2026", "Shadwick");
        assertThat(labels("tail")).containsExactly("Docs", "Breadcrumb");
    }

    @Test
    void givenACollapsedTrail_whenItRenders_thenTheMenuButtonIsNamedAndOpensANativeMenuOfThreeItems() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setMaxItems(3);

        // when
        render(breadcrumb);

        // then
        TagTester button = tester.getTagByWicketId("button");
        assertThat(button.getAttribute("aria-label")).isEqualTo("Show more levels");
        assertThat(button.getAttribute("aria-haspopup")).isEqualTo("menu");
        assertThat(button.getAttribute("aria-expanded")).isEqualTo("false");
        TagTester menu = tester.getTagByWicketId("menu");
        assertThat(button.getAttribute("popovertarget")).isEqualTo(menu.getAttribute("id"));
        assertThat(menu.getAttribute("role")).isEqualTo("menu");
        assertThat(tags("role", "menuitem")).hasSize(3);
    }

    @Test
    void givenACollapsedTrail_whenItRenders_thenOnlyTheLastLevelIsCurrentAndHasNoSeparatorAfterIt() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setMaxItems(3);

        // when
        render(breadcrumb);

        // then
        assertThat(tags("aria-current", "page")).extracting(TagTester::getValue).singleElement().asString().contains("Breadcrumb");
        assertThat(separated("items")).containsExactly(true);
        assertThat(separated("tail")).containsExactly(true, false);
    }

    @Test
    void givenACollapsedTrailThatLostALevel_whenALinkIsClicked_thenItFindsItsOwnLevel() {
        // given
        List<String> folders = new ArrayList<>(FOLDERS);
        List<String> clicked = new ArrayList<>();
        render(recording(folders, clicked));
        folders.remove("Breadcrumb");

        // when
        tester.clickLink("breadcrumb:list:tail:4:link");

        // then
        assertThat(clicked).containsExactly("Docs");
    }

    @Test
    void givenExactlyAsManyLevelsAsTheMaximum_whenTheBreadcrumbRenders_thenAllAreShownWithoutAMenu() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setMaxItems(6);

        // when
        render(breadcrumb);

        // then
        assertThat(labels("items")).containsExactlyElementsOf(FOLDERS);
        assertThat(tester.getTagByWicketId("more")).isNull();
    }

    @Test
    void givenTheCurrentPagesTextAndAtMostTwo_whenTheBreadcrumbRenders_thenTheTextEndsTheTrailAndCountsAsALevel() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setCurrent(Model.of("Collapsing")).setMaxItems(2);

        // when
        render(breadcrumb);

        // then
        assertThat(labels("items")).containsExactly("Home");
        assertThat(labels("hidden")).containsExactly("Projects", "2026", "Shadwick", "Docs", "Breadcrumb");
        assertThat(labels("tail")).isEmpty();
        TagTester current = tester.getTagByWicketId("current");
        assertThat(current.getValue()).isEqualTo("Collapsing");
        assertThat(current.getAttribute("aria-current")).isEqualTo("page");
        assertThat(tags("aria-current", "page")).hasSize(1);
    }

    @Test
    void givenANullCurrentText_whenTheBreadcrumbRenders_thenTheLastLevelIsTheCurrentPageWithoutASeparator() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS.subList(0, 2))).setCurrent(Model.of((String) null));

        // when
        render(breadcrumb);

        // then
        assertThat(tester.getTagByWicketId("currentItem")).isNull();
        assertThat(separated("items")).containsExactly(true, false);
        assertThat(tags("aria-current", "page")).extracting(TagTester::getValue).singleElement().asString().contains("Projects");
    }

    @Test
    void givenANameInTheMarkup_whenTheBreadcrumbRenders_thenItKeepsIt() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS));

        // when
        tester.startComponentInPage(breadcrumb, Markup.of("<nav wicket:id='breadcrumb' aria-label='Folders'></nav>"));

        // then
        assertThat(nav().getAttribute("aria-label")).isEqualTo("Folders");
    }

    @Test
    void givenALabel_whenTheBreadcrumbRenders_thenItNamesTheNav() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS)).setLabel("Path");

        // when
        render(breadcrumb);

        // then
        assertThat(nav().getAttribute("aria-label")).isEqualTo("Path");
    }

    @Test
    void givenALevelsModel_whenACollapsedTrailRenders_thenItIsReadOnce() {
        // given
        AtomicInteger reads = new AtomicInteger();

        // when
        render(breadcrumb(counting(FOLDERS, reads, new AtomicInteger())).setMaxItems(3));

        // then
        assertThat(reads).hasValue(1);
    }

    @Test
    void givenNoLevels_whenTheBreadcrumbRenders_thenNothingIsShown() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(null)).setMaxItems(2);

        // when
        render(breadcrumb);

        // then
        assertThat(nav()).isNull();
        assertThat(html()).doesNotContain("<ol");
    }

    @Test
    void givenNoLevelsButACurrentText_whenTheBreadcrumbRenders_thenNothingIsShown() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(List.of())).setCurrent(Model.of("Home"));

        // when
        render(breadcrumb);

        // then
        assertThat(nav()).isNull();
    }

    @Test
    void givenABreadcrumb_whenAtMostOneLevelIsAsked_thenItIsRefused() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(FOLDERS));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> breadcrumb.setMaxItems(1));
    }

    @Test
    void givenTheApplicationsTexts_whenACollapsedTrailRenders_thenTheNavAndTheMenuButtonUseThem() {
        // given
        localize("Pfad", "Weitere Ebenen");

        // when
        render(breadcrumb(Model.ofList(FOLDERS)).setMaxItems(3));

        // then
        assertThat(nav().getAttribute("aria-label")).isEqualTo("Pfad");
        assertThat(tester.getTagByWicketId("button").getAttribute("aria-label")).isEqualTo("Weitere Ebenen");
    }

    @Test
    void givenACurrentTextWithMarkupAndANavLabelledByAHeading_whenTheBreadcrumbRenders_thenTheTextIsEscapedAndTheNameKept() {
        // given
        SwBreadcrumb<String> breadcrumb = breadcrumb(Model.ofList(List.of("Home"))).setCurrent("<b>Details</b>");

        // when
        tester.startComponentInPage(breadcrumb, Markup.of("<nav wicket:id='breadcrumb' aria-labelledby='path-heading'></nav>"));

        // then
        assertThat(nav().getAttribute("aria-labelledby")).isEqualTo("path-heading");
        assertThat(nav().getAttribute("aria-label")).isNull();
        assertThat(html()).contains("&lt;b&gt;Details&lt;/b&gt;").doesNotContain("<b>Details</b>");
    }

    @Test
    void givenLevelsCurrentAndLabelModels_whenTheBreadcrumbRenders_thenAllAreDetachedAndTheCurrentTextIsReadOnce() {
        // given
        AtomicInteger levelsDetached = new AtomicInteger();
        AtomicInteger currentDetached = new AtomicInteger();
        AtomicInteger currentReads = new AtomicInteger();
        AtomicInteger labelDetached = new AtomicInteger();
        var breadcrumb = breadcrumb(counting(FOLDERS, new AtomicInteger(), levelsDetached)).setCurrent(counting("Current", currentReads, currentDetached))
                .setLabel(counting("Path", new AtomicInteger(), labelDetached)).setMaxItems(2);

        // when
        render(breadcrumb);

        // then
        assertThat(levelsDetached.get()).isPositive();
        assertThat(currentDetached.get()).isPositive();
        assertThat(labelDetached.get()).isPositive();
        assertThat(currentReads).hasValue(1);
    }

    @Test
    void givenATrailWhoseLevelsWereCleared_whenItIsRefreshedOverAjax_thenItIsReplacedByAHiddenPlaceholder() {
        // given
        AjaxPage page = tester.startPage(AjaxPage.class);
        page.levels.setObject(List.of());

        // when
        tester.clickLink("refresh");

        // then
        assertThat(nav()).isNull();
        assertThat(html()).contains("hidden=");
    }

    @Test
    void givenAClearedTrailWithLevelsAgain_whenItIsRefreshedOverAjax_thenItIsReplacedWithItsCollapsedLevels() {
        // given
        AjaxPage page = tester.startPage(AjaxPage.class);
        String trail = nav().getAttribute("id");
        page.levels.setObject(List.of());
        tester.clickLink("refresh");
        page.levels.setObject(new ArrayList<>(List.of("Home", "A", "B", "C")));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(nav()).isNotNull();
        assertThat(html()).contains("<component id=\"" + trail + "\"");
        assertThat(labels("hidden")).containsExactly("A");
    }

    @Test
    void givenACollapsedTrailShortenedToTwoLevels_whenItIsRefreshedOverAjax_thenBothAreShownWithoutAMenu() {
        // given
        AjaxPage page = tester.startPage(AjaxPage.class);
        page.levels.setObject(new ArrayList<>(List.of("Home", "A", "B", "C")));
        tester.clickLink("refresh");
        page.levels.setObject(new ArrayList<>(List.of("Home", "A")));

        // when
        tester.clickLink("refresh");

        // then
        assertThat(tester.getTagByWicketId("more")).isNull();
        assertThat(labels("items")).containsExactly("Home", "A");
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.SkipLinkBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AppShellTest {
    private static final String HEADER = "<header wicket:id='header'><div wicket:id='end'><span wicket:id='action'></span></div></header>";

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** A site header whose end holds the application's own Save action. */
    private static SwSiteHeader headerWithAction() {
        SwSiteHeader header = new SwSiteHeader("header");
        WebMarkupContainer end = new WebMarkupContainer("end");
        end.add(Sw.Behaviors.siteHeaderEnd());
        end.add(new Label("action", "Save"));
        header.add(end);
        return header;
    }

    /** A page with skip links to a main container (by behavior), a button (by id) and a native control (by component). */
    public static class SkipPage extends WebPage implements IMarkupResourceStreamProvider {
        final WebMarkupContainer main = new WebMarkupContainer("main");
        final SkipLinkBehavior behavior = Sw.Behaviors.skipLink(main);
        final WebMarkupContainer skip = new WebMarkupContainer("skip");

        public SkipPage() {
            main.setMarkupId("results.2026");
            skip.add(behavior);
            add(skip, main);
            add(new SwSkipLink("buttonSkip", "button"));
            WebMarkupContainer control = new WebMarkupContainer("control");
            control.setMarkupId("button");
            add(control, new SwSkipLink("nativeSkip", control));
            main.add(SwButton.onClick("refresh", "Refresh", target -> target.add(main)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><a wicket:id='skip'>Skip</a><a wicket:id='buttonSkip'></a><a wicket:id='nativeSkip'></a>"
                    + "<button wicket:id='control'>Native</button><main wicket:id='main'><button wicket:id='refresh'></button></main></body></html>");
        }
    }

    @Test
    void givenAnInsetSiteHeader_whenItRenders_thenItIsAHeaderWithTheInsetAttribute() {
        // given
        SwSiteHeader header = headerWithAction().setInset(true);

        // when
        tester.startComponentInPage(header, Markup.of(HEADER));

        // then
        TagTester tag = tester.getTagByWicketId("header");
        assertThat(tag.getName()).isEqualTo("header");
        assertThat(tag.getAttribute("class")).contains("sw-site-header");
        assertThat(tag.getAttribute("data-inset")).isEqualTo("true");
    }

    @Test
    void givenASiteHeaderWithTheApplicationsAction_whenItRenders_thenTheActionIsInItsEnd() {
        // given
        SwSiteHeader header = headerWithAction();

        // when
        tester.startComponentInPage(header, Markup.of(HEADER));

        // then
        assertThat(tester.getTagByWicketId("action").getValue()).isEqualTo("Save");
    }

    @Test
    void givenASiteHeaderNoLongerInset_whenItRenders_thenItHasNoInsetAttribute() {
        // given
        SwSiteHeader header = headerWithAction().setInset(true).setInset(false);

        // when
        tester.startComponentInPage(header, Markup.of(HEADER));

        // then
        assertThat(tester.getTagByWicketId("header").getAttribute("data-inset")).isNull();
    }

    @Test
    void givenADefaultSkipLink_whenItRenders_thenItIsANativeLinkToMainWithoutScript() {
        // given
        SwSkipLink skip = new SwSkipLink("skip");

        // when
        tester.startComponentInPage(skip, Markup.of("<a wicket:id='skip'></a>"));

        // then
        assertThat(tester.getTagByWicketId("skip").getAttribute("href")).isEqualTo("#main");
        assertThat(html()).contains("Skip to main content").doesNotContain("shadwick.js");
    }

    @Test
    void givenASkipLinkToAnIdWithOtherCharacters_whenItRenders_thenTheFragmentIsEncoded() {
        // given
        SwSkipLink skip = new SwSkipLink("skip", "résultats:2026");

        // when
        tester.startComponentInPage(skip, Markup.of("<a wicket:id='skip'></a>"));

        // then
        assertThat(tester.getTagByWicketId("skip").getAttribute("href")).isEqualTo("#r%C3%A9sultats%3A2026");
    }

    @Test
    void givenASkipLinkLabelWithMarkup_whenItRenders_thenTheLabelIsEscaped() {
        // given
        SwSkipLink skip = new SwSkipLink("skip", "results").setLabel(Model.of("<b>Results</b>"));

        // when
        tester.startComponentInPage(skip, Markup.of("<a wicket:id='skip'></a>"));

        // then
        assertThat(html()).contains("&lt;b&gt;Results&lt;/b&gt;");
    }

    @Test
    void givenSkipLinksToComponents_whenThePageRenders_thenTheTargetGetsItsIdAndOnlyANonNativeTargetBecomesFocusable() {
        // given
        Class<SkipPage> page = SkipPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("skip").getAttribute("href")).isEqualTo("#results.2026");
        assertThat(tester.getTagByWicketId("main").getAttribute("tabindex")).isEqualTo("-1");
        assertThat(tester.getTagByWicketId("control").getAttribute("tabindex")).isNull();
    }

    @Test
    void givenASkipLinksTarget_whenAnAjaxUpdateReplacesIt_thenItStaysFocusable() {
        // given
        tester.startPage(SkipPage.class);

        // when
        tester.clickLink("main:refresh");

        // then
        assertThat(html()).contains("<component id=\"results.2026\"");
        assertThat(tester.getTagByWicketId("main").getAttribute("tabindex")).isEqualTo("-1");
    }

    @Test
    void givenATargetWithItsOwnTabindex_whenThePageRenders_thenItsTabindexStays() {
        // given
        SkipPage page = new SkipPage();
        page.main.add(AttributeModifier.replace("tabindex", "0"));

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("main").getAttribute("tabindex")).isEqualTo("0");
    }

    @Test
    void givenTheSkipLinkBehaviorRemoved_whenThePageRendersAgain_thenTheLinkHasNoTargetAndTheTargetKeepsItsOwnTabindex() {
        // given
        SkipPage page = new SkipPage();
        page.main.add(AttributeModifier.replace("tabindex", "0"));
        tester.startPage(page);
        page.skip.remove(page.behavior);

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("main").getAttribute("tabindex")).isEqualTo("0");
        assertThat(tester.getTagByWicketId("skip").getAttribute("href")).isNull();
    }

    @Test
    void givenTheApplicationsBreadcrumbNavigationLabelledByAHeading_whenItRenders_thenItKeepsThatName() {
        // given
        WebMarkupContainer nav = new WebMarkupContainer("nav");
        nav.add(Sw.Behaviors.breadcrumb());

        // when
        tester.startComponentInPage(nav, Markup.of("<nav wicket:id='nav' aria-labelledby='title'></nav>"));

        // then
        assertThat(tester.getTagByWicketId("nav").getAttribute("aria-label")).isNull();
        assertThat(tester.getTagByWicketId("nav").getAttribute("aria-labelledby")).isEqualTo("title");
    }

    @Test
    void whenASkipLinkHasABlankTarget_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwSkipLink("skip", " "));
    }
}

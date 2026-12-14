package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.util.SerializableFunction;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwLinkFilterTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
        tester.getApplication().mountPage("/tickets", TicketsPage.class);
        TicketsPage.nullValid = true;
        TicketsPage.reset = new String[0];
        TicketsPage.counts.set(0);
        TicketsPage.count = null;
        TicketsPage.label = null;
        TicketsPage.defaultValue = null;
    }

    @AfterEach
    void noInlineStylesOrHandlers() {
        assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    /** Tickets filtered by status, the status in the address. Stateless: Wicket creates it again after a redirect. */
    public static class TicketsPage extends WebPage implements IMarkupResourceStreamProvider {
        static boolean nullValid;
        static String[] reset;
        static final AtomicInteger counts = new AtomicInteger();
        static SerializableFunction<String, Number> count;
        static String label;
        static String defaultValue;
        final SwLinkFilter<String> filter;

        public TicketsPage(PageParameters parameters) {
            super(parameters);
            filter = new SwLinkFilter<>("status", Model.ofList(List.of("open", "pending", "closed")), "status")
                    .setChoiceRenderer(new ChoiceRenderer<String>() {
                        @Override
                        public Object getDisplayValue(String status) {
                            return status.substring(0, 1).toUpperCase(Locale.ROOT) + status.substring(1);
                        }

                        @Override
                        public String getIdValue(String status, int index) {
                            return status;
                        }
                    })
                    .setNullValid(nullValid)
                    .setResetParameters(reset)
                    .setCount(count);
            if (label != null) filter.setLabel(label);
            if (defaultValue != null) filter.setDefault(defaultValue);
            add(filter);
            // The page filters by the filter's model
            add(new Label("shown", filter.getModel()));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='status'></div>"
                    + "<span wicket:id='shown'></span></body></html>");
        }
    }

    private List<TagTester> links() {
        return TagTester.createTagsByAttribute(tester.getLastResponseAsString(), "class", "sw-toggle-group-item sw-toggle", false);
    }

    private List<String> texts() {
        return links().stream().map(link -> link.getValue().replaceAll("<[^>]+>", "").trim()).toList();
    }

    private List<String> hrefs() {
        return links().stream().map(link -> link.getAttribute("href")).toList();
    }

    private List<String> current() {
        return links().stream().map(link -> link.getAttribute("aria-current")).toList();
    }

    private TicketsPage open(PageParameters parameters) {
        return tester.startPage(TicketsPage.class, parameters);
    }

    private String shown() {
        return tester.getTagByWicketId("shown").getValue();
    }

    @Test
    void givenAChosenStatus_whenThePageRenders_thenEachChoiceAndAllIsALinkToThePageWithItsValue() {
        // given
        var parameters = new PageParameters().set("status", "pending");

        // when
        open(parameters);

        // then
        assertThat(texts()).containsExactly("All", "Open", "Pending", "Closed");
        assertThat(hrefs()).containsExactly("./tickets", "./tickets?status=open", "./tickets?status=pending", "./tickets?status=closed");
    }

    @Test
    void givenADefaultValue_whenTheAddressNamesNone_thenTheDefaultIsChosenAndThePageFiltersByIt() {
        // given
        TicketsPage.nullValid = false;
        TicketsPage.defaultValue = "pending";

        // when
        open(new PageParameters());

        // then
        assertThat(current()).containsExactly(null, "page", null);
        assertThat(shown()).isEqualTo("pending");
    }

    @Test
    void givenADefaultValue_whenTheAddressNamesAnUnknownValue_thenTheDefaultIsChosen() {
        // given
        TicketsPage.nullValid = false;
        TicketsPage.defaultValue = "pending";

        // when
        open(new PageParameters().set("status", "archived"));

        // then
        assertThat(current()).containsExactly(null, "page", null);
    }

    @Test
    void givenADefaultValue_whenThePageRenders_thenItsLinkLeavesTheParameterOut() {
        // given
        TicketsPage.nullValid = false;
        TicketsPage.defaultValue = "pending";

        // when
        open(new PageParameters().set("status", "closed"));

        // then
        assertThat(hrefs()).containsExactly("./tickets?status=open", "./tickets", "./tickets?status=closed");
    }

    @Test
    void givenADefaultValueAndAll_whenThePageRenders_thenAllLinksWithAnEmptyValue() {
        // given
        TicketsPage.defaultValue = "open";

        // when
        open(new PageParameters());

        // then
        assertThat(hrefs()).containsExactly("./tickets?status", "./tickets", "./tickets?status=pending", "./tickets?status=closed");
        assertThat(current()).containsExactly(null, "page", null, null);
    }

    @Test
    void givenADefaultValueAndAll_whenTheAddressHasAnEmptyValue_thenAllIsChosenAndThePageShowsEverything() {
        // given
        TicketsPage.defaultValue = "open";

        // when
        open(new PageParameters().set("status", ""));

        // then
        assertThat(current()).containsExactly("page", null, null, null);
        assertThat(shown()).isEmpty();
    }

    @Test
    void givenADefaultValueThatIsNotAChoice_whenThePageRenders_thenItIsRefused() {
        // given
        TicketsPage.defaultValue = "archived";

        // when / then
        assertThatThrownBy(() -> open(new PageParameters()))
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("The default value 'archived' of filter 'status' isn't one of its values");
    }

    @Test
    void givenAChosenStatus_whenThePageRenders_thenItsLinkIsCurrentAndThePageFiltersByIt() {
        // given
        var parameters = new PageParameters().set("status", "pending");

        // when
        open(parameters);

        // then
        assertThat(current()).containsExactly(null, null, "page", null);
        assertThat(shown()).isEqualTo("pending");
    }

    @Test
    void whenThePageRenders_thenTheLinksAreSmallOutlinedTogglesInANamedNavigationWithoutFormOrScript() {
        // when
        open(new PageParameters().set("status", "pending"));

        // then
        assertThat(links()).allSatisfy(link -> {
            assertThat(link.getName()).isEqualTo("a");
            assertThat(link.getAttribute("data-variant")).isEqualTo("outline");
            assertThat(link.getAttribute("data-size")).isEqualTo("sm");
        });
        TagTester navigation = tester.getTagByWicketId("navigation");
        assertThat(navigation.getName()).isEqualTo("nav");
        assertThat(navigation.getAttribute("class")).isEqualTo("sw-filter");
        assertThat(navigation.getAttribute("aria-label")).isEqualTo("status");
        assertThat(tester.getTagByWicketId("group").getAttribute("class")).isEqualTo("sw-toggle-group");
        assertThat(tester.getTagByWicketId("group").getAttribute("data-spacing")).isEqualTo("1");
        assertThat(tester.getLastResponseAsString()).doesNotContain("<form", "<input", "Wicket.Ajax");
    }

    @Test
    void givenNoStatus_whenThePageRenders_thenAllIsCurrentAndNothingIsFiltered() {
        // given
        var parameters = new PageParameters();

        // when
        open(parameters);

        // then
        assertThat(current()).containsExactly("page", null, null, null);
        assertThat(shown()).isEmpty();
    }

    @Test
    void givenNoStatus_whenAChoicesLinkIsFollowed_thenThePageFiltersByItAndMarksItCurrent() {
        // given
        open(new PageParameters());

        // when
        tester.clickLink("status:navigation:group:chip:3:link");

        // then
        tester.assertRenderedPage(TicketsPage.class);
        assertThat(shown()).isEqualTo("closed");
        assertThat(current()).containsExactly(null, null, null, "page");
    }

    @Test
    void givenAFilterWithoutAllAndNoStatus_whenThePageRenders_thenTheFirstChoiceIsCurrentAndFiltered() {
        // given
        TicketsPage.nullValid = false;

        // when
        open(new PageParameters());

        // then
        assertThat(texts()).containsExactly("Open", "Pending", "Closed");
        assertThat(current()).containsExactly("page", null, null);
        assertThat(shown()).isEqualTo("open");
    }

    @Test
    void givenAFilterWithoutAllAndAnUnknownStatus_whenThePageRenders_thenTheFirstChoiceIsFiltered() {
        // given
        TicketsPage.nullValid = false;

        // when
        open(new PageParameters().set("status", "no-such-status"));

        // then
        assertThat(shown()).isEqualTo("open");
    }

    @Test
    void givenAFilterWithAllAndAnUnknownStatus_whenThePageRenders_thenAllIsCurrent() {
        // given
        var parameters = new PageParameters().set("status", "no-such-status");

        // when
        open(parameters);

        // then
        assertThat(current()).containsExactly("page", null, null, null);
        assertThat(shown()).isEmpty();
    }

    @Test
    void givenOtherParametersAndAResetPageNamedTwice_whenThePageRenders_thenTheLinksKeepTheOthersAndDropThePage() {
        // given
        TicketsPage.reset = new String[] {"page", "page"};

        // when
        open(new PageParameters().set("sort", "newest").set("page", "3").set("status", "open"));

        // then
        assertThat(hrefs()).containsExactly("./tickets?sort=newest", "./tickets?sort=newest&status=open",
                "./tickets?sort=newest&status=pending", "./tickets?sort=newest&status=closed");
    }

    @Test
    void givenCounts_whenThePageRenders_thenEachLinkShowsItsCountAsPartOfItsName() {
        // given
        TicketsPage.count = status -> status == null ? Integer.valueOf(1203) : Map.of("open", 1200, "pending", 3).get(status);

        // when
        open(new PageParameters());

        // then
        assertThat(texts()).containsExactly("All 1,203", "Open 1,200", "Pending 3", "Closed");
        assertThat(tester.getLastResponseAsString()).contains(">Open <span wicket:id=\"count\" class=\"sw-filter-count\">1,200</span></a>");
    }

    @Test
    void givenNoCountForAChoice_whenThePageRenders_thenItsLinkHasNoCountElement() {
        // given
        TicketsPage.count = status -> "closed".equals(status) ? null : 1;

        // when
        open(new PageParameters());

        // then
        assertThat(tester.getLastResponseAsString()).containsPattern(">Closed\\s*</a>");
    }

    @Test
    void givenCounts_whenThePageRenders_thenEachChipsCountIsAskedOnce() {
        // given
        TicketsPage.count = status -> {
            TicketsPage.counts.incrementAndGet();
            return 1;
        };

        // when
        open(new PageParameters());

        // then
        assertThat(TicketsPage.counts).hasValue(4);
    }

    @Test
    void givenAGermanSessionCountsAndALabel_whenThePageRenders_thenAllAndTheCountsAreGermanAndTheNavigationIsNamed() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        TicketsPage.count = status -> 1203;
        TicketsPage.label = "Status";

        // when
        open(new PageParameters());

        // then
        assertThat(texts()).first().isEqualTo("Alle 1.203");
        assertThat(tester.getTagByWicketId("navigation").getAttribute("aria-label")).isEqualTo("Status");
    }

    @Test
    void givenAChoiceWithMarkupCharacters_whenTheFilterRenders_thenItIsEscaped() {
        // given
        var filter = new SwLinkFilter<>("status", Model.ofList(List.of("<b>")), "status");

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(tester.getLastResponseAsString()).contains("&lt;b&gt;").doesNotContain("<b>");
    }

    @Test
    void givenARenderedFilter_whenItsModelIsSet_thenItIsRefusedPointingToThePageParameter() {
        // given
        TicketsPage page = open(new PageParameters());

        // when / then
        assertThatThrownBy(() -> page.filter.setModelObject("open"))
                .hasRootCauseInstanceOf(UnsupportedOperationException.class)
                .hasRootCauseMessage("Filter 'status' is chosen by its links: link to the page with the page parameter "
                        + "'status' instead");
    }
}

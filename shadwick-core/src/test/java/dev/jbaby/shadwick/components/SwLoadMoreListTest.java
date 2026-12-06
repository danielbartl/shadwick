package dev.jbaby.shadwick.components;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.repeater.data.ListDataProvider;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A batch at a time: Ajax appends only the next one, a plain link renders the page with it, and the count. */
class SwLoadMoreListTest {
    /** The footer with the button and the count is replaced by Wicket's placeholder for a hidden component. */
    private static final String HIDDEN_FOOTER = "hidden=\"\" data-wicket-placeholder=\"\"";

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> items() {
        return TagTester.createTagsByAttribute(html(), "role", "listitem", false);
    }

    private TagTester button() {
        return tester.getTagByWicketId("more");
    }

    /** The id of the batch the button loads next, from the fragment of its address. */
    private String nextBatch() {
        String href = button().getAttribute("href");
        return href.substring(href.indexOf('#') + 1);
    }

    private void loadMoreOverAjax() {
        tester.clickLink("numbers:footer:more", true);
    }

    private void loadMoreWithoutJavaScript() {
        tester.clickLink("numbers:footer:more", false);
    }

    private static Label item(String id, IModel<Integer> number) {
        return new Label(id, () -> "Item " + number.getObject());
    }

    /** A list whose provider counts 45 items but yields 30. */
    private static SwLoadMoreList<Integer> shrinking() {
        return new SwLoadMoreList<>("numbers", new ListDataProvider<>(IntStream.rangeClosed(1, 30).boxed().toList()) {
            @Override
            public long size() {
                return 45;
            }
        }, 20, SwLoadMoreListTest::item);
    }

    /** Counts how often the provider counts its items. */
    static final class Numbers extends ListDataProvider<Integer> {
        int sizeCalls;

        Numbers(int count) {
            super(IntStream.rangeClosed(1, count).boxed().toList());
        }

        @Override
        public long size() {
            sizeCalls++;
            return super.size();
        }
    }

    public static class ListPage extends WebPage implements IMarkupResourceStreamProvider {
        public final Numbers provider;
        public final SwLoadMoreList<Integer> numbers;

        public ListPage() {
            this(45);
        }

        public ListPage(int count) {
            provider = new Numbers(count);
            numbers = new SwLoadMoreList<>("numbers", provider, 20, SwLoadMoreListTest::item);
            add(numbers);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='numbers'></div></body></html>");
        }
    }

    @Test
    void givenFortyFiveItemsInBatchesOfTwenty_whenThePageRenders_thenTheFirstBatchAndTheCountAreShown() {
        // given
        ListPage page = new ListPage();

        // when
        tester.startPage(page);

        // then
        assertThat(items()).hasSize(20);
        assertThat(html()).contains(">Load more<").contains("20 of 45").doesNotContain("Item 21<");
        assertThat(tester.getTagByWicketId("list").getAttribute("role")).isEqualTo("list");
    }

    @Test
    void whenThePageRenders_thenTheCountDescribesTheButtonAndNothingIsAnnounced() {
        // when
        tester.startPage(ListPage.class);

        // then
        assertThat(button().getAttribute("aria-describedby")).isEqualTo(tester.getTagByWicketId("count").getAttribute("id"));
        assertThat(tester.getTagByWicketId("status").getValue()).isEmpty();
    }

    @Test
    void givenTheFirstBatch_whenMoreIsLoadedOverAjax_thenOnlyTheNextBatchIsAppendedFocusedAndAnnounced() {
        // given
        ListPage page = tester.startPage(ListPage.class);
        String list = tester.getTagByWicketId("list").getAttribute("id");
        String batch = nextBatch();

        // when
        loadMoreOverAjax();

        // then
        assertThat(html()).contains("Item 21").contains("Item 40").doesNotContain(">Item 1<").doesNotContain(">Item 20<")
                .contains("Shadwick.loadMoreSlot(\"" + list + "\",\"" + batch + "\")")
                .contains("Shadwick.loadMoreFocus(\"" + batch + "\")")
                .contains("40 of 45").contains("Showing 40 of 45");
        assertThat(page.numbers.getShownCount()).isEqualTo(40);
    }

    @Test
    void givenTwoBatchesShown_whenTheRestIsLoadedOverAjax_thenItIsAnnouncedAndTheButtonIsGone() {
        // given
        tester.startPage(ListPage.class);
        loadMoreOverAjax();

        // when
        loadMoreOverAjax();

        // then
        assertThat(html()).contains("Item 45").contains("Showing 45 of 45").contains(HIDDEN_FOOTER).doesNotContain("wicket:id=\"more\"");
    }

    @Test
    void whenThePageRenders_thenTheButtonLinksToTheNextBatch() {
        // when
        tester.startPage(ListPage.class);

        // then
        assertThat(button().getAttribute("href")).endsWith("#" + tester.getTagByWicketId("numbers").getAttribute("id") + "-batch-1");
    }

    @Test
    void givenTheFirstBatch_whenMoreIsLoadedWithoutJavaScript_thenThePageShowsBothBatchesAndLinksToTheThird() {
        // given
        tester.startPage(ListPage.class);
        String batch = nextBatch();

        // when
        loadMoreWithoutJavaScript();

        // then
        assertThat(items()).hasSize(40);
        assertThat(html()).contains("id=\"" + batch + "\"").contains("40 of 45");
        assertThat(nextBatch()).isEqualTo(batch.replace("-batch-1", "-batch-2"));
    }

    @Test
    void givenAList_whenItIsCreated_thenItsProviderHasntCounted() {
        // given
        ListPage page = new ListPage();

        // when
        int counts = page.provider.sizeCalls;

        // then
        assertThat(counts).isZero();
    }

    @Test
    void givenAList_whenThePageRendersAndMoreIsLoaded_thenTheProviderCountsOncePerRequest() {
        // given
        ListPage page = new ListPage();

        // when
        tester.startPage(page);
        int afterRender = page.provider.sizeCalls;
        loadMoreOverAjax();

        // then
        assertThat(afterRender).isEqualTo(1);
        assertThat(page.provider.sizeCalls).isEqualTo(2);
    }

    @Test
    void givenFewerItemsThanABatch_whenThePageRenders_thenAllAreShownWithoutTheButton() {
        // given
        ListPage page = new ListPage(5);

        // when
        tester.startPage(page);

        // then
        assertThat(items()).hasSize(5);
        assertThat(button()).isNull();
    }

    @Test
    void givenLoadOnScroll_whenThePageRenders_thenTheButtonIsMarkedForIt() {
        // given
        ListPage page = new ListPage();
        page.numbers.setLoadOnScroll(true);

        // when
        tester.startPage(page);

        // then
        assertThat(button().getAttribute("data-sw-load-on-scroll")).isNotNull();
    }

    @Test
    void givenTwoBatchesShownAndTheListReset_whenThePageRendersAgain_thenOnlyTheFirstBatchIsShown() {
        // given
        ListPage page = new ListPage();
        tester.startPage(page);
        loadMoreOverAjax();
        long shownBeforeReset = page.numbers.getShownCount();
        page.numbers.reset();

        // when
        tester.startPage(page);

        // then
        assertThat(shownBeforeReset).isEqualTo(40);
        assertThat(items()).hasSize(20);
        assertThat(page.numbers.getShownCount()).isEqualTo(20);
    }

    @Test
    void givenAProviderYieldingFewerItemsThanItCounted_whenMoreIsLoaded_thenTheListEndsWithTheItemsThereAre() {
        // given
        var page = new ListPage();
        var list = shrinking();
        page.replace(list);
        tester.startPage(page);

        // when
        loadMoreOverAjax();

        // then
        assertThat(html()).contains(HIDDEN_FOOTER).doesNotContain("wicket:id=\"more\"");
        assertThat(list.getShownCount()).isEqualTo(30);
    }

    @Test
    void whenTheBatchSizeIsZero_thenTheListIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwLoadMoreList<>("x", new ListDataProvider<>(List.of(1)), 0, Label::new));
    }

    @Test
    void givenAnItemFactoryReturningAnotherId_whenThePageRenders_thenItFails() {
        // given
        var page = new ListPage();
        page.replace(new SwLoadMoreList<>("numbers", new ListDataProvider<>(List.of(1)), 5, (id, n) -> new Label("other")));

        // when / then
        assertThatThrownBy(() -> tester.startPage(page)).hasStackTraceContaining("An item must use the id its factory is given");
    }

    @Test
    void givenAGermanSessionAndALabel_whenThePageRenders_thenTheTextsAreGermanAndTheListIsNamed() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        ListPage page = new ListPage();
        page.numbers.setLabel("Zahlen");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("Mehr laden").contains("20 von 45");
        assertThat(tester.getTagByWicketId("list").getAttribute("aria-label")).isEqualTo("Zahlen");
    }

    @Test
    void givenARenderedPage_whenItIsSerialized_thenItSerializes() throws Exception {
        // given
        tester.startPage(ListPage.class);
        var bytes = new ByteArrayOutputStream();

        // when
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(tester.getLastRenderedPage());
        }

        // then
        assertThat(bytes.size()).isPositive();
    }
}

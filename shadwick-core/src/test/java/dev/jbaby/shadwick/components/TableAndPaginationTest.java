package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.TableBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.markup.html.navigation.paging.IPageableItems;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TableAndPaginationTest {
    private static final String CAPTIONED_TABLE = "<table wicket:id='table'><caption>Invoice report</caption><thead><tr><th scope='col'>Name</th></tr></thead>"
            + "<tbody><tr><td>Ada</td></tr></tbody></table>";

    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
            }
        });
    }

    @AfterEach
    void after() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String attribute, String value) {
        return TagTester.createTagsByAttribute(html(), attribute, value, false);
    }

    private String idOf(String wicketId) {
        return tester.getTagByWicketId(wicketId).getAttribute("id");
    }

    private boolean replaced(String id) {
        return html().contains("<component id=\"" + id + "\"");
    }

    /** 270 items, ten a page, on the first page. */
    static class Pages implements IPageableItems {
        long current;
        long count = 270;
        long size = 10;

        @Override
        public long getCurrentPage() {
            return current;
        }

        @Override
        public void setCurrentPage(long page) {
            current = page;
        }

        @Override
        public long getPageCount() {
            return count == 0 ? 0 : 1 + (count - 1) / size;
        }

        @Override
        public long getItemCount() {
            return count;
        }

        @Override
        public long getItemsPerPage() {
            return size;
        }

        @Override
        public void setItemsPerPage(long size) {
            this.size = size;
        }
    }

    private static Pages onPage(long current) {
        Pages pages = new Pages();
        pages.current = current;
        return pages;
    }

    private static Pages empty() {
        Pages pages = new Pages();
        pages.count = 0;
        return pages;
    }

    /** 12,345 items on page 101. */
    private static Pages manyItems() {
        Pages pages = onPage(100);
        pages.count = 12345;
        return pages;
    }

    private static SwPagingNavigator peoplePager(Pages pages) {
        return new SwPagingNavigator("pager", pages).setLabel("People pages").setPageUrl(page -> "/people?q=ada&page=" + page);
    }

    /** Pages 1 and 2 as the application's own links, page 1 the current one. */
    private static SwPagination<Integer> ownLinks() {
        return SwPagination.of("pages", Model.ofList(List.of(1, 2)), (item, number) -> {
            var link = new ExternalLink("link", "/people?page=" + (number - 1));
            link.add(new Label("label", number));
            link.add(Sw.Behaviors.paginationLink().setCurrent(number == 1));
            item.add(link);
        });
    }

    /** The index of the "next page" item on the first of these pages: after the page window and "previous". */
    private static int nextItem(Pages pages) {
        return PageWindow.pages(0, pages.getPageCount(), 1).size() + 1;
    }

    private static IModel<String> countingDetaches(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                return "People pages";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static PageParameters filtered() {
        return new PageParameters().set(0, "team").add("q", "Ada lé").add("tag", "green").add("tag", "blue")
                .set("page", 4).set("sort", "name,desc").set("size", 10);
    }

    /** Bad page, size and sort values, and a page of the "members" table. */
    private static PageParameters badValuesAndAMembersPage() {
        return new PageParameters().set("page", "-2").set("size", Long.MAX_VALUE).set("sort", "name,sideways").set("members_page", 3);
    }

    static Stream<Arguments> pageWindows() {
        return Stream.of(
                Arguments.of(Named.of("in the middle", 4L), 27L, 1, List.of(0L, -1L, 3L, 4L, 5L, -1L, 26L)),
                Arguments.of(Named.of("one missing page shown instead of a gap", 2L), 27L, 1, List.of(0L, 1L, 2L, 3L, -1L, 26L)),
                Arguments.of(Named.of("few pages, all shown", 3L), 7L, 1, List.of(0L, 1L, 2L, 3L, 4L, 5L, 6L)),
                Arguments.of(Named.of("no pages", 0L), 0L, 1, List.of(0L)),
                Arguments.of(Named.of("no siblings", 9L), 27L, 0, List.of(0L, -1L, 9L, -1L, 26L)),
                Arguments.of(Named.of("the last of very many", Long.MAX_VALUE), Long.MAX_VALUE, 2,
                        List.of(0L, -1L, Long.MAX_VALUE - 3, Long.MAX_VALUE - 2, Long.MAX_VALUE - 1)));
    }

    @Test
    void givenASmallTableWithAStickyFirstColumn_whenItRenders_thenItKeepsItsNativeMarkupAndHasBothOptions() {
        // given
        var table = new SwTable("table").setSize(TableBehavior.Size.SMALL).setStickyFirstColumn(true);

        // when
        tester.startComponentInPage(table, Markup.of(CAPTIONED_TABLE));

        // then
        assertThat(html()).contains("sw-table", "data-size=\"sm\"", "data-sticky=\"first-column\"", "scope='col'", "Invoice report", "Ada");
    }

    @Test
    void givenTheOptionsSetBackToTheDefaults_whenTheTableRenders_thenItHasNeither() {
        // given
        var table = new SwTable("table").setSize(TableBehavior.Size.SMALL).setStickyFirstColumn(true);
        table.setSize(TableBehavior.Size.DEFAULT).setStickyFirstColumn(false);

        // when
        tester.startComponentInPage(table, Markup.of("<table wicket:id='table'><tbody><tr><td>Ada</td></tr></tbody></table>"));

        // then
        assertThat(html()).doesNotContain("data-size=", "data-sticky=");
    }

    @Test
    void givenATableOnADiv_whenItRenders_thenItFailsAskingForATable() {
        // given
        var table = new SwTable("table");

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(table, Markup.of("<div wicket:id='table'></div>")))
                .hasStackTraceContaining("requires <table>");
    }

    @ParameterizedTest
    @MethodSource("pageWindows")
    void whenThePageWindowAroundAPageIsMade_thenItShowsTheFirstTheLastTheSiblingsAndGapsAsMinusOne(
            long current, long count, int siblings, List<Long> expected) {
        // when
        List<Long> pages = PageWindow.pages(current, count, siblings);

        // then
        assertThat(pages).containsExactlyElementsOf(expected);
    }

    @Test
    void whenThePageWindowHasNegativeOrTooManySiblings_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> PageWindow.pages(0, 10, -1));
        assertThatIllegalArgumentException().isThrownBy(() -> PageWindow.pages(0, 10, 11));
    }

    @Test
    void givenTheApplicationsOwnPageLinks_whenThePaginationRenders_thenItIsANamedPaginationWithTheCurrentPage() {
        // given
        SwPagination<Integer> pages = ownLinks();

        // when
        tester.startComponentInPage(pages, Markup.of("<nav wicket:id='pages'><ul wicket:id='menu'><li wicket:id='items'>"
                + "<a wicket:id='link'><span wicket:id='label'></span></a></li></ul></nav>"));

        // then
        assertThat(html()).contains("sw-pagination", "sw-pagination-content", "aria-label=\"Pagination\"", "aria-current=\"page\"",
                "data-variant=\"outline\"");
    }

    @Test
    void givenTheFifthOfManyPages_whenTheNavigatorRenders_thenItIsANamedNavWithTheCurrentPageAndLinksToOtherPages() {
        // given
        var pager = peoplePager(onPage(4));

        // when
        tester.startComponentInPage(pager);

        // then
        assertThat(html()).contains("<nav", "aria-label=\"People pages\"", "aria-label=\"Go to next page\"", "aria-current=\"page\"",
                "href=\"/people?q=ada&amp;page=5\"");
    }

    @Test
    void givenTheFifthOfManyPages_whenTheNavigatorRenders_thenGapsOnBothSidesAreNamedEllipses() {
        // given
        var pager = peoplePager(onPage(4));

        // when
        tester.startComponentInPage(pager);

        // then
        assertThat(html()).contains("More pages");
        assertThat(tags("class", "sw-pagination-ellipsis")).hasSize(2);
    }

    @Test
    void givenTheFirstPage_whenTheNavigatorRenders_thenPreviousIsADisabledLinkOutOfTheTabOrder() {
        // given
        var pager = peoplePager(onPage(0));

        // when
        tester.startComponentInPage(pager);

        // then
        var previous = TagTester.createTagByAttribute(html(), "aria-label", "Go to previous page");
        assertThat(previous.getAttribute("href")).isNull();
        assertThat(previous.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(previous.getAttribute("role")).isEqualTo("link");
        assertThat(previous.getAttribute("tabindex")).isEqualTo("-1");
    }

    @Test
    void givenNoItems_whenTheNavigatorRenders_thenPreviousAndNextAreDisabledAndTheOnlyPageIsCurrent() {
        // given
        var pager = peoplePager(empty());

        // when
        tester.startComponentInPage(pager);

        // then
        assertThat(tags("aria-disabled", "true")).hasSize(2);
        assertThat(tags("aria-current", "page")).hasSize(1);
    }

    @Test
    void givenTheFirstPage_whenNextIsClickedOverAjax_thenThePageChangesAndTheNavigatorIsReplaced() {
        // given
        var pages = new Pages();
        tester.startComponentInPage(new SwPagingNavigator("pager", pages));
        String pager = idOf("pager");

        // when
        tester.executeAjaxEvent("pager:navigation:menu:items:" + nextItem(pages) + ":link", "click");

        // then
        assertThat(pages.current).isEqualTo(1);
        assertThat(replaced(pager)).isTrue();
        assertThat(html()).contains("Go to next page", "aria-current=\"page\"");
    }

    @Test
    void givenTheFirstPage_whenNextIsFollowedWithoutJavaScript_thenThePageChanges() {
        // given
        var pages = new Pages();
        tester.startComponentInPage(new SwPagingNavigator("pager", pages));

        // when
        tester.clickLink("pager:navigation:menu:items:" + nextItem(pages) + ":link", false);

        // then
        assertThat(pages.current).isEqualTo(1);
    }

    @Test
    void givenAnAmericanSession_whenTheSummaryRenders_thenItShowsTheRangeInUsNumbersWithoutAnnouncingIt() {
        // given
        tester.getSession().setLocale(Locale.US);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()));

        // then
        assertThat(html()).contains("1,001–1,010 of 12,345").doesNotContain("aria-live", "role=\"status\"");
    }

    @Test
    void givenAGermanSession_whenTheSummaryRenders_thenItShowsTheRangeInGermanNumbers() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()));

        // then
        assertThat(html()).contains("1.001–1.010 von 12.345");
    }

    @Test
    void givenAJapaneseSession_whenTheSummaryRenders_thenItShowsTheRangeInJapanese() {
        // given
        tester.getSession().setLocale(Locale.JAPAN);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()));

        // then
        assertThat(html()).contains("12,345 件中 1,001～1,010 件");
    }

    @Test
    void givenAJapaneseSessionAndThePageFormat_whenTheSummaryRenders_thenItShowsThePageInJapanese() {
        // given
        tester.getSession().setLocale(Locale.JAPAN);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()).setFormat(SwPaginationSummary.Format.PAGE));

        // then
        assertThat(html()).contains("1,235 ページ中 101 ページ");
    }

    @Test
    void givenAGermanSessionAndNoItems_whenTheRangeSummaryRenders_thenItShowsZeroOfZero() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", empty()).setFormat(SwPaginationSummary.Format.RANGE));

        // then
        assertThat(html()).contains("0 von 0");
    }

    @Test
    void givenAGermanSessionAndNoItems_whenThePageSummaryRenders_thenItShowsPageOneOfOne() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", empty()).setFormat(SwPaginationSummary.Format.PAGE));

        // then
        assertThat(html()).contains("Seite 1 von 1");
    }

    @Test
    void givenACroatianSession_whenTheSummaryRenders_thenItShowsTheRangeInCroatianNumbers() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr-HR"));

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()));

        // then
        assertThat(html()).contains("1.001–1.010 od 12.345");
    }

    @Test
    void givenACroatianSessionAndThePageFormat_whenTheSummaryRenders_thenItShowsThePageWithItsArgumentsInOrder() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr-HR"));

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", manyItems()).setFormat(SwPaginationSummary.Format.PAGE));

        // then
        assertThat(html()).contains("Stranica 101 od 1.235");
    }

    @Test
    void givenACroatianSessionAndNoItems_whenTheRangeSummaryRenders_thenItShowsZeroOfZero() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr-HR"));

        // when
        tester.startComponentInPage(new SwPaginationSummary("summary", empty()).setFormat(SwPaginationSummary.Format.RANGE));

        // then
        assertThat(html()).contains("0 od 0");
    }

    @Test
    void givenSevenRowsAPageAndTheChoicesTenAndTwenty_whenThePageSizeRenders_thenItIsAMenuOfThreeRadioLinksWithSevenChecked() {
        // given
        var pages = new Pages();
        pages.size = 7;
        var sizes = new SwPaginationSize("size", pages).setSizes(10, 20).setSizeUrl(size -> "/people?q=ada&size=" + size);

        // when
        tester.startComponentInPage(sizes);

        // then
        assertThat(html()).contains("aria-label=\"Rows per page 7\"", "role=\"menu\"", "role=\"menuitemradio\"", "aria-checked=\"true\"",
                "href=\"/people?q=ada&amp;size=20\"");
        assertThat(tags("role", "menuitemradio")).hasSize(3);
    }

    @Test
    void givenAPageSize_whenNoOrNonPositiveChoicesAreSet_thenTheyAreRefused() {
        // given
        var sizes = new SwPaginationSize("size", new Pages());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> sizes.setSizes(0, 10));
        assertThatIllegalArgumentException().isThrownBy(() -> sizes.setSizes());
    }

    @Test
    void givenTheFifthPage_whenAnotherPageSizeIsChosenOverAjax_thenTheSizeChangesTheFirstPageIsShownAndTheMenuReplaced() {
        // given
        var pages = onPage(4);
        tester.startComponentInPage(new SwPaginationSize("size", pages).setSizes(10, 20));
        String size = idOf("size");

        // when
        tester.executeAjaxEvent("size:menu:sizes:1:link", "click");

        // then
        assertThat(pages.size).isEqualTo(20);
        assertThat(pages.current).isZero();
        assertThat(replaced(size)).isTrue();
    }

    @Test
    void givenPageSortAndSizeParameters_whenAQueryReadsThem_thenItHasThePageAndTheSort() {
        // given
        var parameters = filtered();

        // when
        var query = new TableQuery(parameters);

        // then
        assertThat(query.getPage()).isEqualTo(4);
        assertThat(query.getSortProperty()).isEqualTo("name");
        assertThat(query.isAscending()).isFalse();
    }

    @Test
    void givenAQuery_whenAnotherPageIsAskedFor_thenItsParametersHaveThatPage() {
        // given
        var query = new TableQuery(filtered());

        // when
        var parameters = query.page(2);

        // then
        assertThat(parameters.get("page").toLong()).isEqualTo(2);
    }

    @Test
    void givenAFilteredQuery_whenAnotherSortIsAskedFor_thenThePageGoesAndTheFiltersAndPathStay() {
        // given
        var query = new TableQuery(filtered());

        // when
        var sorted = query.sort("email", true);

        // then
        assertThat(sorted.get("page").isNull()).isTrue();
        assertThat(sorted.get("sort").toString()).isEqualTo("email,asc");
        assertThat(sorted.getValues("tag")).hasSize(2);
        assertThat(sorted.get(0).toString()).isEqualTo("team");
        assertThat(sorted.get("q").toString()).isEqualTo("Ada lé");
    }

    @Test
    void givenAQuery_whenAnotherSizeIsAskedFor_thenThePageGoesAndTheSizeChanges() {
        // given
        var query = new TableQuery(filtered());

        // when
        var resized = query.size(20);

        // then
        assertThat(resized.get("page").isNull()).isTrue();
        assertThat(resized.get("size").toLong()).isEqualTo(20);
    }

    @Test
    void givenAQuery_whenOtherPagesSortsAndSizesAreAskedFor_thenTheOriginalParametersAreUnchanged() {
        // given
        var original = filtered();
        var query = new TableQuery(original);

        // when
        query.page(2);
        query.sort("email", true);
        query.size(20);

        // then
        assertThat(original.get("page").toLong()).isEqualTo(4);
        assertThat(original.get("sort").toString()).isEqualTo("name,desc");
    }

    @Test
    void givenAQuery_whenTheParametersItReturnsAreChanged_thenTheQueryIsUnchanged() {
        // given
        var query = new TableQuery(filtered());

        // when
        query.getParameters().set("q", "changed");

        // then
        assertThat(query.getParameters().get("q").toString()).isEqualTo("Ada lé");
    }

    @Test
    void givenAQueryForTheMembersTable_whenItReadsAndChangesItsPage_thenItUsesOnlyItsOwnParameter() {
        // given
        var parameters = badValuesAndAMembersPage();

        // when
        var query = new TableQuery(parameters).qualified("members");

        // then
        assertThat(query.getPage()).isEqualTo(3);
        assertThat(query.page(1).get("page").toString()).isEqualTo("-2");
    }

    @Test
    void givenBadPageSizeAndSortValues_whenAQueryReadsThem_thenThePageIsZeroTheSizeClampedAndThereIsNoSort() {
        // given
        var parameters = badValuesAndAMembersPage();

        // when
        var query = new TableQuery(parameters);

        // then
        assertThat(query.getPage()).isZero();
        assertThat(query.getSize(10, 100)).isEqualTo(100);
        assertThat(query.getSortProperty()).isNull();
    }

    @Test
    void givenAnOverlongPageNumber_whenAQueryReadsIt_thenThePageIsZero() {
        // given
        var parameters = new PageParameters().set("page", "999999999999999999999").set("size", "wrong");

        // when
        var query = new TableQuery(parameters);

        // then
        assertThat(query.getPage()).isZero();
    }

    @Test
    void givenASizeThatIsNoNumber_whenAQueryReadsIt_thenItIsTheDefaultSize() {
        // given
        var parameters = new PageParameters().set("size", "wrong");

        // when
        var query = new TableQuery(parameters);

        // then
        assertThat(query.getSize(10, 100)).isEqualTo(10);
    }

    @Test
    void givenAQuery_whenANegativePageOrAZeroSizeIsAskedFor_thenItIsRefused() {
        // given
        var query = new TableQuery(new PageParameters());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> query.page(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> query.size(0));
    }

    @Test
    void whenAQueryUsesOneParameterNameTwice_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new TableQuery(new PageParameters(), "page", "page", "sort"));
    }

    @Test
    void givenAQueryWithRepeatedAndMarkupValues_whenItsSearchFieldsRender_thenTheyKeepEveryOtherValueEscapedAndLeaveOutTheSearchAndOwnPage() {
        // given
        var query = new TableQuery(new PageParameters().add("q", "old").add("tag", "<green>").add("tag", "\"blue\"").set("page", 5).set("other_page", 2));

        // when
        tester.startComponentInPage(new SwQueryParameters("params", query.forSearch("q")));

        // then
        assertThat(html()).contains("name=\"tag\"", "value=\"&lt;green&gt;\"", "value=\"&quot;blue&quot;\"", "name=\"other_page\"")
                .doesNotContain("name=\"q\"", "name=\"page\"", "<green>", "style=");
        assertThat(Pattern.compile("name=\"tag\"").matcher(html()).results().count()).isEqualTo(2);
    }

    @Test
    void givenALabelModel_whenTheNavigatorRenders_thenTheModelIsDetached() {
        // given
        var detaches = new AtomicInteger();

        // when
        tester.startComponentInPage(new SwPagingNavigator("pager", new Pages()).setLabel(countingDetaches(detaches)));

        // then
        assertThat(detaches.get()).isPositive();
    }
}

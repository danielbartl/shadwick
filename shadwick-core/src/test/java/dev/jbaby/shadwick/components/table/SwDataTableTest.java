package dev.jbaby.shadwick.components.table;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.BadgeBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuItemBehavior;
import dev.jbaby.shadwick.components.SwDataTable;
import dev.jbaby.shadwick.components.SwDropdown;
import dev.jbaby.shadwick.components.TableQuery;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.AjaxFallbackLink;
import org.apache.wicket.ajax.markup.html.form.AjaxCheckBox;
import org.apache.wicket.extensions.markup.html.repeater.data.table.IColumn;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.extensions.markup.html.repeater.util.SortableDataProvider;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.util.SetModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class SwDataTableTest {
    private WicketTester tester;
    private TablePage page;

    public record Person(long id, String name, boolean paid, BigDecimal total, LocalDate due, boolean locked) implements Serializable {
        Person renamed(String name) {
            return new Person(id, name, paid, total, due, locked);
        }

        Person markPaid() {
            return new Person(id, name, true, total, due, locked);
        }
    }

    /**
     * Four people, two per page: a paid &lt;Ada&gt;, Ben, a locked Cyd and Dora, with a selection, badge, number, date, boolean and
     * actions column (Pay and Delete only while unpaid), an Export bulk action that records names, and the provider's query count.
     */
    public static class TablePage extends WebPage implements IMarkupResourceStreamProvider {
        final List<Person> rows = new ArrayList<>(List.of(
                new Person(1, "<Ada>", true, new BigDecimal("1234.50"), LocalDate.of(2026, 10, 9), false),
                new Person(2, "Ben", false, new BigDecimal("99"), null, false),
                new Person(3, "Cyd", false, null, null, true), new Person(4, "Dora", false, null, null, false)));
        final IModel<Set<Long>> selected = new SetModel<>(new HashSet<>());
        final List<String> events = new ArrayList<>();
        int queries;
        final Provider provider = new Provider();
        final SwDataTable<Person, String> table;

        public TablePage() {
            this(new PageParameters());
        }

        public TablePage(PageParameters parameters) {
            super(parameters);
            List<IColumn<Person, String>> columns = new ArrayList<>();
            columns.add(new SwSelectionColumn<Person, String>(selected, Person::id, keys -> rows.stream().filter(p -> keys.contains(p.id())).toList())
                    .setRowLabel(Person::name).setSelectableWhen(p -> !p.locked()));
            columns.add(new LambdaColumn<>(Model.of("Name"), "name", Person::name));
            columns.add(new SwBadgeColumn<>(Model.of("Status"), "status", p -> p.paid() ? "Paid" : "Open",
                    p -> p.paid() ? BadgeBehavior.Variant.SECONDARY : BadgeBehavior.Variant.OUTLINE));
            columns.add(new SwNumberColumn<Person, String>(Model.of("Total"), "total", Person::total).setCurrency(Currency.getInstance("USD")));
            columns.add(new SwDateColumn<>(Model.of("Due"), "due", Person::due));
            columns.add(new SwBooleanColumn<>(Model.of("Paid"), Person::paid));
            var actions = new SwActionsColumn<Person, String>().setRowLabel(Person::name);
            actions.addAction("Edit", (target, person) -> events.add("edit " + person.name()));
            actions.addAction("Pay", (target, person) -> events.add("pay " + person.name())).setVisibleWhen(p -> !p.paid());
            actions.addAction("Delete", (target, person) -> events.add("delete " + person.name())).setVisibleWhen(p -> !p.paid())
                    .setVariant(DropdownMenuItemBehavior.Variant.DESTRUCTIVE);
            columns.add(actions);
            table = new SwDataTable<>("table", columns, provider, 2).setLabel("People");
            table.addBulkAction("Export", (target, people) -> {
                people.forEach(p -> events.add(p.name()));
                table.clearSelection(target);
            });
            if (parameters.get("bookmark").toBoolean(false)) {
                table.setQuery(new TableQuery(parameters));
            }
            add(table);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><head><title>People</title></head><body><div wicket:id='table'></div></body></html>");
        }

        private class Provider extends SortableDataProvider<Person, String> {
            @Override
            public Iterator<? extends Person> iterator(long first, long count) {
                queries++;
                var values = new ArrayList<>(rows);
                if (getSort() != null) {
                    var comparator = Comparator.comparing(Person::name);
                    if (!getSort().isAscending()) {
                        comparator = comparator.reversed();
                    }
                    values.sort(comparator.thenComparingLong(Person::id));
                }
                return values.stream().skip(first).limit(count).iterator();
            }

            @Override
            public long size() {
                return rows.size();
            }

            @Override
            public IModel<Person> model(Person person) {
                return LoadableDetachableModel.of(() -> rows.stream().filter(p -> p.id() == person.id()).findFirst().orElse(null));
            }
        }
    }

    @BeforeEach
    void before() {
        tester = new WicketTester();
        Shadwick.install(tester.getApplication());
        tester.getSession().setLocale(Locale.US);
        page = new TablePage(new PageParameters());
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=\"");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render() {
        tester.startPage(page);
    }

    private void render(PageParameters parameters) {
        page = new TablePage(parameters);
        tester.startPage(page);
    }

    private static PageParameters bookmarked() {
        return new PageParameters().set("bookmark", "true");
    }

    private List<TagTester> tags(String name, String value) {
        return TagTester.createTagsByAttribute(html(), name, value, false);
    }

    private String summary() {
        return TagTester.createTagByAttribute(html(), "class", "sw-pagination-summary").getValue();
    }

    private String currentPage() {
        return TagTester.createTagByAttribute(html(), "aria-current", "page").getAttribute("aria-label");
    }

    private String tableId() {
        return Objects.requireNonNull(TagTester.createTagByAttribute(html(), "class", "sw-data-table").getAttribute("id"));
    }

    private <C extends Component> List<C> find(Class<C> type) {
        var result = new ArrayList<C>();
        page.visitChildren(type, (c, visit) -> result.add(type.cast(c)));
        return result;
    }

    private Component sortLink() {
        return find(AjaxFallbackLink.class).stream().filter(c -> c.getMarkupId().endsWith("-sort-1")).findFirst().orElseThrow();
    }

    private void sort() {
        tester.executeAjaxEvent(sortLink(), "click");
    }

    private void next() {
        tester.executeAjaxEvent("table:navigator:navigation:menu:items:3:link", "click");
    }

    private void check(Component component, boolean checked) {
        var box = (FormComponent<?>) component;
        if (checked) {
            tester.getRequest().getPostParameters().setParameterValue(box.getInputName(), "on");
        }
        tester.executeBehavior(box.getBehaviors(AjaxFormComponentUpdatingBehavior.class).get(0));
    }

    private void selectRow(int index) {
        Component box = find(AjaxCheckBox.class).stream().filter(c -> c.getPageRelativePath().contains(":body:rows:")).toList().get(index);
        check(box, true);
    }

    private void selectAll() {
        check(find(AjaxCheckBox.class).stream().filter(c -> c.getPageRelativePath().contains(":headers:")).findFirst().orElseThrow(), true);
    }

    private void export() {
        tester.executeAjaxEvent("table:bulkActions:actions:0:action", "click");
    }

    /** Selects &lt;Ada&gt; on the first page and Dora on the second. */
    private void selectAdaAndDora() {
        render();
        selectRow(0);
        next();
        selectRow(1);
    }

    @Test
    void givenFourPeople_whenTheTableRenders_thenItIsANativeTableWithColumnHeadersAndEscapedFormattedCells() {
        // given
        TablePage people = page;

        // when
        tester.startPage(people);

        // then
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-table").getName()).isEqualTo("table");
        assertThat(html()).contains("scope=\"col\"", "&lt;Ada&gt;", "$1,234.50", "Oct 9, 2026");
    }

    @Test
    void givenRowLabels_whenTheTableRenders_thenEachRowsControlsAreNamedAfterItsPerson() {
        // given
        TablePage people = page;

        // when
        tester.startPage(people);

        // then
        assertThat(html()).contains("aria-label=\"Select &lt;Ada&gt;\"", "aria-label=\"Actions for &lt;Ada&gt;\"");
    }

    @Test
    void givenTwoRowsPerPage_whenTheTableRenders_thenTheFooterSummarisesTheFirstPageWithPaginationAndPageSize() {
        // given
        TablePage people = page;

        // when
        tester.startPage(people);

        // then
        assertThat(summary()).isEqualTo("1\u20132 of 4");
        assertThat(html()).contains("sw-pagination", "sw-pagination-size");
    }

    @Test
    void givenANumberAndAnActionsColumn_whenTheTableRenders_thenTheirHeadersAlignToTheEnd() {
        // given
        TablePage people = page;

        // when
        tester.startPage(people);

        // then
        assertThat(tags("data-align", "end").stream().filter(tag -> tag.getName().equals("th")).toList()).hasSize(2);
    }

    @Test
    void givenActionsOnlyForUnpaidPeople_whenTheTableRenders_thenPaidAdaHasEditAndBenHasEditPayAndDelete() {
        // given
        TablePage people = page;

        // when
        tester.startPage(people);

        // then
        assertThat(tags("role", "menuitem")).hasSize(4);
    }

    @Test
    void givenTheSecondPage_whenTheTableIsSortedWithAjax_thenTheWholeTableIsReplacedShowingTheFirstPage() {
        // given
        render();
        String tableId = tableId();
        next();

        // when
        sort();

        // then
        assertThat(html()).contains("<component id=\"" + tableId + "\"");
        assertThat(summary()).isEqualTo("1\u20132 of 4");
        assertThat(currentPage()).isEqualTo("Page 1");
    }

    @Test
    void givenATable_whenItIsSortedOnce_thenExactlyOneHeaderIsSortedAscending() {
        // given
        render();

        // when
        sort();

        // then
        assertThat(tags("aria-sort", "ascending")).hasSize(1);
        assertThat(tags("aria-sort", "descending")).isEmpty();
    }

    @Test
    void givenATableSortedAscending_whenItIsSortedAgain_thenExactlyOneHeaderIsSortedDescending() {
        // given
        render();
        sort();

        // when
        sort();

        // then
        assertThat(tags("aria-sort", "descending")).hasSize(1);
        assertThat(tags("aria-sort", "ascending")).isEmpty();
    }

    @Test
    void givenATable_whenTheSortLinkIsFollowedWithoutAjax_thenTheNameHeaderIsSortedAscending() {
        // given
        render();

        // when
        tester.clickLink(sortLink().getPageRelativePath(), false);

        // then
        assertThat(tags("aria-sort", "ascending")).singleElement().satisfies(header -> assertThat(header.getValue()).contains(">Name<"));
    }

    @Test
    void givenATable_whenTheNextPageIsShownWithAjax_thenTheWholeTableIsReplacedWithTheSecondPageAndItsSummary() {
        // given
        render();
        String tableId = tableId();

        // when
        next();

        // then
        assertThat(html()).contains("<component id=\"" + tableId + "\"", "3\u20134 of 4", "Cyd", "Dora");
        assertThat(currentPage()).isEqualTo("Page 2");
        assertThat(html()).contains("aria-label=\"Page 2\"").doesNotContain("aria-label=\"Page 3\"");
    }

    @Test
    void givenNoRowsAndAnEmptyStateReplacedOnce_whenTheTableRenders_thenOnlyTheLastSpansAllColumns() {
        // given
        page.rows.clear();
        page.table.setEmptyState(id -> new Label(id, "First")).setEmptyState(id -> new Label(id, "No matching people"));

        // when
        render();

        // then
        assertThat(html()).contains("No matching people", "colspan=\"7\"").doesNotContain("First", "No Records Found");
    }

    @Test
    void givenNoRows_whenTheTableRenders_thenThePaginationLinksAreDisabled() {
        // given
        page.rows.clear();

        // when
        render();

        // then
        assertThat(tags("aria-disabled", "true")).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void givenAToolbarAndCaptionWithMarkup_whenTheTableRenders_thenBothAreEscaped() {
        // given
        page.table.setToolbar(id -> new Label(id, "<Toolbar>")).setCaption("<Caption>");

        // when
        render();

        // then
        assertThat(html()).contains("&lt;Toolbar&gt;", "&lt;Caption&gt;");
    }

    @Test
    void givenATable_whenAToolbarFactoryIgnoringItsIdIsSet_thenItIsRefused() {
        // given
        SwDataTable<Person, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setToolbar(id -> new Label("wrong")));
    }

    @Test
    void givenATable_whenAnEmptyStateFactoryReturningNullIsSet_thenItIsRefused() {
        // given
        SwDataTable<Person, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setEmptyState(id -> null));
    }

    @Test
    void givenATable_whenTheFirstRowIsSelected_thenTheSelectionHasItsKeyAndTheBulkActionsSayOneSelected() {
        // given
        render();

        // when
        selectRow(0);

        // then
        assertThat(page.selected.getObject()).containsExactly(1L);
        assertThat(html()).contains("1 selected");
    }

    @Test
    void givenARowSelectedOnTheFirstPage_whenARowOnTheSecondPageIsSelected_thenBothAreSelected() {
        // given
        render();
        selectRow(0);
        next();

        // when
        selectRow(1);

        // then
        assertThat(page.selected.getObject()).containsExactlyInAnyOrder(1L, 4L);
    }

    @Test
    void givenSelectedRowsOneOfThemChangedSince_whenABulkActionRuns_thenItGetsTheCurrentRows() {
        // given
        selectAdaAndDora();
        page.rows.set(0, page.rows.get(0).renamed("Ada updated"));

        // when
        export();

        // then
        assertThat(page.events).containsExactly("Ada updated", "Dora");
    }

    @Test
    void givenABulkActionThatClearsTheSelection_whenItRuns_thenNothingIsSelected() {
        // given
        selectAdaAndDora();

        // when
        export();

        // then
        assertThat(page.selected.getObject()).isEmpty();
    }

    @Test
    void givenTheFirstPageWithALockedRowElsewhere_whenSelectAllIsChecked_thenOnlyThisPagesRowsAreSelected() {
        // given
        render();

        // when
        selectAll();

        // then
        assertThat(page.selected.getObject()).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void givenATable_whenSelectAllIsChecked_thenTheRowsAreQueriedOnlyOnceForTheReRender() {
        // given
        render();
        int queries = page.queries;

        // when
        selectAll();

        // then
        assertThat(page.queries).isEqualTo(queries + 1);
    }

    @Test
    void givenEveryRowOnTheFirstPageSelected_whenTheSecondPageShows_thenItsRowsAreNotSelected() {
        // given
        render();
        selectAll();

        // when
        next();

        // then
        assertThat(page.selected.getObject()).doesNotContain(3L, 4L);
    }

    @Test
    void givenATable_whenOneOfTwoRowsIsSelected_thenSelectAllIsSeededAsMixed() {
        // given
        render();

        // when
        selectRow(0);

        // then
        assertThat(html()).contains("data-sw-indeterminate=\"true\"");
    }

    @Test
    void whenATableWithBulkActionsRenders_thenNoneOfItsComponentsTakesTheIdClear() {
        // when
        render();

        // then
        List<Component> clear = new ArrayList<>();
        page.table.visitChildren(Component.class, (component, visit) -> {
            if ("clear".equals(component.getId())) clear.add(component);
        });
        assertThat(clear).isEmpty();
    }

    @Test
    void givenASelectedRow_whenClearIsClicked_thenNothingIsSelected() {
        // given
        render();
        selectRow(0);

        // when
        tester.executeAjaxEvent("table:bulkActions:clearSelection", "click");

        // then
        assertThat(page.selected.getObject()).isEmpty();
    }

    @Test
    void givenALockedRowOnTheSecondPage_whenThatPageShows_thenItsNamedCheckboxIsDisabled() {
        // given
        render();

        // when
        next();

        // then
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Select Cyd").getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenBenPaidSinceTheTableRendered_whenHisPayActionIsClicked_thenItDoesNothing() {
        // given
        render();
        page.rows.set(1, page.rows.get(1).markPaid());

        // when
        tester.executeAjaxEvent(find(SwDropdown.class).get(1).get("menu:items:1"), "click");

        // then
        assertThat(page.events).isEmpty();
    }

    @Test
    void givenABookmarkSortedDescendingOnTheSecondPage_whenTheTableRenders_thenItShowsThatPageSortedDescending() {
        // given
        PageParameters parameters = bookmarked().set("sort", "name,desc").set("page", 1).set("size", 2);

        // when
        render(parameters);

        // then
        assertThat(tags("aria-sort", "descending")).hasSize(1);
        assertThat(currentPage()).isEqualTo("Page 2");
        assertThat(summary()).isEqualTo("3\u20134 of 4");
    }

    @Test
    void givenABookmarkWithFilters_whenTheTableRenders_thenItsLinksKeepTheFilters() {
        // given
        PageParameters parameters = bookmarked().set("q", "Ada lé").add("tag", "one").add("tag", "two").set("sort", "name,desc").set("page", 1)
                .set("size", 2);

        // when
        render(parameters);

        // then
        assertThat(html()).contains("sort=name,asc", "tag=one", "tag=two", "page=0", "size=2");
    }

    @Test
    void givenABookmarkSortedByAnUnknownProperty_whenTheTableRenders_thenItIsNotSorted() {
        // given
        PageParameters parameters = bookmarked().set("sort", "secret,desc");

        // when
        render(parameters);

        // then
        assertThat(tags("aria-sort", "ascending")).isEmpty();
        assertThat(tags("aria-sort", "descending")).isEmpty();
    }

    @Test
    void givenABookmarkWithAHugePageSize_whenTheTableRenders_thenThePageSizeIsCappedAt200() {
        // given
        PageParameters parameters = bookmarked().set("size", 999999);

        // when
        render(parameters);

        // then
        assertThat(html()).contains("aria-label=\"Rows per page 200\"");
    }

    @Test
    void givenAGermanSession_whenTheTableRenders_thenAmountsAndDatesAreGermanAndTheRowsUnchanged() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render();

        // then
        assertThat(html()).contains("1.234,50", "09.10.2026");
        assertThat(page.rows.get(0).total()).isEqualByComparingTo("1234.50");
    }

    @Test
    void givenThreeRowsPerPage_whenThePageCountIsAsked_thenItIsTwo() {
        // given
        page.table.setItemsPerPage(3);

        // when
        long pages = page.table.getPageCount();

        // then
        assertThat(pages).isEqualTo(2);
    }

    @Test
    void givenThreeRowsPerPage_whenTheSecondPageIsSet_thenTheInnerDataTableIsOnIt() {
        // given
        page.table.setItemsPerPage(3);

        // when
        page.table.setCurrentPage(1);

        // then
        assertThat(page.table.getTable().getCurrentPage()).isEqualTo(1);
    }

    @Test
    void givenATable_whenZeroRowsPerPageAreSet_thenItIsRefused() {
        // given
        SwDataTable<Person, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setItemsPerPage(0));
    }

    @Test
    void givenATable_whenAMaximumPageSizeOfZeroIsSet_thenItIsRefused() {
        // given
        SwDataTable<Person, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setMaximumPageSize(0));
    }

    @Test
    void givenNoColumns_whenADataTableIsMade_thenItIsRefused() {
        // given
        List<IColumn<Person, String>> columns = List.of();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwDataTable<>("bad", columns, page.provider, 10));
    }

    @Test
    void givenATableWithoutASelectionColumn_whenABulkActionIsAdded_thenItIsRefused() {
        // given
        var plain = new SwDataTable<>("plain", List.of(new LambdaColumn<Person, String>(Model.of("Name"), Person::name)), page.provider, 10);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> plain.addBulkAction("Export", (target, rows) -> {
        }));
    }

    @Test
    void givenAKeyLoaderReturningEveryRow_whenTheSelectedRowsAreLoaded_thenOnlySelectedRowsAreReturned() {
        // given
        var column = new SwSelectionColumn<Person, String>(new SetModel<>(new HashSet<>(Set.of(1L))), Person::id, keys -> page.rows);

        // when
        var rows = column.getSelectedRows(page.provider);

        // then
        assertThat(rows).extracting(Person::id).containsExactly(1L);
    }
}

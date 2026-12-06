package dev.jbaby.shadwick.components.table;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.components.SwDataTable;
import dev.jbaby.shadwick.components.form.NotShownInlineFilter;
import org.apache.wicket.Component;
import org.apache.wicket.ConverterLocator;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.markup.html.AjaxFallbackLink;
import org.apache.wicket.extensions.markup.html.repeater.data.sort.SortOrder;
import org.apache.wicket.extensions.markup.html.repeater.data.table.IColumn;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.extensions.markup.html.repeater.util.SortableDataProvider;
import org.apache.wicket.feedback.FeedbackMessage;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.serialize.ISerializer;
import org.apache.wicket.util.convert.IConverter;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.validator.RangeValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIndexOutOfBoundsException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwAdvancedTableTest {
    private static final int NAME = 1;
    private static final int QUANTITY = 2;

    private WicketTester tester;
    private TablePage page;

    static class Row implements Serializable {
        final long id;
        String name;
        Integer quantity;
        boolean locked;

        Row(long id, String name, Integer quantity) {
            this.id = id;
            this.name = name;
            this.quantity = quantity;
        }
    }

    /** Deliberately not Serializable; a production provider would load this entity from a database. */
    static class Entity {
        Integer quantity = 3;
    }

    static class DetachedProvider extends SortableDataProvider<Entity, String> {
        static Entity current = new Entity();

        @Override
        public Iterator<Entity> iterator(long first, long count) {
            return List.of(current).iterator();
        }

        @Override
        public long size() {
            return 1;
        }

        @Override
        public IModel<Entity> model(Entity entity) {
            return LoadableDetachableModel.of(() -> current);
        }
    }

    /** One editable quantity of a detached entity. */
    public static class DetachedPage extends WebPage implements IMarkupResourceStreamProvider {
        public DetachedPage() {
            add(new SwDataTable<>("table", List.of(new SwEditableColumn<Entity, String, Integer>(Model.of("Quantity"), r -> r.quantity, (r, v) -> r.quantity = v)
                    .setType(Integer.class)), new DetachedProvider(), 5));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> t) {
            return new StringResourceStream("<html xmlns:wicket='http://wicket.apache.org'><body><div wicket:id='table'></div></body></html>");
        }
    }

    /**
     * Alpha (2), Beta (3) and Gamma (4), two per page, with a lazy details column, a name, a required quantity from 1 to 100 editable
     * while unlocked, a selection, a column chooser and a CSV export; it counts details made and saves.
     */
    public static class TablePage extends WebPage implements IMarkupResourceStreamProvider {
        final List<Row> rows = new ArrayList<>(List.of(new Row(1, "Alpha", 2), new Row(2, "Beta", 3), new Row(3, "Gamma", 4)));
        final IModel<Set<Long>> expanded = Model.ofSet(new HashSet<>());
        final IModel<Set<Long>> selected = Model.ofSet(new HashSet<>());
        final Provider provider = new Provider();
        int detailsCreated;
        int saves;
        boolean nativeSave;
        final SwRowDetailsColumn<Row, String> details = new SwRowDetailsColumn<Row, String>((id, row) -> {
            detailsCreated++;
            return new Label(id, (IModel<String>) () -> "Notes for " + row.getObject().name);
        }, expanded, r -> r.id).setRowLabel(r -> r.name);
        final SwEditableColumn<Row, String, Integer> editable = new SwEditableColumn<Row, String, Integer>(Model.of("Quantity"), "quantity", r -> r.quantity,
                (r, v) -> r.quantity = v).setType(Integer.class).setRequired(true).addValidator(RangeValidator.range(1, 100)).setEditableWhen(r -> !r.locked)
                .setOnSave((target, row) -> {
                    saves++;
                    nativeSave = target == null;
                });
        final SwDataTable<Row, String> table = new SwDataTable<>("table", List.of(details, new LambdaColumn<Row, String>(Model.of("Name"), "name", r -> r.name),
                editable, new SwSelectionColumn<Row, String>(selected, r -> r.id)), provider, 2).setRowKey(r -> r.id).setColumnChooser(true)
                .setCsvExport("work.csv");

        public TablePage() {
            add(table);
        }

        class Provider extends SortableDataProvider<Row, String> {
            int detaches;
            int rowDetaches;
            final List<Long> batches = new ArrayList<>();

            @Override
            public Iterator<Row> iterator(long first, long count) {
                batches.add(count);
                return rows.stream().skip(first).limit(count).iterator();
            }

            @Override
            public long size() {
                return rows.size();
            }

            @Override
            public IModel<Row> model(Row row) {
                return new IModel<>() {
                    @Override
                    public Row getObject() {
                        return rows.stream().filter(r -> r.id == row.id).findFirst().orElse(null);
                    }

                    @Override
                    public void detach() {
                        rowDetaches++;
                    }
                };
            }

            @Override
            public void detach() {
                detaches++;
            }
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> t) {
            return new StringResourceStream("<html xmlns:wicket='http://wicket.apache.org'><body><div wicket:id='table'></div></body></html>");
        }
    }

    /** The table inside an outer form with a required field of its own. */
    public static class NestedPage extends TablePage {
        int outerSubmits;

        public NestedPage() {
            table.remove();
            var outer = new Form<Void>("outer") {
                @Override
                protected void onSubmit() {
                    outerSubmits++;
                }
            };
            outer.add(new TextField<String>("required", Model.of("")).setRequired(true));
            outer.add(table);
            add(outer);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> t) {
            return new StringResourceStream("<html xmlns:wicket='http://wicket.apache.org'><body><form wicket:id='outer'><input wicket:id='required'/>"
                    + "<div wicket:id='table'></div></form></body></html>");
        }
    }

    /** Writes a row as "=", the locale's language and the row's name. */
    static class RowConverter implements IConverter<Row> {
        @Override
        public Row convertToObject(String value, Locale locale) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String convertToString(Row value, Locale locale) {
            return "=" + locale.getLanguage() + value.name;
        }
    }

    /** A provider whose count fails, remembering whether it was detached. */
    static class CountFailingProvider extends SortableDataProvider<Row, String> {
        boolean detached;

        @Override
        public long size() {
            throw new IllegalStateException("count failed");
        }

        @Override
        public Iterator<Row> iterator(long first, long count) {
            throw new AssertionError();
        }

        @Override
        public IModel<Row> model(Row row) {
            return Model.of(row);
        }

        @Override
        public void detach() {
            detached = true;
        }
    }

    static class ClosedStream extends OutputStream {
        @Override
        public void write(int b) throws IOException {
            throw new IOException("closed");
        }
    }

    @BeforeEach
    void before() {
        tester = new WicketTester();
        Shadwick.install(tester.getApplication());
        tester.getSession().setLocale(Locale.US);
        page = new TablePage();
    }

    @AfterEach
    void after() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render() {
        tester.startPage(page);
    }

    private <C extends Component> List<C> find(Class<C> type) {
        var all = new ArrayList<C>();
        page.visitChildren(type, (c, v) -> all.add(type.cast(c)));
        return all;
    }

    private Component first(String id) {
        return find(Component.class).stream().filter(c -> c.getId().equals(id)).findFirst().orElseThrow();
    }

    private void click(String id) {
        tester.executeAjaxEvent(first(id), "click");
    }

    private void clickNatively(String id) {
        tester.clickLink(first(id).getPageRelativePath(), false);
    }

    /** Opens the first row's quantity editor with Ajax. */
    private Form<?> edit() {
        click("edit");
        return editor();
    }

    /** Opens the first row's quantity editor without Ajax. */
    private Form<?> editNatively() {
        clickNatively("edit");
        return editor();
    }

    private Form<?> editor() {
        return find(Form.class).stream().filter(f -> f.getId().equals("form")).findFirst().orElseThrow();
    }

    private void save(Form<?> form, String value, boolean ajax) {
        var f = tester.newFormTester(form.getPageRelativePath());
        f.setValue("input", value);
        if (ajax) {
            tester.executeAjaxEvent(form.get("save"), "click");
        } else {
            f.submit("save");
        }
    }

    private void toggleColumn(int item, boolean ajax) {
        String path = "table:tools:chooser:menu:columns:" + item + ":toggle";
        if (ajax) {
            tester.executeAjaxEvent(page.get(path), "click");
        } else {
            tester.clickLink(path, false);
        }
    }

    private String tableId() {
        return Objects.requireNonNull(TagTester.createTagByAttribute(html(), "class", "sw-data-table").getAttribute("id"));
    }

    private String idOf(String attribute, String value) {
        return Objects.requireNonNull(TagTester.createTagByAttribute(html(), attribute, value).getAttribute("id"));
    }

    private List<TagTester> visibleHeaders() {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "headers", false).stream().filter(th -> th.getAttribute("hidden") == null).toList();
    }

    private String currentPage() {
        return TagTester.createTagByAttribute(html(), "aria-current", "page").getAttribute("aria-label");
    }

    private static boolean isShownInline(Form<?> editor) {
        FeedbackMessage error = ((FormComponent<?>) editor.get("input")).getFeedbackMessages().first(FeedbackMessage.ERROR);
        return !new NotShownInlineFilter().accept(error);
    }

    private static List<IColumn<Row, String>> names() {
        return List.of(new LambdaColumn<>(Model.of("Name"), r -> r.name));
    }

    private void manyRows() {
        page.rows.clear();
        for (int i = 0; i < 1001; i++) {
            page.rows.add(new Row(i, "Row" + i, i));
        }
        page.provider.batches.clear();
    }

    /** The second page, sorted by name descending, with Gamma selected. */
    private void secondPageSortedWithGammaSelected() {
        page.selected.getObject().add(3L);
        page.table.setCurrentPage(1);
        page.provider.setSort("name", SortOrder.DESCENDING);
        render();
    }

    @Test
    void givenAllColumnsShown_whenTheQuantityIsHiddenWithTheChooser_thenItsHeaderAndCellsAreHiddenAndItsItemUnchecked() {
        // given
        render();

        // when
        toggleColumn(1, true);

        // then
        assertThat(html()).contains("sw-table-column-hidden", "hidden=\"hidden\"", "aria-checked=\"false\"");
        assertThat(visibleHeaders()).hasSize(3);
        assertThat(TagTester.createTagByAttribute(html(), "hidden", "hidden").getValue()).contains("Quantity");
    }

    @Test
    void givenASortedSecondPageWithASelection_whenAColumnIsHiddenWithAjax_thenTheTableIsReplacedKeepingPageSelectionAndSort() {
        // given
        secondPageSortedWithGammaSelected();
        String tableId = tableId();

        // when
        toggleColumn(1, true);

        // then
        assertThat(html()).contains("<component id=\"" + tableId + "\"", "aria-sort=\"descending\"");
        assertThat(currentPage()).isEqualTo("Page 2");
        assertThat(page.selected.getObject()).containsExactly(3L);
    }

    @Test
    void givenAHiddenQuantity_whenItIsShownAgainWithoutAjax_thenNoColumnIsHidden() {
        // given
        render();
        toggleColumn(1, true);

        // when
        toggleColumn(1, false);

        // then
        assertThat(html()).doesNotContain("sw-table-column-hidden");
        assertThat(visibleHeaders()).hasSize(4);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3})
    void givenATable_whenTheDetailsOrSelectionColumnIsHidden_thenItIsRefused(int structural) {
        // given
        SwDataTable<Row, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setColumnVisible(structural, false));
    }

    @Test
    void givenATable_whenTheVisibilityOfANegativeColumnIsAsked_thenItIsOutOfBounds() {
        // given
        SwDataTable<Row, String> table = page.table;

        // when / then
        assertThatIndexOutOfBoundsException().isThrownBy(() -> table.isColumnVisible(-1));
    }

    @Test
    void givenAHiddenQuantity_whenTheNameIsHiddenToo_thenItIsRefusedAsTheLastNamedColumn() {
        // given
        page.table.setColumnVisible(QUANTITY, false);

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> page.table.setColumnVisible(NAME, false));
    }

    @Test
    void givenAHiddenQuantity_whenTheTableRenders_thenTheNamesChooserItemIsDisabled() {
        // given
        page.table.setColumnVisible(QUANTITY, false);

        // when
        render();

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "role", "menuitemcheckbox", false)).first()
                .satisfies(name -> assertThat(name.getAttribute("aria-disabled")).isEqualTo("true"));
    }

    @Test
    void givenNoRowsAToolbarAndAHiddenColumn_whenTheTableRenders_thenToolbarToolsAndAnEmptyStateOverTheVisibleColumnsShow() {
        // given
        page.table.setToolbar(id -> new Label(id, "Search here")).setColumnVisible(QUANTITY, false);
        page.rows.clear();

        // when
        render();

        // then
        assertThat(html()).contains("Search here", "Export CSV", "Columns", "colspan=\"3\"", "No results.");
    }

    @Test
    void givenADetailsColumn_whenTheTableRenders_thenNoDetailsAreMadeYet() {
        // given
        TablePage table = page;

        // when
        tester.startPage(table);

        // then
        assertThat(page.detailsCreated).isZero();
    }

    @Test
    void givenADetailsColumn_whenAlphasDetailsAreShown_thenTheyAreMadeOnceAndAlphaIsExpandedAcrossAllColumns() {
        // given
        render();

        // when
        click("toggle");

        // then
        assertThat(page.detailsCreated).isEqualTo(1);
        assertThat(page.expanded.getObject()).containsExactly(1L);
        assertThat(html()).contains("aria-expanded=\"true\"", "Hide details for Alpha", "Notes for Alpha", "colspan=\"4\"");
    }

    @Test
    void givenADetailsColumn_whenAlphasDetailsAreShown_thenTheToggleIsReplacedAndControlsTheDetailsRow() {
        // given
        render();
        String toggleId = idOf("aria-label", "Show details for Alpha");

        // when
        click("toggle");

        // then
        String controls = TagTester.createTagByAttribute(html(), "aria-expanded", "true").getAttribute("aria-controls");
        assertThat(html()).contains("<component id=\"" + toggleId + "\"", "<tr wicket:id=\"details\" class=\"sw-table-row-details\" id=\"" + controls + "\"");
    }

    @Test
    void givenAlphaExpanded_whenTheSecondPageShows_thenAlphaStaysExpanded() {
        // given
        render();
        click("toggle");
        page.table.setCurrentPage(1);

        // when
        render();

        // then
        assertThat(page.expanded.getObject()).containsExactly(1L);
    }

    @Test
    void givenAlphaExpandedAndRenamedWhileOnTheSecondPage_whenTheFirstPageShowsAgain_thenItsDetailsShowTheNewName() {
        // given
        render();
        click("toggle");
        page.table.setCurrentPage(1);
        render();
        page.table.setCurrentPage(0);
        page.rows.set(0, new Row(1, "Alpha renewed", 2));

        // when
        render();

        // then
        assertThat(html()).contains("Notes for Alpha renewed", "aria-expanded=\"true\"");
    }

    @Test
    void givenAlphaExpanded_whenItsToggleIsFollowedWithoutAjax_thenNothingIsExpanded() {
        // given
        render();
        click("toggle");
        render();

        // when
        clickNatively("toggle");

        // then
        assertThat(page.expanded.getObject()).isEmpty();
    }

    @Test
    void givenNoRowExpandable_whenTheTableRenders_thenTheTogglesAreDisabled() {
        // given
        page.details.setExpandableWhen(r -> false);

        // when
        render();

        // then
        assertThat(html()).contains("aria-disabled=\"true\"");
    }

    @Test
    void givenNoRowExpandable_whenAlphaIsExpandedFromCode_thenNothingIsExpanded() {
        // given
        page.details.setExpandableWhen(r -> false);

        // when
        page.details.setExpanded(page.rows.get(0), true);

        // then
        assertThat(page.expanded.getObject()).isEmpty();
    }

    @Test
    void givenADetailsFactoryIgnoringItsId_whenDetailsAreMade_thenItIsRefused() {
        // given
        var bad = new SwRowDetailsColumn<Row, String>((id, row) -> new Label("wrong"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> bad.newDetails("details", Model.of(page.rows.get(0))));
    }

    @Test
    void givenATable_whenAQuantityEditorIsOpened_thenItIsAFormHoldingTheCurrentQuantity() {
        // given
        render();

        // when
        edit();

        // then
        assertThat(html()).contains("<form", "value=\"2\"");
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
    }

    @Test
    void givenAnOpenEditor_whenAValidQuantityIsSavedWithAjax_thenTheRowIsSavedOnceAndTheCellShowsIt() {
        // given
        render();
        Form<?> editor = edit();

        // when
        save(editor, "8", true);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(8);
        assertThat(page.saves).isEqualTo(1);
        assertThat(html()).contains("Edit Quantity: 8");
    }

    @ParameterizedTest
    @ValueSource(strings = {"broken", "", "0"})
    void givenAnOpenEditor_whenAQuantityThatIsNoNumberMissingOrOutOfRangeIsSaved_thenTheRowIsUnchangedAndTheErrorInline(String value) {
        // given
        render();
        Form<?> editor = edit();

        // when
        save(editor, value, true);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
        assertThat(page.saves).isZero();
        assertThat(html()).contains("aria-invalid=\"true\"", "aria-describedby=", "role=\"status\"");
        assertThat(isShownInline(editor)).isTrue();
    }

    @Test
    void givenAnEditorShowingAnError_whenItIsCancelled_thenTheCellShowsTheUnchangedQuantity() {
        // given
        render();
        save(edit(), "0", true);

        // when
        click("cancel");

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
        assertThat(html()).contains("Edit Quantity: 2");
    }

    @Test
    void givenAnOpenEditorWhoseRowWasLockedSince_whenAQuantityIsSaved_thenTheRowIsUnchangedAndTheUserIsTold() {
        // given
        render();
        Form<?> editor = edit();
        page.rows.get(0).locked = true;

        // when
        save(editor, "9", true);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
        assertThat(page.saves).isZero();
        assertThat(html()).contains("can no longer be edited");
    }

    @Test
    void givenAnOpenEditorWhoseValueChangedSince_whenAQuantityIsSaved_thenTheOtherChangeIsKeptAndTheUserIsTold() {
        // given
        render();
        Form<?> editor = edit();
        page.rows.get(0).quantity = 7;

        // when
        save(editor, "9", true);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(7);
        assertThat(page.saves).isZero();
        assertThat(html()).contains("The value changed.");
    }

    @Test
    void givenAnEditorOpenedWithoutAjax_whenAQuantityIsSavedWithoutAjax_thenTheRowIsSavedOnceNatively() {
        // given
        render();
        Form<?> editor = editNatively();

        // when
        save(editor, "6", false);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(6);
        assertThat(page.saves).isEqualTo(1);
        assertThat(page.nativeSave).isTrue();
    }

    @Test
    void givenANativeEditorShowingAnError_whenItIsCancelledWithoutAjax_thenTheRowIsUnchanged() {
        // given
        render();
        save(editNatively(), "bad", false);

        // when
        clickNatively("cancel");

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
    }

    @Test
    void givenASaveThatFails_whenAQuantityIsSaved_thenTheFailurePropagatesAndTheRowIsRolledBack() {
        // given
        page.editable.setOnSave((target, row) -> {
            throw new IllegalStateException("Persistence failed");
        });
        render();
        Form<?> editor = edit();

        // when / then
        assertThatThrownBy(() -> save(editor, "8", true)).hasStackTraceContaining("Persistence failed");
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
    }

    @Test
    void givenAHiddenQuantity_whenTheCsvIsDownloaded_thenItIsAnAttachmentWithEveryColumnAndRow() {
        // given
        page.table.setColumnVisible(QUANTITY, false);
        render();

        // when
        tester.clickLink("table:tools:export", false);

        // then
        assertThat(tester.getLastResponse().getContentType()).startsWith("text/csv");
        assertThat(tester.getLastResponse().getHeader("Content-Disposition")).contains("attachment", "work.csv");
        assertThat(html()).startsWith("﻿Name,Quantity\r\n").contains("Alpha,2\r\n", "Gamma,4\r\n");
    }

    @Test
    void givenTextLikeAFormulaANumberADateAndABoolean_whenTheyAreWrittenAsCsv_thenOnlyTextIsQuotedAndDefused() throws IOException {
        // given
        List<IColumn<Row, String>> columns = List.of(new LambdaColumn<>(Model.of("=Name"), r -> " \t=SUM(1,2)\n\"quoted\""),
                new LambdaColumn<>(Model.of("Amount"), r -> new BigDecimal("-12.50")), new LambdaColumn<>(Model.of("Date"), r -> LocalDate.of(2026, 11, 6)),
                new LambdaColumn<>(Model.of("Flag"), r -> true));
        var output = new ByteArrayOutputStream();

        // when
        SwCsvExport.write(page.provider, columns, Locale.GERMANY, output);

        // then
        assertThat(output.toString(StandardCharsets.UTF_8)).startsWith("﻿'=Name,Amount,Date,Flag\r\n")
                .contains("\"' \t=SUM(1,2)\n\"\"quoted\"\"\",-12.50,2026-11-06,true\r\n");
    }

    @Test
    void givenAThousandAndOneRows_whenTheyAreWrittenAsCsv_thenTheyAreLoadedInBatchesOf500() throws IOException {
        // given
        manyRows();

        // when
        SwCsvExport.write(page.provider, names(), Locale.US, new ByteArrayOutputStream());

        // then
        assertThat(page.provider.batches).containsExactly(500L, 500L, 1L);
    }

    @Test
    void givenAColumnWhoseValueFails_whenTheRowsAreWrittenAsCsv_thenTheFailurePropagatesAndProviderAndRowsAreDetached() {
        // given
        int detaches = page.provider.detaches;
        int rowDetaches = page.provider.rowDetaches;
        List<IColumn<Row, String>> bad = List.of(new LambdaColumn<>(Model.of("Name"), r -> {
            throw new IllegalStateException("bad value");
        }));

        // when / then
        assertThatThrownBy(() -> SwCsvExport.write(page.provider, bad, Locale.US, new ByteArrayOutputStream())).hasMessage("bad value");
        assertThat(page.provider.detaches).isEqualTo(detaches + 1);
        assertThat(page.provider.rowDetaches).isGreaterThan(rowDetaches);
    }

    @Test
    void givenAClosedOutput_whenTheRowsAreWrittenAsCsv_thenTheFailurePropagatesAndTheProviderIsDetached() {
        // given
        int detaches = page.provider.detaches;

        // when / then
        assertThatIOException().isThrownBy(() -> SwCsvExport.write(page.provider, names(), Locale.US, new ClosedStream()));
        assertThat(page.provider.detaches).isEqualTo(detaches + 1);
    }

    @Test
    void givenAnApplicationConverter_whenItsTypeIsWrittenAsCsv_thenTheConvertedTextIsDefused() throws IOException {
        // given
        ((ConverterLocator) tester.getApplication().getConverterLocator()).set(Row.class, new RowConverter());
        var output = new ByteArrayOutputStream();

        // when
        SwCsvExport.write(page.provider, List.of(new LambdaColumn<Row, String>(Model.of("Custom"), r -> r)), Locale.GERMANY, output);

        // then
        assertThat(output.toString(StandardCharsets.UTF_8)).contains("'=deAlpha");
    }

    @Test
    void givenAProviderWhoseCountFails_whenItsRowsAreWrittenAsCsv_thenTheFailurePropagatesAndItIsDetached() {
        // given
        var broken = new CountFailingProvider();

        // when / then
        assertThatThrownBy(() -> SwCsvExport.write(broken, names(), Locale.US, new ByteArrayOutputStream())).hasMessage("count failed");
        assertThat(broken.detached).isTrue();
    }

    @Test
    void givenANativeEditorShowingAnErrorAFreshEntityAndANameColumnHidden_whenThePageRenders_thenTheEditorKeepsItsInvalidDraft() {
        // given
        render();
        save(editNatively(), "bad", false);
        page.rows.set(0, new Row(1, "Fresh Alpha", 2));

        // when
        toggleColumn(0, false);

        // then
        assertThat(html()).contains("Fresh Alpha", "aria-invalid=\"true\"", "value=\"bad\"");
    }

    @Test
    void givenANativeEditorSurvivingAFreshEntity_whenAValidQuantityIsSaved_thenTheFreshEntityGetsItAndTheOldOneIsUntouched() {
        // given
        Row old = page.rows.get(0);
        render();
        save(editNatively(), "bad", false);
        page.rows.set(0, new Row(1, "Fresh Alpha", 2));
        toggleColumn(0, false);

        // when
        save(editor(), "11", false);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(11);
        assertThat(old.quantity).isEqualTo(2);
    }

    @Test
    void givenAnOpenEditor_whenTheSecondPageShows_thenThereIsNoEditor() {
        // given
        render();
        edit();
        page.table.setCurrentPage(1);

        // when
        render();

        // then
        assertThat(html()).doesNotContain("<form");
    }

    @Test
    void givenAnEditorLeftOpenOnTheFirstPage_whenTheFirstPageShowsAgain_thenTheEditorIsGoneAndTheRowUnchanged() {
        // given
        render();
        edit();
        page.table.setCurrentPage(1);
        render();
        page.table.setCurrentPage(0);

        // when
        render();

        // then
        assertThat(html()).doesNotContain("<form");
        assertThat(page.rows.get(0).quantity).isEqualTo(2);
    }

    @Test
    void givenATableInsideAnOuterForm_whenAnEditorIsOpened_thenItsSaveButtonDoesNotSubmitTheOuterForm() {
        // given
        page = new NestedPage();
        render();

        // when
        edit();

        // then
        assertThat(TagTester.createTagByAttribute(html(), "wicket:id", "save").getAttribute("type")).isEqualTo("button");
    }

    @Test
    void givenAnEditorInsideAnOuterFormWithARequiredField_whenAQuantityIsSavedWithAjax_thenOnlyTheEditorIsValidatedAndSubmitted() {
        // given
        NestedPage nested = new NestedPage();
        page = nested;
        render();
        Form<?> editor = edit();

        // when
        save(editor, "12", true);

        // then
        assertThat(page.rows.get(0).quantity).isEqualTo(12);
        assertThat(nested.outerSubmits).isZero();
        tester.assertNoErrorMessage();
    }

    @Test
    void givenAnEditorOfADetachedEntityInASerializedAndRestoredPage_whenAQuantityIsSaved_thenTheCurrentEntityGetsIt() {
        // given
        DetachedProvider.current = new Entity();
        var detached = new DetachedPage();
        tester.startPage(detached);
        var links = new ArrayList<Component>();
        detached.visitChildren(AjaxFallbackLink.class, (c, v) -> {
            if (c.getId().equals("edit")) {
                links.add(c);
            }
        });
        tester.clickLink(links.get(0).getPageRelativePath(), false);
        ISerializer serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (DetachedPage) serializer.deserialize(serializer.serialize(detached));
        tester.startPage(restored);
        var forms = new ArrayList<Form<?>>();
        restored.visitChildren(Form.class, (c, v) -> forms.add((Form<?>) c));
        FormTester form = tester.newFormTester(forms.get(0).getPageRelativePath());

        // when
        form.setValue("input", "7");
        form.submit("save");

        // then
        assertThat(forms).hasSize(1);
        assertThat(DetachedProvider.current.quantity).isEqualTo(7);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "..", "a/b.csv", "a\\b.csv", "a\r\nInjected.csv"})
    void givenATable_whenACsvFilenameWithAPathOrHeaderControlsIsSet_thenItIsRefused(String name) {
        // given
        SwDataTable<Row, String> table = page.table;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> table.setCsvExport(name));
    }

    @Test
    void givenTheCsvExportRemovedWithNull_whenTheTableRenders_thenThereIsNoExportButton() {
        // given
        page.table.setCsvExport(null);

        // when
        render();

        // then
        assertThat(html()).doesNotContain("Export CSV");
    }
}

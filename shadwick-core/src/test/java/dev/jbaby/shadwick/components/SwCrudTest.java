package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.components.form.BaseSwField;
import dev.jbaby.shadwick.components.form.SwTextField;

import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.extensions.markup.html.repeater.data.table.IColumn;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.extensions.markup.html.repeater.util.SortableDataProvider;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** New, Edit and Delete around a data table: validation in the dialog, cancelling, confirming, and what is said. */
class SwCrudTest {
    private static final String DIALOG_FORM = "crud:editor:dialog:form";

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

    /** The id of the element with exactly this class in the last response. */
    private String idOf(String cssClass) {
        return TagTester.createTagByAttribute(html(), "class", cssClass).getAttribute("id");
    }

    private String firstRowMenuTrigger() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-dropdown-menu-trigger sw-button", false).get(0).getAttribute("id");
    }

    /** An entry of a row's actions menu: 0 Edit, 1 Delete (of those shown). */
    private Component menuItem(WebPage page, int row, int index) {
        List<SwDropdown<?>> menus = new ArrayList<>();
        page.visitChildren(SwDropdown.class, (menu, visit) -> menus.add((SwDropdown<?>) menu));
        return menus.get(row).get("menu:items:" + index);
    }

    private void openNew() {
        tester.clickLink("crud:table:toolbar:new");
    }

    private void edit(CrudPage page, int row) {
        tester.executeAjaxEvent(menuItem(page, row, 0), "click");
    }

    private void delete(CrudPage page, int row) {
        tester.executeAjaxEvent(menuItem(page, row, 1), "click");
    }

    /** Fills the editor's fields (a null city is left as it is) and presses Save. */
    private void save(String name, String city) {
        FormTester form = tester.newFormTester(DIALOG_FORM);
        form.setValue("content:content:name:input", name);
        if (city != null) {
            form.setValue("content:content:city:input", city);
        }
        tester.executeAjaxEvent(DIALOG_FORM + ":confirm", "click");
    }

    private void confirmDelete() {
        tester.executeAjaxEvent("crud:confirm:dialog:form:confirm", "click");
    }

    public static final class Customer implements Serializable {
        final int id;
        String name;
        String city;

        Customer(int id, String name, String city) {
            this.id = id;
            this.name = name;
            this.city = city;
        }

        public String getName() {
            return name;
        }

        public String getCity() {
            return city;
        }
    }

    /** The editor: fields named after the properties, on the record's CompoundPropertyModel. */
    public static class CustomerFields extends Panel implements IMarkupResourceStreamProvider {
        public CustomerFields(String id, IModel<Customer> model) {
            super(id, model);
            add(new SwTextField<String>("name", "Name").setRequired(true));
            add(new SwTextField<String>("city", "City"));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<wicket:panel><div wicket:id='name'></div><div wicket:id='city'></div></wicket:panel>");
        }
    }

    /** Customers loaded by id, as from a database, and kept until detached: null once deleted. */
    static class Customers extends SortableDataProvider<Customer, String> {
        private final List<Customer> customers;

        Customers(List<Customer> customers) {
            this.customers = customers;
        }

        @Override
        public Iterator<? extends Customer> iterator(long first, long count) {
            return customers.stream().skip(first).limit(count).iterator();
        }

        @Override
        public long size() {
            return customers.size();
        }

        @Override
        public IModel<Customer> model(Customer customer) {
            int id = customer.id;
            return new LoadableDetachableModel<>() {
                @Override
                protected Customer load() {
                    return customers.stream().filter(c -> c.id == id).findFirst().orElse(null);
                }
            };
        }
    }

    /**
     * ACME (Vienna) and Globex (Berlin), with what is saved and deleted written to the log. Saving reports errors
     * for these names: "Inline" on the name's input, "Twice" two on it, "Dialog" on the dialog, "Taken" on the field.
     */
    public static class CrudPage extends WebPage implements IMarkupResourceStreamProvider {
        public final List<Customer> customers = new ArrayList<>(List.of(new Customer(1, "ACME", "Vienna"), new Customer(2, "Globex", "Berlin")));
        public final List<String> log = new ArrayList<>();
        public final SwCrud<Customer, String> crud;

        public CrudPage() {
            this(true, true, true);
        }

        public CrudPage(boolean editor, boolean create, boolean delete) {
            List<IColumn<Customer, String>> columns = List.of(
                    new LambdaColumn<>(Model.of("Name"), Customer::getName),
                    new LambdaColumn<>(Model.of("City"), Customer::getCity));
            crud = new SwCrud<>("crud", columns, new Customers(customers), 10).setTitle(Customer::getName).setRowKey(c -> c.id);
            if (editor) {
                crud.setEditor(CustomerFields::new);
            }
            if (create) {
                crud.setNewItem(() -> new Customer(customers.size() + 1, null, null));
            }
            crud.setOnSave((target, customer) -> save(customer));
            if (delete) {
                crud.setOnDelete((target, customer) -> {
                    customers.remove(customer);
                    log.add("deleted " + customer.name);
                });
            }
            add(crud);
        }

        private void save(Customer customer) {
            Component name = crud.getEditor().getForm().get("content:content:name");
            switch (customer.name) {
                case "Inline" -> ((BaseSwField<?, ?, ?>) name).getInput().error("Pick another name");
                case "Twice" -> {
                    ((BaseSwField<?, ?, ?>) name).getInput().error("First problem");
                    ((BaseSwField<?, ?, ?>) name).getInput().error("Second problem");
                }
                case "Dialog" -> crud.getEditor().error("Someone else changed this customer");
                case "Taken" -> name.error("That name is taken");
                default -> {
                    if (!customers.contains(customer)) {
                        customers.add(customer);
                    }
                    log.add("saved " + customer.name + "/" + customer.city);
                }
            }
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><div wicket:id='crud'></div></body></html>");
        }
    }

    /** The CRUD page with a link that refreshes the CRUD. */
    public static class RefreshPage extends CrudPage {
        public RefreshPage() {
            add(new AjaxLink<Void>("refresh") {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    crud.refresh(target);
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><div wicket:id='crud'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }

    @Test
    void whenTheCrudRenders_thenItOffersNew() {
        // when
        tester.startPage(CrudPage.class);

        // then
        assertThat(html()).contains(">New<");
    }

    @Test
    void givenTheCrud_whenNewIsPressed_thenADialogAsksForANewEntry() {
        // given
        tester.startPage(CrudPage.class);

        // when
        openNew();

        // then
        assertThat(html()).contains(">New entry<").contains(">Save<");
    }

    @Test
    void givenTheNewDialog_whenSavedWithoutTheRequiredName_thenNothingIsSavedAndTheDialogStaysOpen() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();

        // when
        save("", null);

        // then
        assertThat(page.log).isEmpty();
        assertThat(page.crud.getEditor().isOpen()).isTrue();
    }

    @Test
    void givenTheNewDialogAfterAnInvalidSave_whenSavedWithANameAndCity_thenTheRecordIsAddedShownAndAnnouncedAndTheDialogCloses() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();
        save("", null);

        // when
        save("Initech", "Munich");

        // then
        assertThat(page.log).containsExactly("saved Initech/Munich");
        assertThat(page.customers).hasSize(3);
        assertThat(page.crud.getEditor().isOpen()).isFalse();
        assertThat(html()).contains("Initech").contains("Saved Initech.");
    }

    @Test
    void givenTheCrud_whenEditIsChosenForARow_thenTheDialogIsTitledAfterTheRecordAndHoldsItsValues() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);

        // when
        edit(page, 0);

        // then
        assertThat(html()).contains(">Edit ACME<").contains("value=\"Vienna\"").contains("wicket:id=\"name\"");
    }

    @Test
    void givenTheEditDialog_whenSavedWithoutTheRequiredName_thenTheRecordIsUntouched() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        edit(page, 0);

        // when
        save("", "Graz");

        // then
        assertThat(page.customers.get(0).city).isEqualTo("Vienna");
    }

    @Test
    void givenTheEditDialogAfterAnInvalidSave_whenSavedWithANameAndCity_thenTheRecordIsSavedAndAnnounced() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        edit(page, 0);
        save("", "Graz");

        // when
        save("ACME GmbH", "Graz");

        // then
        assertThat(page.log).containsExactly("saved ACME GmbH/Graz");
        assertThat(html()).contains("Saved ACME GmbH.");
    }

    @Test
    void givenTheNewDialog_whenSavingReportsAnErrorOnTheField_thenTheDialogStaysOpenShowingItAndNothingIsAdded() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();

        // when
        save("Taken", null);

        // then
        assertThat(page.crud.getEditor().isOpen()).isTrue();
        assertThat(html()).contains("That name is taken").doesNotContain("Saved");
        assertThat(page.customers).hasSize(2);
    }

    @Test
    void givenTheNewDialog_whenSavingReportsAnErrorOnTheFieldsInput_thenTheFieldShowsItInPlace() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();

        // when
        save("Inline", null);

        // then
        assertThat(page.crud.getEditor().isOpen()).isTrue();
        assertThat(html()).contains("Shadwick.fieldFeedback").contains("Pick another name");
    }

    @Test
    void givenTheNewDialog_whenSavingReportsTwoErrorsOnAnInput_thenTheFieldShowsTheFirstAndTheSummaryTheSecondWithoutAnnouncing() {
        // given
        tester.startPage(CrudPage.class);
        openNew();

        // when
        save("Twice", null);

        // then
        assertThat(html()).contains("First problem").contains("Second problem").doesNotContain("Saved");
    }

    @Test
    void givenTheNewDialog_whenSavingReportsAnErrorOnTheDialog_thenItIsShownTheDialogStaysOpenAndNothingIsAnnounced() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();

        // when
        save("Dialog", null);

        // then
        assertThat(page.crud.getEditor().isOpen()).isTrue();
        assertThat(html()).contains("Someone else changed this customer").doesNotContain("Saved");
        assertThat(page.customers).hasSize(2);
    }

    @Test
    void givenTheNewDialogAndAnOldSessionError_whenSaved_thenTheSaveSucceeds() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        openNew();
        tester.getSession().error("Left over from earlier");

        // when
        save("Initech", null);

        // then
        assertThat(page.crud.getEditor().isOpen()).isFalse();
        assertThat(page.log).containsExactly("saved Initech/null");
        assertThat(html()).contains("Saved Initech.");
    }

    @Test
    void givenARecordDeletedWhileItWasEdited_whenSaved_thenTheDialogSaysSoAndTheRowIsGone() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        edit(page, 1);
        page.customers.remove(1);

        // when
        save("Globex AG", null);

        // then
        assertThat(page.log).isEmpty();
        assertThat(page.crud.getEditor().isOpen()).isTrue();
        assertThat(html()).contains("This entry no longer exists.").doesNotContain(">Globex<");
    }

    @Test
    void givenTheEditDialog_whenSaved_thenTheRowsAreUpdatedButNotTheToolbar() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        String table = idOf("sw-table");
        String dataTable = idOf("sw-data-table");
        edit(page, 0);

        // when
        save("ACME GmbH", null);

        // then
        assertThat(html()).contains("<component id=\"" + table + "\"").doesNotContain("<component id=\"" + dataTable + "\"");
    }

    @Test
    void givenTheEditDialog_whenItIsClosed_thenNothingIsSavedAndItsFieldsAreDropped() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        String form = idOf("sw-dialog-form");
        edit(page, 0);

        // when
        tester.executeAjaxEvent("crud:editor:dialog", "close");

        // then
        assertThat(page.crud.getEditor().isOpen()).isFalse();
        assertThat(html()).contains("<component id=\"" + form + "\"").doesNotContain("wicket:id=\"name\"");
        assertThat(page.log).isEmpty();
    }

    @Test
    void givenTheCrud_whenDeleteIsChosenForARow_thenItAsksForConfirmationWithoutDeleting() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);

        // when
        delete(page, 1);

        // then
        assertThat(html()).contains("Delete Globex?").contains("This can&#039;t be undone.");
        assertThat(page.customers).hasSize(2);
    }

    @Test
    void givenTheDeleteConfirmation_whenConfirmed_thenTheRecordIsDeletedAnnouncedAndTheFocusMovesToNew() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        String create = idOf("sw-crud-new sw-button");
        delete(page, 1);

        // when
        confirmDelete();

        // then
        assertThat(page.log).containsExactly("deleted Globex");
        assertThat(page.customers).hasSize(1);
        assertThat(html()).contains("Deleted Globex.").contains("Wicket.Focus.setFocusOnId('" + create + "')");
    }

    @Test
    void givenACrudWithoutNewAndARecordDeletedMeanwhile_whenItsDeletionIsConfirmed_thenItIsReportedAndTheFocusMovesToTheTable() {
        // given
        CrudPage page = tester.startPage(new CrudPage(true, false, true));
        String table = idOf("sw-table");
        delete(page, 1);
        page.customers.remove(1);

        // when
        confirmDelete();

        // then
        assertThat(page.log).isEmpty();
        assertThat(html()).contains("This entry no longer exists.").contains("Wicket.Focus.setFocusOnId('" + table + "')");
    }

    @Test
    void givenACrudWithoutEditorAndDelete_whenItRenders_thenThereIsNoNewButtonAndNoRowMenu() {
        // given
        CrudPage page = new CrudPage(false, true, false);

        // when
        tester.startPage(page);

        // then
        assertThat(html()).doesNotContain("sw-crud-new").doesNotContain("-actions-");
    }

    @Test
    void givenACrudWithoutEditor_whenANewRecordIsCreated_thenItFails() {
        // given
        CrudPage page = tester.startPage(new CrudPage(false, true, false));

        // when / then
        assertThatThrownBy(() -> page.crud.create(null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void givenAnEditorFactoryUsingAnotherId_whenNewIsPressed_thenItFailsNamingTheId() {
        // given
        var page = new CrudPage();
        page.crud.setEditor((id, model) -> new Label("other"));
        tester.startPage(page);

        // when / then
        assertThatThrownBy(this::openNew)
                .hasStackTraceContaining("The editor must use the id its factory is given (\"content\"), but was \"other\"");
    }

    @Test
    void givenACrudNotYetAdded_whenItsTableAndEditorAreRead_thenTheyAreThere() {
        // given
        var crud = new SwCrud<Customer, String>("crud", List.of(new LambdaColumn<>(Model.of("Name"), Customer::getName)),
                new Customers(new ArrayList<>()), 5);

        // when
        var table = crud.getDataTable().setColumnChooser(true);

        // then
        assertThat(table).isNotNull();
        assertThat(crud.getEditor()).isNotNull();
    }

    @Test
    void givenARenderedCrud_whenItRendersAgain_thenTheRowMenusKeepTheirIdsSoTheFocusCanReturn() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        String trigger = firstRowMenuTrigger();

        // when
        tester.startPage(page);

        // then
        assertThat(trigger).contains("-actions-");
        assertThat(firstRowMenuTrigger()).isEqualTo(trigger);
    }

    @Test
    void givenTheSecondPageAndAnOpenEditor_whenTheCrudIsRefreshed_thenItShowsTheFirstPageAndUpdatesTheRowsAndSummaryButNotTheToolbar() {
        // given
        RefreshPage page = tester.startPage(RefreshPage.class);
        String table = idOf("sw-table");
        String summary = idOf("sw-pagination-summary");
        String dataTable = idOf("sw-data-table");
        page.crud.getDataTable().getTable().setCurrentPage(1);
        edit(page, 0);

        // when
        tester.clickLink("refresh");

        // then
        assertThat(page.crud.getDataTable().getTable().getCurrentPage()).isZero();
        assertThat(html()).contains("<component id=\"" + table + "\"", "<component id=\"" + summary + "\"")
                .doesNotContain("<component id=\"" + dataTable + "\"", "sw-crud-new");
    }

    @Test
    void givenAGermanSession_whenTheCrudRenders_thenNewIsTranslated() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(CrudPage.class);

        // then
        assertThat(html()).contains(">Neu<");
    }

    @Test
    void givenAGermanSession_whenDeleteIsChosen_thenTheConfirmationIsTranslated() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        CrudPage page = tester.startPage(CrudPage.class);

        // when
        delete(page, 1);

        // then
        assertThat(html()).contains("Globex löschen?");
    }

    @Test
    void givenAnOpenDeleteConfirmation_whenThePageIsSerialized_thenItSucceeds() {
        // given
        CrudPage page = tester.startPage(CrudPage.class);
        delete(page, 1);

        // when / then
        assertThatCode(() -> {
            try (var out = new ObjectOutputStream(new ByteArrayOutputStream())) {
                out.writeObject(tester.getLastRenderedPage());
            }
        }).doesNotThrowAnyException();
    }
}

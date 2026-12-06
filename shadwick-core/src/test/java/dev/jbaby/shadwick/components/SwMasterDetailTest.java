package dev.jbaby.shadwick.components;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.Model;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** A list beside the selected item's details: selecting, going back, the one-pane switch and plain links. */
class SwMasterDetailTest {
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

    private TagTester root() {
        return tester.getTagByWicketId("customers");
    }

    private void selectOverAjax(int item) {
        tester.clickLink("customers:master:items:" + item + ":link");
    }

    private void selectWithoutJavaScript(int item) {
        tester.clickLink("customers:master:items:" + item + ":plain");
    }

    private void backOverAjax() {
        tester.clickLink("customers:detailArea:back");
    }

    private void backWithoutJavaScript() {
        tester.clickLink("customers:detailArea:back", false);
    }

    public static class MasterDetailPage extends WebPage implements IMarkupResourceStreamProvider {
        public final SwMasterDetail<String> customers = new SwMasterDetail<>("customers", new Model<>());

        public MasterDetailPage() {
            add(customers);
            customers.setMaster(id -> {
                Fragment list = new Fragment(id, "list", this);
                list.add(new ListView<>("items", List.of("ACME", "Globex")) {
                    @Override
                    protected void populateItem(ListItem<String> item) {
                        item.add(new AjaxLink<Void>("link") {
                            @Override
                            public void onClick(AjaxRequestTarget target) {
                                customers.select(target, item.getModelObject());
                            }
                        }.setBody(item.getModel()));
                        // The same choice without JavaScript
                        item.add(new Link<Void>("plain") {
                            @Override
                            public void onClick() {
                                customers.select(item.getModelObject());
                            }
                        }.setBody(item.getModel()));
                    }
                });
                return list;
            });
            customers.setDetail((id, customer) -> new Label(id, () -> "Details of " + customer.getObject()));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='customers'></div>"
                    + "<wicket:fragment wicket:id='list'><ul><li wicket:id='items'><a wicket:id='link'></a><a wicket:id='plain'></a></li></ul></wicket:fragment>"
                    + "</body></html>");
        }
    }

    @Test
    void whenThePageRenders_thenTheListIsShownWithAPromptForTheDetails() {
        // when
        tester.startPage(MasterDetailPage.class);

        // then
        assertThat(root().getAttribute("class")).isEqualTo("sw-master-detail");
        assertThat(root().getAttribute("data-showing")).isEqualTo("master");
        assertThat(html()).contains("Select an item to see its details.");
    }

    @Test
    void givenTheList_whenAnItemIsSelectedOverAjax_thenItIsTheSelection() {
        // given
        MasterDetailPage page = tester.startPage(MasterDetailPage.class);

        // when
        selectOverAjax(1);

        // then
        assertThat(page.customers.getSelection().getObject()).isEqualTo("Globex");
        assertThat(page.customers.isSelected("Globex")).isTrue();
    }

    @Test
    void givenTheList_whenAnItemIsSelectedOverAjax_thenOnlyTheDetailIsRenderedAndThePaneSwitchesToIt() {
        // given
        tester.startPage(MasterDetailPage.class);
        String id = root().getAttribute("id");

        // when
        selectOverAjax(1);

        // then
        assertThat(html()).contains("Details of Globex")
                .contains("Shadwick.masterDetail(\"" + id + "\",\"detail\")")
                .doesNotContain("wicket:id=\"items\"");
    }

    @Test
    void givenASelectedItem_whenBackIsClickedOverAjax_thenThePaneSwitchesToTheListAndTheSelectionStays() {
        // given
        MasterDetailPage page = tester.startPage(MasterDetailPage.class);
        String id = root().getAttribute("id");
        selectOverAjax(1);

        // when
        backOverAjax();

        // then
        assertThat(html()).contains("Shadwick.masterDetail(\"" + id + "\",\"master\")");
        assertThat(page.customers.getSelection().getObject()).isEqualTo("Globex");
    }

    @Test
    void givenTheList_whenAnItemIsSelectedWithoutJavaScript_thenThePageShowsItsDetails() {
        // given
        MasterDetailPage page = tester.startPage(MasterDetailPage.class);

        // when
        selectWithoutJavaScript(0);

        // then
        assertThat(page.customers.getSelection().getObject()).isEqualTo("ACME");
        assertThat(root().getAttribute("data-showing")).isEqualTo("detail");
        assertThat(html()).contains("Details of ACME");
    }

    @Test
    void givenASelectedItem_whenBackIsClickedWithoutJavaScript_thenThePageShowsTheListAndKeepsTheDetails() {
        // given
        tester.startPage(MasterDetailPage.class);
        selectWithoutJavaScript(0);

        // when
        backWithoutJavaScript();

        // then
        assertThat(root().getAttribute("data-showing")).isEqualTo("master");
        assertThat(html()).contains("Details of ACME");
    }

    @Test
    void givenASelectionSetThroughTheModel_whenThePageRenders_thenItShowsItsDetails() {
        // given
        MasterDetailPage page = new MasterDetailPage();
        page.customers.getSelection().setObject("Globex");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("Details of Globex");
    }

    @Test
    void givenAMasterDetail_whenItsMasterFactoryReturnsAnotherId_thenItIsRefused() {
        // given
        SwMasterDetail<String> md = new SwMasterDetail<>("md", new Model<>());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> md.setMaster(id -> new Label("other")));
    }

    @Test
    void givenASelection_whenTheDetailFactoryReturnsAnotherId_thenItIsRefused() {
        // given
        SwMasterDetail<String> md = new SwMasterDetail<>("md", new Model<>("x"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> md.setDetail((id, item) -> new Label("other")));
    }

    @Test
    void givenAGermanSession_whenThePageRenders_thenTheBackLabelAndThePromptAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(MasterDetailPage.class);

        // then
        assertThat(html()).contains("Zurück", "Wählen Sie einen Eintrag");
    }

    @Test
    void givenARenderedPage_whenItIsSerialized_thenItSerializes() throws Exception {
        // given
        tester.startPage(MasterDetailPage.class);
        var bytes = new ByteArrayOutputStream();

        // when
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(tester.getLastRenderedPage());
        }

        // then
        assertThat(bytes.size()).isPositive();
    }
}

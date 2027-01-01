package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.AttachmentControlBehavior;
import dev.jbaby.shadwick.behaviors.AttachmentGroupBehavior;
import dev.jbaby.shadwick.behaviors.AvatarGroupBehavior;
import dev.jbaby.shadwick.behaviors.ButtonGroupBehavior;
import dev.jbaby.shadwick.behaviors.ComboboxBehavior;
import dev.jbaby.shadwick.behaviors.MeterBehavior;
import dev.jbaby.shadwick.behaviors.PaginationBehavior;
import dev.jbaby.shadwick.behaviors.ProgressBehavior;
import dev.jbaby.shadwick.behaviors.SidebarActionBehavior;
import dev.jbaby.shadwick.behaviors.TooltipBehavior;
import dev.jbaby.shadwick.components.chart.ChartReference;
import dev.jbaby.shadwick.components.chart.ChartSeries;
import dev.jbaby.shadwick.components.chart.HeatmapColumn;
import dev.jbaby.shadwick.components.chart.RadarSeries;
import dev.jbaby.shadwick.components.chart.ScatterSeries;
import dev.jbaby.shadwick.components.chart.SwCalendarHeatmap;
import dev.jbaby.shadwick.components.chart.SwChart;
import dev.jbaby.shadwick.components.chart.SwDonutChart;
import dev.jbaby.shadwick.components.chart.SwHeatmapChart;
import dev.jbaby.shadwick.components.chart.SwRadarChart;
import dev.jbaby.shadwick.components.chart.SwRadialChart;
import dev.jbaby.shadwick.components.chart.SwScatterChart;
import dev.jbaby.shadwick.components.form.DateRange;
import dev.jbaby.shadwick.components.form.SwCombobox;
import dev.jbaby.shadwick.components.form.SwDatePicker;
import dev.jbaby.shadwick.components.form.SwDateRangePicker;
import dev.jbaby.shadwick.components.form.SwDropdownChoice;
import dev.jbaby.shadwick.components.form.SwFileDropzone;
import dev.jbaby.shadwick.components.form.SwSelect;
import dev.jbaby.shadwick.components.form.SwTagInput;
import dev.jbaby.shadwick.components.form.SwTextField;
import dev.jbaby.shadwick.components.table.SwEditableColumn;
import dev.jbaby.shadwick.components.table.SwNumberColumn;
import dev.jbaby.shadwick.util.SerializableSupplier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.extensions.markup.html.repeater.util.SortableDataProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.markup.repeater.data.DataView;
import org.apache.wicket.markup.repeater.data.ListDataProvider;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.resource.loader.IStringResourceLoader;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A {@code ResourceModel} finds its text only for the component that shows it, as the text may be worded in the
 * properties of the component's page. So every text a component or behavior takes is read for that component.
 */
class TranslatedTextsTest {

    private record Row(String name, Integer value) implements Serializable {}

    private static final Row ADA = new Row("Ada", 3);
    private static final IModel<List<Row>> ROWS = Model.ofList(List.of(ADA, new Row("Grace", 5), new Row("Alan", 4)));

    /** One component with texts under these keys. */
    private record Subject(String name, String tag, SerializableSupplier<Component> component, String... keys) {
        @Override public String toString() { return name; }
    }

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        Shadwick.install(tester.getApplication());
        tester.getApplication().getResourceSettings().getStringResourceLoaders().add(0, new PageTexts());
        tester.getSession().setLocale(Locale.ENGLISH);
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** The texts of the page's properties, such as "my.title in en": only a component finds them. */
    private static final class PageTexts implements IStringResourceLoader {
        @Override public String loadStringResource(Class<?> type, String key, Locale locale, String style, String variation) { return null; }
        @Override public String loadStringResource(Component component, String key, Locale locale, String style, String variation) {
            return component != null && key.startsWith("my.") ? key + " in " + component.getLocale().getLanguage() : null;
        }
    }

    private static IModel<String> text(String key) { return new ResourceModel("my." + key); }

    private void show(Component component, String tag) {
        tester.startComponentInPage(component, Markup.of("<" + tag + " wicket:id='c'></" + tag + ">"));
    }

    private static Component on(Behavior behavior) { return new WebMarkupContainer("c").add(behavior); }

    static Stream<Subject> componentsWithTexts() {
        return Stream.of(
                new Subject("sidebar", "nav", () -> new SwSidebar("c", Model.ofList(List.of(
                        MenuItem.of(text("link"), "/a").withBadge(new ResourceModel("my.badge")).withBadgeLabel(text("badgeLabel")),
                        MenuItem.submenu(text("submenu"), MenuItem.of(text("child"), "/b")),
                        MenuItem.of(text("parent"), "/c").withChildren(MenuItem.of(text("nested"), "/d")),
                        MenuItem.group(text("group"), MenuItem.of(text("member"), "/e"))))).setLabel(text("label")),
                        "label", "link", "badge", "badgeLabel", "submenu", "child", "parent", "nested", "group", "member"),
                new Subject("user menu", "div", () -> {
                    SwUserMenu menu = new SwUserMenu("c", text("name")).setDetail(text("detail"));
                    menu.addLink(text("account"), "/account");
                    return menu;
                }, "name", "detail", "account"),
                new Subject("breadcrumb", "nav", () -> SwBreadcrumb.of("c", Model.ofList(List.of("Home")),
                        (item, level) -> item.add(new WebMarkupContainer("link").add(new Label("label", level))))
                        .setCurrent(text("current")).setLabel(text("label")), "current", "label"),
                new Subject("mode toggle", "div", () -> new SwModeToggle("c").setLabel(text("label")), "label"),
                new Subject("dialog", "div", () -> new SwDialog("c", text("title")).setDescription(text("description"))
                        .setCancelLabel(text("cancel")).setConfirmLabel(text("confirm")).setTrigger(text("trigger"))
                        .setContent(new Label(SwDialog.CONTENT_ID, "Body")), "title", "description", "trigger"),
                new Subject("popover named by its trigger", "div", () -> new SwPopover("c", text("trigger"),
                        id -> new Label(id, "Body")), "trigger"),
                new Subject("popover", "div", () -> new SwPopover("c", text("trigger"), id -> new Label(id, "Body"))
                        .setTitle(text("title")).setDescription(text("description")), "trigger", "title", "description"),
                new Subject("stat card", "article", () -> new SwStatCard("c", text("label"), Model.of(3)).setHint(text("hint")), "label", "hint"),
                new Subject("load more list", "div", () -> new SwLoadMoreList<>("c", new ListDataProvider<>(List.of(1, 2)), 5,
                        (id, model) -> new Label(id, model)).setLabel(text("label")), "label"),
                new Subject("icon", "svg", () -> new SwIcon("c", "house").setLabel(text("label")), "label"),
                new Subject("radial progress", "div", () -> new SwRadialProgress("c", 30).setText(text("text")).setLabel(text("label")), "text", "label"),
                new Subject("lazy load panel", "div", () -> new SwLazyLoadPanel<Label>("c") {
                    @Override public Label getLazyLoadComponent(String id) { return new Label(id, "Ready"); }
                }.setLoadingLabel(text("loading")), "loading"),
                new Subject("steps", "div", () -> new SwSteps("c", List.of("Address", "Payment"), Model.of(1)).setLabel(text("label")), "label"),
                new Subject("wizard", "div", () -> new SwWizard("c") {
                    @Override protected void onFinish(AjaxRequestTarget target) { }
                }.addStep(text("first"), id -> new Label(id, "Form"))
                        .addStep(text("second"), id -> new Label(id, "More")), "first", "second"),
                new Subject("paging navigator", "div", () -> {
                    DataView<Integer> numbers = new DataView<>("numbers", new ListDataProvider<>(List.of(1, 2, 3)), 1) {
                        @Override protected void populateItem(Item<Integer> item) { }
                    };
                    return new SwPagingNavigator("c", numbers).setLabel(text("label"));
                }, "label"),
                new Subject("filter", "div", () -> new SwFilter<>("c", Model.of("A"), Model.ofList(List.of("A", "B"))).setLabel(text("label")), "label"),
                new Subject("link filter", "div", () -> new SwLinkFilter<>("c", Model.ofList(List.of("A", "B")), "show").setLabel(text("label")), "label"),
                new Subject("login form", "div", () -> new SwLoginForm("c").setSignInUrl("/login").setUsernameLabel(text("username")), "username"),
                new Subject("avatar", "span", () -> new SwAvatar("c", null, text("initials"), SwAvatar.Size.DEFAULT).setLabel(text("label")), "initials", "label"),
                new Subject("attachment", "div", () -> new SwAttachment("c", text("title")).setDescription(text("description"))
                        .setImageUrl("/a.png").setImageAlt(text("alt")).setLink(Model.of("/a"), text("link")), "title", "description", "alt", "link"),
                new Subject("collapsible", "details", () -> new SwCollapsible("c", text("label")).setContent("Body"), "label"),
                new Subject("item", "div", () -> new SwItem("c", text("title")).setDescription(text("description"))
                        .addAction(text("action"), target -> { }), "title", "description", "action"),
                new Subject("message list", "div", () -> new SwMessageList<>("c", ROWS, Row::name, Row::name, row -> LocalDateTime.of(2026, 1, 1, 9, 0))
                        .setPending(Model.of(true)).setPendingAuthor(text("author")), "author"),
                new Subject("text field", "div", () -> new SwTextField<String>("c", text("label"), Model.of(), text("description"))
                        .setPlaceholder(text("placeholder")), "label", "description", "placeholder"),
                new Subject("dropdown choice", "div", () -> new SwDropdownChoice<String>("c", text("label"), Model.of(), Model.ofList(List.of("A")))
                        .setPlaceholder(text("placeholder")), "label", "placeholder"),
                new Subject("select", "div", () -> new SwSelect<String>("c", text("label"), Model.of(), Model.ofList(List.of("A")))
                        .setPlaceholder(text("placeholder")), "label", "placeholder"),
                new Subject("combobox", "div", () -> new SwCombobox<String>("c", "Choice", Model.of(), Model.ofList(List.of("A")))
                        .setPlaceholder(text("placeholder")).setEmpty(text("empty")), "placeholder", "empty"),
                new Subject("date picker", "div", () -> new SwDatePicker("c", text("label"), Model.of((LocalDate) null))
                        .setPlaceholder(text("placeholder")), "label", "placeholder"),
                new Subject("date range picker", "div", () -> new SwDateRangePicker("c", text("label"), Model.of((DateRange) null))
                        .setPlaceholder(text("placeholder")), "label", "placeholder"),
                new Subject("file dropzone", "div", () -> new SwFileDropzone("c", "Documents", Model.ofList(new ArrayList<>()))
                        .setTitle(text("title")).setBrowseLabel(text("browse")), "title", "browse"),
                new Subject("tag input", "div", () -> new SwTagInput("c", Model.ofList(new ArrayList<>()))
                        .setPlaceholder(text("placeholder")), "placeholder"),
                new Subject("chart", "div", () -> new SwChart<>("c", ROWS, Row::name).setTitle(text("title")).setCategoryHeader(text("category"))
                        .addSeries(ChartSeries.bar(text("series"), Row::value)).addReference(ChartReference.line(text("goal"), Model.of(4))),
                        "title", "category", "series", "goal"),
                new Subject("donut chart", "div", () -> new SwDonutChart<>("c", ROWS, Row::name, Row::value).setTitle(text("title"))
                        .setCategoryHeader(text("category")).setValueHeader(text("value")).setTotalLabel(text("total")), "title", "category", "value", "total"),
                new Subject("heatmap", "div", () -> new SwHeatmapChart<>("c", ROWS, Row::name).setTitle(text("title")).setRowHeader(text("row"))
                        .setValueHeader(text("value")).addColumn(HeatmapColumn.of(text("column"), Row::value)), "title", "row", "column"),
                new Subject("radar chart", "div", () -> new SwRadarChart<>("c", ROWS, Row::name).setTitle(text("title")).setCategoryHeader(text("category"))
                        .addSeries(RadarSeries.of(text("series"), Row::value)), "title", "category", "series"),
                new Subject("radial chart", "div", () -> new SwRadialChart<>("c", ROWS, Row::name, Row::value).setTitle(text("title"))
                        .setCategoryHeader(text("category")).setValueHeader(text("value")), "title", "category", "value"),
                new Subject("scatter chart", "div", () -> new SwScatterChart("c").setTitle(text("title")).setXLabel(text("x")).setYLabel(text("y"))
                        .setPointHeader(text("point")).addSeries(ScatterSeries.of(text("series"), ROWS, Row::name, Row::value, Row::value)),
                        "title", "x", "y", "point", "series"),
                new Subject("calendar heatmap", "div", () -> new SwCalendarHeatmap<>("c", ROWS, row -> LocalDate.of(2026, 1, row.value()), Row::value)
                        .setTitle(text("title")).setValueHeader(text("value")), "title", "value"),
                new Subject("tooltip", "button", () -> on(new TooltipBehavior(text("label"))), "label"),
                new Subject("pagination", "nav", () -> on(new PaginationBehavior().setLabel(text("label"))), "label"),
                new Subject("progress", "progress", () -> on(new ProgressBehavior().setLabel(text("label"))), "label"),
                new Subject("meter", "meter", () -> on(new MeterBehavior().setLabel(text("label"))), "label"),
                new Subject("button group", "div", () -> on(new ButtonGroupBehavior().setLabel(text("label"))), "label"),
                new Subject("avatar group", "div", () -> on(new AvatarGroupBehavior().setLabel(text("label"))), "label"),
                new Subject("attachment group", "div", () -> on(new AttachmentGroupBehavior().setLabel(text("label"))), "label"),
                new Subject("attachment control", "button", () -> on(new AttachmentControlBehavior(AttachmentControlBehavior.Kind.ACTION)
                        .setLabel(text("label"))), "label"),
                new Subject("sidebar action", "button", () -> on(new SidebarActionBehavior(SidebarActionBehavior.Kind.MENU)
                        .setLabel(text("label"))), "label"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("componentsWithTexts")
    void givenTextsInThePagesProperties_whenTheComponentRenders_thenItShowsThem(Subject subject) {
        // given
        Component component = subject.component().get();

        // when
        show(component, subject.tag());

        // then
        for (String key : subject.keys()) assertThat(tester.getLastResponseAsString()).contains("my." + key + " in en");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("componentsWithTexts")
    void givenARenderedComponent_whenTheLanguageChanges_thenItsTextsFollow(Subject subject) {
        // given
        show(subject.component().get(), subject.tag());
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(tester.getLastResponseAsString()).doesNotContain(" in en");
        for (String key : subject.keys()) assertThat(tester.getLastResponseAsString()).contains("my." + key + " in de");
    }

    @Test
    void givenAFormWithAnError_whenItsErrorSummaryRenders_thenItShowsTheTitleFromThePagesProperties() {
        // given
        Form<Void> form = new Form<>("c");
        form.add(new SwFormErrors("errors", form).setTitle(text("title")));
        form.error("Not yet");

        // when
        tester.startComponentInPage(form, Markup.of("<form wicket:id='c'><div wicket:id='errors'></div></form>"));

        // then
        assertThat(tester.getLastResponseAsString()).contains("my.title in en", "Not yet");
    }

    /** People with a name and an editable age; the headers come from the page's properties. */
    private static SwDataTable<Row, String> people() {
        SortableDataProvider<Row, String> provider = new SortableDataProvider<>() {
            @Override public Iterator<Row> iterator(long first, long count) { return List.of(ADA).iterator(); }
            @Override public long size() { return 1; }
            @Override public IModel<Row> model(Row row) { return Model.of(row); }
        };
        return new SwDataTable<>("c", List.of(new SwNumberColumn<Row, String>(text("value"), Row::value),
                new SwEditableColumn<Row, String, String>(text("name"), Row::name, (row, name) -> { })), provider, 5)
                .setRowKey(Row::name).setLabel(text("label")).setCaption(text("caption")).setColumnChooser(true).setCsvExport("people.csv");
    }

    @Test
    void givenATableWithTextsInThePagesProperties_whenItRenders_thenItShowsThem() {
        // given
        SwDataTable<Row, String> table = people();

        // when
        show(table, "div");

        // then
        assertThat(tester.getLastResponseAsString()).contains("my.label in en", "my.caption in en", "my.value in en", "Edit my.name in en: Ada");
    }

    @Test
    void givenATableWithHeadersInThePagesProperties_whenItIsExportedAsCsv_thenTheFileHasThem() {
        // given
        show(people(), "div");

        // when
        tester.clickLink("c:tools:export", false);

        // then
        assertThat(tester.getLastResponseAsString()).contains("my.value in en,my.name in en");
    }
}

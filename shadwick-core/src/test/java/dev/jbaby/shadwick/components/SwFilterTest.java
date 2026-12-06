package dev.jbaby.shadwick.components;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SwFilterTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    /** A status filter above what it shows, optionally inside a page's form. */
    public static class FilterPage extends WebPage implements IMarkupResourceStreamProvider {

        public final Model<String> status = Model.of("open");
        public final List<String> statuses = new ArrayList<>(List.of("open", "paid", "overdue"));
        public final SwFilter<String> filter;
        public int changes;
        private final boolean nested;

        public FilterPage(boolean nested) {
            this.nested = nested;
            Label shown = new Label("shown", status);
            shown.setOutputMarkupId(true);
            add(shown);

            filter = SwFilter.onChange("status", status, Model.ofList(statuses), target -> {
                changes++;
                target.add(shown);
            });
            filter.setChoiceRenderer(new ChoiceRenderer<String>() {
                @Override
                public Object getDisplayValue(String status) {
                    return status.substring(0, 1).toUpperCase(Locale.ROOT) + status.substring(1);
                }

                @Override
                public String getIdValue(String status, int index) {
                    return status;
                }
            });
            if (nested) {
                Form<Void> outer = new Form<>("outer");
                add(outer);
                outer.add(filter);
            } else {
                add(filter);
            }
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            String filterTag = "<div wicket:id='status'></div>";
            return new StringResourceStream("<html><body>"
                    + (nested ? "<form wicket:id='outer'>" + filterTag + "</form>" : filterTag)
                    + "<span wicket:id='shown'></span></body></html>");
        }
    }

    /** Clicks a chip, as the browser sends it: the input set to the chip's value. */
    private void choose(SwFilter<?> filter, String value) {
        String path = filter.getPageRelativePath() + ":form:choice";
        FormComponent<?> choice = (FormComponent<?>) tester.getComponentFromLastRenderedPage(path);
        tester.getRequest().getPostParameters().setParameterValue(choice.getInputName(), value);
        tester.executeAjaxEvent(path, "change");
    }

    private List<TagTester> chips() {
        return TagTester.createTagsByAttribute(tester.getLastResponseAsString(), "class", "sw-toggle sw-toggle-group-item", false);
    }

    private List<String> texts() {
        return chips().stream().map(chip -> chip.getValue().replaceAll("<[^>]+>", "").trim()).toList();
    }

    private List<String> values() {
        return chips().stream().map(chip -> chip.getChild("type", "radio").getAttribute("value")).toList();
    }

    private List<String> checked() {
        return chips().stream().map(chip -> chip.getChild("type", "radio").getAttribute("checked")).toList();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester group() {
        return tester.getTagByWicketId("choice");
    }

    /** The status page with an "All" chip first and no status chosen. */
    private static FilterPage withAll() {
        FilterPage page = new FilterPage(false);
        page.filter.setNullValid(true);
        page.status.setObject(null);
        return page;
    }

    /** The status page with "All" and counts: 1,203 in all, 1,200 open, 3 paid, none for overdue; calls counted. */
    private static FilterPage withCounts(AtomicInteger calls) {
        Map<String, Integer> counts = new HashMap<>(Map.of("open", 1200, "paid", 3));
        FilterPage page = new FilterPage(false);
        page.filter.setNullValid(true).setCount(status -> {
            calls.incrementAndGet();
            return status == null ? Integer.valueOf(1203) : counts.get(status);
        });
        return page;
    }

    private static IModel<List<String>> counting(List<String> statuses, AtomicInteger reads) {
        return () -> {
            reads.incrementAndGet();
            return statuses;
        };
    }

    /** A filter inside an order's CompoundPropertyModel, without a model of its own. */
    private static WebMarkupContainer orderForm(Order order) {
        WebMarkupContainer form = new WebMarkupContainer("order", new CompoundPropertyModel<>(order));
        form.add(new SwFilter<String>("status", null, Model.ofList(List.of("open", "paid"))));
        return form;
    }

    private void renderOrderForm(WebMarkupContainer form) {
        tester.startComponentInPage(form, Markup.of("<div wicket:id='order'><div wicket:id='status'></div></div>"));
    }

    private static FilterChips<String> countingChips(AtomicInteger calls) {
        FilterChips<String> chips = new FilterChips<>(new WebMarkupContainer("status"), "SwFilter", Model.ofList(List.of("open")));
        chips.setCount(status -> {
            calls.incrementAndGet();
            return null;
        });
        return chips;
    }

    /** A value without equals(), loaded again for each request, as an entity often is. */
    public static class Category implements Serializable {

        private final String code;

        public Category(String code) {
            this.code = code;
        }

        public String getCode() {
            return code;
        }
    }

    /** An order whose status a filter edits through the form's CompoundPropertyModel. */
    public static class Order implements Serializable {

        private String status = "open";

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    @Test
    void givenAStatusFilter_whenItRenders_thenTheChoicesAreChipsWithTheChosenOneChecked() {
        // given
        FilterPage page = new FilterPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(texts()).containsExactly("Open", "Paid", "Overdue");
        assertThat(values()).containsExactly("open", "paid", "overdue");
        assertThat(checked()).containsExactly("checked", null, null);
    }

    @Test
    void givenAFilterWithoutLabel_whenItRenders_thenTheChipsAreInARadioGroupDivNamedByTheId() {
        // given
        FilterPage page = new FilterPage(false);

        // when
        tester.startPage(page);

        // then
        assertThat(group().getName()).isEqualTo("div");
        assertThat(group().getAttribute("role")).isEqualTo("radiogroup");
        assertThat(group().getAttribute("aria-label")).isEqualTo("status");
    }

    @Test
    void whenAFilterRenders_thenAnApplyButtonSubmitsTheChoiceWithoutJavaScript() {
        // when
        tester.startPage(new FilterPage(false));

        // then
        assertThat(html()).contains("<noscript><button", "Apply");
    }

    @Test
    void givenAStatusFilter_whenAChipIsChosen_thenTheModelIsSetAndOnChangeUpdatesThePage() {
        // given
        FilterPage page = tester.startPage(new FilterPage(false));
        String shown = tester.getTagByWicketId("shown").getAttribute("id");

        // when
        choose(page.filter, "overdue");

        // then
        assertThat(page.status.getObject()).isEqualTo("overdue");
        assertThat(page.changes).isEqualTo(1);
        assertThat(html()).contains("<component id=\"" + shown + "\"");
    }

    @Test
    void givenAStatusFilter_whenAChipIsChosen_thenTheFilterIsNotRenderedAgainSoTheChipKeepsTheFocus() {
        // given
        FilterPage page = tester.startPage(new FilterPage(false));

        // when
        choose(page.filter, "overdue");

        // then
        assertThat(html()).doesNotContain("sw-toggle-group-item");
    }

    @Test
    void givenAnotherStatusAddedFirstSinceTheRender_whenPaidIsChosen_thenPaidIsSet() {
        // given
        FilterPage page = tester.startPage(new FilterPage(false));
        page.statuses.add(0, "cancelled");

        // when
        choose(page.filter, "paid");

        // then
        assertThat(page.status.getObject()).isEqualTo("paid");
    }

    @Test
    void givenAllAndNoStatus_whenTheFilterRenders_thenAFirstChipAllWithoutValueIsChecked() {
        // given
        FilterPage page = withAll();

        // when
        tester.startPage(page);

        // then
        assertThat(texts()).containsExactly("All", "Open", "Paid", "Overdue");
        assertThat(values().get(0)).isEmpty();
        assertThat(checked().get(0)).isEqualTo("checked");
    }

    @Test
    void givenAll_whenAStatusIsChosen_thenItIsSet() {
        // given
        FilterPage page = tester.startPage(withAll());

        // when
        choose(page.filter, "open");

        // then
        assertThat(page.status.getObject()).isEqualTo("open");
    }

    @Test
    void givenAllAndAChosenStatus_whenAllIsChosen_thenNoStatusIsSetAndOnChangeRanForBoth() {
        // given
        FilterPage page = tester.startPage(withAll());
        choose(page.filter, "open");

        // when
        choose(page.filter, "");

        // then
        assertThat(page.status.getObject()).isNull();
        assertThat(page.changes).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no-such-status"})
    void givenNoAll_whenNoValueOrAnUnknownOneIsSent_thenTheStatusStaysAndOnChangeDoesntRun(String value) {
        // given
        FilterPage page = tester.startPage(new FilterPage(false));

        // when
        choose(page.filter, value);

        // then
        assertThat(page.status.getObject()).isEqualTo("open");
        assertThat(page.changes).isZero();
    }

    @Test
    void givenAFilterInsideAPagesForm_whenAChipIsChosen_thenTheModelIsSetAndOnChangeRuns() {
        // given
        FilterPage page = tester.startPage(new FilterPage(true));

        // when
        choose(page.filter, "paid");

        // then
        assertThat(page.status.getObject()).isEqualTo("paid");
        assertThat(page.changes).isEqualTo(1);
    }

    @Test
    void givenAChoicesModel_whenTheFilterRenders_thenItIsReadOnce() {
        // given
        AtomicInteger reads = new AtomicInteger();
        SwFilter<String> filter = new SwFilter<>("status", Model.of("open"), counting(List.of("open", "paid"), reads));

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(reads).hasValue(1);
    }

    @Test
    void givenARenderedFilterWhoseChoicesGrew_whenItRendersAgain_thenItShowsTheNewChoice() {
        // given
        List<String> statuses = new ArrayList<>(List.of("open", "paid"));
        SwFilter<String> filter = new SwFilter<>("status", Model.of("open"), counting(statuses, new AtomicInteger()));
        tester.startComponentInPage(filter);
        statuses.add("overdue");

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(chips()).hasSize(3);
    }

    @Test
    void givenNullAmongTheChoices_whenTheFilterRenders_thenItIsLeftOut() {
        // given
        SwFilter<String> filter = new SwFilter<>("status", Model.of("open"), Model.ofList(Arrays.asList(null, "open", "paid")));

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(texts()).containsExactly("open", "paid");
    }

    @Test
    void givenValuesWithoutEqualsLoadedAgain_whenTheFilterRenders_thenTheChosenOneIsCheckedByItsId() {
        // given
        SwFilter<Category> filter = new SwFilter<>("category", Model.of(new Category("books")),
                (IModel<List<Category>>) () -> List.of(new Category("music"), new Category("books")));
        filter.setChoiceRenderer(new ChoiceRenderer<>("code", "code"));

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(checked()).containsExactly(null, "checked");
    }

    @Test
    void givenNoModelInsideACompoundPropertyModel_whenTheFilterRenders_thenThePropertysValueIsChecked() {
        // given
        WebMarkupContainer form = orderForm(new Order());

        // when
        renderOrderForm(form);

        // then
        assertThat(checked()).containsExactly("checked", null);
    }

    @Test
    void givenNoModelInsideACompoundPropertyModel_whenAChipIsChosen_thenThePropertyIsSet() {
        // given
        Order order = new Order();
        WebMarkupContainer form = orderForm(order);
        renderOrderForm(form);

        // when
        choose((SwFilter<?>) form.get("status"), "paid");

        // then
        assertThat(order.getStatus()).isEqualTo("paid");
    }

    @Test
    void givenALabel_whenTheFilterRenders_thenItNamesTheGroup() {
        // given
        FilterPage page = new FilterPage(false);
        page.filter.setLabel(Model.of("Status"));

        // when
        tester.startPage(page);

        // then
        assertThat(group().getAttribute("aria-label")).isEqualTo("Status");
    }

    @Test
    void givenAGermanSession_whenAFilterWithAllRenders_thenAllIsTranslated() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(withAll());

        // then
        assertThat(texts().get(0)).isEqualTo("Alle");
    }

    @Test
    void givenAResourceModelLabel_whenTheFilterRenders_thenItIsLookedUpForTheFilter() {
        // given
        FilterPage page = new FilterPage(false);
        page.filter.setLabel(new ResourceModel("orders.status"));

        // when
        tester.startPage(page);

        // then
        assertThat(group().getAttribute("aria-label")).isEqualTo("Order status");
    }

    @Test
    void givenNoJavaScript_whenAChipIsAppliedWithApply_thenTheModelIsSetWithoutOnChangeAndThePageShowsTheChoice() {
        // given
        FilterPage page = tester.startPage(new FilterPage(false));
        var form = tester.newFormTester("status:form");
        form.select("choice", 1);

        // when
        form.submit("apply");

        // then
        assertThat(page.status.getObject()).isEqualTo("paid");
        assertThat(page.changes).isZero();
        assertThat(checked()).containsExactly(null, "checked", null);
    }

    @Test
    void givenAChoiceWithMarkupCharacters_whenTheFilterRenders_thenItIsEscaped() {
        // given
        SwFilter<String> filter = new SwFilter<>("status", Model.of("<b>"), Model.ofList(List.of("<b>", "plain")));

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(html()).contains("&lt;b&gt;").doesNotContain("<b>").doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void whenAFilterRenders_thenItsChipsAreOutlineTogglesInAToggleGroup() {
        // when
        tester.startComponentInPage(new SwFilter<>("status", Model.of("open"), Model.ofList(List.of("open", "paid"))));

        // then
        assertThat(group().getAttribute("class")).contains("sw-toggle-group");
        assertThat(chips()).allSatisfy(chip -> assertThat(chip.getAttribute("data-variant")).isEqualTo("outline"));
    }

    @Test
    void givenCounts_whenTheFilterRenders_thenEachChipsLabelEndsInItsFormattedCountAndNullHasNone() {
        // given
        FilterPage page = withCounts(new AtomicInteger());

        // when
        tester.startPage(page);

        // then
        assertThat(texts()).containsExactly("All 1,203", "Open 1,200", "Paid 3", "Overdue");
        assertThat(html()).contains("Open <span class=\"sw-filter-count\">1,200</span></label>");
    }

    @Test
    void givenCounts_whenTheFilterRenders_thenEachIsAskedOnce() {
        // given
        AtomicInteger calls = new AtomicInteger();
        FilterPage page = withCounts(calls);

        // when
        tester.startPage(page);

        // then
        assertThat(calls).hasValue(4);
    }

    @Test
    void givenARenderedFilterWithCountsAndAGermanSession_whenItRendersAgain_thenTheCountsAreAskedAgainAndFormattedInGerman() {
        // given
        AtomicInteger calls = new AtomicInteger();
        FilterPage page = withCounts(calls);
        tester.startPage(page);
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startPage(page);

        // then
        assertThat(texts()).contains("Alle 1.203");
        assertThat(calls).hasValue(8);
    }

    @Test
    void givenAChoiceWithMarkupCharactersAndACount_whenTheFilterRenders_thenTheTextIsEscapedNextToTheCount() {
        // given
        SwFilter<String> filter = new SwFilter<>("status", Model.of("<b>"), Model.ofList(List.of("<b>"))).setCount(status -> 2);

        // when
        tester.startComponentInPage(filter);

        // then
        assertThat(html()).contains("&lt;b&gt; <span class=\"sw-filter-count\">2</span>").doesNotContain("<b>");
    }

    @Test
    void givenACountWithoutValue_whenItIsAskedTwiceInARequest_thenItIsComputedOnce() {
        // given
        AtomicInteger calls = new AtomicInteger();
        FilterChips<String> chips = countingChips(calls);

        // when
        String first = chips.count("open");
        String second = chips.count("open");

        // then
        assertThat(first).isNull();
        assertThat(second).isNull();
        assertThat(calls).hasValue(1);
    }

    @Test
    void givenACountAskedInARequest_whenItIsAskedAfterTheDetach_thenItIsComputedAgain() {
        // given
        AtomicInteger calls = new AtomicInteger();
        FilterChips<String> chips = countingChips(calls);
        chips.count("open");
        chips.detach();

        // when
        chips.count("open");

        // then
        assertThat(calls).hasValue(2);
    }
}

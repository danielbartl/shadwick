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

    @Test
    void theChoicesAreChipsWithTheChosenOneChecked() {
        tester.startPage(new FilterPage(false));

        assertThat(texts()).containsExactly("Open", "Paid", "Overdue");
        assertThat(values()).containsExactly("open", "paid", "overdue");
        assertThat(checked()).containsExactly("checked", null, null);
        TagTester group = tester.getTagByWicketId("choice");
        // A radio group, as SwToggleChoice's: a fieldset would bring its border and padding where no reset removes them
        assertThat(group.getName()).isEqualTo("div");
        assertThat(group.getAttribute("role")).isEqualTo("radiogroup");
        // Named by the id when the .properties files don't name it
        assertThat(group.getAttribute("aria-label")).isEqualTo("status");
        // Without JavaScript an Apply button submits the choice
        assertThat(tester.getLastResponseAsString()).contains("<noscript><button", "Apply");
    }

    @Test
    void choosingAChipSetsTheModelAndRunsOnChange() {
        FilterPage page = tester.startPage(new FilterPage(false));

        choose(page.filter, "overdue");

        assertThat(page.status.getObject()).isEqualTo("overdue");
        assertThat(page.changes).isEqualTo(1);
        tester.assertComponentOnAjaxResponse("shown");
        // The filter itself isn't re-rendered, so the chip keeps the focus
        assertThat(tester.getLastResponseAsString()).doesNotContain("sw-toggle-group-item");
    }

    @Test
    void aChipStandsForItsValueAlsoWhenTheChoicesChanged() {
        FilterPage page = tester.startPage(new FilterPage(false));
        // Another status comes first by the time "Paid" is clicked
        page.statuses.add(0, "cancelled");

        choose(page.filter, "paid");

        assertThat(page.status.getObject()).isEqualTo("paid");
    }

    @Test
    void aFirstChipCanChooseNoValue() {
        FilterPage page = new FilterPage(false);
        page.filter.setNullValid(true);
        page.status.setObject(null);
        tester.startPage(page);

        assertThat(texts()).containsExactly("All", "Open", "Paid", "Overdue");
        assertThat(values().get(0)).isEmpty();
        assertThat(checked().get(0)).isEqualTo("checked");

        choose(page.filter, "open");
        assertThat(page.status.getObject()).isEqualTo("open");
        choose(page.filter, "");
        assertThat(page.status.getObject()).isNull();
        assertThat(page.changes).isEqualTo(2);
    }

    @Test
    void withoutAllNoValueCanBeChosen() {
        FilterPage page = tester.startPage(new FilterPage(false));

        // As a request made up, or one from before "All" was turned off, would
        choose(page.filter, "");
        choose(page.filter, "no-such-status");

        assertThat(page.status.getObject()).isEqualTo("open");
        assertThat(page.changes).isZero();
    }

    @Test
    void itWorksInsideAPagesForm() {
        FilterPage page = tester.startPage(new FilterPage(true));

        choose(page.filter, "paid");

        assertThat(page.status.getObject()).isEqualTo("paid");
        assertThat(page.changes).isEqualTo(1);
    }

    @Test
    void theChoicesAreReadOncePerRequestAndFollowedOnEveryRender() {
        AtomicInteger reads = new AtomicInteger();
        List<String> statuses = new ArrayList<>(List.of("open", "paid"));
        SwFilter<String> filter = new SwFilter<>("status", Model.of("open"), (IModel<List<String>>) () -> {
            reads.incrementAndGet();
            return statuses;
        });
        tester.startComponentInPage(filter);
        assertThat(reads).hasValue(1);

        statuses.add("overdue");
        tester.startComponentInPage(filter);
        assertThat(chips()).hasSize(3);
    }

    @Test
    void nullAmongTheChoicesIsLeftOut() {
        tester.startComponentInPage(new SwFilter<>("status", Model.of("open"), Model.ofList(Arrays.asList(null, "open", "paid"))));

        assertThat(texts()).containsExactly("open", "paid");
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

    @Test
    void valuesWithoutEqualsAreCheckedByTheirId() {
        SwFilter<Category> filter = new SwFilter<>("category", Model.of(new Category("books")),
                (IModel<List<Category>>) () -> List.of(new Category("music"), new Category("books")));
        filter.setChoiceRenderer(new ChoiceRenderer<>("code", "code"));
        tester.startComponentInPage(filter);

        assertThat(checked()).containsExactly(null, "checked");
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
    void withoutAModelItUsesTheOneInheritedByItsId() {
        Order order = new Order();
        WebMarkupContainer form = new WebMarkupContainer("order", new CompoundPropertyModel<>(order));
        SwFilter<String> filter = new SwFilter<>("status", null, Model.ofList(List.of("open", "paid")));
        form.add(filter);
        tester.startComponentInPage(form, Markup.of("<div wicket:id='order'><div wicket:id='status'></div></div>"));
        assertThat(checked()).containsExactly("checked", null);

        choose(filter, "paid");

        assertThat(order.getStatus()).isEqualTo("paid");
    }

    @Test
    void theGroupCanBeNamedAndAllIsTranslated() {
        tester.getSession().setLocale(Locale.GERMAN);
        FilterPage page = new FilterPage(false);
        page.filter.setNullValid(true).setLabel(Model.of("Status"));
        tester.startPage(page);

        assertThat(tester.getTagByWicketId("choice").getAttribute("aria-label")).isEqualTo("Status");
        assertThat(texts().get(0)).isEqualTo("Alle");
    }

    @Test
    void aResourceModelNameIsLookedUpForTheFilter() {
        FilterPage page = new FilterPage(false);
        // In SwFilterTest$FilterPage.properties
        page.filter.setLabel(new ResourceModel("orders.status"));
        tester.startPage(page);

        assertThat(tester.getTagByWicketId("choice").getAttribute("aria-label")).isEqualTo("Order status");
    }

    @Test
    void withoutJavaScriptApplySubmitsTheChoice() {
        FilterPage page = tester.startPage(new FilterPage(false));
        var form = tester.newFormTester("status:form");
        form.select("choice", 1);
        form.submit("apply");
        assertThat(page.status.getObject()).isEqualTo("paid");
        // No Ajax request: onChange is for Ajax, the page renders again with the choice instead
        assertThat(page.changes).isZero();
        assertThat(checked()).containsExactly(null, "checked", null);
    }

    @Test
    void chipsAreTogglesInAGroupAndTheirTextIsEscaped() {
        tester.startComponentInPage(new SwFilter<>("status", Model.of("<b>"), Model.ofList(List.of("<b>", "plain"))));
        assertThat(tester.getLastResponseAsString()).contains("&lt;b&gt;").doesNotContain("<b>")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        assertThat(tester.getTagByWicketId("choice").getAttribute("class")).contains("sw-toggle-group");
        assertThat(chips()).allSatisfy(chip -> assertThat(chip.getAttribute("data-variant")).isEqualTo("outline"));
    }

    @Test
    void eachChipCanShowACountReadOncePerRequest() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, Integer> counts = new HashMap<>(Map.of("open", 1200, "paid", 3));
        FilterPage page = new FilterPage(false);
        page.filter.setNullValid(true).setCount(status -> {
            calls.incrementAndGet();
            return status == null ? Integer.valueOf(1203) : counts.get(status);
        });
        tester.startPage(page);

        // Part of each chip's label, so of the radio button's name; formatted in the page's locale; none for null
        assertThat(texts()).containsExactly("All 1,203", "Open 1,200", "Paid 3", "Overdue");
        assertThat(tester.getLastResponseAsString()).contains("Open <span class=\"sw-filter-count\">1,200</span></label>");
        assertThat(calls).hasValue(4);

        tester.getSession().setLocale(Locale.GERMANY);
        tester.startPage(page);
        assertThat(texts()).contains("Alle 1.203");
        assertThat(calls).hasValue(8);
    }

    @Test
    void aChipsTextIsEscapedNextToItsCount() {
        tester.startComponentInPage(new SwFilter<>("status", Model.of("<b>"), Model.ofList(List.of("<b>")))
                .setCount(status -> 2));
        assertThat(tester.getLastResponseAsString()).contains("&lt;b&gt; <span class=\"sw-filter-count\">2</span>")
                .doesNotContain("<b>");
    }

    @Test
    void aCountWithoutAValueIsAlsoAskedOncePerRequest() {
        AtomicInteger calls = new AtomicInteger();
        FilterChips<String> chips = new FilterChips<>(new org.apache.wicket.markup.html.WebMarkupContainer("status"), "SwFilter",
                Model.ofList(List.of("open")));
        chips.setCount(status -> { calls.incrementAndGet(); return null; });
        assertThat(chips.count("open")).isNull();
        assertThat(chips.count("open")).isNull();
        assertThat(calls).hasValue(1);
        chips.detach();
        chips.count("open");
        assertThat(calls).hasValue(2);
    }
}

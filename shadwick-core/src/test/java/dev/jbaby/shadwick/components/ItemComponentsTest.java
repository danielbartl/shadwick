package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.PlainPage;
import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.ItemGroupBehavior;
import dev.jbaby.shadwick.behaviors.ItemMediaBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class ItemComponentsTest {
    WicketTester tester;

    record Person(String name, String role) implements Serializable {}

    static final List<Person> PEOPLE = List.of(new Person("Ada Lovelace", "Analyst"), new Person("Alan Turing", ""));
    static final List<String> CLICKED = new ArrayList<>();
    static final List<Person> ROWS = new ArrayList<>();

    @BeforeEach void before() {
        CLICKED.clear();
        ROWS.clear();
        tester = new WicketTester(new MockApplication() {
            @Override protected void init() { super.init(); Shadwick.install(this); getCspSettings().blocking().strict(); }
        });
    }

    @AfterEach void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    String html() { return tester.getLastResponseAsString(); }

    void render(SwItem item) { tester.startComponentInPage(item, Markup.of("<div wicket:id='item'></div>")); }

    void render(SwItemGroup<?> group) { tester.startComponentInPage(group, Markup.of("<div wicket:id='group'></div>")); }

    static TagTester tag(String html, String cssClass) {
        return TagTester.createTagByAttribute(html, "class", cssClass);
    }

    @Test void rendersTheTitleOnlyWithoutOptionalParts() {
        render(new SwItem("item", "Two-factor <auth>"));
        var root = tester.getTagByWicketId("item");
        assertThat(root.getAttribute("class")).isEqualTo("sw-item");
        assertThat(root.getAttribute("data-variant")).isNull();
        assertThat(root.getAttribute("data-size")).isNull();
        var title = tag(html(), "sw-item-title");
        assertThat(title.getValue()).isEqualTo("Two-factor &lt;auth&gt;");
        assertThat(title.getAttribute("role")).isNull();
        assertThat(html()).contains("class=\"sw-item-content\"")
                .doesNotContain("sw-item-media", "sw-item-description", "sw-item-actions", "sw-item-header",
                        "sw-item-footer", "sw-item-link", "<a");
    }

    @Test void rendersEveryPartWithVariantSizeAndHeading() {
        render(new SwItem("item", "Two-factor authentication")
                .setDescription("Ask for a code at sign-in.")
                .setIcon("shield-check")
                .setHeader(id -> new Label(id, "Security").setRenderBodyOnly(true))
                .setFooter(id -> new Label(id, "Changed today").setRenderBodyOnly(true))
                .setActions(id -> new Label(id, "Actions here").setRenderBodyOnly(true))
                .setHeadingLevel(3)
                .setVariant(ItemBehavior.Variant.OUTLINE)
                .setSize(ItemBehavior.Size.SMALL));
        var root = tester.getTagByWicketId("item");
        assertThat(root.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(root.getAttribute("data-size")).isEqualTo("sm");
        String body = root.getValue();
        assertThat(body.indexOf("sw-item-header")).isLessThan(body.indexOf("sw-item-media"));
        assertThat(body.indexOf("sw-item-media")).isLessThan(body.indexOf("sw-item-content"));
        assertThat(body.indexOf("sw-item-content")).isLessThan(body.indexOf("sw-item-actions"));
        assertThat(body.indexOf("sw-item-actions")).isLessThan(body.indexOf("sw-item-footer"));
        var media = tag(html(), "sw-item-media");
        assertThat(media.getAttribute("data-variant")).isEqualTo("icon");
        assertThat(media.getValue()).contains("<svg", "aria-hidden=\"true\"");
        var title = tag(html(), "sw-item-title");
        assertThat(title.getAttribute("role")).isEqualTo("heading");
        assertThat(title.getAttribute("aria-level")).isEqualTo("3");
        var description = tag(html(), "sw-item-description");
        assertThat(description.getName()).isEqualTo("p");
        assertThat(description.getValue()).isEqualTo("Ask for a code at sign-in.");
        assertThat(tag(html(), "sw-item-header").getValue()).isEqualTo("Security");
        assertThat(tag(html(), "sw-item-footer").getValue()).isEqualTo("Changed today");
        assertThat(tag(html(), "sw-item-actions").getValue()).contains("Actions here");
    }

    @Test void anImageIsCroppedMediaWithAnEmptyTextAlternative() {
        render(new SwItem("item", "Report").setImage("/img/report.png").setSize(ItemBehavior.Size.EXTRA_SMALL));
        assertThat(tester.getTagByWicketId("item").getAttribute("data-size")).isEqualTo("xs");
        var media = tag(html(), "sw-item-media");
        assertThat(media.getAttribute("data-variant")).isEqualTo("image");
        assertThat(media.getValue()).containsPattern("<img [^>]*src=\"/img/report.png\"").containsPattern("<img [^>]*alt=\"\"");
    }

    @Test void ownMediaKeepsItsVariantUnlessOneIsSet() {
        render(new SwItem("item", "Ada").setMedia(id -> new SwAvatar(id, "AL")));
        var media = tag(html(), "sw-item-media");
        assertThat(media.getAttribute("data-variant")).isNull();
        assertThat(media.getValue()).contains("sw-avatar");

        render(new SwItem("item", "Ada").setMediaVariant(ItemMediaBehavior.Variant.ICON).setImage("/a.png"));
        assertThat(tag(html(), "sw-item-media").getAttribute("data-variant")).isEqualTo("icon");
    }

    @Test void theLatestMediaReplacesTheOthers() {
        render(new SwItem("item", "Ada").setIcon("inbox").setMedia(id -> new SwAvatar(id, "AL")));
        var media = tag(html(), "sw-item-media");
        assertThat(media.getAttribute("data-variant")).isNull();
        assertThat(media.getValue()).contains("sw-avatar").doesNotContain("<svg");

        render(new SwItem("item", "Ada").setMedia(id -> new SwAvatar(id, "AL")).setImage("/a.png"));
        media = tag(html(), "sw-item-media");
        assertThat(media.getAttribute("data-variant")).isEqualTo("image");
        assertThat(media.getValue()).doesNotContain("sw-avatar");
    }

    @Test void aTitleWithoutALinkStaysTextAfterSerialization() {
        var item = new SwItem("item", "Ada");
        render(item);
        var copy = (SwItem) org.apache.wicket.core.util.lang.WicketObjects.cloneObject(item);
        copy.setTitle("Grace");
        assertThat(copy.getLink()).isInstanceOf(Label.class);
        assertThat(copy.getLink().getRenderBodyOnly()).isTrue();
        assertThat(copy.getLink().getDefaultModelObjectAsString()).isEqualTo("Grace");
    }

    @Test void aBlankDescriptionIsNotShown() {
        render(new SwItem("item", "Ada").setDescription("  "));
        assertThat(html()).doesNotContain("sw-item-description");
    }

    @Test void addActionRendersOutlineButtonsThatRunOverAjax() {
        var item = new SwItem("item", "Two-factor authentication").addAction("Enable", target -> CLICKED.add("enable"));
        render(item);
        var button = TagTester.createTagByAttribute(html(), "class", "sw-button");
        assertThat(button.getValue()).isEqualTo("Enable");
        assertThat(button.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(button.getAttribute("data-size")).isEqualTo("sm");
        tester.executeAjaxEvent(((org.apache.wicket.MarkupContainer) item.get("actions:action")).stream().findFirst().orElseThrow(), "click");
        assertThat(CLICKED).containsExactly("enable");
    }

    @Test void aUrlLinkCoversTheItemAndKeepsContextRelativePaths() {
        render(new SwItem("item", "Billing").setLink("/settings/billing"));
        var link = tag(html(), "sw-item-link");
        assertThat(link.getName()).isEqualTo("a");
        assertThat(link.getAttribute("href")).endsWith("/settings/billing");
        assertThat(link.getValue()).isEqualTo("Billing");

        render(new SwItem("item", "Docs").setLink("https://example.com/docs"));
        assertThat(tag(html(), "sw-item-link").getAttribute("href")).isEqualTo("https://example.com/docs");
    }

    @Test void aPageLinkIsBookmarkable() {
        render(new SwItem("item", "Plain").setLink(PlainPage.class, new PageParameters().set("id", 7)));
        String href = tag(html(), "sw-item-link").getAttribute("href");
        assertThat(href).contains("PlainPage").contains("id=7");
    }

    @Test void anAjaxLinkRunsOnClickAndTheLatestLinkWins() {
        var item = new SwItem("item", "Open").setLink("/x").setOnClick(target -> CLICKED.add("open"));
        render(item);
        var link = tag(html(), "sw-item-link");
        assertThat(link.getName()).isEqualTo("a");
        tester.executeAjaxEvent(item.getLink(), "click");
        assertThat(CLICKED).containsExactly("open");
    }

    @Test void aFactoryWithTheWrongIdFails() {
        var item = new SwItem("item", "Ada").setActions(id -> new Label("wrong", "x"));
        assertThatIllegalArgumentException().isThrownBy(() -> render(item)).withMessageContaining("actions");
    }

    @Test void theHeadingLevelIsOneToSix() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SwItem("item", "x").setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwItemGroup<>("g", (IModel<List<Person>>) () -> PEOPLE, Person::name).setHeadingLevel(0));
    }

    @Test void aGroupIsANativeListOfItems() {
        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name)
                .setDescription(Person::role)
                .setVariant(ItemBehavior.Variant.MUTED)
                .setSize(ItemBehavior.Size.SMALL)
                .setHeadingLevel(4));
        var group = tester.getTagByWicketId("group");
        assertThat(group.getAttribute("id")).isNotBlank();
        var list = tag(html(), "sw-item-group");
        assertThat(list.getName()).isEqualTo("ul");
        assertThat(list.getAttribute("role")).isEqualTo("list");
        assertThat(list.getAttribute("data-layout")).isNull();
        var items = TagTester.createTagsByAttribute(html(), "class", "sw-item", false);
        assertThat(items).hasSize(2).allSatisfy(item -> {
            assertThat(item.getName()).isEqualTo("li");
            assertThat(item.getAttribute("data-variant")).isEqualTo("muted");
            assertThat(item.getAttribute("data-size")).isEqualTo("sm");
        });
        assertThat(items.get(0).getValue()).contains("Ada Lovelace", "Analyst", "aria-level=\"4\"");
        assertThat(items.get(1).getValue()).contains("Alan Turing").doesNotContain("sw-item-description");
        assertThat(html()).doesNotContain("sw-item-separator");
    }

    @Test void separatorsAreHiddenListItemsBetweenTheItems() {
        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name).setSeparators(true)
                .setLayout(ItemGroupBehavior.Layout.GRID));
        assertThat(tag(html(), "sw-item-group").getAttribute("data-layout")).isEqualTo("grid");
        var separator = TagTester.createTagByAttribute(html(), "class", "sw-separator sw-item-separator");
        assertThat(separator.getAttribute("role")).isEqualTo("none");
        String list = tag(html(), "sw-item-group").getValue();
        assertThat(list).containsOnlyOnce("sw-item-separator");
        assertThat(list.indexOf("Ada Lovelace")).isLessThan(list.indexOf("sw-item-separator"));
        assertThat(list.indexOf("sw-item-separator")).isLessThan(list.indexOf("Alan Turing"));
        assertThat(list).containsOnlyOnce("aria-hidden=\"true\"");
    }

    @Test void rowsGetMediaActionsHeaderFooterAndAjaxClicksWithTheirRow() {
        var group = new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name)
                .setMedia((id, person) -> new SwAvatar(id, SwAvatar.initialsOf(person.getObject().name())))
                .setHeader((id, person) -> new Label(id, "header").setRenderBodyOnly(true))
                .setFooter((id, person) -> new Label(id, "footer").setRenderBodyOnly(true))
                .addAction("Invite", (target, person) -> CLICKED.add("invite " + person.name()))
                .setOnClick((target, person) -> CLICKED.add("open " + person.name()));
        render(group);
        assertThat(html()).contains("sw-avatar", ">AL<", "sw-item-header", "sw-item-footer");
        var second = (SwItem) group.get("list:rows:1:item");
        tester.executeAjaxEvent(second.getLink(), "click");
        tester.executeAjaxEvent(((org.apache.wicket.MarkupContainer) group.get("list:rows:0:item:actions:action")).stream().findFirst().orElseThrow(), "click");
        assertThat(CLICKED).containsExactly("open Alan Turing", "invite Ada Lovelace");
    }

    @Test void aRowKeyKeepsActionsAndClicksOnTheRowTheyWereShownFor() {
        var ada = new Person("Ada Lovelace", "Analyst");
        var alan = new Person("Alan Turing", "");
        ROWS.addAll(List.of(ada, alan));
        var group = new SwItemGroup<>("group", (IModel<List<Person>>) () -> ROWS, Person::name)
                .setRowKey(Person::name)
                .addAction("Remove", (target, person) -> CLICKED.add("remove " + person.name()))
                .setOnClick((target, person) -> CLICKED.add("open " + person.name()));
        render(group);
        var shownAlan = (SwItem) group.get("list:rows:1:item");
        var shownAda = (SwItem) group.get("list:rows:0:item");

        // Someone else adds a row in front: the second row shown is still Alan, not whoever is second now
        ROWS.add(0, new Person("Grace Hopper", "Admiral"));
        tester.executeAjaxEvent(shownAlan.getLink(), "click");
        tester.executeAjaxEvent(((org.apache.wicket.MarkupContainer) shownAlan.get("actions:action")).stream().findFirst().orElseThrow(), "click");
        assertThat(CLICKED).containsExactly("open Alan Turing", "remove Alan Turing");

        // A row that is gone runs nothing; the group shows the current rows instead
        ROWS.remove(ada);
        tester.executeAjaxEvent(shownAda.getLink(), "click");
        assertThat(CLICKED).hasSize(2);
        tester.assertComponentOnAjaxResponse(group);
    }

    @Test void rowKeysMustBeSerializable() {
        ROWS.add(new Person("Ada Lovelace", "Analyst"));
        var group = new SwItemGroup<>("group", (IModel<List<Person>>) () -> ROWS, Person::name).setRowKey(p -> new Object());
        assertThatThrownBy(() -> render(group)).hasStackTraceContaining("A row key must be serializable");
    }

    @Test void aRowWithoutAnIconOrImageHasNoMedia() {
        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name)
                .setIcon(p -> p.role().isEmpty() ? null : "user"));
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-item-media", false)).hasSize(1);
        assertThat(html()).containsOnlyOnce("<svg");

        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name)
                .setImage(p -> p.role().isEmpty() ? " " : "/img/ada.png"));
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-item-media", false)).hasSize(1);
        assertThat(html()).containsOnlyOnce("<img");
    }

    @Test void mediaThatHidesItselfLeavesNoEmptyMedia() {
        render(new SwItem("item", "Ada").setMedia(id -> new SwAvatar(id, "AL") {
            @Override protected void onConfigure() { super.onConfigure(); setVisible(false); }
        }));
        assertThat(html()).doesNotContain("sw-item-media");
    }

    @Test void rowsLinkToUrlsOrPages() {
        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name).setLink(p -> "https://example.com/" + p.name().length()));
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-item-link", false))
                .extracting(t -> t.getAttribute("href")).containsExactly("https://example.com/12", "https://example.com/11");

        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name)
                .setLink(PlainPage.class, p -> new PageParameters().set("name", p.name())));
        assertThat(tag(html(), "sw-item-link").getAttribute("href")).contains("PlainPage", "name=Ada");
    }

    @Test void theEmptyStateReplacesTheListWhileThereAreNoRows() {
        var rows = new ArrayList<Person>();
        var group = new SwItemGroup<>("group", (IModel<List<Person>>) () -> rows, Person::name)
                .setEmptyState(id -> new Label(id, "No one yet"));
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'></div>"));
        assertThat(html()).contains("No one yet").doesNotContain("sw-item-group");

        render(new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name).setEmptyState(id -> new Label(id, "No one yet")));
        assertThat(html()).doesNotContain("No one yet").contains("sw-item-group");

        render(new SwItemGroup<Person>("group", (IModel<List<Person>>) () -> null, Person::name));
        assertThat(html()).doesNotContain("sw-item-group");
    }

    @Test void readsTheRowsOncePerRequestAndDetachesThem() {
        var loads = new AtomicInteger();
        var detached = new AtomicInteger();
        IModel<List<Person>> rows = new LoadableDetachableModel<>() {
            @Override protected List<Person> load() { loads.incrementAndGet(); return PEOPLE; }
            @Override protected void onDetach() { detached.incrementAndGet(); }
        };
        render(new SwItemGroup<>("group", rows, Person::name).setDescription(Person::role).setSeparators(true));
        assertThat(loads).hasValue(1);
        assertThat(detached).hasPositiveValue();
    }

    @Test void behaviorsStyleYourOwnMarkupAndDropStaleAttributes() {
        var list = new WebMarkupContainer("list");
        list.add(Sw.Behaviors.itemGroup().setLayout(ItemGroupBehavior.Layout.LIST));
        var item = new WebMarkupContainer("item");
        item.add(Sw.Behaviors.item().setVariant(ItemBehavior.Variant.DEFAULT));
        var media = new WebMarkupContainer("media");
        media.add(Sw.Behaviors.itemMedia().setVariant(ItemMediaBehavior.Variant.IMAGE));
        var title = new WebMarkupContainer("title");
        title.add(Sw.Behaviors.itemTitle().setHeadingLevel(2));
        item.add(media, title);
        list.add(item);
        tester.startComponentInPage(list, Markup.of("""
                <ul wicket:id="list" class="mine" data-layout="grid">
                  <li wicket:id="item" data-variant="muted" data-size="xs">
                    <div wicket:id="media"></div><div wicket:id="title" role="heading" aria-level="5">Ada</div>
                  </li>
                </ul>"""));
        var ul = tester.getTagByWicketId("list");
        assertThat(ul.getAttribute("class")).isEqualTo("mine sw-item-group");
        assertThat(ul.getAttribute("role")).isEqualTo("list");
        assertThat(ul.getAttribute("data-layout")).isNull();
        var li = tester.getTagByWicketId("item");
        assertThat(li.getAttribute("class")).isEqualTo("sw-item");
        assertThat(li.getAttribute("data-variant")).isNull();
        assertThat(li.getAttribute("data-size")).isNull();
        assertThat(tester.getTagByWicketId("media").getAttribute("data-variant")).isEqualTo("image");
        var heading = tester.getTagByWicketId("title");
        assertThat(heading.getAttribute("class")).isEqualTo("sw-item-title");
        assertThat(heading.getAttribute("aria-level")).isEqualTo("2");

        title.getBehaviors(dev.jbaby.shadwick.behaviors.ItemTitleBehavior.class).getFirst().setHeadingLevel(null);
        tester.startComponentInPage(list, Markup.of("""
                <ul wicket:id="list"><li wicket:id="item"><div wicket:id="media"></div>
                <div wicket:id="title" role="heading" aria-level="5">Ada</div></li></ul>"""));
        assertThat(tester.getTagByWicketId("title").getAttribute("role")).isNull();
        assertThat(tester.getTagByWicketId("title").getAttribute("aria-level")).isNull();
    }
}

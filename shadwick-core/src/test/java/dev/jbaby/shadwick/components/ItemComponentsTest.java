package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.PlainPage;
import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.ItemGroupBehavior;
import dev.jbaby.shadwick.behaviors.ItemMediaBehavior;
import dev.jbaby.shadwick.behaviors.ItemTitleBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.core.util.lang.WicketObjects;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemComponentsTest {
    private static final List<Person> PEOPLE = List.of(new Person("Ada Lovelace", "Analyst"), new Person("Alan Turing", ""));
    private static final List<String> CLICKED = new ArrayList<>();
    private static final List<Person> ROWS = new ArrayList<>();
    private static final String STYLED_MARKUP = """
            <ul wicket:id="list" class="mine" data-layout="grid">
              <li wicket:id="item" data-variant="muted" data-size="xs">
                <div wicket:id="media"></div><div wicket:id="title" role="heading" aria-level="5">Ada</div>
              </li>
            </ul>""";

    private WicketTester tester;

    record Person(String name, String role) implements Serializable {
    }

    @BeforeEach
    void before() {
        CLICKED.clear();
        ROWS.clear();
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                getCspSettings().blocking().strict();
            }
        });
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwItem item) {
        tester.startComponentInPage(item, Markup.of("<div wicket:id='item'></div>"));
    }

    private void render(SwItemGroup<?> group) {
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'></div>"));
    }

    private TagTester tag(String cssClass) {
        return TagTester.createTagByAttribute(html(), "class", cssClass);
    }

    private List<TagTester> tags(String cssClass) {
        return TagTester.createTagsByAttribute(html(), "class", cssClass, false);
    }

    /** Clicks the first action button in the actions container at this path. */
    private void clickAction(MarkupContainer parent, String path) {
        tester.executeAjaxEvent(((MarkupContainer) parent.get(path)).stream().findFirst().orElseThrow(), "click");
    }

    private static SwItemGroup<Person> people() {
        return new SwItemGroup<>("group", (IModel<List<Person>>) () -> PEOPLE, Person::name);
    }

    private static SwItemGroup<Person> rows() {
        return new SwItemGroup<>("group", (IModel<List<Person>>) () -> ROWS, Person::name);
    }

    /** PEOPLE, counting the loads and detaches. */
    private static IModel<List<Person>> counting(AtomicInteger loads, AtomicInteger detached) {
        return new LoadableDetachableModel<>() {
            @Override
            protected List<Person> load() {
                loads.incrementAndGet();
                return PEOPLE;
            }

            @Override
            protected void onDetach() {
                detached.incrementAndGet();
            }
        };
    }

    private static SwItem everyPart() {
        return new SwItem("item", "Two-factor authentication")
                .setDescription("Ask for a code at sign-in.")
                .setIcon("shield-check")
                .setHeader(id -> new Label(id, "Security").setRenderBodyOnly(true))
                .setFooter(id -> new Label(id, "Changed today").setRenderBodyOnly(true))
                .setActions(id -> new Label(id, "Actions here").setRenderBodyOnly(true))
                .setHeadingLevel(3)
                .setVariant(ItemBehavior.Variant.OUTLINE)
                .setSize(ItemBehavior.Size.SMALL);
    }

    /** Ada and Alan with avatars, header, footer, an Invite action and a click, both recorded in CLICKED. */
    private static SwItemGroup<Person> peopleWithEverything() {
        return people()
                .setMedia((id, person) -> new SwAvatar(id, SwAvatar.initialsOf(person.getObject().name())))
                .setHeader((id, person) -> new Label(id, "header").setRenderBodyOnly(true))
                .setFooter((id, person) -> new Label(id, "footer").setRenderBodyOnly(true))
                .addAction("Invite", (target, person) -> CLICKED.add("invite " + person.name()))
                .setOnClick((target, person) -> CLICKED.add("open " + person.name()));
    }

    /** ROWS keyed by name, with a Remove action and a click, both recorded in CLICKED. */
    private static SwItemGroup<Person> keyedRows() {
        return rows()
                .setRowKey(Person::name)
                .addAction("Remove", (target, person) -> CLICKED.add("remove " + person.name()))
                .setOnClick((target, person) -> CLICKED.add("open " + person.name()));
    }

    private static SwItem row(SwItemGroup<?> group, int index) {
        return (SwItem) group.get("list:rows:" + index + ":item");
    }

    /** A list, an item, its media and its title styled by behaviors; the markup has stale attributes. */
    private static WebMarkupContainer styledList() {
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
        return list;
    }

    private void renderStyled(WebMarkupContainer list) {
        tester.startComponentInPage(list, Markup.of(STYLED_MARKUP));
    }

    /** An avatar that hides itself. */
    static class HiddenAvatar extends SwAvatar {
        HiddenAvatar(String id) {
            super(id, "AL");
        }

        @Override
        protected void onConfigure() {
            super.onConfigure();
            setVisible(false);
        }
    }

    @Test
    void givenOnlyATitle_whenTheItemRenders_thenItHasTheEscapedTitleInItsContentAndNoOtherParts() {
        // given
        SwItem item = new SwItem("item", "Two-factor <auth>");

        // when
        render(item);

        // then
        var root = tester.getTagByWicketId("item");
        assertThat(root.getAttribute("class")).isEqualTo("sw-item");
        assertThat(root.getAttribute("data-variant")).isNull();
        assertThat(root.getAttribute("data-size")).isNull();
        assertThat(tag("sw-item-title").getValue()).isEqualTo("Two-factor &lt;auth&gt;");
        assertThat(tag("sw-item-title").getAttribute("role")).isNull();
        assertThat(html()).contains("class=\"sw-item-content\"")
                .doesNotContain("sw-item-media", "sw-item-description", "sw-item-actions", "sw-item-header",
                        "sw-item-footer", "sw-item-link", "<a");
    }

    @Test
    void givenEveryPart_whenTheItemRenders_thenThePartsComeAsHeaderMediaContentActionsFooter() {
        // given
        SwItem item = everyPart();

        // when
        render(item);

        // then
        String body = tester.getTagByWicketId("item").getValue();
        assertThat(body.indexOf("sw-item-header")).isLessThan(body.indexOf("sw-item-media"));
        assertThat(body.indexOf("sw-item-media")).isLessThan(body.indexOf("sw-item-content"));
        assertThat(body.indexOf("sw-item-content")).isLessThan(body.indexOf("sw-item-actions"));
        assertThat(body.indexOf("sw-item-actions")).isLessThan(body.indexOf("sw-item-footer"));
    }

    @Test
    void givenAVariantAndSize_whenTheItemRenders_thenItHasThem() {
        // given
        SwItem item = everyPart();

        // when
        render(item);

        // then
        assertThat(tester.getTagByWicketId("item").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(tester.getTagByWicketId("item").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenAnIcon_whenTheItemRenders_thenItIsDecorativeIconMedia() {
        // given
        SwItem item = everyPart();

        // when
        render(item);

        // then
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isEqualTo("icon");
        assertThat(tag("sw-item-media").getValue()).contains("<svg", "aria-hidden=\"true\"");
    }

    @Test
    void givenAHeadingLevel_whenTheItemRenders_thenTheTitleIsAHeadingOfThatLevel() {
        // given
        SwItem item = everyPart();

        // when
        render(item);

        // then
        assertThat(tag("sw-item-title").getAttribute("role")).isEqualTo("heading");
        assertThat(tag("sw-item-title").getAttribute("aria-level")).isEqualTo("3");
    }

    @Test
    void givenADescriptionAndSlots_whenTheItemRenders_thenTheDescriptionIsAParagraphAndTheSlotsHoldTheirContent() {
        // given
        SwItem item = everyPart();

        // when
        render(item);

        // then
        assertThat(tag("sw-item-description").getName()).isEqualTo("p");
        assertThat(tag("sw-item-description").getValue()).isEqualTo("Ask for a code at sign-in.");
        assertThat(tag("sw-item-header").getValue()).isEqualTo("Security");
        assertThat(tag("sw-item-footer").getValue()).isEqualTo("Changed today");
        assertThat(tag("sw-item-actions").getValue()).contains("Actions here");
    }

    @Test
    void givenAnImageAndTheExtraSmallSize_whenTheItemRenders_thenTheImageIsCroppedMediaWithAnEmptyTextAlternative() {
        // given
        SwItem item = new SwItem("item", "Report").setImage("/img/report.png").setSize(ItemBehavior.Size.EXTRA_SMALL);

        // when
        render(item);

        // then
        assertThat(tester.getTagByWicketId("item").getAttribute("data-size")).isEqualTo("xs");
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isEqualTo("image");
        assertThat(tag("sw-item-media").getValue()).containsPattern("<img [^>]*src=\"/img/report.png\"").containsPattern("<img [^>]*alt=\"\"");
    }

    @Test
    void givenOwnMedia_whenTheItemRenders_thenTheMediaHasNoVariant() {
        // given
        SwItem item = new SwItem("item", "Ada").setMedia(id -> new SwAvatar(id, "AL"));

        // when
        render(item);

        // then
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isNull();
        assertThat(tag("sw-item-media").getValue()).contains("sw-avatar");
    }

    @Test
    void givenAMediaVariant_whenAnImageItemRenders_thenTheMediaHasThatVariant() {
        // given
        SwItem item = new SwItem("item", "Ada").setMediaVariant(ItemMediaBehavior.Variant.ICON).setImage("/a.png");

        // when
        render(item);

        // then
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isEqualTo("icon");
    }

    @Test
    void givenAnIconThenOwnMedia_whenTheItemRenders_thenOnlyTheOwnMediaIsShown() {
        // given
        SwItem item = new SwItem("item", "Ada").setIcon("inbox").setMedia(id -> new SwAvatar(id, "AL"));

        // when
        render(item);

        // then
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isNull();
        assertThat(tag("sw-item-media").getValue()).contains("sw-avatar").doesNotContain("<svg");
    }

    @Test
    void givenOwnMediaThenAnImage_whenTheItemRenders_thenOnlyTheImageIsShown() {
        // given
        SwItem item = new SwItem("item", "Ada").setMedia(id -> new SwAvatar(id, "AL")).setImage("/a.png");

        // when
        render(item);

        // then
        assertThat(tag("sw-item-media").getAttribute("data-variant")).isEqualTo("image");
        assertThat(tag("sw-item-media").getValue()).doesNotContain("sw-avatar");
    }

    @Test
    void givenASerializedCopyOfARenderedItemWithoutLink_whenItGetsANewTitle_thenTheTitleIsStillText() {
        // given
        var item = new SwItem("item", "Ada");
        render(item);
        var copy = (SwItem) WicketObjects.cloneObject(item);

        // when
        copy.setTitle("Grace");

        // then
        assertThat(copy.getLink()).isInstanceOf(Label.class);
        assertThat(copy.getLink().getRenderBodyOnly()).isTrue();
        assertThat(copy.getLink().getDefaultModelObjectAsString()).isEqualTo("Grace");
    }

    @Test
    void givenABlankDescription_whenTheItemRenders_thenItIsNotShown() {
        // given
        SwItem item = new SwItem("item", "Ada").setDescription("  ");

        // when
        render(item);

        // then
        assertThat(html()).doesNotContain("sw-item-description");
    }

    @Test
    void givenAnAction_whenTheItemRenders_thenItIsASmallOutlineButton() {
        // given
        SwItem item = new SwItem("item", "Two-factor authentication").addAction("Enable", target -> CLICKED.add("enable"));

        // when
        render(item);

        // then
        var button = tag("sw-button");
        assertThat(button.getValue()).isEqualTo("Enable");
        assertThat(button.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(button.getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenARenderedAction_whenItIsClicked_thenItRunsOverAjax() {
        // given
        SwItem item = new SwItem("item", "Two-factor authentication").addAction("Enable", target -> CLICKED.add("enable"));
        render(item);

        // when
        clickAction(item, "actions:action");

        // then
        assertThat(CLICKED).containsExactly("enable");
    }

    @Test
    void givenAContextRelativeUrl_whenTheItemRenders_thenTheTitleIsALinkCoveringTheItem() {
        // given
        SwItem item = new SwItem("item", "Billing").setLink("/settings/billing");

        // when
        render(item);

        // then
        var link = tag("sw-item-link");
        assertThat(link.getName()).isEqualTo("a");
        assertThat(link.getAttribute("href")).endsWith("/settings/billing");
        assertThat(link.getValue()).isEqualTo("Billing");
    }

    @Test
    void givenAnAbsoluteUrl_whenTheItemRenders_thenTheLinkKeepsIt() {
        // given
        SwItem item = new SwItem("item", "Docs").setLink("https://example.com/docs");

        // when
        render(item);

        // then
        assertThat(tag("sw-item-link").getAttribute("href")).isEqualTo("https://example.com/docs");
    }

    @Test
    void givenAPageAndParameters_whenTheItemRenders_thenTheLinkIsBookmarkable() {
        // given
        SwItem item = new SwItem("item", "Plain").setLink(PlainPage.class, new PageParameters().set("id", 7));

        // when
        render(item);

        // then
        assertThat(tag("sw-item-link").getAttribute("href")).contains("PlainPage").contains("id=7");
    }

    @Test
    void givenAUrlThenAnAjaxClick_whenTheItemRenders_thenTheTitleIsALink() {
        // given
        SwItem item = new SwItem("item", "Open").setLink("/x").setOnClick(target -> CLICKED.add("open"));

        // when
        render(item);

        // then
        assertThat(tag("sw-item-link").getName()).isEqualTo("a");
    }

    @Test
    void givenAUrlThenAnAjaxClick_whenTheLinkIsClicked_thenTheLatestOneRuns() {
        // given
        SwItem item = new SwItem("item", "Open").setLink("/x").setOnClick(target -> CLICKED.add("open"));
        render(item);

        // when
        tester.executeAjaxEvent(item.getLink(), "click");

        // then
        assertThat(CLICKED).containsExactly("open");
    }

    @Test
    void givenASlotFactoryUsingAnotherId_whenTheItemRenders_thenItFailsNamingTheSlot() {
        // given
        SwItem item = new SwItem("item", "Ada").setActions(id -> new Label("wrong", "x"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> render(item)).withMessageContaining("actions");
    }

    @Test
    void whenAnItemGetsAHeadingLevelAboveSix_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwItem("item", "x").setHeadingLevel(7));
    }

    @Test
    void whenAGroupGetsAHeadingLevelBelowOne_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> people().setHeadingLevel(0));
    }

    @Test
    void whenAGroupRenders_thenItIsANativeListWithAnIdAndNoSeparators() {
        // when
        render(people());

        // then
        assertThat(tester.getTagByWicketId("group").getAttribute("id")).isNotBlank();
        var list = tag("sw-item-group");
        assertThat(list.getName()).isEqualTo("ul");
        assertThat(list.getAttribute("role")).isEqualTo("list");
        assertThat(list.getAttribute("data-layout")).isNull();
        assertThat(html()).doesNotContain("sw-item-separator");
    }

    @Test
    void givenAVariantAndSize_whenTheGroupRenders_thenEachRowIsAListItemWithThem() {
        // given
        SwItemGroup<Person> group = people().setVariant(ItemBehavior.Variant.MUTED).setSize(ItemBehavior.Size.SMALL);

        // when
        render(group);

        // then
        assertThat(tags("sw-item")).hasSize(2).allSatisfy(item -> {
            assertThat(item.getName()).isEqualTo("li");
            assertThat(item.getAttribute("data-variant")).isEqualTo("muted");
            assertThat(item.getAttribute("data-size")).isEqualTo("sm");
        });
    }

    @Test
    void givenDescriptionsAndAHeadingLevel_whenTheGroupRenders_thenEachRowShowsThemLeavingABlankDescriptionOut() {
        // given
        SwItemGroup<Person> group = people().setDescription(Person::role).setHeadingLevel(4);

        // when
        render(group);

        // then
        assertThat(tags("sw-item").get(0).getValue()).contains("Ada Lovelace", "Analyst", "aria-level=\"4\"");
        assertThat(tags("sw-item").get(1).getValue()).contains("Alan Turing").doesNotContain("sw-item-description");
    }

    @Test
    void givenTheGridLayout_whenTheGroupRenders_thenTheListHasIt() {
        // given
        SwItemGroup<Person> group = people().setLayout(ItemGroupBehavior.Layout.GRID);

        // when
        render(group);

        // then
        assertThat(tag("sw-item-group").getAttribute("data-layout")).isEqualTo("grid");
    }

    @Test
    void givenSeparators_whenTheGroupRenders_thenOneHiddenListItemSeparatesTheRows() {
        // given
        SwItemGroup<Person> group = people().setSeparators(true);

        // when
        render(group);

        // then
        assertThat(tag("sw-separator sw-item-separator").getAttribute("role")).isEqualTo("none");
        String list = tag("sw-item-group").getValue();
        assertThat(list).containsOnlyOnce("sw-item-separator");
        assertThat(list.indexOf("Ada Lovelace")).isLessThan(list.indexOf("sw-item-separator"));
        assertThat(list.indexOf("sw-item-separator")).isLessThan(list.indexOf("Alan Turing"));
        assertThat(list).containsOnlyOnce("aria-hidden=\"true\"");
    }

    @Test
    void givenRowMediaHeaderAndFooter_whenTheGroupRenders_thenEachRowHasThem() {
        // given
        SwItemGroup<Person> group = peopleWithEverything();

        // when
        render(group);

        // then
        assertThat(html()).contains("sw-avatar", ">AL<", "sw-item-header", "sw-item-footer");
    }

    @Test
    void givenARowClick_whenTheSecondRowIsClicked_thenItRunsWithThatRow() {
        // given
        SwItemGroup<Person> group = peopleWithEverything();
        render(group);

        // when
        tester.executeAjaxEvent(row(group, 1).getLink(), "click");

        // then
        assertThat(CLICKED).containsExactly("open Alan Turing");
    }

    @Test
    void givenARowAction_whenItIsClickedInTheFirstRow_thenItRunsWithThatRow() {
        // given
        SwItemGroup<Person> group = peopleWithEverything();
        render(group);

        // when
        clickAction(group, "list:rows:0:item:actions:action");

        // then
        assertThat(CLICKED).containsExactly("invite Ada Lovelace");
    }

    @Test
    void givenRowKeysAndARowAddedInFrontSinceTheRender_whenTheSecondShownRowIsClicked_thenItRunsWithTheRowShownThere() {
        // given
        ROWS.addAll(PEOPLE);
        SwItemGroup<Person> group = keyedRows();
        render(group);
        SwItem shownAlan = row(group, 1);
        ROWS.add(0, new Person("Grace Hopper", "Admiral"));

        // when
        tester.executeAjaxEvent(shownAlan.getLink(), "click");

        // then
        assertThat(CLICKED).containsExactly("open Alan Turing");
    }

    @Test
    void givenRowKeysAndARowAddedInFrontSinceTheRender_whenTheSecondShownRowsActionIsClicked_thenItRunsWithTheRowShownThere() {
        // given
        ROWS.addAll(PEOPLE);
        SwItemGroup<Person> group = keyedRows();
        render(group);
        SwItem shownAlan = row(group, 1);
        ROWS.add(0, new Person("Grace Hopper", "Admiral"));

        // when
        clickAction(shownAlan, "actions:action");

        // then
        assertThat(CLICKED).containsExactly("remove Alan Turing");
    }

    @Test
    void givenRowKeysAndAShownRowThatIsGone_whenItIsClicked_thenNothingRunsAndTheGroupShowsTheCurrentRows() {
        // given
        ROWS.addAll(PEOPLE);
        SwItemGroup<Person> group = keyedRows();
        render(group);
        String groupId = tester.getTagByWicketId("group").getAttribute("id");
        SwItem shownAda = row(group, 0);
        ROWS.remove(0);

        // when
        tester.executeAjaxEvent(shownAda.getLink(), "click");

        // then
        assertThat(CLICKED).isEmpty();
        assertThat(html()).contains("<component id=\"" + groupId + "\"");
    }

    @Test
    void givenARowKeyThatIsntSerializable_whenTheGroupRenders_thenItFails() {
        // given
        ROWS.add(new Person("Ada Lovelace", "Analyst"));
        var group = rows().setRowKey(p -> new Object());

        // when / then
        assertThatThrownBy(() -> render(group)).hasStackTraceContaining("A row key must be serializable");
    }

    @Test
    void givenAnIconForOnlyOneRow_whenTheGroupRenders_thenOnlyThatRowHasMedia() {
        // given
        SwItemGroup<Person> group = people().setIcon(p -> p.role().isEmpty() ? null : "user");

        // when
        render(group);

        // then
        assertThat(tags("sw-item-media")).hasSize(1);
        assertThat(html()).containsOnlyOnce("<svg");
    }

    @Test
    void givenAnImageForOnlyOneRow_whenTheGroupRenders_thenOnlyThatRowHasMedia() {
        // given
        SwItemGroup<Person> group = people().setImage(p -> p.role().isEmpty() ? " " : "/img/ada.png");

        // when
        render(group);

        // then
        assertThat(tags("sw-item-media")).hasSize(1);
        assertThat(html()).containsOnlyOnce("<img");
    }

    @Test
    void givenMediaThatHidesItself_whenTheItemRenders_thenThereIsNoEmptyMedia() {
        // given
        SwItem item = new SwItem("item", "Ada").setMedia(HiddenAvatar::new);

        // when
        render(item);

        // then
        assertThat(html()).doesNotContain("sw-item-media");
    }

    @Test
    void givenRowUrls_whenTheGroupRenders_thenEachRowLinksToItsUrl() {
        // given
        SwItemGroup<Person> group = people().setLink(p -> "https://example.com/" + p.name().length());

        // when
        render(group);

        // then
        assertThat(tags("sw-item-link")).extracting(t -> t.getAttribute("href")).containsExactly("https://example.com/12", "https://example.com/11");
    }

    @Test
    void givenARowPageAndParameters_whenTheGroupRenders_thenEachRowLinksToThePage() {
        // given
        SwItemGroup<Person> group = people().setLink(PlainPage.class, p -> new PageParameters().set("name", p.name()));

        // when
        render(group);

        // then
        assertThat(tag("sw-item-link").getAttribute("href")).contains("PlainPage", "name=Ada");
    }

    @Test
    void givenAnEmptyStateAndNoRows_whenTheGroupRenders_thenTheEmptyStateReplacesTheList() {
        // given
        SwItemGroup<Person> group = rows().setEmptyState(id -> new Label(id, "No one yet"));

        // when
        render(group);

        // then
        assertThat(html()).contains("No one yet").doesNotContain("sw-item-group");
    }

    @Test
    void givenAnEmptyStateAndRows_whenTheGroupRenders_thenTheListIsShown() {
        // given
        SwItemGroup<Person> group = people().setEmptyState(id -> new Label(id, "No one yet"));

        // when
        render(group);

        // then
        assertThat(html()).doesNotContain("No one yet").contains("sw-item-group");
    }

    @Test
    void givenNullRows_whenTheGroupRenders_thenThereIsNoList() {
        // given
        SwItemGroup<Person> group = new SwItemGroup<>("group", (IModel<List<Person>>) () -> null, Person::name);

        // when
        render(group);

        // then
        assertThat(html()).doesNotContain("sw-item-group");
    }

    @Test
    void givenARowsModel_whenTheGroupRenders_thenItIsLoadedOnceAndDetached() {
        // given
        var loads = new AtomicInteger();
        var detached = new AtomicInteger();

        // when
        render(new SwItemGroup<>("group", counting(loads, detached), Person::name).setDescription(Person::role).setSeparators(true));

        // then
        assertThat(loads).hasValue(1);
        assertThat(detached).hasPositiveValue();
    }

    @Test
    void givenTheApplicationsList_whenTheListLayoutBehaviorStylesIt_thenItKeepsItsClassIsAListAndLosesTheStaleLayout() {
        // given
        var list = styledList();

        // when
        renderStyled(list);

        // then
        var ul = tester.getTagByWicketId("list");
        assertThat(ul.getAttribute("class")).isEqualTo("mine sw-item-group");
        assertThat(ul.getAttribute("role")).isEqualTo("list");
        assertThat(ul.getAttribute("data-layout")).isNull();
    }

    @Test
    void givenTheApplicationsListItem_whenTheDefaultItemBehaviorStylesIt_thenItLosesTheStaleVariantAndSize() {
        // given
        var list = styledList();

        // when
        renderStyled(list);

        // then
        var li = tester.getTagByWicketId("item");
        assertThat(li.getAttribute("class")).isEqualTo("sw-item");
        assertThat(li.getAttribute("data-variant")).isNull();
        assertThat(li.getAttribute("data-size")).isNull();
    }

    @Test
    void givenTheApplicationsMediaAndTitle_whenTheBehaviorsStyleThem_thenTheyHaveTheMediaVariantAndHeadingLevel() {
        // given
        var list = styledList();

        // when
        renderStyled(list);

        // then
        assertThat(tester.getTagByWicketId("media").getAttribute("data-variant")).isEqualTo("image");
        assertThat(tester.getTagByWicketId("title").getAttribute("class")).isEqualTo("sw-item-title");
        assertThat(tester.getTagByWicketId("title").getAttribute("aria-level")).isEqualTo("2");
    }

    @Test
    void givenATitleBehaviorsHeadingLevelRemoved_whenTheTitleRendersAgain_thenItIsNoLongerAHeading() {
        // given
        var list = styledList();
        renderStyled(list);
        list.get("item:title").getBehaviors(ItemTitleBehavior.class).getFirst().setHeadingLevel(null);

        // when
        renderStyled(list);

        // then
        assertThat(tester.getTagByWicketId("title").getAttribute("role")).isNull();
        assertThat(tester.getTagByWicketId("title").getAttribute("aria-level")).isNull();
    }
}

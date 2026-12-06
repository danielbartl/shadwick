package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.CollapsibleBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DisclosureComponentsTest {
    private static final String ACCORDION = "<div class='sw-accordion'><details wicket:id='faq'><summary wicket:id='trigger'>"
            + "<span wicket:id='heading'><span wicket:id='title'></span></span><svg class='sw-accordion-trigger-icon' aria-hidden='true'></svg>"
            + "</summary><div wicket:id='body'><div wicket:id='content'></div></div></details></div>";

    private WicketTester tester;

    @BeforeEach
    void before() {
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
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String attribute, String value) {
        return TagTester.createTagsByAttribute(html(), attribute, value, false);
    }

    private List<TagTester> rows() {
        return tags("wicket:id", "faq");
    }

    private static SwAccordion<String> accordion() {
        return SwAccordion.of("faq", Model.ofList(List.of("<Shipping>", "Returns")),
                (item, title) -> item.add(new Label("title", title), new Label("content", "About " + title)));
    }

    /** Two disabled rows, the second open. */
    private static SwAccordion<String> disabledAccordion() {
        return SwAccordion.of("faq", Model.ofList(List.of("Closed", "Open")), (item, title) -> {
            item.setEnabled(false);
            item.add(new Label("title", title), new Label("content", "Hidden for " + title));
        }).setOpenItems(1);
    }

    /** A model of one question that counts its reads and detaches. */
    private static IModel<List<String>> counting(AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<String> getObject() {
                reads.incrementAndGet();
                return List.of("Question");
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private void render(SwAccordion<?> accordion) {
        tester.startComponentInPage(accordion, Markup.of(ACCORDION));
    }

    private void render(SwCollapsible more) {
        tester.startComponentInPage(more, Markup.of("<details wicket:id='more'></details>"));
    }

    private TagTester trigger() {
        return tester.getTagByWicketId("trigger");
    }

    private TagTester details() {
        return tester.getTagByWicketId("more");
    }

    @Test
    void givenAnAccordion_whenItRenders_thenItIsAGroupOfNativeDetailsSharingOneName() {
        // given
        SwAccordion<String> accordion = accordion();

        // when
        render(accordion);

        // then
        assertThat(rows()).hasSize(2).allSatisfy(row -> assertThat(row.getName()).isEqualTo("details"));
        assertThat(rows().get(0).getAttribute("name")).startsWith("sw-accordion-").isEqualTo(rows().get(1).getAttribute("name"));
        assertThat(html()).doesNotContain("js/shadwick", "role=\"region\"");
    }

    @Test
    void givenTheSecondItemOpen_whenTheAccordionRenders_thenOnlyItIsOpen() {
        // given
        SwAccordion<String> accordion = accordion().setOpenItems(1);

        // when
        render(accordion);

        // then
        assertThat(rows().get(0).getAttribute("open")).isNull();
        assertThat(rows().get(1).getAttribute("open")).isNotNull();
    }

    @Test
    void givenAHeadingLevel_whenTheAccordionRenders_thenEachTitleIsAHeadingOfThatLevel() {
        // given
        SwAccordion<String> accordion = accordion().setHeadingLevel(2);

        // when
        render(accordion);

        // then
        assertThat(tags("role", "heading")).hasSize(2).allSatisfy(tag -> assertThat(tag.getAttribute("aria-level")).isEqualTo("2"));
    }

    @Test
    void givenTitlesWithMarkupCharacters_whenTheAccordionRenders_thenTheyAreEscapedAndEachRowHasItsContent() {
        // given
        SwAccordion<String> accordion = accordion();

        // when
        render(accordion);

        // then
        assertThat(tester.getTagsByWicketId("title").get(0).getValue()).isEqualTo("&lt;Shipping&gt;");
        assertThat(tester.getTagsByWicketId("content").get(1).getValue()).isEqualTo("About Returns");
    }

    @Test
    void givenARenderedAccordion_whenItRendersAgain_thenItsGroupHasANewName() {
        // given
        SwAccordion<String> accordion = accordion();
        render(accordion);
        String name = rows().get(0).getAttribute("name");

        // when
        render(accordion);

        // then
        assertThat(rows().get(0).getAttribute("name")).isNotEqualTo(name);
    }

    @Test
    void givenANonExclusiveAccordionWithBothItemsOpen_whenItRenders_thenBothAreOpenWithoutAGroupName() {
        // given
        SwAccordion<String> accordion = accordion().setExclusive(false).setOpenItems(0, 1);

        // when
        render(accordion);

        // then
        assertThat(rows()).allSatisfy(row -> {
            assertThat(row.getAttribute("name")).isNull();
            assertThat(row.getAttribute("open")).isNotNull();
        });
    }

    @Test
    void givenBothItemsOpenAndTheAccordionExclusiveAgain_whenItRenders_thenOnlyOneIsOpen() {
        // given
        SwAccordion<String> accordion = accordion().setExclusive(false).setOpenItems(0, 1);
        render(accordion);
        accordion.setExclusive(true);

        // when
        render(accordion);

        // then
        assertThat(tags("open", "open")).hasSize(1);
    }

    @Test
    void givenDisabledRows_whenTheAccordionRenders_thenOnlyTheOpenRowsContentIsRendered() {
        // given
        SwAccordion<String> accordion = disabledAccordion();

        // when
        render(accordion);

        // then
        assertThat(html()).doesNotContain("Hidden for Closed").contains("Hidden for Open");
    }

    @Test
    void givenDisabledRows_whenTheAccordionRenders_thenTheirTriggersAreDisabledAndOutOfTheTabOrder() {
        // given
        SwAccordion<String> accordion = disabledAccordion();

        // when
        render(accordion);

        // then
        assertThat(tags("wicket:id", "trigger")).allSatisfy(tag -> {
            assertThat(tag.getAttribute("aria-disabled")).isEqualTo("true");
            assertThat(tag.getAttribute("tabindex")).isEqualTo("-1");
        });
    }

    @Test
    void givenAListModel_whenTheAccordionRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();

        // when
        render(Sw.Components.accordion("faq", counting(reads, detaches),
                (item, title) -> item.add(new Label("title", title), new Label("content", "Answer"))));

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAnAccordion_whenANegativeItemIsOpenedOrTheHeadingLevelIsSeven_thenItIsRefused() {
        // given
        SwAccordion<String> accordion = accordion();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> accordion.setOpenItems(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> accordion.setHeadingLevel(7));
    }

    @Test
    void givenACollapsible_whenItRenders_thenItIsClosedNativeDetailsWithTheSummaryFirstAndNoScript() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More <details>").setContent("A <little> more");

        // when
        render(more);

        // then
        assertThat(details().getName()).isEqualTo("details");
        assertThat(details().getAttribute("open")).isNull();
        assertThat(details().getValue().replaceAll("</?wicket:[^>]+>", "").strip()).startsWith("<summary");
        assertThat(html()).doesNotContain("js/shadwick", "aria-expanded", "role=\"button\"");
    }

    @Test
    void givenALabelAndContentWithMarkupCharacters_whenTheCollapsibleRenders_thenBothAreEscaped() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More <details>").setContent("A <little> more");

        // when
        render(more);

        // then
        assertThat(html()).contains("More &lt;details&gt;", "A &lt;little&gt; more");
    }

    @Test
    void givenTextContent_whenTheCollapsibleIsAskedForItsContent_thenItIsInTheContentSlot() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setContent("A little more");

        // when
        String id = more.getContent().getId();

        // then
        assertThat(id).isEqualTo(SwCollapsible.CONTENT_ID);
    }

    @Test
    void givenACollapsible_whenContentWithAnotherIdIsSet_thenItIsRefused() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> more.setContent(new Label("wrong", "text")));
    }

    @Test
    void givenAnOpenCollapsibleWithAnOutlinedSmallTrigger_whenItRenders_thenItIsOpenAndItsTriggerIsThatButton() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setOpen(true).setTriggerVariant(ButtonBehavior.Variant.OUTLINE)
                .setTriggerSize(ButtonBehavior.Size.SMALL).setContent("Content");

        // when
        render(more);

        // then
        assertThat(trigger().getAttribute("class")).contains("sw-button", "sw-collapsible-trigger");
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("outline");
        assertThat(trigger().getAttribute("data-size")).isEqualTo("sm");
        assertThat(details().getAttribute("open")).isNotNull();
    }

    @Test
    void givenAPlainCollapsible_whenItRenders_thenItsTriggerIsNoButton() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setContent("Content");

        // when
        render(more);

        // then
        assertThat(trigger().getAttribute("class")).isEqualTo("sw-collapsible-trigger");
        assertThat(trigger().getAttribute("data-variant")).isNull();
        assertThat(details().getAttribute("data-variant")).isNull();
    }

    @Test
    void givenAPanelCollapsible_whenItRenders_thenItsTriggerIsAGhostButtonWithAChevron() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setVariant(CollapsibleBehavior.Variant.PANEL).setContent("Content");

        // when
        render(more);

        // then
        assertThat(more.getVariant()).isEqualTo(CollapsibleBehavior.Variant.PANEL);
        assertThat(details().getAttribute("data-variant")).isEqualTo("panel");
        assertThat(trigger().getAttribute("class")).contains("sw-collapsible-trigger", "sw-button");
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("ghost");
        assertThat(trigger().getValue()).contains("sw-collapsible-icon");
    }

    @Test
    void givenAPanelCollapsibleWithItsOwnTriggerLook_whenItRenders_thenTheTriggerHasThatLook() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setVariant(CollapsibleBehavior.Variant.PANEL).setContent("Content")
                .setTriggerVariant(ButtonBehavior.Variant.OUTLINE).setTriggerSize(ButtonBehavior.Size.LARGE);

        // when
        render(more);

        // then
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("outline");
        assertThat(trigger().getAttribute("data-size")).isEqualTo("lg");
    }

    @Test
    void givenAPanelCollapsibleSetBackToTheDefault_whenItRenders_thenItIsNoPanelAndItsTriggerNoButton() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More").setVariant(CollapsibleBehavior.Variant.PANEL)
                .setVariant(CollapsibleBehavior.Variant.DEFAULT).setContent("Content");

        // when
        render(more);

        // then
        assertThat(details().getAttribute("data-variant")).isNull();
        assertThat(trigger().getAttribute("class")).doesNotContain("sw-button");
    }

    @Test
    void givenACollapsible_whenItsVariantOrTriggerVariantIsSetToNull_thenItIsRefused() {
        // given
        SwCollapsible more = new SwCollapsible("more", "More");

        // when / then
        assertThatNullPointerException().isThrownBy(() -> more.setVariant(null));
        assertThatNullPointerException().isThrownBy(() -> more.setTriggerVariant(null));
    }

    @Test
    void givenTheApplicationsDetails_whenThePanelBehaviorStylesThem_thenTheyKeepTheirClassAndBecomeAPanel() {
        // given
        var details = new WebMarkupContainer("more").add(Sw.Behaviors.collapsible().setVariant(CollapsibleBehavior.Variant.PANEL));

        // when
        tester.startComponentInPage(details, Markup.of("<details wicket:id='more' class='mine'><summary>More</summary></details>"));

        // then
        assertThat(details().getAttribute("class")).contains("mine", "sw-collapsible");
        assertThat(details().getAttribute("data-variant")).isEqualTo("panel");
    }

    @Test
    void givenDetailsWithAStalePanelVariant_whenThePlainBehaviorStylesThem_thenTheVariantIsRemoved() {
        // given
        var plain = new WebMarkupContainer("more").add(Sw.Behaviors.collapsible());

        // when
        tester.startComponentInPage(plain, Markup.of("<details wicket:id='more' data-variant='panel'><summary>More</summary></details>"));

        // then
        assertThat(details().getAttribute("data-variant")).isNull();
    }

    @Test
    void givenADisabledClosedCollapsible_whenItRenders_thenItsContentIsLeftOutAndItsTriggerDisabled() {
        // given
        var more = new SwCollapsible("more", "Unavailable").setContent("Do not reveal while closed");
        more.setEnabled(false);

        // when
        render(more);

        // then
        assertThat(html()).doesNotContain("Do not reveal while closed");
        assertThat(trigger().getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(trigger().getAttribute("tabindex")).isEqualTo("-1");
    }

    @Test
    void givenADisabledOpenCollapsible_whenItRenders_thenItsContentIsShown() {
        // given
        var more = new SwCollapsible("more", "Unavailable").setContent("Do not reveal while closed").setOpen(true);
        more.setEnabled(false);

        // when
        render(more);

        // then
        assertThat(html()).contains("Do not reveal while closed");
    }
}

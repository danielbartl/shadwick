package dev.jbaby.shadwick.components;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwPopoverTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester panel() {
        return tester.getTagByWicketId("popover");
    }

    private static SwPopover filters() {
        return new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue"));
    }

    private static SwPopover withTitleAndDescription() {
        return new SwPopover("p", "Open", id -> new Label(id, "Body"))
                .setTitle("Project <details>").setDescription("Only <you> can see this.");
    }

    /** A model with this text that counts its detaches in {@code detaches[index]}. */
    private static IModel<String> detachCounting(String text, int[] detaches, int index) {
        return new Model<>(text) {
            @Override
            public void detach() {
                detaches[index]++;
            }
        };
    }

    public static class PopoverPage extends WebPage implements IMarkupResourceStreamProvider {
        final Model<String> text = Model.of("Initial");
        final SwPopover popover = new SwPopover("p", "Open", id -> new Label(id, text));

        public PopoverPage() {
            add(popover);
            add(SwButton.onClick("refresh", "Refresh", target -> {
                text.setObject("Updated");
                target.add(popover.getContent());
            }));
            add(SwButton.onClick("close", "Close", popover::close));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='p'></div><button wicket:id='refresh'></button>"
                    + "<button wicket:id='close'></button></body></html>");
        }
    }

    @Test
    void givenAPopover_whenItRenders_thenItsPanelIsANamedNonModalNativePopover() {
        // given
        SwPopover popover = filters();

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(panel().getAttribute("popover")).isEqualTo("auto");
        assertThat(panel().getAttribute("role")).isEqualTo("dialog");
        assertThat(panel().getAttribute("aria-label")).isEqualTo("Filters");
        assertThat(panel().getAttribute("aria-modal")).isNull();
        assertThat(panel().getAttribute("tabindex")).isEqualTo("-1");
    }

    @Test
    void givenAPopover_whenItRenders_thenItsTriggerIsANativeButtonForThePanel() {
        // given
        SwPopover popover = filters();

        // when
        tester.startComponentInPage(popover);

        // then
        TagTester trigger = tester.getTagByWicketId("trigger");
        assertThat(trigger.getAttribute("type")).isEqualTo("button");
        assertThat(trigger.getAttribute("popovertarget")).isEqualTo(panel().getAttribute("id"));
        assertThat(trigger.getAttribute("aria-controls")).isEqualTo(panel().getAttribute("id"));
        assertThat(trigger.getAttribute("aria-haspopup")).isEqualTo("dialog");
        assertThat(trigger.getAttribute("aria-expanded")).isEqualTo("false");
    }

    @Test
    void givenAPopoverWithoutATitle_whenItRenders_thenItShowsItsContentWithoutAHeaderAndBothCanBeUpdated() {
        // given
        SwPopover popover = filters();

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(tester.getTagByWicketId("content").getValue()).isEqualTo("Only overdue");
        assertThat(tester.getTagByWicketId("content").getAttribute("id")).isNotBlank();
        assertThat(tester.getTagByWicketId("filters").getAttribute("id")).isNotBlank();
        assertThat(tester.getTagByWicketId("header")).isNull();
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void whenTheContentFactoryReturnsAnotherIdNothingOrIsMissing_thenThePopoverIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwPopover("p", "Open", id -> new Label("other")));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwPopover("p", "Open", id -> null));
        assertThatNullPointerException().isThrownBy(() -> new SwPopover("p", "Open", null));
    }

    @Test
    void givenATitleAndADescription_whenThePopoverRenders_thenTheyNameAndDescribeThePanel() {
        // given
        SwPopover popover = withTitleAndDescription();

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(panel().getAttribute("aria-labelledby")).isEqualTo(tester.getTagByWicketId("title").getAttribute("id"));
        assertThat(panel().getAttribute("aria-describedby")).isEqualTo(tester.getTagByWicketId("description").getAttribute("id"));
        assertThat(panel().getAttribute("aria-label")).isNull();
    }

    @Test
    void givenATitleAndADescriptionWithMarkupCharacters_whenThePopoverRenders_thenBothAreEscaped() {
        // given
        SwPopover popover = withTitleAndDescription();

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(html()).contains("Project &lt;details&gt;", "Only &lt;you&gt; can see this.");
    }

    @Test
    void givenTheTitleAndDescriptionRemovedAfterRendering_whenThePopoverRendersAgain_thenItsTriggerLabelNamesThePanel() {
        // given
        SwPopover popover = withTitleAndDescription();
        tester.startComponentInPage(popover);
        popover.setTitle((String) null).setDescription("");

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(panel().getAttribute("aria-labelledby")).isNull();
        assertThat(panel().getAttribute("aria-describedby")).isNull();
        assertThat(panel().getAttribute("aria-label")).isEqualTo("Open");
    }

    @ParameterizedTest
    @EnumSource(SwPopover.Side.class)
    void givenASide_whenThePopoverRenders_thenTheInlineSidesAreLogical(SwPopover.Side side) {
        // given
        String expected = switch (side) {
            case START -> "left";
            case END -> "right";
            default -> side.name().toLowerCase(Locale.ROOT);
        };

        // when
        tester.startComponentInPage(new SwPopover("p", "Open", id -> new Label(id)).setSide(side));

        // then
        assertThat(panel().getAttribute("data-side")).isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource(SwPopover.Align.class)
    void givenAnAlignment_whenThePopoverRenders_thenItIsADataAttributeForTheCssAnchor(SwPopover.Align align) {
        // given
        SwPopover popover = new SwPopover("p", "Open", id -> new Label(id)).setAlign(align);

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(panel().getAttribute("data-align")).isEqualTo(align.name().toLowerCase(Locale.ROOT));
    }

    @Test
    void givenAPopoverOnAPage_whenItsContentIsUpdatedOverAjax_thenOnlyTheContentIsReplaced() {
        // given
        tester.startPage(PopoverPage.class);
        String contentId = tester.getTagByWicketId("content").getAttribute("id");

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component id=\"" + contentId + "\"", "Updated").doesNotContain("popovertarget=");
    }

    @Test
    void givenAPopoverOnAPage_whenItIsClosedOverAjax_thenTheResponseClosesItsNativePanelById() {
        // given
        tester.startPage(PopoverPage.class);
        String panelId = panel().getAttribute("id");

        // when
        tester.clickLink("close");

        // then
        assertThat(html()).contains("Shadwick.closePopover(\"" + panelId + "\")");
    }

    @Test
    void givenContentReplacingTheFactorysContent_whenThePopoverRenders_thenItShowsTheNewContent() {
        // given
        SwPopover popover = new SwPopover("p", Model.of("Open"), id -> new Label(id, "Old"))
                .setContent(new Label(SwPopover.CONTENT_ID, "New"));

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(tester.getTagByWicketId("content").getValue()).isEqualTo("New");
    }

    @Test
    void givenTitleAndDescriptionModels_whenThePopoverRenders_thenBothAreDetached() {
        // given
        int[] detaches = {0, 0};
        SwPopover popover = new SwPopover("p", Model.of("Open"), id -> new Label(id, "Body"))
                .setTitle(detachCounting("Title", detaches, 0)).setDescription(detachCounting("Description", detaches, 1));

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(detaches[0]).isPositive();
        assertThat(detaches[1]).isPositive();
    }

    @Test
    void givenAPopover_whenItsSideOrAlignmentIsSetToNull_thenItIsRefused() {
        // given
        SwPopover popover = filters();

        // when / then
        assertThatNullPointerException().isThrownBy(() -> popover.setSide(null));
        assertThatNullPointerException().isThrownBy(() -> popover.setAlign(null));
    }
}

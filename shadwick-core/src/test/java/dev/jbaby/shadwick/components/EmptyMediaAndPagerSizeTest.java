package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Roadmap L5: media other than an icon in an empty state, and a size for the paging navigator's links. */
class EmptyMediaAndPagerSizeTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester frame() {
        return TagTester.createTagByAttribute(html(), "class", "sw-empty-media");
    }

    private void render(SwEmptyState empty) {
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
    }

    private String sizeOf(String label) {
        return TagTester.createTagByAttribute(html(), "aria-label", label).getAttribute("data-size");
    }

    private static SwAvatar avatar() {
        return new SwAvatar(SwEmptyState.MEDIA_ID, "AL");
    }

    @Test
    void givenMedia_whenTheEmptyStateRenders_thenTheMediaShowsAsItIsWithoutTheIconSquare() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setMedia(avatar());

        // when
        render(empty);

        // then
        assertThat(frame().getAttribute("data-variant")).isNull();
        assertThat(frame().getValue()).contains("sw-avatar", "AL").doesNotContain("<svg");
    }

    @Test
    void givenAnIcon_whenTheEmptyStateRenders_thenTheIconHasItsSquare() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setIcon("inbox");

        // when
        render(empty);

        // then
        assertThat(frame().getAttribute("data-variant")).isEqualTo("icon");
        assertThat(frame().getValue()).contains("<svg").doesNotContain("sw-avatar");
    }

    @Test
    void givenARenderedIconReplacedByMedia_whenTheEmptyStateRendersAgain_thenOnlyTheMediaShowsWithoutTheSquare() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setIcon("inbox");
        render(empty);
        empty.setMedia(avatar());

        // when
        render(empty);

        // then
        assertThat(frame().getAttribute("data-variant")).isNull();
        assertThat(frame().getValue()).contains("sw-avatar").doesNotContain("<svg");
    }

    @Test
    void givenRenderedMediaReplacedByAnIcon_whenTheEmptyStateRendersAgain_thenOnlyTheIconShows() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setMedia(avatar());
        render(empty);
        empty.setIcon("inbox");

        // when
        render(empty);

        // then
        assertThat(frame().getValue()).contains("<svg").doesNotContain("sw-avatar");
    }

    @Test
    void givenMediaRemovedAgain_whenTheEmptyStateRenders_thenThereIsNoMediaFrame() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setMedia(new Label(SwEmptyState.MEDIA_ID, "x")).setMedia(null);

        // when
        render(empty);

        // then
        assertThat(html()).doesNotContain("sw-empty-media");
    }

    @Test
    void givenARenderedEmptyStateGivenMediaAndNoIcon_whenItRendersAgain_thenTheMediaStays() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages");
        render(empty);
        empty.setMedia(new Label(SwEmptyState.MEDIA_ID, "Picture")).setIcon(null);

        // when
        render(empty);

        // then
        assertThat(frame().getValue()).contains("Picture");
    }

    @Test
    void givenMediaThatHidesItself_whenTheEmptyStateRenders_thenThereIsNoEmptyFrame() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setMedia(new SwAvatar(SwEmptyState.MEDIA_ID, "AL") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(false);
            }
        });

        // when
        render(empty);

        // then
        assertThat(html()).doesNotContain("sw-empty-media");
    }

    @Test
    void givenAnEmptyState_whenMediaWithAnotherIdIsSet_thenItIsRefused() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", "No messages");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> empty.setMedia(new Label("avatar", "x")));
    }

    @Test
    void givenASmallPager_whenItRenders_thenItsLinksAreSmallAndItsPageNumbersSmallSquares() {
        // given
        SwPagingNavigator pager = new SwPagingNavigator("pager", new TableAndPaginationTest.Pages()).setSize(ButtonBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(pager);

        // then
        assertThat(sizeOf("Go to previous page")).isEqualTo("sm");
        assertThat(sizeOf("Go to next page")).isEqualTo("sm");
        assertThat(sizeOf("Page 1")).isEqualTo("icon-sm");
    }

    @Test
    void givenADefaultPager_whenItRenders_thenItsLinksHaveTheDefaultSizeAndItsPageNumbersAreSquares() {
        // given
        SwPagingNavigator pager = new SwPagingNavigator("pager", new TableAndPaginationTest.Pages());

        // when
        tester.startComponentInPage(pager);

        // then
        assertThat(sizeOf("Go to next page")).isNull();
        assertThat(sizeOf("Page 1")).isEqualTo("icon");
    }

    @Test
    void givenAPager_whenAnIconSizeIsSet_thenItIsRefusedAndTheSizeStaysTheDefault() {
        // given
        SwPagingNavigator pager = new SwPagingNavigator("pager", new TableAndPaginationTest.Pages());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> pager.setSize(ButtonBehavior.Size.ICON_SMALL));
        assertThat(pager.getSize()).isEqualTo(ButtonBehavior.Size.DEFAULT);
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/** Roadmap L5: media other than an icon in an empty state, and a size for the paging navigator's links. */
class EmptyMediaAndPagerSizeTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() { return tester.getLastResponseAsString(); }

    private TagTester frame() {
        return TagTester.createTagByAttribute(html(), "class", "sw-empty-media");
    }

    @Test
    void mediaShowsAsItIsWithoutTheIconSquare() {
        tester.startComponentInPage(new SwEmptyState("empty", "No messages")
                .setMedia(new SwAvatar(SwEmptyState.MEDIA_ID, "AL")), Markup.of("<div wicket:id='empty'></div>"));
        assertThat(frame().getAttribute("data-variant")).isNull();
        assertThat(frame().getValue()).contains("sw-avatar", "AL").doesNotContain("<svg");
    }

    @Test
    void anIconKeepsItsSquareAndTheTwoReplaceEachOther() {
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setIcon("inbox");
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
        assertThat(frame().getAttribute("data-variant")).isEqualTo("icon");
        assertThat(frame().getValue()).contains("<svg").doesNotContain("sw-avatar");

        empty.setMedia(new SwAvatar(SwEmptyState.MEDIA_ID, "AL"));
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
        assertThat(frame().getAttribute("data-variant")).isNull();
        assertThat(frame().getValue()).contains("sw-avatar").doesNotContain("<svg");

        empty.setIcon("inbox");
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
        assertThat(frame().getValue()).contains("<svg").doesNotContain("sw-avatar");
    }

    @Test
    void withoutIconOrMediaThereIsNoFrame() {
        SwEmptyState empty = new SwEmptyState("empty", "No messages").setMedia(new Label(SwEmptyState.MEDIA_ID, "x"));
        empty.setMedia(null);
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
        assertThat(html()).doesNotContain("sw-empty-media");
        // Removing the icon leaves media in place
        empty.setMedia(new Label(SwEmptyState.MEDIA_ID, "Picture")).setIcon(null);
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));
        assertThat(frame().getValue()).contains("Picture");
    }

    @Test
    void mediaNeedsTheMediaId() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                new SwEmptyState("empty", "No messages").setMedia(new Label("avatar", "x")));
    }

    @Test
    void thePagerSizesItsLinksAndKeepsPageNumbersSquare() {
        var pages = new TableAndPaginationTest.Pages();
        tester.startComponentInPage(new SwPagingNavigator("pager", pages).setSize(ButtonBehavior.Size.SMALL));
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Go to previous page").getAttribute("data-size")).isEqualTo("sm");
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Go to next page").getAttribute("data-size")).isEqualTo("sm");
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Page 1").getAttribute("data-size")).isEqualTo("icon-sm");
    }

    @Test
    void theDefaultPagerIsUnchangedAndOnlyTextSizesAreTaken() {
        var pages = new TableAndPaginationTest.Pages();
        SwPagingNavigator pager = new SwPagingNavigator("pager", pages);
        tester.startComponentInPage(pager);
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Go to next page").getAttribute("data-size")).isNull();
        assertThat(TagTester.createTagByAttribute(html(), "aria-label", "Page 1").getAttribute("data-size")).isEqualTo("icon");
        assertThatIllegalArgumentException().isThrownBy(() -> pager.setSize(ButtonBehavior.Size.ICON_SMALL));
        assertThat(pager.getSize()).isEqualTo(ButtonBehavior.Size.DEFAULT);
    }

    @Test
    void mediaThatHidesItselfLeavesNoEmptyFrame() {
        tester.startComponentInPage(new SwEmptyState("empty", "No messages")
                .setMedia(new SwAvatar(SwEmptyState.MEDIA_ID, "AL") {
                    @Override protected void onConfigure() { super.onConfigure(); setVisible(false); }
                }), Markup.of("<div wicket:id='empty'></div>"));
        assertThat(html()).doesNotContain("sw-empty-media");
    }
}

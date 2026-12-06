package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class AvatarGroupPageTest {
    /** A team member's link, as in "View AL: Ada Lovelace". */
    private static final Pattern TEAM_MEMBER = Pattern.compile("aria-label=\"View [^ ]+: ");
    private static final String AVATAR = "class=\"sw-avatar-group-item\"";

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new ExamplesApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private int count(String text) {
        return count(Pattern.compile(Pattern.quote(text)));
    }

    private int count(Pattern pattern) {
        return (int) pattern.matcher(html()).results().count();
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(AvatarGroupPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((AvatarGroupPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    @Test
    void whenThePageRenders_thenTheTeamShowsThreeMembersAndALinkToTheOtherTwo() {
        // when
        tester.startPage(AvatarGroupPage.class);

        // then
        assertThat(count(TEAM_MEMBER)).isEqualTo(3);
        assertThat(html()).contains("aria-label=\"Show 2 more members (+2)\"");
    }

    @Test
    void givenTheTeam_whenItsOverflowLinkIsFollowed_thenAllFiveMembersShowAndTheLinkIsGone() {
        // given
        tester.startPage(AvatarGroupPage.class);

        // when
        tester.clickLink("team:overflow:more");

        // then
        assertThat(count(TEAM_MEMBER)).isEqualTo(5);
        assertThat(html()).contains("aria-label=\"View SM: Sofía Martínez\"", ">Showing all five team members.<")
                .doesNotContain("aria-label=\"Show 2 more members (+2)\"");
    }

    @Test
    void givenTheTeam_whenAMemberLinkIsFollowed_thenThePageSaysWhoWasSelected() {
        // given
        tester.startPage(AvatarGroupPage.class);

        // when
        tester.clickLink("team:avatars:0:person");

        // then
        assertThat(html()).contains("Selected Ada Lovelace.");
    }

    @Test
    void givenThreeReviewers_whenTheyAreClearedWithAjax_thenTheGroupIsEmptyAndSaysSo() {
        // given
        tester.startPage(AvatarGroupPage.class);

        // when
        tester.executeAjaxEvent("clear", "click");

        // then
        assertThat(count(AVATAR)).isZero();
        assertThat(html()).contains("No reviewers assigned.");
    }

    @Test
    void givenClearedReviewers_whenTheyAreRestoredWithAjax_thenTheGroupShowsThemAgain() {
        // given
        tester.startPage(AvatarGroupPage.class);
        tester.executeAjaxEvent("clear", "click");

        // when
        tester.executeAjaxEvent("restore", "click");

        // then
        assertThat(count(AVATAR)).isEqualTo(3);
        assertThat(html()).doesNotContain("No reviewers assigned.");
    }

    @Test
    void givenThreeReviewers_whenTheGroupIsReplacedWithAjax_thenTheNewLargeGroupShowsTheSameReviewers() {
        // given
        tester.startPage(AvatarGroupPage.class);

        // when
        tester.executeAjaxEvent("replace", "click");

        // then
        assertThat(html()).contains("data-size=\"lg\" aria-label=\"Current reviewers\"");
        assertThat(count(AVATAR)).isEqualTo(3);
    }

    @Test
    void givenARestoredPage_whenAMemberLinkIsFollowed_thenThePageSaysWhoWasSelected() {
        // given
        startRestoredPage();

        // when
        tester.clickLink("team:avatars:1:person");

        // then
        assertThat(html()).contains("Selected Grace Hopper.");
    }

    @Test
    void givenARestoredPageWithClearedReviewers_whenTheyAreRestoredWithAjax_thenTheGroupShowsThemAgain() {
        // given
        startRestoredPage();
        tester.executeAjaxEvent("clear", "click");

        // when
        tester.executeAjaxEvent("restore", "click");

        // then
        assertThat(count(AVATAR)).isEqualTo(3);
    }

    @Test
    void givenARestoredPage_whenTheGroupIsReplacedWithAjax_thenTheNewLargeGroupShowsTheSameReviewers() {
        // given
        startRestoredPage();

        // when
        tester.executeAjaxEvent("replace", "click");

        // then
        assertThat(html()).contains("data-size=\"lg\" aria-label=\"Current reviewers\"");
        assertThat(count(AVATAR)).isEqualTo(3);
    }

    @Test
    void whenTheCatalogIsAskedForThePage_thenItIsAtTheAvatarGroupsRoute() {
        // when
        String route = CatalogPages.find(AvatarGroupPage.class).route();

        // then
        assertThat(route).isEqualTo("avatar-groups");
    }

    @Test
    void whenThePageSourcesAreListed_thenTheyIncludeItsJavaAndMarkup() {
        // when
        var files = ExampleSources.files(AvatarGroupPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains("AvatarGroupPage.java", "AvatarGroupPage.html");
    }
}

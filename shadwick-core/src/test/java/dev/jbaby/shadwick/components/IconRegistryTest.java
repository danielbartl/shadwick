package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** The bundled Lucide icons and their old names, and the lookup order of application and bundled icons. */
class IconRegistryTest {

    private static final String CIRCLE = "<circle cx=\"1\" cy=\"1\" r=\"1\"/>";
    private static final String SQUARE = "<rect width=\"4\" height=\"4\"/>";

    // 0.3.0-SNAPSHOT bundled these 147 names (0.2.0 a subset of 70) before every Lucide icon was: each must keep working
    private static final String EARLIER_NAMES = """
            activity archive arrow-down arrow-down-up arrow-left arrow-right arrow-up arrow-up-right at-sign 
            badge-check ban bell bell-off bookmark bot briefcase building-2 calendar calendar-days camera 
            chart-bar chart-column chart-line chart-pie check chevron-down chevron-left chevron-right 
            chevron-up chevrons-up-down circle circle-alert circle-check circle-help circle-plus circle-x 
            clipboard clipboard-list clock cloud code copy credit-card database download ellipsis 
            ellipsis-vertical external-link eye eye-off file file-plus file-question-mark file-text filter flag 
            folder folder-open globe grip-vertical hard-hat heart history house image inbox info key layers 
            layout-dashboard layout-grid life-buoy lightbulb link list list-checks list-filter loader 
            loader-circle lock lock-open log-in log-out mail map-pin maximize-2 menu message-circle 
            message-square minimize-2 minus monitor moon package panel-left paperclip pause pencil phone pin 
            play plus printer receipt redo-2 refresh-cw rotate-ccw rotate-cw save search send server 
            server-crash settings share-2 shield shield-alert shield-check shopping-cart sliders-horizontal 
            sparkles square-pen star sun table tag tags thumbs-up ticket timer trash-2 trending-down 
            trending-up triangle-alert truck undo-2 upload user user-check user-plus user-x users video wallet 
            wrench x zap
            """;

    private WicketTester tester;
    private WicketTester other;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        if (other != null) other.destroy();
        tester.destroy();
    }

    private String rendered(String name) {
        tester.startComponentInPage(new SwIcon("icon", name), Markup.of("<svg wicket:id='icon'></svg>"));
        return tester.getTagByWicketId("icon").getValue();
    }

    static Stream<String> earlierNames() {
        return Stream.of(EARLIER_NAMES.strip().split("\\s+"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"circle-plus", "clipboard-list", "file-question-mark", "hard-hat", "inbox",
            "layout-dashboard", "life-buoy", "loader", "message-circle", "rotate-ccw", "server-crash", "shield-alert",
            "tags", "ticket", "user-plus", "user-x", "wrench"})
    void whenAnIconAHelpDeskNeedsRenders_thenItIsDrawnFromBundledShapes(String name) {
        // when
        String shapes = rendered(name);

        // then
        assertThat(shapes).matches("(<(path|circle|rect|line|polyline|polygon|ellipse) [^<>]*/>)+");
    }

    @ParameterizedTest
    @MethodSource("earlierNames")
    void whenTheMarkupOfANameBundledBeforeEveryLucideIconWasIsMade_thenItIsStillAnSvgOfShapes(String name) {
        // when
        String markup = SwIcon.decorativeMarkup(name);

        // then
        assertThat(markup).containsPattern("<svg [^<>]*>(<(path|circle|rect|line|polyline|polygon|ellipse) [^<>]*/>)+</svg>");
    }

    @Test
    void whenTheIconNamesAreListed_thenTheyAreEveryLucideIconByItsCurrentName() {
        // when
        var names = SwIcon.names();

        // then
        assertThat(names).hasSize(2055).contains("rocket", "trash", "house", "triangle-exclamation-point",
                "circle-exclamation-point", "funnel", "plus", "search");
    }

    @Test
    void whenAnIconNewToLucideRenders_thenItIsDrawn() {
        // when
        String shapes = rendered("rocket");

        // then
        assertThat(shapes).startsWith("<path d=");
    }

    @ParameterizedTest
    @CsvSource({"trash-2, trash", "home, house", "triangle-alert, triangle-exclamation-point"})
    void givenAnOldLucideName_whenItRenders_thenItDrawsTheRenamedIcon(String old, String current) {
        // given
        String renamed = rendered(current);

        // when
        String shapes = rendered(old);

        // then
        assertThat(shapes).isEqualTo(renamed);
    }

    @Test
    void whenTheIconNamesAreListed_thenOldNamesAreLeftOut() {
        // when
        var names = SwIcon.names();

        // then
        assertThat(names).doesNotContain("trash-2", "home", "triangle-alert");
    }

    @Test
    void whenAnIconNameIsMisspelt_thenItFailsWithTheClosestNamesAndTheIconListInAShortMessage() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "serach"))
                .withMessageStartingWith("No icon \"serach\"; did you mean search")
                .withMessageContaining("https://lucide.dev/icons/").withMessageContaining("Lucide 1.73.0")
                .satisfies(error -> assertThat(error.getMessage()).hasSizeLessThan(300));
    }

    @Test
    void whenAnUnknownNameIsCloseToAnOldName_thenTheOldNameIsSuggestedToo() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "trash-3"))
                .withMessageStartingWith("No icon \"trash-3\"; did you mean trash-2, trash? The bundled icons");
    }

    @Test
    void whenAnUnknownNameIsCloseToNothing_thenTheMessageOnlyPointsToTheIconList() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "qqqqqqqqqq"))
                .withMessage("No icon \"qqqqqqqqqq\". The bundled icons are Lucide 1.73.0's, by the names on https://lucide.dev/icons/");
    }

    @Test
    void givenApplicationIconsUnderCurrentAndOldNames_whenTheyRenderByOldName_thenTheApplicationsIconsAreDrawn() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("trash", CIRCLE).registerIcon("home", SQUARE);

        // when
        String trash = rendered("trash-2");
        String home = rendered("home");

        // then
        assertThat(trash).isEqualTo(CIRCLE);
        assertThat(home).isEqualTo(SQUARE);
    }

    @Test
    void givenAnApplicationIconUnderAnOldName_whenTheCurrentNameRenders_thenTheBundledIconIsDrawn() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("home", SQUARE);

        // when
        String house = rendered("house");

        // then
        assertThat(house).isNotEqualTo(SQUARE);
    }

    @Test
    void givenApplicationIcons_whenTheyRender_thenTheyAreFoundBeforeTheBundledOnes() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("plus", CIRCLE).registerIcon("app-only-icon", SQUARE);

        // when
        String plus = rendered("plus");
        String appOnly = rendered("app-only-icon");

        // then
        assertThat(plus).isEqualTo(CIRCLE);
        assertThat(appOnly).isEqualTo(SQUARE);
    }

    @Test
    void givenAnApplicationIcon_whenTheNamesAreListedAndItsMarkupIsMade_thenItIsListedAndDecorative() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("app-only-icon", SQUARE);

        // when
        var names = SwIcon.names();
        String markup = SwIcon.decorativeMarkup("app-only-icon");

        // then
        assertThat(names).contains("app-only-icon", "plus", "search");
        assertThat(markup).contains(SQUARE).contains("aria-hidden=\"true\"");
    }

    @Test
    void givenIconsOfOneApplication_whenAnotherApplicationUsesIcons_thenItSeesOnlyTheBundledOnes() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("plus", CIRCLE).registerIcon("app-only-icon", SQUARE);

        // when
        other = new WicketTester();
        var names = SwIcon.names();
        other.startComponentInPage(new SwIcon("icon", "plus"), Markup.of("<svg wicket:id='icon'></svg>"));

        // then
        assertThat(names).doesNotContain("app-only-icon");
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "app-only-icon"));
        assertThat(other.getTagByWicketId("icon").getValue()).isEqualTo("<path d=\"M5 12h14\"/><path d=\"M12 5v14\"/>");
    }
}

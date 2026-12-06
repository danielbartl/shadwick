package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

/** The bundled Lucide icons and their old names, and the lookup order of application and bundled icons. */
class IconRegistryTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String rendered(String name) {
        tester.startComponentInPage(new SwIcon("icon", name), Markup.of("<svg wicket:id='icon'></svg>"));
        return tester.getTagByWicketId("icon").getValue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"circle-plus", "clipboard-list", "file-question-mark", "hard-hat", "inbox",
            "layout-dashboard", "life-buoy", "loader", "message-circle", "rotate-ccw", "server-crash", "shield-alert",
            "tags", "ticket", "user-plus", "user-x", "wrench"})
    void theIconsAHelpDeskNeedsAreBundled(String name) {
        assertThat(rendered(name)).matches("(<(path|circle|rect|line|polyline|polygon|ellipse) [^<>]*/>)+");
    }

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

    @Test
    void everyIconBundledBeforeStillRenders() {
        for (String name : EARLIER_NAMES.strip().split("\\s+")) {
            assertThat(SwIcon.decorativeMarkup(name)).as(name)
                    .containsPattern("<svg [^<>]*>(<(path|circle|rect|line|polyline|polygon|ellipse) [^<>]*/>)+</svg>");
        }
    }

    @Test
    void everyLucideIconIsBundledByItsCurrentName() {
        assertThat(SwIcon.names()).hasSize(2055).contains("rocket", "trash", "house", "triangle-exclamation-point",
                "circle-exclamation-point", "funnel", "plus", "search");
        assertThat(rendered("rocket")).startsWith("<path d=");
    }

    @Test
    void anOldLucideNameRendersTheRenamedIconButIsntListed() {
        assertThat(rendered("trash-2")).isEqualTo(rendered("trash"));
        assertThat(rendered("home")).isEqualTo(rendered("house"));
        assertThat(rendered("triangle-alert")).isEqualTo(rendered("triangle-exclamation-point"));
        assertThat(SwIcon.names()).doesNotContain("trash-2", "home", "triangle-alert");
    }

    @Test
    void anUnknownNameFailsWithTheClosestNamesInsteadOfAllOfThem() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "serach"))
                .withMessageStartingWith("No icon \"serach\"; did you mean search")
                .withMessageContaining("https://lucide.dev/icons/").withMessageContaining("Lucide 1.73.0")
                .satisfies(error -> assertThat(error.getMessage()).hasSizeLessThan(300));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "trash-3"))
                .withMessageStartingWith("No icon \"trash-3\"; did you mean trash-2, trash? The bundled icons");
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "qqqqqqqqqq"))
                .withMessage("No icon \"qqqqqqqqqq\". The bundled icons are Lucide 1.73.0's, by the names on https://lucide.dev/icons/");
    }

    @Test
    void anApplicationsIconReplacesABundledOneAlsoUnderItsOldName() {
        Shadwick.install(tester.getApplication())
                .registerIcon("trash", "<circle cx=\"1\" cy=\"1\" r=\"1\"/>")
                .registerIcon("home", "<rect width=\"4\" height=\"4\"/>");
        assertThat(rendered("trash-2")).isEqualTo("<circle cx=\"1\" cy=\"1\" r=\"1\"/>");
        assertThat(rendered("home")).isEqualTo("<rect width=\"4\" height=\"4\"/>");
        assertThat(rendered("house")).isNotEqualTo("<rect width=\"4\" height=\"4\"/>");
    }

    @Test
    void anApplicationsIconIsFoundFirstAndOnlyInThatApplication() {
        Shadwick.install(tester.getApplication())
                .registerIcon("plus", "<circle cx=\"1\" cy=\"1\" r=\"1\"/>")
                .registerIcon("app-only-icon", "<rect width=\"4\" height=\"4\"/>");
        assertThat(rendered("plus")).isEqualTo("<circle cx=\"1\" cy=\"1\" r=\"1\"/>");
        assertThat(rendered("app-only-icon")).isEqualTo("<rect width=\"4\" height=\"4\"/>");
        assertThat(SwIcon.names()).contains("app-only-icon", "plus", "search");
        assertThat(SwIcon.decorativeMarkup("app-only-icon")).contains("<rect width=\"4\" height=\"4\"/>")
                .contains("aria-hidden=\"true\"");

        WicketTester other = new WicketTester();
        try {
            assertThat(SwIcon.names()).doesNotContain("app-only-icon");
            assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "app-only-icon"));
            other.startComponentInPage(new SwIcon("icon", "plus"), Markup.of("<svg wicket:id='icon'></svg>"));
            assertThat(other.getTagByWicketId("icon").getValue()).isEqualTo("<path d=\"M5 12h14\"/><path d=\"M12 5v14\"/>");
        } finally {
            other.destroy();
        }
    }
}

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

/** The bundled icons added in 0.3.0, and the lookup order of application, JVM-wide and bundled icons. */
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
        assertThat(SwIcon.names()).contains(name);
        assertThat(rendered(name)).matches("(<(path|circle|rect|line|polyline|polygon|ellipse) [^<>]*/>)+");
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

    @Test
    void anApplicationsIconAlsoReplacesOneRegisteredForTheWholeJvm() {
        SwIcon.register("jvm-wide-test-icon", "<circle cx=\"12\" cy=\"12\" r=\"10\"/>");
        assertThat(rendered("jvm-wide-test-icon")).isEqualTo("<circle cx=\"12\" cy=\"12\" r=\"10\"/>");
        Shadwick.install(tester.getApplication()).registerIcon("jvm-wide-test-icon", "<path d=\"M5 12h14\"/>");
        assertThat(rendered("jvm-wide-test-icon")).isEqualTo("<path d=\"M5 12h14\"/>");
    }
}

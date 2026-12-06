package dev.jbaby.shadwick.components;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The theming guide's last step: a subclass with its own template (the guide's {@code InlineEmptyState}) and a markup
 * variation of it. The component's Java still fills the template, and the sw- classes keep the styling hooks.
 */
class OwnMarkupTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    @Test
    void givenASubclassWithItsOwnTemplate_whenItRenders_thenTheComponentsJavaFillsItAndTheHooksStay() {
        // given
        SwEmptyState empty = new InlineEmptyState("empty", "No invoices", "Invoices you send appear here.")
                .setIcon("inbox").setHeadingLevel(2);

        // when
        tester.startComponentInPage(empty, Markup.of("<div wicket:id='empty'></div>"));

        // then
        TagTester root = TagTester.createTagByAttribute(html(), "class", "sw-empty inline-empty");
        assertThat(root).isNotNull();
        assertThat(root.getValue()).containsSubsequence("sw-empty-media", "<svg", "sw-empty-header", "No invoices",
                "Invoices you send appear here.");
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-empty-title").getName()).isEqualTo("h2");
    }

    @Test
    void givenAVariation_whenTheSubclassRenders_thenItUsesTheVariationsTemplate() {
        // given
        SwEmptyState compact = new InlineEmptyState("empty", "No invoices", null) {
            @Override
            public String getVariation() {
                return "compact";
            }
        };

        // when
        tester.startComponentInPage(compact, Markup.of("<div wicket:id='empty'></div>"));

        // then
        assertThat(TagTester.createTagByAttribute(html(), "class", "sw-empty inline-empty compact-empty")).isNotNull();
    }

    /** The theming guide's example. */
    static class InlineEmptyState extends SwEmptyState {
        InlineEmptyState(String id, String title, String message) {
            super(id, title, message);
        }
    }
}

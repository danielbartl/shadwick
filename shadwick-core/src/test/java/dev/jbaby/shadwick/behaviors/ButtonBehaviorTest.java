package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.ButtonPage;
import dev.jbaby.shadwick.Sw;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ButtonBehaviorTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private static Link<Void> link(ButtonBehavior behavior) {
        Link<Void> link = new Link<>("button") {
            @Override
            public void onClick() {
            }
        };
        link.add(behavior);
        return link;
    }

    /** Renders a link with the behavior on this tag, and returns the tag as rendered. */
    private TagTester render(ButtonBehavior behavior, String tag) {
        return render(link(behavior), "<" + tag + " wicket:id=\"button\">Save</" + tag + ">");
    }

    private TagTester render(Link<Void> link, String markup) {
        tester.startComponentInPage(link, Markup.of(markup));
        return tester.getTagByWicketId("button");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "button"})
    void givenTheDefaults_whenTheButtonRenders_thenItHasOnlyTheClass(String tag) {
        // given
        ButtonBehavior behavior = Sw.Behaviors.button();

        // when
        TagTester button = render(behavior, tag);

        // then
        assertThat(button.getAttribute("class")).isEqualTo("sw-button");
        assertThat(button.getAttribute("data-variant")).isNull();
        assertThat(button.getAttribute("data-size")).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Variant.class, names = "DEFAULT", mode = EnumSource.Mode.EXCLUDE)
    void givenAVariant_whenTheButtonRenders_thenTheVariantIsADataAttribute(ButtonBehavior.Variant variant) {
        // given
        ButtonBehavior behavior = Sw.Behaviors.button(variant);

        // when
        TagTester button = render(behavior, "button");

        // then
        assertThat(button.getAttribute("data-variant")).isEqualTo(variant.name().toLowerCase());
    }

    @ParameterizedTest
    @CsvSource({"SMALL, sm", "LARGE, lg", "EXTRA_SMALL, xs", "ICON, icon", "ICON_EXTRA_SMALL, icon-xs",
            "ICON_SMALL, icon-sm", "ICON_LARGE, icon-lg"})
    void givenASize_whenTheButtonRenders_thenItsDataSizeIsShadcns(ButtonBehavior.Size size, String shadcn) {
        // given
        ButtonBehavior behavior = new ButtonBehavior().setSize(size);

        // when
        TagTester button = render(behavior, "a");

        // then
        assertThat(button.getAttribute("data-size")).isEqualTo(shadcn);
    }

    @Test
    void whenTheSizesAreListed_thenTheyGoFromSmallToLargeTextButtonsFirst() {
        // when
        ButtonBehavior.Size[] sizes = ButtonBehavior.Size.values();

        // then
        assertThat(sizes).extracting(ButtonBehavior.Size::name).containsExactly(
                "EXTRA_SMALL", "SMALL", "DEFAULT", "LARGE", "ICON_EXTRA_SMALL", "ICON_SMALL", "ICON", "ICON_LARGE");
    }

    @Test
    void givenAnOutlineIconButton_whenItRenders_thenItIsSquareAndOutlined() {
        // given
        Link<Void> link = link(new ButtonBehavior(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.ICON));

        // when
        TagTester button = render(link, "<button wicket:id=\"button\" aria-label=\"Delete\"><svg></svg></button>");

        // then
        assertThat(button.getAttribute("data-size")).isEqualTo("icon");
        assertThat(button.getAttribute("data-variant")).isEqualTo("outline");
    }

    @Test
    void givenMarkupWithItsOwnClass_whenTheButtonRenders_thenThatClassStays() {
        // given
        Link<Void> link = link(Sw.Behaviors.button());

        // when
        TagTester button = render(link, "<a wicket:id=\"button\" class=\"wide\">Save</a>");

        // then
        assertThat(button.getAttribute("class")).isEqualTo("wide sw-button");
    }

    @Test
    void givenADisabledLink_whenItRenders_thenItIsAriaDisabledWithoutAnHref() {
        // given
        Link<Void> link = link(Sw.Behaviors.button());
        link.setEnabled(false);

        // when
        TagTester button = render(link, "<a wicket:id=\"button\">Save</a>");

        // then
        assertThat(button.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(button.getAttribute("href")).isNull();
    }

    @Test
    void givenAnEnabledLink_whenItRenders_thenItIsNotAriaDisabled() {
        // given
        ButtonBehavior behavior = Sw.Behaviors.button();

        // when
        TagTester button = render(behavior, "a");

        // then
        assertThat(button.getAttribute("aria-disabled")).isNull();
    }

    @Test
    void givenNoShadwickInstall_whenAPageWithAButtonRenders_thenTheButtonAddsTheStylesheet() {
        // given
        Class<ButtonPage> page = ButtonPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getLastResponseAsString()).containsPattern("css/shadwick-vega[^\"]*\\.css");
    }

    @Test
    void givenAVariantAndASize_whenTheButtonRenders_thenItHasNoInlineStylesOrHandlers() {
        // given
        ButtonBehavior behavior = Sw.Behaviors.button(ButtonBehavior.Variant.DESTRUCTIVE).setSize(ButtonBehavior.Size.LARGE);

        // when
        render(behavior, "button");

        // then
        assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.*;
import org.apache.wicket.Component;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** API and rendered semantics, following Wicket Oat's GeneralComponentsTest and icon tests. */
class DisplayComponentsTest {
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

    private TagTester tag(String id) {
        return tester.getTagByWicketId(id);
    }

    private void renderOn(Component component, String markup) {
        tester.startComponentInPage(component, Markup.of(markup));
    }

    private TagTester empty() {
        return TagTester.createTagByAttribute(html(), "class", "sw-empty");
    }

    private static SwEmptyState noProjects() {
        return new SwEmptyState("empty", "No projects", "Create your first project.").setIcon("folder");
    }

    @ParameterizedTest
    @EnumSource(BadgeBehavior.Variant.class)
    void givenAVariant_whenABadgeWithMarkupCharactersRenders_thenItHasTheVariantAndAnEscapedLabel(BadgeBehavior.Variant variant) {
        // given
        SwBadge badge = new SwBadge("badge", "<New>", variant);

        // when
        tester.startComponentInPage(badge);

        // then
        assertThat(tag("badge").getAttribute("class")).contains("sw-badge");
        assertThat(tag("badge").getAttribute("data-variant")).isEqualTo(variant.value());
        assertThat(tag("badge").getValue()).isEqualTo("&lt;New&gt;");
    }

    @ParameterizedTest
    @EnumSource(AlertBehavior.Variant.class)
    void givenAVariant_whenAnAlertWithMarkupRenders_thenItIsAnAlertWithTheVariantAndAnEscapedMessage(AlertBehavior.Variant variant) {
        // given
        SwAlert alert = new SwAlert("alert", "<script>unsafe</script>", variant);

        // when
        tester.startComponentInPage(alert);

        // then
        assertThat(tag("alert").getAttribute("role")).isEqualTo("alert");
        assertThat(tag("alert").getAttribute("data-variant")).isEqualTo(variant.value());
        assertThat(html()).contains("&lt;script&gt;unsafe&lt;/script&gt;");
    }

    @Test
    void givenTheApplicationsArticle_whenTheSmallCardBehaviorStylesIt_thenItKeepsItsClassAndChildren() {
        // given
        WebMarkupContainer card = new WebMarkupContainer("card");
        card.add(new Label("title", "My card"));
        card.add(Sw.Behaviors.card().setSize(CardBehavior.Size.SMALL));

        // when
        renderOn(card, "<article wicket:id='card' class='app-card'><h2 wicket:id='title' class='sw-card-title'></h2></article>");

        // then
        assertThat(tag("card").getAttribute("class")).isEqualTo("app-card sw-card");
        assertThat(tag("card").getAttribute("data-size")).isEqualTo("sm");
        assertThat(tag("title").getValue()).isEqualTo("My card");
    }

    @Test
    void givenACardWithTheApplicationsContent_whenItRenders_thenItKeepsTheContent() {
        // given
        SwCard card = new SwCard("card").setSize(CardBehavior.Size.SMALL);
        card.add(new Label("content", "Details"));

        // when
        renderOn(card, "<article wicket:id='card'><p wicket:id='content' class='sw-card-content'></p></article>");

        // then
        assertThat(tag("content").getValue()).isEqualTo("Details");
        assertThat(tag("card").getAttribute("class")).isEqualTo("sw-card");
    }

    @Test
    void givenAVariantModel_whenTheBadgeRenders_thenItHasTheVariantAndTheModelIsDetached() {
        // given
        boolean[] detached = {false};
        IModel<BadgeBehavior.Variant> variant = new Model<>(BadgeBehavior.Variant.DESTRUCTIVE) {
            @Override
            public void detach() {
                detached[0] = true;
            }
        };

        // when
        tester.startComponentInPage(new SwBadge("badge", Model.of("New"), variant));

        // then
        assertThat(tag("badge").getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(detached[0]).isTrue();
    }

    @Test
    void givenARenderedBadgeWhoseVariantModelChanged_whenItRendersAgain_thenItHasTheNewVariant() {
        // given
        IModel<BadgeBehavior.Variant> variant = Model.of(BadgeBehavior.Variant.DESTRUCTIVE);
        SwBadge badge = new SwBadge("badge", Model.of("New"), variant);
        tester.startComponentInPage(badge);
        variant.setObject(BadgeBehavior.Variant.DEFAULT);

        // when
        tester.startComponentInPage(badge);

        // then
        assertThat(tag("badge").getAttribute("data-variant")).isNull();
    }

    @ParameterizedTest
    @EnumSource(names = {"SUCCESS", "INFO", "WARNING"})
    void whenAStatusVariantIsReadForAlertsAndBadges_thenBothHaveItsLowerCaseName(AlertBehavior.Variant status) {
        // when
        String alert = status.value();
        String badge = BadgeBehavior.Variant.valueOf(status.name()).value();

        // then
        assertThat(alert).isEqualTo(status.name().toLowerCase(Locale.ROOT));
        assertThat(badge).isEqualTo(alert);
    }

    @ParameterizedTest
    @EnumSource(names = {"SUCCESS", "INFO", "WARNING"})
    void givenAStatusVariant_whenABadgeRenders_thenItHasIt(BadgeBehavior.Variant status) {
        // given
        SwBadge badge = new SwBadge("badge", "Paid", status);

        // when
        tester.startComponentInPage(badge);

        // then
        assertThat(tag("badge").getAttribute("data-variant")).isEqualTo(status.value());
    }

    @ParameterizedTest
    @EnumSource(names = {"SUCCESS", "INFO", "WARNING"})
    void givenAStatusVariant_whenAnAlertRenders_thenItIsAnAlertWithIt(AlertBehavior.Variant status) {
        // given
        SwAlert alert = new SwAlert("alert", "Saved.", status);

        // when
        tester.startComponentInPage(alert);

        // then
        assertThat(tag("alert").getAttribute("data-variant")).isEqualTo(status.value());
        assertThat(tag("alert").getAttribute("role")).isEqualTo("alert");
    }

    @Test
    void whenADecorativeSeparatorRenders_thenItIsHiddenFromAssistiveTechnology() {
        // when
        tester.startComponentInPage(new SwSeparator("separator"));

        // then
        assertThat(tag("separator").getAttribute("role")).isEqualTo("none");
        assertThat(tag("separator").getAttribute("aria-orientation")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"HORIZONTAL,", "VERTICAL, vertical"})
    void givenAnOrientation_whenASemanticSeparatorRenders_thenItIsASeparatorNamingOnlyTheVerticalOrientation(
            SeparatorBehavior.Orientation orientation, String expected) {
        // given
        SwSeparator separator = new SwSeparator("separator").setDecorative(false).setOrientation(orientation);

        // when
        tester.startComponentInPage(separator);

        // then
        assertThat(tag("separator").getAttribute("role")).isEqualTo("separator");
        assertThat(tag("separator").getAttribute("aria-orientation")).isEqualTo(expected);
    }

    @Test
    void givenAMarkupCharacter_whenAKeyRenders_thenItIsAnEscapedKbd() {
        // given
        SwKbd key = new SwKbd("key", "<");

        // when
        renderOn(key, "<kbd wicket:id='key'></kbd>");

        // then
        assertThat(tag("key").getName()).isEqualTo("kbd");
        assertThat(tag("key").getValue()).isEqualTo("&lt;");
    }

    @ParameterizedTest
    @EnumSource(SkeletonBehavior.Shape.class)
    void givenAShape_whenASkeletonRenders_thenItIsDecorative(SkeletonBehavior.Shape shape) {
        // given
        SwSkeleton skeleton = new SwSkeleton("skeleton", shape);

        // when
        tester.startComponentInPage(skeleton);

        // then
        assertThat(tag("skeleton").getAttribute("aria-hidden")).isEqualTo("true");
    }

    @ParameterizedTest
    @EnumSource(SpinnerBehavior.Size.class)
    void givenASize_whenASpinnerRenders_thenItIsANamedLoadingStatusDrawnAsAnSvg(SpinnerBehavior.Size size) {
        // given
        SwSpinner spinner = new SwSpinner("spinner", size);

        // when
        renderOn(spinner, "<svg wicket:id='spinner'></svg>");

        // then
        assertThat(tag("spinner").getAttribute("role")).isEqualTo("status");
        assertThat(tag("spinner").getAttribute("aria-label")).isEqualTo("Loading");
        assertThat(tag("spinner").getAttribute("aria-hidden")).isNull();
        assertThat(tag("spinner").getValue()).contains("<path");
    }

    @Test
    void givenALabelAndAWrapperTag_whenASpinnerRenders_thenTheWrapperAndTheSvgAreNamedByIt() {
        // given
        SwSpinner spinner = new SwSpinner("spinner").setLabel("Loading projects");

        // when
        renderOn(spinner, "<span wicket:id='spinner'></span>");

        // then
        assertThat(tag("spinner").getAttribute("aria-label")).isEqualTo("Loading projects");
        assertThat(tag("spinner").getChild("svg").getAttribute("aria-label")).isEqualTo("Loading projects");
    }

    @Test
    void whenAnIconRenders_thenItIsAnInlineDecorativeSvg() {
        // when
        renderOn(new SwIcon("icon", "pencil"), "<svg wicket:id='icon'></svg>");

        // then
        assertThat(tag("icon").getAttribute("viewBox")).isEqualTo("0 0 24 24");
        assertThat(tag("icon").getAttribute("aria-hidden")).isEqualTo("true");
        assertThat(tag("icon").getValue()).startsWith("<path");
    }

    @Test
    void whenTheIconNamesAreListed_thenTheyIncludeCommonIcons() {
        // when
        var names = SwIcon.names();

        // then
        assertThat(names).contains("plus", "search", "chart-line", "loader-circle");
    }

    @Test
    void givenALabelWithQuotes_whenAnIconRenders_thenItIsNamedByTheEscapedLabel() {
        // given
        SwIcon icon = new SwIcon("icon", Model.of("pencil")).setLabel("Delete \"project\"");

        // when
        renderOn(icon, "<svg wicket:id='icon'></svg>");

        // then
        assertThat(tag("icon").getAttribute("aria-label")).isEqualTo("Delete \"project\"");
        assertThat(html()).contains("aria-label=\"Delete &quot;project&quot;\"");
    }

    @Test
    void givenARenderedIconWhoseNameModelChanged_whenItRendersAgain_thenItDrawsTheNewIcon() {
        // given
        Model<String> iconName = Model.of("pencil");
        SwIcon icon = new SwIcon("icon", iconName);
        renderOn(icon, "<svg wicket:id='icon'></svg>");
        iconName.setObject("search");

        // when
        renderOn(icon, "<svg wicket:id='icon'></svg>");

        // then
        assertThat(tag("icon").getValue()).contains("<circle");
    }

    @Test
    void whenAnIconHasAnUnknownName_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SwIcon("icon", "unknown-icon"));
    }

    @Test
    void givenAnApplicationIcon_whenItRendersInsideASpan_thenItsShapesAreDrawn() {
        // given
        Shadwick.install(tester.getApplication()).registerIcon("test-brand", "<circle cx=\"12\" cy=\"12\" r=\"10\"/>");

        // when
        renderOn(new SwIcon("icon", "test-brand"), "<span wicket:id='icon'></span>");

        // then
        assertThat(tag("icon").getChild("svg").getValue()).contains("<circle");
    }

    @Test
    void givenASizeAndAStrokeWidth_whenTheIconRendersOnAnSvg_thenTheSvgHasThemReplacingItsOwnWidth() {
        // given
        SwIcon icon = new SwIcon("icon", "pencil").setSize(20).setStrokeWidth(1.5);

        // when
        renderOn(icon, "<svg wicket:id='icon' width='99'></svg>");

        // then
        assertThat(tag("icon").getAttribute("width")).isEqualTo("20");
        assertThat(tag("icon").getAttribute("height")).isEqualTo("20");
        assertThat(tag("icon").getAttribute("data-icon-size")).isEqualTo("20");
        assertThat(tag("icon").getAttribute("stroke-width")).isEqualTo("1.5");
    }

    @Test
    void givenASizeAndAStrokeWidthWithTrailingZeros_whenTheIconRendersInsideASpan_thenItsSvgHasThemWithoutStyles() {
        // given
        SwIcon icon = new SwIcon("icon", "pencil").setSize(32).setStrokeWidth(new BigDecimal("2.50"));

        // when
        renderOn(icon, "<span wicket:id='icon'></span>");

        // then
        TagTester svg = tag("icon").getChild("svg");
        assertThat(svg.getAttribute("width")).isEqualTo("32");
        assertThat(svg.getAttribute("data-icon-size")).isEqualTo("32");
        assertThat(svg.getAttribute("stroke-width")).isEqualTo("2.5");
        assertThat(html()).doesNotContain("style=");
    }

    @Test
    void givenSizeAndStrokeWidthSetBackToNull_whenTheIconRenders_thenItFollowsTheTextWithTheDefaultStroke() {
        // given
        SwIcon icon = new SwIcon("icon", "pencil").setSize(20).setStrokeWidth(3);
        icon.setSize(null).setStrokeWidth(null);

        // when
        renderOn(icon, "<svg wicket:id='icon'></svg>");

        // then
        assertThat(tag("icon").getAttribute("data-icon-size")).isNull();
        assertThat(tag("icon").getAttribute("width")).isNull();
        assertThat(tag("icon").getAttribute("stroke-width")).isEqualTo("2");
    }

    @Test
    void givenAnIcon_whenASizeOrStrokeWidthOutsideItsRangeIsSet_thenItIsRefused() {
        // given
        SwIcon icon = new SwIcon("icon", "pencil");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setSize(0));
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setSize(1025));
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setStrokeWidth(0));
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setStrokeWidth(Double.NaN));
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setStrokeWidth(Double.POSITIVE_INFINITY));
        assertThatIllegalArgumentException().isThrownBy(() -> icon.setStrokeWidth(25));
    }

    @Test
    void givenAnEmptyState_whenItRenders_thenItHasItsDashedOutline() {
        // given
        SwEmptyState empty = noProjects();

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(empty.isBorder()).isTrue();
        assertThat(empty().hasAttribute("data-border")).isTrue();
    }

    @Test
    void givenAnEmptyStateWithoutBorder_whenItRenders_thenItHasNoOutlineButAllItsParts() {
        // given
        SwEmptyState empty = noProjects().setBorder(false);

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(empty().hasAttribute("data-border")).isFalse();
        assertThat(tag("title").getValue()).isEqualTo("No projects");
        assertThat(tag("message").getValue()).isEqualTo("Create your first project.");
        assertThat(tag("mediaFrame")).isNotNull();
    }

    @Test
    void givenAnEmptyDescriptionModel_whenTheEmptyStateRenders_thenItHasNoMessage() {
        // given
        SwEmptyState empty = new SwEmptyState("empty", Model.of("No projects"), Model.of()).setIcon("folder");

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(tag("message")).isNull();
    }

    @Test
    void givenARenderedEmptyStateWhoseDescriptionWasSet_whenItRendersAgain_thenItShowsTheMessage() {
        // given
        Model<String> description = Model.of();
        SwEmptyState empty = new SwEmptyState("empty", Model.of("No projects"), description).setIcon("folder");
        tester.startComponentInPage(empty);
        description.setObject("Create your first project.");

        // when
        tester.startComponentInPage(empty);

        // then
        assertThat(tag("message").getValue()).isEqualTo("Create your first project.");
        assertThat(tag("mediaFrame")).isNotNull();
    }

    @Test
    void givenNoPicture_whenALargeAvatarRenders_thenItShowsTheInitialsNamedByTheLabel() {
        // given
        SwAvatar avatar = new SwAvatar("avatar", null, Model.of("AL"), SwAvatar.Size.LARGE).setLabel("Ada Lovelace");

        // when
        tester.startComponentInPage(avatar);

        // then
        assertThat(tag("img")).isNull();
        assertThat(tag("initials").getValue()).isEqualTo("AL");
        assertThat(tag("container").getAttribute("data-size")).isEqualTo("lg");
        assertThat(tag("initials").getAttribute("aria-label")).isEqualTo("Ada Lovelace");
    }

    @Test
    void givenAPicture_whenTheAvatarRenders_thenItShowsThePictureNamedByTheInitials() {
        // given
        SwAvatar avatar = new SwAvatar("avatar", Model.of("/ada.png"), Model.of("AL"), SwAvatar.Size.DEFAULT);

        // when
        tester.startComponentInPage(avatar);

        // then
        assertThat(tag("img").getAttribute("src")).isEqualTo("/ada.png");
        assertThat(tag("img").getAttribute("alt")).isEqualTo("AL");
    }

    @Test
    void givenARenderedAvatarWhosePictureBecameBlankAndInitialsChanged_whenItRendersAgain_thenItShowsTheNewInitials() {
        // given
        Model<String> url = Model.of("/ada.png");
        Model<String> initials = Model.of("AL");
        SwAvatar avatar = new SwAvatar("avatar", url, initials, SwAvatar.Size.DEFAULT);
        tester.startComponentInPage(avatar);
        url.setObject(" ");
        initials.setObject("GH");

        // when
        tester.startComponentInPage(avatar);

        // then
        assertThat(tag("img")).isNull();
        assertThat(tag("initials").getValue()).isEqualTo("GH");
    }

    @Test
    void whenInitialsAreMadeOfNames_thenTheyAreTheWholeFirstCharactersOfTheFirstAndLastWords() {
        // when / then
        assertThat(SwAvatar.initialsOf("Ada Augusta Lovelace")).isEqualTo("AL");
        assertThat(SwAvatar.initialsOf("\u3000grace\u3000hopper\u3000")).isEqualTo("GH");
        assertThat(SwAvatar.initialsOf(null)).isEqualTo("?");
        assertThat(SwAvatar.initialsOf("😀 Person")).isEqualTo("😀P");
    }
}

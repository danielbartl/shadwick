package dev.jbaby.shadwick;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** The bundles the build compiled from src/main/tailwind: one per skin and bundle, each also minified. */
class CssBundleTest {

    // Anything up to the next top-level rule, so a match stays inside one rule even across its nested @supports blocks
    private static final String IN_RULE = "(?:(?!\\n  [.:@])[\\s\\S])*";

    /** Every skin with every bundle. */
    static Stream<Arguments> bundles() {
        return Arrays.stream(Skin.values()).flatMap(skin -> Arrays.stream(Bundle.values()).map(bundle -> Arguments.of(skin, bundle)));
    }

    /** Every skin's embedded bundle, plain and minified. */
    static Stream<Arguments> embeddedBundles() {
        return Arrays.stream(Skin.values()).flatMap(skin -> Stream.of(".css", ".min.css").map(suffix -> Arguments.of(skin, suffix)));
    }

    /** Every skin with every bundle and status. */
    static Stream<Arguments> statuses() {
        return bundles().flatMap(arguments -> Stream.of("success", "info", "warning")
                .map(status -> Arguments.of(arguments.get()[0], arguments.get()[1], status)));
    }

    /** Every skin with every bundle and rich toast colour. */
    static Stream<Arguments> richToastColours() {
        return bundles().flatMap(arguments -> Stream.of("success", "info", "warning", "error")
                .map(status -> Arguments.of(arguments.get()[0], arguments.get()[1], status)));
    }

    private static String css(Skin skin, Bundle bundle) throws IOException {
        return read("shadwick-" + skin.id() + bundle.suffix() + ".css");
    }

    private static String read(String name) throws IOException {
        try (InputStream in = Shadwick.class.getResourceAsStream("css/" + name)) {
            assertThat(in).as(name + " on the classpath").isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = Shadwick.class.getResourceAsStream(name)) {
            assertThat(in).as(name + " on the classpath").isNotNull();
            return in.readAllBytes();
        }
    }

    @ParameterizedTest
    @EnumSource(Skin.class)
    void givenASkin_whenItsBundlesAreRead_thenThereIsAPlainAndAMinifiedOne(Skin skin) throws IOException {
        // given
        String name = "shadwick-" + skin.id();

        // when
        String plain = read(name + ".css");
        String minified = read(name + ".min.css");

        // then
        assertThat(plain).isNotBlank();
        assertThat(minified).isNotBlank();
    }

    @ParameterizedTest
    @EnumSource(Skin.class)
    void givenASkin_whenItsBundleIsRead_thenItHasTheLightAndDarkTokensAndTheComponents(Skin skin) throws IOException {
        // given
        Bundle bundle = Bundle.STANDALONE;

        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(":root {").contains(".dark {").contains("--primary:").contains("--radius:");
        assertThat(css).contains(".sw-button", ".sw-field", ".sw-input", ".sw-dialog", ".sw-alert-dialog", ".sw-sheet");
    }

    @ParameterizedTest
    @EnumSource(Skin.class)
    void givenASkin_whenItsMinifiedBundleIsRead_thenEveryClassSelectorIsAComponentsSoApplicationUtilitiesWin(Skin skin) throws IOException {
        // given
        String name = "shadwick-" + skin.id() + ".min.css";

        // when
        // Without comments (the banner's URL) and escaped dots
        String css = read(name).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("url\\([^)]*\\)", "").replace("\\.", "");

        // then
        assertThat(css).doesNotContainPattern("\\.(?!sw-|dark\\b)[a-z][\\w-]*[\\s{:,\\[>~+)]");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenProseLinksAreUnderlinedButButtonStyledLinksAreLeftAlone(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).doesNotContainPattern("&(>| )a(:hover)? \\{")
                .containsPattern("\\.sw-dialog-description \\{[^}]*& a:not\\(\\.sw-button\\) \\{")
                .containsPattern("\\.sw-empty-description \\{[^}]*&>a:not\\(\\.sw-button\\) \\{")
                .containsPattern("\\.sw-accordion-content \\{[^}]*& a:not\\(\\.sw-button\\) \\{");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItStylesShadleafsButtonSizes(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-button[data-size='xs']", ".sw-button[data-size='icon-xs']",
                ".sw-button[data-size='icon-sm']", ".sw-button[data-size='icon-lg']");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenSmallIconButtonsGetATouchHitAreaExceptInInputGroupsAndToasts(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).containsPattern("@media \\(pointer: coarse\\) \\{\\s*:where\\(")
                .contains("max(100%, 2.75rem)")
                // A toast's list scrolls at the edge
                .containsPattern("\\.sw-input-group \\.sw-button::after,\\s*\\.sw-button\\.sw-toast-close::after \\{\\s*content: none");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItStylesSmallAlertDialogsAndTheirIconsWithAMarginOnNarrowPhones(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-alert-dialog[data-size='sm']", ".sw-alert-dialog-media",
                        ".sw-alert-dialog-media[data-variant='destructive']", "flex-wrap: wrap-reverse")
                .containsPattern("max-width: min\\(\\d+rem, calc\\(100% - 2rem\\)\\)");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenTheDefaultIconSizeLeavesAnExplicitSizeAlone(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-icon:where(:not([data-icon-size]))");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItHasSpacedFieldGroupsSideBySideFieldsAndTheFormErrorSummary(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).containsPattern("\\.sw-field-group \\{[^}]*container-type: inline-size")
                .containsPattern("@container field-group \\(width >= 28rem\\)")
                .contains(".sw-field[data-orientation='horizontal']:has(> label.sw-field-label:first-child)")
                .contains(".sw-form-errors-list")
                .containsPattern("\\.sw-field-group \\{\\s*row-gap|\\.sw-field-group \\{\\s*gap");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItLaysOutUploadGridsTheCancelButtonAndPreviewsAsAttachments(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).containsPattern("\\.sw-file-upload\\[data-layout='grid'\\] > \\.sw-file-upload-list \\{\\s*grid-template-columns")
                .contains(".sw-file-upload[data-uploading='sending'] > .sw-file-upload-dropzone > .sw-empty-content > .sw-file-upload-browse")
                .contains(".sw-attachment-media[data-variant='image'] > canvas")
                // The old row identity is gone
                .doesNotContain(".sw-file-upload-name");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItReadsAChartsOwnTickAndPlotMargins(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains("var(--sw-chart-value-tick-margin", "var(--sw-chart-category-tick-margin", "var(--sw-chart-plot-margin");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItSizesCalendarHeatmapDays(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-calendar-heatmap .sw-heatmap-cell", ".sw-calendar-heatmap-month", ".sw-calendar-heatmap .sw-heatmap-plot");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItArrangesTheWorkflowComponentsForNarrowContainersToo(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-wizard-footer", ".sw-filter", ".sw-master-detail-back", ".sw-load-more-batch", ".sw-load-more-count", ".sw-crud-toolbar")
                .containsPattern("@container \\(width < 40rem\\)");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItSpacesTheLayoutHelpersAndStylesMutedAndNumericText(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains(".sw-hstack", ".sw-vstack", ".sw-grid", "--sw-grid-min", "tabular-nums")
                .containsPattern("\\(\\.sw-hstack, \\.sw-vstack, \\.sw-grid\\) \\{\\s*gap:")
                .containsPattern("\\[data-gap='sm'\\] \\{\\s*gap:")
                .containsPattern("\\[data-gap='lg'\\] \\{\\s*gap:")
                .containsPattern("\\.sw-muted \\{[^}]*color: var\\(--muted-foreground\\)");
    }

    @ParameterizedTest
    @MethodSource("statuses")
    void whenABundleIsRead_thenEachStatussBadgesAlertsAndToastIconsUseTheStatusTokens(
            Skin skin, Bundle bundle, String status) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).containsPattern("--" + status + ": oklch\\(")
                .containsPattern("--" + status + "-text: color-mix\\(in oklab, var\\(--" + status + "\\), var\\(--foreground\\) 45%\\)")
                .containsPattern("\\.sw-badge\\[data-variant='" + status + "'\\] \\{" + IN_RULE + "color: var\\(--" + status + "-text\\)")
                .containsPattern("\\.sw-alert\\[data-variant='" + status + "'\\] \\{" + IN_RULE + "color: var\\(--" + status + "-text\\)")
                .containsPattern("\\.sw-toast\\[data-variant='" + status + "'\\] > svg \\{[^}]*color: var\\(--" + status + "-icon\\)");
    }

    @ParameterizedTest
    @MethodSource("richToastColours")
    void whenABundleIsRead_thenRichToastsOfEachStatusUseItsTokens(Skin skin, Bundle bundle, String status)
            throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).containsPattern("\\.sw-toaster\\[data-rich-colors\\] > \\.sw-toast\\[data-variant='" + status
                + "'\\] \\{\\s*border-color: var\\(--" + status + "-border\\);\\s*background-color: var\\(--"
                + status + "-bg\\);\\s*color: var\\(--" + status + "-text\\)");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenErrorsAreColouredFromTheDestructiveTokenAndThereIsNoDestructiveToast(Skin skin, Bundle bundle)
            throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        assertThat(css).contains("--error-text: color-mix(in oklab, var(--destructive)")
                .doesNotContain(".sw-toast[data-variant='destructive']");
    }

    @ParameterizedTest
    @MethodSource("embeddedBundles")
    void givenAnEmbeddedBundle_whenItIsRead_thenItHasTheTokensEveryComponentFamilyAndItsAnimations(Skin skin, String suffix) throws IOException {
        // given
        String name = "shadwick-" + skin.id() + Bundle.EMBEDDED.suffix() + suffix;

        // when
        String css = read(name);

        // then
        assertThat(css).contains("--primary:").contains(".dark").contains(".sw-card")
                .contains(".sw-badge").contains(".sw-alert").contains(".sw-avatar")
                .contains(".sw-skeleton").contains(".sw-spinner").contains(".sw-toast")
                .contains(".sw-alert-dialog", ".sw-sheet-body-content", "--sw-sheet-slide")
                .contains(".sw-popover-content", ".sw-popover-header", ".sw-tooltip-content", "position-area:");
        assertThat(css).contains(".sw-dropdown-menu-content", ".sw-dropdown-menu-item", ".sw-dropdown-menu-checkbox-item",
                ".sw-dropdown-menu-radio-item", ".sw-dropdown-menu-separator", ".sw-dropdown-menu-shortcut");
        assertThat(css).contains(".sw-site-header", ".sw-site-header-end", ".sw-skip-link", ".sw-breadcrumb-list", ".sw-breadcrumb-link", ".sw-breadcrumb-separator-icon");
        assertThat(css).contains(".sw-sidebar-provider", ".sw-sidebar-inset", ".sw-sidebar-trigger", ".sw-sidebar-menu-button", "--sw-sidebar-width-icon");
        assertThat(css).contains(".sw-app-layout", ".sw-sidebar-menu-sub-button", ".sw-sidebar-menu-action", "data-placement", "data-panel-only");
        assertThat(css).contains(".sw-app-layout-start").containsPattern("\\.sw-sidebar-trigger\\s*\\+\\s*\\.sw-separator");
        assertThat(css).contains(".sw-combobox", ".sw-combobox-input", ".sw-combobox-chip", ".sw-combobox-content");
        assertThat(css).contains(".sw-month-view", ".sw-month-view-day-link", ".sw-chart-plot", ".sw-chart-tooltip-content", ".sw-chart-series-5");
        assertThat(css).contains(".sw-select-wrapper", ".sw-select-item", ".sw-select-content", "base-select", "selectedcontent");
        assertThat(css).contains(".sw-table", ".sw-table-container", ".sw-table-sort", ".sw-table-footer", ".sw-pagination", ".sw-pagination-content", "--sw-table-scrolled");
        assertThat(css).contains(".sw-attachment", ".sw-attachment-trigger", ".sw-attachment-group", "sw-attachment-shimmer", "sw-attachment-scroll-fade");
        assertThat(css).contains(".sw-tabs-list", ".sw-tabs-trigger", ".sw-tabs-content", ".sw-accordion-trigger", ".sw-collapsible-trigger", "--sw-accordion-duration");
        assertThat(css).contains(".sw-mode-toggle", ".sw-mode-toggle-dark", ".sw-mode-toggle-light", "color-scheme:");
        assertThat(css).contains(".sw-user-menu", ".sw-user-menu-label", ".sw-user-menu-text", ".sw-user-menu-trigger");
        assertThat(css).contains(".sw-toaster", ".sw-toast-title", ".sw-toast-description", ".sw-toast-close");
        assertThat(css).contains("@keyframes spin", "@keyframes pulse");
    }

    @ParameterizedTest
    @MethodSource("embeddedBundles")
    void givenAnEmbeddedBundle_whenItIsRead_thenItHasNoPreflight(Skin skin, String suffix) throws IOException {
        // given
        String name = "shadwick-" + skin.id() + Bundle.EMBEDDED.suffix() + suffix;

        // when
        String css = read(name);

        // then
        assertThat(css).doesNotContain("-webkit-text-size-adjust", "font-synthesis", "@layer theme {")
                .doesNotContainPattern("(?s)(?:^|[{}])\\s*\\*[^{}]*\\{[^{}]*box-sizing\\s*:");
    }

    @ParameterizedTest
    @MethodSource("embeddedBundles")
    void givenAnEmbeddedBundle_whenItIsRead_thenTailwindsThemeValuesAreInlinedRatherThanVariables(Skin skin, String suffix) throws IOException {
        // given
        String name = "shadwick-" + skin.id() + Bundle.EMBEDDED.suffix() + suffix;

        // when
        String css = read(name);

        // then
        assertThat(css).doesNotContainPattern("--(?:spacing|font-[\\w-]+|color-[\\w-]+|text-[\\w-]+|radius-[\\w-]+):");
        assertThat(css).doesNotContainPattern("var\\(--(?:spacing|font-|color-|text-|radius-|animate-)");
    }

    @ParameterizedTest
    @MethodSource("bundles")
    void whenABundleIsRead_thenItHasTheChoiceControlsDrawnWithoutImageRequests(Skin skin, Bundle bundle) throws IOException {
        // when
        String css = css(skin, bundle);

        // then
        // Sketch and Siva alone request fonts, all bundled locally; choice controls still use native CSS drawings
        if (skin == Skin.SKETCH) {
            assertThat(css).contains("../fonts/balsamiq-sans/balsamiq-sans-latin-400-normal.woff2",
                    "../fonts/balsamiq-sans/balsamiq-sans-latin-700-normal.woff2");
            css = css.replaceAll("url\\(['\"]?\\.\\./fonts/balsamiq-sans/balsamiq-sans-latin-(?:400|700)-normal\\.woff2['\"]?\\)", "");
        }
        if (skin == Skin.SIVA) {
            assertThat(css).contains("../fonts/bricolage-grotesque/bricolage-grotesque-latin-opsz-normal.woff2");
            css = css.replaceAll("url\\(['\"]?\\.\\./fonts/bricolage-grotesque/bricolage-grotesque-latin-opsz-normal\\.woff2['\"]?\\)", "");
        }
        assertThat(css).contains(".sw-checkbox-wrapper", ".sw-checkbox-indicator", ".sw-radio-group-item", ".sw-switch",
                        ".sw-native-select-wrapper", ".sw-native-select-icon", ".sw-checkbox-group", ".sw-checkbox-option",
                        ".sw-toggle-input", ".sw-toggle-group", ".sw-input-group", ".sw-input-group-addon",
                        ".sw-file-upload", ".sw-file-upload-input", ".sw-file-upload-browse")
                .contains("radial-gradient(", "forced-colors: active", ":dir(rtl)")
                .doesNotContain("url(", "data:image");
    }

    @ParameterizedTest
    @ValueSource(strings = {"400", "700"})
    void givenASketchFontWeight_whenItsFileIsRead_thenItIsAPackagedWoff2Font(String weight) throws IOException {
        // given
        String name = "fonts/balsamiq-sans/balsamiq-sans-latin-" + weight + "-normal.woff2";

        // when
        byte[] font = resource(name);

        // then
        assertThat(new String(font, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("wOF2");
    }

    @Test
    void whenTheSketchFontsLicenceIsRead_thenItIsTheOpenFontLicence() throws IOException {
        // when
        byte[] licence = resource("fonts/balsamiq-sans/OFL.txt");

        // then
        assertThat(new String(licence, StandardCharsets.UTF_8)).contains("SIL OPEN FONT LICENSE");
    }

    @Test
    void whenSketchsEmbeddedBundleIsRead_thenItUsesItsFontWithoutStylingTheHostsBody() throws IOException {
        // when
        String css = read("shadwick-sketch-embedded.css");

        // then
        assertThat(css).contains("Balsamiq Sans").doesNotContainPattern("(?s)(?:^|[{}])\\s*body\\s*\\{");
    }

    @Test
    void whenSketchsStandaloneBundleIsRead_thenItStylesTheBody() throws IOException {
        // when
        String css = read("shadwick-sketch.css");

        // then
        assertThat(css).contains("body {");
    }

    @Test
    void whenSivasFontIsRead_thenItIsAPackagedWoff2Font() throws IOException {
        // when
        byte[] font = resource("fonts/bricolage-grotesque/bricolage-grotesque-latin-opsz-normal.woff2");

        // then
        assertThat(new String(font, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("wOF2");
    }

    @Test
    void whenSivasFontLicenceIsRead_thenItIsTheOpenFontLicence() throws IOException {
        // when
        byte[] licence = resource("fonts/bricolage-grotesque/OFL.txt");

        // then
        assertThat(new String(licence, StandardCharsets.UTF_8)).contains("SIL OPEN FONT LICENSE");
    }

    @Test
    void whenSivasStandaloneBundleIsRead_thenItSetsThePagesFont() throws IOException {
        // when
        String css = read("shadwick-siva.css");

        // then
        assertThat(css).contains("--font-sans: 'Bricolage Grotesque'");
    }

    @Test
    void whenSivasEmbeddedBundleIsRead_thenItOffersItsFontWithoutStylingTheHostsPage() throws IOException {
        // when
        String css = read("shadwick-siva-embedded.css");

        // then
        assertThat(css).contains("font-family: 'Bricolage Grotesque'")
                .doesNotContain("--font-sans").doesNotContainPattern("(?s)(?:^|[{}])\\s*(?:body|h1)\\s*\\{");
    }

    @Test
    void whenSivasBundlesAreRead_thenOnlyTheyBringColoursOfTheirOwn() throws IOException {
        // when
        String siva = read("shadwick-siva.css");
        String vega = read("shadwick-vega.css");

        // then
        assertThat(siva).contains("--primary: #c2185b", "--primary: #ff5fa2");
        assertThat(vega).doesNotContain("--primary: #");
    }
}

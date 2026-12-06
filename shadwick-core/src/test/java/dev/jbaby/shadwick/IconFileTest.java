package dev.jbaby.shadwick;

import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The icon file format, the generated bundled files and per-application icon registration. */
class IconFileTest {

    private static final String BUNDLED = "/dev/jbaby/shadwick/components/icons/lucide.properties";
    private static final String ALIASES = "/dev/jbaby/shadwick/components/icons/lucide-aliases.properties";
    private static final Pattern ELEMENT = Pattern.compile("<([a-z]+)\\b[^<>]*/>");
    private static final Pattern ATTRIBUTE = Pattern.compile("\\s([a-z][a-z0-9-]*)=\"[^\"]*\"");
    private static final Set<String> DRAWING = Set.of("path", "circle", "rect", "line", "polyline", "polygon", "ellipse");
    private static final Map<String, Set<String>> REQUIRED = Map.of(
            "path", Set.of("d"), "circle", Set.of("cx", "cy", "r"), "rect", Set.of("width", "height"),
            "line", Set.of("x1", "y1", "x2", "y2"), "polyline", Set.of("points"), "polygon", Set.of("points"),
            "ellipse", Set.of("cx", "cy", "rx", "ry"));

    @TempDir
    Path directory;

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private URL file(String text) throws IOException {
        Path path = Files.createTempFile(directory, "icons", ".properties");
        Files.writeString(path, text, StandardCharsets.UTF_8);
        return path.toUri().toURL();
    }

    private static Map<String, String> bundled() throws IOException {
        try (InputStream in = IconFileTest.class.getResourceAsStream(BUNDLED)) {
            return IconFile.read(in, BUNDLED);
        }
    }

    private static Properties aliases() throws IOException {
        Properties aliases = new Properties();
        try (InputStream in = IconFileTest.class.getResourceAsStream(ALIASES)) {
            aliases.load(in);
        }
        return aliases;
    }

    private static String firstLine(String resource) throws IOException {
        try (InputStream in = IconFileTest.class.getResourceAsStream(resource)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().findFirst().orElseThrow();
        }
    }

    private static String pinnedLucideVersion() throws IOException {
        return Pattern.compile("\"lucide-static\": \"([0-9.]+)\"")
                .matcher(Files.readString(Path.of("icons/package.json"))).results()
                .map(match -> match.group(1)).findFirst().orElseThrow();
    }

    /** What is left of an icon's shapes after its drawing elements, each checked for the attributes that place it. */
    private static String outsideDrawingElements(String name, String shapes) {
        Matcher matcher = ELEMENT.matcher(shapes);
        StringBuilder rest = new StringBuilder();
        while (matcher.find()) {
            assertThat(DRAWING).as(name).contains(matcher.group(1));
            Set<String> attributes = ATTRIBUTE.matcher(matcher.group()).results().map(match -> match.group(1))
                    .collect(Collectors.toSet());
            assertThat(attributes).as(name + ": " + matcher.group()).containsAll(REQUIRED.get(matcher.group(1)));
            matcher.appendReplacement(rest, "");
        }
        matcher.appendTail(rest);
        return rest.toString();
    }

    @Test
    void whenTheBundledFileIsRead_thenItHoldsEveryLucideIcon() throws IOException {
        // when
        Map<String, String> icons = bundled();

        // then
        assertThat(icons).hasSize(2055);
    }

    @Test
    void whenTheBundledFileIsRead_thenEveryIconIsOnlyDrawingElementsWithTheAttributesThatPlaceThem() throws IOException {
        // when
        Map<String, String> icons = bundled();

        // then
        icons.forEach((name, shapes) ->
                assertThat(outsideDrawingElements(name, shapes)).as(name + " outside drawing elements").isEmpty());
    }

    @Test
    void whenTheOldNamesAreRead_thenThereAre304IncludingWellKnownRenames() throws IOException {
        // when
        Properties aliases = aliases();

        // then
        assertThat(aliases).hasSize(304)
                .containsEntry("trash-2", "trash")
                .containsEntry("home", "house")
                .containsEntry("triangle-alert", "triangle-exclamation-point");
    }

    @Test
    void givenTheBundledIcons_whenTheOldNamesAreRead_thenEachPointsToACurrentIconAndNoneHidesOne() throws IOException {
        // given
        Map<String, String> icons = bundled();

        // when
        Properties aliases = aliases();

        // then
        aliases.forEach((old, current) -> {
            assertThat(icons).as(old + " is an old name").doesNotContainKey((String) old);
            assertThat(icons).as(old + " → " + current).containsKey((String) current);
        });
    }

    @Test
    void givenThePinnedLucideVersion_whenTheGeneratedFilesAndTheNoticeAreRead_thenTheyNameThatVersion() throws IOException {
        // given
        String pinned = pinnedLucideVersion();

        // when
        String bundledHeader = firstLine(BUNDLED);
        String aliasesHeader = firstLine(ALIASES);
        String notice = Files.readString(Path.of("../NOTICE"));

        // then
        assertThat(bundledHeader).isEqualTo("# Lucide " + pinned + " icons (https://lucide.dev), ISC license: see META-INF/NOTICE.");
        assertThat(aliasesHeader).startsWith("# Lucide " + pinned + "'s old names");
        assertThat(notice).contains("lucide-static " + pinned);
    }

    @Test
    void givenAFileWithCommentsAndBlankLines_whenAnApplicationRegistersIt_thenOnlyItsIconsAreAdded() throws IOException {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication());
        URL url = file("""
                # Our brand
                brand.logo = <circle cx="12" cy="12" r="10"/>

                  # an indented comment
                brand_mark=<path d="M5 12h14"/><path d="M12 5v14"/>
                """);

        // when
        settings.registerIcons(url);

        // then
        assertThat(settings.getIcons()).containsOnlyKeys("brand.logo", "brand_mark");
        assertThat(settings.getIcons().get("brand.logo")).isEqualTo("<circle cx=\"12\" cy=\"12\" r=\"10\"/>");
    }

    @Test
    void givenARegisteredIcon_whenAFileRegistersTheSameName_thenTheFilesIconReplacesIt() throws IOException {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication())
                .registerIcon("brand", "<circle cx=\"12\" cy=\"12\" r=\"10\"/>");

        // when
        settings.registerIcons(file("brand=<path d=\"M5 12h14\"/>\nother=<path d=\"M12 5v14\"/>\n"));

        // then
        assertThat(settings.getIcons()).containsEntry("brand", "<path d=\"M5 12h14\"/>").containsKey("other");
    }

    @Test
    void givenRegisteredIcons_whenTheirMapIsChanged_thenItIsRefused() {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication()).registerIcon("brand", "<circle/>");

        // when / then
        assertThatThrownBy(() -> settings.getIcons().put("x", "y")).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "brand <circle/>                 | line 2: expected name=<shapes>, found no '='",
            "=<circle/>                      | line 2: an icon needs a name",
            "my icon=<circle/>               | line 2: \"my icon\" is not an icon name",
            "-brand=<circle/>                | line 2: \"-brand\" is not an icon name",
            "brand=                          | line 2: the icon \"brand\" has no shapes",
            "plus=<circle/>                  | line 2: the icon \"plus\" is already in this file",
    })
    void givenAFileWithAMalformedLine_whenItIsRegistered_thenItFailsWithTheLineNumberAndAddsNothing(String line, String message)
            throws IOException {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication()).registerIcon("kept", "<circle/>");
        URL url = file("plus=<path d=\"M5 12h14\"/>\n" + line + "\nlater=<circle/>\n");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcons(url))
                .withMessageStartingWith(url.toString()).withMessageContaining(message);
        assertThat(settings.getIcons()).containsOnlyKeys("kept");
    }

    @Test
    void givenNoUrl_whenItIsRegistered_thenItFailsSayingSo() {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcons(null))
                .withMessageContaining("URL is null");
        assertThat(settings.getIcons()).isEmpty();
    }

    @Test
    void givenAMissingFile_whenItIsRegistered_thenItFailsNamingTheFile() throws IOException {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication());
        URL missing = directory.resolve("missing.properties").toUri().toURL();

        // when / then
        assertThatThrownBy(() -> settings.registerIcons(missing)).isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining(missing.toString());
        assertThat(settings.getIcons()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(value = {"null, <circle/>", "a b, <circle/>", "brand, ' '", "brand, null"}, nullValues = "null")
    void givenANameOrShapesAFileWouldRefuse_whenASingleIconIsRegistered_thenItIsRefusedToo(String name, String shapes) {
        // given
        ShadwickSettings settings = Shadwick.install(tester.getApplication());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcon(name, shapes));
        assertThat(settings.getIcons()).isEmpty();
    }
}

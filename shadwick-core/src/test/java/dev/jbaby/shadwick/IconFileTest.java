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

import static org.assertj.core.api.Assertions.*;

/** The icon file format, the generated bundled files and per-application icon registration. */
class IconFileTest {

    private static final String BUNDLED = "/dev/jbaby/shadwick/components/icons/lucide.properties";
    private static final Pattern ELEMENT = Pattern.compile("<([a-z]+)\\b[^<>]*/>");
    private static final String ALIASES = "/dev/jbaby/shadwick/components/icons/lucide-aliases.properties";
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
    void setUp() { tester = new WicketTester(); }

    @AfterEach
    void tearDown() { tester.destroy(); }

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

    @Test
    void theBundledFileHoldsEveryLucideIconAsDrawingElementsWithTheirAttributes() throws IOException {
        Map<String, String> icons = bundled();
        assertThat(icons).hasSize(2055);
        icons.forEach((name, shapes) -> {
            Matcher matcher = ELEMENT.matcher(shapes);
            StringBuilder rest = new StringBuilder();
            while (matcher.find()) {
                assertThat(DRAWING).as(name).contains(matcher.group(1));
                // Each element keeps the attributes that place it, e.g. a line's x1, y1, x2 and y2
                Set<String> attributes = ATTRIBUTE.matcher(matcher.group()).results().map(match -> match.group(1))
                        .collect(java.util.stream.Collectors.toSet());
                assertThat(attributes).as(name + ": " + matcher.group()).containsAll(REQUIRED.get(matcher.group(1)));
                matcher.appendReplacement(rest, "");
            }
            matcher.appendTail(rest);
            assertThat(rest.toString()).as(name + " outside drawing elements").isEmpty();
        });
    }

    @Test
    void oldNamesPointToCurrentIconsAndNeverHideOne() throws IOException {
        Map<String, String> icons = bundled();
        Properties aliases = new Properties();
        try (InputStream in = IconFileTest.class.getResourceAsStream(ALIASES)) {
            aliases.load(in);
        }
        assertThat(aliases).hasSize(304);
        aliases.forEach((old, current) -> {
            assertThat(icons).as(old + " is an old name").doesNotContainKey((String) old);
            assertThat(icons).as(old + " → " + current).containsKey((String) current);
        });
        assertThat(aliases).containsEntry("trash-2", "trash").containsEntry("home", "house")
                .containsEntry("triangle-alert", "triangle-exclamation-point");
    }

    @Test
    void theBundledFilesAreGeneratedFromThePinnedLucideVersion() throws IOException {
        String pinned = Pattern.compile("\"lucide-static\": \"([0-9.]+)\"")
                .matcher(Files.readString(Path.of("icons/package.json"))).results()
                .map(match -> match.group(1)).findFirst().orElseThrow();
        assertThat(firstLine(BUNDLED)).isEqualTo("# Lucide " + pinned + " icons (https://lucide.dev), ISC license: see META-INF/NOTICE.");
        assertThat(firstLine(ALIASES)).startsWith("# Lucide " + pinned + "'s old names");
        assertThat(Files.readString(Path.of("../NOTICE"))).contains("lucide-static " + pinned);
    }

    private static String firstLine(String resource) throws IOException {
        try (InputStream in = IconFileTest.class.getResourceAsStream(resource)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().findFirst().orElseThrow();
        }
    }

    @Test
    void anApplicationRegistersAFileOfIconsIgnoringCommentsAndBlankLines() throws IOException {
        ShadwickSettings settings = Shadwick.install(tester.getApplication());
        settings.registerIcons(file("""
                # Our brand
                brand.logo = <circle cx="12" cy="12" r="10"/>

                  # an indented comment
                brand_mark=<path d="M5 12h14"/><path d="M12 5v14"/>
                """));
        assertThat(settings.getIcons()).containsOnlyKeys("brand.logo", "brand_mark");
        assertThat(settings.getIcons().get("brand.logo")).isEqualTo("<circle cx=\"12\" cy=\"12\" r=\"10\"/>");
    }

    @Test
    void laterRegistrationsReplaceEarlierOnesAndTheMapCantBeChanged() throws IOException {
        ShadwickSettings settings = Shadwick.install(tester.getApplication())
                .registerIcon("brand", "<circle cx=\"12\" cy=\"12\" r=\"10\"/>")
                .registerIcons(file("brand=<path d=\"M5 12h14\"/>\nother=<path d=\"M12 5v14\"/>\n"));
        assertThat(settings.getIcons()).containsEntry("brand", "<path d=\"M5 12h14\"/>").containsKey("other");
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
    void aMalformedLineFailsWithItsLineNumberAndAddsNothing(String line, String message) throws IOException {
        ShadwickSettings settings = Shadwick.install(tester.getApplication()).registerIcon("kept", "<circle/>");
        URL url = file("plus=<path d=\"M5 12h14\"/>\n" + line + "\nlater=<circle/>\n");
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcons(url))
                .withMessageStartingWith(url.toString()).withMessageContaining(message);
        assertThat(settings.getIcons()).containsOnlyKeys("kept");
    }

    @Test
    void aMissingFileFailsClearly() throws IOException {
        ShadwickSettings settings = Shadwick.install(tester.getApplication());
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcons(null))
                .withMessageContaining("URL is null");
        URL missing = directory.resolve("missing.properties").toUri().toURL();
        assertThatThrownBy(() -> settings.registerIcons(missing)).isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining(missing.toString());
        assertThat(settings.getIcons()).isEmpty();
    }

    @Test
    void aSingleIconIsCheckedTheSameWay() {
        ShadwickSettings settings = Shadwick.install(tester.getApplication());
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcon(null, "<circle/>"));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcon("a b", "<circle/>"));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcon("brand", " "));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.registerIcon("brand", null));
        assertThat(settings.getIcons()).isEmpty();
    }
}

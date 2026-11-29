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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.*;

/** The icon file format, the generated bundled file and per-application icon registration. */
class IconFileTest {

    private static final String BUNDLED = "/dev/jbaby/shadwick/components/icons/lucide.properties";
    private static final Pattern ELEMENT = Pattern.compile("<([a-z]+)\\b[^<>]*/>");
    private static final Set<String> DRAWING = Set.of("path", "circle", "rect", "line", "polyline", "polygon", "ellipse");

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
    void theBundledFileIsValidAndHoldsOnlyDrawingElements() throws IOException {
        Map<String, String> icons = bundled();
        assertThat(icons).hasSize(147);
        icons.forEach((name, shapes) -> {
            Matcher matcher = ELEMENT.matcher(shapes);
            StringBuilder rest = new StringBuilder();
            while (matcher.find()) {
                assertThat(DRAWING).as(name).contains(matcher.group(1));
                matcher.appendReplacement(rest, "");
            }
            matcher.appendTail(rest);
            assertThat(rest.toString()).as(name + " outside drawing elements").isEmpty();
        });
    }

    @Test
    void theBundledFileIsGeneratedFromTheNameListAndThePinnedLucideVersion() throws IOException {
        List<String> listed = Files.readAllLines(Path.of("icons/names.txt")).stream()
                .map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
        assertThat(new TreeSet<>(bundled().keySet())).containsExactlyElementsOf(new TreeSet<>(listed));

        String pinned = Pattern.compile("\"lucide-static\": \"([0-9.]+)\"")
                .matcher(Files.readString(Path.of("icons/package.json"))).results()
                .map(match -> match.group(1)).findFirst().orElseThrow();
        String header;
        try (InputStream in = IconFileTest.class.getResourceAsStream(BUNDLED)) {
            header = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().findFirst().orElseThrow();
        }
        assertThat(header).startsWith("# Lucide " + pinned + " icons");
        assertThat(Files.readString(Path.of("../NOTICE"))).contains("lucide-static " + pinned);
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

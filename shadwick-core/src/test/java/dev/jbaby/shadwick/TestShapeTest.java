package dev.jbaby.shadwick;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The tests are the library's executable specification, so every one has the same shape (docs/CONTRIBUTING.md, "Tests
 * as the specification"): a {@code given…_when…_then…} name and {@code // given}, {@code // when} and {@code // then}
 * blocks separated by a blank line. Browser tests only follow the naming rule.
 */
class TestShapeTest {

    private static final Pattern NAME = Pattern.compile("(given[A-Z][A-Za-z0-9]*_)?when[A-Z][A-Za-z0-9]*_then[A-Z][A-Za-z0-9]*");
    private static final Pattern TEST = Pattern.compile(
            "@(?:Test|ParameterizedTest|RepeatedTest)\\b(?:\\([^)]*\\))?(?:\\s*@[\\w.]+(?:\\([^)]*\\))?)*\\s*"
                    + "(?:public\\s+|protected\\s+)?void\\s+(\\w+)\\s*\\(");
    private static final List<Path> TEST_ROOTS = List.of(Path.of("src/test/java"), Path.of("../shadwick-examples/src/test/java"));
    private static final String PENDING = "/dev/jbaby/shadwick/test-shape-pending.txt";

    record Problem(String file, String test, String issue) {
        @Override public String toString() { return file + " " + test + ": " + issue; }
    }

    @Test
    void whenTheTestSourcesAreRead_thenEveryTestHasAGivenWhenThenNameAndBlocks() throws IOException {
        // given
        Set<String> pending = pending();

        // when
        List<Problem> problems = new ArrayList<>();
        Set<String> compliantButPending = new TreeSet<>();
        for (Path file : testSources()) {
            String name = relative(file);
            List<Problem> found = problems(name, Files.readString(file));
            if (pending.contains(name)) {
                if (found.isEmpty()) compliantButPending.add(name);
            } else {
                problems.addAll(found);
            }
        }

        // then
        assertThat(problems).as("tests without the given/when/then shape").isEmpty();
        assertThat(compliantButPending).as("files that comply now: remove them from " + PENDING).isEmpty();
    }

    static List<Problem> problems(String file, String source) {
        boolean browser = source.contains("@Tag(\"browser\")");
        // Code only: a test method in a string or comment, such as the samples below, isn't one
        String code = mask(source);
        // The blocks are read from the source, with each text block on one line so its blank lines aren't separators
        String blocks = flattenTextBlocks(source, code);
        List<Problem> problems = new ArrayList<>();
        Matcher test = TEST.matcher(code);
        while (test.find()) {
            String name = test.group(1);
            if (!NAME.matcher(name).matches()) problems.add(new Problem(file, name, "the name isn't given…_when…_then…"));
            if (browser) continue;
            int open = code.indexOf('{', skipParameters(code, test.end()));
            String body = blocks.substring(open + 1, closingBrace(code, open));
            String issue = blockIssue(body, name.startsWith("given"));
            if (issue != null) problems.add(new Problem(file, name, issue));
        }
        return problems;
    }

    /** Null when the body is the blocks the name promises, separated by single blank lines, else what is wrong. */
    static String blockIssue(String body, boolean given) {
        List<String> lines = new ArrayList<>(List.of(body.strip().split("\n", -1)));
        List<String> expected = new ArrayList<>();
        if (given) expected.add("// given");
        boolean combined = lines.stream().anyMatch(line -> line.strip().equals("// when / then"));
        if (combined) expected.add("// when / then");
        else expected.addAll(List.of("// when", "// then"));

        List<String> markers = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty()) {
                if (i + 1 >= lines.size() || !isMarker(lines.get(i + 1).strip())) return "a blank line inside a block";
                if (lines.get(i - 1).strip().isEmpty()) return "two blank lines in a row";
            } else if (isMarker(line)) {
                if (i > 0 && !lines.get(i - 1).strip().isEmpty()) return "no blank line before " + line;
                if (i + 1 >= lines.size() || lines.get(i + 1).strip().isEmpty() || isMarker(lines.get(i + 1).strip())) {
                    return "an empty block after " + line;
                }
                markers.add(line);
            } else if (i == 0) {
                return "code before the first block";
            }
        }
        return markers.equals(expected) ? null : "blocks " + markers + " instead of " + expected;
    }

    private static boolean isMarker(String line) {
        return line.equals("// given") || line.equals("// when") || line.equals("// then") || line.equals("// when / then");
    }

    private static int skipParameters(String source, int from) {
        int depth = 1;
        int i = from;
        while (depth > 0) {
            char c = source.charAt(i++);
            if (c == '(') depth++;
            else if (c == ')') depth--;
        }
        return i;
    }

    /** The brace closing the one at {@code open}, in masked source. */
    static int closingBrace(String code, int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return i;
        }
        throw new IllegalStateException("No closing brace after " + open);
    }

    /** The source with the insides of strings, text blocks, characters and comments as spaces, line breaks kept. */
    static String mask(String source) {
        StringBuilder code = new StringBuilder(source);
        int i = 0;
        while (i < source.length()) {
            int end;
            if (source.startsWith("\"\"\"", i)) {
                end = source.indexOf("\"\"\"", i + 3);
                while (source.charAt(end - 1) == '\\') end = source.indexOf("\"\"\"", end + 1);
                blank(code, i + 3, end);
                i = end + 3;
            } else if (source.charAt(i) == '"' || source.charAt(i) == '\'') {
                char quote = source.charAt(i);
                end = i + 1;
                while (source.charAt(end) != quote) end += source.charAt(end) == '\\' ? 2 : 1;
                blank(code, i + 1, end);
                i = end + 1;
            } else if (source.startsWith("//", i)) {
                end = source.indexOf('\n', i);
                if (end < 0) end = source.length();
                blank(code, i, end);
                i = end;
            } else if (source.startsWith("/*", i)) {
                end = source.indexOf("*/", i) + 2;
                blank(code, i, end);
                i = end;
            } else {
                i++;
            }
        }
        return code.toString();
    }

    /** The source with the line breaks inside text blocks as spaces; {@code code} is its {@link #mask}. */
    static String flattenTextBlocks(String source, String code) {
        StringBuilder flat = new StringBuilder(source);
        // In masked code, three quotes in a row only open or close a text block
        for (int open = code.indexOf("\"\"\""); open >= 0; open = code.indexOf("\"\"\"", code.indexOf("\"\"\"", open + 3) + 3)) {
            int close = code.indexOf("\"\"\"", open + 3);
            for (int i = open + 3; i < close; i++) if (flat.charAt(i) == '\n') flat.setCharAt(i, ' ');
        }
        return flat.toString();
    }

    private static void blank(StringBuilder code, int from, int to) {
        for (int i = from; i < to; i++) if (code.charAt(i) != '\n') code.setCharAt(i, ' ');
    }

    private static List<Path> testSources() throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path root : TEST_ROOTS) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(path -> path.toString().endsWith(".java")).sorted().forEach(files::add);
            }
        }
        return files;
    }

    private static String relative(Path file) {
        return Path.of("").toAbsolutePath().getParent().relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }

    private static Set<String> pending() throws IOException {
        try (InputStream in = Objects.requireNonNull(TestShapeTest.class.getResourceAsStream(PENDING), PENDING)) {
            Set<String> files = new TreeSet<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (!line.isBlank() && !line.startsWith("#")) files.add(line.strip());
            }
            return files;
        }
    }

    @Test
    void givenWellShapedTests_whenTheyAreChecked_thenNothingIsReported() {
        // given
        String source = """
                class ATest {
                    @Test
                    void givenAPage_whenItRenders_thenItSaysHello() {
                        // given
                        var page = new Page("{");

                        // when
                        render(page);

                        // then
                        assertThat(html()).contains("}");
                    }

                    @Test void whenNothingIsSet_thenItFails() {
                        // when / then
                        assertThatThrownBy(() -> render(null)).hasMessage("No page");
                    }

                    @Test void givenAFileWithABlankLine_whenItIsRead_thenItHasTwoEntries() {
                        // given
                        var file = \"""
                                one=1

                                two=2
                                \""";

                        // when
                        var entries = read(file);

                        // then
                        assertThat(entries).hasSize(2);
                    }
                }
                """;

        // when
        List<Problem> problems = problems("ATest.java", source);

        // then
        assertThat(problems).isEmpty();
    }

    @Test
    void givenBadlyShapedTests_whenTheyAreChecked_thenEachProblemIsReported() {
        // given
        String source = """
                class ATest {
                    @Test void rendersAPage() {
                        // when
                        render();

                        // then
                        check();
                    }

                    @Test void givenAPage_whenItRenders_thenItSaysHello() {
                        // when
                        render();

                        // then
                        check();
                    }

                    @Test void whenItRenders_thenItSaysHello() {
                        // when
                        render();
                        // then
                        check();
                    }

                    @Test void whenItRendersTwice_thenItSaysHelloTwice() {
                        // when
                        render();

                        check();
                    }
                }
                """;

        // when
        List<Problem> problems = problems("ATest.java", source);

        // then
        assertThat(problems).extracting(Problem::toString).containsExactly(
                "ATest.java rendersAPage: the name isn't given…_when…_then…",
                "ATest.java givenAPage_whenItRenders_thenItSaysHello: blocks [// when, // then] instead of [// given, // when, // then]",
                "ATest.java whenItRenders_thenItSaysHello: no blank line before // then",
                "ATest.java whenItRendersTwice_thenItSaysHelloTwice: a blank line inside a block");
    }

    @Test
    void givenABrowserTest_whenItIsChecked_thenOnlyItsNameCounts() {
        // given
        String source = """
                @Tag("browser")
                class ABrowserTest {
                    @ParameterizedTest @MethodSource("skins")
                    void whenTheDialogOpens_thenItTrapsTheFocus(String skin) {
                        open(skin);
                        check();
                    }

                    @ParameterizedTest @MethodSource("skins")
                    void dialogOpens(String skin) {
                    }
                }
                """;

        // when
        List<Problem> problems = problems("ABrowserTest.java", source);

        // then
        assertThat(problems).extracting(Problem::toString)
                .containsExactly("ABrowserTest.java dialogOpens: the name isn't given…_when…_then…");
    }
}

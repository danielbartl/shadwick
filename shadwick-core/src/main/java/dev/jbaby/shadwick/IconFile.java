package dev.jbaby.shadwick;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reads icon files: UTF-8 lines of {@code name=<shapes>}, with blank lines and lines starting with {@code #} ignored.
 * Any other line that isn't a valid icon fails the whole file, naming its line.
 */
final class IconFile {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

    private IconFile() {
    }

    static Map<String, String> read(URL url) {
        if (url == null) {
            throw new IllegalArgumentException("No icon file: the URL is null (was the resource found?)");
        }
        try (InputStream in = url.openStream()) {
            return read(in, url.toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read the icon file " + url, e);
        }
    }

    static Map<String, String> read(InputStream in, String source) throws IOException {
        Map<String, String> icons = new LinkedHashMap<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        int number = 0;
        while ((line = reader.readLine()) != null) {
            number++;
            String text = line.strip();
            if (text.isEmpty() || text.startsWith("#")) {
                continue;
            }
            String where = source + " line " + number + ": ";
            int separator = text.indexOf('=');
            if (separator < 0) {
                throw new IllegalArgumentException(where + "expected name=<shapes>, found no '='");
            }
            String name = text.substring(0, separator).strip();
            String shapes = text.substring(separator + 1).strip();
            String problem = problem(name, shapes);
            if (problem != null) {
                throw new IllegalArgumentException(where + problem);
            }
            if (icons.putIfAbsent(name, shapes) != null) {
                throw new IllegalArgumentException(where + "the icon \"" + name + "\" is already in this file");
            }
        }
        return Collections.unmodifiableMap(icons);
    }

    /** Checks one icon, as {@link ShadwickSettings#registerIcon} does. */
    static void check(String name, String shapes) {
        String problem = problem(name, shapes);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
    }

    private static String problem(String name, String shapes) {
        if (name == null || name.isEmpty()) {
            return "an icon needs a name";
        }
        if (!NAME.matcher(name).matches()) {
            return "\"" + name + "\" is not an icon name: use letters, digits, '.', '_' and '-', starting with a letter or digit";
        }
        if (shapes == null || shapes.isBlank()) {
            return "the icon \"" + name + "\" has no shapes";
        }
        return null;
    }
}

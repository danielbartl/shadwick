package dev.jbaby.shadwick.compatibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The styling hooks of Shadwick's components: the {@code sw-} classes, and the {@code data-*} and {@code aria-*}
 * attributes with their values, that an application's CSS can select to restyle a component. Nothing is listed by
 * hand: a hook is what Shadwick's own compiled CSS selects, in any skin, so parts that the scripts build in the browser
 * (toasts, combobox chips, calendars) are hooks as much as the server-rendered ones.
 * <p>
 * An attribute belongs to the {@code sw-} class on its own element in the selector, or else to the nearest one before
 * it ({@code .sw-table > thead > tr > th[data-align]} is the table's), or else to the nearest one after it. What is
 * inside {@code :not(...)}, {@code :has(...)} and the like describes another element or a negation, so it names no
 * attribute; {@code :is(...)} and {@code :where(...)} are read as their alternatives. Only an exact value
 * ({@code [data-variant='success']}) is listed as a value.
 */
final class StylingHooks {

    private static final Pattern CLASS = Pattern.compile("\\.(sw-[a-z0-9]+(?:-[a-z0-9]+)*)(?![\\w-])");
    private static final Pattern ATTRIBUTE = Pattern.compile(
            "\\[\\s*((?:data|aria)-[\\w-]+)\\s*(?:([~|^$*]?)=\\s*[\"']?([^\"'\\]]*)[\"']?\\s*)?(?:\\s[is])?]");
    private static final Pattern KEYWORD = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final Pattern IS_OR_WHERE = Pattern.compile(":(?:is|where)\\(");
    private static final Pattern PARENTHESES = Pattern.compile("\\([^()]*\\)");
    private static final Pattern COMBINATORS = Pattern.compile("\\s*[>+~]\\s*|\\s+");

    /** The attributes selected on each class (name → values), and the attributes selected on no class at all. */
    record Hooks(Map<String, Map<String, Set<String>>> classes, Set<String> standalone) {
    }

    private StylingHooks() {
    }

    static Hooks collect(List<String> stylesheets) {
        Map<String, Map<String, Set<String>>> classes = new TreeMap<>();
        Set<String> standalone = new TreeSet<>();
        for (String css : stylesheets) {
            for (String selector : selectors(css)) {
                CLASS.matcher(selector).results().forEach(match -> classes.computeIfAbsent(match.group(1), name -> new TreeMap<>()));
                for (String alternative : alternatives(selector)) {
                    collectAttributes(alternative, classes, standalone);
                }
            }
        }
        return new Hooks(classes, standalone);
    }

    private static void collectAttributes(String selector, Map<String, Map<String, Set<String>>> classes, Set<String> standalone) {
        String outer = selector;
        for (String previous = null; !outer.equals(previous); ) {
            previous = outer;
            outer = PARENTHESES.matcher(outer).replaceAll("");
        }
        List<String> compounds = new ArrayList<>();
        for (String compound : COMBINATORS.split(outer.trim())) {
            if (!compound.isEmpty()) {
                compounds.add(compound);
            }
        }
        List<String> owners = compounds.stream().map(compound -> {
            Matcher match = CLASS.matcher(compound);
            return match.find() ? match.group(1) : null;
        }).toList();
        for (int index = 0; index < compounds.size(); index++) {
            Matcher attribute = ATTRIBUTE.matcher(compounds.get(index));
            while (attribute.find()) {
                String owner = owner(owners, index);
                if (owner == null) {
                    standalone.add(attribute.group(1));
                    continue;
                }
                Set<String> values = classes.computeIfAbsent(owner, name -> new TreeMap<>())
                        .computeIfAbsent(attribute.group(1), name -> new TreeSet<>());
                String value = attribute.group(3);
                if (value != null && attribute.group(2).isEmpty() && KEYWORD.matcher(value).matches()) {
                    values.add(value);
                }
            }
        }
    }

    private static String owner(List<String> owners, int index) {
        for (int i = index; i >= 0; i--) {
            if (owners.get(i) != null) {
                return owners.get(i);
            }
        }
        for (int i = index + 1; i < owners.size(); i++) {
            if (owners.get(i) != null) {
                return owners.get(i);
            }
        }
        return null;
    }

    /** Every style rule's selectors, with nested rules ({@code &[data-border]}) resolved against their parents. */
    static List<String> selectors(String css) {
        String text = css.replaceAll("(?s)/\\*.*?\\*/", "");
        List<String> selectors = new ArrayList<>();
        List<List<String>> stack = new ArrayList<>();
        StringBuilder prelude = new StringBuilder();
        boolean quoted = false;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                prelude.append(c);
                quoted = c != quote;
            } else if (c == '"' || c == '\'') {
                quoted = true;
                quote = c;
                prelude.append(c);
            } else if (c == '{') {
                String rule = prelude.toString().trim();
                prelude.setLength(0);
                List<String> parent = stack.isEmpty() ? null : stack.getLast();
                List<String> resolved;
                if (rule.startsWith("@")) {
                    resolved = parent;
                } else {
                    resolved = new ArrayList<>();
                    for (String part : splitTopLevel(rule)) {
                        if (parent == null) {
                            resolved.add(part);
                        } else {
                            for (String outer : parent) {
                                resolved.add(part.contains("&") ? part.replace("&", outer) : outer + " " + part);
                            }
                        }
                    }
                    selectors.addAll(resolved);
                }
                stack.add(resolved);
            } else if (c == '}') {
                if (!stack.isEmpty()) {
                    stack.removeLast();
                }
                prelude.setLength(0);
            } else if (c == ';') {
                prelude.setLength(0);
            } else {
                prelude.append(c);
            }
        }
        return selectors;
    }

    /** A selector with each {@code :is(...)} and {@code :where(...)} replaced by each of its alternatives. */
    static List<String> alternatives(String selector) {
        Matcher match = IS_OR_WHERE.matcher(selector);
        if (!match.find()) {
            return List.of(selector);
        }
        int end = match.end();
        for (int depth = 1; depth > 0; end++) {
            char c = selector.charAt(end);
            depth += c == '(' ? 1 : c == ')' ? -1 : 0;
        }
        List<String> result = new ArrayList<>();
        for (String alternative : splitTopLevel(selector.substring(match.end(), end - 1))) {
            result.addAll(alternatives(selector.substring(0, match.start()) + alternative + selector.substring(end)));
        }
        return result;
    }

    private static List<String> splitTopLevel(String list) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        StringBuilder part = new StringBuilder();
        for (char c : list.toCharArray()) {
            if (c == '(' || c == '[') {
                depth++;
            } else if (c == ')' || c == ']') {
                depth--;
            }
            if (c == ',' && depth == 0) {
                parts.add(part.toString().trim());
                part.setLength(0);
            } else {
                part.append(c);
            }
        }
        parts.add(part.toString().trim());
        parts.removeIf(String::isEmpty);
        return parts;
    }
}

package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.ShadwickSettings;
import org.apache.wicket.Application;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.MarkupStream;
import org.apache.wicket.markup.html.WebComponent;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.HashMap;

/**
 * An icon, drawn as inline SVG in the current text color and sized to the text (1em), from
 * <a href="https://lucide.dev/icons/">Lucide</a> (ISC license, see {@code META-INF/NOTICE}): every Lucide icon is
 * bundled, by the name lucide.dev shows, e.g. {@code plus}, {@code pencil}, {@code trash}, {@code search} or
 * {@code chart-line}. Lucide's old names for renamed icons work too, e.g. {@code trash-2} or {@code home}.
 * <pre>{@code
 * <a wicket:id="export" class="button"><svg wicket:id="icon"></svg> Export</a>
 *
 * link.add(new SwIcon("icon", "download"));
 * }</pre>
 * Put it on an {@code <svg>} tag, or on any other tag to get the SVG inside it. An icon
 * next to text is decorative and hidden from screen readers; an icon on its own (an
 * icon-only button) needs a {@link #setLabel label}. Add icons of your own, with the same
 * 24×24 stroke style, to an application with {@link ShadwickSettings#registerIcons} or
 * {@link ShadwickSettings#registerIcon}. An icon's name is looked up in the application's icons first, then in the
 * bundled ones. An unknown name fails with the closest known names.
 * No image requests, no icon font, and nothing the Content Security Policy needs to allow.
 * <p>
 * {@link #setSize(Integer)} gives the icon a fixed size in pixels instead of 1em, also inside components that size
 * their icons (a button's 16 pixels); {@link #setStrokeWidth(Number)} replaces Lucide's stroke width of 2.
 */
public class SwIcon extends WebComponent {

    private IModel<String> label;
    private Integer size;
    private String strokeWidth;

    /** @param name an icon's name, e.g. {@code "pencil"} */
    public SwIcon(String id, String name) {
        this(id, Model.of(name));
    }

    /** @param name an icon's name, read on every render, e.g. to switch between icons */
    public SwIcon(String id, IModel<String> name) {
        super(id, name);
        requireKnown(name.getObject());
    }

    /**
     * An icon, or for a {@code null} name nothing: a hidden component in its place, so
     * the markup can always have the icon's tag.
     */
    public static Component ofNullable(String id, String name) {
        return name != null ? new SwIcon(id, name) : new WebMarkupContainer(id).setVisible(false);
    }

    // The constructors' check, for components that keep an icon's name for later
    static String requireKnown(String name) {
        if (name != null && shapesOf(name) == null) {
            throw new IllegalArgumentException(noIcon(name));
        }
        return name;
    }

    private static String noIcon(String name) {
        List<String> closest = closestNames(name);
        return "No icon \"" + name + "\""
                + (closest.isEmpty() ? "." : "; did you mean " + String.join(", ", closest) + "?")
                + " The bundled icons are Lucide " + Bundled.VERSION + "'s, by the names on https://lucide.dev/icons/";
    }

    // Up to five known names, current or old, at the smallest edit distance, if that is at most a third of the name
    private static List<String> closestNames(String name) {
        Set<String> known = new TreeSet<>(names());
        known.addAll(Bundled.ALIASES.keySet());
        int limit = Math.max(1, name.length() / 3);
        Map<String, Integer> distances = new HashMap<>();
        for (String candidate : known) {
            int distance = distance(name, candidate);
            if (distance <= limit) distances.put(candidate, distance);
        }
        return distances.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .limit(5).map(Map.Entry::getKey).toList();
    }

    private static int distance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) previous[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int substitution = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(substitution, Math.min(previous[j], current[j - 1]) + 1);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }

    /** A name for screen readers, for an icon that stands on its own; {@code null} makes it decorative. */
    public SwIcon setLabel(IModel<String> label) {
        this.label = label;
        return this;
    }

    public SwIcon setLabel(String label) {
        return setLabel(Model.of(label));
    }

    /**
     * Width and height in pixels, from 1 to 1024; {@code null} restores the default, 1em or the size the surrounding
     * component gives its icons. Renders {@code width}, {@code height} and {@code data-icon-size}, which the skins'
     * icon sizes leave alone.
     */
    public SwIcon setSize(Integer pixels) {
        if (pixels != null && (pixels < 1 || pixels > 1024)) {
            throw new IllegalArgumentException("An icon's size must be between 1 and 1024 pixels, not " + pixels);
        }
        this.size = pixels;
        return this;
    }

    /** The stroke width in the icon's 24×24 units, more than 0 and at most 24; {@code null} restores 2. */
    public SwIcon setStrokeWidth(Number width) {
        if (width == null) {
            this.strokeWidth = null;
            return this;
        }
        double value = width.doubleValue();
        if (!Double.isFinite(value) || value <= 0 || value > 24) {
            throw new IllegalArgumentException("An icon's stroke width must be more than 0 and at most 24, not " + width);
        }
        java.math.BigDecimal exact = width instanceof java.math.BigDecimal decimal ? decimal : java.math.BigDecimal.valueOf(value);
        this.strokeWidth = exact.stripTrailingZeros().toPlainString();
        return this;
    }

    private String stroke() {
        return strokeWidth != null ? strokeWidth : "2";
    }

    /** The current accessible name, or null for a decorative icon. */
    protected String accessibleLabel() {
        return label != null ? wrap(label).getObject() : null;
    }

    /**
     * The names of all icons: the bundled ones by their current Lucide names, and the application's own. Lucide's old
     * names for renamed icons work too, but aren't listed.
     */
    public static Set<String> names() {
        Set<String> names = new TreeSet<>(Bundled.ICONS.keySet());
        names.addAll(applicationIcons().keySet());
        return Collections.unmodifiableSet(names);
    }

    // The current application's icons first, then the bundled ones; an old Lucide name means the renamed icon, also
    // when the application replaced that icon
    private static String shapesOf(String name) {
        Map<String, String> application = applicationIcons();
        String shapes = application.get(name);
        if (shapes != null) {
            return shapes;
        }
        String current = Bundled.ALIASES.getOrDefault(name, name);
        shapes = application.get(current);
        return shapes != null ? shapes : Bundled.ICONS.get(current);
    }

    private static Map<String, String> applicationIcons() {
        return Application.exists() ? ShadwickSettings.get().getIcons() : Map.of();
    }

    /** Decorative SVG for native option bodies, from the same trusted icon registry. */
    public static String decorativeMarkup(String name) {
        java.util.Objects.requireNonNull(name, "name");
        requireKnown(name);
        return "<svg class=\"sw-icon\" xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\""
                + " fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\""
                + " aria-hidden=\"true\" focusable=\"false\">" + shapesOf(name) + "</svg>";
    }

    private String shapes() {
        String name = getDefaultModelObjectAsString();
        String shapes = shapesOf(name);
        if (shapes == null) {
            throw new IllegalStateException(noIcon(name));
        }
        return shapes;
    }

    private String svgAttributes() {
        String text = label != null ? wrap(label).getObject() : null;
        StringBuilder attributes = new StringBuilder(" class=\"sw-icon\" xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\""
                + " fill=\"none\" stroke=\"currentColor\" stroke-width=\"" + stroke() + "\" stroke-linecap=\"round\" stroke-linejoin=\"round\"");
        if (size != null) {
            attributes.append(" width=\"").append(size).append("\" height=\"").append(size)
                    .append("\" data-icon-size=\"").append(size).append('"');
        }
        if (text != null) {
            attributes.append(" role=\"img\" aria-label=\"")
                    .append(org.apache.wicket.util.string.Strings.escapeMarkup(text)).append('"');
        } else {
            attributes.append(" aria-hidden=\"true\" focusable=\"false\"");
        }
        return attributes.toString();
    }

    @Override
    protected void onComponentTag(ComponentTag tag) {
        super.onComponentTag(tag);
        if ("svg".equalsIgnoreCase(tag.getName())) {
            for (String attribute : new String[] {"viewBox", "fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin"}) {
                tag.remove(attribute);
            }
            tag.append("class", "sw-icon", " ");
            tag.put("xmlns", "http://www.w3.org/2000/svg");
            tag.put("viewBox", "0 0 24 24");
            tag.put("fill", "none");
            tag.put("stroke", "currentColor");
            tag.put("stroke-width", stroke());
            if (size != null) {
                tag.put("width", size);
                tag.put("height", size);
                tag.put("data-icon-size", size);
            } else {
                tag.remove("data-icon-size");
            }
            tag.put("stroke-linecap", "round");
            tag.put("stroke-linejoin", "round");
            tag.remove("role");
            tag.remove("aria-label");
            tag.remove("aria-hidden");
            tag.remove("focusable");
            String text = label != null ? wrap(label).getObject() : null;
            if (text != null) {
                tag.put("role", "img");
                tag.put("aria-label", text);
            } else {
                tag.put("aria-hidden", "true");
                tag.put("focusable", "false");
            }
        }
        if (tag.isOpenClose()) {
            tag.setType(org.apache.wicket.markup.parser.XmlTag.TagType.OPEN);
        }
    }

    @Override
    public void onComponentTagBody(MarkupStream markupStream, ComponentTag openTag) {
        String body = "svg".equalsIgnoreCase(openTag.getName()) ? shapes() : "<svg" + svgAttributes() + ">" + shapes() + "</svg>";
        replaceComponentTagBody(markupStream, openTag, body);
    }

    @Override
    protected void onDetach() {
        if (label != null) {
            label.detach();
        }
        super.onDetach();
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        Shadwick.renderResources(response);
    }

    // Read on first use, so an application that renders no icon never loads the 2,000 bundled ones
    private static final class Bundled {
        static final Map<String, String> ICONS = load("icons/lucide.properties");
        static final Map<String, String> ALIASES = load("icons/lucide-aliases.properties");
        static final String VERSION = version();

        private static Map<String, String> load(String file) {
            Properties properties = new Properties();
            try (InputStream in = SwIcon.class.getResourceAsStream(file)) {
                if (in == null) {
                    throw new IllegalStateException(file + " is missing");
                }
                properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            Map<String, String> icons = new HashMap<>();
            properties.stringPropertyNames().forEach(name -> icons.put(name, properties.getProperty(name)));
            return Map.copyOf(icons);
        }

        // From the generated file's first line, "# Lucide <version> icons ..."
        private static String version() {
            try (InputStream in = SwIcon.class.getResourceAsStream("icons/lucide.properties")) {
                String header = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).readLine();
                return header.split(" ")[2];
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}

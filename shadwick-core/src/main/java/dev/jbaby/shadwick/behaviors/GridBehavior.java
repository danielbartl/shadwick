package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * Lays out a container's children in as many equal columns as fit, each at least a {@link ColumnWidth} wide, with
 * the skin's gap; on a narrow screen they become one column. For cards, KPI tiles and charts. It adds
 * {@code class="sw-grid"}, which templates can also write directly.
 */
public class GridBehavior extends StyledBehavior {

    /** The space between cells, from the skin's spacing; {@code DEFAULT} writes no attribute. */
    public enum Gap {
        SMALL("sm"), DEFAULT(null), LARGE("lg");
        private final String value;
        Gap(String value) { this.value = value; }
        public String value() { return value; }
    }

    /** The narrowest a column gets before the grid drops a column: 12rem, 16rem ({@code DEFAULT}) or 24rem. */
    public enum ColumnWidth {
        SMALL("sm"), DEFAULT(null), LARGE("lg");
        private final String value;
        ColumnWidth(String value) { this.value = value; }
        public String value() { return value; }
    }

    private Gap gap = Gap.DEFAULT;
    private ColumnWidth minColumnWidth = ColumnWidth.DEFAULT;

    public GridBehavior() {
        super("sw-grid");
    }

    public Gap getGap() { return gap; }

    public GridBehavior setGap(Gap gap) {
        this.gap = Objects.requireNonNull(gap);
        return this;
    }

    public ColumnWidth getMinColumnWidth() { return minColumnWidth; }

    public GridBehavior setMinColumnWidth(ColumnWidth minColumnWidth) {
        this.minColumnWidth = Objects.requireNonNull(minColumnWidth);
        return this;
    }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-gap", gap.value());
        LayoutAttributes.put(tag, "data-min", minColumnWidth.value());
    }
}

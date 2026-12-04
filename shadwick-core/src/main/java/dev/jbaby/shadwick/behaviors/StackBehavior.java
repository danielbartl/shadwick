package dev.jbaby.shadwick.behaviors;

import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;

import java.util.Objects;

/**
 * Lays out a container's children in a row ({@link Direction#HORIZONTAL}: wrapping, vertically centred, for
 * toolbars and row actions) or a column ({@link Direction#VERTICAL}, for sections and cards), with the skin's gap.
 * It adds {@code class="sw-hstack"} or {@code class="sw-vstack"}, which templates can also write directly.
 */
public class StackBehavior extends StyledBehavior {

    /** Row or column. */
    public enum Direction {
        HORIZONTAL("sw-hstack"), VERTICAL("sw-vstack");
        private final String cssClass;
        Direction(String cssClass) { this.cssClass = cssClass; }
        /** The class this direction writes. */
        public String cssClass() { return cssClass; }
    }

    /** The space between children, from the skin's spacing; {@code DEFAULT} writes no attribute. */
    public enum Gap {
        SMALL("sm"), DEFAULT(null), LARGE("lg");
        private final String value;
        Gap(String value) { this.value = value; }
        public String value() { return value; }
    }

    /** Where the children sit along the stack's direction; {@code DEFAULT} is {@code START} and writes no attribute. */
    public enum Justify {
        START(null), CENTER("center"), END("end"), BETWEEN("between");
        private final String value;
        Justify(String value) { this.value = value; }
        public String value() { return value; }
    }

    private final Direction direction;
    private Gap gap = Gap.DEFAULT;
    private Justify justify = Justify.START;

    public StackBehavior(Direction direction) {
        super(Objects.requireNonNull(direction).cssClass());
        this.direction = direction;
    }

    public Direction getDirection() { return direction; }

    public Gap getGap() { return gap; }

    public StackBehavior setGap(Gap gap) {
        this.gap = Objects.requireNonNull(gap);
        return this;
    }

    public Justify getJustify() { return justify; }

    /** {@code BETWEEN} puts the first child at the start and the last at the end, for a title and its actions. */
    public StackBehavior setJustify(Justify justify) {
        this.justify = Objects.requireNonNull(justify);
        return this;
    }

    @Override
    public void onComponentTag(Component component, ComponentTag tag) {
        super.onComponentTag(component, tag);
        LayoutAttributes.put(tag, "data-gap", gap.value());
        LayoutAttributes.put(tag, "data-justify", justify.value());
    }
}

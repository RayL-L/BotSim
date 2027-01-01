package org.darbots.sim.runtime;

import java.util.Objects;

/**
 * Metadata for a discovered FTC OpMode (@TeleOp, @Autonomous, or @OpModeRegistrar).
 */
public final class OpModeDescriptor implements Comparable<OpModeDescriptor> {
    public final String name;
    public final String group;
    public final boolean autonomous;
    public final String className;
    public final Object factoryTag; // opaque bridge-owned instantiation handle

    public OpModeDescriptor(String name, String group, boolean autonomous, String className, Object factoryTag) {
        this.name = name != null && !name.isEmpty() ? name : className;
        this.group = group != null ? group : "";
        this.autonomous = autonomous;
        this.className = className;
        this.factoryTag = factoryTag;
    }

    public String displayLabel() {
        String tag = autonomous ? "[Auto] " : "[TeleOp] ";
        return group.isEmpty() ? tag + name : tag + group + ": " + name;
    }

    @Override
    public int compareTo(OpModeDescriptor other) {
        int a = Boolean.compare(this.autonomous, other.autonomous);
        if (a != 0) return a;
        int g = this.group.compareToIgnoreCase(other.group);
        if (g != 0) return g;
        return this.name.compareToIgnoreCase(other.name);
    }

    @Override
    public String toString() {
        return displayLabel();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OpModeDescriptor)) return false;
        OpModeDescriptor that = (OpModeDescriptor) o;
        return autonomous == that.autonomous
                && Objects.equals(name, that.name)
                && Objects.equals(group, that.group)
                && Objects.equals(className, that.className);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, group, autonomous, className);
    }
}

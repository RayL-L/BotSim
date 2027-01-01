package org.firstinspires.ftc.robotcore.internal.opmode;

/**
 * Standard FTC SDK OpMode metadata descriptor used by @OpModeRegistrar methods.
 */
public class OpModeMeta {

    public enum Flavor {
        TELEOP,
        AUTONOMOUS,
        SYSTEM
    }

    public final String name;
    public final String group;
    public final Flavor flavor;

    private OpModeMeta(String name, String group, Flavor flavor) {
        this.name = name;
        this.group = group != null ? group : "";
        this.flavor = flavor != null ? flavor : Flavor.TELEOP;
    }

    public static class Builder {
        private String name = "";
        private String group = "";
        private Flavor flavor = Flavor.TELEOP;

        public Builder setName(String name) { this.name = name; return this; }
        public Builder setGroup(String group) { this.group = group; return this; }
        public Builder setFlavor(Flavor flavor) { this.flavor = flavor; return this; }
        public OpModeMeta build() { return new OpModeMeta(name, group, flavor); }
    }
}

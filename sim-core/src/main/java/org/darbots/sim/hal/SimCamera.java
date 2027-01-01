package org.darbots.sim.hal;

/**
 * Pure headless virtual camera handle (ready for simulated AprilTag & vision pipelines).
 */
public class SimCamera {
    private final String name;

    public SimCamera(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}

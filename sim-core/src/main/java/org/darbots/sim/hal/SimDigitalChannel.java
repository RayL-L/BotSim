package org.darbots.sim.hal;

/**
 * Pure headless simulated digital I/O channel (limit switch, beam-break, touch sensor).
 */
public class SimDigitalChannel {
    private final String name;
    private volatile boolean state = false;

    public SimDigitalChannel(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean getState() {
        return state;
    }

    public void setState(boolean state) {
        this.state = state;
    }

    public void reset() {
        this.state = false;
    }
}

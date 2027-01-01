package org.darbots.sim.hal;

/**
 * Pure headless simulated distance / range sensor (millimeters).
 */
public class SimDistanceSensor {
    public static final double OUT_OF_RANGE_MM = 8200.0;

    private final String name;
    private volatile double distanceMm = OUT_OF_RANGE_MM;

    public SimDistanceSensor(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public double getDistanceMm() {
        return distanceMm;
    }

    public void setDistanceMm(double distanceMm) {
        this.distanceMm = distanceMm;
    }

    public void reset() {
        this.distanceMm = OUT_OF_RANGE_MM;
    }
}

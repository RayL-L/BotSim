package org.darbots.sim.hal;

/**
 * Pure headless simulated RGBA color sensor.
 */
public class SimColorSensor {
    private final String name;
    private volatile int red, green, blue, alpha;

    public SimColorSensor(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setRgba(int r, int g, int b, int a) {
        this.red = r;
        this.green = g;
        this.blue = b;
        this.alpha = a;
    }

    public int red() { return red; }
    public int green() { return green; }
    public int blue() { return blue; }
    public int alpha() { return alpha; }

    public void reset() {
        red = green = blue = alpha = 0;
    }
}

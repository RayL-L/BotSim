package org.darbots.sim.hal;

/**
 * Pure headless simulated analog input channel.
 */
public class SimAnalogInput {
    private final String name;
    private volatile double voltage = 0.0;
    private final double maxVoltage = 3.3;

    public SimAnalogInput(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public double getVoltage() {
        return voltage;
    }

    public void setVoltage(double voltage) {
        this.voltage = Math.max(0.0, Math.min(maxVoltage, voltage));
    }

    public double getMaxVoltage() {
        return maxVoltage;
    }

    public void reset() {
        this.voltage = 0.0;
    }
}

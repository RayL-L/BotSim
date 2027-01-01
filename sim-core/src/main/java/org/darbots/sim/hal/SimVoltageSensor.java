package org.darbots.sim.hal;

/**
 * Pure headless simulated battery voltage sensor (REV Control Hub).
 */
public class SimVoltageSensor {

    private final String name;
    private volatile double nominalVoltage = 12.6;
    private volatile double currentVoltage = 12.6;

    public SimVoltageSensor(String name, double nominalVoltage) {
        this.name = name;
        this.nominalVoltage = nominalVoltage;
        this.currentVoltage = nominalVoltage;
    }

    public String getName() {
        return name;
    }

    public double getVoltage() {
        return currentVoltage;
    }

    public void setNominalVoltage(double volts) {
        this.nominalVoltage = volts;
        this.currentVoltage = volts;
    }

    /** Optional slight voltage sag proportional to aggregate normalized motor draw. */
    public void updateLoad(double totalMotorPowerSum) {
        double sag = Math.min(1.2, Math.abs(totalMotorPowerSum) * 0.12);
        this.currentVoltage = Math.max(9.5, nominalVoltage - sag);
    }

    public void reset() {
        this.currentVoltage = nominalVoltage;
    }
}

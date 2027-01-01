package org.darbots.sim.hal;

/**
 * Pure headless 3D IMU directly fed by the ODE4J chassis pose and angular velocity
 * (no noisy wall-clock finite differencing).
 */
public class SimIMU {

    private final String name;
    private boolean initialized = false;
    private double rawYawRad = 0.0;
    private double yawOffsetRad = 0.0;
    private double pitchRad = 0.0;
    private double rollRad = 0.0;
    private double wxRadPerSec = 0.0;
    private double wyRadPerSec = 0.0;
    private double wzRadPerSec = 0.0;

    public SimIMU(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public synchronized void initialize() {
        initialized = true;
        yawOffsetRad = rawYawRad;
    }

    public synchronized boolean isInitialized() {
        return initialized;
    }

    public synchronized void resetYaw() {
        yawOffsetRad = rawYawRad;
    }

    public synchronized void updateFromPhysics(double yawRad, double pitchRad, double rollRad,
                                               double wx, double wy, double wz) {
        this.rawYawRad = yawRad;
        this.pitchRad = pitchRad;
        this.rollRad = rollRad;
        this.wxRadPerSec = wx;
        this.wyRadPerSec = wy;
        this.wzRadPerSec = wz;
    }

    public synchronized double getYawRadians() {
        return normalizeAngle(rawYawRad - yawOffsetRad);
    }

    public synchronized double getPitchRadians() {
        return pitchRad;
    }

    public synchronized double getRollRadians() {
        return rollRad;
    }

    public synchronized double getWxRadPerSec() {
        return wxRadPerSec;
    }

    public synchronized double getWyRadPerSec() {
        return wyRadPerSec;
    }

    public synchronized double getWzRadPerSec() {
        return wzRadPerSec;
    }

    public synchronized void reset() {
        initialized = false;
        yawOffsetRad = rawYawRad;
        wxRadPerSec = 0.0;
        wyRadPerSec = 0.0;
        wzRadPerSec = 0.0;
    }

    private static double normalizeAngle(double rad) {
        while (rad > Math.PI) rad -= 2.0 * Math.PI;
        while (rad < -Math.PI) rad += 2.0 * Math.PI;
        return rad;
    }
}

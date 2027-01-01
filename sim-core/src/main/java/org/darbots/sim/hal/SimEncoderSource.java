package org.darbots.sim.hal;

/**
 * Optional external encoder source attached to a motor port (mirrors plugging a dead-wheel
 * odometry pod into a REV Control Hub motor encoder slot while the motor port still powers a wheel).
 */
public interface SimEncoderSource {
    int getPositionTicks();
    double getVelocityTicksPerSec();
    void reset();
}

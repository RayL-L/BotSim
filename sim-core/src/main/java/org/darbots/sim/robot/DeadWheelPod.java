package org.darbots.sim.robot;

import org.darbots.sim.hal.SimEncoderSource;

/**
 * Simulated dead-wheel odometry pod driven by true ODE4J chassis linear/angular velocity.
 * Plugs into a {@link org.darbots.sim.hal.SimMotor}'s encoder port just like on a REV Control Hub.
 */
public class DeadWheelPod implements SimEncoderSource {

    private final double inPerTick;
    private final double offsetTicks;
    private final boolean parallel; // true = measures forward (+X RR), false = measures left (+Y RR)
    private final boolean physicalInvert;

    private double positionTicks = 0.0;
    private double velocityTicksPerSec = 0.0;

    public DeadWheelPod(double inPerTick, double offsetTicks, boolean parallel, boolean physicalInvert) {
        this.inPerTick = inPerTick;
        this.offsetTicks = offsetTicks;
        this.parallel = parallel;
        this.physicalInvert = physicalInvert;
    }

    /**
     * Updates pod position and velocity from true chassis velocity in RoadRunner body frame
     * (vxForwardInPerSec, vyLeftInPerSec, omegaCcwRadPerSec).
     */
    public synchronized void updateFromBodyVelocity(double vxForwardInPerSec, double vyLeftInPerSec,
                                                    double omegaCcwRadPerSec, double dtSeconds) {
        double velTicks = parallel
                ? (vxForwardInPerSec / inPerTick) + offsetTicks * omegaCcwRadPerSec
                : (vyLeftInPerSec / inPerTick) + offsetTicks * omegaCcwRadPerSec;

        if (physicalInvert) {
            velTicks = -velTicks;
        }
        velocityTicksPerSec = velTicks;
        positionTicks += velTicks * dtSeconds;
    }

    @Override
    public synchronized int getPositionTicks() {
        return (int) Math.floor(positionTicks);
    }

    @Override
    public synchronized double getVelocityTicksPerSec() {
        return velocityTicksPerSec;
    }

    @Override
    public synchronized void reset() {
        positionTicks = 0.0;
        velocityTicksPerSec = 0.0;
    }
}

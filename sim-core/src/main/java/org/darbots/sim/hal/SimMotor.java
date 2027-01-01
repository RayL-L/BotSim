package org.darbots.sim.hal;

import java.util.Random;

/**
 * Pure headless simulated DC motor backed by {@link SimMotorType}.
 * Supports RUN_WITHOUT_ENCODER, RUN_USING_ENCODER, RUN_TO_POSITION, STOP_AND_RESET_ENCODER,
 * optional external encoder sources (for dead-wheel pods on motor slots), and physics feedback.
 */
public class SimMotor {

    public enum RunMode {
        RUN_WITHOUT_ENCODER,
        RUN_USING_ENCODER,
        RUN_TO_POSITION,
        STOP_AND_RESET_ENCODER
    }

    public enum Direction {
        FORWARD,
        REVERSE
    }

    public enum ZeroPowerBehavior {
        BRAKE,
        FLOAT
    }

    private static final double RTP_KP = 5.0;

    private final String name;
    private final SimMotorType motorType;
    private final Random random = new Random();

    private RunMode mode = RunMode.RUN_WITHOUT_ENCODER;
    private Direction direction = Direction.FORWARD;
    private ZeroPowerBehavior zeroPowerBehavior = ZeroPowerBehavior.BRAKE;

    private double power = 0.0;              // logical [-1, 1]
    private double speed = 0.0;              // logical normalized speed [-1, 1]
    private double actualPosition = 0.0;     // physical shaft ticks
    private double encoderBasePosition = 0.0;
    private int targetPosition = 0;

    private boolean velocityControlActive = false;
    private double targetVelocityTicksPerSec = 0.0;
    private double measuredVelocityTicksPerSec = 0.0;
    private boolean hasPhysicsVelocityFeedback = false;

    private double randomErrorFrac = 0.0;
    private double systematicErrorFrac = 0.0;
    private double inertia = 0.0;

    private volatile SimEncoderSource externalEncoder = null;

    public SimMotor(String name, SimMotorType motorType) {
        this.name = name;
        this.motorType = motorType;
    }

    public String getName() {
        return name;
    }

    public SimMotorType getMotorType() {
        return motorType;
    }

    public void setEncoderSource(SimEncoderSource source) {
        this.externalEncoder = source;
    }

    public SimEncoderSource getEncoderSource() {
        return externalEncoder;
    }

    private boolean isPhysicallyFlipped() {
        return (direction == Direction.FORWARD && motorType.reversed)
                || (direction == Direction.REVERSE && !motorType.reversed);
    }

    public synchronized void setMode(RunMode mode) {
        this.mode = mode;
        this.power = 0.0;
        this.velocityControlActive = false;
        this.targetVelocityTicksPerSec = 0.0;
        if (mode == RunMode.STOP_AND_RESET_ENCODER) {
            encoderBasePosition = actualPosition;
            SimEncoderSource ext = externalEncoder;
            if (ext != null) {
                ext.reset();
            }
        }
    }

    public synchronized RunMode getMode() {
        return mode;
    }

    public synchronized void setDirection(Direction direction) {
        this.direction = direction;
    }

    public synchronized Direction getDirection() {
        return direction;
    }

    public synchronized void setZeroPowerBehavior(ZeroPowerBehavior behavior) {
        this.zeroPowerBehavior = behavior;
    }

    public synchronized ZeroPowerBehavior getZeroPowerBehavior() {
        return zeroPowerBehavior;
    }

    public synchronized void setPower(double power) {
        this.velocityControlActive = false;
        this.power = Math.max(-1.0, Math.min(1.0, power));
    }

    public synchronized double getPower() {
        return power;
    }

    public synchronized void setVelocity(double ticksPerSecond) {
        this.velocityControlActive = true;
        this.targetVelocityTicksPerSec = ticksPerSecond;
        this.power = Math.max(-1.0, Math.min(1.0, ticksPerSecond / motorType.maxTicksPerSecond));
    }

    public synchronized double getVelocity() {
        SimEncoderSource ext = externalEncoder;
        if (ext != null) {
            double v = ext.getVelocityTicksPerSec();
            return isPhysicallyFlipped() ? -v : v;
        }
        if (hasPhysicsVelocityFeedback) {
            return isPhysicallyFlipped() ? -measuredVelocityTicksPerSec : measuredVelocityTicksPerSec;
        }
        return speed * motorType.maxTicksPerSecond;
    }

    public synchronized int getCurrentPosition() {
        SimEncoderSource ext = externalEncoder;
        if (ext != null) {
            int pos = ext.getPositionTicks();
            return isPhysicallyFlipped() ? -pos : pos;
        }
        int result = (int) Math.floor(actualPosition - encoderBasePosition);
        return isPhysicallyFlipped() ? -result : result;
    }

    public synchronized void setTargetPosition(int ticks) {
        this.targetPosition = ticks;
    }

    public synchronized int getTargetPosition() {
        return targetPosition;
    }

    public synchronized boolean isBusy() {
        final double maxRotOffset = 0.02;
        int pos = getCurrentPosition();
        boolean atTarget = Math.abs(pos - targetPosition) / motorType.ticksPerRotation < maxRotOffset;
        boolean almostStopped = Math.abs(speed) / (RTP_KP * motorType.ticksPerRotation) < maxRotOffset;
        return mode == RunMode.RUN_TO_POSITION && Math.abs(power) > 0.0001 && (!atTarget || !almostStopped);
    }

    public synchronized void setRandomErrorFrac(double frac) {
        this.randomErrorFrac = Math.max(0.0, frac);
    }

    public synchronized void setSystematicErrorFrac(double frac) {
        this.systematicErrorFrac = frac;
    }

    public synchronized void setInertia(double inertia) {
        this.inertia = Math.max(0.0, Math.min(0.99, inertia));
    }

    /**
     * Advances internal motor model by {@code dtSeconds} and returns the requested
     * physical shaft displacement in ticks (signed in physical motor frame).
     */
    public synchronized double step(double dtSeconds) {
        if (mode == RunMode.STOP_AND_RESET_ENCODER) {
            speed = 0.0;
            return 0.0;
        }

        double targetSpeed;
        if (mode == RunMode.RUN_TO_POSITION) {
            double raw = RTP_KP * (double) (targetPosition - getCurrentPosition()) / motorType.maxTicksPerSecond;
            double absPower = Math.abs(power);
            targetSpeed = Math.max(-absPower, Math.min(absPower, raw));
        } else if (velocityControlActive && mode == RunMode.RUN_USING_ENCODER) {
            targetSpeed = Math.max(-1.0, Math.min(1.0, targetVelocityTicksPerSec / motorType.maxTicksPerSecond));
        } else {
            targetSpeed = power;
        }

        // Scale inertia response consistently regardless of substep dt (reference dt = 10 ms)
        double alpha = 1.0 - Math.pow(Math.max(1e-6, inertia), dtSeconds / 0.010);
        if (inertia <= 0.0) {
            alpha = 1.0;
        }
        double speedChange = alpha * (targetSpeed - speed);
        double avgSpeed = speed + speedChange * 0.5;
        speed += speedChange;

        double deltaTicks = avgSpeed * motorType.maxTicksPerSecond * dtSeconds;
        deltaTicks *= (1.0 + systematicErrorFrac + randomErrorFrac * random.nextGaussian());
        if (isPhysicallyFlipped()) {
            deltaTicks = -deltaTicks;
        }

        if (!hasPhysicsVelocityFeedback) {
            actualPosition += deltaTicks;
        }
        return deltaTicks;
    }

    /**
     * Feeds actual physical wheel displacement & velocity back from ODE4J so hitting walls or
     * stalling accurately stops encoder progression.
     */
    public synchronized void applyPhysicsFeedback(double physicalDeltaTicks, double physicalVelTicksPerSec) {
        this.hasPhysicsVelocityFeedback = true;
        this.actualPosition += physicalDeltaTicks;
        this.measuredVelocityTicksPerSec = physicalVelTicksPerSec;
    }

    public synchronized double getShaftRpm() {
        return (getVelocity() / motorType.ticksPerRotation) * 60.0;
    }

    public synchronized void stopAndReset() {
        power = 0.0;
        speed = 0.0;
        actualPosition = 0.0;
        encoderBasePosition = 0.0;
        targetPosition = 0;
        velocityControlActive = false;
        targetVelocityTicksPerSec = 0.0;
        measuredVelocityTicksPerSec = 0.0;
        hasPhysicsVelocityFeedback = false;
        direction = Direction.FORWARD;
        mode = RunMode.RUN_WITHOUT_ENCODER;
        SimEncoderSource ext = externalEncoder;
        if (ext != null) {
            ext.reset();
        }
    }
}

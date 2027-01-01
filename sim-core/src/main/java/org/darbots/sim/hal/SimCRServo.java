package org.darbots.sim.hal;

/**
 * Pure headless simulated continuous-rotation servo.
 */
public class SimCRServo {

    private final String name;
    private final double maxDegreesPerSecond;
    private SimMotor.Direction direction = SimMotor.Direction.FORWARD;
    private double power = 0.0;
    private double positionDegrees = 0.0;

    public SimCRServo(String name, double maxDegreesPerSecond) {
        this.name = name;
        this.maxDegreesPerSecond = maxDegreesPerSecond;
    }

    public String getName() {
        return name;
    }

    public synchronized void setDirection(SimMotor.Direction direction) {
        this.direction = direction;
    }

    public synchronized SimMotor.Direction getDirection() {
        return direction;
    }

    public synchronized void setPower(double power) {
        this.power = Math.max(-1.0, Math.min(1.0, power));
    }

    public synchronized double getPower() {
        return power;
    }

    public synchronized double step(double dtSeconds) {
        double signedPower = direction == SimMotor.Direction.REVERSE ? -power : power;
        double delta = signedPower * maxDegreesPerSecond * dtSeconds;
        positionDegrees += delta;
        return delta;
    }

    public synchronized double getPositionDegrees() {
        return positionDegrees;
    }

    public synchronized void reset() {
        direction = SimMotor.Direction.FORWARD;
        power = 0.0;
        positionDegrees = 0.0;
    }
}

package org.darbots.sim.hal;

/**
 * Pure headless simulated positional servo (0.0 to 1.0).
 */
public class SimServo {

    public enum Direction {
        FORWARD,
        REVERSE
    }

    private final String name;
    private Direction direction = Direction.FORWARD;
    private double limitMin = 0.0;
    private double limitMax = 1.0;
    private double internalPosition = 0.0;

    public SimServo(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public synchronized void setDirection(Direction direction) {
        this.direction = direction;
    }

    public synchronized Direction getDirection() {
        return direction;
    }

    public synchronized void scaleRange(double min, double max) {
        min = Math.max(0.0, Math.min(1.0, min));
        max = Math.max(0.0, Math.min(1.0, max));
        if (min >= max) {
            throw new IllegalArgumentException("Servo scaleRange requires min < max");
        }
        this.limitMin = min;
        this.limitMax = max;
    }

    public synchronized void setPosition(double pos) {
        pos = Math.max(0.0, Math.min(1.0, pos));
        if (direction == Direction.REVERSE) {
            pos = 1.0 - pos;
        }
        this.internalPosition = limitMin + pos * (limitMax - limitMin);
    }

    public synchronized double getPosition() {
        double scaled = (internalPosition - limitMin) / (limitMax - limitMin);
        scaled = Math.max(0.0, Math.min(1.0, scaled));
        return direction == Direction.REVERSE ? 1.0 - scaled : scaled;
    }

    public synchronized double getInternalPosition() {
        return internalPosition;
    }

    public synchronized void reset() {
        direction = Direction.FORWARD;
        limitMin = 0.0;
        limitMax = 1.0;
        internalPosition = 0.0;
    }
}

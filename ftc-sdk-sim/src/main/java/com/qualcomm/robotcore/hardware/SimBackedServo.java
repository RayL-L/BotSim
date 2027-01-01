package com.qualcomm.robotcore.hardware;

import org.darbots.sim.hal.SimServo;

public class SimBackedServo implements Servo {

    private final SimServo sim;

    public SimBackedServo(SimServo sim) {
        this.sim = sim;
    }

    @Override
    public void setDirection(Direction direction) {
        sim.setDirection(direction == Direction.REVERSE ? SimServo.Direction.REVERSE : SimServo.Direction.FORWARD);
    }

    @Override
    public Direction getDirection() {
        return sim.getDirection() == SimServo.Direction.REVERSE ? Direction.REVERSE : Direction.FORWARD;
    }

    @Override public void setPosition(double position) { sim.setPosition(position); }
    @Override public double getPosition() { return sim.getPosition(); }
    @Override public void scaleRange(double min, double max) { sim.scaleRange(min, max); }
}

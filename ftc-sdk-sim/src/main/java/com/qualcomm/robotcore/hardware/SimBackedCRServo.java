package com.qualcomm.robotcore.hardware;

import org.darbots.sim.hal.SimCRServo;
import org.darbots.sim.hal.SimMotor;

public class SimBackedCRServo implements CRServo {

    private final SimCRServo sim;

    public SimBackedCRServo(SimCRServo sim) {
        this.sim = sim;
    }

    @Override
    public void setDirection(Direction direction) {
        sim.setDirection(direction == Direction.REVERSE ? SimMotor.Direction.REVERSE : SimMotor.Direction.FORWARD);
    }

    @Override
    public Direction getDirection() {
        return sim.getDirection() == SimMotor.Direction.REVERSE ? Direction.REVERSE : Direction.FORWARD;
    }

    @Override public void setPower(double power) { sim.setPower(power); }
    @Override public double getPower() { return sim.getPower(); }
}

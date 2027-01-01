package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.DcMotorSimple;

public class OverflowEncoder implements Encoder {

    private final Encoder delegate;

    public OverflowEncoder(Encoder delegate) {
        this.delegate = delegate;
    }

    @Override
    public DcMotorSimple.Direction getDirection() {
        return delegate.getDirection();
    }

    @Override
    public void setDirection(DcMotorSimple.Direction direction) {
        delegate.setDirection(direction);
    }

    @Override
    public PositionVelocityPair getPositionAndVelocity() {
        return delegate.getPositionAndVelocity();
    }
}

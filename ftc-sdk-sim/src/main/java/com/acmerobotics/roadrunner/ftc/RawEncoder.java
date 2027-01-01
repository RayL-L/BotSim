package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

/**
 * Desktop RoadRunner RawEncoder: reversing this encoder ONLY flips its read sign,
 * leaving the underlying {@link DcMotorEx}'s drive direction untouched (exact RR 1.0 behavior).
 */
public class RawEncoder implements Encoder {

    private final DcMotorEx motor;
    private DcMotorSimple.Direction direction = DcMotorSimple.Direction.FORWARD;

    public RawEncoder(DcMotorEx motor) {
        this.motor = motor;
    }

    @Override
    public DcMotorSimple.Direction getDirection() {
        return direction;
    }

    @Override
    public void setDirection(DcMotorSimple.Direction direction) {
        this.direction = direction != null ? direction : DcMotorSimple.Direction.FORWARD;
    }

    @Override
    public PositionVelocityPair getPositionAndVelocity() {
        int sign = direction == DcMotorSimple.Direction.REVERSE ? -1 : 1;
        return new PositionVelocityPair(
                sign * motor.getCurrentPosition(),
                sign * motor.getVelocity()
        );
    }
}

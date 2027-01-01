package com.arcrobotics.ftclib.hardware.motors;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Motor {
    public enum RunMode { VelocityControl, PositionControl, RawPower }
    public enum ZeroPowerBehavior { UNKNOWN, BRAKE, FLOAT }

    public final DcMotor motor;

    public Motor(HardwareMap hMap, String id) {
        this.motor = hMap.get(DcMotor.class, id);
    }

    public void set(double output) { motor.setPower(output); }
    public double get() { return motor.getPower(); }
    public int getCurrentPosition() { return motor.getCurrentPosition(); }
    public void stopMotor() { motor.setPower(0); }
}

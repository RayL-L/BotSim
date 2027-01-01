package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

public class LazyImu {
    private final HardwareMap hardwareMap;
    private final String name;
    private final IMU.ImuOrientationOnRobot orientation;
    private IMU cached;

    public LazyImu(HardwareMap hardwareMap, String name, IMU.ImuOrientationOnRobot orientation) {
        this.hardwareMap = hardwareMap;
        this.name = name;
        this.orientation = orientation;
    }

    public synchronized IMU get() {
        if (cached == null) {
            cached = hardwareMap.get(IMU.class, name);
            cached.initialize(new IMU.Parameters(orientation));
        }
        return cached;
    }
}

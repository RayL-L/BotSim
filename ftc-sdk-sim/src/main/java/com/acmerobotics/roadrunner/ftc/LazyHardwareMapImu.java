package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

/**
 * RoadRunner FTC 0.1.25 LazyHardwareMapImu implementation.
 */
public class LazyHardwareMapImu extends LazyImu {
    public LazyHardwareMapImu(HardwareMap hardwareMap, String name, IMU.ImuOrientationOnRobot orientation) {
        super(hardwareMap, name, orientation);
    }
}

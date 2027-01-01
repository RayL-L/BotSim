package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.HardwareMap;

@FunctionalInterface
public interface DriveViewFactory {
    DriveView make(HardwareMap hardwareMap);
}

package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.hardware.HardwareMap;

public final class LynxFirmware {
    private LynxFirmware() {}

    public static void throwIfModulesAreOutdated(HardwareMap hardwareMap) {
        // Desktop simulation always exposes up-to-date virtual hub firmware.
    }
}

package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

public class LateralRampLogger extends LinearOpMode {
    private final DriveViewFactory dvf;
    public LateralRampLogger(DriveViewFactory dvf) { this.dvf = dvf; }
    @Override public void runOpMode() {
        DriveView view = dvf.make(hardwareMap);
        telemetry.addData("Status", "LateralRampLogger ready (sim)");
        telemetry.update();
        waitForStart();
        while (opModeIsActive()) { idle(); }
    }
}

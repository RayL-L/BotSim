package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

public class ManualFeedforwardTuner extends LinearOpMode {
    private final DriveViewFactory dvf;
    public ManualFeedforwardTuner(DriveViewFactory dvf) { this.dvf = dvf; }
    @Override public void runOpMode() {
        DriveView view = dvf.make(hardwareMap);
        telemetry.addData("Status", "ManualFeedforwardTuner ready (sim)");
        telemetry.update();
        waitForStart();
        while (opModeIsActive()) { idle(); }
    }
}

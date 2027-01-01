package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

public class ForwardRampLogger extends LinearOpMode {
    private final DriveViewFactory dvf;
    public ForwardRampLogger(DriveViewFactory dvf) { this.dvf = dvf; }
    @Override public void runOpMode() {
        DriveView view = dvf.make(hardwareMap);
        telemetry.addData("Status", "ForwardRampLogger ready (sim)");
        telemetry.update();
        waitForStart();
        while (opModeIsActive()) { idle(); }
    }
}

package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

public class MecanumMotorDirectionDebugger extends LinearOpMode {
    private final DriveViewFactory dvf;
    public MecanumMotorDirectionDebugger(DriveViewFactory dvf) { this.dvf = dvf; }
    @Override public void runOpMode() {
        DriveView view = dvf.make(hardwareMap);
        telemetry.addData("Status", "MecanumMotorDirectionDebugger ready (sim)");
        telemetry.update();
        waitForStart();
        while (opModeIsActive()) { idle(); }
    }
}

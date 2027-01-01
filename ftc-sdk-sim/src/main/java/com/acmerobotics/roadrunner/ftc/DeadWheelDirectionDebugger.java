package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

public class DeadWheelDirectionDebugger extends LinearOpMode {
    private final DriveViewFactory dvf;
    public DeadWheelDirectionDebugger(DriveViewFactory dvf) { this.dvf = dvf; }
    @Override public void runOpMode() {
        DriveView view = dvf.make(hardwareMap);
        telemetry.addData("Status", "DeadWheelDirectionDebugger ready (sim)");
        telemetry.update();
        waitForStart();
        while (opModeIsActive()) { idle(); }
    }
}

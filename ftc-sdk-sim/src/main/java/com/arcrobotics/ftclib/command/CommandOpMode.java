package com.arcrobotics.ftclib.command;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

/**
 * Standard FTCLib CommandOpMode base class with clean CommandScheduler reset on exit.
 */
public abstract class CommandOpMode extends LinearOpMode {

    public abstract void initialize();

    public void run() {
        CommandScheduler.getInstance().run();
    }

    public void reset() {
        CommandScheduler.getInstance().reset();
    }

    public void schedule(Command... commands) {
        CommandScheduler.getInstance().schedule(commands);
    }

    public void register(Subsystem... subsystems) {
        CommandScheduler.getInstance().registerSubsystem(subsystems);
    }

    @Override
    public void runOpMode() throws InterruptedException {
        reset();
        initialize();

        waitForStart();

        try {
            while (!isStopRequested() && opModeIsActive()) {
                run();
                idle();
            }
        } finally {
            reset();
        }
    }
}

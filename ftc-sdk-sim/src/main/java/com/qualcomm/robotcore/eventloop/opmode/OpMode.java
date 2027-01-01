package com.qualcomm.robotcore.eventloop.opmode;

import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * Standard FTC SDK OpMode base class (zero UI/JavaFX coupling).
 */
public abstract class OpMode {

    public Gamepad gamepad1;
    public Gamepad gamepad2;
    public Telemetry telemetry;
    public HardwareMap hardwareMap;

    public double time = 0.0;
    private long startNanos = System.nanoTime();
    private int msStuckDetectInit = 5000;
    private int msStuckDetectInitLoop = 5000;
    private int msStuckDetectStart = 5000;
    private int msStuckDetectLoop = 5000;
    private int msStuckDetectStop = 1000;

    /** Internal simulator wiring invoked by FtcSdkSimBridge prior to init(). */
    public final void internalAttach(HardwareMap hardwareMap, Gamepad gamepad1, Gamepad gamepad2, Telemetry telemetry) {
        this.hardwareMap = hardwareMap;
        this.gamepad1 = gamepad1;
        this.gamepad2 = gamepad2;
        this.telemetry = telemetry;
        this.startNanos = System.nanoTime();
    }

    public double getRuntime() {
        return (System.nanoTime() - startNanos) / 1_000_000_000.0;
    }

    public void resetStartTime() {
        this.startNanos = System.nanoTime();
    }

    public void resetRuntime() {
        resetStartTime();
    }

    public abstract void init();
    public void init_loop() {}
    public void start() {}
    public abstract void loop();
    public void stop() {}

    public void internalPreInit() {}
    public void internalPostInitLoop() {
        if (telemetry != null) telemetry.update();
    }
    public void internalPostLoop() {
        if (telemetry != null) telemetry.update();
    }
}

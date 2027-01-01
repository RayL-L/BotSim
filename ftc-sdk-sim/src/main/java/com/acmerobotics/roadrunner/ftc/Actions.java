package com.acmerobotics.roadrunner.ftc;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.canvas.Canvas;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.acmerobotics.roadrunner.Action;

/**
 * Desktop-safe RoadRunner blocking Action executor (respects thread interruption on OpMode STOP).
 */
public final class Actions {
    private Actions() {}

    public static void runBlocking(Action action) {
        if (action == null) return;
        FtcDashboard dash = FtcDashboard.getInstance();
        Canvas preview = new Canvas();
        action.preview(preview);

        while (!Thread.currentThread().isInterrupted()) {
            TelemetryPacket packet = new TelemetryPacket();
            packet.fieldOverlay().getOperations().addAll(preview.getOperations());
            boolean keepGoing = action.run(packet);
            dash.sendTelemetryPacket(packet);
            if (!keepGoing) {
                break;
            }
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}

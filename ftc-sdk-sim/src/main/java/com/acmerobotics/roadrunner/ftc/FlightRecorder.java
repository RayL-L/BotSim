package com.acmerobotics.roadrunner.ftc;

public final class FlightRecorder {
    private FlightRecorder() {}

    public static void write(String channel, Object message) {
        // Desktop no-op (avoids writing to Android /sdcard/FIRST paths).
    }
}

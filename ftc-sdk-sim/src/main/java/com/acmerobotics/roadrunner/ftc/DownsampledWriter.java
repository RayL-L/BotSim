package com.acmerobotics.roadrunner.ftc;

public class DownsampledWriter {
    private final String channel;
    private final long minPeriodNanos;
    private long lastWriteNanos = 0;

    public DownsampledWriter(String channel, long minPeriodNanos) {
        this.channel = channel;
        this.minPeriodNanos = minPeriodNanos;
    }

    public void write(Object message) {
        long now = System.nanoTime();
        if (now - lastWriteNanos >= minPeriodNanos) {
            lastWriteNanos = now;
            FlightRecorder.write(channel, message);
        }
    }
}

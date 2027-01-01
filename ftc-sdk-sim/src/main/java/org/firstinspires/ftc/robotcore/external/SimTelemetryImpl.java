package org.firstinspires.ftc.robotcore.external;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Thread-safe desktop implementation of FTC {@link Telemetry} publishing formatted text to a sink.
 */
public class SimTelemetryImpl implements Telemetry {

    private final Consumer<String> sink;
    private final List<String> lines = new ArrayList<>();
    private boolean autoClear = true;
    private int msTransmissionInterval = 50;
    private String itemSeparator = " | ";
    private String captionValueSeparator = " : ";

    public SimTelemetryImpl(Consumer<String> sink) {
        this.sink = sink != null ? sink : s -> {};
    }

    private final class SimpleItem implements Item {
        private String caption;
        private String value;
        private boolean retained;
        private final int index;

        SimpleItem(String caption, String value, int index) {
            this.caption = caption;
            this.value = value;
            this.index = index;
        }

        private void syncLine() {
            synchronized (SimTelemetryImpl.this) {
                if (index >= 0 && index < lines.size()) {
                    lines.set(index, caption + captionValueSeparator + value);
                }
            }
        }

        @Override public String getCaption() { return caption; }
        @Override public Item setCaption(String c) { this.caption = c; syncLine(); return this; }
        @Override public Item setValue(String fmt, Object... args) { this.value = String.format(fmt, args); syncLine(); return this; }
        @Override public Item setValue(Object v) { this.value = String.valueOf(v); syncLine(); return this; }
        @Override public Item setRetained(Boolean r) { this.retained = Boolean.TRUE.equals(r); return this; }
        @Override public boolean isRetained() { return retained; }
        @Override public Item addData(String c, String fmt, Object... args) { return SimTelemetryImpl.this.addData(c, fmt, args); }
        @Override public Item addData(String c, Object v) { return SimTelemetryImpl.this.addData(c, v); }
    }

    private final class SimpleLine implements Line {
        @Override public Item addData(String c, String fmt, Object... args) { return SimTelemetryImpl.this.addData(c, fmt, args); }
        @Override public Item addData(String c, Object v) { return SimTelemetryImpl.this.addData(c, v); }
    }

    @Override
    public synchronized Item addData(String caption, String format, Object... args) {
        String val = String.format(format, args);
        lines.add(caption + captionValueSeparator + val);
        return new SimpleItem(caption, val, lines.size() - 1);
    }

    @Override
    public synchronized Item addData(String caption, Object value) {
        String val = String.valueOf(value);
        lines.add(caption + captionValueSeparator + val);
        return new SimpleItem(caption, val, lines.size() - 1);
    }

    @Override
    public synchronized Line addLine() {
        lines.add("");
        return new SimpleLine();
    }

    @Override
    public synchronized Line addLine(String lineCaption) {
        lines.add(lineCaption != null ? lineCaption : "");
        return new SimpleLine();
    }

    @Override public synchronized boolean removeItem(Item item) { return false; }
    @Override public synchronized boolean removeLine(Line line) { return false; }
    @Override public synchronized void clear() { lines.clear(); }
    @Override public synchronized void clearAll() { lines.clear(); }

    @Override
    public synchronized boolean update() {
        if (!lines.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String l : lines) {
                sb.append(l).append('\n');
            }
            sink.accept(sb.toString());
            if (autoClear) {
                lines.clear();
            }
            return true;
        }
        return false;
    }

    @Override public synchronized boolean isAutoClear() { return autoClear; }
    @Override public synchronized void setAutoClear(boolean autoClear) { this.autoClear = autoClear; }
    @Override public synchronized int getMsTransmissionInterval() { return msTransmissionInterval; }
    @Override public synchronized void setMsTransmissionInterval(int ms) { this.msTransmissionInterval = ms; }
    @Override public synchronized String getItemSeparator() { return itemSeparator; }
    @Override public synchronized void setItemSeparator(String s) { this.itemSeparator = s; }
    @Override public synchronized String getCaptionValueSeparator() { return captionValueSeparator; }
    @Override public synchronized void setCaptionValueSeparator(String s) { this.captionValueSeparator = s; }
}

package com.acmerobotics.dashboard.telemetry;

import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Standard FtcDashboard MultipleTelemetry forwarding calls to all wrapped Telemetry objects.
 */
public class MultipleTelemetry implements Telemetry {

    private final List<Telemetry> delegates = new ArrayList<>();

    public MultipleTelemetry(Telemetry... telemetries) {
        if (telemetries != null) {
            for (Telemetry t : telemetries) {
                if (t != null) delegates.add(t);
            }
        }
    }

    public void addTelemetry(Telemetry t) {
        if (t != null) delegates.add(t);
    }

    @Override
    public Item addData(String caption, String format, Object... args) {
        Item first = null;
        for (Telemetry t : delegates) {
            Item item = t.addData(caption, format, args);
            if (first == null) first = item;
        }
        return first;
    }

    @Override
    public Item addData(String caption, Object value) {
        Item first = null;
        for (Telemetry t : delegates) {
            Item item = t.addData(caption, value);
            if (first == null) first = item;
        }
        return first;
    }

    @Override
    public Line addLine() {
        Line first = null;
        for (Telemetry t : delegates) {
            Line l = t.addLine();
            if (first == null) first = l;
        }
        return first;
    }

    @Override
    public Line addLine(String lineCaption) {
        Line first = null;
        for (Telemetry t : delegates) {
            Line l = t.addLine(lineCaption);
            if (first == null) first = l;
        }
        return first;
    }

    @Override public boolean removeItem(Item item) { return delegates.stream().anyMatch(t -> t.removeItem(item)); }
    @Override public boolean removeLine(Line line) { return delegates.stream().anyMatch(t -> t.removeLine(line)); }
    @Override public void clear() { delegates.forEach(Telemetry::clear); }
    @Override public void clearAll() { delegates.forEach(Telemetry::clearAll); }

    @Override
    public boolean update() {
        boolean any = false;
        for (Telemetry t : delegates) {
            if (t.update()) any = true;
        }
        return any;
    }

    @Override public boolean isAutoClear() { return delegates.isEmpty() || delegates.get(0).isAutoClear(); }
    @Override public void setAutoClear(boolean autoClear) { delegates.forEach(t -> t.setAutoClear(autoClear)); }
    @Override public int getMsTransmissionInterval() { return delegates.isEmpty() ? 50 : delegates.get(0).getMsTransmissionInterval(); }
    @Override public void setMsTransmissionInterval(int ms) { delegates.forEach(t -> t.setMsTransmissionInterval(ms)); }
    @Override public String getItemSeparator() { return delegates.isEmpty() ? " | " : delegates.get(0).getItemSeparator(); }
    @Override public void setItemSeparator(String s) { delegates.forEach(t -> t.setItemSeparator(s)); }
    @Override public String getCaptionValueSeparator() { return delegates.isEmpty() ? " : " : delegates.get(0).getCaptionValueSeparator(); }
    @Override public void setCaptionValueSeparator(String s) { delegates.forEach(t -> t.setCaptionValueSeparator(s)); }
}

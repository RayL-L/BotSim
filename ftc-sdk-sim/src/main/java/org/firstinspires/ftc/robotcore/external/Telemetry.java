package org.firstinspires.ftc.robotcore.external;

/**
 * Standard FTC SDK Telemetry interface (compatible with FtcDashboard MultipleTelemetry & TeamCode).
 */
public interface Telemetry {

    interface Item {
        String getCaption();
        Item setCaption(String caption);
        Item setValue(String format, Object... args);
        Item setValue(Object value);
        Item setRetained(Boolean retained);
        boolean isRetained();
        Item addData(String caption, String format, Object... args);
        Item addData(String caption, Object value);
    }

    interface Line {
        Item addData(String caption, String format, Object... args);
        Item addData(String caption, Object value);
    }

    Item addData(String caption, String format, Object... args);
    Item addData(String caption, Object value);
    Line addLine();
    Line addLine(String lineCaption);
    boolean removeItem(Item item);
    boolean removeLine(Line line);
    void clear();
    void clearAll();
    boolean update();
    boolean isAutoClear();
    void setAutoClear(boolean autoClear);
    int getMsTransmissionInterval();
    void setMsTransmissionInterval(int msTransmissionInterval);
    String getItemSeparator();
    void setItemSeparator(String itemSeparator);
    String getCaptionValueSeparator();
    void setCaptionValueSeparator(String captionValueSeparator);
}

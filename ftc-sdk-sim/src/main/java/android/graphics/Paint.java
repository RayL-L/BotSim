package android.graphics;

public class Paint {
    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    private int color;
    private Style style = Style.FILL;
    private float strokeWidth = 1.0f;

    public void setColor(int color) { this.color = color; }
    public int getColor() { return color; }
    public void setStyle(Style style) { this.style = style; }
    public Style getStyle() { return style; }
    public void setStrokeWidth(float width) { this.strokeWidth = width; }
    public float getStrokeWidth() { return strokeWidth; }
}

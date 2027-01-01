package android.graphics;

public class PointF {
    public float x, y;
    public PointF() {}
    public PointF(float x, float y) { this.x = x; this.y = y; }
    public final void set(float x, float y) { this.x = x; this.y = y; }
    public final void set(PointF p) { this.x = p.x; this.y = p.y; }
    public final void offset(float dx, float dy) { this.x += dx; this.y += dy; }
    public final float length() { return (float) Math.hypot(x, y); }
}

package android.graphics;

public class Color {
    public static final int BLACK   = 0xFF000000;
    public static final int WHITE   = 0xFFFFFFFF;
    public static final int RED     = 0xFFFF0000;
    public static final int GREEN   = 0xFF00FF00;
    public static final int BLUE    = 0xFF0000FF;
    public static final int YELLOW  = 0xFFFFFF00;

    public static void RGBToHSV(int red, int green, int blue, float[] hsv) {
        if (hsv.length < 3) throw new RuntimeException("3 components required for hsv");
        float r = red / 255.0f, g = green / 255.0f, b = blue / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float h = 0;
        if (delta > 0) {
            if (max == r) h = 60.0f * (((g - b) / delta) % 6.0f);
            else if (max == g) h = 60.0f * (((b - r) / delta) + 2.0f);
            else h = 60.0f * (((r - g) / delta) + 4.0f);
            if (h < 0) h += 360.0f;
        }
        hsv[0] = h;
        hsv[1] = max == 0 ? 0 : delta / max;
        hsv[2] = max;
    }

    public static int argb(int a, int r, int g, int b) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int rgb(int r, int g, int b) {
        return argb(255, r, g, b);
    }
}

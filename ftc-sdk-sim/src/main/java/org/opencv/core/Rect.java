package org.opencv.core;

public class Rect {
    public int x, y, width, height;
    public Rect() {}
    public Rect(int x, int y, int width, int height) {
        this.x = x; this.y = y; this.width = width; this.height = height;
    }
    public Rect(Point p1, Point p2) {
        this.x = (int) Math.min(p1.x, p2.x);
        this.y = (int) Math.min(p1.y, p2.y);
        this.width = (int) Math.abs(p2.x - p1.x);
        this.height = (int) Math.abs(p2.y - p1.y);
    }
    public double area() { return (double) width * height; }
}

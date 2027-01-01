package org.firstinspires.ftc.robotcore.internal.camera.calibration;

public class CameraCalibration {
    public final double fx, fy, cx, cy;

    public CameraCalibration(double fx, double fy, double cx, double cy) {
        this.fx = fx;
        this.fy = fy;
        this.cx = cx;
        this.cy = cy;
    }

    public CameraCalibration() {
        this(578.272, 578.272, 402.145, 221.506);
    }
}

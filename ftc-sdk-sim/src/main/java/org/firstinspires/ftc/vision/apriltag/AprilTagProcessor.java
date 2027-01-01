package org.firstinspires.ftc.vision.apriltag;

import android.graphics.Canvas;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.internal.camera.calibration.CameraCalibration;
import org.firstinspires.ftc.vision.VisionProcessor;
import org.opencv.core.Mat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AprilTagProcessor implements VisionProcessor {

    private final List<AprilTagDetection> detections = new ArrayList<>();

    private AprilTagProcessor() {}

    public List<AprilTagDetection> getDetections() {
        return Collections.unmodifiableList(new ArrayList<>(detections));
    }

    public List<AprilTagDetection> getFreshDetections() {
        return getDetections();
    }

    /** Hook for simulator virtual vision to inject synthetic AprilTag detections. */
    public void setSimulatedDetections(List<AprilTagDetection> simulated) {
        detections.clear();
        if (simulated != null) detections.addAll(simulated);
    }

    @Override public void init(int width, int height, CameraCalibration calibration) {}
    @Override public Object processFrame(Mat frame, long captureTimeNanos) { return null; }
    @Override public void onDrawFrame(Canvas canvas, int w, int h, float scale, float density, Object ctx) {}

    public static class Builder {
        public Builder setDrawTagID(boolean v) { return this; }
        public Builder setDrawTagOutline(boolean v) { return this; }
        public Builder setDrawAxes(boolean v) { return this; }
        public Builder setDrawCubeProjection(boolean v) { return this; }
        public Builder setOutputUnits(DistanceUnit d, AngleUnit a) { return this; }
        public AprilTagProcessor build() { return new AprilTagProcessor(); }
    }
}

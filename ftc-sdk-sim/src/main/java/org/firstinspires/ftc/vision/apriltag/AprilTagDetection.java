package org.firstinspires.ftc.vision.apriltag;

import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.opencv.core.Point;

public class AprilTagDetection {
    public int id;
    public AprilTagMetadata metadata;
    public AprilTagPoseFtc ftcPose;
    public Point center;

    public AprilTagDetection() {
        this.ftcPose = new AprilTagPoseFtc();
        this.center = new Point(0, 0);
    }

    public AprilTagDetection(int id, AprilTagMetadata metadata, AprilTagPoseFtc ftcPose, Point center) {
        this.id = id;
        this.metadata = metadata;
        this.ftcPose = ftcPose;
        this.center = center;
    }

    public static class AprilTagMetadata {
        public final int id;
        public final String name;
        public final VectorF fieldPosition;

        public AprilTagMetadata(int id, String name, VectorF fieldPosition) {
            this.id = id;
            this.name = name;
            this.fieldPosition = fieldPosition;
        }
    }

    public static class AprilTagPoseFtc {
        public double x, y, z;
        public double yaw, pitch, roll;
        public double range, bearing, elevation;
    }
}

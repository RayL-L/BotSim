package org.darbots.sim.engine;

import org.darbots.sim.runtime.OpModeState;

import java.util.Collections;
import java.util.List;

/**
 * Immutable frame snapshot emitted by {@code :sim-core} and consumed by ANY frontend
 * (JavaFX 3D viewer today, Web/Three.js studio over WebSocket tomorrow, or headless tests).
 */
public final class SceneSnapshot {

    public enum PieceKind {
        POLLEN,
        NECTAR
    }

    public static final class RobotSnapshot {
        public final String name;
        public final Pose3d pose;
        public final double botWidthCm;
        public final double chassisSideCm;
        public final double chassisHeightCm;
        public final double wheelDiamCm;
        public final double wheelWidthCm;
        public final double[] wheelRotationsDeg; // [LB, LF, RF, RB]
        public final double shooterLeftRpm;
        public final double shooterRightRpm;
        public final double intakePower;
        public final double rampPower;

        public RobotSnapshot(String name, Pose3d pose,
                             double botWidthCm, double chassisSideCm, double chassisHeightCm,
                             double wheelDiamCm, double wheelWidthCm, double[] wheelRotationsDeg,
                             double shooterLeftRpm, double shooterRightRpm,
                             double intakePower, double rampPower) {
            this.name = name;
            this.pose = pose;
            this.botWidthCm = botWidthCm;
            this.chassisSideCm = chassisSideCm;
            this.chassisHeightCm = chassisHeightCm;
            this.wheelDiamCm = wheelDiamCm;
            this.wheelWidthCm = wheelWidthCm;
            this.wheelRotationsDeg = wheelRotationsDeg.clone();
            this.shooterLeftRpm = shooterLeftRpm;
            this.shooterRightRpm = shooterRightRpm;
            this.intakePower = intakePower;
            this.rampPower = rampPower;
        }
    }

    public static final class PieceSnapshot {
        public final String id;
        public final PieceKind kind;
        public final double radiusCm;
        public final double lengthCm;
        public final int argbColor;
        public final Pose3d pose;

        public PieceSnapshot(String id, PieceKind kind, double radiusCm, double lengthCm,
                             int argbColor, Pose3d pose) {
            this.id = id;
            this.kind = kind;
            this.radiusCm = radiusCm;
            this.lengthCm = lengthCm;
            this.argbColor = argbColor;
            this.pose = pose;
        }
    }

    public static final class HiveSnapshot {
        public final String id;
        public final boolean red;
        public final Pose3d pose;

        public HiveSnapshot(String id, boolean red, Pose3d pose) {
            this.id = id;
            this.red = red;
            this.pose = pose;
        }
    }

    public final double simTimeSec;
    public final OpModeState opModeState;
    public final String activeOpModeName;
    public final RobotSnapshot robot;
    public final List<PieceSnapshot> pieces;
    public final List<HiveSnapshot> hives;
    public final String telemetryText;

    public SceneSnapshot(double simTimeSec, OpModeState opModeState, String activeOpModeName,
                         RobotSnapshot robot, List<PieceSnapshot> pieces, List<HiveSnapshot> hives,
                         String telemetryText) {
        this.simTimeSec = simTimeSec;
        this.opModeState = opModeState;
        this.activeOpModeName = activeOpModeName;
        this.robot = robot;
        this.pieces = Collections.unmodifiableList(pieces);
        this.hives = Collections.unmodifiableList(hives);
        this.telemetryText = telemetryText != null ? telemetryText : "";
    }
}

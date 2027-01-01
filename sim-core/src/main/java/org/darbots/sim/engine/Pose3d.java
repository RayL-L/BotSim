package org.darbots.sim.engine;

import org.ode4j.math.DMatrix3C;
import org.ode4j.math.DQuaternionC;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.DBody;

/**
 * Immutable 3D rigid-body pose in simulator world units (cm, +Z up) with unit quaternion (w, x, y, z).
 */
public final class Pose3d {
    public static final Pose3d IDENTITY = new Pose3d(0, 0, 0, 1, 0, 0, 0);

    public final double x;
    public final double y;
    public final double z;
    public final double qw;
    public final double qx;
    public final double qy;
    public final double qz;

    public Pose3d(double x, double y, double z, double qw, double qx, double qy, double qz) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.qw = qw;
        this.qx = qx;
        this.qy = qy;
        this.qz = qz;
    }

    public static Pose3d fromOdeBody(DBody body) {
        DVector3C pos = body.getPosition();
        DQuaternionC q = body.getQuaternion();
        return new Pose3d(pos.get0(), pos.get1(), pos.get2(), q.get0(), q.get1(), q.get2(), q.get3());
    }

    /** Yaw angle (heading around +Z) extracted from quaternion, in radians. */
    public double yawRadians() {
        double sinyCosp = 2.0 * (qw * qz + qx * qy);
        double cosyCosp = 1.0 - 2.0 * (qy * qy + qz * qz);
        return Math.atan2(sinyCosp, cosyCosp);
    }

    /** Pitch angle (around Y), in radians. */
    public double pitchRadians() {
        double sinp = 2.0 * (qw * qy - qz * qx);
        if (Math.abs(sinp) >= 1.0) {
            return Math.copySign(Math.PI / 2.0, sinp);
        }
        return Math.asin(sinp);
    }

    /** Roll angle (around X), in radians. */
    public double rollRadians() {
        double sinrCosp = 2.0 * (qw * qx + qy * qz);
        double cosrCosp = 1.0 - 2.0 * (qx * qx + qy * qy);
        return Math.atan2(sinrCosp, cosrCosp);
    }

    public static double yawFromRotation(DMatrix3C rot) {
        return Math.atan2(rot.get10(), rot.get00());
    }
}

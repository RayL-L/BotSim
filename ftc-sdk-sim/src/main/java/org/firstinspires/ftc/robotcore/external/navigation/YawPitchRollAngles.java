package org.firstinspires.ftc.robotcore.external.navigation;

/**
 * Standard FTC SDK 8.1+ IMU yaw/pitch/roll snapshot.
 */
public class YawPitchRollAngles {
    private final AngleUnit unit;
    private final double yaw;
    private final double pitch;
    private final double roll;
    public final long acquisitionTime;

    public YawPitchRollAngles(AngleUnit unit, double yaw, double pitch, double roll, long acquisitionTime) {
        this.unit = unit;
        this.yaw = yaw;
        this.pitch = pitch;
        this.roll = roll;
        this.acquisitionTime = acquisitionTime;
    }

    public double getYaw(AngleUnit targetUnit) {
        return targetUnit.fromUnit(unit, yaw);
    }

    public double getPitch(AngleUnit targetUnit) {
        return targetUnit.fromUnit(unit, pitch);
    }

    public double getRoll(AngleUnit targetUnit) {
        return targetUnit.fromUnit(unit, roll);
    }
}

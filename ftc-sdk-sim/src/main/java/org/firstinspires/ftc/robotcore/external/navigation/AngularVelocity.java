package org.firstinspires.ftc.robotcore.external.navigation;

/**
 * Standard FTC SDK 8.1+ IMU angular velocity reading (supports both AngleUnit and UnnormalizedAngleUnit).
 */
public class AngularVelocity {
    public final AngleUnit unit;
    public final float xRotationRate;
    public final float yRotationRate;
    public final float zRotationRate;
    public final long acquisitionTime;

    public AngularVelocity(AngleUnit unit, float xRotationRate, float yRotationRate, float zRotationRate, long acquisitionTime) {
        this.unit = unit;
        this.xRotationRate = xRotationRate;
        this.yRotationRate = yRotationRate;
        this.zRotationRate = zRotationRate;
        this.acquisitionTime = acquisitionTime;
    }

    public AngularVelocity(UnnormalizedAngleUnit unit, float xRotationRate, float yRotationRate, float zRotationRate, long acquisitionTime) {
        this(unit == UnnormalizedAngleUnit.DEGREES ? AngleUnit.DEGREES : AngleUnit.RADIANS,
                xRotationRate, yRotationRate, zRotationRate, acquisitionTime);
    }

    public AngularVelocity toAngleUnit(AngleUnit targetUnit) {
        if (targetUnit == this.unit) return this;
        return new AngularVelocity(
                targetUnit,
                (float) targetUnit.fromUnit(unit, xRotationRate),
                (float) targetUnit.fromUnit(unit, yRotationRate),
                (float) targetUnit.fromUnit(unit, zRotationRate),
                acquisitionTime
        );
    }
}

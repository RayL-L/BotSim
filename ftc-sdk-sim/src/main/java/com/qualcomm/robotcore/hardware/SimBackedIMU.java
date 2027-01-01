package com.qualcomm.robotcore.hardware;

import com.qualcomm.hardware.bosch.BNO055IMU;
import org.darbots.sim.hal.SimIMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

/**
 * Implements BOTH the modern FTC SDK 8.1+ {@link IMU} interface and legacy {@link BNO055IMU},
 * backed directly by {@link SimIMU} (exact ODE4J orientation + angular velocity).
 */
public class SimBackedIMU implements IMU, BNO055IMU {

    private final SimIMU sim;
    private BNO055IMU.Parameters bnoParams = new BNO055IMU.Parameters();

    public SimBackedIMU(SimIMU sim) {
        this.sim = sim;
    }

    @Override
    public boolean initialize(IMU.Parameters parameters) {
        sim.initialize();
        return true;
    }

    @Override
    public boolean initialize(BNO055IMU.Parameters parameters) {
        this.bnoParams = parameters != null ? parameters : new BNO055IMU.Parameters();
        sim.initialize();
        return true;
    }

    @Override
    public BNO055IMU.Parameters getParameters() {
        return bnoParams;
    }

    @Override
    public void close() {
        sim.reset();
    }

    @Override
    public void resetYaw() {
        sim.resetYaw();
    }

    @Override
    public YawPitchRollAngles getRobotYawPitchRollAngles() {
        return new YawPitchRollAngles(
                org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.RADIANS,
                sim.getYawRadians(),
                sim.getPitchRadians(),
                sim.getRollRadians(),
                System.nanoTime()
        );
    }

    @Override
    public Orientation getRobotOrientation(AxesReference reference, AxesOrder order,
                                           org.firstinspires.ftc.robotcore.external.navigation.AngleUnit angleUnit) {
        return getAngularOrientation(reference, order, angleUnit);
    }

    @Override
    public AngularVelocity getRobotAngularVelocity(
            org.firstinspires.ftc.robotcore.external.navigation.AngleUnit angleUnit) {
        AngularVelocity rad = new AngularVelocity(
                org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.RADIANS,
                (float) sim.getWxRadPerSec(),
                (float) sim.getWyRadPerSec(),
                (float) sim.getWzRadPerSec(),
                System.nanoTime()
        );
        return rad.toAngleUnit(angleUnit);
    }

    @Override
    public Orientation getAngularOrientation() {
        org.firstinspires.ftc.robotcore.external.navigation.AngleUnit unit =
                bnoParams.angleUnit == BNO055IMU.AngleUnit.DEGREES
                        ? org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.DEGREES
                        : org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.RADIANS;
        return getAngularOrientation(AxesReference.INTRINSIC, AxesOrder.ZYX, unit);
    }

    @Override
    public Orientation getAngularOrientation(AxesReference reference, AxesOrder order,
                                             org.firstinspires.ftc.robotcore.external.navigation.AngleUnit angleUnit) {
        double heading = sim.getYawRadians();
        double pitch = sim.getPitchRadians();
        double roll = sim.getRollRadians();
        if (angleUnit == org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.DEGREES) {
            heading = Math.toDegrees(heading);
            pitch = Math.toDegrees(pitch);
            roll = Math.toDegrees(roll);
        }
        float first = 0, second = 0, third = 0;
        switch (order) {
            case ZYX:
                first = (float) heading; second = (float) pitch; third = (float) roll; break;
            case ZXY: case ZXZ: case ZYZ:
                first = (float) heading; second = (float) roll; third = (float) pitch; break;
            case XYZ:
                first = (float) roll; second = (float) pitch; third = (float) heading; break;
            case YXZ:
                first = (float) pitch; second = (float) roll; third = (float) heading; break;
            default:
                first = (float) heading; break;
        }
        return new Orientation(reference, order, angleUnit, first, second, third, System.nanoTime());
    }
}

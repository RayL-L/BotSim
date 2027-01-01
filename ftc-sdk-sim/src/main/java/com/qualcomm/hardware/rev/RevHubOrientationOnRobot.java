package com.qualcomm.hardware.rev;

import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;

/**
 * Standard FTC SDK RevHubOrientationOnRobot descriptor.
 */
public class RevHubOrientationOnRobot implements IMU.ImuOrientationOnRobot {

    public enum LogoFacingDirection {
        UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT
    }

    public enum UsbFacingDirection {
        UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT
    }

    private final LogoFacingDirection logoDirection;
    private final UsbFacingDirection usbDirection;
    private final Orientation orientation;

    public RevHubOrientationOnRobot(LogoFacingDirection logoDirection, UsbFacingDirection usbDirection) {
        this.logoDirection = logoDirection;
        this.usbDirection = usbDirection;
        this.orientation = new Orientation();
    }

    public RevHubOrientationOnRobot(Orientation orientation) {
        this.logoDirection = LogoFacingDirection.UP;
        this.usbDirection = UsbFacingDirection.FORWARD;
        this.orientation = orientation;
    }

    public static Orientation xyzOrientation(double x, double y, double z) {
        return new Orientation(AxesReference.INTRINSIC, AxesOrder.XYZ, AngleUnit.DEGREES,
                (float) x, (float) y, (float) z, System.nanoTime());
    }

    public static Orientation zyxOrientation(double z, double y, double x) {
        return new Orientation(AxesReference.INTRINSIC, AxesOrder.ZYX, AngleUnit.DEGREES,
                (float) z, (float) y, (float) x, System.nanoTime());
    }

    public LogoFacingDirection getLogoDirection() { return logoDirection; }
    public UsbFacingDirection getUsbDirection() { return usbDirection; }
    public Orientation getOrientation() { return orientation; }
}

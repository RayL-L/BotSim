package org.darbots.sim.robot;

/**
 * Data-driven robot specification (serializable via Gson for future robot.json & GUI Robot Builder).
 * Configured by default to match 26-27-Darlington-5100-Robotics (RobotHardware & TwoDeadWheelLocalizer).
 */
public class RobotSpec {

    public String name = "Darbots 5100 (26-27 Box)";

    // Chassis geometry (cm) — standard 18 in FTC footprint
    public double botWidthCm = 45.72;
    public double chassisSideRatio = 0.90;
    public double chassisHeightRatio = 0.15;
    public double wheelDiamRatio = 0.22;
    public double wheelWidthRatio = 0.12;

    // Mass & traction (g, g*cm^2)
    public double totalMassGrams = 15000.0;
    public double zInertiaGramCm2 = 5_000_000.0;
    public double fieldFrictionCoeff = 2.0;
    public double driveSpeedMult = 2.0;
    public double nominalBatteryVoltage = 12.6;

    // Hardware device names matching 26-27-Darlington-5100-Robotics RobotHardware.java
    public String lfMotor = "LF";
    public String rfMotor = "RF";
    public String lbMotor = "LB";
    public String rbMotor = "RB";
    // Matches physical LF mounting (RobotHardware sets LF_DIRECTION = REVERSE)
    public boolean lfPhysicallyReversed = true;

    public String shooterMotor = "Shooter";
    public double shooterTicksPerWheelRev = 56.0; // 28 motor ticks/rev * (28/14) gear ratio
    public double shooterFlywheelInertia = 0.92;  // realistic spin-up / coast-down response

    public String intakeMotor = "Intake";
    public String stickServo = "Stick";
    public String shootLightServo = "shootLight";

    public String imuName = "imu";
    public String voltageSensorName = "Control Hub";

    // Dead-wheel odometry pods matching 26-27 TwoDeadWheelLocalizer.java
    public boolean deadWheelPodsEnabled = true;
    public String parallelPodMotorSlot = "RB";
    public String perpPodMotorSlot = "RF";
    public boolean parallelPodReversed = true;   // PARALLEL_DIRECTION = REVERSE
    public boolean perpPodReversed = false;      // PERPENDICULAR_DIRECTION = FORWARD
    public double odomInPerTick = 0.00182302;
    public double odomParYTicks = 1983.2718050328263;
    public double odomPerpXTicks = 1391.2067722274137;

    public static RobotSpec defaultDarbotsBox() {
        return new RobotSpec();
    }
}

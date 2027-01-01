package org.darbots.sim.robot;

import org.darbots.sim.engine.CollisionBits;
import org.darbots.sim.engine.Pose3d;
import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimBody;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.hal.SimHardwareBus;
import org.darbots.sim.hal.SimIMU;
import org.darbots.sim.hal.SimMotor;
import org.darbots.sim.hal.SimMotorType;
import org.darbots.sim.hal.SimServo;
import org.darbots.sim.hal.SimVoltageSensor;
import org.ode4j.math.DMatrix3;
import org.ode4j.math.DMatrix3C;
import org.ode4j.math.DVector3;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.*;

import static org.ode4j.ode.OdeConstants.*;

/**
 * Box-chassis 4-wheel mecanum robot configured by {@link RobotSpec}.
 *
 * Wired to match 26-27-Darlington-5100-Robotics hardware (LF/LB/RF/RB, Shooter, Intake,
 * Stick gate servo, shootLight LED servo, IMU, VoltageSensor, and RB/RF dead-wheel pods).
 */
public class BoxMecanumRobot implements SimRobot {

    private static final double CM_PER_INCH = 2.54;

    private final RobotSpec spec;

    private SimWorld simWorld;
    private DSpace botSpace;
    private SimBody chassisBody;

    // Order: [0]=LB, [1]=LF, [2]=RF, [3]=RB
    private SimMotor[] driveMotors;
    private SimMotor shooterMotor;
    private SimMotor intakeMotor;
    private SimServo stickServo;
    private SimServo shootLightServo;
    private SimIMU imu;
    private SimVoltageSensor voltageSensor;

    private DeadWheelPod parallelPod;
    private DeadWheelPod perpPod;

    private double chassisSide;
    private double chassisHeight;
    private double wheelDiam;
    private double wheelWidth;
    private double zBase;

    private double wheelCircumference;
    private double interWheelWidth;
    private double interWheelLength;
    private double wlAverage;
    private double rForceArm;
    private double maxWheelXForce;

    // Wheel-displacement to body-displacement kinematics (local frame: +Y forward, +X right, +Z CCW)
    private double[][] tWR;
    private final double[] wheelRotationsDeg = new double[]{0, 0, 0, 0};

    public BoxMecanumRobot(RobotSpec spec) {
        this.spec = spec != null ? spec : RobotSpec.defaultDarbotsBox();
    }

    public BoxMecanumRobot() {
        this(RobotSpec.defaultDarbotsBox());
    }

    @Override
    public String getName() {
        return spec.name;
    }

    @Override
    public void init(SimWorld world, SimHardwareBus bus) {
        this.simWorld = world;
        this.botSpace = OdeHelper.createSimpleSpace(world.getSpace());
        this.botSpace.setData("Bot Space");

        SimMotor lb = bus.registerMotor(spec.lbMotor, SimMotorType.NEVEREST_40);
        SimMotor lf = bus.registerMotor(spec.lfMotor,
                spec.lfPhysicallyReversed ? SimMotorType.NEVEREST_40_REVERSED : SimMotorType.NEVEREST_40);
        SimMotor rf = bus.registerMotor(spec.rfMotor, SimMotorType.NEVEREST_40);
        SimMotor rb = bus.registerMotor(spec.rbMotor, SimMotorType.NEVEREST_40);
        this.driveMotors = new SimMotor[]{lb, lf, rf, rb};

        this.shooterMotor = bus.registerMotor(spec.shooterMotor, SimMotorType.GOBILDA_6000);
        this.shooterMotor.setInertia(spec.shooterFlywheelInertia);
        this.intakeMotor = bus.registerMotor(spec.intakeMotor, SimMotorType.NEVEREST_20);

        this.stickServo = bus.registerServo(spec.stickServo);
        this.shootLightServo = bus.registerServo(spec.shootLightServo);

        this.imu = bus.registerIMU(spec.imuName);
        this.voltageSensor = bus.registerVoltageSensor(spec.voltageSensorName, spec.nominalBatteryVoltage);
        bus.registerCamera("webcam1");
        bus.registerCamera("Webcam 1");

        if (spec.deadWheelPodsEnabled) {
            this.parallelPod = new DeadWheelPod(spec.odomInPerTick, spec.odomParYTicks, true, spec.parallelPodReversed);
            this.perpPod = new DeadWheelPod(spec.odomInPerTick, spec.odomPerpXTicks, false, spec.perpPodReversed);
            SimMotor parSlot = bus.getMotor(spec.parallelPodMotorSlot);
            SimMotor perpSlot = bus.getMotor(spec.perpPodMotorSlot);
            if (parSlot != null) parSlot.setEncoderSource(parallelPod);
            if (perpSlot != null) perpSlot.setEncoderSource(perpPod);
        }

        // Dimensions & kinematics
        double botWidth = spec.botWidthCm;
        this.chassisSide = botWidth * spec.chassisSideRatio;
        this.chassisHeight = botWidth * spec.chassisHeightRatio;
        this.wheelDiam = botWidth * spec.wheelDiamRatio;
        this.wheelWidth = botWidth * spec.wheelWidthRatio;
        this.zBase = chassisHeight / 2.0 + 0.5;

        this.wheelCircumference = Math.PI * botWidth / 4.5 * spec.driveSpeedMult;
        this.interWheelWidth = botWidth * 8.0 / 9.0;
        this.interWheelLength = botWidth * 7.0 / 9.0;
        this.wlAverage = (interWheelLength + interWheelWidth) / 2.0;
        this.rForceArm = 0.5 * Math.hypot(interWheelLength, interWheelWidth) * Math.sqrt(2.0);
        this.maxWheelXForce = spec.totalMassGrams * Math.abs(SimWorld.GRAVITY_CM_S2)
                * spec.fieldFrictionCoeff / (4.0 * Math.sqrt(2.0));

        this.tWR = new double[][]{
                {-0.25, 0.25, -0.25, 0.25},
                {0.25, 0.25, 0.25, 0.25},
                {-0.25 / wlAverage, -0.25 / wlAverage, 0.25 / wlAverage, 0.25 / wlAverage}
        };

        // Build ODE chassis body
        this.chassisBody = new SimBody("robot_chassis", world.getWorld(), botSpace);
        DMass mass = OdeHelper.createMass();
        mass.setMass(spec.totalMassGrams);
        mass.setI(new DMatrix3(
                spec.zInertiaGramCm2, 0, 0,
                0, spec.zInertiaGramCm2, 0,
                0, 0, spec.zInertiaGramCm2
        ));
        chassisBody.setMass(mass);
        chassisBody.setAutoDisableFlag(false);
        chassisBody.addBox(chassisSide, chassisSide, chassisHeight, 0, 0, 0);
        chassisBody.setCategoryBits(CollisionBits.BOT);
        chassisBody.setCollideBits(0xFFFFFFFFFFFFFFFFL);

        setPosition(0, 0, 0);
    }

    @Override
    public DSpace getBotSpace() {
        return botSpace;
    }

    @Override
    public synchronized void updateSensors() {
        Pose3d pose = chassisBody.getPose();
        DVector3C angVel = chassisBody.getAngularVel();
        imu.updateFromPhysics(
                pose.yawRadians(), pose.pitchRadians(), pose.rollRadians(),
                angVel.get0(), angVel.get1(), angVel.get2()
        );
    }

    @Override
    public synchronized void updateActuators(double dtSeconds) {
        if (dtSeconds <= 0) return;

        double[] wVel = new double[4];
        double totalPowerLoad = 0.0;

        for (int i = 0; i < 4; i++) {
            double deltaTicks = driveMotors[i].step(dtSeconds);
            SimMotorType mt = driveMotors[i].getMotorType();
            double wheelDistCm = deltaTicks * wheelCircumference / mt.ticksPerRotation;
            wVel[i] = wheelDistCm / dtSeconds;
            totalPowerLoad += Math.abs(driveMotors[i].getPower());

            double deg = 360.0 * deltaTicks / mt.ticksPerRotation;
            if (i < 2) {
                deg = -deg; // cosmetic: left wheels visually spin opposite
            }
            wheelRotationsDeg[i] = (wheelRotationsDeg[i] + Math.max(-17.0, Math.min(17.0, deg))) % 360.0;
        }

        // Desired body-local velocity (cm/s and rad/s)
        double vxTargetR = 0.0, vyTargetR = 0.0, omegaTarget = 0.0;
        for (int j = 0; j < 4; j++) {
            vxTargetR += tWR[0][j] * wVel[j];
            vyTargetR += tWR[1][j] * wVel[j];
            omegaTarget += tWR[2][j] * wVel[j];
        }

        DMatrix3C rot = chassisBody.getRotation();
        double heading = Pose3d.yawFromRotation(rot);
        double sinHd = Math.sin(heading);
        double cosHd = Math.cos(heading);

        DVector3C worldVel = chassisBody.getLinearVel();
        double vxCurrR = worldVel.get0() * cosHd + worldVel.get1() * sinHd;
        double vyCurrR = -worldVel.get0() * sinHd + worldVel.get1() * cosHd;
        double omegaCurr = chassisBody.getAngularVel().get2();

        // Exact single-step velocity-tracking force/torque (clamped by wheel friction envelope)
        double fXR = spec.totalMassGrams * (vxTargetR - vxCurrR) / dtSeconds;
        double fYR = spec.totalMassGrams * (vyTargetR - vyCurrR) / dtSeconds;
        double torque = spec.zInertiaGramCm2 * (omegaTarget - omegaCurr) / dtSeconds;

        // Closed-form orthogonal inverse of M_ForceWheelToRobot
        double tScaled = torque / rForceArm;
        double[] wheelForce = new double[]{
                0.25 * (fXR - fYR + tScaled),
                0.25 * (fXR + fYR - tScaled),
                0.25 * (fXR - fYR - tScaled),
                0.25 * (fXR + fYR + tScaled)
        };

        for (int i = 0; i < 4; i++) {
            if (Math.abs(wheelForce[i]) > maxWheelXForce) {
                wheelForce[i] = Math.copySign(maxWheelXForce, wheelForce[i]);
            }
        }

        double clampedFxR = wheelForce[0] + wheelForce[1] + wheelForce[2] + wheelForce[3];
        double clampedFyR = -wheelForce[0] + wheelForce[1] - wheelForce[2] + wheelForce[3];
        double clampedTorque = rForceArm * (wheelForce[0] - wheelForce[1] - wheelForce[2] + wheelForce[3]);

        double forceWorldX = clampedFxR * cosHd - clampedFyR * sinHd;
        double forceWorldY = clampedFxR * sinHd + clampedFyR * cosHd;

        chassisBody.addForce(new DVector3(forceWorldX, forceWorldY, 0));
        chassisBody.addTorque(new DVector3(0, 0, clampedTorque));

        // Step mechanism motors (live RPM & encoder feedback)
        shooterMotor.step(dtSeconds);
        intakeMotor.step(dtSeconds);

        totalPowerLoad += Math.abs(shooterMotor.getPower()) + Math.abs(intakeMotor.getPower());
        voltageSensor.updateLoad(totalPowerLoad);
    }

    @Override
    public synchronized void postStepFeedback(double dtSeconds) {
        if (dtSeconds <= 0) return;

        DMatrix3C rot = chassisBody.getRotation();
        double heading = Pose3d.yawFromRotation(rot);
        double sinHd = Math.sin(heading);
        double cosHd = Math.cos(heading);

        DVector3C worldVel = chassisBody.getLinearVel();
        double vxRightCmS = worldVel.get0() * cosHd + worldVel.get1() * sinHd;
        double vyForwardCmS = -worldVel.get0() * sinHd + worldVel.get1() * cosHd;
        double omegaCcwRadS = chassisBody.getAngularVel().get2();

        double[] actualWheelCmS = new double[]{
                vyForwardCmS - vxRightCmS - wlAverage * omegaCcwRadS, // LB
                vyForwardCmS + vxRightCmS - wlAverage * omegaCcwRadS, // LF
                vyForwardCmS - vxRightCmS + wlAverage * omegaCcwRadS, // RF
                vyForwardCmS + vxRightCmS + wlAverage * omegaCcwRadS  // RB
        };

        for (int i = 0; i < 4; i++) {
            double ticksPerCm = driveMotors[i].getMotorType().ticksPerRotation / wheelCircumference;
            double velTicksPerSec = actualWheelCmS[i] * ticksPerCm;
            driveMotors[i].applyPhysicsFeedback(velTicksPerSec * dtSeconds, velTicksPerSec);
        }

        if (parallelPod != null || perpPod != null) {
            double vxForwardInS = vyForwardCmS / CM_PER_INCH;
            double vyLeftInS = -vxRightCmS / CM_PER_INCH;
            if (parallelPod != null) {
                parallelPod.updateFromBodyVelocity(vxForwardInS, vyLeftInS, omegaCcwRadS, dtSeconds);
            }
            if (perpPod != null) {
                perpPod.updateFromBodyVelocity(vxForwardInS, vyLeftInS, omegaCcwRadS, dtSeconds);
            }
        }
    }

    @Override
    public synchronized void setPosition(double xCm, double yCm, double headingRad) {
        double limit = SimWorld.HALF_FIELD_WIDTH_CM - spec.botWidthCm / 2.0;
        double clampedX = Math.max(-limit, Math.min(limit, xCm));
        double clampedY = Math.max(-limit, Math.min(limit, yCm));
        chassisBody.setPosition(clampedX, clampedY, zBase);
        chassisBody.setRotationZ(headingRad);
        chassisBody.setLinearVel(0, 0, 0);
        chassisBody.setAngularVel(0, 0, 0);
        chassisBody.enable();
        updateSensors();
    }

    @Override
    public synchronized double[] getPosition2D() {
        Pose3d pose = chassisBody.getPose();
        return new double[]{pose.x, pose.y, pose.yawRadians()};
    }

    @Override
    public synchronized void powerDownAndReset() {
        for (SimMotor m : driveMotors) m.stopAndReset();
        shooterMotor.stopAndReset();
        shooterMotor.setInertia(spec.shooterFlywheelInertia);
        intakeMotor.stopAndReset();
        stickServo.reset();
        shootLightServo.reset();
        imu.reset();
        voltageSensor.reset();
        if (parallelPod != null) parallelPod.reset();
        if (perpPod != null) perpPod.reset();
        chassisBody.setLinearVel(0, 0, 0);
        chassisBody.setAngularVel(0, 0, 0);
    }

    @Override
    public synchronized void handleContacts(int numContacts, DGeom o1, DGeom o2,
                                            DContactBuffer contacts, DJointGroup contactGroup) {
        for (int i = 0; i < numContacts; i++) {
            DContact contact = contacts.get(i);
            contact.surface.mode = dContactSoftERP | dContactSoftCFM | dContactApprox1 | dContactBounce;
            contact.surface.mu = 0.5;
            contact.surface.soft_cfm = 1e-8;
            contact.surface.soft_erp = 0.2;
            contact.surface.bounce = 0.3;
            contact.surface.bounce_vel = 10.0;
            DJoint c = OdeHelper.createContactJoint(simWorld.getWorld(), contactGroup, contact);
            c.attach(contact.geom.g1.getBody(), contact.geom.g2.getBody());
        }
    }

    @Override
    public synchronized SceneSnapshot.RobotSnapshot getSnapshot() {
        double wheelRpm = (shooterMotor.getVelocity() * 60.0) / spec.shooterTicksPerWheelRev;
        return new SceneSnapshot.RobotSnapshot(
                spec.name,
                chassisBody.getPose(),
                spec.botWidthCm,
                chassisSide,
                chassisHeight,
                wheelDiam,
                wheelWidth,
                wheelRotationsDeg,
                wheelRpm,
                wheelRpm,
                intakeMotor.getPower(),
                stickServo.getPosition()
        );
    }

    @Override
    public synchronized void destroy() {
        if (chassisBody != null) {
            chassisBody.destroy();
        }
        if (botSpace != null) {
            botSpace.destroy();
        }
    }
}

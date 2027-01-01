package com.qualcomm.robotcore.hardware;

import com.qualcomm.robotcore.hardware.configuration.typecontainers.MotorConfigurationType;
import org.darbots.sim.hal.SimMotor;
import org.darbots.sim.hal.SimMotorType;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

/**
 * {@link DcMotorEx} implementation directly backed by {@link SimMotor} in {@code :sim-core}.
 */
public class SimBackedDcMotorEx implements DcMotorEx {

    private final SimMotor sim;
    private final MotorConfigurationType configType;
    private volatile boolean enabled = true;
    private volatile int targetPositionTolerance = 5;
    private volatile double currentAlertAmps = 5.0;
    private PIDFCoefficients velocityPidf = new PIDFCoefficients(10, 3, 0, 0);
    private PIDFCoefficients positionPidf = new PIDFCoefficients(5, 0, 0, 0);

    public SimBackedDcMotorEx(SimMotor sim) {
        this.sim = sim;
        SimMotorType mt = sim.getMotorType();
        this.configType = new MotorConfigurationType(
                mt.ticksPerRotation, mt.maxTicksPerSecond, mt.reversed, mt.gearing, mt.achievableMaxRpmFraction);
    }

    public SimMotor getSimMotor() {
        return sim;
    }

    @Override public void setMotorEnable() { enabled = true; }
    @Override public void setMotorDisable() { enabled = false; sim.setPower(0); }
    @Override public boolean isMotorEnabled() { return enabled; }

    @Override
    public void setDirection(Direction direction) {
        sim.setDirection(direction == Direction.REVERSE ? SimMotor.Direction.REVERSE : SimMotor.Direction.FORWARD);
    }

    @Override
    public Direction getDirection() {
        return sim.getDirection() == SimMotor.Direction.REVERSE ? Direction.REVERSE : Direction.FORWARD;
    }

    @Override
    public void setPower(double power) {
        sim.setPower(enabled ? power : 0.0);
    }

    @Override
    public double getPower() {
        return sim.getPower();
    }

    @Override
    public void setMode(RunMode mode) {
        sim.setMode(SimMotor.RunMode.valueOf(mode.name()));
    }

    @Override
    public RunMode getMode() {
        return RunMode.valueOf(sim.getMode().name());
    }

    @Override public int getCurrentPosition() { return sim.getCurrentPosition(); }
    @Override public void setTargetPosition(int pos) { sim.setTargetPosition(pos); }
    @Override public int getTargetPosition() { return sim.getTargetPosition(); }
    @Override public boolean isBusy() { return sim.isBusy(); }

    @Override
    public void setZeroPowerBehavior(ZeroPowerBehavior behavior) {
        SimMotor.ZeroPowerBehavior b = behavior == ZeroPowerBehavior.FLOAT
                ? SimMotor.ZeroPowerBehavior.FLOAT
                : SimMotor.ZeroPowerBehavior.BRAKE;
        sim.setZeroPowerBehavior(b);
    }

    @Override
    public ZeroPowerBehavior getZeroPowerBehavior() {
        return sim.getZeroPowerBehavior() == SimMotor.ZeroPowerBehavior.FLOAT
                ? ZeroPowerBehavior.FLOAT : ZeroPowerBehavior.BRAKE;
    }

    @Override public MotorConfigurationType getMotorType() { return configType; }

    @Override
    public void setVelocity(double angularRate) {
        sim.setVelocity(enabled ? angularRate : 0.0);
    }

    @Override
    public void setVelocity(double angularRate, AngleUnit unit) {
        double unitsPerRev = unit == AngleUnit.DEGREES ? 360.0 : 2.0 * Math.PI;
        double ticksPerSec = angularRate * sim.getMotorType().ticksPerRotation / unitsPerRev;
        setVelocity(ticksPerSec);
    }

    @Override
    public double getVelocity() {
        return sim.getVelocity();
    }

    @Override
    public double getVelocity(AngleUnit unit) {
        double unitsPerRev = unit == AngleUnit.DEGREES ? 360.0 : 2.0 * Math.PI;
        return sim.getVelocity() * unitsPerRev / sim.getMotorType().ticksPerRotation;
    }

    @Override
    public void setPIDCoefficients(RunMode mode, PIDCoefficients pid) {
        setPIDFCoefficients(mode, new PIDFCoefficients(pid.p, pid.i, pid.d, 0));
    }

    @Override
    public void setPIDFCoefficients(RunMode mode, PIDFCoefficients pidf) {
        if (mode == RunMode.RUN_TO_POSITION) positionPidf = pidf;
        else velocityPidf = pidf;
    }

    @Override
    public void setVelocityPIDFCoefficients(double p, double i, double d, double f) {
        velocityPidf = new PIDFCoefficients(p, i, d, f);
    }

    @Override
    public void setPositionPIDFCoefficients(double p) {
        positionPidf = new PIDFCoefficients(p, 0, 0, 0);
    }

    @Override
    public PIDCoefficients getPIDCoefficients(RunMode mode) {
        PIDFCoefficients c = getPIDFCoefficients(mode);
        return new PIDCoefficients(c.p, c.i, c.d);
    }

    @Override
    public PIDFCoefficients getPIDFCoefficients(RunMode mode) {
        return mode == RunMode.RUN_TO_POSITION ? positionPidf : velocityPidf;
    }

    @Override public void setTargetPositionTolerance(int tolerance) { this.targetPositionTolerance = tolerance; }
    @Override public int getTargetPositionTolerance() { return targetPositionTolerance; }

    @Override
    public double getCurrent(CurrentUnit unit) {
        double amps = Math.abs(sim.getPower()) * 3.5;
        return unit == CurrentUnit.MILLIAMPS ? amps * 1000.0 : amps;
    }

    @Override
    public double getCurrentAlert(CurrentUnit unit) {
        return unit == CurrentUnit.MILLIAMPS ? currentAlertAmps * 1000.0 : currentAlertAmps;
    }

    @Override
    public void setCurrentAlert(double current, CurrentUnit unit) {
        this.currentAlertAmps = unit == CurrentUnit.MILLIAMPS ? current / 1000.0 : current;
    }

    @Override
    public boolean isOverCurrent() {
        return getCurrent(CurrentUnit.AMPS) > currentAlertAmps;
    }
}

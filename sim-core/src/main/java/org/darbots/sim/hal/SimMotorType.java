package org.darbots.sim.hal;

/**
 * Motor specification used by {@link SimMotor}.
 */
public final class SimMotorType {
    public static final SimMotorType NEVEREST_40 = new SimMotorType("Neverest40", 1120.0, 2500.0, false, 40.0, 0.85);
    public static final SimMotorType NEVEREST_40_REVERSED = new SimMotorType("Neverest40-Rev", 1120.0, 2500.0, true, 40.0, 0.85);
    public static final SimMotorType NEVEREST_20 = new SimMotorType("Neverest20", 560.0, 2500.0, false, 20.0, 0.85);
    public static final SimMotorType NEVEREST_ORBITAL_20 = new SimMotorType("NeverestOrbital20", 560.0, 2500.0, true, 20.0, 0.85);
    public static final SimMotorType NEVEREST_60 = new SimMotorType("Neverest60", 1680.0, 2500.0, false, 60.0, 0.85);
    /** goBILDA 5203-2402-0001 (6000 RPM bare shaft, 28 ticks/rev -> 2800 ticks/sec max). */
    public static final SimMotorType GOBILDA_6000 = new SimMotorType("goBILDA-6000", 28.0, 2800.0, false, 1.0, 0.90);

    public final String name;
    public final double ticksPerRotation;
    public final double maxTicksPerSecond;
    public final boolean reversed;
    public final double gearing;
    public final double achievableMaxRpmFraction;

    public SimMotorType(String name, double ticksPerRotation, double maxTicksPerSecond,
                        boolean reversed, double gearing, double achievableMaxRpmFraction) {
        this.name = name;
        this.ticksPerRotation = ticksPerRotation;
        this.maxTicksPerSecond = maxTicksPerSecond;
        this.reversed = reversed;
        this.gearing = gearing;
        this.achievableMaxRpmFraction = achievableMaxRpmFraction;
    }
}

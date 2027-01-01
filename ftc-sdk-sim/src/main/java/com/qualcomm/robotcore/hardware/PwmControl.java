package com.qualcomm.robotcore.hardware;

/**
 * Standard FTC SDK PwmControl interface (used by ServoImplEx / LED indicators / custom PWM servos).
 */
public interface PwmControl {

    class PwmRange {
        public static final double usPulseLowerDefault = 600.0;
        public static final double usPulseUpperDefault = 2400.0;
        public static final double usFrameDefault = 20000.0;
        public static final PwmRange defaultRange = new PwmRange(usPulseLowerDefault, usPulseUpperDefault);

        public final double usPulseLower;
        public final double usPulseUpper;
        public final double usFrame;

        public PwmRange(double usPulseLower, double usPulseUpper) {
            this(usPulseLower, usPulseUpper, usFrameDefault);
        }

        public PwmRange(double usPulseLower, double usPulseUpper, double usFrame) {
            this.usPulseLower = usPulseLower;
            this.usPulseUpper = usPulseUpper;
            this.usFrame = usFrame;
        }
    }

    void setPwmRange(PwmRange range);
    PwmRange getPwmRange();
    void setPwmEnable();
    void setPwmDisable();
    boolean isPwmEnabled();
}

package com.qualcomm.robotcore.hardware;

import org.darbots.sim.hal.SimServo;

/**
 * Standard FTC SDK ServoImplEx supporting extended PWM pulse range control (e.g. REV Blinkin / goBILDA LEDs).
 */
public class ServoImplEx extends SimBackedServo implements PwmControl {

    private PwmRange pwmRange = PwmRange.defaultRange;
    private boolean pwmEnabled = true;

    public ServoImplEx(SimServo sim) {
        super(sim);
    }

    @Override
    public synchronized void setPwmRange(PwmRange range) {
        if (range != null) {
            this.pwmRange = range;
        }
    }

    @Override
    public synchronized PwmRange getPwmRange() {
        return pwmRange;
    }

    @Override
    public synchronized void setPwmEnable() {
        this.pwmEnabled = true;
    }

    @Override
    public synchronized void setPwmDisable() {
        this.pwmEnabled = false;
    }

    @Override
    public synchronized boolean isPwmEnabled() {
        return pwmEnabled;
    }
}

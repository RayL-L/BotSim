package org.darbots.sim.input;

/**
 * Snapshot of one FTC gamepad's controls (covers both Xbox and PS4 button layouts).
 */
public final class GamepadState {
    public float leftStickX;
    public float leftStickY;
    public float rightStickX;
    public float rightStickY;
    public float leftTrigger;
    public float rightTrigger;

    public boolean a;
    public boolean b;
    public boolean x;
    public boolean y;

    public boolean dpadUp;
    public boolean dpadDown;
    public boolean dpadLeft;
    public boolean dpadRight;

    public boolean leftBumper;
    public boolean rightBumper;
    public boolean back;
    public boolean start;
    public boolean guide;
    public boolean leftStickButton;
    public boolean rightStickButton;

    public GamepadState copy() {
        GamepadState c = new GamepadState();
        c.leftStickX = leftStickX;
        c.leftStickY = leftStickY;
        c.rightStickX = rightStickX;
        c.rightStickY = rightStickY;
        c.leftTrigger = leftTrigger;
        c.rightTrigger = rightTrigger;
        c.a = a;
        c.b = b;
        c.x = x;
        c.y = y;
        c.dpadUp = dpadUp;
        c.dpadDown = dpadDown;
        c.dpadLeft = dpadLeft;
        c.dpadRight = dpadRight;
        c.leftBumper = leftBumper;
        c.rightBumper = rightBumper;
        c.back = back;
        c.start = start;
        c.guide = guide;
        c.leftStickButton = leftStickButton;
        c.rightStickButton = rightStickButton;
        return c;
    }

    public static GamepadState neutral() {
        return new GamepadState();
    }
}

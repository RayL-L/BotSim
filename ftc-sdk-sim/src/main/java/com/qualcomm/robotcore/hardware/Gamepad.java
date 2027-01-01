package com.qualcomm.robotcore.hardware;

import org.darbots.sim.input.GamepadState;

/**
 * Standard FTC SDK Gamepad supporting both Xbox (a/b/x/y, start/back) and PS4
 * (cross/circle/square/triangle, options/share) button aliases plus {@link #copy(Gamepad)}.
 */
public class Gamepad {

    // Xbox names
    public volatile boolean a = false;
    public volatile boolean b = false;
    public volatile boolean x = false;
    public volatile boolean y = false;

    // PS4 aliases (kept in sync on update & copy)
    public volatile boolean cross = false;
    public volatile boolean circle = false;
    public volatile boolean square = false;
    public volatile boolean triangle = false;

    public volatile float left_stick_x = 0;
    public volatile float left_stick_y = 0;
    public volatile float right_stick_x = 0;
    public volatile float right_stick_y = 0;

    public volatile boolean dpad_up = false;
    public volatile boolean dpad_down = false;
    public volatile boolean dpad_left = false;
    public volatile boolean dpad_right = false;

    public volatile boolean back = false;
    public volatile boolean share = false;
    public volatile boolean guide = false;
    public volatile boolean ps = false;
    public volatile boolean start = false;
    public volatile boolean options = false;
    public volatile boolean touchpad = false;

    public volatile boolean left_bumper = false;
    public volatile boolean right_bumper = false;
    public volatile boolean left_stick_button = false;
    public volatile boolean right_stick_button = false;

    public volatile float left_trigger = 0;
    public volatile float right_trigger = 0;

    private volatile float deadzone = 0.0f;

    public void setJoystickDeadzone(float deadzone) {
        this.deadzone = deadzone;
    }

    private float applyDeadzone(float in) {
        return Math.abs(in) > deadzone ? in : 0.0f;
    }

    public void copy(Gamepad other) {
        if (other == null) return;
        this.a = other.a;
        this.b = other.b;
        this.x = other.x;
        this.y = other.y;
        this.cross = other.cross;
        this.circle = other.circle;
        this.square = other.square;
        this.triangle = other.triangle;

        this.left_stick_x = other.left_stick_x;
        this.left_stick_y = other.left_stick_y;
        this.right_stick_x = other.right_stick_x;
        this.right_stick_y = other.right_stick_y;

        this.dpad_up = other.dpad_up;
        this.dpad_down = other.dpad_down;
        this.dpad_left = other.dpad_left;
        this.dpad_right = other.dpad_right;

        this.back = other.back;
        this.share = other.share;
        this.guide = other.guide;
        this.ps = other.ps;
        this.start = other.start;
        this.options = other.options;
        this.touchpad = other.touchpad;

        this.left_bumper = other.left_bumper;
        this.right_bumper = other.right_bumper;
        this.left_stick_button = other.left_stick_button;
        this.right_stick_button = other.right_stick_button;

        this.left_trigger = other.left_trigger;
        this.right_trigger = other.right_trigger;
    }

    public void updateFrom(GamepadState state) {
        if (state == null) {
            resetValues();
            return;
        }
        this.a = state.a;
        this.cross = state.a;
        this.b = state.b;
        this.circle = state.b;
        this.x = state.x;
        this.square = state.x;
        this.y = state.y;
        this.triangle = state.y;

        this.left_stick_x = applyDeadzone(state.leftStickX);
        this.left_stick_y = applyDeadzone(state.leftStickY);
        this.right_stick_x = applyDeadzone(state.rightStickX);
        this.right_stick_y = applyDeadzone(state.rightStickY);

        this.dpad_up = state.dpadUp;
        this.dpad_down = state.dpadDown;
        this.dpad_left = state.dpadLeft;
        this.dpad_right = state.dpadRight;

        this.back = state.back;
        this.share = state.back;
        this.guide = state.guide;
        this.ps = state.guide;
        this.start = state.start;
        this.options = state.start;

        this.left_bumper = state.leftBumper;
        this.right_bumper = state.rightBumper;
        this.left_stick_button = state.leftStickButton;
        this.right_stick_button = state.rightStickButton;

        this.left_trigger = applyDeadzone(state.leftTrigger);
        this.right_trigger = applyDeadzone(state.rightTrigger);
    }

    public void resetValues() {
        a = b = x = y = false;
        cross = circle = square = triangle = false;
        left_stick_x = left_stick_y = right_stick_x = right_stick_y = 0;
        dpad_up = dpad_down = dpad_left = dpad_right = false;
        back = share = guide = ps = start = options = touchpad = false;
        left_bumper = right_bumper = left_stick_button = right_stick_button = false;
        left_trigger = right_trigger = 0;
    }

    public boolean atRest() {
        return left_stick_x == 0 && left_stick_y == 0
                && right_stick_x == 0 && right_stick_y == 0
                && left_trigger == 0 && right_trigger == 0;
    }
}

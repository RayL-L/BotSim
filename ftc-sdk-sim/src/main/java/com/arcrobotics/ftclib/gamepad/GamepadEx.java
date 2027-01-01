package com.arcrobotics.ftclib.gamepad;

import com.qualcomm.robotcore.hardware.Gamepad;

public class GamepadEx {
    public final Gamepad gamepad;

    public GamepadEx(Gamepad gamepad) {
        this.gamepad = gamepad;
    }

    public boolean getButton(GamepadKeys.Button button) {
        switch (button) {
            case A: return gamepad.a;
            case B: return gamepad.b;
            case X: return gamepad.x;
            case Y: return gamepad.y;
            case LEFT_BUMPER: return gamepad.left_bumper;
            case RIGHT_BUMPER: return gamepad.right_bumper;
            case BACK: return gamepad.back;
            case START: return gamepad.start;
            case DPAD_UP: return gamepad.dpad_up;
            case DPAD_DOWN: return gamepad.dpad_down;
            case DPAD_LEFT: return gamepad.dpad_left;
            case DPAD_RIGHT: return gamepad.dpad_right;
            case LEFT_STICK_BUTTON: return gamepad.left_stick_button;
            case RIGHT_STICK_BUTTON: return gamepad.right_stick_button;
            default: return false;
        }
    }

    public double getTrigger(GamepadKeys.Trigger trigger) {
        return trigger == GamepadKeys.Trigger.LEFT_TRIGGER ? gamepad.left_trigger : gamepad.right_trigger;
    }

    public double getLeftX() { return gamepad.left_stick_x; }
    public double getLeftY() { return -gamepad.left_stick_y; }
    public double getRightX() { return gamepad.right_stick_x; }
    public double getRightY() { return -gamepad.right_stick_y; }
    public void readButtons() {}
}

package org.darbots.sim.input;

/**
 * Snapshot of both FTC gamepads (Driver 1 + Driver 2).
 */
public final class DualGamepadState {
    public final GamepadState gamepad1;
    public final GamepadState gamepad2;

    public DualGamepadState(GamepadState gamepad1, GamepadState gamepad2) {
        this.gamepad1 = gamepad1 != null ? gamepad1.copy() : GamepadState.neutral();
        this.gamepad2 = gamepad2 != null ? gamepad2.copy() : GamepadState.neutral();
    }

    public static DualGamepadState neutral() {
        return new DualGamepadState(GamepadState.neutral(), GamepadState.neutral());
    }
}

package org.darbots.sim.runtime;

import org.darbots.sim.input.DualGamepadState;

/**
 * Runtime lifecycle wrapper around a single active OpMode instance.
 */
public interface SimOpModeHandle {
    void updateGamepads(DualGamepadState state);
    void init();
    void initLoop();
    void start();
    void loop();
    void stop();
    boolean isFinished();
    Throwable getFailure();
}

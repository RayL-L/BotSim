package org.darbots.sim.runtime;

import org.darbots.sim.hal.SimHardwareBus;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Service-provider bridge implemented by {@code :ftc-sdk-sim} so {@code :sim-core}
 * stays completely decoupled from FTC SDK classes ({@code com.qualcomm.*}).
 */
public interface SimOpModeBridge {

    /**
     * Discovers all non-disabled OpModes from compiled classes under {@code classesDir}
     * (or from the given classloader's teamcode package when {@code classesDir == null}).
     */
    List<OpModeDescriptor> discoverOpModes(ClassLoader classLoader, Path classesDir);

    /**
     * Creates a runnable OpMode handle bound to {@code bus} and {@code telemetrySink}.
     */
    SimOpModeHandle instantiate(OpModeDescriptor descriptor, SimHardwareBus bus, Consumer<String> telemetrySink);

    /**
     * Cleans up global FTC/FTCLib static state (e.g., CommandScheduler) between OpMode runs.
     */
    void resetRuntimeGlobals();
}

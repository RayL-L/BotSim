package org.darbots.sim.runtime;

import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.field.SimField;
import org.darbots.sim.hal.SimHardwareBus;
import org.darbots.sim.input.DualGamepadState;
import org.darbots.sim.robot.SimRobot;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

/**
 * Headless master controller for the simulator.
 *
 * Owns the ODE4J world, hardware bus, robot, field, OpMode lifecycle, and live TeamCode compiler.
 * Completely independent of JavaFX or any UI toolkit: frontends (JavaFX desktop, Web/Three.js,
 * or headless JUnit tests) interact solely via commands and immutable {@link SceneSnapshot}s.
 */
public class SimEngine {

    public static final long PHYSICS_INTERVAL_MS = 10;

    private final SimWorld world;
    private final SimHardwareBus hardwareBus;
    private final SimRobot robot;
    private final SimField field;
    private final SimOpModeBridge opModeBridge;
    private final TeamCodeCompiler compiler = new TeamCodeCompiler();

    private final Object lifecycleLock = new Object();

    private Path teamCodeDir;
    private TeamCodeCompiler.CompileResult activeCompileResult;
    private List<OpModeDescriptor> opModes = new ArrayList<>();
    private String lastReloadStatus = "Not loaded";

    private volatile OpModeState state = OpModeState.IDLE;
    private volatile OpModeDescriptor activeDescriptor = null;
    private volatile SimOpModeHandle activeHandle = null;
    private volatile DualGamepadState latestGamepads = DualGamepadState.neutral();
    private volatile String latestTelemetry = "";

    private ScheduledExecutorService physicsExecutor;
    private Thread opModeLoopThread;

    public SimEngine(SimRobot robot, SimField field, SimOpModeBridge opModeBridge) {
        this.world = new SimWorld();
        this.hardwareBus = new SimHardwareBus();
        this.robot = robot;
        this.field = field;
        this.opModeBridge = opModeBridge;

        this.world.attachField(field);
        this.robot.init(world, hardwareBus);
        this.world.attachRobot(robot);
        this.latestTelemetry = hardwareBus.describeConfig();
    }

    public SimWorld getWorld() { return world; }
    public SimHardwareBus getHardwareBus() { return hardwareBus; }
    public SimRobot getRobot() { return robot; }
    public SimField getField() { return field; }
    public OpModeState getState() { return state; }
    public Path getTeamCodeDir() { return teamCodeDir; }
    public String getLastReloadStatus() { return lastReloadStatus; }

    public synchronized List<OpModeDescriptor> getOpModes() {
        return Collections.unmodifiableList(new ArrayList<>(opModes));
    }

    /**
     * Compiles and loads OpModes directly from the user's external TeamCode source folder.
     * Falls back to scanning the current classpath if {@code sourceDir} is null.
     */
    public TeamCodeCompiler.CompileResult loadTeamCode(Path sourceDir) {
        synchronized (lifecycleLock) {
            if (state != OpModeState.IDLE) {
                stopOpMode();
            }
            this.teamCodeDir = sourceDir;

            if (sourceDir != null) {
                TeamCodeCompiler.CompileResult result = compiler.compileAndLoad(
                        sourceDir, SimEngine.class.getClassLoader());
                if (!result.success) {
                    this.lastReloadStatus = "Compile failed:\n" + result.formattedDiagnostics();
                    this.latestTelemetry = this.lastReloadStatus;
                    return result;
                }

                if (activeCompileResult != null) {
                    activeCompileResult.close();
                }
                activeCompileResult = result;
                List<OpModeDescriptor> discovered = opModeBridge.discoverOpModes(
                        result.classLoader, result.classesDir);
                this.opModes = new ArrayList<>(discovered);
                this.lastReloadStatus = String.format(
                        "Loaded %d OpMode(s) from %d Java file(s) in:\n%s",
                        discovered.size(), result.compiledFileCount, sourceDir.toAbsolutePath());
                this.latestTelemetry = this.lastReloadStatus + "\n\n" + hardwareBus.describeConfig();
                return result;
            } else {
                List<OpModeDescriptor> discovered = opModeBridge.discoverOpModes(
                        SimEngine.class.getClassLoader(), null);
                this.opModes = new ArrayList<>(discovered);
                this.lastReloadStatus = String.format("Loaded %d OpMode(s) from classpath.", discovered.size());
                this.latestTelemetry = this.lastReloadStatus + "\n\n" + hardwareBus.describeConfig();
                return new TeamCodeCompiler.CompileResult(true, null, null, null, List.of(), 0);
            }
        }
    }

    public TeamCodeCompiler.CompileResult reloadTeamCode() {
        return loadTeamCode(this.teamCodeDir);
    }

    public void setRobotPosition(double xCm, double yCm, double headingRad) {
        synchronized (lifecycleLock) {
            if (state != OpModeState.IDLE) return;
            synchronized (world) {
                robot.setPosition(xCm, yCm, headingRad);
            }
        }
    }

    public double[] getRobotPosition2D() {
        synchronized (world) {
            return robot.getPosition2D();
        }
    }

    public void resetField() {
        synchronized (lifecycleLock) {
            if (state != OpModeState.IDLE) return;
            synchronized (world) {
                field.reset();
                world.resetTime();
            }
        }
    }

    public void setMotorNoiseAndInertia(double randomError, double systematicError, double inertia) {
        hardwareBus.setMotorNoiseAndInertia(randomError, systematicError, inertia);
    }

    public void updateGamepads(DualGamepadState gamepads) {
        DualGamepadState safe = gamepads != null ? gamepads : DualGamepadState.neutral();
        this.latestGamepads = safe;
        SimOpModeHandle handle = this.activeHandle;
        if (handle != null) {
            handle.updateGamepads(safe);
        }
    }

    /**
     * Initializes an OpMode and starts both real-time physics and OpMode execution threads.
     */
    public void initOpMode(OpModeDescriptor descriptor) {
        initOpMode(descriptor, true);
    }

    /**
     * Initializes an OpMode. When {@code startRealTimePhysics} is false, callers advance physics
     * deterministically via {@link #stepPhysicsOnce(double)} (ideal for headless automated tests).
     */
    public void initOpMode(OpModeDescriptor descriptor, boolean startRealTimePhysics) {
        synchronized (lifecycleLock) {
            if (descriptor == null) throw new IllegalArgumentException("OpModeDescriptor is null");
            if (state != OpModeState.IDLE) {
                stopOpMode();
            }

            opModeBridge.resetRuntimeGlobals();
            hardwareBus.powerDownAndResetAll();
            synchronized (world) {
                robot.updateSensors();
            }

            this.activeDescriptor = descriptor;
            this.latestTelemetry = "Initializing " + descriptor.name + "...";
            this.activeHandle = opModeBridge.instantiate(descriptor, hardwareBus, text -> this.latestTelemetry = text);
            this.activeHandle.updateGamepads(latestGamepads);
            this.state = OpModeState.INIT;

            if (startRealTimePhysics) {
                physicsExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                    Thread t = new Thread(r, "SimPhysics");
                    t.setDaemon(true);
                    return t;
                });
                physicsExecutor.scheduleAtFixedRate(
                        () -> stepPhysicsOnce(PHYSICS_INTERVAL_MS / 1000.0),
                        0, PHYSICS_INTERVAL_MS, TimeUnit.MILLISECONDS
                );
            }

            final SimOpModeHandle handle = this.activeHandle;
            opModeLoopThread = new Thread(() -> runOpModeLifecycle(handle), "SimOpMode-" + descriptor.name);
            opModeLoopThread.setDaemon(true);
            opModeLoopThread.start();
        }
    }

    public void startOpMode() {
        synchronized (lifecycleLock) {
            if (state == OpModeState.INIT) {
                state = OpModeState.RUNNING;
            }
        }
    }

    public void stopOpMode() {
        Thread threadToJoin;
        ScheduledExecutorService physToStop;

        synchronized (lifecycleLock) {
            if (state == OpModeState.IDLE && activeHandle == null) return;
            state = OpModeState.IDLE;
            threadToJoin = opModeLoopThread;
            opModeLoopThread = null;
            physToStop = physicsExecutor;
            physicsExecutor = null;
        }

        // Stop OpMode loop cleanly first
        if (threadToJoin != null && threadToJoin != Thread.currentThread()) {
            threadToJoin.interrupt();
            try {
                threadToJoin.join(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Wait for any in-flight physics tick to finish before resetting hardware (no race!)
        if (physToStop != null) {
            physToStop.shutdownNow();
            try {
                physToStop.awaitTermination(500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        synchronized (lifecycleLock) {
            SimOpModeHandle handle = activeHandle;
            activeHandle = null;
            activeDescriptor = null;
            if (handle != null) {
                try {
                    handle.stop();
                } catch (Throwable ignored) {
                }
            }
            opModeBridge.resetRuntimeGlobals();
            synchronized (world) {
                robot.powerDownAndReset();
                hardwareBus.powerDownAndResetAll();
            }
            latestGamepads = DualGamepadState.neutral();
            latestTelemetry = hardwareBus.describeConfig();
        }
    }

    private void runOpModeLifecycle(SimOpModeHandle handle) {
        try {
            handle.init();

            while (state == OpModeState.INIT && !Thread.currentThread().isInterrupted() && !handle.isFinished()) {
                handle.updateGamepads(latestGamepads);
                handle.initLoop();
                Thread.sleep(5);
            }

            if (state == OpModeState.RUNNING && !Thread.currentThread().isInterrupted() && !handle.isFinished()) {
                handle.start();
            }

            while (state == OpModeState.RUNNING && !Thread.currentThread().isInterrupted() && !handle.isFinished()) {
                handle.updateGamepads(latestGamepads);
                handle.loop();
                Thread.sleep(5);
            }

            if (handle.getFailure() != null) {
                Throwable t = handle.getFailure();
                latestTelemetry = "OpMode error: " + t.getClass().getSimpleName() + ": " + t.getMessage();
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            latestTelemetry = "OpMode error: " + t.getClass().getSimpleName() + ": " + t.getMessage();
        } finally {
            try {
                handle.stop();
            } catch (Throwable ignored) {
            }
            // If the OpMode finished on its own (e.g., Auto completed), clean up gracefully off-thread
            if (state != OpModeState.IDLE) {
                ExecutorService cleaner = Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "SimOpModeCleanup");
                    t.setDaemon(true);
                    return t;
                });
                cleaner.submit(() -> {
                    try {
                        stopOpMode();
                    } finally {
                        cleaner.shutdown();
                    }
                });
            }
        }
    }

    /**
     * Advances physics by one tick (used both by the 100 Hz timer and deterministic headless tests).
     */
    public void stepPhysicsOnce(double dtSeconds) {
        world.step(dtSeconds);
    }

    /**
     * Captures a thread-safe immutable snapshot of the entire 3D scene for UI rendering or inspection.
     */
    public SceneSnapshot captureSnapshot() {
        synchronized (world) {
            OpModeDescriptor desc = activeDescriptor;
            return new SceneSnapshot(
                    world.getSimTimeSec(),
                    state,
                    desc != null ? desc.name : "",
                    robot.getSnapshot(),
                    field.getPieceSnapshots(),
                    field.getHiveSnapshots(),
                    latestTelemetry
            );
        }
    }

    public void shutdown() {
        stopOpMode();
        synchronized (lifecycleLock) {
            if (activeCompileResult != null) {
                activeCompileResult.close();
                activeCompileResult = null;
            }
        }
        synchronized (world) {
            robot.destroy();
            world.destroy();
        }
    }
}

package org.darbots.sim.sdk;

import com.arcrobotics.ftclib.command.CommandScheduler;
import com.qualcomm.robotcore.eventloop.opmode.*;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.darbots.sim.hal.SimHardwareBus;
import org.darbots.sim.input.DualGamepadState;
import org.darbots.sim.runtime.OpModeDescriptor;
import org.darbots.sim.runtime.SimOpModeBridge;
import org.darbots.sim.runtime.SimOpModeHandle;
import org.firstinspires.ftc.robotcore.external.SimTelemetryImpl;
import org.firstinspires.ftc.robotcore.internal.opmode.OpModeMeta;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Connects {@code :sim-core}'s headless {@link org.darbots.sim.runtime.SimEngine}
 * to the desktop FTC SDK runtime in {@code :ftc-sdk-sim}.
 *
 * Discovers @TeleOp, @Autonomous, and @OpModeRegistrar entries directly from compiled
 * standard FTC TeamCode classes with zero external reflection libraries.
 */
public class FtcSdkSimBridge implements SimOpModeBridge {

    private static final String TEAMCODE_PKG_PREFIX = "org.firstinspires.ftc.teamcode";

    @Override
    public List<OpModeDescriptor> discoverOpModes(ClassLoader classLoader, Path classesDir) {
        List<String> classNames = new ArrayList<>();
        if (classesDir != null && Files.isDirectory(classesDir)) {
            scanDirectory(classesDir, classNames);
        } else {
            scanClasspathPackage(classLoader, TEAMCODE_PKG_PREFIX, classNames);
        }

        List<OpModeDescriptor> result = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();

        OpModeManager registrarSink = new OpModeManager() {
            private void add(String name, String group, boolean auto, String clsName, Supplier<OpMode> factory) {
                String key = (auto ? "A:" : "T:") + group + ":" + name;
                if (seenKeys.add(key)) {
                    result.add(new OpModeDescriptor(name, group, auto, clsName, factory));
                }
            }

            @Override
            public void register(String name, Class<? extends OpMode> opMode) {
                add(name, "", false, opMode.getName(), () -> newInstance(opMode));
            }

            @Override
            public void register(String name, OpMode opModeInstance) {
                add(name, "", false, opModeInstance.getClass().getName(), () -> opModeInstance);
            }

            @Override
            public void register(OpModeMeta meta, Class<? extends OpMode> opMode) {
                boolean auto = meta.flavor == OpModeMeta.Flavor.AUTONOMOUS;
                add(meta.name, meta.group, auto, opMode.getName(), () -> newInstance(opMode));
            }

            @Override
            public void register(OpModeMeta meta, OpMode opModeInstance) {
                boolean auto = meta.flavor == OpModeMeta.Flavor.AUTONOMOUS;
                add(meta.name, meta.group, auto, opModeInstance.getClass().getName(), () -> opModeInstance);
            }
        };

        for (String className : classNames) {
            if (className.contains("$")) continue;
            Class<?> cls;
            try {
                cls = Class.forName(className, false, classLoader);
            } catch (Throwable ignored) {
                continue;
            }

            // 1. Standard @TeleOp / @Autonomous classes
            if (OpMode.class.isAssignableFrom(cls)
                    && !Modifier.isAbstract(cls.getModifiers())
                    && cls.getAnnotation(Disabled.class) == null) {
                @SuppressWarnings("unchecked")
                Class<? extends OpMode> opCls = (Class<? extends OpMode>) cls;
                TeleOp teleOp = cls.getAnnotation(TeleOp.class);
                Autonomous auto = cls.getAnnotation(Autonomous.class);
                if (teleOp != null) {
                    String name = teleOp.name().isEmpty() ? cls.getSimpleName() : teleOp.name();
                    String key = "T:" + teleOp.group() + ":" + name;
                    if (seenKeys.add(key)) {
                        result.add(new OpModeDescriptor(name, teleOp.group(), false, className,
                                (Supplier<OpMode>) () -> newInstance(opCls)));
                    }
                } else if (auto != null) {
                    String name = auto.name().isEmpty() ? cls.getSimpleName() : auto.name();
                    String key = "A:" + auto.group() + ":" + name;
                    if (seenKeys.add(key)) {
                        result.add(new OpModeDescriptor(name, auto.group(), true, className,
                                (Supplier<OpMode>) () -> newInstance(opCls)));
                    }
                }
            }

            // 2. @OpModeRegistrar static methods (e.g., TestOpModes, TuningOpModes)
            try {
                for (Method m : cls.getDeclaredMethods()) {
                    if (m.getAnnotation(OpModeRegistrar.class) != null
                            && Modifier.isStatic(m.getModifiers())
                            && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == OpModeManager.class) {
                        m.setAccessible(true);
                        m.invoke(null, registrarSink);
                    }
                }
            } catch (Throwable ignored) {
                // Keep discovering remaining OpModes even if a registrar method fails
            }
        }

        Collections.sort(result);
        return result;
    }

    @Override
    public SimOpModeHandle instantiate(OpModeDescriptor descriptor, SimHardwareBus bus, Consumer<String> telemetrySink) {
        @SuppressWarnings("unchecked")
        Supplier<OpMode> factory = (Supplier<OpMode>) descriptor.factoryTag;
        OpMode opMode = factory.get();

        HardwareMap hwMap = new HardwareMap(bus);
        Gamepad gp1 = new Gamepad();
        Gamepad gp2 = new Gamepad();
        SimTelemetryImpl telemetry = new SimTelemetryImpl(telemetrySink);
        opMode.internalAttach(hwMap, gp1, gp2, telemetry);

        return new FtcOpModeHandle(opMode, gp1, gp2);
    }

    @Override
    public void resetRuntimeGlobals() {
        CommandScheduler.getInstance().reset();
    }

    private static OpMode newInstance(Class<? extends OpMode> cls) {
        try {
            var ctor = cls.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (Exception e) {
            throw new RuntimeException("Failed to instantiate OpMode " + cls.getName(), e);
        }
    }

    private static void scanDirectory(Path root, List<String> out) {
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".class"))
                    .forEach(p -> {
                        String rel = root.relativize(p).toString();
                        String cls = rel.substring(0, rel.length() - 6)
                                .replace(File.separatorChar, '.')
                                .replace('/', '.');
                        out.add(cls);
                    });
        } catch (IOException ignored) {
        }
    }

    private static void scanClasspathPackage(ClassLoader loader, String pkg, List<String> out) {
        String path = pkg.replace('.', '/');
        try {
            Enumeration<URL> resources = loader.getResources(path);
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                if ("file".equals(url.getProtocol())) {
                    Path pkgDir = Paths.get(url.toURI());
                    Path classesRoot = pkgDir;
                    int depth = pkg.split("\\.").length;
                    for (int i = 0; i < depth && classesRoot != null; i++) {
                        classesRoot = classesRoot.getParent();
                    }
                    if (classesRoot != null && Files.isDirectory(classesRoot)) {
                        scanDirectory(classesRoot, out);
                    }
                }
            }
        } catch (IOException | URISyntaxException ignored) {
        }
    }

    private static final class FtcOpModeHandle implements SimOpModeHandle {
        private final OpMode opMode;
        private final Gamepad gp1;
        private final Gamepad gp2;

        FtcOpModeHandle(OpMode opMode, Gamepad gp1, Gamepad gp2) {
            this.opMode = opMode;
            this.gp1 = gp1;
            this.gp2 = gp2;
        }

        @Override
        public void updateGamepads(DualGamepadState state) {
            if (state == null) {
                gp1.resetValues();
                gp2.resetValues();
            } else {
                gp1.updateFrom(state.gamepad1);
                gp2.updateFrom(state.gamepad2);
            }
        }

        @Override public void init() { opMode.init(); }

        @Override
        public void initLoop() {
            opMode.init_loop();
            opMode.internalPostInitLoop();
        }

        @Override public void start() { opMode.start(); }

        @Override
        public void loop() {
            opMode.loop();
            opMode.internalPostLoop();
        }

        @Override public void stop() { opMode.stop(); }

        @Override
        public boolean isFinished() {
            return opMode instanceof LinearOpMode && ((LinearOpMode) opMode).internalIsFinished();
        }

        @Override
        public Throwable getFailure() {
            return opMode instanceof LinearOpMode ? ((LinearOpMode) opMode).internalGetFailure() : null;
        }
    }
}

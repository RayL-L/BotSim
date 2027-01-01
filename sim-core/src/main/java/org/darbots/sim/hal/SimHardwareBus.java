package org.darbots.sim.hal;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central hardware abstraction bus connecting simulated robots ({@code :sim-core})
 * to the desktop FTC SDK runtime ({@code :ftc-sdk-sim}).
 *
 * Supports lenient fallback virtual devices so any unmodified FTC OpMode referencing
 * extra optional hardware (e.g., an extra servo or webcam) can still run without crashing,
 * while clearly recording those fallback names for diagnostics.
 */
public class SimHardwareBus {

    private final Map<String, SimMotor> motors = new LinkedHashMap<>();
    private final Map<String, SimServo> servos = new LinkedHashMap<>();
    private final Map<String, SimCRServo> crServos = new LinkedHashMap<>();
    private final Map<String, SimIMU> imus = new LinkedHashMap<>();
    private final Map<String, SimVoltageSensor> voltageSensors = new LinkedHashMap<>();
    private final Map<String, SimDistanceSensor> distanceSensors = new LinkedHashMap<>();
    private final Map<String, SimColorSensor> colorSensors = new LinkedHashMap<>();
    private final Map<String, SimDigitalChannel> digitalChannels = new LinkedHashMap<>();
    private final Map<String, SimAnalogInput> analogInputs = new LinkedHashMap<>();
    private final Map<String, SimCamera> cameras = new LinkedHashMap<>();

    private final Set<String> fallbackDevices = ConcurrentHashMap.newKeySet();
    private volatile boolean lenientFallback = true;
    private final Random random = new Random();

    public void setLenientFallback(boolean lenientFallback) {
        this.lenientFallback = lenientFallback;
    }

    public boolean isLenientFallback() {
        return lenientFallback;
    }

    public synchronized SimMotor registerMotor(String name, SimMotorType type) {
        SimMotor motor = new SimMotor(name.trim(), type);
        motors.put(motor.getName(), motor);
        return motor;
    }

    public synchronized SimServo registerServo(String name) {
        SimServo servo = new SimServo(name.trim());
        servos.put(servo.getName(), servo);
        return servo;
    }

    public synchronized SimCRServo registerCRServo(String name, double maxDegPerSec) {
        SimCRServo s = new SimCRServo(name.trim(), maxDegPerSec);
        crServos.put(s.getName(), s);
        return s;
    }

    public synchronized SimIMU registerIMU(String name) {
        SimIMU imu = new SimIMU(name.trim());
        imus.put(imu.getName(), imu);
        return imu;
    }

    public synchronized SimVoltageSensor registerVoltageSensor(String name, double nominalVoltage) {
        SimVoltageSensor v = new SimVoltageSensor(name.trim(), nominalVoltage);
        voltageSensors.put(v.getName(), v);
        return v;
    }

    public synchronized SimDistanceSensor registerDistanceSensor(String name) {
        SimDistanceSensor d = new SimDistanceSensor(name.trim());
        distanceSensors.put(d.getName(), d);
        return d;
    }

    public synchronized SimColorSensor registerColorSensor(String name) {
        SimColorSensor c = new SimColorSensor(name.trim());
        colorSensors.put(c.getName(), c);
        return c;
    }

    public synchronized SimDigitalChannel registerDigitalChannel(String name) {
        SimDigitalChannel dc = new SimDigitalChannel(name.trim());
        digitalChannels.put(dc.getName(), dc);
        return dc;
    }

    public synchronized SimAnalogInput registerAnalogInput(String name) {
        SimAnalogInput ai = new SimAnalogInput(name.trim());
        analogInputs.put(ai.getName(), ai);
        return ai;
    }

    public synchronized SimCamera registerCamera(String name) {
        SimCamera cam = new SimCamera(name.trim());
        cameras.put(cam.getName(), cam);
        return cam;
    }

    public synchronized SimMotor getMotor(String name) {
        String key = name.trim();
        SimMotor m = motors.get(key);
        if (m == null && lenientFallback) {
            m = new SimMotor(key, SimMotorType.NEVEREST_40);
            motors.put(key, m);
            fallbackDevices.add("Motor:" + key);
        }
        return m;
    }

    public synchronized SimServo getServo(String name) {
        String key = name.trim();
        SimServo s = servos.get(key);
        if (s == null && lenientFallback) {
            s = new SimServo(key);
            servos.put(key, s);
            fallbackDevices.add("Servo:" + key);
        }
        return s;
    }

    public synchronized SimCRServo getCRServo(String name) {
        String key = name.trim();
        SimCRServo s = crServos.get(key);
        if (s == null && lenientFallback) {
            s = new SimCRServo(key, 360.0);
            crServos.put(key, s);
            fallbackDevices.add("CRServo:" + key);
        }
        return s;
    }

    public synchronized SimIMU getIMU(String name) {
        String key = name.trim();
        SimIMU imu = imus.get(key);
        if (imu == null && lenientFallback) {
            if (!imus.isEmpty()) {
                return imus.values().iterator().next();
            }
            imu = new SimIMU(key);
            imus.put(key, imu);
            fallbackDevices.add("IMU:" + key);
        }
        return imu;
    }

    public synchronized SimVoltageSensor getVoltageSensor(String name) {
        String key = name.trim();
        SimVoltageSensor v = voltageSensors.get(key);
        if (v == null && lenientFallback) {
            if (!voltageSensors.isEmpty()) {
                return voltageSensors.values().iterator().next();
            }
            v = new SimVoltageSensor(key, 12.6);
            voltageSensors.put(key, v);
            fallbackDevices.add("Voltage:" + key);
        }
        return v;
    }

    public synchronized SimDistanceSensor getDistanceSensor(String name) {
        String key = name.trim();
        SimDistanceSensor d = distanceSensors.get(key);
        if (d == null && lenientFallback) {
            d = new SimDistanceSensor(key);
            distanceSensors.put(key, d);
            fallbackDevices.add("Distance:" + key);
        }
        return d;
    }

    public synchronized SimColorSensor getColorSensor(String name) {
        String key = name.trim();
        SimColorSensor c = colorSensors.get(key);
        if (c == null && lenientFallback) {
            c = new SimColorSensor(key);
            colorSensors.put(key, c);
            fallbackDevices.add("Color:" + key);
        }
        return c;
    }

    public synchronized SimDigitalChannel getDigitalChannel(String name) {
        String key = name.trim();
        SimDigitalChannel dc = digitalChannels.get(key);
        if (dc == null && lenientFallback) {
            dc = new SimDigitalChannel(key);
            digitalChannels.put(key, dc);
            fallbackDevices.add("Digital:" + key);
        }
        return dc;
    }

    public synchronized SimAnalogInput getAnalogInput(String name) {
        String key = name.trim();
        SimAnalogInput ai = analogInputs.get(key);
        if (ai == null && lenientFallback) {
            ai = new SimAnalogInput(key);
            analogInputs.put(key, ai);
            fallbackDevices.add("Analog:" + key);
        }
        return ai;
    }

    public synchronized SimCamera getCamera(String name) {
        String key = name.trim();
        SimCamera cam = cameras.get(key);
        if (cam == null && lenientFallback) {
            cam = new SimCamera(key);
            cameras.put(key, cam);
            fallbackDevices.add("Camera:" + key);
        }
        return cam;
    }

    public synchronized Map<String, SimMotor> getMotors() { return Collections.unmodifiableMap(new LinkedHashMap<>(motors)); }
    public synchronized Map<String, SimServo> getServos() { return Collections.unmodifiableMap(new LinkedHashMap<>(servos)); }
    public synchronized Map<String, SimCRServo> getCRServos() { return Collections.unmodifiableMap(new LinkedHashMap<>(crServos)); }
    public synchronized Map<String, SimIMU> getIMUs() { return Collections.unmodifiableMap(new LinkedHashMap<>(imus)); }
    public synchronized Map<String, SimVoltageSensor> getVoltageSensors() { return Collections.unmodifiableMap(new LinkedHashMap<>(voltageSensors)); }
    public synchronized Map<String, SimDistanceSensor> getDistanceSensors() { return Collections.unmodifiableMap(new LinkedHashMap<>(distanceSensors)); }
    public synchronized Map<String, SimColorSensor> getColorSensors() { return Collections.unmodifiableMap(new LinkedHashMap<>(colorSensors)); }
    public synchronized Map<String, SimDigitalChannel> getDigitalChannels() { return Collections.unmodifiableMap(new LinkedHashMap<>(digitalChannels)); }
    public synchronized Map<String, SimAnalogInput> getAnalogInputs() { return Collections.unmodifiableMap(new LinkedHashMap<>(analogInputs)); }
    public synchronized Map<String, SimCamera> getCameras() { return Collections.unmodifiableMap(new LinkedHashMap<>(cameras)); }
    public Set<String> getFallbackDevices() { return Collections.unmodifiableSet(fallbackDevices); }

    public synchronized void setMotorNoiseAndInertia(double randomErrorFrac, double systematicErrorMax, double inertiaSlider) {
        double inertiaVal = 1.0 - Math.pow(10.0, -inertiaSlider);
        for (SimMotor m : motors.values()) {
            m.setRandomErrorFrac(randomErrorFrac);
            m.setSystematicErrorFrac(systematicErrorMax * 2.0 * (0.5 - random.nextDouble()));
            m.setInertia(inertiaVal);
        }
    }

    public synchronized void powerDownAndResetAll() {
        for (SimMotor m : motors.values()) m.stopAndReset();
        for (SimServo s : servos.values()) s.reset();
        for (SimCRServo s : crServos.values()) s.reset();
        for (SimIMU imu : imus.values()) imu.reset();
        for (SimVoltageSensor v : voltageSensors.values()) v.reset();
        for (SimDistanceSensor d : distanceSensors.values()) d.reset();
        for (SimColorSensor c : colorSensors.values()) c.reset();
        for (SimDigitalChannel dc : digitalChannels.values()) dc.reset();
        for (SimAnalogInput ai : analogInputs.values()) ai.reset();
    }

    public synchronized void clear() {
        motors.clear();
        servos.clear();
        crServos.clear();
        imus.clear();
        voltageSensors.clear();
        distanceSensors.clear();
        colorSensors.clear();
        digitalChannels.clear();
        analogInputs.clear();
        cameras.clear();
        fallbackDevices.clear();
    }

    public synchronized String describeConfig() {
        StringBuilder sb = new StringBuilder();
        sb.append("Left-click (Top View) to position bot.\n");
        sb.append("Right-click (Top View) to orient bot.\n\n");
        sb.append("CONFIGURED HARDWARE");
        appendSection(sb, "Motors", motors.keySet());
        appendSection(sb, "Servos", servos.keySet());
        appendSection(sb, "CR Servos", crServos.keySet());
        appendSection(sb, "IMUs", imus.keySet());
        appendSection(sb, "Voltage Sensors", voltageSensors.keySet());
        appendSection(sb, "Cameras", cameras.keySet());
        return sb.toString();
    }

    private static void appendSection(StringBuilder sb, String title, Set<String> keys) {
        if (!keys.isEmpty()) {
            sb.append("\n ").append(title).append(":");
            for (String k : keys) {
                sb.append("\n   ").append(k);
            }
        }
    }
}

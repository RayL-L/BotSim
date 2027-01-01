package com.qualcomm.robotcore.hardware;

import com.qualcomm.hardware.bosch.BNO055IMU;
import com.qualcomm.hardware.lynx.LynxModule;
import org.darbots.sim.hal.*;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

import java.util.*;

/**
 * Standard FTC SDK {@link HardwareMap} dynamically backed by {@link SimHardwareBus}.
 * Any standard FTC OpMode call — {@code hardwareMap.get(...)}, {@code hardwareMap.dcMotor.get(...)},
 * {@code hardwareMap.voltageSensor}, {@code hardwareMap.getAll(LynxModule.class)} — resolves
 * seamlessly against the simulated hardware bus.
 */
public class HardwareMap implements Iterable<HardwareDevice> {

    public final DeviceMapping<DcMotor> dcMotor = new DeviceMapping<>(DcMotor.class);
    public final DeviceMapping<Servo> servo = new DeviceMapping<>(Servo.class);
    public final DeviceMapping<CRServo> crservo = new DeviceMapping<>(CRServo.class);
    public final DeviceMapping<ColorSensor> colorSensor = new DeviceMapping<>(ColorSensor.class);
    public final DeviceMapping<GyroSensor> gyroSensor = new DeviceMapping<>(GyroSensor.class);
    public final DeviceMapping<VoltageSensor> voltageSensor = new DeviceMapping<>(VoltageSensor.class);

    private final SimHardwareBus bus;
    private final Map<String, List<HardwareDevice>> allDevicesMap = new LinkedHashMap<>();
    private final List<HardwareDevice> allDevicesList = new ArrayList<>();

    private final Map<String, SimBackedDcMotorEx> motorCache = new LinkedHashMap<>();
    private final Map<String, ServoImplEx> servoCache = new LinkedHashMap<>();
    private final Map<String, SimBackedCRServo> crServoCache = new LinkedHashMap<>();
    private final Map<String, SimBackedIMU> imuCache = new LinkedHashMap<>();
    private final Map<String, WebcamName> cameraCache = new LinkedHashMap<>();

    public HardwareMap(SimHardwareBus bus) {
        this.bus = bus;
        populateFromBus();
    }

    private void populateFromBus() {
        // Virtual REV Control Hub so LynxModule bulk-caching calls work unchanged
        put("Control Hub", new LynxModule("Control Hub"));

        for (Map.Entry<String, SimMotor> e : bus.getMotors().entrySet()) {
            SimBackedDcMotorEx m = new SimBackedDcMotorEx(e.getValue());
            motorCache.put(e.getKey(), m);
            put(e.getKey(), m);
        }
        for (Map.Entry<String, SimServo> e : bus.getServos().entrySet()) {
            ServoImplEx s = new ServoImplEx(e.getValue());
            servoCache.put(e.getKey(), s);
            put(e.getKey(), s);
        }
        for (Map.Entry<String, SimCRServo> e : bus.getCRServos().entrySet()) {
            SimBackedCRServo s = new SimBackedCRServo(e.getValue());
            crServoCache.put(e.getKey(), s);
            put(e.getKey(), s);
        }
        for (Map.Entry<String, SimIMU> e : bus.getIMUs().entrySet()) {
            SimBackedIMU imu = new SimBackedIMU(e.getValue());
            imuCache.put(e.getKey(), imu);
            put(e.getKey(), imu);
        }
        for (Map.Entry<String, SimVoltageSensor> e : bus.getVoltageSensors().entrySet()) {
            SimVoltageSensor simV = e.getValue();
            put(e.getKey(), (VoltageSensor) simV::getVoltage);
        }
        if (voltageSensor.keySet().isEmpty()) {
            SimVoltageSensor fallbackV = bus.registerVoltageSensor("Control Hub", 12.6);
            put("Control Hub", (VoltageSensor) fallbackV::getVoltage);
        }
        for (Map.Entry<String, SimCamera> e : bus.getCameras().entrySet()) {
            WebcamName cam = new SimWebcamName(e.getKey());
            cameraCache.put(e.getKey(), cam);
            put(e.getKey(), cam);
        }
    }

    public synchronized void put(String deviceName, HardwareDevice device) {
        String key = deviceName.trim();
        allDevicesMap.computeIfAbsent(key, k -> new ArrayList<>(1)).add(device);
        allDevicesList.add(device);
        if (device instanceof DcMotor) dcMotor.put(key, (DcMotor) device);
        if (device instanceof Servo) servo.put(key, (Servo) device);
        if (device instanceof CRServo) crservo.put(key, (CRServo) device);
        if (device instanceof ColorSensor) colorSensor.put(key, (ColorSensor) device);
        if (device instanceof GyroSensor) gyroSensor.put(key, (GyroSensor) device);
        if (device instanceof VoltageSensor) voltageSensor.put(key, (VoltageSensor) device);
    }

    public <T> T get(Class<? extends T> classOrInterface, String deviceName) {
        T result = tryGet(classOrInterface, deviceName);
        if (result == null) {
            throw new IllegalArgumentException(
                    String.format("No %s named '%s' is found in simulated HardwareMap.",
                            classOrInterface.getSimpleName(), deviceName));
        }
        return result;
    }

    public synchronized <T> T tryGet(Class<? extends T> classOrInterface, String deviceName) {
        String key = deviceName.trim();
        List<HardwareDevice> list = allDevicesMap.get(key);
        if (list != null) {
            for (HardwareDevice d : list) {
                if (classOrInterface.isInstance(d)) {
                    return classOrInterface.cast(d);
                }
            }
        }
        // On-demand binding for lenient fallback devices in SimHardwareBus
        HardwareDevice created = tryResolveFromBus(classOrInterface, key);
        if (created != null && classOrInterface.isInstance(created)) {
            put(key, created);
            return classOrInterface.cast(created);
        }
        return null;
    }

    private HardwareDevice tryResolveFromBus(Class<?> type, String key) {
        if (DcMotorSimple.class.isAssignableFrom(type) && !CRServo.class.isAssignableFrom(type)) {
            SimMotor m = bus.getMotor(key);
            if (m != null) return motorCache.computeIfAbsent(key, k -> new SimBackedDcMotorEx(m));
        }
        if (Servo.class.isAssignableFrom(type) || PwmControl.class.isAssignableFrom(type)) {
            SimServo s = bus.getServo(key);
            if (s != null) return servoCache.computeIfAbsent(key, k -> new ServoImplEx(s));
        }
        if (CRServo.class.isAssignableFrom(type)) {
            SimCRServo s = bus.getCRServo(key);
            if (s != null) return crServoCache.computeIfAbsent(key, k -> new SimBackedCRServo(s));
        }
        if (IMU.class.isAssignableFrom(type) || BNO055IMU.class.isAssignableFrom(type)) {
            SimIMU imu = bus.getIMU(key);
            if (imu != null) return imuCache.computeIfAbsent(key, k -> new SimBackedIMU(imu));
        }
        if (VoltageSensor.class.isAssignableFrom(type)) {
            SimVoltageSensor v = bus.getVoltageSensor(key);
            if (v != null) return (VoltageSensor) v::getVoltage;
        }
        if (DistanceSensor.class.isAssignableFrom(type)) {
            SimDistanceSensor d = bus.getDistanceSensor(key);
            if (d != null) return (DistanceSensor) unit -> convertMm(d.getDistanceMm(), unit);
        }
        if (ColorSensor.class.isAssignableFrom(type)) {
            SimColorSensor c = bus.getColorSensor(key);
            if (c != null) return new ColorSensor() {
                @Override public int red() { return c.red(); }
                @Override public int green() { return c.green(); }
                @Override public int blue() { return c.blue(); }
                @Override public int alpha() { return c.alpha(); }
            };
        }
        if (DigitalChannel.class.isAssignableFrom(type)) {
            SimDigitalChannel dc = bus.getDigitalChannel(key);
            if (dc != null) return new DigitalChannel() {
                private Mode mode = Mode.INPUT;
                @Override public Mode getMode() { return mode; }
                @Override public void setMode(Mode m) { this.mode = m; }
                @Override public boolean getState() { return dc.getState(); }
                @Override public void setState(boolean state) { dc.setState(state); }
            };
        }
        if (AnalogInput.class.isAssignableFrom(type)) {
            SimAnalogInput ai = bus.getAnalogInput(key);
            if (ai != null) return new AnalogInput(ai.getMaxVoltage()) {
                @Override public double getVoltage() { return ai.getVoltage(); }
                @Override public double getMaxVoltage() { return ai.getMaxVoltage(); }
            };
        }
        if (WebcamName.class.isAssignableFrom(type) || CameraName.class.isAssignableFrom(type)) {
            SimCamera cam = bus.getCamera(key);
            if (cam != null) return cameraCache.computeIfAbsent(key, SimWebcamName::new);
        }
        return null;
    }

    private static double convertMm(double mm, DistanceUnit unit) {
        switch (unit) {
            case METER: return mm / 1000.0;
            case CM:    return mm / 10.0;
            case INCH:  return mm / 25.4;
            case MM:
            default:    return mm;
        }
    }

    public synchronized <T> List<T> getAll(Class<? extends T> classOrInterface) {
        List<T> result = new ArrayList<>();
        for (HardwareDevice device : allDevicesList) {
            if (classOrInterface.isInstance(device)) {
                result.add(classOrInterface.cast(device));
            }
        }
        return result;
    }

    public synchronized <T> Set<String> keySet(Class<? extends T> classOrInterface) {
        Set<String> result = new LinkedHashSet<>();
        for (Map.Entry<String, List<HardwareDevice>> e : allDevicesMap.entrySet()) {
            for (HardwareDevice d : e.getValue()) {
                if (classOrInterface.isInstance(d)) {
                    result.add(e.getKey());
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public Iterator<HardwareDevice> iterator() {
        return new ArrayList<>(allDevicesList).iterator();
    }

    private static final class SimWebcamName implements WebcamName {
        private final String name;
        SimWebcamName(String name) { this.name = name; }
        @Override public String getName() { return name; }
        @Override public String toString() { return "Webcam(" + name + ")"; }
    }

    public class DeviceMapping<DEVICE_TYPE extends HardwareDevice> implements Iterable<DEVICE_TYPE> {
        private final Map<String, DEVICE_TYPE> map = new LinkedHashMap<>();
        private final Class<DEVICE_TYPE> deviceTypeClass;

        DeviceMapping(Class<DEVICE_TYPE> deviceTypeClass) {
            this.deviceTypeClass = deviceTypeClass;
        }

        public synchronized DEVICE_TYPE get(String deviceName) {
            String key = deviceName.trim();
            DEVICE_TYPE res = map.get(key);
            if (res == null) {
                res = HardwareMap.this.tryGet(deviceTypeClass, key);
            }
            if (res == null) {
                throw new IllegalArgumentException(
                        String.format("No %s named '%s' is found.", deviceTypeClass.getSimpleName(), deviceName));
            }
            return res;
        }

        public synchronized void put(String deviceName, DEVICE_TYPE device) {
            map.put(deviceName.trim(), device);
        }

        @Override
        public synchronized Iterator<DEVICE_TYPE> iterator() {
            return new ArrayList<>(map.values()).iterator();
        }

        public synchronized Set<String> keySet() {
            return Collections.unmodifiableSet(new LinkedHashSet<>(map.keySet()));
        }
    }
}

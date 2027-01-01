package com.qualcomm.hardware.lynx;

import com.qualcomm.robotcore.hardware.HardwareDevice;

/**
 * Standard FTC SDK LynxModule (REV Control / Expansion Hub) stub for desktop simulation.
 */
public class LynxModule implements HardwareDevice {

    public enum BulkCachingMode {
        OFF,
        AUTO,
        MANUAL
    }

    private final String name;
    private BulkCachingMode bulkCachingMode = BulkCachingMode.AUTO;

    public LynxModule() {
        this("Control Hub");
    }

    public LynxModule(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setBulkCachingMode(BulkCachingMode mode) {
        this.bulkCachingMode = mode != null ? mode : BulkCachingMode.AUTO;
    }

    public BulkCachingMode getBulkCachingMode() {
        return bulkCachingMode;
    }

    public void clearBulkCache() {
        // No-op in desktop simulation (SimHAL reads are already lock-free/instant).
    }

    public String getFirmwareVersionString() {
        return "HW: 20, Maj: 1, Min: 8, Eng: 2";
    }

    public String getNullableFirmwareVersionString() {
        return getFirmwareVersionString();
    }
}

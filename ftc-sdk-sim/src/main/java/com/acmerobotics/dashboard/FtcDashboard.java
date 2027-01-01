package com.acmerobotics.dashboard;

import com.acmerobotics.dashboard.config.variable.CustomVariable;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import org.firstinspires.ftc.robotcore.external.SimTelemetryImpl;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.util.function.Consumer;

/**
 * Desktop-safe FtcDashboard stub. Captures TelemetryPackets and forwards them cleanly
 * without attempting to bind Android sockets or crash on desktop JVMs.
 */
public class FtcDashboard {

    private static final FtcDashboard INSTANCE = new FtcDashboard();

    private final CustomVariable configRoot = new CustomVariable();
    private volatile TelemetryPacket lastPacket = null;
    private volatile Consumer<TelemetryPacket> packetListener = null;
    private final Telemetry dashboardTelemetry = new SimTelemetryImpl(s -> {});

    private FtcDashboard() {}

    public static FtcDashboard getInstance() {
        return INSTANCE;
    }

    public void setPacketListener(Consumer<TelemetryPacket> listener) {
        this.packetListener = listener;
    }

    public TelemetryPacket getLastPacket() {
        return lastPacket;
    }

    public void sendTelemetryPacket(TelemetryPacket packet) {
        this.lastPacket = packet;
        Consumer<TelemetryPacket> l = this.packetListener;
        if (l != null && packet != null) {
            l.accept(packet);
        }
    }

    public Telemetry getTelemetry() {
        return dashboardTelemetry;
    }

    public void setTelemetryTransmissionInterval(int ms) {
        dashboardTelemetry.setMsTransmissionInterval(ms);
    }

    public void withConfigRoot(CustomVariableConsumer consumer) {
        if (consumer != null) {
            consumer.accept(configRoot);
        }
    }
}

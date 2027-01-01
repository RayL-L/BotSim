package com.acmerobotics.roadrunner.ftc;

import com.qualcomm.hardware.lynx.LynxModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RoadRunner FTC 0.1.25 LynxQuadratureEncoderGroup desktop implementation.
 */
public class LynxQuadratureEncoderGroup implements EncoderGroup {

    private final List<LynxModule> hubs;
    private final List<Encoder> encoders;

    public LynxQuadratureEncoderGroup(List<LynxModule> hubs, List<Encoder> encoders) {
        this.hubs = hubs != null ? new ArrayList<>(hubs) : Collections.emptyList();
        this.encoders = encoders != null ? new ArrayList<>(encoders) : Collections.emptyList();
    }

    public List<LynxModule> getHubs() {
        return Collections.unmodifiableList(hubs);
    }

    public List<Encoder> getEncoders() {
        return Collections.unmodifiableList(encoders);
    }

    @Override
    public List<PositionVelocityPair> bulkRead() {
        List<PositionVelocityPair> out = new ArrayList<>(encoders.size());
        for (Encoder e : encoders) {
            out.add(e.getPositionAndVelocity());
        }
        return out;
    }
}

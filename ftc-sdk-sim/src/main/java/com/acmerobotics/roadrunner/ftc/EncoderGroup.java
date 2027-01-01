package com.acmerobotics.roadrunner.ftc;

import java.util.List;

/**
 * RoadRunner FTC 0.1.25 EncoderGroup interface.
 */
public interface EncoderGroup {
    List<PositionVelocityPair> bulkRead();
}

package com.acmerobotics.roadrunner.ftc;

/**
 * RoadRunner FTC 0.1.25 EncoderRef (references an encoder inside an EncoderGroup).
 */
public final class EncoderRef {
    public final int groupIndex;
    public final int encoderIndex;

    public EncoderRef(int groupIndex, int encoderIndex) {
        this.groupIndex = groupIndex;
        this.encoderIndex = encoderIndex;
    }
}

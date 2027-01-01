package com.acmerobotics.roadrunner.ftc;

import com.acmerobotics.roadrunner.MotorFeedforward;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * RoadRunner FTC DriveView supporting both 0.1.12 (15-arg) and 0.1.25 (16-arg EncoderGroup) constructors.
 */
public class DriveView {
    public final DriveType type;
    public final double inPerTick;
    public final double maxWheelVel;
    public final double minProfileAccel;
    public final double maxProfileAccel;
    public final List<LynxModule> hubs;
    public final List<EncoderGroup> encoderGroups;
    public final List<DcMotorEx> leftMotors;
    public final List<DcMotorEx> rightMotors;
    public final List<Encoder> leftEncs;
    public final List<Encoder> rightEncs;
    public final List<Encoder> parEncs;
    public final List<Encoder> perpEncs;
    public final List<EncoderRef> leftEncRefs;
    public final List<EncoderRef> rightEncRefs;
    public final List<EncoderRef> parEncRefs;
    public final List<EncoderRef> perpEncRefs;
    public final LazyImu imu;
    public final VoltageSensor voltageSensor;
    public final Supplier<MotorFeedforward> feedforwardFactory;
    public final int headingSensorIndex;

    // RoadRunner 0.1.12 signature
    public DriveView(DriveType type, double inPerTick, double maxWheelVel,
                     double minProfileAccel, double maxProfileAccel,
                     List<LynxModule> hubs,
                     List<DcMotorEx> leftMotors, List<DcMotorEx> rightMotors,
                     List<Encoder> leftEncs, List<Encoder> rightEncs,
                     List<Encoder> parEncs, List<Encoder> perpEncs,
                     LazyImu imu, VoltageSensor voltageSensor,
                     Supplier<MotorFeedforward> feedforwardFactory) {
        this.type = type;
        this.inPerTick = inPerTick;
        this.maxWheelVel = maxWheelVel;
        this.minProfileAccel = minProfileAccel;
        this.maxProfileAccel = maxProfileAccel;
        this.hubs = hubs;
        this.encoderGroups = Collections.emptyList();
        this.leftMotors = leftMotors;
        this.rightMotors = rightMotors;
        this.leftEncs = leftEncs;
        this.rightEncs = rightEncs;
        this.parEncs = parEncs;
        this.perpEncs = perpEncs;
        this.leftEncRefs = Collections.emptyList();
        this.rightEncRefs = Collections.emptyList();
        this.parEncRefs = Collections.emptyList();
        this.perpEncRefs = Collections.emptyList();
        this.imu = imu;
        this.voltageSensor = voltageSensor;
        this.feedforwardFactory = feedforwardFactory;
        this.headingSensorIndex = 0;
    }

    // RoadRunner 0.1.25 signature
    public DriveView(DriveType type, double inPerTick, double maxWheelVel,
                     double minProfileAccel, double maxProfileAccel,
                     List<EncoderGroup> encoderGroups,
                     List<DcMotorEx> leftMotors, List<DcMotorEx> rightMotors,
                     List<EncoderRef> leftEncRefs, List<EncoderRef> rightEncRefs,
                     List<EncoderRef> parEncRefs, List<EncoderRef> perpEncRefs,
                     LazyImu imu, VoltageSensor voltageSensor,
                     Supplier<MotorFeedforward> feedforwardFactory,
                     int headingSensorIndex) {
        this.type = type;
        this.inPerTick = inPerTick;
        this.maxWheelVel = maxWheelVel;
        this.minProfileAccel = minProfileAccel;
        this.maxProfileAccel = maxProfileAccel;
        this.hubs = Collections.emptyList();
        this.encoderGroups = encoderGroups;
        this.leftMotors = leftMotors;
        this.rightMotors = rightMotors;
        this.leftEncs = Collections.emptyList();
        this.rightEncs = Collections.emptyList();
        this.parEncs = Collections.emptyList();
        this.perpEncs = Collections.emptyList();
        this.leftEncRefs = leftEncRefs;
        this.rightEncRefs = rightEncRefs;
        this.parEncRefs = parEncRefs;
        this.perpEncRefs = perpEncRefs;
        this.imu = imu;
        this.voltageSensor = voltageSensor;
        this.feedforwardFactory = feedforwardFactory;
        this.headingSensorIndex = headingSensorIndex;
    }
}

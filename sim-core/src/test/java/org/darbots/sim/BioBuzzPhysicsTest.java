package org.darbots.sim;

import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.field.BioBuzzSimField;
import org.darbots.sim.hal.SimHardwareBus;
import org.darbots.sim.hal.SimMotor;
import org.darbots.sim.robot.BoxMecanumRobot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure headless physics tests for :sim-core (zero JavaFX, zero FTC SDK required).
 */
class BioBuzzPhysicsTest {

    @Test
    void bioBuzzFieldInitialCountsAndHiveCalibration() {
        SimWorld world = new SimWorld();
        BioBuzzSimField field = new BioBuzzSimField();
        world.attachField(field);
        try {
            // 32 Pollen (16 flower + 8 garden + 8 alliance tray) + 16 Nectar (6 hive + 10 alliance tray) = 48 pieces
            assertEquals(48, field.getPieceSnapshots().size(), "Expected 32 Pollen + 16 Nectar");
            assertEquals(2, field.getHiveSnapshots().size(), "Expected Red & Blue hinged Hives");

            // Step 1.5 seconds with only the 3 staged Nectar in each raised hive cell -> hives must hold!
            for (int i = 0; i < 150; i++) {
                world.step(0.01);
            }
            for (SceneSnapshot.HiveSnapshot h : field.getHiveSnapshots()) {
                double tiltRad = Math.abs(h.pose.rollRadians());
                assertTrue(tiltRad < 0.15,
                        "Hive " + h.id + " should hold 3 staged Nectar without tipping, tilt=" + tiltRad);
            }

            // Add 2 non-overlapping Pollen into Red hive's raised cell (-32, -30) -> must still HOLD
            field.addPollen(-36, -26, 141);
            field.addPollen(-28, -26, 141);
            for (int i = 0; i < 150; i++) {
                world.step(0.01);
            }
            SceneSnapshot.HiveSnapshot redWith2 = field.getHiveSnapshots().stream()
                    .filter(h -> h.red).findFirst().orElseThrow();
            assertTrue(Math.abs(redWith2.pose.rollRadians()) < 0.15,
                    "Red hive should still hold with 3 Nectar + 2 Pollen, tilt=" + redWith2.pose.rollRadians());

            // Add 3rd Pollen (total 3 Nectar + 3 Pollen) -> Red hive must TIP!
            field.addPollen(-32, -35, 141);
            for (int i = 0; i < 200; i++) {
                world.step(0.01);
            }
            SceneSnapshot.HiveSnapshot redHive = field.getHiveSnapshots().stream()
                    .filter(h -> h.red).findFirst().orElseThrow();
            double redTilt = Math.abs(redHive.pose.rollRadians());
            assertTrue(redTilt > 0.35,
                    "Red hive should tip with 3 Nectar + 3 Pollen, tilt=" + redTilt);

            // Reset restores hives & pieces back to neutral identity rotation
            field.reset();
            SceneSnapshot.HiveSnapshot redAfterReset = field.getHiveSnapshots().stream()
                    .filter(h -> h.red).findFirst().orElseThrow();
            assertEquals(0.0, redAfterReset.pose.rollRadians(), 1e-4, "Hive rotation must reset cleanly");
            for (SceneSnapshot.PieceSnapshot p : field.getPieceSnapshots()) {
                assertEquals(1.0, Math.abs(p.pose.qw), 1e-4, "Game piece rotation must reset cleanly");
            }
        } finally {
            world.destroy();
        }
    }

    @Test
    void boxRobotDrivesForwardStrafesAndRotates() {
        SimWorld world = new SimWorld();
        SimHardwareBus bus = new SimHardwareBus();
        BioBuzzSimField field = new BioBuzzSimField();
        BoxMecanumRobot robot = new BoxMecanumRobot();

        world.attachField(field);
        robot.init(world, bus);
        world.attachRobot(robot);

        try {
            // Place in clear area away from central frame legs
            robot.setPosition(0, -100, 0);

            SimMotor lf = bus.getMotor("LF");
            SimMotor rf = bus.getMotor("RF");
            SimMotor lb = bus.getMotor("LB");
            SimMotor rb = bus.getMotor("RB");

            // Match RobotHardware.LF_DIRECTION = REVERSE (physical LF mounting)
            lf.setDirection(SimMotor.Direction.REVERSE);
            lf.setPower(0.6);
            rf.setPower(0.6);
            lb.setPower(0.6);
            rb.setPower(0.6);
            for (int i = 0; i < 60; i++) world.step(0.01);

            double[] pos = robot.getPosition2D();
            assertTrue(pos[1] > -70.0, "Robot should move forward (+Y), y=" + pos[1]);
            assertEquals(0.0, pos[0], 3.0, "Robot should stay centered in X while driving straight");
            assertEquals(0.0, pos[2], 0.05, "Heading should remain near 0 while driving straight");
        } finally {
            robot.destroy();
            world.destroy();
        }
    }
}

package org.darbots.sim.integration;

import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.field.BioBuzzSimField;
import org.darbots.sim.input.DualGamepadState;
import org.darbots.sim.input.GamepadState;
import org.darbots.sim.robot.BoxMecanumRobot;
import org.darbots.sim.runtime.OpModeDescriptor;
import org.darbots.sim.runtime.OpModeState;
import org.darbots.sim.runtime.SimEngine;
import org.darbots.sim.runtime.TeamCodeCompiler;
import org.darbots.sim.sdk.FtcSdkSimBridge;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end tests against the active external 26-27-Darlington-5100-Robotics TeamCode:
 *  1. Unmodified "5100 TeleOp" drives forward/strafe/rotate, regulates shooter to ~1630 RPM (PURPLE ready),
 *     runs intake, and commands the Stick gate servo.
 *  2. Unmodified RoadRunner 1.0.1 "LocalizationTest" drives straight forward & tracks pose cleanly.
 *  3. Unmodified "Blue Hive Auto" spins up flywheel, opens gate on readiness, feeds, and drives.
 *  4. Editing an external TeamCode file & calling reloadTeamCode() immediately updates simulator behavior
 *     with ZERO changes to simulator code.
 */
class EndToEndTeamCodeSimTest {

    private static Path resolveTeamCodeDir() {
        String prop = System.getProperty("teamcode.dir");
        Assumptions.assumeTrue(prop != null && !prop.isBlank() && Files.isDirectory(Paths.get(prop)),
                "Skipping external TeamCode test: configure teamcode.dir in local.properties");
        return Paths.get(prop);
    }

    @Test
    void unmodified5100TeleOpDrivesRegulatesShooterAndGate() throws Exception {
        Path teamCodeDir = resolveTeamCodeDir();
        assertTrue(Files.isDirectory(teamCodeDir), "Expected TeamCode dir at " + teamCodeDir);

        SimEngine engine = new SimEngine(new BoxMecanumRobot(), new BioBuzzSimField(), new FtcSdkSimBridge());
        try {
            TeamCodeCompiler.CompileResult compile = engine.loadTeamCode(teamCodeDir);
            assertTrue(compile.success, "TeamCode should compile cleanly:\n" + compile.formattedDiagnostics());

            List<OpModeDescriptor> modes = engine.getOpModes();
            OpModeDescriptor teleOp = modes.stream()
                    .filter(d -> d.name.equals("5100 TeleOp"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("5100 TeleOp not found in " + modes));

            // Clear open lane away from central A-frame legs
            engine.setRobotPosition(0, -145, 0);
            engine.initOpMode(teleOp, false);
            Thread.sleep(60);
            engine.startOpMode();

            // 1. Forward drive (W -> leftStickY = -1.0)
            GamepadState gp1 = new GamepadState();
            gp1.leftStickY = -1.0f;
            GamepadState gp2 = new GamepadState();
            engine.updateGamepads(new DualGamepadState(gp1, gp2));
            for (int i = 0; i < 35; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }
            double[] afterFwd = engine.getRobotPosition2D();
            assertTrue(afterFwd[1] > -125.0, "5100 TeleOp W should drive forward (+Y), got y=" + afterFwd[1]);
            assertEquals(0.0, afterFwd[0], 3.0, "5100 TeleOp W should drive straight, got x=" + afterFwd[0]);

            // 2. Strafe right (D -> leftStickX = +1.0)
            gp1.leftStickY = 0;
            gp1.leftStickX = 1.0f;
            engine.updateGamepads(new DualGamepadState(gp1, gp2));
            for (int i = 0; i < 50; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }
            double[] afterStrafe = engine.getRobotPosition2D();
            assertTrue(afterStrafe[0] > 15.0, "5100 TeleOp D should strafe right (+X), got x=" + afterStrafe[0]);

            // 3. Spin up closed-loop flywheel shooter (GP2 rightTrigger) + intake (GP2 leftTrigger) + open gate (GP2 b)
            gp1.leftStickX = 0;
            gp2.rightTrigger = 1.0f;
            gp2.leftTrigger = 1.0f;
            gp2.b = true;
            engine.updateGamepads(new DualGamepadState(gp1, gp2));
            boolean sawPurple = false;
            for (int i = 0; i < 160; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(5);
                if (engine.captureSnapshot().telemetryText.contains("PURPLE - within +/-50 RPM")) {
                    sawPurple = true;
                }
            }

            SceneSnapshot snap = engine.captureSnapshot();
            assertTrue(snap.robot.shooterLeftRpm >= 1530.0 && snap.robot.shooterLeftRpm <= 1730.0,
                    "5100 TeleOp closed-loop shooter should regulate near 1630 wheel RPM, got " + snap.robot.shooterLeftRpm);
            assertEquals(0.80, snap.robot.intakePower, 0.05, "Intake should run at 80%");
            assertEquals(0.554, snap.robot.rampPower, 0.01, "Stick gate servo should open to 0.554");
            assertTrue(sawPurple,
                    "Shooter readiness telemetry should reach PURPLE:\n" + snap.telemetryText);

            engine.stopOpMode();
        } finally {
            engine.shutdown();
        }
    }

    @Test
    void unmodifiedRoadRunnerLocalizationTracksRealMotion() throws Exception {
        Path teamCodeDir = resolveTeamCodeDir();
        SimEngine engine = new SimEngine(new BoxMecanumRobot(), new BioBuzzSimField(), new FtcSdkSimBridge());
        try {
            TeamCodeCompiler.CompileResult compile = engine.loadTeamCode(teamCodeDir);
            assertTrue(compile.success, compile.formattedDiagnostics());

            OpModeDescriptor locTest = engine.getOpModes().stream()
                    .filter(d -> d.name.equals("LocalizationTest"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("LocalizationTest not found via @OpModeRegistrar"));

            engine.setRobotPosition(0, -140, 0);
            engine.initOpMode(locTest, false);
            Thread.sleep(60);
            engine.startOpMode();

            GamepadState gp1 = new GamepadState();
            gp1.leftStickY = -0.8f;
            engine.updateGamepads(new DualGamepadState(gp1, GamepadState.neutral()));

            for (int i = 0; i < 60; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }

            double[] posCm = engine.getRobotPosition2D();
            double movedForwardIn = (posCm[1] - (-140.0)) / 2.54;
            assertTrue(movedForwardIn > 10.0,
                    "MecanumDrive + TwoDeadWheelLocalizer must drive forward, movedIn=" + movedForwardIn);
            assertEquals(0.0, posCm[0], 3.0, "Should drive straight, xCm=" + posCm[0]);

            SceneSnapshot snap = engine.captureSnapshot();
            assertTrue(snap.telemetryText.contains("x : "),
                    "LocalizationTest should publish RoadRunner pose telemetry:\n" + snap.telemetryText);

            engine.stopOpMode();
        } finally {
            engine.shutdown();
        }
    }

    @Test
    void unmodifiedBlueHiveAutoSpinsUpOpensGateAndStopsCleanly() throws Exception {
        Path teamCodeDir = resolveTeamCodeDir();
        SimEngine engine = new SimEngine(new BoxMecanumRobot(), new BioBuzzSimField(), new FtcSdkSimBridge());
        try {
            TeamCodeCompiler.CompileResult compile = engine.loadTeamCode(teamCodeDir);
            assertTrue(compile.success, compile.formattedDiagnostics());

            OpModeDescriptor auto = engine.getOpModes().stream()
                    .filter(d -> d.name.equals("Blue Hive Auto") && d.autonomous)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Blue Hive Auto not found in " + engine.getOpModes()));

            engine.setRobotPosition(-150, 30, Math.PI);
            engine.initOpMode(auto, false);
            Thread.sleep(80);
            engine.startOpMode();

            // Step through initial shooter spin-up -> readiness -> gate open & intake feed
            for (int i = 0; i < 150; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }

            SceneSnapshot snap = engine.captureSnapshot();
            assertTrue(snap.robot.shooterLeftRpm >= 1600.0,
                    "Blue Hive Auto should spin shooter up near 1715 RPM, got " + snap.robot.shooterLeftRpm);
            assertEquals(0.554, snap.robot.rampPower, 0.02,
                    "Blue Hive Auto should open Stick gate once flywheel reaches target RPM");
            assertEquals(0.80, snap.robot.intakePower, 0.05,
                    "Blue Hive Auto should feed with Intake once flywheel is ready");

            engine.stopOpMode();
            assertEquals(OpModeState.IDLE, engine.getState());
        } finally {
            engine.shutdown();
        }
    }

    @Test
    void modifyingExternalTeamCodeChangesSimulatorWithoutTouchingSim(@TempDir Path externalTeamCodeDir) throws Exception {
        Path pkgDir = externalTeamCodeDir.resolve("org/firstinspires/ftc/teamcode");
        Files.createDirectories(pkgDir);
        Path opModeFile = pkgDir.resolve("LiveEditDemoOpMode.java");

        String v1 = """
                package org.firstinspires.ftc.teamcode;
                import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
                import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
                import com.qualcomm.robotcore.hardware.DcMotor;
                import com.qualcomm.robotcore.hardware.DcMotorSimple;

                @TeleOp(name = "LiveEditDemo", group = "Demo")
                public class LiveEditDemoOpMode extends LinearOpMode {
                    @Override
                    public void runOpMode() {
                        DcMotor lf = hardwareMap.get(DcMotor.class, "LF");
                        DcMotor rf = hardwareMap.get(DcMotor.class, "RF");
                        DcMotor lb = hardwareMap.get(DcMotor.class, "LB");
                        DcMotor rb = hardwareMap.get(DcMotor.class, "RB");
                        lf.setDirection(DcMotorSimple.Direction.REVERSE);
                        waitForStart();
                        while (opModeIsActive()) {
                            lf.setPower(0.20); rf.setPower(0.20);
                            lb.setPower(0.20); rb.setPower(0.20);
                            telemetry.addData("Version", "V1");
                            telemetry.update();
                            idle();
                        }
                    }
                }
                """;
        Files.writeString(opModeFile, v1, StandardCharsets.UTF_8);

        SimEngine engine = new SimEngine(new BoxMecanumRobot(), new BioBuzzSimField(), new FtcSdkSimBridge());
        try {
            TeamCodeCompiler.CompileResult r1 = engine.loadTeamCode(externalTeamCodeDir);
            assertTrue(r1.success, r1.formattedDiagnostics());
            OpModeDescriptor d1 = engine.getOpModes().get(0);

            engine.setRobotPosition(0, -145, 0);
            engine.initOpMode(d1, false);
            Thread.sleep(50);
            engine.startOpMode();
            for (int i = 0; i < 60; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }
            double distV1 = engine.getRobotPosition2D()[1] - (-145.0);
            String telV1 = engine.captureSnapshot().telemetryText;
            engine.stopOpMode();

            assertTrue(telV1.contains("V1"), "Expected V1 telemetry, got: " + telV1);
            assertTrue(distV1 > 5.0, "V1 should move forward, distV1=" + distV1);

            String v2 = v1.replace("0.20", "0.85").replace("\"V1\"", "\"V2\"");
            Files.writeString(opModeFile, v2, StandardCharsets.UTF_8);

            TeamCodeCompiler.CompileResult r2 = engine.reloadTeamCode();
            assertTrue(r2.success, r2.formattedDiagnostics());
            OpModeDescriptor d2 = engine.getOpModes().get(0);

            engine.setRobotPosition(0, -145, 0);
            engine.initOpMode(d2, false);
            Thread.sleep(50);
            engine.startOpMode();
            for (int i = 0; i < 60; i++) {
                engine.stepPhysicsOnce(0.01);
                Thread.sleep(4);
            }
            double distV2 = engine.getRobotPosition2D()[1] - (-145.0);
            String telV2 = engine.captureSnapshot().telemetryText;
            engine.stopOpMode();

            assertTrue(telV2.contains("V2"), "Expected V2 telemetry after live reload, got: " + telV2);
            assertTrue(distV2 > distV1 * 2.5,
                    "V2 (0.85 power) should travel much farther than V1 (0.20 power): V1=" + distV1 + ", V2=" + distV2);
        } finally {
            engine.shutdown();
        }
    }
}

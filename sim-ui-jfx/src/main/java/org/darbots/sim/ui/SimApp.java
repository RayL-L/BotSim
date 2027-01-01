package org.darbots.sim.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.darbots.sim.field.BioBuzzSimField;
import org.darbots.sim.robot.BoxMecanumRobot;
import org.darbots.sim.runtime.SimEngine;
import org.darbots.sim.sdk.FtcSdkSimBridge;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Thin JavaFX desktop launcher for the FTC 3D Simulator.
 * Connects {@link SimEngine} (pure headless physics + live TeamCode compiler) to {@link SimWindowController}.
 */
public class SimApp extends Application {

    private SimWindowController controller;

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/sim_window.fxml"));
        Parent root = loader.load();
        controller = loader.getController();

        SimEngine engine = new SimEngine(
                new BoxMecanumRobot(),
                new BioBuzzSimField(),
                new FtcSdkSimBridge()
        );

        Path teamCodeDir = resolveInitialTeamCodeDir();
        controller.attachEngine(engine, teamCodeDir);

        primaryStage.setTitle("FTC 3D Robot Simulator — BIOBUZZ");
        primaryStage.setScene(new Scene(root));
        primaryStage.setResizable(false);
        primaryStage.show();

        if (Boolean.getBoolean("sim.smokeTest")) {
            javafx.application.Platform.runLater(() -> {
                System.out.println("SMOKE_OK opModes=" + engine.getOpModes().size()
                        + " pieces=" + engine.captureSnapshot().pieces.size()
                        + " hives=" + engine.captureSnapshot().hives.size());
                primaryStage.close();
                javafx.application.Platform.exit();
            });
        }
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    private static Path resolveInitialTeamCodeDir() {
        String prop = System.getProperty("teamcode.dir");
        if (prop != null && !prop.isBlank()) {
            Path p = resolveTeamCodeRoot(Paths.get(prop));
            if (Files.isDirectory(p)) return p;
        }
        // Also read local.properties so launching SimLauncher directly from IntelliJ picks up teamcode.dir
        Path localProps = Paths.get("local.properties");
        if (Files.isRegularFile(localProps)) {
            java.util.Properties props = new java.util.Properties();
            try (var in = Files.newInputStream(localProps)) {
                props.load(in);
                String raw = props.getProperty("teamcode.dir");
                if (raw != null && !raw.isBlank()) {
                    Path p = resolveTeamCodeRoot(Paths.get(raw.trim()));
                    if (Files.isDirectory(p)) return p.toAbsolutePath();
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Path resolveTeamCodeRoot(Path base) {
        if (Files.isDirectory(base.resolve("TeamCode/src/main/java"))) {
            return base.resolve("TeamCode/src/main/java");
        }
        if (Files.isDirectory(base.resolve("src/main/java"))) {
            return base.resolve("src/main/java");
        }
        return base;
    }

    public static void main(String[] args) {
        launch(args);
    }
}

package org.darbots.sim.ui;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseDragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;
import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.input.DualGamepadState;
import org.darbots.sim.input.GamepadState;
import org.darbots.sim.runtime.OpModeDescriptor;
import org.darbots.sim.runtime.OpModeState;
import org.darbots.sim.runtime.SimEngine;
import org.darbots.sim.runtime.TeamCodeCompiler;
import org.darbots.sim.ui.render.FieldRenderer3D;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;

/**
 * Thin JavaFX desktop controller: renders {@link SceneSnapshot}s from {@link SimEngine}
 * and dispatches UI/keyboard/gamepad commands. Zero ODE4J or OpMode logic lives here.
 */
public class SimWindowController {

    private static final double SUBSCENE_SIZE = 760.0;
    private static final double CAMERA_DISTANCE = 762.0;

    @FXML private BorderPane borderPane;
    @FXML private Label lblTeamCodePath;
    @FXML private Button btnReloadTeamCode;
    @FXML private Button btnChooseTeamCode;
    @FXML private ComboBox<OpModeDescriptor> cbxOpModes;
    @FXML private Button driverButton;
    @FXML private TextArea txtTelemetry;
    @FXML private Label lblPoseReadout;
    @FXML private Slider sldRandomMotorError;
    @FXML private Slider sldSystematicMotorError;
    @FXML private Slider sldMotorInertia;
    @FXML private GridPane cameraGrid;
    @FXML private Button btnResetField;

    private SimEngine engine;
    private FieldRenderer3D fieldRenderer;
    private SubScene subScene;
    private VirtualGamepadPane virtualGamepad;

    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Rotate cameraElevation = new Rotate(0, Rotate.X_AXIS);
    private final Rotate cameraAzimuth = new Rotate(0, Rotate.Z_AXIS);
    private final Rotate cameraSteerX = new Rotate(0, Rotate.X_AXIS);
    private final Rotate cameraSteerY = new Rotate(0, Rotate.Y_AXIS);
    private boolean topView = true;
    private double dragMouseX, dragMouseY;
    private final PointLight[][] lights = new PointLight[3][3];
    private Button currentCameraButton;

    // Thread-safe key state map (written on FX thread, read on 50 Hz input thread)
    private final ConcurrentHashMap<KeyCode, Boolean> pressedKeys = new ConcurrentHashMap<>();
    private ScheduledExecutorService inputExecutor;
    private AnimationTimer renderTimer;
    private String lastRenderedTelemetry = "";
    private OpModeState lastRenderedState = OpModeState.IDLE;

    public void attachEngine(SimEngine engine, Path initialTeamCodeDir) {
        this.engine = engine;
        setUp3DScene();
        loadVirtualGamepad();
        wireSliders();

        currentCameraButton = findGridButton(cameraGrid, 1, 1);
        if (currentCameraButton != null) {
            currentCameraButton.setStyle("-fx-background-color: lightblue");
        }

        // Load external TeamCode directory immediately on launch
        loadAndPopulateOpModes(initialTeamCodeDir);

        // 50 Hz gamepad + keyboard polling
        inputExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SimInputPoller");
            t.setDaemon(true);
            return t;
        });
        inputExecutor.scheduleAtFixedRate(this::pollInputs, 0, 20, TimeUnit.MILLISECONDS);

        // Smooth JavaFX frame rendering from SimEngine snapshots
        renderTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                renderFrame();
            }
        };
        renderTimer.start();

        Platform.runLater(() -> subScene.requestFocus());
    }

    private void setUp3DScene() {
        fieldRenderer = new FieldRenderer3D();
        Group sceneRoot = fieldRenderer.getRoot();

        subScene = new SubScene(sceneRoot, SUBSCENE_SIZE, SUBSCENE_SIZE, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.LIGHTSKYBLUE);
        subScene.setFocusTraversable(true);

        subScene.setOnMouseClicked(e -> { subScene.requestFocus(); handleSubSceneMouse(e); });
        subScene.setOnMousePressed(e -> { subScene.requestFocus(); handleSubSceneMouse(e); });
        subScene.setOnMouseDragged(this::handleSubSceneMouse);
        subScene.setOnDragDetected(this::handleSubSceneMouse);
        subScene.setOnMouseDragOver(this::handleSubSceneMouse);

        borderPane.setCenter(subScene);

        camera.getTransforms().addAll(
                cameraAzimuth,
                cameraElevation,
                new Rotate(180, Rotate.X_AXIS),
                new Translate(0, 0, -CAMERA_DISTANCE),
                cameraSteerY,
                cameraSteerX
        );
        camera.setFieldOfView(2.0 * Math.atan(SimWorld.FIELD_WIDTH_CM / (2.0 * CAMERA_DISTANCE)) * 180.0 / Math.PI);
        camera.setFarClip(CAMERA_DISTANCE + SimWorld.HALF_FIELD_WIDTH_CM * 1.8);
        camera.setNearClip(CAMERA_DISTANCE - SimWorld.HALF_FIELD_WIDTH_CM * 1.8);

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                PointLight lamp = new PointLight(Color.WHITE);
                lamp.getTransforms().add(new Translate(183 * (j - 1), 183 * (1 - i), 91));
                lamp.setLightOn(false);
                lights[i][j] = lamp;
                sceneRoot.getChildren().add(lamp);
            }
        }
        sceneRoot.getChildren().add(new AmbientLight(Color.WHITE));
        sceneRoot.getChildren().add(camera);
        subScene.setCamera(camera);
    }

    private void loadVirtualGamepad() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/virtual_gamepad.fxml"));
            HBox pad = loader.load();
            virtualGamepad = loader.getController();
            borderPane.setBottom(pad);
        } catch (IOException e) {
            System.err.println("Failed to load virtual gamepad UI: " + e.getMessage());
        }
    }

    private void wireSliders() {
        Runnable apply = () -> {
            if (engine != null) {
                engine.setMotorNoiseAndInertia(
                        sldRandomMotorError.getValue(),
                        sldSystematicMotorError.getValue(),
                        sldMotorInertia.getValue()
                );
            }
        };
        sldRandomMotorError.valueProperty().addListener((o, a, b) -> apply.run());
        sldSystematicMotorError.valueProperty().addListener((o, a, b) -> apply.run());
        sldMotorInertia.valueProperty().addListener((o, a, b) -> apply.run());
    }

    private void loadAndPopulateOpModes(Path dir) {
        String prevSelectedName = cbxOpModes.getValue() != null ? cbxOpModes.getValue().name : null;

        TeamCodeCompiler.CompileResult res = engine.loadTeamCode(dir);
        updateTeamCodeLabel(dir, res.success);

        List<OpModeDescriptor> modes = engine.getOpModes();
        cbxOpModes.setItems(FXCollections.observableArrayList(modes));

        if (!modes.isEmpty()) {
            OpModeDescriptor chosen = null;
            if (prevSelectedName != null) {
                for (OpModeDescriptor d : modes) {
                    if (d.name.equals(prevSelectedName)) { chosen = d; break; }
                }
            }
            if (chosen == null) {
                // Prefer active 26-27 TeleOp ("5100 TeleOp") or ZhangTeleop by default
                for (OpModeDescriptor d : modes) {
                    if ("5100 TeleOp".equalsIgnoreCase(d.name)) { chosen = d; break; }
                }
            }
            if (chosen == null) {
                for (OpModeDescriptor d : modes) {
                    if ("ZhangTeleop".equalsIgnoreCase(d.name)) { chosen = d; break; }
                }
            }
            if (chosen == null) {
                chosen = modes.get(0);
            }
            cbxOpModes.setValue(chosen);
        }
    }

    private void updateTeamCodeLabel(Path dir, boolean success) {
        if (lblTeamCodePath == null) return;
        String text = dir != null ? dir.toAbsolutePath().toString() : "(classpath)";
        lblTeamCodePath.setText(text);
        lblTeamCodePath.setTooltip(new Tooltip(text));
        lblTeamCodePath.setStyle(success ? "-fx-text-fill: #1b5e20;" : "-fx-text-fill: #b71c1c;");
    }

    private void renderFrame() {
        if (engine == null) return;
        SceneSnapshot snap = engine.captureSnapshot();
        fieldRenderer.render(snap);

        if (snap.opModeState != lastRenderedState) {
            lastRenderedState = snap.opModeState;
            syncControlsForState(snap.opModeState);
        }

        if (!snap.telemetryText.equals(lastRenderedTelemetry)) {
            lastRenderedTelemetry = snap.telemetryText;
            txtTelemetry.setText(snap.telemetryText);
        }

        if (snap.robot != null && lblPoseReadout != null) {
            double xIn = snap.robot.pose.x / 2.54;
            double yIn = snap.robot.pose.y / 2.54;
            double deg = Math.toDegrees(snap.robot.pose.yawRadians());
            lblPoseReadout.setText(String.format(
                    "Pose: (%.1f, %.1f) in | %.1f° | Shooter: %.0f RPM",
                    xIn, yIn, deg, snap.robot.shooterLeftRpm));
        }
    }

    private void syncControlsForState(OpModeState state) {
        boolean idle = (state == OpModeState.IDLE);
        cbxOpModes.setDisable(!idle);
        btnReloadTeamCode.setDisable(!idle);
        btnChooseTeamCode.setDisable(!idle);
        btnResetField.setDisable(!idle);
        if (virtualGamepad != null) {
            virtualGamepad.setActive(!idle);
            if (idle) virtualGamepad.reset();
        }
        switch (state) {
            case IDLE:    driverButton.setText("INIT");  break;
            case INIT:    driverButton.setText("START"); break;
            case RUNNING: driverButton.setText("STOP");  break;
        }
    }

    private void pollInputs() {
        if (engine == null) return;
        GamepadState gp1 = GamepadState.neutral();
        GamepadState gp2 = GamepadState.neutral();

        if (virtualGamepad != null) {
            GamepadState pad = virtualGamepad.snapshot();
            if (virtualGamepad.isTargetingGamepad2()) gp2 = pad;
            else gp1 = pad;
        }

        // Keyboard Driver 1 (W/S/A/D drive/strafe, Q/E rotate, R=A, B=emergency stop)
        float ky = 0, kx = 0, kr = 0;
        if (isKeyDown(KeyCode.W))      ky = -1.0f;
        else if (isKeyDown(KeyCode.S)) ky =  1.0f;
        if (isKeyDown(KeyCode.A))      kx = -1.0f;
        else if (isKeyDown(KeyCode.D)) kx =  1.0f;
        if (isKeyDown(KeyCode.Q))      kr = -1.0f;
        else if (isKeyDown(KeyCode.E)) kr =  1.0f;
        if (ky != 0) gp1.leftStickY = ky;
        if (kx != 0) gp1.leftStickX = kx;
        if (kr != 0) gp1.rightStickX = kr;
        if (isKeyDown(KeyCode.R)) gp1.a = true;
        if (isKeyDown(KeyCode.B)) gp1.b = true;

        // Keyboard Driver 2 (matches 5100 TeleOp: Space=RT shooter, I=LT intake, O=LB reverse, G=B open gate, H=Y close gate, Up/Down=RPM)
        if (isKeyDown(KeyCode.SPACE)) gp2.rightTrigger = 1.0f;
        if (isKeyDown(KeyCode.I))     gp2.leftTrigger = 1.0f;
        if (isKeyDown(KeyCode.O))     gp2.leftBumper = true;
        if (isKeyDown(KeyCode.G))     gp2.b = true;
        if (isKeyDown(KeyCode.H))     gp2.y = true;
        if (isKeyDown(KeyCode.UP))    gp2.dpadUp = true;
        if (isKeyDown(KeyCode.DOWN))  gp2.dpadDown = true;
        if (isKeyDown(KeyCode.LEFT))  gp2.dpadLeft = true;
        if (isKeyDown(KeyCode.RIGHT)) gp2.dpadRight = true;

        engine.updateGamepads(new DualGamepadState(gp1, gp2));
    }

    private boolean isKeyDown(KeyCode code) {
        return Boolean.TRUE.equals(pressedKeys.get(code));
    }

    @FXML
    private void handleKeyEvents(KeyEvent e) {
        if (e.getEventType() == KeyEvent.KEY_PRESSED) {
            pressedKeys.put(e.getCode(), true);
        } else if (e.getEventType() == KeyEvent.KEY_RELEASED) {
            pressedKeys.put(e.getCode(), false);
        }
    }

    @FXML
    private void handleDriverButtonAction(ActionEvent event) {
        if (engine == null) return;
        OpModeState st = engine.getState();
        if (st == OpModeState.IDLE) {
            OpModeDescriptor selected = cbxOpModes.getValue();
            if (selected == null) return;
            engine.initOpMode(selected, true);
            subScene.requestFocus();
        } else if (st == OpModeState.INIT) {
            engine.startOpMode();
            subScene.requestFocus();
        } else {
            engine.stopOpMode();
        }
    }

    @FXML
    private void handleReloadTeamCode(ActionEvent event) {
        if (engine == null || engine.getState() != OpModeState.IDLE) return;
        loadAndPopulateOpModes(engine.getTeamCodeDir());
        subScene.requestFocus();
    }

    @FXML
    private void handleChooseTeamCodeDir(ActionEvent event) {
        if (engine == null || engine.getState() != OpModeState.IDLE) return;
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select FTC Project Root or TeamCode/src/main/java");
        Path current = engine.getTeamCodeDir();
        if (current != null && Files.isDirectory(current)) {
            chooser.setInitialDirectory(current.toFile());
        }
        Window win = borderPane.getScene() != null ? borderPane.getScene().getWindow() : null;
        File picked = chooser.showDialog(win);
        if (picked != null) {
            Path resolved = resolveTeamCodeDir(picked.toPath());
            loadAndPopulateOpModes(resolved);
        }
        subScene.requestFocus();
    }

    private static Path resolveTeamCodeDir(Path picked) {
        Path p1 = picked.resolve("TeamCode/src/main/java");
        if (Files.isDirectory(p1)) return p1;
        Path p2 = picked.resolve("src/main/java");
        if (Files.isDirectory(p2)) return p2;
        return picked;
    }

    @FXML
    private void handleResetFieldAction(ActionEvent event) {
        if (engine == null || engine.getState() != OpModeState.IDLE) return;
        engine.resetField();
        subScene.requestFocus();
    }

    @FXML
    private void handleLightButtonAction(ActionEvent event) {
        Button src = (Button) event.getSource();
        int row = GridPane.getRowIndex(src);
        int col = GridPane.getColumnIndex(src);
        PointLight lamp = lights[row][col];
        boolean next = !lamp.isLightOn();
        lamp.setLightOn(next);
        src.setStyle(next ? "-fx-background-color: white" : "-fx-background-color: darkgray");
    }

    @FXML
    private void handleCameraButtonAction(ActionEvent event) {
        Button src = (Button) event.getSource();
        int row = GridPane.getRowIndex(src);
        int col = GridPane.getColumnIndex(src);
        cameraSteerX.setAngle(0);
        cameraSteerY.setAngle(0);
        double baseFov = 2.0 * Math.atan(SimWorld.FIELD_WIDTH_CM / (2.0 * CAMERA_DISTANCE)) * 180.0 / Math.PI;
        if (row == 1 && col == 1) {
            topView = true;
            cameraElevation.setAngle(0);
            cameraAzimuth.setAngle(0);
            camera.setFieldOfView(baseFov);
        } else {
            topView = false;
            cameraElevation.setAngle(60);
            cameraAzimuth.setAngle(Math.atan2(col - 1, row - 1) * 180.0 / Math.PI);
            camera.setFieldOfView(baseFov * ((row == 1 || col == 1) ? 1.3 : 1.4));
        }
        if (currentCameraButton != null && currentCameraButton != src) {
            currentCameraButton.setStyle("-fx-background-color: darkgray");
        }
        currentCameraButton = src;
        currentCameraButton.setStyle("-fx-background-color: lightblue");
        subScene.requestFocus();
    }

    private void handleSubSceneMouse(MouseEvent event) {
        if (topView) {
            if (engine != null && engine.getState() == OpModeState.IDLE
                    && (event.getEventType() == MouseEvent.MOUSE_PRESSED
                        || event.getEventType() == MouseEvent.MOUSE_DRAGGED)) {
                double[] pos = engine.getRobotPosition2D();
                double fw = SimWorld.FIELD_WIDTH_CM;
                double clickX = (event.getX() - SUBSCENE_SIZE / 2.0) * fw / SUBSCENE_SIZE;
                double clickY = (SUBSCENE_SIZE / 2.0 - event.getY()) * fw / SUBSCENE_SIZE;
                if (event.getButton() == MouseButton.PRIMARY) {
                    engine.setRobotPosition(clickX, clickY, pos[2]);
                } else if (event.getButton() == MouseButton.SECONDARY) {
                    double rad = Math.atan2(clickY - pos[1], clickX - pos[0]) - Math.PI / 2.0;
                    engine.setRobotPosition(pos[0], pos[1], rad);
                }
            }
        } else if (event.getEventType() == MouseDragEvent.DRAG_DETECTED) {
            dragMouseX = event.getSceneX();
            dragMouseY = event.getSceneY();
            subScene.startFullDrag();
            if (currentCameraButton != null) currentCameraButton.setStyle("-fx-background-color: darkgray");
        } else if (event.getEventType() == MouseDragEvent.MOUSE_DRAG_OVER) {
            double dx = (event.getSceneX() - dragMouseX) / subScene.getWidth();
            double dy = (event.getSceneY() - dragMouseY) / subScene.getHeight();
            dragMouseX = event.getSceneX();
            dragMouseY = event.getSceneY();
            if (event.isPrimaryButtonDown()) {
                if (!event.isAltDown()) {
                    cameraElevation.setAngle(Math.min(80, Math.max(0, cameraElevation.getAngle() - dy * 90.0)));
                    cameraAzimuth.setAngle(cameraAzimuth.getAngle() - dx * 90.0);
                } else {
                    camera.setFieldOfView(Math.min(90, Math.max(10, camera.getFieldOfView() - dy * 90.0)));
                }
            } else {
                cameraSteerX.setAngle(Math.min(20, Math.max(-20, cameraSteerX.getAngle() + dy * 45.0)));
                cameraSteerY.setAngle(Math.min(20, Math.max(-20, cameraSteerY.getAngle() - dx * 45.0)));
            }
        }
        event.consume();
    }

    private static Button findGridButton(GridPane grid, int row, int col) {
        if (grid == null) return null;
        for (Node n : grid.getChildren()) {
            Integer r = GridPane.getRowIndex(n);
            Integer c = GridPane.getColumnIndex(n);
            if (r != null && c != null && r == row && c == col && n instanceof Button) {
                return (Button) n;
            }
        }
        return null;
    }

    public void shutdown() {
        if (renderTimer != null) renderTimer.stop();
        if (inputExecutor != null) inputExecutor.shutdownNow();
        if (engine != null) engine.shutdown();
    }
}

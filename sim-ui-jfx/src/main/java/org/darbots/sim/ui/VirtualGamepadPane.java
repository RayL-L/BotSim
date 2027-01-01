package org.darbots.sim.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import org.darbots.sim.input.GamepadState;

/**
 * On-screen virtual gamepad supporting toggling between Driver 1 (GP1) and Driver 2 (GP2).
 */
public class VirtualGamepadPane {

    @FXML private StackPane joyStickLeftPane;
    @FXML private StackPane joyStickRightPane;
    @FXML private Circle joyStickLeftHandle;
    @FXML private Circle joyStickRightHandle;
    @FXML private Button btnX, btnY, btnA, btnB;
    @FXML private Button btnDU, btnDL, btnDR, btnDD;
    @FXML private Button btnLB, btnRB;
    @FXML private Slider sldLeft, sldRight;
    @FXML private ToggleButton toggleGp2;

    private volatile boolean active = false;
    private volatile boolean targetGamepad2 = false;

    private volatile float leftStickX, leftStickY, rightStickX, rightStickY;
    private volatile float leftTrigger, rightTrigger;
    private volatile boolean xPressed, yPressed, aPressed, bPressed;
    private volatile boolean dUp, dDown, dLeft, dRight;
    private volatile boolean lbPressed, rbPressed;

    public void initialize() {
        sldLeft.valueProperty().addListener((obs, o, n) -> leftTrigger = n.floatValue());
        sldRight.valueProperty().addListener((obs, o, n) -> rightTrigger = n.floatValue());
        if (toggleGp2 != null) {
            toggleGp2.selectedProperty().addListener((obs, o, n) -> {
                targetGamepad2 = Boolean.TRUE.equals(n);
                toggleGp2.setText(targetGamepad2 ? "Target: GP2" : "Target: GP1");
            });
        }
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isTargetingGamepad2() {
        return targetGamepad2;
    }

    @FXML
    private void handleJoystickMouseEvent(MouseEvent e) {
        if (!active) return;
        if (e.getEventType() == MouseEvent.MOUSE_DRAGGED || e.getEventType() == MouseEvent.MOUSE_PRESSED) {
            float x = (float) Math.max(10, Math.min(110, e.getX()));
            float y = (float) Math.max(10, Math.min(110, e.getY()));
            if (e.getSource() == joyStickLeftPane) {
                joyStickLeftHandle.setTranslateX(x - 10);
                joyStickLeftHandle.setTranslateY(y - 10);
                leftStickX = (x - 60.0f) / 50.0f;
                leftStickY = (y - 60.0f) / 50.0f;
            } else if (e.getSource() == joyStickRightPane) {
                joyStickRightHandle.setTranslateX(x - 10);
                joyStickRightHandle.setTranslateY(y - 10);
                rightStickX = (x - 60.0f) / 50.0f;
                rightStickY = (y - 60.0f) / 50.0f;
            }
        } else if (e.getEventType() == MouseEvent.MOUSE_RELEASED) {
            // Snap back on release unless Shift is held
            if (!e.isShiftDown()) {
                if (e.getSource() == joyStickLeftPane) {
                    joyStickLeftHandle.setTranslateX(50);
                    joyStickLeftHandle.setTranslateY(50);
                    leftStickX = 0;
                    leftStickY = 0;
                } else if (e.getSource() == joyStickRightPane) {
                    joyStickRightHandle.setTranslateX(50);
                    joyStickRightHandle.setTranslateY(50);
                    rightStickX = 0;
                    rightStickY = 0;
                }
            }
        }
    }

    @FXML
    private void handleTriggerMouseEvent(MouseEvent e) {
        if (e.getEventType() == MouseEvent.MOUSE_RELEASED && !e.isShiftDown()) {
            ((Slider) e.getSource()).setValue(0);
        }
    }

    @FXML
    private void handleGamePadButtonMouseEvent(MouseEvent e) {
        if (!active) return;
        Button btn = (Button) e.getSource();
        boolean pressed;
        if (e.getEventType() == MouseEvent.MOUSE_PRESSED) pressed = true;
        else if (e.getEventType() == MouseEvent.MOUSE_RELEASED || e.getEventType() == MouseEvent.MOUSE_EXITED) pressed = false;
        else return;

        if (btn == btnX) xPressed = pressed;
        else if (btn == btnY) yPressed = pressed;
        else if (btn == btnA) aPressed = pressed;
        else if (btn == btnB) bPressed = pressed;
        else if (btn == btnDU) dUp = pressed;
        else if (btn == btnDL) dLeft = pressed;
        else if (btn == btnDR) dRight = pressed;
        else if (btn == btnDD) dDown = pressed;
        else if (btn == btnLB) lbPressed = pressed;
        else if (btn == btnRB) rbPressed = pressed;
    }

    public void reset() {
        leftStickX = leftStickY = rightStickX = rightStickY = 0;
        leftTrigger = rightTrigger = 0;
        xPressed = yPressed = aPressed = bPressed = false;
        dUp = dDown = dLeft = dRight = false;
        lbPressed = rbPressed = false;
        sldLeft.setValue(0);
        sldRight.setValue(0);
        joyStickLeftHandle.setTranslateX(50);
        joyStickLeftHandle.setTranslateY(50);
        joyStickRightHandle.setTranslateX(50);
        joyStickRightHandle.setTranslateY(50);
    }

    public GamepadState snapshot() {
        GamepadState s = new GamepadState();
        s.leftStickX = leftStickX;
        s.leftStickY = leftStickY;
        s.rightStickX = rightStickX;
        s.rightStickY = rightStickY;
        s.leftTrigger = leftTrigger;
        s.rightTrigger = rightTrigger;
        s.a = aPressed;
        s.b = bPressed;
        s.x = xPressed;
        s.y = yPressed;
        s.dpadUp = dUp;
        s.dpadDown = dDown;
        s.dpadLeft = dLeft;
        s.dpadRight = dRight;
        s.leftBumper = lbPressed;
        s.rightBumper = rbPressed;
        return s;
    }
}

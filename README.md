# FTC 3D Robot Simulator

A desktop 3D physics simulator for FTC robotics built so you can **program your real FTC Android Studio `TeamCode` once** and run the exact same unmodified files both in this simulator and on a real REV Control Hub.

## Architecture

```text
  Your Real FTC TeamCode (external repo — unchanged!)
           │                                │
    (Android Studio)                 (Gradle / Live Reload)
           ▼                                ▼
  [ REV Control Hub ]             :teamcode-bridge  ──▶  :ftc-sdk-sim
                                  (zero-copy mount)      (drop-in FTC SDK runtime)
                                                                │ SimHAL
                                                                ▼
                                                         :sim-core (pure Java, headless)
                                                          • ODE4J 400 Hz physics
                                                          • BoxMecanumRobot & RobotSpec
                                                          • Official 2026-2027 BIOBUZZ field
                                                          • Live TeamCodeCompiler
                                                                │ SceneSnapshot
                                                                ▼
                                                         :sim-ui-jfx (thin JavaFX 3D viewer)
```

## Quick Start

1. **Point to your real FTC `TeamCode` folder:**
   Copy `local.properties.example` to `local.properties` and set:
   ```properties
   teamcode.dir=/path/to/your/FtcRobotController/TeamCode/src/main/java
   ```
   You can also pick a folder directly inside the simulator UI (**Change Folder...**).

2. **Launch the 3D simulator:**
   ```bash
   ./gradlew :sim-ui-jfx:run
   ```

3. **Edit your `TeamCode` live without touching simulator code:**
   Save changes in your `TeamCode` `.java` files, then click **Reload TeamCode** inside the simulator (or restart) to immediately run your updated OpModes.

4. **Run automated headless physics & TeamCode integration tests:**
   ```bash
   ./gradlew test
   ```

## Controls

- **Top View (before INIT):** Left-click places the robot; right-click orients it.
- **3D Views:** Drag to orbit; `Alt + Drag` to zoom; right-drag to pan.
- **Driver 1 (Keyboard):** `W/S` forward/back, `A/D` strafe, `Q/E` rotate, `R` reverse toggle (`gamepad1.a` / `cross`).
- **Driver 2 (Keyboard):** `Space` shooter toggle (`right_bumper`), `I` intake (`right_trigger`), `O` ramp (`left_bumper`), `F` far/close (`x`/`square`), Arrow keys (`dpad`).
- **On-Screen Gamepad:** Supports toggling between **Target: GP1** and **Target: GP2**.

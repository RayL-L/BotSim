package org.darbots.sim.ui;

/**
 * Plain non-Application entry point so IntelliJ IDEA's green Run arrow launches JavaFX 21
 * directly without requiring manual --module-path VM options.
 */
public final class SimLauncher {
    private SimLauncher() {}

    public static void main(String[] args) {
        SimApp.main(args);
    }
}

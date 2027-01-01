package org.darbots.sim.ui;

import javafx.scene.shape.TriangleMesh;
import org.darbots.sim.ui.render.ObjMeshLoader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all BIOBUZZ 3D meshes and FXML UI resources are properly bundled in :sim-ui-jfx.
 */
class SimUiResourcesTest {

    @Test
    void bioBuzzMeshesAndFxmlResourcesExistAndParse() {
        String[] meshes = {"/meshes/frame.obj", "/meshes/flower.obj", "/meshes/hive_red.obj", "/meshes/hive_blue.obj"};
        for (String path : meshes) {
            TriangleMesh mesh = ObjMeshLoader.loadResource(path);
            assertNotNull(mesh, "Mesh failed to load: " + path);
            assertTrue(mesh.getPoints().size() > 0, "Empty points in " + path);
            assertTrue(mesh.getFaces().size() > 0, "Empty faces in " + path);
        }

        assertNotNull(getClass().getResource("/ui/sim_window.fxml"), "sim_window.fxml missing");
        assertNotNull(getClass().getResource("/ui/virtual_gamepad.fxml"), "virtual_gamepad.fxml missing");
    }
}

package org.darbots.sim.field;

import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.ode4j.ode.DContactBuffer;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DJointGroup;

import java.util.List;

/**
 * Pure headless FTC field interface (no UI/JavaFX references).
 */
public interface SimField {
    String getName();
    void setup(SimWorld world);
    void reset();
    default void preStep(double dtSeconds) {}
    void handleContacts(int numContacts, DGeom o1, DGeom o2, DContactBuffer contacts, DJointGroup contactGroup);
    List<SceneSnapshot.PieceSnapshot> getPieceSnapshots();
    List<SceneSnapshot.HiveSnapshot> getHiveSnapshots();
}

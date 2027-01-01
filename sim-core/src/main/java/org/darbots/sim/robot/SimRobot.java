package org.darbots.sim.robot;

import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.hal.SimHardwareBus;
import org.ode4j.ode.DContactBuffer;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DJointGroup;
import org.ode4j.ode.DSpace;

/**
 * Pure headless robot model interface. Implementations bind ODE4J physics bodies/mechanisms
 * to named devices in {@link SimHardwareBus}.
 */
public interface SimRobot {
    String getName();
    void init(SimWorld world, SimHardwareBus bus);
    DSpace getBotSpace();
    void updateSensors();
    void updateActuators(double dtSeconds);
    void postStepFeedback(double dtSeconds);
    void setPosition(double xCm, double yCm, double headingRad);
    double[] getPosition2D();
    void powerDownAndReset();
    void handleContacts(int numContacts, DGeom o1, DGeom o2, DContactBuffer contacts, DJointGroup contactGroup);
    SceneSnapshot.RobotSnapshot getSnapshot();
    void destroy();
}

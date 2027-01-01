package org.darbots.sim.engine;

import org.darbots.sim.field.SimField;
import org.darbots.sim.robot.SimRobot;
import org.ode4j.ode.*;

import static org.ode4j.ode.OdeConstants.*;

/**
 * Pure headless ODE4J physics world.
 * Units: centimeters, grams, seconds; +Z is up; field is 365.76 cm square centered at origin.
 * Uses HashSpace broadphase and sub-stepping (default 4 x 2.5 ms per 10 ms tick) to prevent
 * fast-moving game pieces from tunneling through thin hive walls.
 */
public class SimWorld {

    public static final double FIELD_WIDTH_CM = 365.76; // 12 ft = 144 in
    public static final double HALF_FIELD_WIDTH_CM = FIELD_WIDTH_CM / 2.0;
    public static final double GRAVITY_CM_S2 = -980.0;
    public static final int DEFAULT_SUBSTEPS = 4;

    private static volatile boolean odeInitialized = false;

    private final DWorld world;
    private final DSpace space;
    private final DJointGroup contactGroup;

    private SimField field;
    private SimRobot robot;
    private double simTimeSec = 0.0;

    private final DGeom.DNearCallback nearCallback = (data, o1, o2) -> handleNearCollision(data, o1, o2);

    public SimWorld() {
        ensureOdeInitialized();
        this.world = OdeHelper.createWorld();
        DHashSpace hashSpace = OdeHelper.createHashSpace();
        hashSpace.setLevels(-2, 9);
        this.space = hashSpace;
        this.contactGroup = OdeHelper.createJointGroup();

        world.setGravity(0, 0, GRAVITY_CM_S2);
        world.setQuickStepNumIterations(16);
        world.setERP(0.8);
        world.setContactSurfaceLayer(0.01);
        world.setLinearDamping(0.001);
        world.setAngularDamping(0.01);
        world.setAutoDisableFlag(true);
        world.setAutoDisableLinearThreshold(1.0);
        world.setAutoDisableAngularThreshold(0.01);
        world.setAutoDisableSteps(10);
        world.setAutoDisableTime(0);
        world.setAutoDisableAverageSamplesCount(5);
    }

    private static synchronized void ensureOdeInitialized() {
        if (!odeInitialized) {
            OdeHelper.initODE2(0);
            odeInitialized = true;
        }
    }

    public DWorld getWorld() {
        return world;
    }

    public DSpace getSpace() {
        return space;
    }

    public synchronized void attachField(SimField field) {
        this.field = field;
        field.setup(this);
    }

    public synchronized void attachRobot(SimRobot robot) {
        this.robot = robot;
    }

    public SimField getField() {
        return field;
    }

    public SimRobot getRobot() {
        return robot;
    }

    public synchronized double getSimTimeSec() {
        return simTimeSec;
    }

    public synchronized void resetTime() {
        simTimeSec = 0.0;
    }

    /**
     * Advances the physics simulation by {@code dtSeconds}, divided into {@code substeps}
     * ODE integration steps for stability and anti-tunneling.
     */
    public synchronized void step(double dtSeconds, int substeps) {
        int steps = Math.max(1, substeps);
        double subDt = dtSeconds / steps;

        for (int s = 0; s < steps; s++) {
            if (robot != null) {
                robot.updateSensors();
                robot.updateActuators(subDt);
            }
            if (field != null) {
                field.preStep(subDt);
            }

            space.collide(null, nearCallback);
            world.quickStep(subDt);
            contactGroup.empty();

            if (robot != null) {
                robot.postStepFeedback(subDt);
            }
            simTimeSec += subDt;
        }
    }

    public synchronized void step(double dtSeconds) {
        step(dtSeconds, DEFAULT_SUBSTEPS);
    }

    private void handleNearCollision(Object data, DGeom o1, DGeom o2) {
        if (o1 == null || o2 == null) return;

        if (o1 instanceof DSpace || o2 instanceof DSpace) {
            OdeHelper.spaceCollide2(o1, o2, data, nearCallback);
            return;
        }

        // Skip static-static collisions
        if (o1.getBody() == null && o2.getBody() == null) {
            return;
        }

        final int maxContacts = 32;
        DContactBuffer contacts = new DContactBuffer(maxContacts);
        int n;
        try {
            n = OdeHelper.collide(o1, o2, maxContacts, contacts.getGeomBuffer());
        } catch (RuntimeException e) {
            n = 0;
        }
        if (n == 0) return;

        if (robot != null && (o1.getSpace() == robot.getBotSpace() || o2.getSpace() == robot.getBotSpace())) {
            robot.handleContacts(n, o1, o2, contacts, contactGroup);
        } else if (field != null && (((o1.getCategoryBits() & CollisionBits.FIELD_MASK) != 0)
                || ((o2.getCategoryBits() & CollisionBits.FIELD_MASK) != 0))) {
            field.handleContacts(n, o1, o2, contacts, contactGroup);
        } else {
            for (int i = 0; i < n; i++) {
                DContact contact = contacts.get(i);
                contact.surface.mode = dContactSoftERP | dContactSoftCFM | dContactApprox1 | dContactBounce;
                contact.surface.bounce = 0.5;
                contact.surface.bounce_vel = 2.0;
                contact.surface.mu = 0.5;
                contact.surface.soft_cfm = 1e-8;
                contact.surface.soft_erp = 0.4;
                DJoint c = OdeHelper.createContactJoint(world, contactGroup, contact);
                c.attach(contact.geom.g1.getBody(), contact.geom.g2.getBody());
            }
        }
    }

    public synchronized void destroy() {
        contactGroup.destroy();
        space.destroy();
        world.destroy();
    }
}

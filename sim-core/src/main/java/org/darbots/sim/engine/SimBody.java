package org.darbots.sim.engine;

import org.ode4j.math.DMatrix3;
import org.ode4j.math.DMatrix3C;
import org.ode4j.math.DVector3;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure headless ODE4J rigid-body wrapper (zero JavaFX / UI references).
 */
public class SimBody {

    private final String id;
    private final DBody body;
    private final DSpace space;
    private final List<DGeom> geoms = new ArrayList<>();

    public SimBody(String id, DWorld world, DSpace space) {
        this.id = id;
        this.body = OdeHelper.createBody(world);
        this.space = space;
    }

    public String getId() {
        return id;
    }

    public DBody getBody() {
        return body;
    }

    public DSpace getSpace() {
        return space;
    }

    public List<DGeom> getGeoms() {
        return Collections.unmodifiableList(geoms);
    }

    public void setMass(DMass mass) {
        body.setMass(mass);
    }

    public void setAutoDisableFlag(boolean enable) {
        body.setAutoDisableFlag(enable);
    }

    public void setLinearDamping(double scale) {
        body.setLinearDamping(scale);
    }

    public void setAngularDamping(double scale) {
        body.setAngularDamping(scale);
    }

    public DGeom addGeom(DGeom geom, double offsetX, double offsetY, double offsetZ) {
        geom.setBody(body);
        if (space != null && geom.getSpace() == null) {
            space.add(geom);
        }
        if (offsetX != 0 || offsetY != 0 || offsetZ != 0) {
            geom.setOffsetPosition(offsetX, offsetY, offsetZ);
        }
        geoms.add(geom);
        return geom;
    }

    public DBox addBox(double lx, double ly, double lz, double offsetX, double offsetY, double offsetZ) {
        DBox box = OdeHelper.createBox(lx, ly, lz);
        addGeom(box, offsetX, offsetY, offsetZ);
        return box;
    }

    public DSphere addSphere(double radius) {
        DSphere sphere = OdeHelper.createSphere(radius);
        addGeom(sphere, 0, 0, 0);
        return sphere;
    }

    public DCylinder addCylinder(double radius, double length) {
        DCylinder cyl = OdeHelper.createCylinder(radius, length);
        addGeom(cyl, 0, 0, 0);
        return cyl;
    }

    public void setCategoryBits(long bits) {
        for (DGeom g : geoms) {
            g.setCategoryBits(bits);
        }
    }

    public void setCollideBits(long bits) {
        for (DGeom g : geoms) {
            g.setCollideBits(bits);
        }
    }

    public void setPosition(double x, double y, double z) {
        body.setPosition(x, y, z);
    }

    public void setIdentityRotation() {
        DMatrix3 id = new DMatrix3();
        id.setIdentity();
        body.setRotation(id);
    }

    public void setRotationZ(double radians) {
        DMatrix3 rot = new DMatrix3();
        DRotation.dRFromAxisAndAngle(rot, 0, 0, 1, radians);
        body.setRotation(rot);
    }

    public void setLinearVel(double vx, double vy, double vz) {
        body.setLinearVel(vx, vy, vz);
    }

    public void setAngularVel(double wx, double wy, double wz) {
        body.setAngularVel(wx, wy, wz);
    }

    public DVector3C getPosition() {
        return body.getPosition();
    }

    public DMatrix3C getRotation() {
        return body.getRotation();
    }

    public DVector3C getLinearVel() {
        return body.getLinearVel();
    }

    public DVector3C getAngularVel() {
        return body.getAngularVel();
    }

    public void addForce(DVector3C force) {
        body.addForce(force);
    }

    public void addTorque(DVector3C torque) {
        body.addTorque(torque);
    }

    public void enable() {
        body.enable();
    }

    public Pose3d getPose() {
        return Pose3d.fromOdeBody(body);
    }

    public void destroy() {
        for (DGeom g : geoms) {
            if (g.getSpace() != null) {
                g.getSpace().remove(g);
            }
            g.destroy();
        }
        geoms.clear();
        int numJoints = body.getNumJoints();
        List<DJoint> joints = new ArrayList<>(numJoints);
        for (int i = 0; i < numJoints; i++) {
            joints.add(body.getJoint(i));
        }
        for (DJoint j : joints) {
            j.destroy();
        }
        body.destroy();
    }
}

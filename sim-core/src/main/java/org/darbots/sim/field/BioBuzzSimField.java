package org.darbots.sim.field;

import org.darbots.sim.engine.CollisionBits;
import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimBody;
import org.darbots.sim.engine.SimWorld;
import org.ode4j.ode.*;

import java.util.ArrayList;
import java.util.List;

import static org.ode4j.ode.OdeConstants.*;

/**
 * Official 2026-2027 BIOBUZZ season field physics (pure headless ODE4J).
 *
 * Preserves the exact season layout and calibrations:
 *  - 365.76 cm (6x6 24 in. tile) floor & perimeter walls
 *  - Central A-frame legs (open center so the robot can drive through)
 *  - 4 pinwheel Flowers at (+/-174.7, +/-59.4) & (-/+59.4, +/-174.7) with 16 staged Pollen
 *  - 8 Garden Pollen (Red A1, Blue F6) + 8 Alliance Tray Pollen + 10 Alliance Tray Nectar
 *  - Red & Blue hinged tipping Hives at z = 109 cm (HIVE_HOLD_TORQUE = 8.0e6) with 3 staged Nectar each
 */
public class BioBuzzSimField implements SimField {

    public static final double TILE_CM = 60.96;

    public static final double POLLEN_R = 3.81;
    public static final double POLLEN_MASS = 40.0;
    public static final double NECTAR_R = 3.0;
    public static final double NECTAR_LEN = 6.0;
    public static final double NECTAR_MASS = 50.0;

    public static final double[][] FLOWER_POS = {
            {174.7, 59.4}, {-174.7, -59.4}, {-59.4, 174.7}, {59.4, -174.7}
    };
    private static final double FRAME_COLLIDE_H = 105.0;

    // Hive seesaw parameters (pivots about X axle at z = 109 cm)
    public static final double HIVE_PIVOT_Z = 109.0;
    private static final double HIVE_MASS = 600.0;
    private static final double HIVE_FLIP = 0.72;
    // Calibrated for 400 Hz substepped ODE4J:
    // 3 Nectar = 4.41e6, 3 Nectar + 2 Pollen = 6.76e6 (holds), 3 Nectar + 3 Pollen = 7.94e6 (tips).
    public static final double HIVE_HOLD_TORQUE = 7.1e6;
    private static final double CELL_Y = 30.0, CELL_UP_Z = 22.9, CELL_DN_Z = -11.9, CELL_X = 32.0;

    private static final int COLOR_POLLEN = 0xFFF0BE28; // rgb(240, 190, 40)
    private static final int COLOR_RED    = 0xFFC83232; // rgb(200, 50, 50)
    private static final int COLOR_BLUE   = 0xFF3C5AD2; // rgb(60, 90, 210)

    private static final class GamePiece {
        final String id;
        final SceneSnapshot.PieceKind kind;
        final double radius;
        final double length;
        final int argb;
        final SimBody body;
        final double spawnX, spawnY, spawnZ;

        GamePiece(String id, SceneSnapshot.PieceKind kind, double radius, double length, int argb,
                  SimBody body, double sx, double sy, double sz) {
            this.id = id;
            this.kind = kind;
            this.radius = radius;
            this.length = length;
            this.argb = argb;
            this.body = body;
            this.spawnX = sx;
            this.spawnY = sy;
            this.spawnZ = sz;
        }
    }

    private static final class HiveRecord {
        final String id;
        final boolean red;
        final SimBody body;

        HiveRecord(String id, boolean red, SimBody body) {
            this.id = id;
            this.red = red;
            this.body = body;
        }
    }

    private SimWorld simWorld;
    private final List<GamePiece> pieces = new ArrayList<>();
    private final List<HiveRecord> hives = new ArrayList<>();
    private int pieceSeq = 0;

    @Override
    public String getName() {
        return "2026-2027 BIOBUZZ";
    }

    @Override
    public void setup(SimWorld simWorld) {
        this.simWorld = simWorld;
        buildFloorAndWalls();
        buildFrameCollision();
        buildHives();
        buildFlowers();
        buildGardenPollen();
        buildAllianceTrays();
    }

    private void buildFloorAndWalls() {
        DSpace space = simWorld.getSpace();
        double half = SimWorld.HALF_FIELD_WIDTH_CM;

        DPlane floor = OdeHelper.createPlane(space, 0, 0, 1, 0);
        floor.setData("Field Plane");
        floor.setCategoryBits(CollisionBits.FLOOR);

        // 4 perimeter wall boxes with inner faces at +/- half
        double wallThick = 4.0;
        double wallHeight = 30.0;
        double wallSpan = SimWorld.FIELD_WIDTH_CM + wallThick * 2.0;

        addStaticWall(space, wallSpan, wallThick, wallHeight, 0, half + wallThick / 2.0, wallHeight / 2.0);
        addStaticWall(space, wallSpan, wallThick, wallHeight, 0, -half - wallThick / 2.0, wallHeight / 2.0);
        addStaticWall(space, wallThick, wallSpan, wallHeight, -half - wallThick / 2.0, 0, wallHeight / 2.0);
        addStaticWall(space, wallThick, wallSpan, wallHeight, half + wallThick / 2.0, 0, wallHeight / 2.0);
    }

    private void addStaticWall(DSpace space, double lx, double ly, double lz, double x, double y, double z) {
        DBox wall = OdeHelper.createBox(lx, ly, lz);
        space.add(wall);
        wall.setPosition(x, y, z);
        wall.setCategoryBits(CollisionBits.WALLS);
        wall.setData("Field Wall");
    }

    private void buildFrameCollision() {
        DSpace space = simWorld.getSpace();
        double[][] legs = {{46.5, 24.75}, {46.5, -24.75}, {-46.5, 24.75}, {-46.5, -24.75}};
        for (double[] leg : legs) {
            DBox box = OdeHelper.createBox(31, 49.5, FRAME_COLLIDE_H);
            space.add(box);
            box.setPosition(leg[0], leg[1], FRAME_COLLIDE_H / 2.0);
            box.setCategoryBits(CollisionBits.STRUCTURE);
            box.setCollideBits(CollisionBits.GAME_PIECE | CollisionBits.BOT);
            box.setData("Frame Leg");
        }
    }

    private void buildHives() {
        buildHive("hive_red", true, COLOR_RED);
        buildHive("hive_blue", false, COLOR_BLUE);
    }

    private void buildHive(String id, boolean red, int nectarColor) {
        DWorld world = simWorld.getWorld();
        DSpace space = simWorld.getSpace();

        SimBody hive = new SimBody(id, world, space);
        DMass mass = OdeHelper.createMass();
        mass.setBoxTotal(HIVE_MASS, 60, 120, 60); // COM at pivot
        hive.setMass(mass);

        double x = red ? -CELL_X : CELL_X;
        double upY = red ? -CELL_Y : CELL_Y;
        double dnY = red ? CELL_Y : -CELL_Y;
        addCellTray(hive, x, upY, CELL_UP_Z);
        addCellTray(hive, x, dnY, CELL_DN_Z);

        hive.setCategoryBits(CollisionBits.STRUCTURE);
        // The hive is mounted on the frame, so it collides with game pieces and the robot,
        // not with the static A-frame legs holding its pivot.
        hive.setCollideBits(CollisionBits.GAME_PIECE | CollisionBits.BOT);
        hive.setAutoDisableFlag(false);
        hive.setAngularDamping(0.01);
        hive.setPosition(0, 0, HIVE_PIVOT_Z);
        hive.setIdentityRotation();

        DHingeJoint joint = OdeHelper.createHingeJoint(world);
        joint.attach(hive.getBody(), null);
        joint.setAnchor(0, 0, HIVE_PIVOT_Z);
        joint.setAxis(1, 0, 0);
        if (red) {
            joint.setParamLoStop(-0.05);
            joint.setParamHiStop(HIVE_FLIP);
        } else {
            joint.setParamLoStop(-HIVE_FLIP);
            joint.setParamHiStop(0.05);
        }
        joint.setParamVel(0);
        joint.setParamFMax(HIVE_HOLD_TORQUE);

        hives.add(new HiveRecord(id, red, hive));

        // 3 staged Nectar resting on the raised cell floor (tray top = CELL_UP_Z + 1.5, nectar half-len = 3.0)
        double nz = HIVE_PIVOT_Z + CELL_UP_Z + 1.5 + NECTAR_LEN / 2.0 + 0.05;
        for (int i = 0; i < 3; i++) {
            addNectar(x + (i - 1) * 7.0, upY, nz, nectarColor);
        }
    }

    private void addCellTray(SimBody hive, double cx, double cy, double cz) {
        double s = 22.0, fT = 3.0, wT = 2.0, wallH = 8.0;
        hive.addBox(s, s, fT, cx, cy, cz);
        hive.addBox(s, wT, wallH, cx, cy + s / 2.0, cz + wallH / 2.0);
        hive.addBox(s, wT, wallH, cx, cy - s / 2.0, cz + wallH / 2.0);
        hive.addBox(wT, s, wallH, cx + s / 2.0, cy, cz + wallH / 2.0);
        hive.addBox(wT, s, wallH, cx - s / 2.0, cy, cz + wallH / 2.0);
    }

    private void buildFlowers() {
        DSpace space = simWorld.getSpace();
        for (double[] f : FLOWER_POS) {
            double cx = f[0], cy = f[1];
            DCylinder cyl = OdeHelper.createCylinder(8.0, 57.0);
            space.add(cyl);
            cyl.setPosition(cx, cy, 57.0 / 2.0);
            cyl.setCategoryBits(CollisionBits.STRUCTURE);
            cyl.setData("Flower");

            double len = Math.hypot(cx, cy);
            double px = cx - cx / len * 16.0;
            double py = cy - cy / len * 16.0;
            double d = POLLEN_R * 1.1;
            addPollen(px - d, py - d, POLLEN_R + 1.0);
            addPollen(px + d, py - d, POLLEN_R + 1.0);
            addPollen(px - d, py + d, POLLEN_R + 1.0);
            addPollen(px + d, py + d, POLLEN_R + 1.0);
        }
    }

    private void buildGardenPollen() {
        double half = SimWorld.HALF_FIELD_WIDTH_CM;
        for (int i = 0; i < 4; i++) {
            addPollen(-half + 14.0 + i * (POLLEN_R * 2.2), -half + 14.0, POLLEN_R + 1.0);
            addPollen(half - 14.0 - i * (POLLEN_R * 2.2), half - 14.0, POLLEN_R + 1.0);
        }
    }

    private void buildAllianceTrays() {
        double half = SimWorld.HALF_FIELD_WIDTH_CM;
        for (int i = 0; i < 5; i++) {
            addNectar(-half + 22.0, -40.0 + i * 20.0, NECTAR_LEN / 2.0 + 0.5, COLOR_RED);
            addNectar(half - 22.0, -40.0 + i * 20.0, NECTAR_LEN / 2.0 + 0.5, COLOR_BLUE);
        }
        for (int i = 0; i < 4; i++) {
            addPollen(-half + 44.0, -30.0 + i * 20.0, POLLEN_R + 1.0);
            addPollen(half - 44.0, -30.0 + i * 20.0, POLLEN_R + 1.0);
        }
    }

    /** Public helper for tests or future launchers to spawn additional Pollen dynamically. */
    public SimBody addPollen(double x, double y, double z) {
        String id = "pollen_" + (++pieceSeq);
        SimBody body = new SimBody(id, simWorld.getWorld(), simWorld.getSpace());
        DMass mass = OdeHelper.createMass();
        mass.setSphereTotal(POLLEN_MASS, POLLEN_R);
        body.setMass(mass);
        body.addSphere(POLLEN_R);
        body.setCategoryBits(CollisionBits.GAME_PIECE);
        body.setLinearDamping(0.02);
        body.setAngularDamping(0.05);
        body.setPosition(x, y, z);
        body.setIdentityRotation();
        pieces.add(new GamePiece(id, SceneSnapshot.PieceKind.POLLEN, POLLEN_R, 0.0, COLOR_POLLEN, body, x, y, z));
        return body;
    }

    private void addNectar(double x, double y, double z, int argbColor) {
        String id = "nectar_" + (++pieceSeq);
        SimBody body = new SimBody(id, simWorld.getWorld(), simWorld.getSpace());
        DMass mass = OdeHelper.createMass();
        mass.setSphereTotal(NECTAR_MASS, NECTAR_R);
        body.setMass(mass);
        body.addCylinder(NECTAR_R, NECTAR_LEN);
        body.setCategoryBits(CollisionBits.GAME_PIECE);
        body.setLinearDamping(0.02);
        body.setAngularDamping(0.05);
        body.setPosition(x, y, z);
        body.setIdentityRotation();
        pieces.add(new GamePiece(id, SceneSnapshot.PieceKind.NECTAR, NECTAR_R, NECTAR_LEN, argbColor, body, x, y, z));
    }

    @Override
    public synchronized void reset() {
        for (GamePiece p : pieces) {
            p.body.setLinearVel(0, 0, 0);
            p.body.setAngularVel(0, 0, 0);
            p.body.setIdentityRotation();
            p.body.setPosition(p.spawnX, p.spawnY, p.spawnZ);
            p.body.enable();
        }
        for (HiveRecord h : hives) {
            h.body.setLinearVel(0, 0, 0);
            h.body.setAngularVel(0, 0, 0);
            h.body.setIdentityRotation();
            h.body.setPosition(0, 0, HIVE_PIVOT_Z);
            h.body.enable();
        }
    }

    @Override
    public void handleContacts(int numContacts, DGeom o1, DGeom o2,
                               DContactBuffer contacts, DJointGroup contactGroup) {
        for (int i = 0; i < numContacts; i++) {
            DContact contact = contacts.get(i);
            contact.surface.mode = dContactSoftERP | dContactSoftCFM | dContactApprox1 | dContactBounce;
            contact.surface.mu = 0.4;
            contact.surface.bounce = 0.3;
            contact.surface.bounce_vel = 1.5;
            contact.surface.soft_cfm = 1e-8;
            contact.surface.soft_erp = 0.3;
            DJoint c = OdeHelper.createContactJoint(simWorld.getWorld(), contactGroup, contact);
            c.attach(contact.geom.g1.getBody(), contact.geom.g2.getBody());
        }
    }

    @Override
    public synchronized List<SceneSnapshot.PieceSnapshot> getPieceSnapshots() {
        List<SceneSnapshot.PieceSnapshot> out = new ArrayList<>(pieces.size());
        for (GamePiece p : pieces) {
            out.add(new SceneSnapshot.PieceSnapshot(
                    p.id, p.kind, p.radius, p.length, p.argb, p.body.getPose()
            ));
        }
        return out;
    }

    @Override
    public synchronized List<SceneSnapshot.HiveSnapshot> getHiveSnapshots() {
        List<SceneSnapshot.HiveSnapshot> out = new ArrayList<>(hives.size());
        for (HiveRecord h : hives) {
            out.add(new SceneSnapshot.HiveSnapshot(h.id, h.red, h.body.getPose()));
        }
        return out;
    }
}

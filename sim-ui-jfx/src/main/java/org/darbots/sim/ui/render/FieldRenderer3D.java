package org.darbots.sim.ui.render;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.*;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import org.darbots.sim.engine.Pose3d;
import org.darbots.sim.engine.SceneSnapshot;
import org.darbots.sim.engine.SimWorld;
import org.darbots.sim.field.BioBuzzSimField;

import java.util.HashMap;
import java.util.Map;

/**
 * Pure JavaFX 3D renderer for the official 2026-2027 BIOBUZZ field and box robot.
 * Contains ZERO physics or OpMode logic — strictly renders {@link SceneSnapshot} frames.
 */
public class FieldRenderer3D {

    private static final double HALF = SimWorld.HALF_FIELD_WIDTH_CM;
    private static final double TILE = BioBuzzSimField.TILE_CM;

    private final Group root = new Group();

    // Robot nodes & transforms
    private Group robotGroup;
    private Translate robotTranslate;
    private Rotate robotRotate;
    private final Rotate[] wheelRotates = new Rotate[]{
            new Rotate(0, Rotate.Y_AXIS), new Rotate(0, Rotate.Y_AXIS),
            new Rotate(0, Rotate.Y_AXIS), new Rotate(0, Rotate.Y_AXIS)
    };

    private final Map<String, BodyView> pieceViews = new HashMap<>();
    private final Map<String, BodyView> hiveViews = new HashMap<>();

    private static final class BodyView {
        final Node node;
        final Translate translate;
        final Rotate rotate;

        BodyView(Node node) {
            this.node = node;
            this.translate = new Translate(0, 0, 0);
            this.rotate = new Rotate(0, new Point3D(0, 0, 1));
            this.node.getTransforms().add(0, rotate);
            this.node.getTransforms().add(0, translate);
        }

        void apply(Pose3d pose) {
            translate.setX(pose.x);
            translate.setY(pose.y);
            translate.setZ(pose.z);
            double ax = pose.qx, ay = pose.qy, az = pose.qz;
            double sinHalf = Math.sqrt(ax * ax + ay * ay + az * az);
            double angleDeg = 2.0 * Math.atan2(sinHalf, pose.qw) * 180.0 / Math.PI;
            if (sinHalf > 1e-9) {
                rotate.setAxis(new Point3D(ax / sinHalf, ay / sinHalf, az / sinHalf));
                rotate.setAngle(angleDeg);
            } else {
                rotate.setAxis(Rotate.Z_AXIS);
                rotate.setAngle(0.0);
            }
        }
    }

    public FieldRenderer3D() {
        buildStaticField();
    }

    public Group getRoot() {
        return root;
    }

    private void buildStaticField() {
        // 6x6 foam tile floor
        Image tileImg = createFieldTileImage(648);
        TriangleMesh floorMesh = createPlaneMesh((float) -HALF, (float) HALF, (float) -HALF, (float) HALF, 10, 10);
        MeshView floorView = new MeshView(floorMesh);
        PhongMaterial floorMat = new PhongMaterial();
        floorMat.setDiffuseColor(Color.gray(0.02));
        floorMat.setDiffuseMap(tileImg);
        floorMat.setSelfIlluminationMap(tileImg);
        floorView.setMaterial(floorMat);
        root.getChildren().add(floorView);

        // Subtle perimeter walls
        PhongMaterial wallMat = new PhongMaterial(Color.color(0.75, 0.80, 0.85, 0.18));
        double wallThick = 4.0, wallH = 30.0, span = SimWorld.FIELD_WIDTH_CM + wallThick * 2.0;
        addStaticBox(span, wallThick, wallH, 0, HALF + wallThick / 2.0, wallH / 2.0, wallMat);
        addStaticBox(span, wallThick, wallH, 0, -HALF - wallThick / 2.0, wallH / 2.0, wallMat);
        addStaticBox(wallThick, span, wallH, -HALF - wallThick / 2.0, 0, wallH / 2.0, wallMat);
        addStaticBox(wallThick, span, wallH, HALF + wallThick / 2.0, 0, wallH / 2.0, wallMat);

        // BIOBUZZ tape zones (Red Garden A1, Blue Garden F6, Red Loading A5, Blue Loading F2)
        Color red = Color.rgb(210, 40, 40);
        Color blue = Color.rgb(40, 70, 210);
        addFloorOutline(tileX(0), tileY(1), 50, 50, red);
        addFloorOutline(tileX(5), tileY(6), 50, 50, blue);
        addFloorOutline(tileX(0), tileY(5), 40, 40, red);
        addFloorOutline(tileX(5), tileY(2), 40, 40, blue);

        // Official BIOBUZZ static CAD props
        addStaticMesh("/meshes/frame.obj", Color.rgb(165, 170, 175));
        addStaticMesh("/meshes/flower.obj", Color.rgb(95, 167, 61));
    }

    private void addStaticMesh(String resource, Color color) {
        MeshView mv = new MeshView(ObjMeshLoader.loadResource(resource));
        PhongMaterial mat = new PhongMaterial(color);
        mat.setSpecularColor(Color.WHITE);
        mv.setMaterial(mat);
        mv.setCullFace(CullFace.NONE);
        root.getChildren().add(mv);
    }

    private void addStaticBox(double w, double h, double d, double x, double y, double z, PhongMaterial mat) {
        Box b = new Box(w, h, d);
        b.setMaterial(mat);
        b.getTransforms().add(new Translate(x, y, z));
        root.getChildren().add(b);
    }

    private double tileX(int col) { return -HALF + TILE / 2.0 + col * TILE; }
    private double tileY(int row) { return -HALF + TILE / 2.0 + (row - 1) * TILE; }

    private void addFloorOutline(double cx, double cy, double w, double h, Color color) {
        double t = 2.5;
        PhongMaterial mat = new PhongMaterial(color);
        addStaticBox(w, t, 0.4, cx, cy + h / 2.0, 0.3, mat);
        addStaticBox(w, t, 0.4, cx, cy - h / 2.0, 0.3, mat);
        addStaticBox(t, h, 0.4, cx - w / 2.0, cy, 0.3, mat);
        addStaticBox(t, h, 0.4, cx + w / 2.0, cy, 0.3, mat);
    }

    /** Updates all dynamic 3D nodes from the latest immutable {@link SceneSnapshot}. */
    public void render(SceneSnapshot snapshot) {
        if (snapshot == null) return;

        // 1. Robot
        if (snapshot.robot != null) {
            if (robotGroup == null) {
                buildRobotVisual(snapshot.robot);
            }
            applyPose(robotTranslate, robotRotate, snapshot.robot.pose);
            for (int i = 0; i < 4; i++) {
                wheelRotates[i].setAngle(snapshot.robot.wheelRotationsDeg[i]);
            }
        }

        // 2. Hives
        for (SceneSnapshot.HiveSnapshot h : snapshot.hives) {
            BodyView view = hiveViews.computeIfAbsent(h.id, id -> createHiveView(h));
            view.apply(h.pose);
        }

        // 3. Game pieces (Pollen & Nectar)
        for (SceneSnapshot.PieceSnapshot p : snapshot.pieces) {
            BodyView view = pieceViews.computeIfAbsent(p.id, id -> createPieceView(p));
            view.apply(p.pose);
        }
    }

    private void buildRobotVisual(SceneSnapshot.RobotSnapshot r) {
        robotGroup = new Group();
        Box chassis = new Box(r.chassisSideCm, r.chassisSideCm, r.chassisHeightCm);
        PhongMaterial chassisMat = new PhongMaterial(Color.DARKSLATEGRAY);
        chassisMat.setSpecularColor(Color.WHITE);
        chassis.setMaterial(chassisMat);
        robotGroup.getChildren().add(chassis);

        // Front-edge heading indicator (+Y is robot forward)
        Box frontBar = new Box(r.chassisSideCm * 0.65, 2.2, 1.5);
        frontBar.setMaterial(new PhongMaterial(Color.CORNFLOWERBLUE));
        frontBar.setTranslateY(r.chassisSideCm / 2.0 - 1.5);
        frontBar.setTranslateZ(r.chassisHeightCm / 2.0 + 0.75);
        robotGroup.getChildren().add(frontBar);

        double wheelXOffset = r.chassisSideCm / 2.0 - r.wheelWidthCm / 2.0;
        double wheelYOffset = r.chassisSideCm / 2.0 - r.wheelDiamCm / 2.0;
        PhongMaterial wheelMat = new PhongMaterial(Color.BLACK);
        wheelMat.setSpecularColor(Color.WHITE);

        for (int i = 0; i < 4; i++) {
            Cylinder wheel = new Cylinder(r.wheelDiamCm / 2.0, r.wheelWidthCm);
            wheel.setMaterial(wheelMat);
            wheel.setRotationAxis(Rotate.Z_AXIS);
            wheel.setRotate(90);
            wheel.setTranslateX(i < 2 ? -wheelXOffset : wheelXOffset);
            wheel.setTranslateY((i == 0 || i == 3) ? -wheelYOffset : wheelYOffset);
            wheel.getTransforms().add(wheelRotates[i]);
            robotGroup.getChildren().add(wheel);
        }

        robotTranslate = new Translate(0, 0, 0);
        robotRotate = new Rotate(0, Rotate.Z_AXIS);
        robotGroup.getTransforms().addAll(robotTranslate, robotRotate);
        root.getChildren().add(robotGroup);
    }

    private BodyView createHiveView(SceneSnapshot.HiveSnapshot h) {
        String meshPath = h.red ? "/meshes/hive_red.obj" : "/meshes/hive_blue.obj";
        Color col = h.red ? Color.rgb(200, 50, 50, 0.5) : Color.rgb(55, 90, 210, 0.5);
        MeshView mv = new MeshView(ObjMeshLoader.loadResource(meshPath));
        PhongMaterial mat = new PhongMaterial(col);
        mat.setSpecularColor(Color.WHITE);
        mv.setMaterial(mat);
        mv.setCullFace(CullFace.NONE);
        BodyView view = new BodyView(mv);
        root.getChildren().add(mv);
        return view;
    }

    private BodyView createPieceView(SceneSnapshot.PieceSnapshot p) {
        Color col = argbToColor(p.argbColor);
        PhongMaterial mat = new PhongMaterial(col);
        mat.setSpecularColor(Color.WHITE);
        Node shape;
        if (p.kind == SceneSnapshot.PieceKind.POLLEN) {
            Sphere s = new Sphere(p.radiusCm);
            s.setMaterial(mat);
            shape = s;
        } else {
            Cylinder cyl = new Cylinder(p.radiusCm, p.lengthCm);
            cyl.setMaterial(mat);
            // Align JavaFX's Y-axis cylinder with ODE's Z-axis upright cylinder
            cyl.getTransforms().add(new Rotate(90, Rotate.X_AXIS));
            shape = cyl;
        }
        BodyView view = new BodyView(shape);
        root.getChildren().add(shape);
        return view;
    }

    private static void applyPose(Translate tr, Rotate rot, Pose3d pose) {
        tr.setX(pose.x);
        tr.setY(pose.y);
        tr.setZ(pose.z);
        double ax = pose.qx, ay = pose.qy, az = pose.qz;
        double sinHalf = Math.sqrt(ax * ax + ay * ay + az * az);
        double angleDeg = 2.0 * Math.atan2(sinHalf, pose.qw) * 180.0 / Math.PI;
        if (sinHalf > 1e-9) {
            rot.setAxis(new Point3D(ax / sinHalf, ay / sinHalf, az / sinHalf));
            rot.setAngle(angleDeg);
        } else {
            rot.setAxis(Rotate.Z_AXIS);
            rot.setAngle(0.0);
        }
    }

    private static Color argbToColor(int argb) {
        double a = ((argb >>> 24) & 0xFF) / 255.0;
        double r = ((argb >>> 16) & 0xFF) / 255.0;
        double g = ((argb >>> 8) & 0xFF) / 255.0;
        double b = (argb & 0xFF) / 255.0;
        return new Color(r, g, b, a);
    }

    private static Image createFieldTileImage(int size) {
        WritableImage image = new WritableImage(size, size);
        var writer = image.getPixelWriter();
        Color tile = Color.rgb(122, 124, 127);
        Color seam = Color.rgb(96, 98, 101);
        double tp = size / 6.0;
        double sw = 2.5;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double fx = px % tp, fy = py % tp;
                boolean onSeam = fx < sw || fy < sw || fx > tp - sw || fy > tp - sw;
                writer.setColor(px, py, onSeam ? seam : tile);
            }
        }
        return image;
    }

    private static TriangleMesh createPlaneMesh(float xMin, float xMax, float yMin, float yMax, int nx, int ny) {
        TriangleMesh mesh = new TriangleMesh();
        float dx = (xMax - xMin) / nx;
        float dy = (yMax - yMin) / ny;
        for (int iy = 0; iy <= ny; iy++) {
            for (int ix = 0; ix <= nx; ix++) {
                mesh.getPoints().addAll(xMin + ix * dx, yMin + iy * dy, 0f);
                mesh.getTexCoords().addAll((float) ix / nx, 1.0f - (float) iy / ny);
            }
        }
        int stride = nx + 1;
        for (int iy = 0; iy < ny; iy++) {
            for (int ix = 0; ix < nx; ix++) {
                int p00 = iy * stride + ix;
                int p10 = p00 + 1;
                int p01 = p00 + stride;
                int p11 = p01 + 1;
                mesh.getFaces().addAll(p00, p00, p10, p10, p11, p11);
                mesh.getFaces().addAll(p00, p00, p11, p11, p01, p01);
            }
        }
        return mesh;
    }
}

package org.darbots.sim.ui.render;

import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal Wavefront OBJ -> JavaFX {@link TriangleMesh} loader for 3D field/robot props.
 */
public final class ObjMeshLoader {

    private ObjMeshLoader() {}

    public static TriangleMesh load(InputStream in) throws IOException {
        List<float[]> points = new ArrayList<>();
        List<int[]> tris = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.length() < 2) continue;
                char c0 = line.charAt(0);
                if (c0 == 'v' && line.charAt(1) == ' ') {
                    String[] t = line.trim().split("\\s+");
                    points.add(new float[]{
                            Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
                } else if (c0 == 'f' && line.charAt(1) == ' ') {
                    String[] t = line.trim().split("\\s+");
                    int n = t.length - 1;
                    int[] vi = new int[n];
                    for (int i = 0; i < n; i++) {
                        String tok = t[i + 1];
                        int slash = tok.indexOf('/');
                        int idx = Integer.parseInt(slash >= 0 ? tok.substring(0, slash) : tok);
                        vi[i] = idx > 0 ? idx - 1 : points.size() + idx;
                    }
                    for (int i = 1; i + 1 < n; i++) {
                        tris.add(new int[]{vi[0], vi[i], vi[i + 1]});
                    }
                }
            }
        }

        TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_TEXCOORD);
        float[] pts = new float[points.size() * 3];
        for (int i = 0; i < points.size(); i++) {
            float[] p = points.get(i);
            pts[3 * i] = p[0];
            pts[3 * i + 1] = p[1];
            pts[3 * i + 2] = p[2];
        }
        mesh.getPoints().setAll(pts);
        mesh.getTexCoords().setAll(0, 0);

        int[] faces = new int[tris.size() * 6];
        for (int i = 0; i < tris.size(); i++) {
            int[] f = tris.get(i);
            faces[6 * i] = f[0];     faces[6 * i + 1] = 0;
            faces[6 * i + 2] = f[1]; faces[6 * i + 3] = 0;
            faces[6 * i + 4] = f[2]; faces[6 * i + 5] = 0;
        }
        mesh.getFaces().setAll(faces);
        return mesh;
    }

    public static TriangleMesh loadResource(String resourcePath) {
        try (InputStream in = ObjMeshLoader.class.getResourceAsStream(resourcePath)) {
            if (in == null) throw new FileNotFoundException("Mesh resource not found: " + resourcePath);
            return load(in);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load mesh: " + resourcePath, e);
        }
    }
}

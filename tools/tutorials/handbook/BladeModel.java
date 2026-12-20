import com.google.gson.JsonArray;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Orthographic preview of SlashBlade's textured OBJ groups in the offline guidebook bake. */
final class BladeModel {
    private static final int S = HandbookArt.SCALE;
    private static final int W = HandbookArt.W * S, H = HandbookArt.H * S;

    private record Vec(double x, double y, double z) {
        static Vec read(String[] fields) {
            return new Vec(Double.parseDouble(fields[1]), Double.parseDouble(fields[2]),
                    fields.length > 3 ? Double.parseDouble(fields[3]) : 0);
        }

        Vec turn(double yaw, double pitch, double roll) {
            double a = x*Math.cos(yaw) + z*Math.sin(yaw);
            double b = z*Math.cos(yaw) - x*Math.sin(yaw);
            double c = y*Math.cos(pitch) - b*Math.sin(pitch);
            return new Vec(a*Math.cos(roll) - c*Math.sin(roll), a*Math.sin(roll) + c*Math.cos(roll),
                    y*Math.sin(pitch) + b*Math.cos(pitch));
        }
    }

    private record Point(double x, double y, double z, Vec uv, Vec normal) {
        Point map(double dx, double dy, double scale) {
            return new Point(dx + x*scale, dy - y*scale, z, uv, normal);
        }
    }

    // ["blade", OBJ, texture, group(s) separated by + or *, centre x/y, longest side, yaw, pitch, roll]
    static void draw(Graphics2D graphics, HandbookArt.Source source, JsonArray layer) throws IOException {
        String path = layer.get(1).getAsString();
        BufferedImage texture = source.load(layer.get(2).getAsString());
        Set<String> groups = Set.of(layer.get(3).getAsString().split("\\+"));
        double yaw = Math.toRadians(layer.get(7).getAsDouble());
        double pitch = Math.toRadians(layer.get(8).getAsDouble());
        double roll = Math.toRadians(layer.get(9).getAsDouble());

        List<Vec> xyz = new ArrayList<>(), tex = new ArrayList<>(), normals = new ArrayList<>();
        List<Point[]> faces = new ArrayList<>();
        boolean selected = groups.contains("*");
        double left = Double.POSITIVE_INFINITY, top = left, right = -left, bottom = -left;
        try (var reader = new BufferedReader(new InputStreamReader(source.openAsset(path), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                String[] f = line.strip().split("\\s+");
                switch (f[0]) {
                    case "g" -> selected = groups.contains("*") || groups.contains(f[1]);
                    case "v" -> xyz.add(Vec.read(f).turn(yaw, pitch, roll));
                    case "vt" -> tex.add(Vec.read(f));
                    case "vn" -> normals.add(Vec.read(f).turn(yaw, pitch, roll));
                    case "f" -> {
                        if (!selected) continue;
                        Point[] face = new Point[f.length - 1];
                        for (int i = 0; i < face.length; i++) {
                            String[] corner = f[i+1].split("/");
                            Vec p = xyz.get(Integer.parseInt(corner[0])-1);
                            Vec uv = tex.get(Integer.parseInt(corner[1])-1);
                            Vec normal = normals.get(Integer.parseInt(corner[2])-1);
                            face[i] = new Point(p.x, p.y, p.z, uv, normal);
                            left = Math.min(left, p.x);
                            right = Math.max(right, p.x);
                            top = Math.min(top, p.y);
                            bottom = Math.max(bottom, p.y);
                        }
                        faces.add(face);
                    }
                }
            }
        }
        if (faces.isEmpty()) throw new IOException("Missing OBJ group " + groups + " in " + path);
        double scale = S*layer.get(6).getAsDouble() / Math.max(right-left, bottom-top);
        double dx = S*layer.get(4).getAsDouble() - (left+right)*scale*.5;
        double dy = S*layer.get(5).getAsDouble() + (top+bottom)*scale*.5;
        BufferedImage plate = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        double[] depth = new double[W*H];
        Arrays.fill(depth, Double.NEGATIVE_INFINITY);
        for (Point[] face : faces) {
            for (int i = 0; i < face.length; i++) face[i] = face[i].map(dx, dy, scale);
            for (int i = 2; i < face.length; i++)
                triangle(face[0], face[i-1], face[i], texture, plate, depth);
        }
        // An inventory-sized cutout needs a silhouette against the light handbook background.
        // The soul atlas uses low alpha even on solid facets, so depth-tested fragments above
        // its cutout threshold are opaque here, including the central crystal and sphere.
        if (!path.endsWith("stand_1.obj")) {
            BufferedImage rim = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
                int color = plate.getRGB(i,j);
                if ((color >>> 24) == 0) continue;
                plate.setRGB(i,j,color | 0xff000000);
                for (int y = Math.max(0, j-S); y <= Math.min(H-1, j+S); y++)
                    for (int x = Math.max(0, i-S); x <= Math.min(W-1, i+S); x++)
                        if ((x-i)*(x-i)+(y-j)*(y-j) <= S*S) rim.setRGB(x,y,0xff243340);
            }
            graphics.drawImage(rim, AffineTransform.getScaleInstance(1.0/S, 1.0/S), null);
        }
        graphics.drawImage(plate, AffineTransform.getScaleInstance(1.0/S, 1.0/S), null);
    }

    private static void triangle(Point a, Point b, Point c, BufferedImage tex, BufferedImage out, double[] depth) {
        double ux = b.x-a.x, uy = b.y-a.y, vx = c.x-a.x, vy = c.y-a.y;
        double det = ux*vy - uy*vx;
        if (Math.abs(det) < 1e-8) return;
        int left = Math.max(0, (int)Math.floor(Math.min(a.x, Math.min(b.x, c.x))));
        int right = Math.min(W, (int)Math.ceil(Math.max(a.x, Math.max(b.x, c.x))));
        int top = Math.max(0, (int)Math.floor(Math.min(a.y, Math.min(b.y, c.y))));
        int bottom = Math.min(H, (int)Math.ceil(Math.max(a.y, Math.max(b.y, c.y))));
        for (int j = top; j < bottom; j++) for (int i = left; i < right; i++) {
            double x = i+.5-a.x, y = j+.5-a.y;
            double q = (x*vy-y*vx)/det, r = (y*ux-x*uy)/det, p = 1-q-r;
            if (p < -1e-8 || q < -1e-8 || r < -1e-8) continue;
            double z = p*a.z + q*b.z + r*c.z;
            int idx = i + j*W;
            if (z < depth[idx]) continue;
            // OBJ V starts at the bottom. Handle-wrapping UVs extend beyond a single texture.
            double u = p*a.uv.x + q*b.uv.x + r*c.uv.x;
            double v = 1 - (p*a.uv.y + q*b.uv.y + r*c.uv.y);
            int color = tex.getRGB(Math.floorMod((int)Math.floor(u*tex.getWidth()), tex.getWidth()),
                    Math.floorMod((int)Math.floor(v*tex.getHeight()), tex.getHeight()));
            if ((color >>> 24) < 26) continue;
            double nx = p*a.normal.x + q*b.normal.x + r*c.normal.x;
            double ny = p*a.normal.y + q*b.normal.y + r*c.normal.y;
            double nz = p*a.normal.z + q*b.normal.z + r*c.normal.z;
            double length = Math.max(1e-8, Math.sqrt(nx*nx + ny*ny + nz*nz));
            double light = .55 + .45*Math.max(0, (-.36*nx + .48*ny + .8*nz)/length);
            int red = (int)((color >>> 16 & 255)*light);
            int green = (int)((color >>> 8 & 255)*light);
            int blue = (int)((color & 255)*light);
            out.setRGB(i,j,(color & 0xff000000) | red << 16 | green << 8 | blue);
            depth[idx] = z;
        }
    }
}

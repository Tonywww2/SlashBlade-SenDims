import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;

/** Offline orthographic projection of the pack's cuboid JSON models. Coordinates and UVs use 16 units. */
final class BlockModel {
    private static final int S = HandbookArt.SCALE;
    private static final int WIDTH = HandbookArt.W*S, HEIGHT = HandbookArt.H*S;
    private final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
    private final double[] depth = new double[WIDTH*HEIGHT];
    private final double x, y, scale, yaw;
    private double blockX, blockY, blockZ, facing;

    private BlockModel(JsonArray layer) {
        x = n(layer,2)*S;
        y = n(layer,3)*S;
        scale = n(layer,4)*12*S/16;
        yaw = Math.toRadians(n(layer,5));
        Arrays.fill(depth, Double.NEGATIVE_INFINITY);
    }

    private static double n(JsonArray a, int i) { return a.get(i).getAsDouble(); }

    private record Point(double x, double y, double z) {}

    private Point project(double u, double v, double w, JsonObject rotation) {
        // Local part transforms are evaluated before their parent bone and the scene's yaw.
        for (; rotation != null; rotation = rotation.getAsJsonObject("then")) {
            if (rotation.get("angle").getAsDouble() == 0) continue;
            double theta = Math.toRadians(rotation.get("angle").getAsDouble());
            JsonArray origin = rotation.getAsJsonArray("origin");
            double dx = u-n(origin,0), dy = v-n(origin,1), dz = w-n(origin,2);
            double rescale = rotation.has("rescale") && rotation.get("rescale").getAsBoolean()
                    ? 1 / Math.cos(theta) : 1;
            switch (rotation.get("axis").getAsString()) {
                case "x" -> {
                    v = n(origin,1) + (dy*Math.cos(theta) - dz*Math.sin(theta))*rescale;
                    w = n(origin,2) + (dy*Math.sin(theta) + dz*Math.cos(theta))*rescale;
                }
                case "y" -> {
                    u = n(origin,0) + (dx*Math.cos(theta) + dz*Math.sin(theta))*rescale;
                    w = n(origin,2) + (-dx*Math.sin(theta) + dz*Math.cos(theta))*rescale;
                }
                case "z" -> {
                    u = n(origin,0) + (dx*Math.cos(theta) - dy*Math.sin(theta))*rescale;
                    v = n(origin,1) + (dx*Math.sin(theta) + dy*Math.cos(theta))*rescale;
                }
                default -> throw new IllegalArgumentException("Unknown rotation axis: " + rotation.get("axis"));
            }
        }
        double xLocal = (u-8)*Math.cos(facing) + (w-8)*Math.sin(facing) + blockX;
        double zLocal = (w-8)*Math.cos(facing) - (u-8)*Math.sin(facing) + blockZ;
        v += blockY;
        double a = xLocal*Math.cos(yaw) + zLocal*Math.sin(yaw);
        double b = zLocal*Math.cos(yaw) - xLocal*Math.sin(yaw);
        return new Point(x+(a-b)*scale, y+((a+b)*.5-v)*scale, a+b+v);
    }

    static void draw(Graphics2D g, HandbookArt.Source source, HandbookArt.SourceImage textures,
                     JsonArray layer) throws IOException {
        BlockModel model = new BlockModel(layer);
        if (layer.get(0).getAsString().equals("structure")) {
            // Each placement is [model, block X, Y, Z, optional yaw, optional texture overrides].
            // One depth buffer makes occlusion independent of the order of the blocks.
            for (var placement : layer.get(1).getAsJsonArray()) {
                var part = placement.getAsJsonArray();
                model.blockX = 16*n(part,1);
                model.blockY = 16*n(part,2);
                model.blockZ = 16*n(part,3);
                model.facing = part.size()>4 ? Math.toRadians(n(part,4)) : 0;
                model.part(source, textures, part.get(0).getAsString(), part.size()>5 ? part.get(5).getAsJsonObject() : null);
            }
        } else {
            model.part(source, textures, layer.get(1).getAsString(), layer.size()>6 ? layer.get(6).getAsJsonObject() : null);
        }
        g.drawImage(model.image, AffineTransform.getScaleInstance(1.0/S,1.0/S), null);
    }

    private void part(HandbookArt.Source source, HandbookArt.SourceImage textures, String id,
                      JsonObject overrides) throws IOException {
        JsonObject json = source.model(id);
        JsonObject materials = json.has("textures") ? json.getAsJsonObject("textures") : new JsonObject();
        if (overrides != null) overrides.entrySet().forEach(e -> materials.add(e.getKey(),e.getValue()));
        if (!json.has("elements")) throw new IOException("No cuboids in " + id);
        for (var element : json.getAsJsonArray("elements"))
            element(element.getAsJsonObject(), materials, textures);
    }

    // Minecraft's implicit face UVs, in the model's original local coordinates.
    private static JsonArray defaultUV(String face, double l, double r, double base, double top,
                                       double back, double front) {
        double[] coords = switch (face) {
            case "up" -> new double[]{l,back,r,front};
            case "down" -> new double[]{l,16-front,r,16-back};
            case "north" -> new double[]{16-r,16-top,16-l,16-base};
            case "south" -> new double[]{l,16-top,r,16-base};
            case "east" -> new double[]{16-front,16-top,16-back,16-base};
            case "west" -> new double[]{back,16-top,front,16-base};
            default -> throw new IllegalArgumentException("Unknown face " + face);
        };
        JsonArray uv = new JsonArray();
        for (double coord : coords) uv.add(coord);
        return uv;
    }

    private void element(JsonObject e, JsonObject materials, HandbookArt.SourceImage textures) throws IOException {
        JsonArray a = e.getAsJsonArray("from"), b = e.getAsJsonArray("to");
        double l=n(a,0), r=n(b,0), base=n(a,1), top=n(b,1), back=n(a,2), front=n(b,2);
        var rot = e.getAsJsonObject("rotation");
        Point nw=project(l,top,back,rot), ne=project(r,top,back,rot);
        Point sw=project(l,top,front,rot), se=project(r,top,front,rot);
        var faces = e.getAsJsonObject("faces");
        for (var entry : faces.entrySet()) {
            JsonObject face = entry.getValue().getAsJsonObject();
            if (!face.has("uv")) face.add("uv", defaultUV(entry.getKey(),l,r,base,top,back,front));
            String id = face.get("texture").getAsString();
            for (int i=0; id.startsWith("#"); i++) {
                if (i>16 || !materials.has(id.substring(1))) throw new IOException("Unresolved texture " + id);
                id = materials.get(id.substring(1)).getAsString();
            }
            if (!id.contains(":")) id = "minecraft:" + id;
            BufferedImage tex = textures.load(id);
            switch (entry.getKey()) {
                case "up" -> face(nw, ne, sw, face, tex, true);
                case "down" -> face(project(l,base,front,rot), project(r,base,front,rot),
                        project(l,base,back,rot), face, tex, false);
                case "south" -> face(sw, se, project(l,base,front,rot), face, tex, false);
                case "east" -> face(se, ne, project(r,base,front,rot), face, tex, false);
                case "north" -> face(ne, nw, project(r,base,back,rot), face, tex, false);
                case "west" -> face(nw, sw, project(l,base,back,rot), face, tex, false);
            }
        }
    }

    private void face(Point a, Point b, Point c, JsonObject face, BufferedImage tex, boolean top) {
        double ux=b.x-a.x, uy=b.y-a.y, vx=c.x-a.x, vy=c.y-a.y;
        double det=ux*vy-uy*vx;
        if (det<1e-7) return;
        JsonArray uv=face.getAsJsonArray("uv");
        double u0=n(uv,0), v0=n(uv,1), du=n(uv,2)-u0, dv=n(uv,3)-v0;
        int turns=face.has("rotation") ? face.get("rotation").getAsInt()/90 : 0;
        int left=Math.max(0,(int)Math.floor(a.x+Math.min(0,ux)+Math.min(0,vx)));
        int right=Math.min(WIDTH,(int)Math.ceil(a.x+Math.max(0,ux)+Math.max(0,vx)));
        int upper=Math.max(0,(int)Math.floor(a.y+Math.min(0,uy)+Math.min(0,vy)));
        int lower=Math.min(HEIGHT,(int)Math.ceil(a.y+Math.max(0,uy)+Math.max(0,vy)));
        for (int j=upper;j<lower;j++) for (int i=left;i<right;i++) {
            double dx=i+.5-a.x, dy=j+.5-a.y;
            double u=(dx*vy-dy*vx)/det, v=(dy*ux-dx*uy)/det;
            if (u<0 || u>1 || v<0 || v>1) continue;
            int pos=j*WIDTH+i;
            double z=a.z+(b.z-a.z)*u+(c.z-a.z)*v;
            if (z<depth[pos]) continue;
            for (int k=0;k<turns;k++) {
                double old=u;
                u=v;
                v=1-old;
            }
            int tx=(int)((u0+u*du)*tex.getWidth()/16), ty=(int)((v0+v*dv)*tex.getHeight()/16);
            int argb=tex.getRGB(Math.max(0,Math.min(tx,tex.getWidth()-1)), Math.max(0,Math.min(ty,tex.getHeight()-1)));
            if ((argb>>>24)==0) continue;
            depth[pos]=z;
            if (!top) {
                int light=uy>0 ? 210 : 165;
                argb=(argb&0xff000000) | (((argb&0xff00ff)*light>>>8)&0xff00ff) | (((argb&0xff00)*light>>>8)&0xff00);
            }
            image.setRGB(i,j,argb);
        }
    }
}

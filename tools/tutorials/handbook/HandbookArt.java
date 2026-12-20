import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Offline illustration compositor. All coordinates are in 192 x 96 design units. */
final class HandbookArt {
    static final int W = 192, H = 96, SCALE = 3;
    private static final Color INK = new Color(0x253436);
    private static final Color GOLD = new Color(0xffde42);

    interface SourceImage {
        BufferedImage load(String name) throws IOException;
    }
    interface Source extends SourceImage {
        com.google.gson.JsonObject model(String name) throws IOException;
        java.io.InputStream openAsset(String id) throws IOException;
    }

    private final Source source;
    private final Map<String, BufferedImage> images = new HashMap<>();
    private final BufferedImage plate = new BufferedImage(W*SCALE, H*SCALE, BufferedImage.TYPE_INT_ARGB);
    private final Graphics2D g = plate.createGraphics();

    private HandbookArt(Source source) {
        this.source = source;
        g.scale(SCALE, SCALE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    static BufferedImage compose(JsonArray scene, Source source) throws IOException {
        HandbookArt art = new HandbookArt(source);
        try {
            for (JsonElement layer : scene) art.draw(layer.getAsJsonArray());
            return art.plate;
        } finally {
            art.g.dispose();
        }
    }

    private static double n(JsonArray a, int i) { return a.get(i).getAsDouble(); }

    private void draw(JsonArray a) throws IOException {
        String kind = a.get(0).getAsString();
        switch (kind) {
            case "model", "structure" -> BlockModel.draw(g, source, this::image, a);
            case "blade" -> BladeModel.draw(g, source, a);
            case "floor" -> box(a.get(1), 0, 0, -.5, 5, 5, .5, true);
            case "cube" -> box(a.get(1), n(a,2), n(a,3), n(a,4), 1, 1, 1, false);
            case "box", "tile" -> box(a.get(1), n(a,2), n(a,3), n(a,4), n(a,5), n(a,6), n(a,7), kind.equals("tile"));
            case "disc" -> {
                double x=n(a,2), y=n(a,3), d=n(a,4);
                Shape clip = g.getClip();
                g.clip(new java.awt.geom.Ellipse2D.Double(x-d/2,y-d/2,d,d));
                sprite(image(a.get(1).getAsString()),x,y,d,false);
                g.setClip(clip);
            }
            case "sprite", "item", "crop" -> {
                String texture = a.get(1).getAsString();
                if (kind.equals("crop"))
                    texture += "#" + a.get(5).getAsInt() + "," + a.get(6).getAsInt() + ","
                            + a.get(7).getAsInt() + "," + a.get(8).getAsInt();
                sprite(image(texture), n(a,2), n(a,3), n(a,4), kind.equals("item"));
            }
            case "arrow" -> arrow(n(a,1), n(a,2), n(a,3), n(a,4));
            case "line" -> {
                stroke(a, 5);
                g.draw(new Line2D.Double(n(a,1), n(a,2), n(a,3), n(a,4)));
            }
            case "rect" -> {
                g.setColor(Color.decode(a.get(5).getAsString()));
                g.fill(new Rectangle2D.Double(n(a,1), n(a,2), n(a,3), n(a,4)));
            }
            case "arc" -> {
                stroke(a, 7);
                double rx = n(a,3), ry = n(a,4);
                g.draw(new Arc2D.Double(n(a,1)-rx, n(a,2)-ry, rx*2, ry*2, -n(a,5), n(a,5)-n(a,6), Arc2D.OPEN));
            }
            default -> throw new IOException("Unknown handbook layer " + kind);
        }
    }

    // A crop uses source UVs, including sheets with multiple animation frames.
    private BufferedImage image(String key) throws IOException {
        BufferedImage img = images.get(key);
        if (img != null) return img;
        int sep = key.indexOf('#');
        String path = sep == -1 ? key : key.substring(0, sep);
        String raw = "raw:" + path;
        img = images.get(raw);
        if (img == null) {
            img = material(path);
            if (img == null) throw new IOException("Invalid texture " + path);
            images.put(raw, img);
        }
        int w = img.getWidth(), h = img.getHeight();
        if (sep != -1) {
            String[] uv = key.substring(sep+1).split(",");
            img = img.getSubimage(Integer.parseInt(uv[0]), Integer.parseInt(uv[1]),
                    Integer.parseInt(uv[2]), Integer.parseInt(uv[3]));
        } else if (h > w && h % w == 0) {
            img = img.getSubimage(0, 0, w, w);
        }
        if (key.equals("minecraft:block/water_still")) img = multiply(img, 0x3f76e4);
        images.put(key, img);
        return img;
    }

    // Compose clothing / terminal light masks at atlas resolution before extracting face UVs.
    private BufferedImage material(String path) throws IOException {
        BufferedImage result = null;
        for (String layer : path.split("\\+")) {
            int at = layer.indexOf('@');
            BufferedImage part = source.load(at < 0 ? layer : layer.substring(0,at));
            if (at >= 0) part = multiply(part, Integer.parseInt(layer.substring(at+1),16));
            if (result == null) {
                if (path.equals(layer)) return part;
                result = new BufferedImage(part.getWidth(),part.getHeight(),BufferedImage.TYPE_INT_ARGB);
            }
            if (part.getWidth() != result.getWidth() || part.getHeight() != result.getHeight())
                throw new IOException("Mismatched texture layers in " + path);
            Graphics2D layers = result.createGraphics();
            try {
                layers.drawImage(part, 0, 0, null);
            } finally {
                layers.dispose();
            }
        }
        return result;
    }

    private static BufferedImage multiply(BufferedImage img, int rgb) {
        BufferedImage result = new BufferedImage(img.getWidth(),img.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for (int y=0; y<img.getHeight(); y++) for (int x=0; x<img.getWidth(); x++) {
            int c = img.getRGB(x,y);
            int r = (c >> 16 & 255) * (rgb >> 16 & 255) / 255;
            int g = (c >> 8 & 255) * (rgb >> 8 & 255) / 255;
            int b = (c & 255) * (rgb & 255) / 255;
            result.setRGB(x,y,(c & 0xff000000) | r << 16 | g << 8 | b);
        }
        return result;
    }

    // Top, +Z and +X. Origin is the back corner of the first cell, not its centre.
    private void box(JsonElement texture, double x, double z, double y, double w, double d, double h,
                     boolean tile) throws IOException {
        double u = 96+12*(x-z), v = 30+6*(x+z)-12*(y+h);
        face(texture, 1, u-12*d, v+6*d, 12,6,0,12, w,h,tile);
        face(texture, 2, u+12*(w-d), v+6*(w+d), 12,-6,0,12, d,h,tile);
        face(texture, 0, u, v, 12,6,-12,6, w,d,tile);
    }

    private void face(JsonElement texture, int side, double x, double y, int ux, int uy, int vx, int vy,
                      double w, double h, boolean tile) throws IOException {
        String key = (texture.isJsonArray() ? texture.getAsJsonArray().get(side) : texture).getAsString();
        BufferedImage tex = image(key);
        if (side != 0) {
            BufferedImage src = tex;
            tex = images.computeIfAbsent(side + "/" + key, k -> tint(src, side == 1 ? 0x340e1925 : 0x640a1726));
        }
        AffineTransform old = g.getTransform();
        g.transform(new AffineTransform(ux, uy, vx, vy, x, y));
        // Map square texels in the face's own coordinates, before the isometric projection.
        // Fit a cutout uniformly and crop only excess edges. Tiles repeat at one block per unit.
        double scale = tile ? 1.0/Math.max(tex.getWidth(), tex.getHeight())
                : Math.max(w/tex.getWidth(), h/tex.getHeight());
        double tw = tex.getWidth()*scale, th = tex.getHeight()*scale;
        double u = tile ? 0 : (w-tw)*.5, v = tile ? 0 : (h-th)*.5;
        g.setPaint(new TexturePaint(tex, new Rectangle2D.Double(u, v, tw, th)));
        g.fill(new Rectangle2D.Double(0, 0, w, h));
        g.setTransform(old);
    }

    private static BufferedImage tint(BufferedImage source, int argb) {
        var img = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D brush = img.createGraphics();
        try {
            brush.drawImage(source, 0, 0, null);
            brush.setComposite(AlphaComposite.SrcAtop);
            brush.setColor(new Color(argb, true));
            brush.fillRect(0, 0, img.getWidth(), img.getHeight());
            return img;
        } finally {
            brush.dispose();
        }
    }

    private void sprite(BufferedImage img, double x, double y, double size, boolean outlined) {
        int w = img.getWidth(), h = img.getHeight();
        double scale = size / Math.max(w, h);
        AffineTransform old = g.getTransform();
        g.translate(x - w*scale/2, y - h*scale/2);
        if (outlined) {
            BufferedImage rim = tint(img, 0xff27343b);
            for (int i = 0; i < 8; i++) {
                double angle = i*Math.PI/4;
                g.drawImage(rim, new AffineTransform(scale, 0, 0, scale,
                        Math.cos(angle), .5+1.2*Math.sin(angle)), null);
            }
        }
        g.drawImage(img, AffineTransform.getScaleInstance(scale, scale), null);
        g.setTransform(old);
    }

    private void stroke(JsonArray a, int i) {
        g.setColor(Color.decode(a.get(i).getAsString()));
        g.setStroke(new BasicStroke(a.get(i+1).getAsFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private void arrow(double x, double y, double endX, double endY) {
        AffineTransform old = g.getTransform();
        g.translate(endX, endY);
        g.rotate(Math.atan2(endY-y, endX-x));
        var arrow = new Polygon(new int[]{-7, 0, -7, -7, -(int)Math.hypot(endX-x, endY-y),
                -(int)Math.hypot(endX-x, endY-y), -7}, new int[]{-5, 0, 5, 2, 2, -2, -2}, 7);
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(arrow);
        g.setColor(GOLD);
        g.fill(arrow);
        g.setTransform(old);
    }
}

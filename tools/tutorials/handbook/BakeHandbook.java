import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/** Run manually in the Forge project root, never from the game or Gradle's build tasks. */
public final class BakeHandbook {
    private static final Path ROOT = Path.of("tools/tutorials/handbook");
    private static final Path ASSETS = Path.of("src/main/resources/assets/sdbf_guide");

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static Map<String, JsonArray> scenes() throws IOException {
        Map<String, JsonArray> result = new LinkedHashMap<>();
        for (String part : List.of("early", "blades", "explore", "frontier")) {
            for (var e : json(ROOT.resolve(part + ".json")).entrySet()) {
                if (result.put(e.getKey(), e.getValue().getAsJsonArray()) != null)
                    throw new IOException("Duplicate illustration " + e.getKey());
            }
        }
        return result;
    }

    // Resolve only the requested PNGs, without extracting or distributing the source packs.
    private static final class Assets implements AutoCloseable, HandbookArt.Source {
        private final List<ZipFile> jars = new ArrayList<>();
        private final Map<String, BufferedImage> images = new HashMap<>();
        private final Path instance;

        Assets(Path instance) { this.instance = instance; }

        void index(Path vanilla) throws IOException {
            jars.add(new ZipFile(vanilla.toFile()));
            try (var mods = Files.list(instance.resolve("mods"))) {
                for (Path path : mods.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                    if (!path.getFileName().toString().startsWith("slashblade_sendims-"))
                        jars.add(new ZipFile(path.toFile()));
                }
            }
        }

        @Override public BufferedImage load(String id) throws IOException {
            if (images.containsKey(id)) return images.get(id);
            int split = id.indexOf(':');
            String path = id.substring(split + 1);
            if (!path.endsWith(".png")) path = "textures/" + path + ".png";
            String key = "assets/" + id.substring(0, split) + "/" + path;
            BufferedImage result;
            try (var in = open(key)) {
                result = ImageIO.read(in);
            }
            if (result == null) throw new IOException("Missing artwork source " + id);
            images.put(id, result);
            return result;
        }

        @Override public InputStream openAsset(String id) throws IOException {
            if (!id.matches("[a-z0-9_.-]+:[a-zA-Z0-9_./-]+") || id.contains(".."))
                throw new IOException("Invalid asset name " + id);
            return open("assets/" + id.replace(':', '/'));
        }

        @Override public JsonObject model(String id) throws IOException {
            return model(id,0);
        }

        private JsonObject model(String id, int depth) throws IOException {
            if (depth > 16) throw new IOException("Recursive model parent " + id);
            if (!id.contains(":")) id = "minecraft:" + id;
            // Entity renderers and multiblock parts have no single baked blockstate JSON.
            if (id.startsWith("handbook:")) {
                String name = id.substring("handbook:".length());
                if (!name.matches("[a-z0-9_]+")) throw new IOException("Invalid model name " + name);
                return json(ROOT.resolve("models").resolve(name + ".json"));
            }
            JsonObject child;
            try (var in = new InputStreamReader(openAsset(id.replace(":", ":models/") + ".json"), StandardCharsets.UTF_8)) {
                child = JsonParser.parseReader(in).getAsJsonObject();
            }
            if (child.has("parent") && !child.has("elements")) {
                JsonObject parent = model(child.get("parent").getAsString(), depth+1);
                if (parent.has("elements")) child.add("elements", parent.get("elements"));
                if (parent.has("textures")) {
                    JsonObject tex = parent.getAsJsonObject("textures").deepCopy();
                    if (child.has("textures"))
                        child.getAsJsonObject("textures").entrySet().forEach(e -> tex.add(e.getKey(), e.getValue()));
                    child.add("textures",tex);
                }
            }
            return child;
        }

        private InputStream open(String key) throws IOException {
            for (var root : List.of(instance.resolve("kubejs"), Path.of("src/main/resources"))) {
                Path file = root.resolve(key);
                if (Files.isRegularFile(file)) return Files.newInputStream(file);
            }
            for (ZipFile jar : jars) {
                var entry = jar.getEntry(key);
                if (entry != null) return jar.getInputStream(entry);
            }
            // JEI 15.74 keeps the same icons under the older atlas path.
            if (key.startsWith("assets/jei/textures/gui/sprites/"))
                return open(key.replace("/gui/sprites/", "/jei/atlas/gui/"));
            throw new IOException("Missing resource " + key);
        }

        @Override public void close() throws IOException {
            for (var jar : jars) jar.close();
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2)
            throw new IllegalArgumentException("BakeHandbook <instance minecraft directory> <vanilla client jar>");
        ImageIO.setUseCache(false);
        var scenes = scenes();
        var output = new LinkedHashMap<Path, BufferedImage>();
        var catalog = JsonParser.parseString(Files.readString(ASSETS.resolve("auto.json"))).getAsJsonArray();
        try (var assets = new Assets(Path.of(args[0]))) {
            assets.index(Path.of(args[1]));
            for (var row : catalog) {
                var guide = row.getAsJsonObject();
                if (guide.get("ponder").getAsBoolean()) continue;
                String id = guide.get("target").getAsString();
                JsonArray scene = scenes.remove(id);
                if (scene == null || scene.isEmpty()) throw new IOException("No scene for " + id);
                Path png = ASSETS.resolve("textures/handbook/" + id.replace(':', '/') + ".png");
                try {
                    output.put(png, HandbookArt.compose(scene, assets));
                } catch (Exception e) {
                    throw new IOException("Cannot compose " + id, e);
                }
            }
            if (!scenes.isEmpty()) throw new IOException("Unknown scenes " + scenes.keySet());
            System.out.println(assets.images.size() + " source textures");
        }
        for (var e : output.entrySet()) {
            Files.createDirectories(e.getKey().getParent());
            ImageIO.write(e.getValue(), "png", e.getKey().toFile());
        }
        System.out.println(output.size() + " illustrations");
    }
}

package com.tonywww.slashblade_sendims.bladevfx;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 拔刀剑新特效的刀表：哪些具名刀用新的刀轨迹、命中反馈和刀光，以及每把刀的风格与配色。
 * <p>
 * 表在本模组 JAR 的 {@code assets/slashblade_sendims/blade_vfx/blades.json}，两端都直接从类路径读，
 * 服务端靠它决定去掉哪些原版粒子、要不要发命中包。按刀的翻译键（{@code item.<命名空间>.<路径>}）查。
 * 不在表里的刀（初期刀、Tetra 拔刀剑）保持拔刀剑原来的效果。
 */
public final class BladeVfxTable {
    /**
     * 一把刀的风格。颜色为 0xRRGGBB，-1 表示用风格默认色。stage 是刀首次出现的大阶段（1–5），
     * SA 特效按它决定繁简：1–2 前期、3 中期、4–5 后期。
     * edge、trail 是刀光丝带按刀的外形取的范围：edge 为刃起点（护手末端）在刀身全长里的位置，从刀柄一端算；
     * trail 为丝带从刀尖往回盖住刃长的比例（宽刃的刀更厚）。表里没有时为 NaN，客户端按模型现量。
     */
    public record Entry(String bladeId, String style, int primary, int secondary, int stage, float edge, float trail) {
        public Entry(String bladeId, String style, int primary, int secondary, int stage) {
            this(bladeId, style, primary, secondary, stage, Float.NaN, Float.NaN);
        }

        public int tier() {
            return stage <= 2 ? 1 : stage == 3 ? 2 : 3;
        }
    }

    private static final String PATH = "/assets/slashblade_sendims/blade_vfx/blades.json";
    private static Map<String, Entry> byTranslationKey;

    private BladeVfxTable() {
    }

    private static Map<String, Entry> table() {
        Map<String, Entry> table = byTranslationKey;
        if (table != null) return table;
        table = new HashMap<>();
        try (InputStream in = BladeVfxTable.class.getResourceAsStream(PATH)) {
            if (in == null) {
                SenDims.LOGGER.warn("Blade VFX table {} is missing; new blade effects are disabled", PATH);
            } else {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("blades").entrySet()) {
                    String id = e.getKey();
                    int colon = id.indexOf(':');
                    if (colon <= 0) continue;
                    JsonObject o = e.getValue().getAsJsonObject();
                    Entry entry = new Entry(id, o.get("style").getAsString(), color(o, "primary"), color(o, "secondary"),
                            o.has("stage") ? o.get("stage").getAsInt() : 2, fraction(o, "edge"), fraction(o, "trail"));
                    table.put("item." + id.substring(0, colon) + "." + id.substring(colon + 1), entry);
                }
            }
        } catch (Exception error) {
            SenDims.LOGGER.warn("Could not read blade VFX table {}; new blade effects are disabled", PATH, error);
            table = new HashMap<>();
        }
        byTranslationKey = table;
        return table;
    }

    private static float fraction(JsonObject o, String key) {
        if (!o.has(key)) return Float.NaN;
        try {
            float v = o.get(key).getAsFloat();
            return v >= 0 && v <= 1 ? v : Float.NaN;
        } catch (RuntimeException e) {
            return Float.NaN;
        }
    }

    private static int color(JsonObject o, String key) {
        if (!o.has(key)) return -1;
        String s = o.get(key).getAsString().trim();
        if (s.startsWith("#")) s = s.substring(1);
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean enabled() {
        return SenDimsConfig.BLADE_VFX_ENABLED.get();
    }

    /** 这把刀有没有新特效；不是拔刀剑或不在表里时返回 null。 */
    public static Entry lookup(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemSlashBlade)) return null;
        String key = stack.getCapability(ItemSlashBlade.BLADESTATE).map(s -> s.getTranslationKey()).orElse(null);
        return key == null || key.isEmpty() ? null : table().get(key);
    }

    /** 实体主手的刀；功能关闭时返回 null。 */
    public static Entry lookup(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !enabled()) return null;
        return lookup(living.getMainHandItem());
    }

    public static boolean isStyled(Entity entity) {
        return lookup(entity) != null;
    }
}

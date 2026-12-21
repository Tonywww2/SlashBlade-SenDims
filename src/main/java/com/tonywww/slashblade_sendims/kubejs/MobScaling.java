package com.tonywww.slashblade_sendims.kubejs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.slashblade_sendims.registeries.SBSDAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.mod.util.ModUtils;

import java.util.*;

/** Rules belong to the KubeJS server script generation that supplied the stage tables. */
public final class MobScaling {
    private static final String VERSION = "sdbf_difficulty_attributes_version";
    private static final String FALLBACK = "sdbf_difficulty_used_fallback";
    private static final String REBOUND = "sdbf_difficulty_player_reapplied";
    private static final String BASE = "0_1";
    private static final int REVISION = 3;
    private static final ResourceLocation CASTLE = new ResourceLocation("twilightforest", "final_castle");

    private record Stats(double attack, double health, double armor, double magic) {
        static Stats read(com.google.gson.JsonArray a) {
            return new Stats(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble());
        }
        static double interpolate(double low, double high, double t) {
            return low > 0 && high > 0 ? low * Math.pow(high / low, t) : low + (high - low) * t;
        }
        Stats blend(Stats next, double t) {
            return new Stats(interpolate(attack, next.attack, t), interpolate(health, next.health, t),
                    armor + (next.armor - armor) * t, magic + (next.magic - magic) * t);
        }
    }

    private record Template(boolean boss, Map<String, Stats> stages) {}
    private record Entry(Template template, double offset, boolean twilight) {}
    private record Rule(String stageID, String normalDifficulty, String activateDifficulty, String confluenceHardmodeDifficulty) {}

    private final List<String> order = new ArrayList<>();
    private final List<Template> templates = new ArrayList<>();
    private final Map<String, Stats> scale;
    private final Map<String, Entry> mobs = new HashMap<>();
    private final Set<String> excluded = new HashSet<>();
    private final Map<String, String> dimensions = new HashMap<>();
    private final Map<String, Rule> special = new HashMap<>();
    private final double attackSpread, healthSpread, armorSpread;

    private static Map<String, Stats> stats(JsonObject object) {
        var out = new HashMap<String, Stats>();
        object.entrySet().forEach(e -> {
            if (e.getValue().isJsonArray()) out.put(e.getKey(), Stats.read(e.getValue().getAsJsonArray()));
        });
        if (!out.containsKey(BASE)) throw new IllegalArgumentException("Missing base stage " + BASE);
        return out;
    }

    public MobScaling(String json) {
        var config = JsonParser.parseString(json).getAsJsonObject();
        config.getAsJsonArray("order").forEach(e -> order.add(e.getAsString()));
        attackSpread = config.get("attack").getAsDouble();
        healthSpread = config.get("health").getAsDouble();
        armorSpread = config.get("armor").getAsDouble();
        scale = stats(config.getAsJsonObject("scale"));
        config.getAsJsonArray("templates").forEach(e -> {
            var t = e.getAsJsonObject();
            templates.add(new Template(t.has("isBoss") && t.get("isBoss").getAsBoolean(), stats(t)));
        });
        config.getAsJsonArray("mobs").forEach(e -> {
            var row = e.getAsJsonArray();
            mobs.put(row.get(0).getAsString(), new Entry(templates.get(row.get(1).getAsInt()),
                    row.get(2).getAsDouble(), row.get(3).getAsBoolean()));
        });
        config.getAsJsonArray("excluded").forEach(e -> excluded.add(e.getAsString()));
        config.getAsJsonObject("dimensions").entrySet().forEach(e -> dimensions.put(e.getKey(), e.getValue().getAsString()));
        var gson = new com.google.gson.Gson();
        config.getAsJsonObject("special").entrySet().forEach(e -> special.put(e.getKey(), gson.fromJson(e.getValue(), Rule.class)));
    }

    private Stats resolve(Template template, String stage, double offset) {
        Stats base = template.stages.get(stage);
        int index = order.indexOf(stage);
        if (offset == 0 || index < 0) return base;
        double position = index + offset;
        int i = (int) Math.floor(position + 1e-9);
        if (i < 0 || i >= order.size()) return base;
        Stats low = template.stages.get(order.get(i));
        if (low == null) return base;
        double fraction = Math.max(0, position - i);
        if (fraction < 1e-6 || i + 1 == order.size()) return low;
        Stats high = template.stages.get(order.get(i + 1));
        return high == null ? low : low.blend(high, fraction);
    }

    private static double roll(CompoundTag tag, String stat, double spread) {
        String key = "sdbf_difficulty_roll_" + stat;
        if (!tag.contains(key)) tag.putDouble(key, Math.random());
        return 1 + tag.getDouble(key) * spread;
    }

    private static void applyStat(LivingEntity mob, Attribute attribute, double value, double scale,
                                  double multiplier, String key, double spread) {
        var instance = mob.getAttribute(attribute);
        if (instance != null)
            instance.setBaseValue(Math.floor(value * roll(mob.getPersistentData(), key, spread) * scale) * multiplier);
    }

    private static void set(LivingEntity mob, Attribute attribute, double value) {
        var instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /** True vetoes spawn only for a new Apotheosis boss in the final castle. */
    public boolean spawn(Entity entity, DifficultyRules rules) {
        return apply(entity, null, rules);
    }

    public void hit(Entity entity, Player attacker, DifficultyRules rules) {
        if (DifficultyRules.real(attacker)) apply(entity, attacker, rules);
    }

    private boolean apply(Entity entity, Player attacker, DifficultyRules rules) {
        if (!(entity instanceof LivingEntity mob) || mob instanceof Player || !(mob.level() instanceof ServerLevel level)) return false;
        var data = mob.getPersistentData();
        if (data.getInt(VERSION) == REVISION && (attacker == null || !data.getBoolean(FALLBACK) || data.getBoolean(REBOUND)))
            return false;
        String id = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()));
        if (excluded.contains(id)) return false;
        String dimension = level.dimension().location().toString();
        var entry = mobs.get(id);
        boolean preserve = attacker != null || data.contains("dimension_difficulty");
        if (!preserve && entry != null && entry.twilight && data.getBoolean("apoth.boss")
                && dimension.equals("twilightforest:twilight_forest")) {
            var castle = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(CASTLE);
            if (castle != null && level.structureManager().getStructureAt(mob.blockPosition(), castle).isValid()) return true;
        }

        var context = attacker == null ? rules.nearby(mob) : rules.individual(attacker);
        boolean fallback = !context.found() || entry == null;
        String stage = dimensions.get(dimension);
        Rule rule = special.get(dimension);
        if (rule != null && rule.stageID != null) {
            var player = attacker != null ? attacker : rules.nearest(mob, 240);
            if (player == null) fallback = true;
            else stage = dev.latvian.mods.kubejs.stages.Stages.get(player).has(rule.stageID)
                    ? rule.activateDifficulty : rule.normalDifficulty;
        }
        if (stage == null) { stage = BASE; fallback = true; }
        var template = entry == null ? templates.get(0) : entry.template;
        double offset = entry == null ? 0 : entry.offset;
        if (rule != null && rule.confluenceHardmodeDifficulty != null && ModUtils.isHardmode()) {
            int floor = order.indexOf(rule.confluenceHardmodeDifficulty), index = order.indexOf(stage);
            if (floor >= 0 && index >= 0 && index + offset < floor) {
                stage = rule.confluenceHardmodeDifficulty;
                offset = 0;
            }
        }
        Stats values = resolve(template, stage, offset);
        if (values == null) { values = template.stages.get(BASE); fallback = true; }
        Stats factor = scale.get(stage);
        if (factor == null) { factor = scale.get(BASE); fallback = true; }
        float ratio = preserve && mob.getMaxHealth() > 0 ? Math.max(0, Math.min(1, mob.getHealth() / mob.getMaxHealth())) : 1;
        applyStat(mob, Attributes.ATTACK_DAMAGE, values.attack, factor.attack, 1, "attack", attackSpread);
        applyStat(mob, Attributes.MAX_HEALTH, values.health, factor.health, context.axis().health() + context.health(), "health", healthSpread);
        mob.setHealth(mob.getMaxHealth() * ratio);
        applyStat(mob, Attributes.ARMOR, values.armor, factor.armor, context.axis().armor() + context.armor(), "armor", armorSpread);
        set(mob, SBSDAttributes.MAGIC_RESISTANCE.get(), values.magic * factor.magic);
        if (template.boss) set(mob, SBSDAttributes.FRENZY_RESISTANCE.get(), values.magic * 0.006);
        data.putString("sbsd.diff", stage);
        data.putString("sdbf_difficulty_id", context.axis().id());
        data.putBoolean(FALLBACK, fallback);
        data.putBoolean(REBOUND, attacker != null);
        if (attacker != null) data.putString("sdbf_difficulty_player", attacker.getStringUUID());
        data.putInt(VERSION, REVISION);
        data.putBoolean("dimension_difficulty", true);
        return false;
    }
}

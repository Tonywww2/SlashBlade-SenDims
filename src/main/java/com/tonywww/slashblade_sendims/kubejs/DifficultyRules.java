package com.tonywww.slashblade_sendims.kubejs;

import dev.latvian.mods.kubejs.stages.Stages;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Built once per server script reload, including any DLC extensions. No retained player instances. */
public final class DifficultyRules {
    private static final String PREFIX = "sdbf_difficulty_";
    private static final String SCHEMA = PREFIX + "schema_v5";
    private static final String AXIS = PREFIX + "axis_";
    private static final String SUB = PREFIX + "sub_";
    private static final String LOCK = PREFIX + "locked";
    private static final String DEFAULT = "n_0";

    private final Map<String, Axis> axes = new HashMap<>();
    private final Map<String, AttributeRule> attributes = new LinkedHashMap<>();
    private final Map<String, Integer> requirements = new HashMap<>();
    private final List<Effect> effects = new ArrayList<>();

    public record Axis(String id, int level, double health, double armor, double damage) {}
    private record Effect(String stage, String type, String key, double bonus) {}
    private record AttributeRule(Attribute attribute, AttributeModifier modifier) {}
    public record Nearby(Axis axis, double health, double armor, boolean found) {}

    public void axis(String id, int level, double health, double armor, double damage) {
        axes.put(id, new Axis(id, level, health, armor, damage));
    }

    public void attribute(String key, String id, String uuid, String operation, double amount) {
        var attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(id));
        if (attribute == null) throw new IllegalArgumentException("Unknown difficulty attribute " + id);
        var modifier = new AttributeModifier(UUID.fromString(uuid), "sdbf.difficulty." + key, amount,
                AttributeModifier.Operation.valueOf(operation.toUpperCase(Locale.ROOT)));
        attributes.put(key, new AttributeRule(attribute, modifier));
    }

    // Preserve UUIDs assigned by the original JS hash, including its 32-bit overflow.
    public String stableUuid(String text) {
        long high = 0, low = 0;
        for (int seed = 1; seed <= 4; seed++) {
            int hash = 0x811c9dc5 ^ seed;
            for (int i = 0; i < text.length(); i++) hash = (hash ^ text.charAt(i)) * 0x01000193;
            if (seed <= 2) high = (high << 32) | Integer.toUnsignedLong(hash);
            else low = (low << 32) | Integer.toUnsignedLong(hash);
        }
        return new UUID(high, low).toString();
    }

    public void modifier(String id, String type, String key, double bonus, int level) {
        requirements.put(id, level);
        if ("attribute".equals(type) && !attributes.containsKey(key))
            throw new IllegalArgumentException("Unknown difficulty modifier " + key);
        if (!"custom".equals(type) && !"item".equals(type))
            effects.add(new Effect(SUB + id, type, key, bonus));
    }

    public static boolean real(Player player) { return player != null && !(player instanceof FakePlayer); }

    private static void clear(Stages stages, String prefix) {
        for (var id : List.copyOf(stages.getAll())) if (id.startsWith(prefix)) stages.remove(id);
    }

    private static void ensure(Stages stages) {
        if (stages.has(SCHEMA)) return;
        clear(stages, PREFIX);
        stages.add(SCHEMA);
        stages.add(AXIS + DEFAULT);
    }

    public void refresh(Player player) {
        if (!real(player)) return;
        player.refreshDisplayName();
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.refreshTabListName();
    }

    public void select(Player player, String id) {
        if (!axes.containsKey(id)) throw new IllegalArgumentException(id);
        var stages = Stages.get(player);
        clear(stages, AXIS);
        stages.add(AXIS + id);
        stages.sync();
        refresh(player);
    }

    private Axis current(Player player) {
        if (!real(player)) return axes.get(DEFAULT);
        var stages = Stages.get(player);
        ensure(stages);
        Axis selected = null;
        for (String stage : stages.getAll()) {
            if (!stage.startsWith(AXIS)) continue;
            var axis = axes.get(stage.substring(AXIS.length()));
            if (axis != null) selected = axis;
        }
        if (selected != null) return selected;
        select(player, DEFAULT);
        return axes.get(DEFAULT);
    }

    public String currentId(Player player) { return current(player).id; }

    public String axisState(Player player, int target, int current) {
        if (target == current) return "selected";
        if (Stages.get(player).has(LOCK)) return "locked";
        return current == 0 || (current < 0 ? target < current : target > current) ? "available" : "locked";
    }

    public String modifierState(Player player, String id, int required, int current) {
        var stages = Stages.get(player);
        if (stages.has(SUB + id)) return "selected";
        if (stages.has(LOCK)) return "locked";
        if (required == 0) return "available";
        if (required < 0 && current > 0 || required > 0 && current < 0) return "locked";
        return (required < 0 ? current <= required : current >= required) ? "available" : "unmet";
    }

    public record Selection(String failure, boolean axisChanged, String[] added) {
        static Selection reject(String key) { return new Selection("kubejs.difficulty." + key, false, new String[0]); }
    }

    /** Validate the entire GUI request before awarding any stages or one-time supplies. */
    public Selection applySelection(ServerPlayer player, String axisId, String raw) {
        var target = axes.get(axisId);
        if (target == null) return Selection.reject("invalid_index");
        var ids = new LinkedHashSet<String>();
        if (!raw.trim().equals("none")) {
            for (var id : raw.trim().split("[\\s,]+")) {
                if (id.isEmpty()) continue;
                if (!requirements.containsKey(id)) return Selection.reject("invalid_sub");
                ids.add(id);
            }
        }
        String axis = axisState(player, target.level, current(player).level);
        if ("locked".equals(axis)) return Selection.reject("cannot_increase");
        List<String> added = new ArrayList<>();
        for (var id : ids) {
            var state = modifierState(player, id, requirements.get(id), target.level);
            if ("selected".equals(state)) continue;
            if (!"available".equals(state)) return Selection.reject("sub_unavailable");
            added.add(id);
        }
        boolean changed = "available".equals(axis);
        var stages = Stages.get(player);
        if (changed) {
            clear(stages, AXIS);
            stages.add(AXIS + axisId);
        }
        for (var id : added) stages.add(SUB + id);
        syncModifiers(player);
        stages.sync();
        if (changed) refresh(player);
        return new Selection(null, changed, added.toArray(String[]::new));
    }

    public void syncModifiers(Player player) {
        if (!real(player)) return;
        var stages = Stages.get(player);
        for (var rule : attributes.values()) {
            var value = player.getAttribute(rule.attribute);
            if (value != null) value.removePermanentModifier(rule.modifier.getId());
        }
        for (var effect : effects) {
            if (!"attribute".equals(effect.type) || !stages.has(effect.stage)) continue;
            var rule = attributes.get(effect.key);
            var value = player.getAttribute(rule.attribute);
            if (value != null && !value.hasModifier(rule.modifier)) value.addPermanentModifier(rule.modifier);
        }
    }

    public void initialize(Player player) {
        if (!real(player)) return;
        current(player);
        syncModifiers(player);
    }

    public void reset(Player player) {
        var stages = Stages.get(player);
        clear(stages, PREFIX);
        ensure(stages);
        syncModifiers(player);
        stages.sync();
        refresh(player);
    }

    public void respawn(Player oldPlayer, Player player) {
        if (!real(player)) return;
        var target = Stages.get(player);
        if (oldPlayer != null && oldPlayer != player) {
            var source = Stages.get(oldPlayer);
            ensure(source);
            var ids = List.copyOf(source.getAll());
            clear(target, PREFIX);
            for (var stage : ids) if (stage.startsWith(PREFIX)) target.add(stage);
        }
        initialize(player);
        target.sync();
        refresh(player);
    }

    private double bonus(Player player, String type, String key, double base) {
        var stages = Stages.get(player);
        for (var effect : effects)
            if (type.equals(effect.type) && (key == null || key.equals(effect.key)) && stages.has(effect.stage))
                base += effect.bonus;
        return base;
    }

    public double drop(Player player) { return bonus(player, "drop", null, 1); }
    public double damage(Player player) {
        return real(player) ? Math.max(0, bonus(player, "damage_taken", null, current(player).damage)) : 1;
    }

    public Nearby individual(Player player) {
        return new Nearby(current(player), bonus(player, "enemy", "health", 0), bonus(player, "enemy", "armor", 0), true);
    }

    private static boolean eligible(Player player) {
        return real(player) && !player.isCreative() && !player.isSpectator();
    }

    public Nearby nearby(Entity entity) {
        Axis selected = null;
        double health = 0, armor = 0;
        for (var p : entity.level().players()) {
            if (!eligible(p) || Math.abs(p.getX() - entity.getX()) > 64
                    || Math.abs(p.getY() - entity.getY()) > 64 || Math.abs(p.getZ() - entity.getZ()) > 64) continue;
            var state = individual(p);
            if (selected == null || state.axis.level > selected.level) selected = state.axis;
            health = Math.max(health, state.health);
            armor = Math.max(armor, state.armor);
        }
        return new Nearby(selected == null ? axes.get(DEFAULT) : selected, health, armor, selected != null);
    }

    public Player nearest(Entity entity, double range) {
        Player selected = null;
        double limit = range * range;
        for (var p : entity.level().players()) {
            double distance = p.distanceToSqr(entity);
            if (distance <= limit && eligible(p)) {
                selected = p;
                limit = distance;
            }
        }
        return selected;
    }
}

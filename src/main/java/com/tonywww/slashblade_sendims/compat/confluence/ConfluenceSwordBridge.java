package com.tonywww.slashblade_sendims.compat.confluence;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 汇流系列拔刀剑（P9）调用 Confluence 武器实现的桥接。只做反射联动，不依赖 Confluence 编译：
 * 按注册名找 Confluence 的剑、投射物实体和状态效果，反射调用剑的投射物配置、命中效果和伤害修正。
 * 某项功能反射失败时记一次日志并停用这一项，其他功能照常。
 */
public final class ConfluenceSwordBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "confluence";
    private static final String PROJECTILE_DEFINITION = "org.confluence.mod.common.item.sword.SwordDefinition$Projectile";
    private static final String PHASESABER_TAG = "sbsd.cf.phasesaber";

    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Map<String, Object> CUSTOM_PROJECTILES = new ConcurrentHashMap<>();
    private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();
    private static Field remainingHitsField;

    private ConfluenceSwordBridge() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** 用 Confluence 剑自己的投射物配置放出投射物（星怒、魔光剑、草剑、永夜刃）。hits 不大于 0 时保留投射物原来的命中次数。 */
    public static boolean fireSwordProjectile(ServerPlayer player, String swordPath, float damage, int hits) {
        return fireSwordProjectile(player, swordPath, damage, hits, weapon -> {
        });
    }

    /** 永夜刃的环斩，环面按 roll 旋转、圈心在身前（见 NightEdgeSwing）。 */
    public static boolean fireNightEdge(ServerPlayer player, float damage, float roll) {
        return fireSwordProjectile(player, "nights_edge", damage, 0, weapon -> NightEdgeSwing.mark(weapon, roll));
    }

    private static boolean fireSwordProjectile(ServerPlayer player, String swordPath, float damage, int hits, Consumer<ItemStack> prepare) {
        String feature = "projectile/" + swordPath;
        if (!isLoaded() || DISABLED.contains(feature)) return false;
        try {
            Item item = item(swordPath);
            if (item == null) {
                disable(feature, null);
                return false;
            }
            ItemStack weapon = new ItemStack(item);
            prepare.accept(weapon);
            Object component = method(item.getClass(), "projectile", 1).invoke(item, weapon);
            if (component == null) {
                disable(feature, null);
                return false;
            }
            return spawnFromComponent(player, weapon, component, damage, hits, feature);
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return false;
        }
    }

    /**
     * 用自己组装的投射物配置放出剑形光束（断钢剑、真断钢剑、真永夜刃、泰拉刃在 Confluence 里没有物品）。
     * 配置是 Confluence 剑投射物配置的 JSON，用它自己的 CODEC 解析；renderStack 是光束显示的物品。
     */
    public static boolean fireCustomProjectile(ServerPlayer player, String key, String json, ItemStack renderStack, float damage, int hits) {
        String feature = "custom/" + key;
        if (!isLoaded() || DISABLED.contains(feature)) return false;
        try {
            Object component = CUSTOM_PROJECTILES.get(key);
            if (component == null) {
                Codec<?> codec = (Codec<?>) Class.forName(PROJECTILE_DEFINITION).getField("CODEC").get(null);
                component = codec.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).result().orElse(null);
                if (component == null) {
                    disable(feature, null);
                    return false;
                }
                CUSTOM_PROJECTILES.put(key, component);
            }
            return spawnFromComponent(player, renderStack.copy(), component, damage, hits, feature);
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return false;
        }
    }

    private static boolean spawnFromComponent(ServerPlayer player, ItemStack weapon, Object component, float damage, int hits, String feature) throws ReflectiveOperationException {
        Class<?> componentClass = component.getClass();
        Object generation = method(componentClass, "generation", 0).invoke(component);
        ResourceLocation projType = (ResourceLocation) method(componentClass, "projType", 0).invoke(component);
        float velocity = (Float) method(componentClass, "getVelocity", 1).invoke(component, player);
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.containsKey(projType) ? ForgeRegistries.ENTITY_TYPES.getValue(projType) : null;
        if (generation == null || type == null) {
            disable(feature, null);
            return false;
        }
        Supplier<Projectile> factory = () -> {
            try {
                Entity entity = type.create(player.level());
                if (!(entity instanceof Projectile projectile)) return null;
                method(entity.getClass(), "configure", 4).invoke(entity, player, weapon, component, damage);
                if (hits > 0) setRemainingHits(entity, hits);
                return projectile;
            } catch (Throwable throwable) {
                disable(feature, throwable);
                return null;
            }
        };
        Object spawned = method(generation.getClass(), "genProjectile", 4).invoke(generation, player, weapon, velocity, factory);
        if (!(spawned instanceof Integer count) || count <= 0) return false;
        Object sound = method(componentClass, "getSoundEvent", 0).invoke(component);
        if (sound instanceof SoundEvent soundEvent) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), soundEvent, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }

    /** 调用 Confluence 剑的命中效果 onDamage（村正的斩击、草剑的中毒、火山的点燃）。 */
    public static boolean callOnDamage(String swordPath, LivingEntity attacker, LivingEntity victim, DamageSource source) {
        String feature = "on_damage/" + swordPath;
        if (!isLoaded() || DISABLED.contains(feature)) return false;
        try {
            Item item = item(swordPath);
            if (item == null) {
                disable(feature, null);
                return false;
            }
            method(item.getClass(), "onDamage", 4).invoke(item, new ItemStack(item), attacker, victim, source);
            return true;
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return false;
        }
    }

    /** 火山的爆炸：目标和附近两个敌人受到攻击力 0.75 倍的伤害并被点燃（Confluence 原值）。 */
    public static boolean volcanoExplosion(LivingEntity attacker, LivingEntity victim) {
        String feature = "volcano_explosion";
        if (!isLoaded() || DISABLED.contains(feature)) return false;
        try {
            Item item = item("volcano");
            if (item == null) {
                disable(feature, null);
                return false;
            }
            method(item.getClass(), "afterSuccessfulDamage", 2).invoke(item, attacker, victim);
            return true;
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return false;
        }
    }

    /** 毁灭刃的伤害修正。Confluence 不在或反射失败时返回 null，由调用方按同样的规则自己算。 */
    @Nullable
    public static Float breakerModifyDamage(DamageSource source, LivingEntity attacker, LivingEntity victim, float amount) {
        String feature = "breaker_blade";
        if (!isLoaded() || DISABLED.contains(feature)) return null;
        try {
            Item item = item("breaker_blade");
            if (item == null) {
                disable(feature, null);
                return null;
            }
            Object result = method(item.getClass(), "modifyDamage", 5).invoke(item, new ItemStack(item), source, attacker, victim, amount);
            return result instanceof Float value ? value : null;
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return null;
        }
    }

    /** 养蜂人的蜜蜂，伤害按传入值。 */
    public static int spawnBees(LivingEntity attacker, LivingEntity victim, int count, float damage) {
        String feature = "bee";
        if (!isLoaded() || DISABLED.contains(feature)) return 0;
        EntityType<?> type = entityType("bee");
        if (type == null) {
            disable(feature, null);
            return 0;
        }
        int spawned = 0;
        try {
            for (int index = 0; index < count; index++) {
                Entity bee = type.create(attacker.level());
                if (bee == null) continue;
                method(bee.getClass(), "configure", 5).invoke(bee, attacker, damage, 0.0F, 0.0F, false);
                bee.setPos(victim.position().add(
                        attacker.getRandom().nextFloat() * 0.2F,
                        victim.getEyeHeight() * 0.5F,
                        attacker.getRandom().nextFloat() * 0.2F));
                if (attacker.level().addFreshEntity(bee)) spawned++;
            }
        } catch (Throwable throwable) {
            disable(feature, throwable);
        }
        return spawned;
    }

    /** 晶光刃的投掷投射物。新掷出时召回这名玩家上一把还没回来的，避免插在地上的越积越多。 */
    public static boolean throwPhasesaber(ServerPlayer player, float damage) {
        String feature = "phasesaber";
        if (!isLoaded() || DISABLED.contains(feature)) return false;
        try {
            Item item = item("green_phasesaber");
            EntityType<?> type = entityType("phasesaber_projectile");
            if (item == null || type == null) {
                disable(feature, null);
                return false;
            }
            Entity projectile = type.create(player.level());
            if (projectile == null) return false;
            AttributeInstance knockback = player.getAttribute(Attributes.ATTACK_KNOCKBACK);
            float knockbackValue = knockback == null ? 0.0F : (float) knockback.getValue();
            method(projectile.getClass(), "configure", 4).invoke(projectile, player, new ItemStack(item), damage, knockbackValue);
            CompoundTag data = player.getPersistentData();
            if (data.hasUUID(PHASESABER_TAG) && player.level() instanceof ServerLevel level) {
                Entity previous = level.getEntity(data.getUUID(PHASESABER_TAG));
                if (previous != null && previous.getType() == type && previous.isAlive()) {
                    method(previous.getClass(), "recall", 0).invoke(previous);
                }
            }
            if (!player.level().addFreshEntity(projectile)) return false;
            UUID id = projectile.getUUID();
            data.putUUID(PHASESABER_TAG, id);
            return true;
        } catch (Throwable throwable) {
            disable(feature, throwable);
            return false;
        }
    }

    /** 按注册名加状态效果（血腥屠戮 confluence:blood_butchered、迷惑 confluence_magic_lib:confused）。 */
    public static boolean addEffect(LivingEntity target, ResourceLocation effectId, int duration, int amplifier, @Nullable Entity source) {
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.containsKey(effectId) ? ForgeRegistries.MOB_EFFECTS.getValue(effectId) : null;
        if (effect == null) {
            disable("effect/" + effectId, null);
            return false;
        }
        return target.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, false), source);
    }

    @Nullable
    public static MobEffectInstance getEffect(LivingEntity target, ResourceLocation effectId) {
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.containsKey(effectId) ? ForgeRegistries.MOB_EFFECTS.getValue(effectId) : null;
        return effect == null ? null : target.getEffect(effect);
    }

    @Nullable
    private static Item item(String path) {
        ResourceLocation id = new ResourceLocation(MOD_ID, path);
        return ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
    }

    @Nullable
    private static EntityType<?> entityType(String path) {
        ResourceLocation id = new ResourceLocation(MOD_ID, path);
        return ForgeRegistries.ENTITY_TYPES.containsKey(id) ? ForgeRegistries.ENTITY_TYPES.getValue(id) : null;
    }

    private static void setRemainingHits(Entity entity, int hits) throws ReflectiveOperationException {
        Field field = remainingHitsField;
        if (field == null || !field.getDeclaringClass().isInstance(entity)) {
            field = findField(entity.getClass(), "remainingHits");
            remainingHitsField = field;
        }
        field.setInt(entity, hits);
    }

    private static Field findField(Class<?> start, String name) throws NoSuchFieldException {
        for (Class<?> type = start; type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new NoSuchFieldException(start.getName() + "#" + name);
    }

    /** 沿类层级按名称和参数个数找方法（含 protected、private），找到后缓存。 */
    private static Method method(Class<?> start, String name, int parameterCount) throws NoSuchMethodException {
        String key = start.getName() + "#" + name + "/" + parameterCount;
        Method cached = METHODS.get(key);
        if (cached != null) return cached;
        for (Class<?> type = start; type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == parameterCount && !method.isBridge()) {
                    method.setAccessible(true);
                    METHODS.put(key, method);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(key);
    }

    private static void disable(String feature, @Nullable Throwable throwable) {
        if (!DISABLED.add(feature)) return;
        if (throwable == null) {
            LOGGER.warn("[SenDims] Confluence sword bridge: {} is unavailable, related blade effects are disabled", feature);
        } else {
            LOGGER.warn("[SenDims] Confluence sword bridge: {} failed, related blade effects are disabled", feature, throwable);
        }
    }
}

package com.tonywww.slashblade_sendims.compat.confluence;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 汇流永夜刃的环斩（P9 的「永夜」SE、「永夜斩」SA）跟随拔刀剑这一刀的挥砍角度。
 * Confluence 原版的环以头部右侧、偏后半格为圈心，在视线高度绕身一圈，低头时前沿反而抬高。
 * 特供模组放出的环在武器物品上带 roll 标记（随实体生成数据同步到客户端），Confluence 每刻摆好位置后在这里改写：
 * 圈心在身前胸口高度，环面是视线方向所在的水平面绕视线轴转 roll 度（和拔刀剑斩击特效的 roll 一致），
 * 绕圈进度沿用 Confluence 的曲线。实体的朝向指向环外，Confluence 的伤害判定和拖尾都按它走。
 * Confluence 自己的永夜刃不带标记，不受影响。客户端渲染见 NightEdgeSwingRenderer。
 */
public final class NightEdgeSwing {
    public static final String ROLL_TAG = "sbsd_night_edge_roll";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROJECTILE_CLASS = "org.confluence.mod.common.entity.projectile.sword.NightEdgeProjectile";
    /** 圈心：沿视线往前 0.5 格，眼睛高度往下 0.35 格。 */
    private static final double CENTER_FORWARD = 0.5D;
    private static final double CENTER_DOWN = 0.35D;
    /** 环的半径：视线方向 1.5 格，侧向 1.2 格（Confluence 原值）。 */
    private static final double RADIUS_FORWARD = 1.5D;
    private static final double RADIUS_SIDE = 1.2D;
    /** 每个环的 roll；NaN 表示不是特供模组放出的。 */
    private static final Map<Entity, Float> ROLLS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Method weaponGetter;
    private static volatile Method yawSampler;
    private static volatile float maxTime = -1.0F;
    private static volatile boolean disabled;

    private NightEdgeSwing() {
    }

    /** 给即将放出的环的武器物品打上 roll 标记。 */
    public static void mark(ItemStack weapon, float roll) {
        weapon.getOrCreateTag().putFloat(ROLL_TAG, roll);
    }

    /** 特供模组放出的环返回它的 roll，其他（包括 Confluence 自己的永夜刃）返回 null。 */
    @Nullable
    public static Float roll(Entity projectile) {
        if (disabled) return null;
        Float roll = ROLLS.get(projectile);
        if (roll == null) {
            roll = readRoll(projectile);
            ROLLS.put(projectile, roll);
        }
        return roll.isNaN() ? null : roll;
    }

    /** Confluence 的永夜刃实体每刻摆好位置之后调用（NightEdgeProjectileMixin），两端都会执行。 */
    public static void afterTick(Entity projectile) {
        Float roll = roll(projectile);
        if (roll == null || !(projectile instanceof Projectile self) || !(self.getOwner() instanceof LivingEntity owner)) return;
        Float yaw = sampleYaw(Math.min(projectile.tickCount, maxTime()));
        if (yaw == null) return;
        Vec3 forward = Vec3.directionFromRotation(owner.getXRot(), owner.getYRot());
        Vec3 side = side(owner.getXRot(), owner.getYRot(), roll);
        double angle = Math.toRadians(yaw);
        double along = Math.cos(angle);
        double across = -Math.sin(angle);
        Vec3 point = center(owner, forward)
                .add(forward.scale(RADIUS_FORWARD * along))
                .add(side.scale(RADIUS_SIDE * across));
        Vec3 radial = forward.scale(along).add(side.scale(across));
        projectile.setPos(owner.position().add(point));
        projectile.setYRot((float) Math.toDegrees(Math.atan2(-radial.x, radial.z)));
        projectile.setXRot((float) Math.toDegrees(-Math.asin(Mth.clamp(radial.y, -1.0D, 1.0D))));
    }

    /** 圈心相对 owner 脚下的位置。 */
    public static Vec3 center(LivingEntity owner, Vec3 forward) {
        return new Vec3(0.0D, owner.getEyeHeight() - CENTER_DOWN, 0.0D).add(forward.scale(CENTER_FORWARD));
    }

    /** 环面的侧向轴：视线左方绕视线轴转 roll 度，正 roll 左侧抬起（拔刀剑斩击特效的 roll 方向）。 */
    public static Vec3 side(float xRot, float yRot, float roll) {
        Vec3 forward = Vec3.directionFromRotation(xRot, yRot);
        Vec3 up = Vec3.directionFromRotation(xRot - 90.0F, yRot);
        Vec3 left = up.cross(forward);
        double radians = Math.toRadians(roll);
        return left.scale(Math.cos(radians)).add(up.scale(Math.sin(radians)));
    }

    private static Float readRoll(Entity projectile) {
        try {
            Method getter = weaponGetter;
            if (getter == null) {
                getter = projectile.getClass().getMethod("getWeaponItem");
                weaponGetter = getter;
            }
            if (getter.invoke(projectile) instanceof ItemStack weapon) {
                CompoundTag tag = weapon.getTag();
                if (tag != null && tag.contains(ROLL_TAG, Tag.TAG_FLOAT)) return tag.getFloat(ROLL_TAG);
            }
            return Float.NaN;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disable(exception);
            return Float.NaN;
        }
    }

    @Nullable
    private static Float sampleYaw(float time) {
        try {
            Method sampler = yawSampler;
            if (sampler == null) {
                sampler = Class.forName(PROJECTILE_CLASS).getMethod("sampleYaw", float.class);
                yawSampler = sampler;
            }
            return (Float) sampler.invoke(null, time);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disable(exception);
            return null;
        }
    }

    private static float maxTime() {
        float time = maxTime;
        if (time < 0.0F) {
            try {
                time = (Float) Class.forName(PROJECTILE_CLASS).getMethod("maxTrailTime").invoke(null);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                time = 12.0F;
            }
            maxTime = time;
        }
        return time;
    }

    private static void disable(Throwable throwable) {
        if (disabled) return;
        disabled = true;
        LOGGER.warn("[SenDims] Night's Edge swing alignment failed, Confluence's default placement is used", throwable);
    }
}

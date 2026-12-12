package com.tonywww.slashblade_sendims.api;

import com.tonywww.slashblade_sendims.utils.SlashComboHolder;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 斩击命中所属的招式。
 * <p>
 * 斩击实体（{@link EntitySlashEffect} 及其子类）加入服务端世界时，记下发出者主手拔刀剑当时的招式
 * （{@code ISlashBladeState#getComboSeq()}）。这个斩击之后每次结算命中的期间（包括其中的 {@code hurtEnemy}、
 * {@code SlashBladeEvent.HitEvent} 和 {@code LivingHurtEvent}），{@link #current} 返回它记下的招式。
 * 斩击常在发出它的招式结束后一两刻才命中，这时刀的 {@code getComboSeq()} 已经是下一招，查这里不会差一招。
 * <ul>
 *     <li>拔刀技（SA）发出的斩击，记的是 SA 自己的招式。</li>
 *     <li>召唤剑、判决之斩等非斩击实体造成的伤害、非拔刀剑造成的伤害，返回 null。</li>
 *     <li>斩击生成时发出者主手不是拔刀剑，返回 null。</li>
 * </ul>
 * 招式只记在服务端的斩击实体上，不同步、不发包；斩击的生成时刻、存活时长、位置、朝向和渲染都不变。
 * 只在逻辑服务端有意义，按线程记录。
 */
public final class ComboHitContext {
    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

    private ComboHitContext() {
    }

    /**
     * attacker 此刻正由一个斩击实体造成命中时，返回该斩击生成时记下的招式；否则返回 null。
     */
    @Nullable
    public static ResourceLocation current(@Nullable LivingEntity attacker) {
        Scope scope = CURRENT.get();
        return scope != null && attacker != null && scope.attacker() == attacker ? scope.combo() : null;
    }

    /** 斩击实体加入服务端世界时调用：记下发出者主手拔刀剑当时的招式。 */
    public static void record(EntitySlashEffect slash) {
        if (slash.getShooter() instanceof LivingEntity shooter) {
            shooter.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                    .ifPresent(state -> ((SlashComboHolder) slash).sendims$setComboId(state.getComboSeq()));
        }
    }

    /**
     * 斩击实体每刻结算命中之前调用。返回进入前的上下文，结算完交给 {@link #exit} 恢复。
     * 客户端不设上下文。
     */
    @Nullable
    public static Scope enter(EntitySlashEffect slash) {
        Scope previous = CURRENT.get();
        if (!slash.level().isClientSide()) {
            CURRENT.set(new Scope(slash.getShooter(), ((SlashComboHolder) slash).sendims$getComboId()));
        }
        return previous;
    }

    public static void exit(@Nullable Scope previous) {
        CURRENT.set(previous);
    }

    /** 一次斩击结算的上下文：发出者和它记下的招式。 */
    public record Scope(@Nullable Entity attacker, @Nullable ResourceLocation combo) {
    }
}

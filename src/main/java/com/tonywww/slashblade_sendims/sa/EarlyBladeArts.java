package com.tonywww.slashblade_sendims.sa;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.network.SlashArtVfxPacket;
import com.tonywww.slashblade_sendims.se.NamelessSeries;
import com.tonywww.slashblade_sendims.utils.PositionedSlashes;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.slasharts.Drive;
import mods.flammpfeil.slashblade.util.TargetSelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 早期刀的 11 个剑技。招式进入时由 clickAction 调用一次，之后的每一拍都排进 {@link #BEATS}，
 * 放出后即使换招也会放完，施放者死亡或换维度才中断。
 * <p>
 * 画面全部在客户端按同一份时间表播放（{@code client/bladevfx/sa/EarlyArtScripts}），服务端只发一个 SA 包。
 * 物理段用隐藏的 {@link PositionedSlashes}，魔法段按同一个基础伤害折算；括号里的倍率是对单个目标打满时的合计。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class EarlyBladeArts {
    /** 画面脚本的 ID 前缀，与 SA 的 ID 分开，原生 SA 包不会重复触发画面。 */
    public static final String VFX = "vfx/";
    /** 「进化」的属性顺序，画面按同一顺序取配色和图案。 */
    public static final int FIRE = 0, WATER = 1, THUNDER = 2, ICE = 3, GRASS = 4, PSYCHIC = 5, DARK = 6, FAIRY = 7;

    private record Beat(LivingEntity user, ServerLevel level, long at, Runnable action) {
    }

    private static final List<Beat> BEATS = new ArrayList<>();

    private EarlyBladeArts() {
    }

    // ---------------------------------------------------------------- 物理

    /** 幽匿回响（4.5）：横斩 2.0，刀痕在 16、32 tick 后自行重斩 1.5、1.0，范围逐次扩大。 */
    public static void sculkEcho(LivingEntity user) {
        if (!start(user, "sculk_echo", null, 0)) return;
        Vec3 at = front(user, 1.6);
        after(user, 3, () -> {
            cut(user, at, 3.2, 2.0F).spawn();
            sound(user, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        });
        for (int echo = 1; echo <= 2; echo++) {
            int n = echo;
            after(user, 3 + 16 * n, () -> {
                cut(user, at, 3.2 + n, n == 1 ? 1.5F : 1.0F).spawn();
                sound(user, at, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.2F);
                sound(user, at, SoundEvents.SCULK_BLOCK_SPREAD, 1.0F, 0.8F);
            });
        }
    }

    /** 五瓣梅（3.0）：五刀各 0.45，花心 0.75。 */
    public static void fivePetalPlum(LivingEntity user) {
        if (!start(user, "five_petal_plum", null, 0)) return;
        Vec3 at = front(user, 2.2);
        for (int i = 0; i < 5; i++) {
            float pitch = 1.2F + i * 0.1F;
            after(user, 2 + i * 2, () -> {
                cut(user, at, 2.8, 0.45F).spawn();
                sound(user, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, pitch);
            });
        }
        after(user, 14, () -> {
            cut(user, at, 3.5, 0.75F).spawn();
            sound(user, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.9F);
        });
    }

    /** 幻影刃·结月（3.0）：一横一竖两道幻影刃，各 1.5。 */
    public static void yuzukiDrive(LivingEntity user) {
        if (!start(user, "yuzuki_drive", null, 0)) return;
        after(user, 3, () -> drive(user, 0.0F));
        after(user, 10, () -> drive(user, -90.0F));
    }

    private static void drive(LivingEntity user, float roll) {
        Drive.doSlash(user, roll, 12, Vec3.ZERO, false, 1.5D, 2.0F);
        sound(user, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.1F);
        sound(user, user.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, roll == 0.0F ? 1.0F : 1.4F);
    }

    /** 褪色二式（3.0）：横扫、反斩各 1.5，取无王三式的前两式。 */
    public static void fadedTwofold(LivingEntity user) {
        if (!start(user, "faded_twofold", null, 0)) return;
        for (int i = 0; i < 2; i++) {
            float pitch = i == 0 ? 0.65F : 0.8F;
            after(user, 4 + i * 6, () -> {
                cut(user, front(user, 1.2), 4.0, 1.5F).spawn();
                sound(user, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, pitch);
            });
        }
    }

    /** 鄂噬（5.0）：先把前方的敌人拽到身前，再上下各 2.5 同时合拢。 */
    public static void orochiBite(LivingEntity user) {
        if (!start(user, "orochi_bite", null, 0)) return;
        sound(user, user.position(), SoundEvents.PHANTOM_AMBIENT, 1.0F, 0.5F);
        for (int t = 2; t <= 6; t += 2) after(user, t, () -> {
            Vec3 mouth = front(user, 2.0);
            for (LivingEntity target : around(user, front(user, 3.5), 4.5)) {
                double give = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                if (give <= 0.0D) continue;
                target.setDeltaMovement(mouth.subtract(center(target)).scale(0.35D * Math.min(1.0D, give)));
                target.hurtMarked = true;
            }
        });
        after(user, 9, () -> {
            Vec3 mouth = front(user, 2.0);
            cut(user, mouth.add(0, 0.6, 0), 3.0, 2.5F).spawn();
            cut(user, mouth.add(0, -0.6, 0), 3.0, 2.5F).spawn();
            sound(user, mouth, SoundEvents.EVOKER_FANGS_ATTACK, 1.4F, 0.6F);
            sound(user, mouth, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.6F);
        });
    }

    /** 进化（3.5）：三刀 1.0、1.0、1.5，附带随机一种属性。 */
    public static void evolution(LivingEntity user) {
        int element = user.getRandom().nextInt(8);
        if (!start(user, "evolution", null, element)) return;
        sound(user, user.position(), SoundEvents.PLAYER_LEVELUP, 0.7F, 1.6F);
        for (int i = 0; i < 3; i++) {
            boolean last = i == 2;
            after(user, new int[]{1, 6, 13}[i], () -> {
                cut(user, front(user, 1.4), 3.2, last && element != THUNDER ? 1.5F : 1.0F)
                        .onHit(target -> infuse(user, target, element, last)).spawn();
                sound(user, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, last ? 0.8F : 1.1F);
            });
        }
        if (element == FAIRY) after(user, 14, () -> List.copyOf(user.getActiveEffects()).forEach(effect -> {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) user.removeEffect(effect.getEffect());
        }));
    }

    private static void infuse(LivingEntity user, LivingEntity target, int element, boolean last) {
        switch (element) {
            case FIRE -> target.setSecondsOnFire(4);
            case WATER -> target.knockback(last ? 1.2D : 0.5D, user.getX() - target.getX(), user.getZ() - target.getZ());
            case THUNDER -> {
                // 落雷顶替第三刀的 0.5，总倍率不变
                if (last) hurt(user, target, 0.5F, bolt(user));
            }
            case ICE -> {
                target.setTicksFrozen(target.getTicksRequiredToFreeze() + 60);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), user);
            }
            case GRASS -> user.heal(user.getMaxHealth() * 0.02F);
            case PSYCHIC -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0), user);
            case DARK -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), user);
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- 魔法

    /** 杏流「落叶」（4.0）：8 片银杏叶依次落在目标身上，每片 0.5；对亡灵 1.5 倍。 */
    public static void ginkgoFall(LivingEntity user) {
        LivingEntity target = aim(user, 14.0);
        if (!start(user, "ginkgo_fall", target, 0)) return;
        Vec3[] at = {ground(user, 5.0)};
        for (int i = 0; i < 8; i++) after(user, 16 + i * 2, () -> {
            follow(at, target);
            for (LivingEntity hit : around(user, at[0].add(0, 1, 0), 2.0)) {
                magic(user, hit, hit.getMobType() == MobType.UNDEAD ? 0.75F : 0.5F);
            }
            sound(user, at[0], SoundEvents.AZALEA_LEAVES_BREAK, 0.9F, 1.3F);
        });
    }

    /** 鬼哭（3.6，周围全体）：三圈鬼火向外扩散，每圈扫到时 1.2，附加 2 秒缓慢与虚弱。 */
    public static void ghostWail(LivingEntity user) {
        if (!start(user, "ghost_wail", null, 0)) return;
        for (int ring = 0; ring < 3; ring++) {
            Set<LivingEntity> hit = new HashSet<>();
            int begin = 4 + ring * 6;
            after(user, begin, () -> sound(user, user.position(), SoundEvents.SOUL_ESCAPE, 3.0F, 0.6F));
            after(user, begin, () -> sound(user, user.position(), SoundEvents.VEX_CHARGE, 0.7F, 0.5F));
            for (int step = 1; step <= 6; step++) {
                double radius = 1.0 + step * 0.9;
                after(user, begin + step, () -> {
                    for (LivingEntity target : around(user, center(user), radius)) {
                        if (!hit.add(target)) continue;
                        magic(user, target, 1.2F);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), user);
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0), user);
                    }
                });
            }
        }
    }

    /** 鸦羽（4.5）：后跃，9 枚黑羽各 0.5，追踪锁定目标；没有锁定时按扇形各找自己那一路上的敌人。 */
    public static void crowFeathers(LivingEntity user) {
        LivingEntity locked = locked(user);
        if (!start(user, "crow_feathers", locked, 0)) return;
        Vec3 look = user.getLookAngle();
        after(user, 1, () -> {
            if (user.onGround()) {
                Vec3 back = new Vec3(look.x, 0, look.z).normalize().scale(-0.8);
                user.setDeltaMovement(back.x, 0.42, back.z);
                user.hurtMarked = true;
            }
            sound(user, user.position(), SoundEvents.PHANTOM_FLAP, 1.2F, 1.2F);
        });
        for (int i = 0; i < 9; i++) {
            Vec3 lane = look.yRot((i - 4) * -0.16F);
            after(user, 5 + i, () -> {
                LivingEntity target = locked != null && locked.isAlive() ? locked : lane(user, lane);
                sound(user, user.position(), SoundEvents.ARROW_SHOOT, 0.5F, 1.7F);
                if (target == null) return;
                after(user, flight(user, target), () -> {
                    if (!target.isAlive()) return;
                    magic(user, target, 0.5F);
                    if (target != locked) visual(user, "feather_hit", target, 0);
                });
            });
        }
    }

    /** 羽毛的飞行时间，客户端按同一公式算。 */
    public static int flight(Entity from, Entity to) {
        return Math.max(3, Math.min(9, (int) (from.distanceTo(to) / 2.2F)));
    }

    /** 丛云（7.0）：目标上空聚云，10 把雨剑各 0.5，最后一道落雷 2.0。 */
    public static void gatheringClouds(LivingEntity user) {
        LivingEntity target = aim(user, 18.0);
        if (!start(user, "gathering_clouds", target, 0)) return;
        Vec3[] at = {ground(user, 6.0)};
        after(user, 4, () -> sound(user, at[0], SoundEvents.WEATHER_RAIN, 1.0F, 0.8F));
        for (int i = 0; i < 10; i++) after(user, 15 + i * 2, () -> {
            follow(at, target);
            for (LivingEntity hit : around(user, at[0].add(0, 1, 0), 3.2)) magic(user, hit, 0.5F);
            sound(user, at[0], SoundEvents.TRIDENT_HIT, 0.5F, 1.5F);
        });
        after(user, 38, () -> {
            follow(at, target);
            for (LivingEntity hit : around(user, at[0].add(0, 1, 0), 3.2)) hurt(user, hit, 2.0F, bolt(user));
            sound(user, at[0], SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F, 1.2F);
            sound(user, at[0], SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F, 1.0F);
        });
    }

    /** 狐火（4.2）：6 团狐火绕身一周后飞向附近的敌人，每团 0.7 并点燃 3 秒。 */
    public static void foxFire(LivingEntity user) {
        LivingEntity locked = locked(user);
        if (!start(user, "fox_fire", null, 0)) return;
        sound(user, user.position(), SoundEvents.FIRECHARGE_USE, 0.8F, 1.5F);
        after(user, 16, () -> {
            List<LivingEntity> near = around(user, center(user), 10.0);
            near.sort(Comparator.comparingDouble(e -> e == locked ? -1.0 : e.distanceToSqr(user)));
            if (near.isEmpty()) {
                visual(user, "fox_fire_fly", null, 63);
                return;
            }
            int count = Math.min(6, near.size());
            for (int n = 0; n < count; n++) {
                LivingEntity target = near.get(n);
                int mask = 0;
                for (int flame = n; flame < 6; flame += count) {
                    mask |= 1 << flame;
                    after(user, flame * 2 + 6, () -> {
                        if (!target.isAlive()) return;
                        magic(user, target, 0.7F);
                        target.setSecondsOnFire(3);
                        sound(user, target.position(), SoundEvents.FIRECHARGE_USE, 0.6F, 1.8F);
                    });
                }
                visual(user, "fox_fire_fly", target, mask);
            }
        });
    }

    // ---------------------------------------------------------------- 工具

    /** 开始一次施放：只在服务端执行，并把画面发给周围玩家。 */
    private static boolean start(LivingEntity user, String art, LivingEntity target, int param) {
        if (!(user.level() instanceof ServerLevel)) return false;
        visual(user, art, target, param);
        return true;
    }

    private static void visual(LivingEntity user, String art, LivingEntity target, int param) {
        if (!BladeVfxTable.enabled()) return;
        SenDims.NETWORK.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> user),
                new SlashArtVfxPacket(user.getId(), SenDims.prefix(VFX + art), SenDims.prefix(art), param + 1,
                        target == null ? -1 : target.getId()));
    }

    private static void after(LivingEntity user, int ticks, Runnable action) {
        ServerLevel level = (ServerLevel) user.level();
        BEATS.add(new Beat(user, level, level.getGameTime() + ticks, action));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || BEATS.isEmpty()) return;
        List<Beat> due = new ArrayList<>();
        BEATS.removeIf(beat -> {
            if (!beat.user.isAlive() || beat.user.isRemoved() || beat.user.level() != beat.level) return true;
            return beat.level.getGameTime() >= beat.at && due.add(beat);
        });
        for (Beat beat : due) beat.action.run();
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        BEATS.clear();
    }

    /** 视线前方 distance 格、胸口高度。 */
    private static Vec3 front(LivingEntity user, double distance) {
        return user.position().add(0, user.getEyeHeight() * 0.75, 0).add(user.getLookAngle().scale(distance));
    }

    private static Vec3 ground(LivingEntity user, double distance) {
        return user.position().add(Vec3.directionFromRotation(0, user.getYRot()).scale(distance));
    }

    private static Vec3 center(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static void follow(Vec3[] at, LivingEntity target) {
        if (target != null && target.isAlive()) at[0] = target.position();
    }

    /**
     * 一段看不见的原生斩击：伤害、命中特效、附魔都按普通斩击结算。
     * SlashEffectDamageMixin 会给每个斩击实体的倍率加 0.25，这里先扣掉，打出来正好是 ratio。
     */
    private static PositionedSlashes.Builder cut(LivingEntity user, Vec3 at, double radius, float ratio) {
        return PositionedSlashes.at(user, at).hidden().radius(radius).lifetime(4).ratio(ratio - 0.25F);
    }

    private static DamageSource bolt(LivingEntity user) {
        return new DamageSource(user.damageSources().lightningBolt().typeHolder(), user);
    }

    private static void magic(LivingEntity user, LivingEntity target, float ratio) {
        hurt(user, target, ratio, user.damageSources().indirectMagic(user, user));
    }

    /** 多段伤害不推动目标。 */
    private static void hurt(LivingEntity user, LivingEntity target, float ratio, DamageSource source) {
        double base = SukunaCombat.base(user, target);
        if (base <= 0.0D) return;
        Vec3 motion = target.getDeltaMovement();
        target.invulnerableTime = 0;
        target.hurt(source, (float) (base * ratio));
        target.setDeltaMovement(motion);
    }

    private static boolean enemy(LivingEntity user, LivingEntity target) {
        return target != user && target.isAlive() && TargetSelector.getAreaAttackPredicate(0.0D).test(user, target);
    }

    private static List<LivingEntity> around(LivingEntity user, Vec3 at, double radius) {
        return user.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                target -> enemy(user, target) && target.getBoundingBox().distanceToSqr(at) <= radius * radius);
    }

    private static LivingEntity locked(LivingEntity user) {
        ISlashBladeState state = NamelessSeries.getBladeState(user);
        Entity target = state == null ? null : state.getTargetEntity(user.level());
        if (target instanceof PartEntity<?> part) target = part.getParent();
        return target instanceof LivingEntity living && living.isAlive() && living.distanceToSqr(user) < 32 * 32 ? living : null;
    }

    /** 锁定目标；没有锁定时取视线附近最近的敌人。 */
    private static LivingEntity aim(LivingEntity user, double range) {
        LivingEntity locked = locked(user);
        return locked != null ? locked : inCone(user, user.getLookAngle(), range, 0.7);
    }

    private static LivingEntity lane(LivingEntity user, Vec3 direction) {
        return inCone(user, direction, 16.0, 0.985);
    }

    private static LivingEntity inCone(LivingEntity user, Vec3 direction, double range, double cos) {
        Vec3 eye = user.getEyePosition();
        return around(user, eye, range).stream()
                .filter(target -> center(target).subtract(eye).normalize().dot(direction) >= cos && user.hasLineOfSight(target))
                .min(Comparator.comparingDouble(target -> target.distanceToSqr(user))).orElse(null);
    }

    private static void sound(LivingEntity user, Vec3 at, SoundEvent sound, float volume, float pitch) {
        user.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}

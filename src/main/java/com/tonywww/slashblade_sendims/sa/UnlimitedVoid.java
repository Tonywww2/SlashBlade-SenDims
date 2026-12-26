package com.tonywww.slashblade_sendims.sa;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.api.leader.LeaderApi;
import com.tonywww.slashblade_sendims.network.UnlimitedVoidPacket;
import com.tonywww.slashblade_sendims.registeries.SBSDMobEffects;
import com.tonywww.slashblade_sendims.registeries.SBSDTags;
import com.tonywww.slashblade_sendims.se.NamelessSeries;
import mods.flammpfeil.slashblade.util.TargetSelector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 无量空处。起点固定，持刀者可以在域内继续出刀，每次展开独立累计敌人的信息层数。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class UnlimitedVoid {
    public static final ResourceLocation ID = SenDims.prefix("unlimited_void");
    public static final double RADIUS = 12.0D;
    public static final int INTERVAL = 10;
    public static final int LAYERS = 6;
    public static final int DURATION = INTERVAL * LAYERS;
    private static final int REFRESH = 5;
    private static final Map<UUID, Domain> DOMAINS = new HashMap<>();
    private static long sequence;

    private UnlimitedVoid() {}

    private static final class Domain {
        final long id = ++sequence;
        final ServerLevel level;
        final LivingEntity user;
        final ItemStack blade;
        final long started;
        final Vec3 origin;
        final AABB bounds;
        final float yaw;
        final Map<UUID, Integer> layers = new HashMap<>();

        Domain(ServerLevel level, LivingEntity user) {
            this.level = level;
            this.user = user;
            blade = user.getMainHandItem();
            started = level.getGameTime();
            origin = user.getBoundingBox().getCenter();
            bounds = new AABB(origin, origin).inflate(RADIUS);
            yaw = user.getYRot();
        }

        boolean valid() {
            if (user.isRemoved() || !user.isAlive() || user.isSpectator() || user.level() != level
                    || user.getMainHandItem() != blade || user.getBoundingBox().getCenter().distanceToSqr(origin) > RADIUS * RADIUS)
                return false;
            var state = NamelessSeries.getBladeState(user);
            return state != null && !state.isBroken() && !state.isSealed() && ID.equals(state.getSlashArtsKey());
        }

        void visual(int age) {
            UnlimitedVoidPacket.send(level, id, origin, yaw, age, user.getUUID());
        }

        void sound(SoundEvent sound, float volume, float pitch) {
            level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.PLAYERS, volume, pitch);
        }

        List<LivingEntity> targets() {
            var area = TargetSelector.getAreaAttackPredicate(0.0D);
            return level.getEntitiesOfClass(LivingEntity.class, bounds, target ->
                    target.getBoundingBox().distanceToSqr(origin) <= RADIUS * RADIUS
                    && !target.isInvulnerable() && SukunaCombat.enemy(user, target) && area.test(user, target)
                    && (!(user instanceof Player p && target instanceof Player t)
                    || level.getServer().isPvpAllowed() && p.canHarmPlayer(t)));
        }

        void pulse(int age) {
            boolean imprint = age % INTERVAL == 0;
            for (LivingEntity target : targets()) {
                if (imprint) layers.merge(target.getUUID(), 1, Integer::sum);
                // 用短效凝滞代替关 AI。提前中断时自然失效，不清别人的领域或真·次元斩。
                boolean partial = target instanceof Player || target.getType().is(Tags.EntityTypes.BOSSES)
                        || target.getType().is(SBSDTags.EntityTypes.BLADE_KNOCKBACK_IMMUNE) || LeaderApi.isLeader(target);
                var stasis = SBSDMobEffects.DIMENSION_STASIS.get();
                target.addEffect(new MobEffectInstance(stasis, REFRESH + 1, partial ? 0 : 1, false, false, true), user);
                if (!partial && target.hasEffect(stasis)) target.setDeltaMovement(Vec3.ZERO);
            }
            if (age % 20 == 0) visual(age);
            if (age == 0) sound(SoundEvents.BEACON_ACTIVATE, 1.0F, 0.55F);
            if (imprint) sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.72F, 0.65F + (age / INTERVAL) * 0.16F);
        }

        void collapse() {
            visual(DURATION);
            sound(SoundEvents.WARDEN_SONIC_BOOM, 0.8F, 1.35F);
            sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.75F);
            for (LivingEntity target : targets()) {
                int count = layers.getOrDefault(target.getUUID(), 0);
                if (count == 0) continue;
                if (!valid()) break;
                SukunaCombat.magicCut(user, target, SukunaCombat.base(user, target), count);
            }
        }
    }

    static boolean active(LivingEntity user) {
        return DOMAINS.containsKey(user.getUUID());
    }

    /** 原生招式已切入，扣费及优先级判定已经通过。 */
    public static void begin(LivingEntity user) {
        if (!(user.level() instanceof ServerLevel level) || active(user)) return;
        var state = NamelessSeries.getBladeState(user);
        if (state == null || !ID.equals(state.getComboSeq())) return;
        Domain domain = new Domain(level, user);
        if (!domain.valid()) return;
        DOMAINS.put(user.getUUID(), domain);
        domain.pulse(0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || DOMAINS.isEmpty()) return;
        for (Domain domain : List.copyOf(DOMAINS.values())) {
            UUID owner = domain.user.getUUID();
            if (DOMAINS.get(owner) != domain) continue;
            long age = domain.level.getGameTime() - domain.started;
            if (!domain.valid()) {
                DOMAINS.remove(owner);
                domain.visual(UnlimitedVoidPacket.CANCEL);
            } else if (age >= DURATION) {
                DOMAINS.remove(owner);
                domain.collapse();
            } else if (age > 0 && age % REFRESH == 0) {
                domain.pulse((int) age);
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Domain domain = DOMAINS.remove(event.getEntity().getUUID());
        if (domain != null) domain.visual(UnlimitedVoidPacket.CANCEL);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        DOMAINS.clear();
    }
}

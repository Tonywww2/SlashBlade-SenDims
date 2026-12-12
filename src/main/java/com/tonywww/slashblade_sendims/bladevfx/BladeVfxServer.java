package com.tonywww.slashblade_sendims.bladevfx;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.network.BladeHitVfxPacket;
import com.tonywww.slashblade_sendims.network.SlashArtVfxPacket;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.slasharts.SlashArts;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 刀特效的服务端：收集新特效刀的命中，每 tick 结束时按持刀者合成一个命中包发出去；
 * SA 施放时立刻发 SA 包。只在服务端运行，伤害与判定不受影响。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BladeVfxServer {
    /** 连段收尾的招式：A4、EX、A5、B7、C、空中连段末段、上挑、下劈落地、急袭收尾、升星。 */
    private static final Set<String> FINISHERS = Set.of("combo_a4", "combo_a4_ex", "combo_a5", "combo_b7", "combo_c",
            "aerial_rave_a3", "aerial_rave_b4", "upperslash", "upperslash_jump", "aerial_cleave_landing",
            "rapid_slash_end", "rising_star");
    /** SA 施放后这么多 tick 内的命中算作 SA 命中。 */
    private static final int SA_WINDOW = 30;

    private static final Map<LivingEntity, Pending> PENDING = new IdentityHashMap<>();
    private static final Map<LivingEntity, Long> CRIT = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> SLASH_ART = new WeakHashMap<>();

    private BladeVfxServer() {
    }

    private static final class Pending {
        final LivingEntity user;
        final List<Integer> targets = new ArrayList<>();
        final List<Float> points = new ArrayList<>();

        Pending(LivingEntity user) {
            this.user = user;
        }
    }

    @SubscribeEvent
    public static void hit(SlashBladeEvent.HitEvent event) {
        LivingEntity user = event.getUser();
        LivingEntity target = event.getTarget();
        if (user == null || target == null || user.level().isClientSide || !BladeVfxTable.enabled()) return;
        if (BladeVfxTable.lookup(event.getBlade()) == null) return;
        Pending pending = PENDING.computeIfAbsent(user, Pending::new);
        if (pending.targets.size() >= BladeHitVfxPacket.MAX_TARGETS || pending.targets.contains(target.getId())) return;
        AABB box = target.getBoundingBox();
        Vec3 center = box.getCenter();
        Vec3 toUser = user.getEyePosition().subtract(center);
        double len = toUser.length();
        Vec3 point = len < 1.0E-4 ? center : center.add(toUser.scale(Math.min(box.getXsize() * 0.5, 0.7) / len));
        pending.targets.add(target.getId());
        pending.points.add((float) point.x);
        pending.points.add((float) point.y);
        pending.points.add((float) point.z);
    }

    @SubscribeEvent
    public static void slash(SlashBladeEvent.DoSlashEvent event) {
        LivingEntity user = event.getUser();
        if (user != null && !user.level().isClientSide && event.isCritical()) {
            CRIT.put(user, user.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void slashArt(SlashBladeEvent.PerformSlashArtEvent event) {
        LivingEntity user = event.getEntityLiving();
        if (user == null || user.level().isClientSide || !BladeVfxTable.enabled()) return;
        if (event.getType() == SlashArts.ArtsType.Fail) return;
        SLASH_ART.put(user, user.level().getGameTime());
        ResourceLocation art = event.getSlashBladeState().getSlashArtsKey();
        ResourceLocation combo = event.getComboState();
        if (art == null || combo == null) return;
        Entity target = event.getSlashBladeState().getTargetEntity(user.level());
        SenDims.NETWORK.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> user),
                new SlashArtVfxPacket(user.getId(), art, combo, event.getType().ordinal(),
                        target == null ? -1 : target.getId()));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        for (Pending pending : PENDING.values()) {
            LivingEntity user = pending.user;
            if (user.isRemoved()) continue;
            long now = user.level().getGameTime();
            int flags = 0;
            Long crit = CRIT.get(user);
            if (crit != null && now - crit <= 2) flags |= BladeHitVfxPacket.CRIT;
            Long art = SLASH_ART.get(user);
            if (art != null && now - art <= SA_WINDOW) flags |= BladeHitVfxPacket.SLASH_ART;
            ResourceLocation combo = user.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                    .map(s -> s.getComboSeq()).orElse(null);
            if (combo != null && FINISHERS.contains(combo.getPath())) flags |= BladeHitVfxPacket.FINISHER;
            int n = pending.targets.size();
            int[] targets = new int[n];
            float[] points = new float[n * 3];
            for (int i = 0; i < n; i++) targets[i] = pending.targets.get(i);
            for (int i = 0; i < n * 3; i++) points[i] = pending.points.get(i);
            SenDims.NETWORK.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> user),
                    new BladeHitVfxPacket(user.getId(), flags, targets, points));
        }
        PENDING.clear();
    }
}

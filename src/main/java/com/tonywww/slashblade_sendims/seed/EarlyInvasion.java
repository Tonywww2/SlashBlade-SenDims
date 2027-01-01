package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.mod.util.ModUtils;

import java.util.Set;

/** A persisted, pre-Hardmode replacement wave. No global progression flags are faked. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class EarlyInvasion {
    private EarlyInvasion() {}

    private static final String MARKER = "sdbf.invasion";
    private static final String CLOCK = "sdbf_early_invasion";
    private static final ResourceLocation[] SCOUTS = {
            new ResourceLocation("confluence", "possessed_armor"),
            new ResourceLocation("confluence", "armored_skeleton"),
            new ResourceLocation("confluence", "werewolf")
    };

    // Positive list of ordinary field enemies only. This avoids quest entities, elites and multipart mobs.
    private static final Set<String> ELIGIBLE = Set.of(
            "minecraft:zombie", "minecraft:husk", "minecraft:stray", "minecraft:skeleton", "minecraft:witch",
            "minecraft:creeper", "minecraft:spider", "minecraft:cave_spider", "minecraft:drowned",
            "minecraft:piglin", "minecraft:zombified_piglin", "minecraft:hoglin", "minecraft:blaze",
            "minecraft:wither_skeleton", "minecraft:magma_cube", "minecraft:slime",
            "tofucraft:shudofuspider", "tofucraft:tofuspider", "tofucraft:tofucreeper",
            "tofucraft:fukumame_thower", "tofucraft:zundamite", "tofucraft:tofuslime",
            "twilightforest:kobold", "twilightforest:redcap", "twilightforest:fire_beetle",
            "twilightforest:skeleton_druid", "twilightforest:redcap_sapper", "twilightforest:wraith",
            "aether:blue_swet", "aether:cockatrice", "aether:aechor_plant", "aether:zephyr",
            "deep_aether:venomite", "aether:evil_whirlwind", "ad_astra:star_crawler", "ad_astra:corrupted_lunarian",
            "confluence:blue_slime", "confluence:purple_slime", "confluence:green_slime", "confluence:red_slime",
            "confluence:yellow_slime", "confluence:black_slime", "confluence:jungle_slime", "confluence:ice_slime",
            "confluence:desert_slime", "confluence:swamp_slime", "confluence:giant_shelly", "confluence:cave_bat",
            "confluence:giant_bat", "confluence:spore_skeleton", "confluence:spore_zombie",
            "confluence:hat_spore_zombie", "confluence:granite_elemental", "confluence:hornet",
            "confluence:hat_zombie", "confluence:zombie", "confluence:rock_golem", "confluence:giant_fungi_bulb"
    );

    private enum Area {
        ISLAND(10, 1.25, 1.10, 2), DEEP(20, 1.30, 1.15, 2),
        MIDDLE(25, 1.35, 1.15, 3), NETHER(35, 1.40, 1.20, 3);

        final int chance, limit;
        final double health, attack;
        Area(int chance, double health, double attack, int limit) {
            this.chance = chance;
            this.health = health;
            this.attack = attack;
            this.limit = limit;
        }
        static Area at(Level level) {
            return switch (level.dimension().location().toString()) {
                case "minecraft:overworld", "tofucraft:tofu_world" -> ISLAND;
                case "sdbf:deep_realm_level_1" -> DEEP;
                case "twilightforest:twilight_forest", "aether:the_aether", "ad_astra:moon" -> MIDDLE;
                case "minecraft:the_nether" -> NETHER;
                default -> null;
            };
        }
    }

    private static final class Clock extends SavedData {
        final long start;
        boolean warned;
        Clock(long start, boolean warned) {
            this.start = start;
            this.warned = warned;
        }

        @Override public CompoundTag save(CompoundTag out) {
            out.putLong("start", start);
            out.putBoolean("warned", warned);
            return out;
        }
    }

    private static Clock clock(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                n -> new Clock(n.getLong("start"), n.getBoolean("warned")), () -> {
                    Clock c = new Clock(overworld.getGameTime(), false);
                    c.setDirty();
                    return c;
                }, CLOCK);
    }

    public static boolean onLogin(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (!SeedRules.easy(overworld)) return false;
        if (!ModUtils.isHardmode()) clock(overworld);
        return true;
    }

    @SubscribeEvent
    public static void warning(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD
                || !SeedRules.easy(level) || level.getServer().getPlayerCount() == 0 || ModUtils.isHardmode()) return;
        Clock c = clock(level);
        if (c.warned || level.getGameTime() - c.start < 500) return;
        c.warned = true;
        c.setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("sdbf.seed.action.early").withStyle(net.minecraft.ChatFormatting.GOLD), false);
    }

    public static boolean scout(Entity mob) {
        return mob instanceof Mob && mob.getPersistentData().contains(MARKER);
    }

    /** The same stage, area and random attribute pipeline as the host, including first-hit rebinding. */
    public static String sourceId(LivingEntity mob, String normal) {
        return scout(mob) ? mob.getPersistentData().getCompound(MARKER).getString("id") : normal;
    }

    public static double factor(LivingEntity mob, String stat) {
        return scout(mob) ? mob.getPersistentData().getCompound(MARKER).getDouble(stat) : 1.0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void replace(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof Mob original)
                || !(event.getLevel() instanceof ServerLevel level) || original.getSpawnType() != MobSpawnType.NATURAL
                || !SeedRules.easy(level) || level.getServer().getPlayerCount() == 0 || ModUtils.isHardmode() || original.isSpawnCancelled()
                || original.hasCustomName() || original.isPassenger() || original.isVehicle()
                || original.isPersistenceRequired() || original.isBaby() || !original.getTags().isEmpty()) return;
        var data = original.getPersistentData();
        if (data.contains(MARKER) || data.getBoolean("apoth.boss") || data.contains("gateways.owner")
                || data.getBoolean("apoth.elite") || data.contains("apoth.affix_data")) return;
        Area area = Area.at(level);
        if (area == null || level.random.nextInt(100) >= area.chance) return;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(original.getType()).toString();
        if (!ELIGIBLE.contains(id)) return;
        var overworld = level.getServer().overworld();
        if (overworld.getGameTime() - clock(overworld).start < 600) return;
        if (level.dimension() == Level.OVERWORLD && (original.getY() < 280 ||
                BeeGroves.nearIsland(level, original.blockPosition(), 32))) return;
        if (level.getEntitiesOfClass(Mob.class, original.getBoundingBox().inflate(32),
                other -> scout(other) && other.isAlive() && original.distanceToSqr(other) <= 1024).size() >= area.limit) return;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(SCOUTS[level.random.nextInt(SCOUTS.length)]);
        if (type == null || !(type.create(level) instanceof Mob replacement)) return;
        replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
        if (!level.noCollision(replacement)) return;
        CompoundTag mark = new CompoundTag();
        mark.putString("id", id);
        mark.putString("loot", original.getLootTable().toString());
        mark.putInt("xp", original.getExperienceReward());
        mark.putDouble("attack", area.attack);
        mark.putDouble("health", area.health);
        replacement.getPersistentData().put(MARKER, mark);
        replacement.finalizeSpawn(level, level.getCurrentDifficultyAt(original.blockPosition()), MobSpawnType.EVENT, null, null);
        replacement.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) replacement.setDropChance(slot, 0.0F);
        if (!replacement.isSpawnCancelled() && level.addFreshEntity(replacement)) event.setCanceled(true);
    }

    public static ResourceLocation sourceLoot(Mob mob) {
        return new ResourceLocation(mob.getPersistentData().getCompound(MARKER).getString("loot"));
    }

    /** Credit the ordinary mob for kill statistics and advancement criteria. No placeholder joins the level. */
    public static Entity killCredit(Entity target) {
        if (!scout(target) || !(target.level() instanceof ServerLevel level)) return target;
        String source = target.getPersistentData().getCompound(MARKER).getString("id");
        Entity host = EntityType.byString(source).map(type -> type.create(level)).orElse(null);
        if (host == null) return target;
        host.copyPosition(target);
        return host;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void experience(LivingExperienceDropEvent event) {
        var mob = event.getEntity();
        if (scout(mob) && event.getDroppedExperience() > 0)
            event.setDroppedExperience(Math.round(mob.getPersistentData().getCompound(MARKER).getInt("xp") * 1.5f));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drops(LivingDropsEvent event) {
        if (!scout(event.getEntity())) return;
        // Capturing enchants and other late loot injections must not yield a Hardmode mob.
        event.getDrops().removeIf(item -> {
            var stack = item.getItem();
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            return stack.getItem() instanceof SpawnEggItem || id.getPath().endsWith("_spawn_egg")
                    || id.getPath().contains("soul_vial")
                    || id.getNamespace().equals("confluence") && (id.getPath().startsWith("soul_of_")
                    || id.getPath().equals("adhesive_bandage") || id.getPath().equals("armor_polish"))
                    || id.getNamespace().equals("terra_curio") && id.getPath().equals("moon_charm");
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void capture(PlayerInteractEvent.EntityInteract event) {
        if (!scout(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void captureAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!scout(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void preventConversion(LivingConversionEvent.Pre event) {
        if (scout(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void combat(LivingHurtEvent event) {
        // The visitors replace oxygen-safe native enemies. Do not change space survival for their real counterparts.
        if (scout(event.getEntity()) && event.getEntity().level().dimension().location().toString().equals("ad_astra:moon")) {
            String type = event.getSource().getMsgId();
            if (type.equals("oxygen") || type.equals("freeze")) event.setCanceled(true);
        }
        if (event.getSource().getEntity() instanceof Mob attacker && scout(attacker)) {
            var damage = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
            if (damage != null && event.getAmount() > damage.getValue())
                event.setAmount((float) damage.getValue());
        }
    }
}

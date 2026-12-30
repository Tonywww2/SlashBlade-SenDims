package com.tonywww.slashblade_sendims.compat.confluence;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 召唤物和原生事件在各自入口判定。这里兜住刷怪笼、其他模组生成和传送，不清除存档实体。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class ConfluenceBossDimensions {
    public static final ResourceKey<Level> DEEP_TWO = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation("sdbf", "deep_realm_level_2"));

    private static final TagKey<Biome> HALLOW = TagKey.create(
            Registries.BIOME, new ResourceLocation("confluence", "the_hallow"));

    private ConfluenceBossDimensions() {}

    // 草蛉死亡处和女皇生成处相差四格。群系垂直交界处应以草蛉为准。
    private static final String HALLOW_CHECKED = "sdbf:lacewing_hallow_checked";

    public static void markLacewingSummon(Entity queen) {
        queen.getPersistentData().putBoolean(HALLOW_CHECKED, true);
    }

    private static boolean summonedInHallow(Entity entity) {
        var data = entity.getPersistentData();
        if (data.getBoolean(HALLOW_CHECKED)) {
            data.remove(HALLOW_CHECKED);
            return true;
        }
        return entity.level().getBiome(entity.blockPosition()).is(HALLOW);
    }

    private static boolean blocked(Entity entity, ResourceKey<Level> dimension, boolean spawning) {
        if (!(entity instanceof Mob)) return false;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (id == null || !"confluence".equals(id.getNamespace())) return false;
        return switch (id.getPath()) {
            case "the_destroyer", "retinazer", "spazmatism", "skeletron_prime" -> dimension != DEEP_TWO;
            case "empress_of_light" -> dimension != Level.OVERWORLD
                    || spawning && !summonedInHallow(entity);
            default -> false;
        };
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && !event.getLevel().isClientSide()
                && blocked(event.getEntity(), event.getLevel().dimension(), true)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (blocked(event.getEntity(), event.getDimension(), false)) event.setCanceled(true);
    }
}

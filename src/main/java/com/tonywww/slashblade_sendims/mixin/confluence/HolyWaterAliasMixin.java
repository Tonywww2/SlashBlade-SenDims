package com.tonywww.slashblade_sendims.mixin.confluence;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

/** 旧存档把圣水迁移到 Terra Curio 后，汇流又用原名注册了投掷物。 */
@Mixin(value = ForgeHooks.class, remap = false)
public abstract class HolyWaterAliasMixin {
    // 只处理 ForgeHooks 刚从本地世界读取的快照。联机握手不经过这个调用点。
    @ModifyArg(method = "readAdditionalLevelSaveData",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/registries/GameData;injectSnapshot(Ljava/util/Map;ZZ)Lcom/google/common/collect/Multimap;"),
            index = 0, require = 1, allow = 1)
    private static Map<ResourceLocation, ForgeRegistry.Snapshot> sendims$filterHolyWaterAlias(
            Map<ResourceLocation, ForgeRegistry.Snapshot> snapshot) {
        ForgeRegistry.Snapshot items = snapshot.get(Registries.ITEM.location());
        if (items == null) return snapshot;

        ResourceLocation throwable = new ResourceLocation("confluence", "holy_water");
        ResourceLocation accessory = new ResourceLocation("terra_curio", "holy_water");
        if (!accessory.equals(items.aliases.get(throwable))) return snapshot;

        // containsKey 会追踪别名，必须先用 getKeys 确认两个名称都直接注册了物品。
        ForgeRegistry<Item> frozen = RegistryManager.FROZEN.getRegistry(Registries.ITEM);
        if (frozen == null || !frozen.getKeys().contains(throwable) || !frozen.getKeys().contains(accessory)) {
            return snapshot;
        }
        Item thrownWater = frozen.getRaw(throwable);
        Item curio = frozen.getRaw(accessory);
        if (thrownWater != null && curio != null && thrownWater != curio && items.aliases.remove(throwable, accessory)) {
            LogUtils.getLogger().info("[SenDims] Ignored obsolete local item alias {} -> {}", throwable, accessory);
        }
        return snapshot;
    }
}

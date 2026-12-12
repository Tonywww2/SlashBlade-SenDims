package com.tonywww.slashblade_sendims.mixin.confluence;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 从可抽取的词缀里去掉饰品的奥秘（+20 魔力）和作祟（召唤、魂系用）。随机词缀、重铸和「最佳词缀」都从这里取池子。
 * 指令 /confluence reforge set 仍可手动指定。饰品池是固定的列表，过滤结果按列表缓存。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.component.prefix.PrefixType", remap = false)
public abstract class PrefixTypeMixin {
    @Unique
    private static final String SENDIMS$ACCESSORY = "org.confluence.mod.common.component.prefix.ModPrefix$Accessory";

    @Unique
    private static volatile Object[] sendims$removed;

    /** {原列表, 过滤后的列表} */
    @Unique
    private static volatile Object[] sendims$cache;

    @Inject(
            method = "getRollablePrefixes(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false)
    private void sendims$removeAccessoryPrefixes(ItemStack stack, CallbackInfoReturnable<List<Object>> cir) {
        List<Object> prefixes = cir.getReturnValue();
        if (prefixes == null || prefixes.isEmpty()) {
            return;
        }
        Object[] cache = sendims$cache;
        if (cache != null && cache[0] == prefixes) {
            cir.setReturnValue(sendims$cast(cache[1]));
            return;
        }
        Object[] removed = sendims$removed();
        if (removed.length == 0) {
            return;
        }
        List<Object> filtered = null;
        for (int i = 0; i < prefixes.size(); i++) {
            Object prefix = prefixes.get(i);
            boolean drop = false;
            for (Object target : removed) {
                if (prefix == target) {
                    drop = true;
                    break;
                }
            }
            if (drop) {
                if (filtered == null) {
                    filtered = new ArrayList<>(prefixes.subList(0, i));
                }
            } else if (filtered != null) {
                filtered.add(prefix);
            }
        }
        if (filtered != null) {
            List<Object> result = List.copyOf(filtered);
            sendims$cache = new Object[]{prefixes, result};
            cir.setReturnValue(result);
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static List<Object> sendims$cast(Object list) {
        return (List<Object>) list;
    }

    @Unique
    private static Object[] sendims$removed() {
        Object[] removed = sendims$removed;
        if (removed == null) {
            try {
                Class<?> accessory = Class.forName(SENDIMS$ACCESSORY);
                removed = new Object[]{accessory.getField("ARCANE").get(null), accessory.getField("HAUNTING").get(null)};
            } catch (ReflectiveOperationException | RuntimeException e) {
                LogUtils.getLogger().warn("Could not find Confluence accessory prefixes ARCANE/HAUNTING; they stay in the prefix pool", e);
                removed = new Object[0];
            }
            sendims$removed = removed;
        }
        return removed;
    }
}

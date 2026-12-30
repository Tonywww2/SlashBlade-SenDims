package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.tonywww.slashblade_sendims.client.bladetooltip.BladeInfo.Prefix;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.component.prefix.PrefixComponent;
import org.confluence.mod.common.component.prefix.PrefixType;
import org.confluence.mod.util.PrefixUtils;

import javax.annotation.Nullable;
import java.util.Map;

/** 读取汇流来世的词缀；只有装了汇流时才会加载。 */
final class ConfluencePrefix {
    private ConfluencePrefix() {}

    @Nullable
    static Prefix read(ItemStack stack) {
        PrefixComponent prefix = PrefixUtils.getPrefix(stack);
        if (prefix == null || prefix.type() == PrefixType.UNKNOWN) return null;
        return new Prefix(prefix.getName(), good(prefix.name()), prefix.modifiers().get());
    }

    /** 降低稀有度的词缀算差的。 */
    private static boolean good(String name) {
        for (Map<String, ? extends ModPrefix> group : ModPrefix.GROUPS.values()) {
            ModPrefix prefix = group.get(name);
            if (prefix != null && prefix.tier() < 0) return false;
        }
        return true;
    }
}

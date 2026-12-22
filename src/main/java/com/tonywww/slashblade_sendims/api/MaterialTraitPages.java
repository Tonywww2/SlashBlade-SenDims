package com.tonywww.slashblade_sendims.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * 客户端材料用途页。数据由扩展包在收到服务端配置后提供，不依赖 JEI 类。
 * 只在 JEI 查询时展开已加载的原理图，重载后替换数据源即可使旧索引失效。
 */
public final class MaterialTraitPages {
    public record Material(ItemStack input, List<Row> rows) {}
    public record Row(Component name, Component slots, Component summary, List<Component> details) {}

    private static volatile Supplier<List<Material>> source = List::of;

    public static void register(Supplier<List<Material>> provider) {
        source = provider;
    }

    public static Supplier<List<Material>> source() {
        return source;
    }

    private MaterialTraitPages() {}
}

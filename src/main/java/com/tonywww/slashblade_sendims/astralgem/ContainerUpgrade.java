package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.container.ContainerLayout;
import com.tonywww.deeprealm4th.item.AstralContainerItem;
import com.tonywww.deeprealm4th.platform.data.AstralStoredItems;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 星界躯体升级为卢恩或框架时迁移里面的填充物：整体平移到最贴合的位置并保持相对摆放，
 * 落在关闭格上的就近放进空格，仍放不下的写入 DeepRealmTheForth 自带的 Overflow，空出格子后会自动取回。
 */
final class ContainerUpgrade {
    private ContainerUpgrade() {}

    static ItemStack upgrade(ItemStack body, ItemStack template) {
        ItemStack out = template.copyWithCount(1), old = body.copy();
        ContainerLayout from = layout(body), to = layout(out);
        NonNullList<ItemStack> cells = AstralStoredItems.read(old, from.size());
        NonNullList<ItemStack> moved = NonNullList.withSize(to.size(), ItemStack.EMPTY);
        List<ItemStack> overflow = new ArrayList<>();
        Map<Integer, ItemStack> displaced = new LinkedHashMap<>();
        int offset = offset(from, to);
        for (int i = 0; i < from.size(); i++) {
            int target = offset + i / from.width() * to.width() + i % from.width();
            if (cells.get(i).isEmpty()) continue;
            if (to.isOpen(target)) moved.set(target, cells.get(i));
            else displaced.put(target, cells.get(i));
        }
        displaced.forEach((target, stack) -> place(to, moved, target, stack, overflow));
        for (ItemStack stack : overflow(old, cells)) place(to, moved, 0, stack, overflow);
        if (moved.stream().allMatch(ItemStack::isEmpty)) return out;
        AstralStoredItems.write(out, moved);
        if (!overflow.isEmpty()) {
            ListTag saved = new ListTag();
            for (ItemStack stack : overflow) saved.add(stack.save(new CompoundTag()));
            out.getOrCreateTagElement("AstralContainer").put("Overflow", saved);
        }
        return out;
    }

    private static ContainerLayout layout(ItemStack stack) {
        return ((AstralContainerItem) stack.getItem()).layout(stack);
    }

    /** 旧布局左上角落在新布局的哪一格：重合的开放格最多，其次离中心最近。 */
    private static int offset(ContainerLayout from, ContainerLayout to) {
        int best = 0, bestFit = -1, bestDrift = 0;
        for (int y = 0; y <= to.height() - from.height(); y++) {
            for (int x = 0; x <= to.width() - from.width(); x++) {
                int fit = 0;
                for (int i = 0; i < from.size(); i++) {
                    if (from.isOpen(i) && to.isOpen(x + i % from.width(), y + i / from.width())) fit++;
                }
                int drift = Math.abs(2 * x - to.width() + from.width()) + Math.abs(2 * y - to.height() + from.height());
                if (fit < bestFit || fit == bestFit && drift >= bestDrift) continue;
                best = y * to.width() + x;
                bestFit = fit;
                bestDrift = drift;
            }
        }
        return best;
    }

    /** 放进离目标最近的空格，没有空格就记入 overflow。 */
    private static void place(ContainerLayout layout, List<ItemStack> cells, int target, ItemStack stack,
                              List<ItemStack> overflow) {
        int best = -1, bestDistance = Integer.MAX_VALUE, width = layout.width();
        for (int i = 0; i < cells.size(); i++) {
            int distance = Math.abs(i % width - target % width) + Math.abs(i / width - target / width);
            if (!layout.isOpen(i) || !cells.get(i).isEmpty() || distance >= bestDistance) continue;
            best = i;
            bestDistance = distance;
        }
        if (best < 0) overflow.add(stack);
        else cells.set(best, stack);
    }

    /** 取出躯体的 Overflow：清空格子后再读，模组会把溢出的物品放回格子里。 */
    private static List<ItemStack> overflow(ItemStack body, NonNullList<ItemStack> cells) {
        List<ItemStack> found = new ArrayList<>();
        while (true) {
            Collections.fill(cells, ItemStack.EMPTY);
            AstralStoredItems.write(body, cells);
            cells = AstralStoredItems.read(body, cells.size());
            List<ItemStack> next = cells.stream().filter(stack -> !stack.isEmpty()).toList();
            if (next.isEmpty()) return found;
            found.addAll(next);
        }
    }
}

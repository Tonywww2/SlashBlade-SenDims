package com.tonywww.slashblade_sendims.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** A purely cosmetic trophy. Curios owns synchronization and the visibility toggle. */
public final class AstralMedal extends Item implements ICurioItem {
    public static final String SLOT = "astral_medal";

    public AstralMedal() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return SLOT.equals(slot.identifier());
    }

    @Override
    public Component getName(ItemStack stack) {
        // Each half remains localizable even when this component is sent by a dedicated server.
        return tint(Component.translatable(getDescriptionId()), 0xCDB9FF)
                .append(tint(Component.translatable(getDescriptionId() + ".title"), 0x91E7FF));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(tint(Component.translatable(getDescriptionId() + ".line1"), 0xC0C3E5));
        lines.add(tint(Component.translatable(getDescriptionId() + ".line2"), 0xC0C3E5));
        lines.add(tint(Component.translatable(getDescriptionId() + ".line3"), 0xF4D89F));
        lines.add(Component.translatable(getDescriptionId() + ".effect").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static MutableComponent tint(MutableComponent text, int color) {
        return text.withStyle(style -> style.withColor(color));
    }

    public static final class Seal extends Item {
        private final String branch;

        public Seal(String branch) {
            super(new Properties().fireResistant().rarity(Rarity.RARE));
            this.branch = branch;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("gateways.sdbf_dr4_" + branch + "_trial").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("item.slashblade_sendims.star_seal.usage").withStyle(ChatFormatting.AQUA));
        }
    }
}

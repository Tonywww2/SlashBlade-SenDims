package com.tonywww.slashblade_sendims.mixin.deeprealm4th;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.deeprealm4th.astral.FillerDefinition;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** 星界容器界面：填充物的分数由星界宝石的提示框显示。 */
@Pseudo
@Mixin(targets = {"com.tonywww.deeprealm4th.screen.AstralScreen"}, remap = false)
public abstract class AstralScreenMixin {

    // 原本悬停时每帧重算整个容器，再附加两行分数。
    @ModifyExpressionValue(method = "m_88315_", at = @At(value = "INVOKE",
            target = "Lcom/tonywww/deeprealm4th/astral/FillerDefinition;nodeResolver()Lcom/tonywww/deeprealm4th/astral/FillerDefinition$NodeResolver;"))
    private FillerDefinition.NodeResolver sdbf$skipNodeTotals(FillerDefinition.NodeResolver resolver) {
        return null;
    }

    // 不生效的填充物会多一行原因。补上物品本身才能接上提示框；拿着东西时不显示，让位给光标提示。
    @WrapOperation(method = "m_88315_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;m_280677_(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void sdbf$tooltipWithItem(GuiGraphics graphics, Font font, List<Component> lines,
            Optional<TooltipComponent> image, int x, int y, Operation<Void> original) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (screen.m_6262_().m_142621_().m_41619_()) {
            graphics.renderTooltip(font, lines, image, screen.getSlotUnderMouse().m_7993_(), x, y);
        }
    }
}

package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroCaveMode;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroDimension;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroLayerSlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 世界地图洞穴模式面板：按钮在"普通（自动）/ 部分层级 / 分层浏览"之间切换。
 * 前两档隐藏起始高度滑条和输入框；分层浏览档在同样的位置放选层滑条和输入框。
 */
@Pseudo
@Mixin(targets = "xaero.map.gui.GuiCaveModeOptions", remap = false)
public abstract class GuiCaveModeOptionsMixin {
    /** 分层浏览档的选层滑条，其他档为 null */
    @Unique
    private XaeroLayerSlider sdbf$layerSlider;

    @Inject(method = "onInit", at = @At("HEAD"), remap = false)
    private void sdbf$resetLayerSlider(CallbackInfo ci) {
        this.sdbf$layerSlider = null;
    }

    @Inject(method = "createSlider", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$createLayerSlider(CallbackInfoReturnable<AbstractWidget> cir) {
        XaeroDimension dimension = XaeroCaveMode.panelDimension(this);
        Screen screen = Minecraft.getInstance().screen;
        if (dimension == null || dimension.sdbf$caveMode() != XaeroCaveMode.BROWSE || screen == null) return;
        this.sdbf$layerSlider = new XaeroLayerSlider(20, screen.height - 40, 150, 20, dimension);
        cir.setReturnValue(this.sdbf$layerSlider);
    }

    @Inject(method = "createField", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$createLayerField(CallbackInfoReturnable<EditBox> cir) {
        Screen screen = Minecraft.getInstance().screen;
        if (this.sdbf$layerSlider != null && screen != null) {
            cir.setReturnValue(this.sdbf$layerSlider.createField(172, screen.height - 40, 50, 20));
        }
    }

    @Inject(method = "createSlider", at = @At("RETURN"), remap = false)
    private void sdbf$hideStartSlider(CallbackInfoReturnable<AbstractWidget> cir) {
        this.sdbf$hide(cir.getReturnValue());
    }

    @Inject(method = "createField", at = @At("RETURN"), remap = false)
    private void sdbf$hideStartField(CallbackInfoReturnable<EditBox> cir) {
        this.sdbf$hide(cir.getReturnValue());
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void sdbf$tickLayerSlider(CallbackInfo ci) {
        if (this.sdbf$layerSlider != null) this.sdbf$layerSlider.tick();
    }

    @Inject(method = "setCaveStart", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$lockCaveStart(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "getCaveModeTypeButtonMessage", at = @At("RETURN"), cancellable = true, remap = false)
    private void sdbf$modeLabel(CallbackInfoReturnable<Component> cir) {
        Component label = XaeroCaveMode.caveModeButtonLabel(this);
        if (label != null) cir.setReturnValue(label);
    }

    /** 换档后重建界面，让选层控件出现或消失。 */
    @Inject(method = "onCaveModeTypeButton", at = @At("RETURN"), remap = false)
    private void sdbf$refreshPanel(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) mc.screen.init(mc, mc.screen.width, mc.screen.height);
    }

    @Unique
    private void sdbf$hide(AbstractWidget widget) {
        if (widget == null || this.sdbf$layerSlider != null) return;
        widget.visible = false;
        widget.active = false;
    }
}

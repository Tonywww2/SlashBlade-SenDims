package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroCaveMode;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroDimension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 世界地图每个维度的洞穴档位：0 = 普通（自动），1 = 部分层级，2 = 分层浏览，去掉"完全"。
 * 计算洞穴起始高度期间三档都按分层处理，普通档的起始高度由自动检测决定（没有遮挡时就是地表）；
 * 分层浏览对 Xaero 来说就是普通档，全屏地图显示的层级由 MapProcessorBrowseMixin 替换。
 */
@Pseudo
@Mixin(targets = "xaero.map.world.MapDimension", remap = false)
public abstract class MapDimensionMixin implements XaeroDimension {
    @Shadow(remap = false)
    private int caveModeType;

    @Shadow(remap = false)
    @Final
    private ResourceKey<Level> dimId;

    @Shadow(remap = false)
    public abstract boolean isUsingWorldSave();

    /**
     * 进入世界时（本次会话第一次载入某个维度的世界地图配置后），不论存档里是"部分层级"还是"完全"等旧档位，一律回到普通（自动）。
     * 之后玩家在本次会话里切换的档位照常生效。
     */
    @Inject(method = "onCreationUnsynced", at = @At("RETURN"), remap = false)
    private void sdbf$startInNormalMode(CallbackInfo ci) {
        this.caveModeType = XaeroCaveMode.OFF;
    }

    @Inject(method = "getCaveModeType", at = @At("RETURN"), cancellable = true, remap = false)
    private void sdbf$normalOrLayered(CallbackInfoReturnable<Integer> cir) {
        if (XaeroCaveMode.isUpdatingCaveStart()) {
            cir.setReturnValue(XaeroCaveMode.LAYERED);
        } else if (cir.getReturnValueI() == XaeroCaveMode.BROWSE) {
            cir.setReturnValue(XaeroCaveMode.OFF);
        }
    }

    /** 面板按钮：普通（自动）→ 部分层级 → 分层浏览 → 普通（自动）。 */
    @Inject(method = "toggleCaveModeType", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$cycleModes(CallbackInfo ci) {
        this.caveModeType = (this.caveModeType + 1) % (XaeroCaveMode.BROWSE + 1);
        ci.cancel();
    }

    @Override
    public int sdbf$caveMode() {
        return this.caveModeType;
    }

    @Override
    public void sdbf$setCaveMode(int mode) {
        this.caveModeType = mode;
    }

    @Override
    public ResourceKey<Level> sdbf$id() {
        return this.dimId;
    }

    @Override
    public boolean sdbf$fromWorldSave() {
        return this.isUsingWorldSave();
    }
}

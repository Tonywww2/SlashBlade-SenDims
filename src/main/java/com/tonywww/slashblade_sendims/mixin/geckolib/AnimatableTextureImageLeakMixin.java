package com.tonywww.slashblade_sendims.mixin.geckolib;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.texture.AnimatableTexture;

/**
 * GeckoLib 让 TextureManager.getTexture 遇到没注册过的贴图时，先建一个 AnimatableTexture 并加载：解码整张图，
 * 再看有没有动画元数据。没有动画的贴图（绝大多数）随后被丢弃、换回原版贴图，但解码出来的 NativeImage 没有关闭。
 * NativeImage 的像素在堆外，垃圾回收不会释放，所以每张经 getTexture 首次加载的非动画贴图都会漏掉一份像素
 * （实测刚进存档就约 160 MB，之后每遇到新贴图继续增加）。
 * <p>
 * 这里记下 load 里解码出的图片，load 返回时如果这张贴图不是动画贴图就关闭它。动画贴图的图片仍由 GeckoLib 持有，不动。
 * 没装 GeckoLib 时由 mixin 插件跳过；GeckoLib 改了 load 的写法导致注入不上时也不报错。
 */
@Mixin(value = AnimatableTexture.class, remap = false)
public abstract class AnimatableTextureImageLeakMixin {
    @Shadow(remap = false)
    protected boolean isAnimated;

    @Unique
    private NativeImage sdbf$decodedImage;

    @Redirect(method = {"load", "m_6704_"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;", remap = true), require = 0, remap = false)
    private NativeImage sdbf$rememberDecodedImage(InputStream stream) throws IOException {
        NativeImage image = NativeImage.read(stream);
        this.sdbf$decodedImage = image;
        return image;
    }

    @Inject(method = {"load", "m_6704_"}, at = @At("RETURN"), require = 0, remap = false)
    private void sdbf$closeUnusedImage(CallbackInfo ci) {
        NativeImage image = this.sdbf$decodedImage;
        this.sdbf$decodedImage = null;
        if (image != null && !this.isAnimated) image.close();
    }
}

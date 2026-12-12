package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.api.ComboHitContext;
import com.tonywww.slashblade_sendims.utils.SlashComboHolder;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 斩击实体记下生成时的招式，并在每刻（命中都在 tick 里结算）的开头、结尾设置和恢复命中上下文。见 ComboHitContext。
 * 只加普通字段：不加同步数据、不发包，不碰生成时刻、存活时长、位置、朝向和渲染。
 * 重写了 tick 且不调用父类 tick 的子类（EntityChaoticSlashEffect、EntityMobSlashEffect）在自己的 tick 里设置。
 */
@Mixin(EntitySlashEffect.class)
public abstract class SlashEffectComboMixin implements SlashComboHolder {
    @Unique
    @Nullable
    private ResourceLocation sendims$comboId;
    @Unique
    @Nullable
    private ComboHitContext.Scope sendims$previousComboScope;

    @Override
    @Nullable
    public ResourceLocation sendims$getComboId() {
        return this.sendims$comboId;
    }

    @Override
    public void sendims$setComboId(@Nullable ResourceLocation comboId) {
        this.sendims$comboId = comboId;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void sendims$enterComboHit(CallbackInfo ci) {
        this.sendims$previousComboScope = ComboHitContext.enter((EntitySlashEffect) (Object) this);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void sendims$exitComboHit(CallbackInfo ci) {
        ComboHitContext.exit(this.sendims$previousComboScope);
        this.sendims$previousComboScope = null;
    }
}

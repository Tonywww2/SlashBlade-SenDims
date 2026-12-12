package com.tonywww.slashblade_sendims.utils;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** 由 SlashEffectComboMixin 加到斩击实体上：斩击生成时记下的招式，只在服务端有值。见 ComboHitContext。 */
public interface SlashComboHolder {
    @Nullable
    ResourceLocation sendims$getComboId();

    void sendims$setComboId(@Nullable ResourceLocation comboId);
}

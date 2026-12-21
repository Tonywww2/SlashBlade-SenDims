package com.tonywww.slashblade_sendims.mixin.port.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Prefix just the display component, before Controlling measures it. Leave binding IDs intact. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList", remap = false)
public abstract class ControlLabelsMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;m_237115_(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            ordinal = 1), require = 0)
    private MutableComponent sdbf$controlLabel(MutableComponent original) {
        if (!(original.m_214077_() instanceof TranslatableContents text)) return original;
        String id = text.m_237508_();
        String alias = "sdbf.controls." + id;
        MutableComponent label = I18n.m_118936_(alias) ? Component.m_237115_(alias) : original;

        // Match an exact action first, then its dot-separated namespace. Unknown mods keep their own label.
        for (String key = id; ; ) {
            String source = "sdbf.controls.source." + key;
            if (I18n.m_118936_(source)) {
                return Component.m_237113_("[" + I18n.m_118938_(source) + "] ").m_7220_(label);
            }
            int dot = key.lastIndexOf('.');
            if (dot < 0) return label;
            key = key.substring(0, dot);
        }
    }
}

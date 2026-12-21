package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.electronwill.nightconfig.core.*;
import net.minecraft.network.chat.Component;
import java.util.function.Predicate;

@Pseudo
@Mixin(targets = {"com.iafenvoy.jupiter.compat.forgeconfigspec.NightConfigHolder"}, remap = false, priority = 1000)
public abstract class NightConfigHolderMixin {
    @ModifyVariable(method = "process", at = @At("HEAD"), argsOnly = true, index = 5)
    private Object sdbf$value(Object stored, CommentedConfig config, Component title, UnmodifiableConfig.Entry entry,
                              Object def, Object value, Predicate<?> validator) {
        if (def instanceof Long && stored instanceof Integer number) return number.longValue();
        if (def instanceof Enum<?> && stored instanceof Enum<?> constant) return constant.name();
        return stored;
    }

    @Redirect(method = "process", at = @At(value = "INVOKE", target = "Ljava/lang/Object;getClass()Ljava/lang/Class;", ordinal = 0))
    private Class<?> sdbf$enumType(Object def) {
        return def instanceof Enum<?> constant ? constant.getDeclaringClass() : def.getClass();
    }
}

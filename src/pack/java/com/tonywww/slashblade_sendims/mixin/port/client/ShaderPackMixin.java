package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"net.irisshaders.iris.shaderpack.ShaderPack"}, remap = false, priority = 1000)
public abstract class ShaderPackMixin {
    @Redirect(method = "lambda$new$7", at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"), require = 2)
    private boolean sdbf$numericConditions(String expected, Object actual) {
        return expected.equals(actual) || ("true".equals(expected) && "1".equals(actual))
                || ("false".equals(expected) && "0".equals(actual));
    }
}

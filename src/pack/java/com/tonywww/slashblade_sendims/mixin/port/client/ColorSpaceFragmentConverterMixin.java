package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.irisshaders.iris.gl.program.Program;
import net.irisshaders.iris.pathways.colorspace.ColorSpace;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.pathways.colorspace.ColorSpaceFragmentConverter"}, remap = false, priority = 1000)
public abstract class ColorSpaceFragmentConverterMixin implements AutoCloseable {
    @Shadow private Program program;
    @Shadow public abstract void rebuildProgram(int width, int height, ColorSpace colorSpace);

    @Inject(method = "rebuildProgram", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/gl/program/Program;destroy()V", shift = At.Shift.AFTER))
    private void sdbf$clearProgram(CallbackInfo ci) { program = null; }

    @Override public void close() { rebuildProgram(0, 0, ColorSpace.SRGB); }
}

package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.sighs.apricityui.util.LocalStorage"}, remap = false, priority = 1000)
public abstract class LocalStorageMixin {
    @ModifyConstant(method = "writeCompressed", constant = @Constant(stringValue = "writeCompressed"))
    private static String sdbf$writeCompressed(String old) { return "m_128944_"; }

    @ModifyConstant(method = "readCompressed", constant = @Constant(stringValue = "readCompressed"))
    private static String sdbf$readCompressed(String old) { return "m_128937_"; }

    @ModifyConstant(method = "keysOf", constant = @Constant(stringValue = "getAllKeys"))
    private static String sdbf$getAllKeys(String old) { return "m_128431_"; }

    @ModifyConstant(method = "stringOf", constant = @Constant(stringValue = "getString"))
    private static String sdbf$getString(String old) { return "m_128461_"; }

    @ModifyConstant(method = "save", constant = @Constant(stringValue = "putString"))
    private String sdbf$putString(String old) { return "m_128359_"; }
}

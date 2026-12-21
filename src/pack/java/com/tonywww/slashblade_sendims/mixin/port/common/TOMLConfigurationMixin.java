package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.electronwill.nightconfig.core.file.*;

@Pseudo
@Mixin(targets = {"com.xinian.tickaccelerate.config.TOMLConfiguration"}, remap = false, priority = 1000)
public abstract class TOMLConfigurationMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/electronwill/nightconfig/core/file/CommentedFileConfigBuilder;autosave()Lcom/electronwill/nightconfig/core/file/GenericBuilder;"))
    private GenericBuilder sdbf$serializeMaskWrites(CommentedFileConfigBuilder builder, String name) {
        GenericBuilder autosave = builder.autosave();
        return "block_entity_mask.toml".equals(name) ? autosave.sync() : autosave;
    }
}

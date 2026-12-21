package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.pandaismyname1.ultraterraforged.world.worldgen.cave.LayerCaves"}, remap = false, priority = 1000)
public abstract class LayerCavesMixin {
    @ModifyConstant(method = {"<init>", "carve"}, constant = @Constant(intValue = 12), require = 3)
    private int sdbf$bedCount(int original) { return 5; }

    @ModifyConstant(method = "carve", constant = @Constant(intValue = -40))
    private int sdbf$lowestBed(int original) { return -48; }

    @ModifyConstant(method = "carve", constant = {@Constant(intValue = 2, ordinal = 0), @Constant(intValue = 4)}, require = 2)
    private int sdbf$surfaceClearance(int original) { return 12; }
}

package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.core.BlockPos;

@Pseudo
@Mixin(targets = {"net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate$StructureBlockInfo"}, remap = false, priority = 1000)
public abstract class StructureTemplateStructureBlockInfoMixin {
    private static final AtomicReferenceArray<BlockPos> sdbf$positions=new AtomicReferenceArray<>(64*64*64);

    private static BlockPos sdbf$canonicalPosition(BlockPos pos) {
        // Never capture MutableBlockPos or a mod-provided subclass with additional state.
        if(pos==null || pos.getClass()!=BlockPos.class) return pos;
        int x=pos.m_123341_(), y=pos.m_123342_(), z=pos.m_123343_();
        if (((x|y|z) & ~63)!=0) return pos;
        int key=(x<<12)|(y<<6)|z;
        BlockPos canonical=sdbf$positions.get(key);
        if (canonical!=null) return canonical;
        // Keep an independent immutable value, never an object supplied by a caller.
        BlockPos created=new BlockPos(x,y,z);
        BlockPos winner=sdbf$positions.compareAndExchange(key,null,created);
        return winner==null?created:winner;
    }
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static BlockPos sdbf$shareSmallPositions(BlockPos pos) {
        return sdbf$canonicalPosition(pos);
    }
}

package com.tonywww.slashblade_sendims.mixin.embeddium;

import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Overwrite;

/** Match the six outward tests exactly. A section on the camera plane must allow both directions. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.occlusion.OcclusionCuller", remap = false)
public abstract class OcclusionDirectionsMixin {
    /**
     * @author SenDims
     * @reason Flerovium supplies its own processQueue. Both traversal implementations call
     * this pure helper, so leave their traversal, visibility encoding and queue order untouched.
     */
    @Overwrite(remap = false)
    private static int getOutwardDirections(SectionPos camera, RenderSection section) {
        // Section coordinates are bounded by the world border. Each difference fits in an int.
        int x = section.getChunkX() - camera.getX();
        int y = section.getChunkY() - camera.getY();
        int z = section.getChunkZ() - camera.getZ();
        return (((y - 1) >> 31) & 1) | ((~y >> 31) & 2)
             | (((z - 1) >> 31) & 4) | ((~z >> 31) & 8)
             | (((x - 1) >> 31) & 16) | ((~x >> 31) & 32);
    }
}

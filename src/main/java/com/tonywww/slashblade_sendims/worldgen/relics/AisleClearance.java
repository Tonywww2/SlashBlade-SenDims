package com.tonywww.slashblade_sendims.worldgen.relics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.ChunkEvent;
import java.util.function.Predicate;

/** Ice spikes, honey crystals and hanging plants can be decorated after a walkway has been placed.
 * Only check the finished new chunk, never the ticks, neighbouring chunks or a later save load. */
public final class AisleClearance {
    private AisleClearance() {}

    private static final ResourceLocation MARS=ResourceLocation.fromNamespaceAndPath("ad_astra","mars");
    private static final ResourceLocation HIVE=ResourceLocation.fromNamespaceAndPath("the_bumblezone","the_bumblezone");
    private static final ResourceLocation DEEP=ResourceLocation.fromNamespaceAndPath("sdbf","deep_realm_level_1");
    private static final ResourceLocation SHRINE=ResourceLocation.fromNamespaceAndPath("sdbf","relics/deep");
    private static final ResourceLocation LEAF=ResourceLocation.fromNamespaceAndPath("regions_unexplored","dropleaf");
    private static final ResourceLocation STEM=ResourceLocation.fromNamespaceAndPath("regions_unexplored","dropleaf_plant");
    private static final ResourceLocation CRYSTAL=ResourceLocation.fromNamespaceAndPath("the_bumblezone","glistering_honey_crystal");
    private static final Predicate<BlockState> ICE=b->b.is(Blocks.PACKED_ICE) || b.is(Blocks.POINTED_DRIPSTONE) || b.is(Blocks.DRIPSTONE_BLOCK);
    private static final Predicate<BlockState> TREAD=b->b.is(Blocks.POLISHED_ANDESITE_STAIRS) || b.is(Blocks.POLISHED_ANDESITE) || b.is(Blocks.BARREL);
    private static final Predicate<BlockState> AMBER=b->b.is(Blocks.CUT_RED_SANDSTONE) || b.is(Blocks.SMOOTH_SANDSTONE) || b.is(Blocks.BARREL);
    private static final Predicate<BlockState> COURT=b->b.is(Blocks.DARK_OAK_PLANKS) || b.is(Blocks.SMOOTH_SANDSTONE)
        || b.is(Blocks.POLISHED_BLACKSTONE_BRICKS) || b.is(Blocks.RED_TERRACOTTA) || b.is(Blocks.POLISHED_ANDESITE_STAIRS)
        || b.is(Blocks.DEEPSLATE_BRICKS) || b.is(Blocks.OCHRE_FROGLIGHT);
    public static void onLoad(ChunkEvent.Load event) {
        if(!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk chunk)
            || !(chunk.getLevel() instanceof ServerLevel level))return;
        var dimension=level.dimension().location();
        boolean mars=MARS.equals(dimension),deep=DEEP.equals(dimension);
        if(!mars && !deep && !HIVE.equals(dimension))return;
        boolean site=false;
        for(var structure:chunk.getAllReferences().keySet())if(structure instanceof RelicStructure){site=true;break;}
        if(!site)return;
        Predicate<BlockState> tread=mars?TREAD:AMBER,intrusion=ICE;
        BlockState cutTip=null;
        if(deep){
            var shrine=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(SHRINE);
            if(shrine==null || chunk.getReferencesForStructure(shrine).isEmpty())return;
            var head=BuiltInRegistries.BLOCK.getOptional(LEAF).orElse(null);
            var stem=BuiltInRegistries.BLOCK.getOptional(STEM).orElse(null);
            if(!(head instanceof GrowingPlantHeadBlock plant) || stem==null)return;
            tread=COURT;
            intrusion=b->b.is(head) || b.is(stem);
            cutTip=plant.getMaxAgeState(plant.defaultBlockState());
        } else if(!mars) {
            var crystal=BuiltInRegistries.BLOCK.getOptional(CRYSTAL);
            if(crystal.isEmpty())return;
            intrusion=b->b.is(crystal.get());
        }
        var sections=chunk.getSections();
        var p=new BlockPos.MutableBlockPos();
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        for(int index=0;index<sections.length;index++){
            var section=sections[index];
            if(section.hasOnlyAir() || !section.maybeHas(tread))continue;
            if(!section.maybeHas(intrusion)
                && (index+1==sections.length || !sections[index+1].maybeHas(intrusion)))continue;
            int y0=chunk.getSectionYFromSectionIndex(index)*16;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                var block=section.getBlockState(x,y,z);
                if(!tread.test(block))continue;
                // The intentional ice samples stand on metal pedestals. Stay inside the walkway.
                int height=block.is(Blocks.BARREL)?1:block.is(Blocks.POLISHED_ANDESITE_STAIRS)?4:3;
                // Keep an uneven fringe above the open court. Vines beyond the deck are untouched.
                if(deep){
                    boolean centre=block.is(Blocks.SMOOTH_SANDSTONE) || block.is(Blocks.POLISHED_BLACKSTONE_BRICKS);
                    height=(centre?6:4)+Math.floorMod(Mth.getSeed(x0+x,y0+y,z0+z),3);
                }
                boolean cut=false;
                for(int h=1;h<=height;h++){
                    p.set(x0+x,y0+y+h,z0+z);
                    var above=chunk.getBlockState(p);
                    if(above.isAir())continue;
                    if(!intrusion.test(above))break;
                    chunk.setBlockState(p,Blocks.AIR.defaultBlockState(),false);
                    level.getLightEngine().checkBlock(p.immutable());
                    cut=h==height;
                }
                if(cut && cutTip!=null){
                    // As with shears, leave a mature downward tip, never a stem that grows back into the aisle.
                    p.set(x0+x,y0+y+height+1,z0+z);
                    if(intrusion.test(chunk.getBlockState(p))){
                        chunk.setBlockState(p,cutTip,false);
                        level.getLightEngine().checkBlock(p.immutable());
                    }
                }
            }
        }
    }
}

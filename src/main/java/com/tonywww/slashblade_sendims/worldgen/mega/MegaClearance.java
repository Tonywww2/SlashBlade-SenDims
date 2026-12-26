package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A neighbouring feature may write into a finished piece after its own decoration pass.
 * Check new chunks only, and only the affected part of an actual room. Restoring the
 * compiled template distinguishes an intentional ice wall from an ice spike in a doorway.
 */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID)
public final class MegaClearance {
    private static final ResourceLocation DOCK=ResourceLocation.fromNamespaceAndPath("ad_astra","glacio");
    private static final ResourceLocation WAX=ResourceLocation.fromNamespaceAndPath("the_bumblezone","the_bumblezone");
    private static final Rotation[] ROTATIONS=Rotation.values();
    private MegaClearance(){}

    @SubscribeEvent
    public static void finished(ChunkEvent.Load event) {
        if(!event.isNewChunk()||!(event.getChunk() instanceof LevelChunk chunk)
                ||!(chunk.getLevel() instanceof ServerLevel level))return;
        var dim=level.dimension().location();
        boolean dock=dim.equals(DOCK);
        if(!dock&&!dim.equals(WAX))return;
        boolean present=false;
        for(var structure:chunk.getAllReferences().keySet()) {
            if(structure instanceof MegaStructure){present=true;break;}
        }
        if(!present)return;
        if(level.getServer().isSameThread())finish(level,chunk,dock);
        else level.getServer().execute(()->finish(level,chunk,dock));
    }

    private static void finish(ServerLevel level,LevelChunk chunk,boolean dock) {
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        BlockPos pos=new BlockPos(x0,0,z0);
        var cursor=new BlockPos.MutableBlockPos();
        for(MegaRoom room:MegaIndex.near(level,pos)) {
            if(!room.site().equals(dock?"dock":"wax"))continue;
            var key=ResourceLocation.fromNamespaceAndPath("sdbf","mega/"+room.site()+"/"+room.kind());
            var template=level.getStructureManager().get(key).orElse(null);
            if(template==null)continue;
            MegaBlocks parts=MegaBlocks.of(template);
            var b=room.box();
            int turn=room.facing().get2DDataValue();
            if(b.getYSpan()!=parts.height||b.getXSpan()!=(turn%2==0?parts.width:parts.depth)
                    ||b.getZSpan()!=(turn%2==0?parts.depth:parts.width))continue;
            int mask=MegaBlocks.localMask(room.ports(),ROTATIONS[turn]);
            int x1=Math.min(b.maxX(),x0+15),z1=Math.min(b.maxZ(),z0+15);
            for(int x=Math.max(b.minX(),x0);x<=x1;x++)for(int z=Math.max(b.minZ(),z0);z<=z1;z++){
                int u=switch(turn){case 1->z-b.minZ();case 2->b.maxX()-x;case 3->b.maxZ()-z;default->x-b.minX();};
                int v=switch(turn){case 1->b.maxX()-x;case 2->b.maxZ()-z;case 3->x-b.minX();default->z-b.minZ();};
                int base=parts.index(u,v);
                for(int y=0;y<parts.height;y++){
                    cursor.set(x,b.minY()+y,z);
                    BlockState from=chunk.getBlockState(cursor);
                    if(dock? !from.is(Blocks.PACKED_ICE)&&!from.is(Blocks.POWDER_SNOW) : !intrudingComb(from))continue;
                    int k=base+y;
                    int idx=parts.portals!=null&&(parts.portals[k]&mask)!=0?0:Math.max(0,parts.cells[k]);
                    BlockState expected=parts.palette[turn][idx];
                    if(from==expected||from.isAir()&&expected.isAir())continue;
                    replace(chunk,level,cursor,expected);
                }
            }
        }
        if(dock)for(MegaRoom room:MegaIndex.around(level,pos)) {
            if(!room.role().equals("porch"))continue;
            // The three exterior steps lie just past the generated seven-block porch.
            // Replace only deep powder underfoot. Keep the thin surface snow.
            for(int u=-2;u<=2;u++)for(int v=4;v<=6;v++){
                BlockPos step=room.local(u,0,v);
                if((step.getX()-x0|step.getZ()-z0)>>>4!=0)continue;
                var floor=chunk.getBlockState(step);
                if(floor.is(Blocks.POWDER_SNOW)||floor.isAir()&&chunk.getBlockState(step.below()).is(Blocks.POWDER_SNOW))
                    replace(chunk,level,step,Blocks.SNOW_BLOCK.defaultBlockState());
                for(int dy=1;dy<=4;dy++){
                    var p=step.above(dy);
                    var s=chunk.getBlockState(p);
                    if(s.is(Blocks.PACKED_ICE)||s.is(Blocks.POWDER_SNOW))
                        replace(chunk,level,p,Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static boolean intrudingComb(BlockState s) {
        if(s.is(Blocks.CAVE_AIR)||s.is(Blocks.HONEYCOMB_BLOCK)||s.is(Blocks.HONEY_BLOCK))return true;
        if(s.isAir())return false;
        ResourceLocation id=BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if(id.getNamespace().equals("productivebees"))return id.getPath().equals("configurable_comb");
        return id.getNamespace().equals("the_bumblezone")&&switch(id.getPath()){
            case "porous_honeycomb_block","filled_porous_honeycomb_block","glistering_honey_crystal",
                    "carvable_wax","pile_of_pollen"->true;
            default->false;
        };
    }

    private static void replace(LevelChunk chunk,ServerLevel level,BlockPos p,BlockState expected) {
        chunk.setBlockState(p,expected,false);
        level.getLightEngine().checkBlock(p.immutable());
    }
}

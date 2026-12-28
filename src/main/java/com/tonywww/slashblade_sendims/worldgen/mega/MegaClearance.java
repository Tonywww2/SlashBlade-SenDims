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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A neighbouring feature may write into a finished piece after its own decoration pass.
 * Check new chunks only, and only the affected part of an actual room. Restoring the
 * compiled template distinguishes an intentional ice wall from an ice spike in a doorway.
 */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID)
public final class MegaClearance {
    private static final Rotation[] ROTATIONS=Rotation.values();
    private MegaClearance(){}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void finished(ChunkEvent.Load event) {
        if(!event.isNewChunk()||!(event.getChunk() instanceof LevelChunk chunk)
                ||!(chunk.getLevel() instanceof ServerLevel level))return;
        String site = ExpanseSites.site(level);
        if (site == null || site.equals("ring") || site.equals("tide")) return;
        if (level.getServer().isSameThread()) finish(level, chunk, site);
        else level.getServer().execute(() -> finish(level, chunk, site));
    }

    private static void finish(ServerLevel level, LevelChunk chunk, String site) {
        boolean dock = site.equals("dock");
        boolean cave = site.equals("well") || site.equals("rain");
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        BlockPos pos=new BlockPos(x0,0,z0);
        var rooms = MegaIndex.near(level, pos);
        if (rooms.isEmpty() && !dock) return;
        var cursor=new BlockPos.MutableBlockPos();
        for (MegaRoom room : rooms) {
            if (!room.site().equals(site)) continue;
            if (room.approach() != null) {
                room.approach().draw(level,room,new net.minecraft.world.level.levelgen.structure.BoundingBox(
                        x0,level.getMinBuildHeight(),z0,x0+15,level.getMaxBuildHeight()-1,z0+15),chunk);
                continue;
            }
            if (cave && !room.district()) continue;
            MegaBlocks parts;
            if(room.district())parts=ExpanseTemplates.get(level,room);
            else {
                var key=ResourceLocation.fromNamespaceAndPath("sdbf","mega/"+room.site()+"/"+room.kind());
                var template=level.getStructureManager().get(key).orElse(null);
                if(template==null)continue;
                parts=MegaInterior.adapt(room,MegaBlocks.of(template));
            }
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
                // Keep the same tapered excavation as the generator. In particular a native
                // ice ridge or comb outside the chamfered hull is not an intrusion.
                int lower=room.district()?parts.first(base):0;
                int upper=room.district()?ExpanseTerrain.top(room,parts,base,x,z):parts.height-1;
                // The cave canopy above the final authored block belongs to the biome.
                if (cave) upper = parts.last(base);
                boolean wing = room.district() && ExpanseTerrain.openWing(room, parts, u);
                for(int y=lower;y<=upper;y++){
                    if (wing && parts.cells[base + y] == MegaBlocks.KEEP) continue;
                    cursor.set(x,b.minY()+y,z);
                    BlockState from=chunk.getBlockState(cursor);
                    int k=base+y;
                    int idx=parts.portals!=null&&(parts.portals[k]&mask)!=0?0:Math.max(0,parts.cells[k]);
                    BlockState expected=parts.palette[turn][idx];
                    if (from.is(expected.getBlock()) || from.isAir() && expected.isAir()) continue;
                    if (intrudes(from, site) || from.is(Blocks.SPAWNER)
                            && inDoorway(room, parts, mask, u, v, y))
                        replace(chunk,level,cursor,expected);
                }
            }
        }
        if(dock)for(MegaRoom room:MegaIndex.around(level,pos)) {
            if(!room.role().equals("porch") || room.kind().equals("causeway"))continue;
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

    // A native mineshaft can leave a cave-spider cage in the inner block
    // of a new doorway. A cage elsewhere is not part of this repair.
    private static boolean inDoorway(MegaRoom room, MegaBlocks parts, int mask, int u, int v, int y) {
        if (!room.district()) return false;
        int x = u - parts.width / 2, z = v - parts.depth / 2;
        if (room.role().equals("passage")) return Math.abs(x) <= (room.sharedBay() ? 7 : 2);
        if (room.union() != 0) {
            int faces = MegaBlocks.localMask(room.union(), ROTATIONS[room.facing().get2DDataValue()]);
            if (Math.abs(x) <= 7 && Math.abs(z) >= 16 && (faces & (z < 0 ? 1 : 4)) != 0
                    || Math.abs(z) <= 7 && Math.abs(x) >= 16 && (faces & (x < 0 ? 8 : 2)) != 0) return true;
        }
        int h = y - (room.center().getY() - room.box().minY());
        if (h < 1 || h > 5) return false;
        return Math.abs(x) <= 2 && Math.abs(z) >= 19 && (mask & (z < 0 ? 1 : 4)) != 0
                || Math.abs(z) <= 2 && Math.abs(x) >= 19 && (mask & (x < 0 ? 8 : 2)) != 0;
    }

    static boolean intrudes(BlockState s, String site) {
        if (site.equals("dock")) return s.is(Blocks.PACKED_ICE)||s.is(Blocks.POWDER_SNOW);
        // Neighbouring cave carvers can cut out a girder as well as place roots,
        // clay, water and ores. Only newly generated, authored columns reach here.
        if (site.equals("well") || site.equals("rain")) {
            if (!s.hasBlockEntity()) return !s.is(Blocks.BEDROCK) && !ExpanseFittings.overlay(s.getBlock());
            // Natural features with their own block entities can generate even
            // inside a fresh passage. Keep all inventories and machines. The
            // Quark monster box is a trap, including when embedded in a floor.
            var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
            return site.equals("well") && id.getNamespace().equals("quark") && id.getPath().equals("monster_box")
                    || id.getNamespace().equals("undergarden") && id.getPath().equals("gronglet")
                    || id.getNamespace().equals("confluence") && id.getPath().equals("moonglow");
        }
        if (!site.equals("wax")) return false;
        // Bumblezone tunnels cut with both normal air and cave air. A missing
        // deck is restored only in the new chunk, inside an authored column.
        if(s.isAir()||s.is(Blocks.HONEYCOMB_BLOCK)||s.is(Blocks.HONEY_BLOCK))return true;
        ResourceLocation id=BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if(id.getNamespace().equals("productivebees"))return id.getPath().equals("configurable_comb");
        return id.getNamespace().equals("the_bumblezone")&&switch(id.getPath()){
            case "porous_honeycomb_block","filled_porous_honeycomb_block","glistering_honey_crystal",
                    "sugar_infused_cobblestone","sugar_infused_stone","carvable_wax","pile_of_pollen",
                    "honeycomb_brood_block","sticky_honey_residue"->true;
            default->false;
        };
    }

    static void replace(LevelChunk chunk,ServerLevel level,BlockPos p,BlockState expected) {
        chunk.setBlockState(p,expected,false);
        level.getLightEngine().checkBlock(p.immutable());
    }
}

package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The central intermodal complex is a real /locate-able structure. The surrounding
 * 40 square km of civil works use the same placement grid, but no StructureStart
 * spans the vanilla reference radius. A tile can be visited first, before the hub.
 */
public final class MoonAirport {
    public static final int DECK=104;
    private static final ResourceLocation ID=new ResourceLocation("sdbf","relics/moon_port");
    private static final ResourceLocation MOON=new ResourceLocation("ad_astra","moon");
    private static final ThreadLocal<PortTile> WORK=ThreadLocal.withInitial(PortTile::new);
    private MoonAirport(){}

    /** Stored on the transient FEATURES region, never the world or a chunk. */
    public interface WorkArea {
        void sdbf$markAirport();
        boolean sdbf$isAirport();
    }

    /**
     * Search the only grid cells whose anchor could cover this chunk. The separation
     * of 512 chunks leaves a wider gap than the field plus the structure setback.
     */
    private static ChunkPos anchor(ServerLevel level,ChunkPos p,int gap) {
        var set=level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(ID);
        if(set==null||!(set.placement() instanceof RandomSpreadStructurePlacement grid)
                ||grid.separation()<448||set.structures().size()!=1)return null;
        var hub=set.structures().get(0).structure();
        if(!hub.is(ID) || !(hub.value() instanceof MegaStructure mega))return null;
        var source=level.getChunkSource();
        var state=source.getGeneratorState();
        long seed=state.getLevelSeed();
        int step=grid.spacing();
        int minX=p.getMinBlockX()-gap,maxX=p.getMaxBlockX()+gap;
        int minZ=p.getMinBlockZ()-gap,maxZ=p.getMaxBlockZ()+gap;
        // The anchor is the middle block of its chunk (not the NW corner).
        int x0=Math.floorDiv((minX-MoonField.EAST-8+15)>>4,step);
        int z0=Math.floorDiv((minZ-MoonField.SOUTH-8+15)>>4,step);
        int x1=Math.floorDiv((maxX-MoonField.WEST-8)>>4,step);
        int z1=Math.floorDiv((maxZ-MoonField.NORTH-8)>>4,step);
        for(int i=x0;i<=x1;i++)for(int j=z0;j<=z1;j++) {
            ChunkPos start=grid.getPotentialStructureChunk(seed,i*step,j*step);
            int x=start.getMiddleBlockX(),z=start.getMiddleBlockZ();
            if(minX>x+MoonField.EAST||maxX<x+MoonField.WEST
                    ||minZ>z+MoonField.SOUTH||maxZ<z+MoonField.NORTH)continue;
            if(Math.abs(x)>=29995500||Math.abs(z)>=29995500
                    || !mega.allowsStart(seed,start) || !grid.isStructureChunk(state,start.x,start.z))continue;
            // Vanilla verifies the biome at the actual stub, which is one deck
            // below the intermodal plaza. Sample only noise, never the origin chunk.
            var biome=source.getGenerator().getBiomeSource().getNoiseBiome(
                    QuartPos.fromBlock(x),QuartPos.fromBlock(DECK-16),QuartPos.fromBlock(z),
                    state.randomState().sampler());
            if(mega.biomes().contains(biome))return start;
        }
        return null;
    }

    /** Use the same decision for both the hub and its outer works, irrespective of visit order. */
    public static boolean reject(ServerLevel level,StructureSet.StructureSelectionEntry entry,ChunkPos p) {
        if(!level.dimension().location().equals(MOON))return false;
        if(entry.structure().is(ID))return !p.equals(anchor(level,p,0));
        // Genuine underground ruins have no surface access. Leave them in place.
        if(entry.structure().value().step()==GenerationStep.Decoration.UNDERGROUND_STRUCTURES)return false;
        return anchor(level,p,128)!=null;
    }
    public static ChunkPos field(ServerLevel level,ChunkPos at) {
        return level.dimension().location().equals(MOON)
                && level.getServer().getWorldData().worldGenOptions().generateStructures()
                ? anchor(level,at,0) : null;
    }

    public static boolean isMoon(ServerLevel level) {
        return level.dimension().location().equals(MOON);
    }

    public static boolean stamped(BlockState state, FlightRoute.Point point) {
        return state == Palette.VALUES[FlightRoute.center(point).ordinal()];
    }

    public static void lay(WorldGenLevel region,ChunkAccess chunk) {
        var level=region.getLevel();
        if(!level.dimension().location().equals(MOON)
                ||!level.getServer().getWorldData().worldGenOptions().generateStructures())return;
        long seed=region.getSeed();
        ChunkPos pos=chunk.getPos(), at=anchor(level,pos,0);
        if(at==null)return;
        int dx=pos.getMinBlockX()-at.getMiddleBlockX(),dz=pos.getMinBlockZ()-at.getMiddleBlockZ();
        PortTile t=WORK.get();
        t.begin(dx,dz,seed^at.toLong());
        MoonField.draw(t);
        // The graded verges form the buffer against features spilling into adjacent tiles.
        // Nothing is suppressed in untouched patches between the civil works.
        int i=0;
        while(i<256&&t.high(i)<t.low(i)&&t.margin(i)==0)i++;
        if(i==256)return;
        if(region instanceof WorkArea work)work.sdbf$markAirport();
        BlockState[] states=Palette.VALUES;
        BlockState rock=Palette.TERRAIN,soil=states[PortBlock.DUST.ordinal()];
        BlockState air=Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        for(int a=0;a<16;a++)for(int b=0;b<16;b++) {
            int col=PortTile.index(a,b),low=t.low(col),high=t.high(col),margin=t.margin(col);
            if(high<low&&margin==0)continue;
            int rx=a+dx,rz=b+dz;
            if(rx<MoonField.WEST||rx>MoonField.EAST||rz<MoonField.NORTH||rz>MoonField.SOUTH)continue;
            int x=pos.getMinBlockX()+a,z=pos.getMinBlockZ()+b;
            if(margin!=0) {
                int natural=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,a,b);
                // Caves near the edge retain their mouths. Compact the top layers on a
                // deep cut or a crater instead of building down to the bottom of the world.
                int surface=natural+Math.floorDiv((DECK-natural)*margin+64,128);
                if(surface==natural&&high<low)continue;
                boolean paved=t.at(col,0)!=null;
                // Deep impact pits receive a bearing column grid beneath their compacted cap.
                int bed=paved&&(rx&7)==0&&(rz&7)==0?Math.min(natural+1,surface-43):surface-43;
                int fill=Math.max(level.getMinBuildHeight()+1,Math.max(bed,Math.min(natural+1,surface-3)));
                for(int y=natural;y>surface;y--)write(chunk,cursor.set(x,y,z),air);
                int stop=surface;
                if(surface==DECK&&paved)stop--;
                for(int y=fill;y<=stop;y++) {
                    if(y<DECK&&y>=DECK+low&&y<=DECK+high&&t.at(col,y-DECK)!=null)continue;
                    var p=cursor.set(x,y,z);
                    if(y>=surface-2||chunk.getBlockState(p).isAir())write(chunk,p,
                            y==surface?soil:paved&&y>=surface-3?states[PortBlock.BRICK.ordinal()]:rock);
                }
            }
            for(int y=low;y<=high;y++) {
                var material=t.at(col,y);
                if(material!=null)write(chunk,cursor.set(x,DECK+y,z),states[material.ordinal()]);
            }
        }
        PortCrates.install(region,t,at.getMiddleBlockX(),at.getMiddleBlockZ());
    }
    private static void write(ChunkAccess chunk,BlockPos pos,BlockState next) {
        var before=chunk.getBlockState(pos);
        if(before==next||before.is(Blocks.BEDROCK)||before.hasBlockEntity())return;
        chunk.setBlockState(pos,next,false);
    }

    /** A mod block, or its vanilla stand-in when the mod does not register it. */
    public static BlockState named(String name,net.minecraft.world.level.block.Block fallback) {
        var b=ForgeRegistries.BLOCKS.getValue(new ResourceLocation(name));
        if(b==null||b==Blocks.AIR||b.defaultBlockState().hasBlockEntity())b=fallback;
        return b.defaultBlockState();
    }

    /** Construct lazily after registry freeze. No energy networks, inventories or ticking props. */
    private static final class Palette {
        private static final BlockState TERRAIN=named("ad_astra:moon_stone",Blocks.STONE);
        private static final BlockState[] VALUES=java.util.Arrays.stream(PortBlock.PALETTE)
                .map(Palette::material).toArray(BlockState[]::new);
        private static BlockState material(PortBlock k) {
            return switch(k) {
                case AIR-> Blocks.AIR.defaultBlockState();
                case WHITE-> Blocks.WHITE_CONCRETE.defaultBlockState();
                case LIGHT-> Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
                case GRAY-> named("ad_astra:moon_deepslate",Blocks.GRAY_CONCRETE);
                case DARK-> named("ad_astra:iron_panel",Blocks.POLISHED_DEEPSLATE);
                case BLACK-> Blocks.BLACK_CONCRETE.defaultBlockState();
                case BLUE-> Blocks.BLUE_CONCRETE.defaultBlockState();
                case CYAN-> Blocks.CYAN_CONCRETE.defaultBlockState();
                case SKY-> Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
                case RED-> Blocks.RED_CONCRETE.defaultBlockState();
                case ORANGE-> named("ad_astra:desh_plateblock",Blocks.ORANGE_CONCRETE);
                case YELLOW-> Blocks.YELLOW_CONCRETE.defaultBlockState();
                case LIME-> Blocks.LIME_CONCRETE.defaultBlockState();
                case GREEN-> Blocks.GREEN_CONCRETE.defaultBlockState();
                case PURPLE-> Blocks.PURPLE_CONCRETE.defaultBlockState();
                case BROWN-> Blocks.BROWN_CONCRETE.defaultBlockState();
                case STONE-> named("ad_astra:moon_deepslate",Blocks.STONE);
                case ROCK-> named("ad_astra:moon_stone",Blocks.ANDESITE);
                case SLATE-> named("ad_astra:moon_deepslate",Blocks.DEEPSLATE_BRICKS);
                case TILE-> named("ad_astra:moon_stone_bricks",Blocks.POLISHED_ANDESITE);
                case SMOOTH-> Blocks.SMOOTH_STONE.defaultBlockState();
                case BRICK-> named("ad_astra:moon_stone_bricks",Blocks.STONE_BRICKS);
                case CUT-> Blocks.CUT_SANDSTONE.defaultBlockState();
                case ICE-> Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
                case RUST-> named("ad_astra:desh_plating",Blocks.ORANGE_TERRACOTTA);
                case MUD-> Blocks.GRAY_TERRACOTTA.defaultBlockState();
                case PALE-> Blocks.WHITE_TERRACOTTA.defaultBlockState();
                case WOOD-> Blocks.SPRUCE_PLANKS.defaultBlockState();
                case OAK-> Blocks.OAK_PLANKS.defaultBlockState();
                case METAL-> named("factory_blocks:large_plating",Blocks.POLISHED_ANDESITE);
                case STEEL-> named("factory_blocks:sturdy",Blocks.POLISHED_DEEPSLATE);
                case GRATE-> named("factory_blocks:grate",Blocks.CHISELED_DEEPSLATE);
                case CRATE-> named("factory_blocks:metalbox",Blocks.CHISELED_STONE_BRICKS);
                case PIPE,XPIPE,ZPIPE-> {
                    var s=named("ad_astra:moon_pillar",Blocks.POLISHED_BASALT);
                    yield s.hasProperty(RotatedPillarBlock.AXIS)?s.setValue(RotatedPillarBlock.AXIS,
                            k==PortBlock.PIPE?Direction.Axis.Y:k==PortBlock.XPIPE?Direction.Axis.X:Direction.Axis.Z):s;
                }
                case GLASS-> Blocks.GLASS.defaultBlockState();
                case FROST-> Blocks.WHITE_STAINED_GLASS.defaultBlockState();
                case AZURE-> Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
                case TINT-> Blocks.GRAY_STAINED_GLASS.defaultBlockState();
                case NIGHT-> Blocks.BLACK_STAINED_GLASS.defaultBlockState();
                case GOLD-> Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
                case AQUA-> Blocks.CYAN_STAINED_GLASS.defaultBlockState();
                case LAMP-> Blocks.SEA_LANTERN.defaultBlockState();
                case BLUE_LAMP-> Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
                case AMBER-> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                case BAR-> Blocks.IRON_BARS.defaultBlockState();
                case SLAB-> Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
                case TOP-> Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,SlabType.TOP);
                case RAIL_N,RAIL_E-> Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE,
                        k==PortBlock.RAIL_N?RailShape.NORTH_SOUTH:RailShape.EAST_WEST);
                case UP_N,UP_E,UP_S,UP_W-> Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,switch(k){
                            case UP_N->Direction.NORTH;case UP_E->Direction.EAST;
                            case UP_W->Direction.WEST;default->Direction.SOUTH;});
                case RUBBLE-> named("ad_astra:moon_cobblestone",Blocks.ANDESITE);
                case DUST-> named("ad_astra:moon_sand",Blocks.ANDESITE);
                case MOON_BRICK-> named("ad_astra:moon_stone_bricks",Blocks.STONE_BRICKS);
                case MOON_TILE-> named("ad_astra:polished_moon_stone",Blocks.POLISHED_ANDESITE);
                case FUEL-> named("factory_blocks:exhaust",Blocks.CHISELED_DEEPSLATE);
                case MARK-> Blocks.YELLOW_TERRACOTTA.defaultBlockState();
                case EDGE-> Blocks.WHITE_TERRACOTTA.defaultBlockState();
            };
        }
    }
}

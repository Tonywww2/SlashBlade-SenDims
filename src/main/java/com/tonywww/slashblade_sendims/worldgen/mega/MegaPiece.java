package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.concurrent.atomic.AtomicBoolean;

/** All mutable cursors live in postProcess, not on a shared structure start. */
public final class MegaPiece extends StructurePiece {
    private final MegaRoom room;
    private final BlockPos origin;
    private final Rotation rotation;
    private final ResourceLocation template;
    private final boolean supply;
    private final int support;
    private final AtomicBoolean published=new AtomicBoolean();
    private final StructureTemplateManager templates;

    MegaPiece(StructureTemplateManager templates,MegaLayout.Part part,int support) {
        super(SaturnRingWorldGenRegistry.MEGA_PIECE.get(),0,part.room().box());
        this.templates=templates;
        this.room=part.room(); this.origin=part.origin(); this.rotation=part.rotation();
        this.template=part.template(); this.supply=part.supply(); this.support=support;
    }

    public MegaPiece(StructurePieceSerializationContext context,CompoundTag tag) {
        super(SaturnRingWorldGenRegistry.MEGA_PIECE.get(),tag);
        templates=context.structureTemplateManager();
        room=MegaRoom.decode(tag.getCompound("Module"));
        origin=BlockPos.of(tag.getLong("Origin"));
        rotation=Rotation.values()[tag.getByte("Turn") & 3];
        template=new ResourceLocation(tag.getString("Template"));
        supply=tag.getBoolean("Supply");support=tag.getInt("Tie");
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag) {
        tag.put("Module",room.encode());
        tag.putLong("Origin",origin.asLong());
        tag.putByte("Turn",(byte)rotation.ordinal());
        tag.putString("Template",template.toString());
        tag.putBoolean("Supply",supply);tag.putInt("Tie",support);
    }

    public MegaRoom room() {return room;}

    private static final ResourceLocation COMB=ResourceLocation.fromNamespaceAndPath("productivebees","configurable_comb");

    // Bumblezone ore veins use block entities even for a completely natural comb.
    // Let the new room replace them via WorldGenRegion, which also retires their NBT.
    // Keep unrelated containers, machines and player builds intact.
    static boolean keepEntity(WorldGenLevel world,MegaRoom room,BlockState state) {
        if(!state.hasBlockEntity())return false;
        return !room.site().equals("wax") || !(world instanceof net.minecraft.server.level.WorldGenRegion)
                || !COMB.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                      RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
        if(room.kind().equals("atrium")) {
            carveAtrium(level,clip);
            return;
        }
        if (paint(level, clip) && published.compareAndSet(false, true)) MegaIndex.publish(level.getLevel(),room);
    }

    boolean paint(WorldGenLevel level, BoundingBox clip) {
        boolean area=room.district();
        MegaBlocks blocks;
        if (area) blocks=ExpanseTemplates.get(level.getLevel(),room);
        else {
            var source=templates.get(template).orElse(null);
            if (source==null || source.getSize().getY()==0)return false;
            blocks=MegaInterior.adapt(room,MegaBlocks.of(source));
        }
        boolean outer=room.role().equals("scenery");
        boolean porch=room.role().equals("porch");
        var b=room.box();
        if(b.getYSpan()!=blocks.height ||
            b.getXSpan()!=(rotation.ordinal()%2==0?blocks.width:blocks.depth)||
            b.getZSpan()!=(rotation.ordinal()%2==0?blocks.depth:blocks.width))return false;
        int ax=Math.max(b.minX(),clip.minX()),bx=Math.min(b.maxX(),clip.maxX());
        int az=Math.max(b.minZ(),clip.minZ()),bz=Math.min(b.maxZ(),clip.maxZ());
        int y0=origin.getY();
        int ay=Math.max(0,clip.minY()-y0),by=Math.min(blocks.height-1,clip.maxY()-y0);
        int mask=MegaBlocks.localMask(room.ports(),rotation);
        BlockState[] palette=blocks.palette[rotation.ordinal()];
        var cursor=new BlockPos.MutableBlockPos();
        // Work on the exact chunk intersection. For external pieces a missing cell means
        // keep the terrain, while an interior column is carved and filled in a single pass.
        for(int x=ax;x<=bx;x++)for(int z=az;z<=bz;z++){
            int dx=x-origin.getX(),dz=z-origin.getZ();
            int u=switch(rotation) {
                case NONE -> dx;case CLOCKWISE_90 -> dz;case CLOCKWISE_180 -> -dx;case COUNTERCLOCKWISE_90 -> -dz;
            };
            int v=switch(rotation) {
                case NONE -> dz;case CLOCKWISE_90 -> -dx;case CLOCKWISE_180 -> -dz;case COUNTERCLOCKWISE_90 -> dx;
            };
            int offset=blocks.index(u,v);
            int low=outer||area?Math.max(ay,blocks.first(offset)):ay;
            int high=area?Math.min(by,ExpanseTerrain.top(room,blocks,offset,x,z)):
                    outer?Math.min(by,blocks.last(offset)):by;
            if (high < low) continue;
            boolean sparse = outer || area && ExpanseTerrain.openWing(room, blocks, u);
            for(int y=low;y<=high;y++){
                int at=offset+y;
                int key=blocks.cells[at];
                if(sparse && key==MegaBlocks.KEEP)continue;
                if(blocks.portals!=null && (blocks.portals[at]&mask)!=0)key=MegaBlocks.CLEAR;
                BlockState state=palette[Math.max(0,key)];
                cursor.set(x,y+y0,z);
                var original=level.getBlockState(cursor);
                if(original==state||state.isAir()&&original.isAir()||original.is(Blocks.BEDROCK)||keepEntity(level,room,original))continue;
                level.setBlock(cursor,state,18);
            }
            if (area) ExpanseTerrain.finishColumn(level,room,cursor,x,z,y0+low,y0+blocks.last(offset));
        }
        if (area) {
            ExpanseFittings.place(level,clip,room,blocks);
            return true;
        }
        if(outer){
            for(var mark:blocks.markers) {
                var at=origin.offset(mark.pos().rotate(rotation));
                if(!clip.isInside(at)||mark.nbt()==null)continue;
                var meta=mark.nbt().getString("metadata");
                if(meta.startsWith("down/")||meta.startsWith("up/")) {
                    var dir=meta.startsWith("up/")?Direction.UP:Direction.DOWN;
                    var material=BuiltInRegistries.BLOCK.get(new ResourceLocation(meta.substring(meta.indexOf('/')+1)));
                    if(material!=Blocks.AIR)tie(level,clip,at,dir,material.defaultBlockState(),72);
                }
            }
            return false;
        }
        if (support!=0) {
            var dir=support>0?Direction.UP:Direction.DOWN;
            int r=porch?3:room.role().equals("arena")?20:9;
            int y=dir==Direction.UP?b.maxY()+1:b.minY()-1;
            BlockState post=switch(room.site()) {
                case "tide" -> Blocks.DARK_OAK_LOG.defaultBlockState();
                case "wax" -> Blocks.MUD_BRICKS.defaultBlockState();
                case "rain" -> Blocks.POLISHED_BASALT.defaultBlockState();
                default -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            };
            for(int a=-r;a<=r;a+=r*2)for(int c=-r;c<=r;c+=r*2) {
                var p=room.local(a,0,c).atY(y);
                if (clip.isInside(p)) tie(level,clip,p,dir,post,Math.abs(support));
            }
        }
        MegaFittings.place(level,clip,room,supply);
        return true;
    }

    private void carveAtrium(WorldGenLevel world,BoundingBox clip) {
        var b=room.box();
        boolean well=room.site().equals("well");
        int skip=room.boss().isEmpty()?-40:well?-1:15;
        int ax=Math.max(clip.minX(),b.minX()),bx=Math.min(clip.maxX(),b.maxX());
        int az=Math.max(clip.minZ(),b.minZ()),bz=Math.min(clip.maxZ(),b.maxZ());
        var p=new BlockPos.MutableBlockPos();
        for(int x=ax;x<=bx;x++)for(int z=az;z<=bz;z++) {
            int dx=x-origin.getX(),dz=z-origin.getZ(),d=dx*dx+dz*dz;
            if(d>28*28)continue;
            int setback=Math.max(0,d-400)/34;
            int floor=Math.max(clip.minY(),b.minY()+1+setback/2);
            int roof=Math.min(clip.maxY(),b.maxY()-setback-((x*7+z*5)&3));
            for(int y=floor;y<=roof;y++) {
                int h=y-origin.getY()-skip;
                if(h>=0&&h<32&&Math.abs(dx)<=24&&Math.abs(dz)<=24)continue;
                p.set(x,y,z);
                var s=world.getBlockState(p);
                if(s.isAir()||keepEntity(world,room,s)||s.is(Blocks.BEDROCK)||!s.getFluidState().isEmpty())continue;
                world.setBlock(p,Blocks.CAVE_AIR.defaultBlockState(),18);
            }
        }
    }

    private void tie(WorldGenLevel level,BoundingBox clip,BlockPos from,Direction dir,BlockState block,int max) {
        var p=from.mutable();
        boolean attached=false;
        int length=0;
        for(;length<=max;length++,p.move(dir)) {
            if(!clip.isInside(p)||level.isOutsideBuildHeight(p)||room.site().equals("well")&&p.getY()<151
                ||room.site().equals("rain")&&p.getY()>=128)break;
            var state=level.getBlockState(p);
            if(state.hasBlockEntity()||state.is(Blocks.BEDROCK))break;
            if(state.blocksMotion()&&!state.is(BlockTags.LEAVES)){attached=true;break;}
        }
        // A positive geometric tie terminates at the neighbouring module even if that
        // module's chunk pass is later in the list. A terrain support needs real rock.
        if(!attached&&(Math.abs(support)>=64||support==0||length<max))return;
        for(int i=0;i<length&&i<max;i++){
            p.set(from).move(dir,i);
            if (clip.isInside(p))level.setBlock(p,block,18);
        }
    }
}

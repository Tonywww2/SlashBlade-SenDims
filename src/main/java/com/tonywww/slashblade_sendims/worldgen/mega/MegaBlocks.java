package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import java.util.*;

/**
 * A template is compiled once, lazily, into vertical runs with palette indices.
 * Chunk placement can then read just its intersection, never the other 8-15 chunks
 * of a large room. No StructurePlaceSettings, NBT clones or per-placement rotation of
 * every block. Keys die with the world's template cache after a resource reload.
 */
final class MegaBlocks {
    private static final Map<StructureTemplate,MegaBlocks> CACHE = new WeakHashMap<>();
    private static final BlockState AIR=Blocks.AIR.defaultBlockState();
    static final int CLEAR=0, KEEP=-1;
    final int width,depth,height;
    final short[] cells;
    final byte[] portals;
    final BlockState[][] palette;
    private final List<StructureBlockInfo> jigsaws;
    final List<StructureBlockInfo> markers;
    private final int[] start,end;

    static MegaBlocks of(StructureTemplate template) {
        MegaBlocks blocks;
        synchronized(CACHE) { blocks=CACHE.get(template); }
        if(blocks!=null)return blocks;
        MegaBlocks candidate=new MegaBlocks(template);
        synchronized(CACHE){return CACHE.computeIfAbsent(template,ignored->candidate);}
    }

    List<StructureBlockInfo> jigsaws() {return jigsaws;}
    int index(int x,int z) {return (z*width+x)*height;}
    int first(int index) {return start[index/height];}
    int last(int index) {return end[index/height];}

    private MegaBlocks(StructureTemplate t) {
        var dim=t.getSize();
        width=dim.getX();depth=dim.getZ();height=dim.getY();
        if(width<1||depth<1||height<1||(long)width*height*depth>500000L||t.palettes.size()!=1)
            throw new IllegalArgumentException("Invalid mega structure palette or size "+dim);
        cells=new short[width*depth*height];
        Arrays.fill(cells,(short)KEEP);
        List<StructureBlockInfo> markers=new ArrayList<>(), joints=new ArrayList<>();
        IdentityHashMap<BlockState,Integer> states=new IdentityHashMap<>();
        states.put(AIR,CLEAR);
        start=new int[width*depth];end=new int[width*depth];
        Arrays.fill(start,height);Arrays.fill(end,-1);
        for(var b:t.palettes.get(0).blocks()) {
            var p=b.pos();
            if (p.getX()<0||p.getZ()<0||p.getY()<0||p.getX()>=width||p.getZ()>=depth||p.getY()>=height)
                throw new IllegalArgumentException("Block outside giant structure "+p);
            if(b.state().is(Blocks.STRUCTURE_BLOCK)) {markers.add(b);continue;}
            if(b.state().is(Blocks.JIGSAW)) {joints.add(b);continue;}
            if(b.state().hasBlockEntity())throw new IllegalArgumentException("Unbudgeted block entity "+b.state());
            int col=p.getZ()*width+p.getX();
            start[col]=Math.min(start[col],p.getY());
            end[col]=Math.max(end[col],p.getY());
            cells[col*height+p.getY()]=states.computeIfAbsent(b.state(),ignored->states.size()).shortValue();
        }
        this.markers=List.copyOf(markers);this.jigsaws=List.copyOf(joints);
        portals=joints.isEmpty()?null:new byte[cells.length];
        for(var joint:joints){
            Direction d=JigsawBlock.getFrontFacing(joint.state());
            int port=1<<((d.get2DDataValue()+2)%4+(joint.pos().getY()>=16?4:0));
            for(int s=-2;s<=2;s++)for(int y=0;y<5;y++){
                var p=joint.pos().relative(d.getClockWise(),s).above(y);
                int ix=index(p.getX(),p.getZ())+p.getY();
                portals[ix]=(byte)port;
                if (s==0&&y==0) cells[ix]=states.computeIfAbsent(Blocks.POLISHED_DEEPSLATE.defaultBlockState(),k->states.size()).shortValue();
            }
        }
        palette=rotations(states);
    }

    // Compiled once per geometric variant and shared by generation, protection and clearance.
    // A null column cell belongs to the terrain, explicit AIR is an authored cut.
    static MegaBlocks fromStates(int width, int height, int depth, BlockState[] states) {
        return new MegaBlocks(width, height, depth, states, null);
    }

    static MegaBlocks reshape(MegaBlocks source, BlockState[] states) {
        return new MegaBlocks(source.width, source.height, source.depth, states, source);
    }

    private MegaBlocks(int width, int height, int depth, BlockState[] blocks, MegaBlocks source) {
        if (width <= 0 || height <= 0 || depth <= 0 || (long) width*height*depth != blocks.length
                || blocks.length > 500000) throw new IllegalArgumentException("Invalid building shape");
        this.width=width; this.height=height; this.depth=depth;
        jigsaws=source == null ? List.of() : source.jigsaws;
        markers=source == null ? List.of() : source.markers;
        portals=source == null ? null : source.portals;
        cells=new short[blocks.length];
        start=new int[width*depth]; end=new int[width*depth];
        var states=new IdentityHashMap<BlockState,Integer>();
        states.put(AIR,CLEAR);
        for (int column = 0; column < start.length; column++) {
            int first=height, last=-1;
            for (int y=0, index=column*height; y<height; y++,index++) {
                BlockState block=blocks[index];
                if (block==null) {
                    cells[index]=KEEP;
                    continue;
                }
                first=Math.min(first,y);
                last=y;
                Integer key=states.get(block);
                if (key==null) {
                    if (block.hasBlockEntity() || states.size()>=Short.MAX_VALUE)
                        throw new IllegalArgumentException("Invalid building material " + block);
                    key=states.size();
                    states.put(block,key);
                }
                cells[index]=key.shortValue();
            }
            start[column]=first;
            end[column]=last;
        }
        palette=rotations(states);
    }

    private static BlockState[][] rotations(IdentityHashMap<BlockState,Integer> states) {
        var palette=new BlockState[4][states.size()];
        for(var rotation:Rotation.values()) {
            var row=palette[rotation.ordinal()];
            states.forEach((state,id)->row[id]=state.rotate(rotation));
        }
        return palette;
    }

    static int localMask(int mask,Rotation rotation) {
        int shift=rotation.ordinal();
        int lo=mask&15,hi=(mask>>4)&15;
        return ((lo>>shift|lo<<(4-shift))&15)|(((hi>>shift|hi<<(4-shift))&15)<<4);
    }
}

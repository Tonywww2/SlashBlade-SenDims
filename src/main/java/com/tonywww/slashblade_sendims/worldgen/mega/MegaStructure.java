package com.tonywww.slashblade_sendims.worldgen.mega;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import java.util.*;

public final class MegaStructure extends Structure {
    /** Sparse external scenery, split spatially before export. Never used as a protection volume. */
    private record Frame(ResourceLocation key,BlockPos lo,BlockPos hi,String use) {
        static final Codec<Frame> CODEC=RecordCodecBuilder.create(i->i.group(
            ResourceLocation.CODEC.fieldOf("template").forGetter(Frame::key),
            BlockPos.CODEC.fieldOf("min").forGetter(Frame::lo),
            BlockPos.CODEC.fieldOf("max").forGetter(Frame::hi),
            Codec.STRING.optionalFieldOf("use","always").forGetter(Frame::use)
        ).apply(i,Frame::new));
    }

    public static final Codec<MegaStructure> CODEC=RecordCodecBuilder.create(i->i.group(
        settingsCodec(i),
        Codec.STRING.fieldOf("site").forGetter(s->s.site),
        Codec.intRange(64,800).fieldOf("radius").forGetter(s->s.radius),
        BlockPos.CODEC.fieldOf("dais").forGetter(s->s.dais),
        Codec.floatRange(0,1).optionalFieldOf("generation_frequency",1.0F).forGetter(s->s.generationFrequency),
        Codec.intRange(0,100).fieldOf("chance").forGetter(s->s.chance),
        Codec.STRING.listOf().fieldOf("bosses").forGetter(s->s.bosses),
        Codec.STRING.listOf().fieldOf("normal").forGetter(s->s.normal),
        Codec.STRING.listOf().fieldOf("challenge").forGetter(s->s.challenge),
        Frame.CODEC.listOf().fieldOf("frames").forGetter(s->s.frames),
        ExpansePlan.CODEC.optionalFieldOf("expanse").forGetter(s->s.expanse)
    ).apply(i,MegaStructure::new));

    private final String site;
    private final int radius,chance;
    private final float generationFrequency;
    private final BlockPos dais;
    private final List<String> bosses,normal,challenge;
    private final List<Frame> frames;
    private final Optional<ExpansePlan> expanse;
    int radius() { return radius; }
    ExpansePlan plan() { return expanse.orElse(null); }

    private MegaStructure(StructureSettings settings,String site,int radius,BlockPos dais,float generationFrequency,int chance,
                          List<String> bosses,List<String> normal,List<String> challenge,List<Frame> frames,Optional<ExpansePlan> expanse) {
        super(settings);
        this.site=site;this.radius=radius;this.dais=dais;this.chance=chance;
        this.generationFrequency=generationFrequency;
        this.bosses=List.copyOf(bosses);this.normal=List.copyOf(normal);this.challenge=List.copyOf(challenge);
        this.frames=List.copyOf(frames);
        this.expanse=expanse;
        if(site.equals("port")==expanse.isPresent() || expanse.isPresent() && radius<400)
            throw new IllegalArgumentException("Invalid district layout: "+site);
        if(normal.isEmpty()||challenge.isEmpty()||bosses.isEmpty()||
            !Set.of("well","port","tide","rain","wax","ring","dock").contains(site))
            throw new IllegalArgumentException("Incomplete mega structure "+site);
    }

    public String site() {return site;}
    @Override public StructureType<?> type(){return SaturnRingWorldGenRegistry.MEGA.get();}


    /** Decide once per anchor, including outlying tiles, without consuming the layout RNG. */
    public boolean allowsStart(long seed, ChunkPos start) {
        if (generationFrequency >= 1.0F) return true;
        long bits = RandomSupport.mixStafford13(seed ^ start.toLong() ^ (0x9E3779B97F4A7C15L * site.hashCode()));
        return (bits >>> 40) * 0x1.0p-24F < generationFrequency;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (!allowsStart(c.seed(), c.chunkPos())) return Optional.empty();
        if(plan()!=null&&!plan().eligible(c,radius))return Optional.empty();
        if (conflicts(c))return Optional.empty();
        BlockPos start=new BlockPos(c.chunkPos().getMiddleBlockX(),0,c.chunkPos().getMiddleBlockZ());
        if(plan()!=null && (Math.abs((long)start.getX())+radius>=net.minecraft.world.level.Level.MAX_LEVEL_SIZE
                || Math.abs((long)start.getZ())+radius>=net.minecraft.world.level.Level.MAX_LEVEL_SIZE)) return Optional.empty();
        // A rejected optional wing must not change the room seed of another structure start.
        var random=RandomSource.create(c.random().nextLong()^site.hashCode());
        boolean special=random.nextInt(100)<chance;
        int which=bosses.size()==2 && random.nextInt(5)<2?1:0;
        String boss=special?bosses.get(which):"";
        int orientation=site.equals("port")?0:random.nextInt(4);
        int attempts=site.equals("port")?2:site.equals("tide")||site.equals("dock")?8:5;
        for(int attempt=0;attempt<attempts;attempt++){
            Rotation rot=site.equals("port")?Rotation.NONE:Rotation.values()[(orientation+attempt)&3];
            List<String> patterns=special?challenge:normal;
            String code=patterns.get(random.nextInt(patterns.size()));
            MegaLayout layout=new MegaLayout(site,code,start,rot,plan()==null?radius:plan().centralRadius(),RandomSource.create(random.nextLong()),dais,boss,which);
            if(!layout.fits())continue;
            int y=MegaSiting.locate(c,site,rot,layout.rooms());
            if(y==Integer.MIN_VALUE)continue;
            if(plan()!=null && plan().choose(c,start.above(y),layout.rooms().get(0),radius).isEmpty())continue;
            List<MegaLayout.Part> parts=layout.assemble(c);
            if(parts.isEmpty())continue;
            List<MegaPiece> pieces=new ArrayList<>(parts.size()+frames.size());
            BlockPos at=start.above(y);
            if(!addFrames(c,pieces,rot,at,special))continue;
            for(var part:parts) {
                var shifted=part.shifted(y);
                var b=shifted.room().box();
                if(!legal(c,b))return Optional.empty();
                pieces.add(new MegaPiece(c.structureTemplateManager(),shifted,support(part.room(),layout.rooms())));
            }
            return Optional.of(new GenerationStub(at,builder -> pieces.forEach(builder::addPiece)));
        }
        return Optional.empty();
    }

    private boolean addFrames(GenerationContext c,List<MegaPiece> into,Rotation r,BlockPos at,boolean special) {
        int seq=-1;
        // Clear a bounded, tapered shaft inside the landmark before its sparse features are
        // placed. The side caves, outer ribs and ordinary gaps remain natural terrain.
        if(site.equals("well")||site.equals("wax")) {
            int height=site.equals("well")?57:59;
            var shaft=BoundingBox.fromCorners(at.offset(-28,0,-28),at.offset(28,height,28));
            if(!legal(c,shaft))return false;
            var hollow=new MegaRoom(site,"scenery","atrium",special?site:"",at.asLong(),seq--,
                at,at,shaft,net.minecraft.core.Direction.SOUTH,0,0);
            into.add(new MegaPiece(c.structureTemplateManager(),
                new MegaLayout.Part(hollow,new ResourceLocation("minecraft","empty"),at,Rotation.NONE,false),0));
        }
        for(Frame f:frames){
            if(f.use.equals("normal")&&special || f.use.equals("challenge")&&!special)continue;
            BlockPos lo=at.offset(f.lo.rotate(r)),hi=at.offset(f.hi.rotate(r));
            BoundingBox box=BoundingBox.fromCorners(lo,hi);
            if(!legal(c,box))return false;
            var deck=new MegaRoom(site,"scenery",f.use,"",at.asLong(),seq--,at,lo,box,
                r.rotate(net.minecraft.core.Direction.SOUTH),0,0);
            into.add(new MegaPiece(c.structureTemplateManager(),new MegaLayout.Part(deck,f.key,lo,r,false),0));
        }
        return true;
    }

    private boolean legal(GenerationContext c,BoundingBox b){
        int floor=Math.max(c.heightAccessor().getMinBuildHeight()+1,site.equals("well")?151:Integer.MIN_VALUE);
        return b.minY()>=floor && b.maxY()<c.heightAccessor().getMaxBuildHeight()-1 &&
            (b.minX()>>4)>=c.chunkPos().x-8&&(b.maxX()>>4)<=c.chunkPos().x+8&&
            (b.minZ()>>4)>=c.chunkPos().z-8&&(b.maxZ()>>4)<=c.chunkPos().z+8;
    }

    private int support(MegaRoom room,List<MegaRoom> all) {
        if (room.role().equals("link")||room.role().equals("return"))return 0;
        boolean hanging=site.equals("rain");
        int gap=1000;
        for(var n:all) {
            if(n==room||n.center().getX()!=room.center().getX()||n.center().getZ()!=room.center().getZ())continue;
            int distance=hanging?n.box().minY()-room.box().maxY()-1:room.box().minY()-n.box().maxY()-1;
            if(distance>=0)gap=Math.min(gap,distance);
        }
        if(gap==1000) {
            if(site.equals("ring"))return 0;
            gap=site.equals("tide")?168:80;
        }
        return hanging?gap:-gap;
    }

    // Consult deterministic candidates and terrain. Never read neighbouring chunks or create starts.
    private boolean conflicts(GenerationContext c) {
        return switch(site) {
            // The full-size port owns its engineering footprint. MoonAirport excludes
            // other starts there independently of which chunk finishes first.
            case "port" -> false;
            // The atlas now excludes competing starts only along real courts. A false
            // positive from one of the many potential water/canopy lots must not veto a bay.
            case "tide" -> false;
            case "ring" -> reserved(c,"sdbf:relics/ring_port",13)||reserved(c,"sdbf:relics/ring_habitat",13);
            case "wax" -> reserved(c,"sdbf:relics/hive",12)
                || reserved(c,"the_bumblezone:sempiternal_sanctums",15)
                || reserved(c,"the_bumblezone:hanging_structures",12)
                || reserved(c,"the_bumblezone:throne_pillar",11)
                || reserved(c,"the_bumblezone:cell_maze",12);
            case "dock" -> reserved(c,"cataclysm:frosted_prison",14)
                || reserved(c,"cataclysm:abandoned_structures",10);
            default -> false;
        };
    }

    private static boolean reserved(GenerationContext c,String key,int radius) {
        var set=c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(new ResourceLocation(key));
        if (set==null||!(set.placement() instanceof RandomSpreadStructurePlacement grid))return false;
        int x=c.chunkPos().x,z=c.chunkPos().z,step=grid.spacing();
        for(int u=Math.floorDiv(x-radius,step);u<=Math.floorDiv(x+radius,step);u++)
            for(int v=Math.floorDiv(z-radius,step);v<=Math.floorDiv(z+radius,step);v++) {
                var p=grid.getPotentialStructureChunk(c.seed(),u*step,v*step);
                if(p.equals(c.chunkPos())) {
                    if(key.equals("sdbf:relics/hive"))continue;
                    return true;
                }
                if(Math.abs(p.x-x)>radius || Math.abs(p.z-z)>radius)continue;
                return true;
            }
        return false;
    }
}

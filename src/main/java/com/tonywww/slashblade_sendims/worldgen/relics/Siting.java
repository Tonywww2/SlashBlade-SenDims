package com.tonywww.slashblade_sendims.worldgen.relics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import java.util.*;

/** Only reads the source generator. No chunk loads, neighbouring starts or per-tick height checks. */
final class Siting {
    private static final ResourceKey<Biome> FROST=ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath("yungscavebiomes","frosted_caves"));
    private static final ResourceKey<Biome> DELTA=ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath("regions_unexplored","ancient_delta"));
    private final GenerationContext context;
    private final int x,z,width,length,height,depth,top,sea;
    private int rx,rz;
    private final Map<Long,NoiseColumn> cache=new HashMap<>();
    private final NoiseColumn center;
    private LevelHeightAccessor probeHeights;

    Siting(GenerationContext c,int x,int z,int w,int d,int h,int below) {
        context=c;
        this.x=x;
        this.z=z;
        width=w;
        length=d;
        height=h;
        depth=below;
        top=c.heightAccessor().getMaxBuildHeight()-1;
        sea=c.chunkGenerator().getSeaLevel();
        probeHeights=c.heightAccessor();
        center=column(0,0);
    }

    private NoiseColumn column(int dx,int dz) {
        long k=((long)dx<<32) | (dz&0xffffffffL);
        return cache.computeIfAbsent(k,ignored->context.chunkGenerator().getBaseColumn(x+dx,z+dz,
                probeHeights,context.randomState()));
    }

    // Only narrow secondary probes. The centre is full height and determines the same
    // set of ledges on every rotation. Keep whole noise cells at their original world Y.
    private void limitDeepProbes(int lowest, int highest) {
        var full=context.heightAccessor();
        if(probeHeights!=full || !RelicStructure.isDeepOne(context))return;
        // A different preliminary surface could change aquifers. Deep One's constant
        // zero never crosses NoiseChunk's surface threshold, even on a shorter column.
        var initial=context.randomState().router().initialDensityWithoutJaggedness();
        if(initial.minValue()!=0 || initial.maxValue()!=0)return;
        var generator=(NoiseBasedChunkGenerator)context.chunkGenerator();
        int cell=generator.generatorSettings().value().noiseSettings().getCellHeight();
        int bottom=Math.max(generator.getMinY(),full.getMinBuildHeight());
        int end=Math.min(generator.getMinY()+generator.getGenDepth(),full.getMaxBuildHeight());
        if(bottom%cell!=0 || end%cell!=0 || lowest<bottom || highest>=end || lowest>highest)return;
        int from=Math.floorDiv(lowest,cell)*cell;
        int to=(Math.floorDiv(highest,cell)+1)*cell;
        probeHeights=LevelHeightAccessor.create(from,to-from);
    }
    private static boolean solid(NoiseColumn a,int y) {
        var state=a.getBlock(y);
        return !state.isAir() && state.getFluidState().isEmpty() && !state.is(BlockTags.LEAVES)
            && !state.canBeReplaced();
    }
    private static boolean clear(NoiseColumn a,int lo,int hi) {
        for(int y=lo;y<=hi;y++)if(!a.getBlock(y).isAir())return false;
        return true;
    }
    private static int floor(NoiseColumn a,int hi,int lo) {
        for(int y=hi;y>=lo;y--) if(solid(a,y))return y;
        return lo-1;
    }
    private static int ceiling(NoiseColumn a,int lo,int hi) {
        for(int y=lo;y<=hi;y++)if(solid(a,y)&&solid(a,y+1))return y;
        return hi+1;
    }
    // Reject a bad footprint as soon as a blocking column is seen. In particular, do not
    // sample the remaining roof ties for a rotation that failed a check at its first corner.
    private List<NoiseColumn> lazyColumns(List<BlockPos> probes,Rotation r) {
        return new AbstractList<>() {
            final NoiseColumn[] memo=new NoiseColumn[probes.size()];
            @Override public int size(){return memo.length;}
            @Override public NoiseColumn get(int index){
                if(memo[index]==null){
                    var q=probes.get(index).rotate(r);
                    memo[index]=column(q.getX(),q.getZ());
                }
                return memo[index];
            }
        };
    }
    // 13 points at small sites, 25 on wide decks. Include the actual eaves, not just the core.
    private List<NoiseColumn> grid(boolean dense) {
        var probes=new ArrayList<BlockPos>(dense?25:13);
        for(int u=-2;u<=2;u++) for(int v=-2;v<=2;v++){
            if(!dense && (Math.abs(u)+Math.abs(v))%2!=0)continue;
            probes.add(new BlockPos(rx*u/2,0,rz*v/2));
        }
        return lazyColumns(probes,Rotation.NONE);
    }
    private boolean clearBiome(int colX,int y,int colZ,boolean cavern) {
        var biome=context.biomeSource().getNoiseBiome(QuartPos.fromBlock(colX),
            QuartPos.fromBlock(y),QuartPos.fromBlock(colZ),context.randomState().sampler());
        // Delta pools can replace finished floors and even their block entities.
        return !biome.is(FROST) && !(cavern && biome.is(DELTA));
    }
    int pick(String site,Rotation r,List<BlockPos> ties) {
        boolean swap=r==Rotation.CLOCKWISE_90 || r==Rotation.COUNTERCLOCKWISE_90;
        rx=swap?length:width;
        rz=swap?width:length;
        int y=switch(site) {
            case "deep_roof","cloud","under" -> suspended(site,r,ties);
            case "deep_apron" -> acid(sea-1);
            case "deep_shore" -> acid(sea+1);
            case "deep_acid" -> acid(sea+4);
            case "deep_mine","deep_cave","deep_temple","nether","hive" -> cavern(site,r,ties);
            case "tree" -> lagoon(r,ties);
            case "ring" -> orbit();
            case "belt" -> asteroid(r,ties);
            default -> terrace(site.equals("end"),r,ties);
        };
        if(y<0 || !site.startsWith("deep_"))return y;
        // Ice sheets are a late feature and can cover all the air in a room.
        boolean cave=site.equals("deep_cave") || site.equals("deep_mine") || site.equals("deep_temple");
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            if(!clearBiome(x+i*rx,y+2,z+j*rz,cave))return -1;
        }
        return y;
    }

    private int terrace(boolean end,Rotation r,List<BlockPos> ties) {
        int min=end?28:Math.max(1,sea-1);
        int c=floor(center,top,min);
        if(c<min || !center.getBlock(c+1).getFluidState().isEmpty())return -1;
        boolean large=Math.max(rx,rz)>=36;
        var samples=grid(large);
        int[] heights=new int[samples.size()];
        for(int i=0;i<heights.length;i++){
            var a=samples.get(i);
            int g=floor(a,top,min);
            if(g<min || Math.abs(g-c)>(large?16:10) || !a.getBlock(g+1).getFluidState().isEmpty())return -1;
            heights[i]=g;
        }
        Arrays.sort(heights);
        int high=heights[heights.length-1],low=heights[0];
        // A shallow cut on the uphill edge, fill at the downhill toe. Reject cliff and crater spans.
        int y=Math.max(high-(large?3:1),heights[heights.length*3/4]+1);
        if(y-low>(large?13:9) || y-heights[heights.length/2]>(large?7:5))return -1;
        for(BlockPos p:ties){
            var q=p.rotate(r);
            var a=column(q.getX(),q.getZ());
            int g=floor(a,top,min);
            if(g<min || g>y+1 || y-g>q.getY() || !a.getBlock(g+1).getFluidState().isEmpty())return -1;
        }
        return y;
    }

    private int lagoon(Rotation r,List<BlockPos> ties) {
        // The north pagoda needs more headroom than a waterside cloister.
        if(!clear(center,sea+8,sea+Math.min(height,19)))return -1;
        int high=sea, water=0;
        var cols=grid(true);
        for(var a:cols) {
            int g=floor(a,sea+10,sea-65);
            if(g<sea-65 || g>sea+9)return -1;
            high=Math.max(high,g);
            if(!a.getBlock(sea-1).getFluidState().isEmpty())water++;
        }
        int y=Math.max(sea+2,high+1);
        if(water<cols.size()/5)return -1;
        for(var a:cols)if(!clear(a,y,y+Math.min(height-1,9)))return -1;
        for(BlockPos p:ties){
            var q=p.rotate(r);
            if(!clear(column(q.getX(),q.getZ()),y,y+q.getY()))return -1;
        }
        return y;
    }

    private int acid(int y) {
        // Noise settings specify the first air layer. The last acid source is one below it.
        var fluid=((NoiseBasedChunkGenerator)context.chunkGenerator()).generatorSettings()
                .value().defaultFluid().getFluidState().getType();
        if(!center.getBlock(sea-1).getFluidState().is(fluid))return -1;
        limitDeepProbes(sea-1,Math.max(sea-1,y+height-1));
        for(var a:grid(false)){
            if(!a.getBlock(sea-1).getFluidState().is(fluid) || !clear(a,sea,y+height-1))return -1;
        }
        return y;
    }

    private int suspended(String site,Rotation rot,List<BlockPos> local) {
        boolean deep=site.equals("deep_roof"),under=site.equals("under");
        int low=deep?12:under?38:Math.max(1,context.heightAccessor().getMinBuildHeight()+1);
        int high=deep?Math.min(top-2,220):under?145:top-2;
        if(deep && center.getBlock(11).getFluidState().isEmpty())return -1;
        int lid;
        if(under) {
            lid=-1;
            for(int c=high;c>=low+height+depth+3;c--){
                if(solid(center,c) && solid(center,c+1) && clear(center,c-height-depth-3,c-1)){
                    lid=c;break;
                }
            }
        } else lid=ceiling(center,low,high);
        if(lid>high || lid<low+height+depth+3)return -1;
        if(deep) {
            // Include every permitted drop, the lowest hanging pod and both blocks
            // of the last possible solid pair in ceiling(start, start + 46).
            int first=Math.max(low+depth+1,lid-height-26), last=lid-height-3;
            int below=Math.min(depth,5), above=Math.max(0,height-2);
            for(var tie:local) {
                if(tie.getY()<0)below=Math.max(below,-tie.getY());
                else above=Math.max(above,tie.getY()+47);
            }
            limitDeepProbes(first-below,Math.min(top,last+above));
        }
        var anchors=lazyColumns(local,rot);
        var cols=grid(true);
        // Lower the whole truss when a nearby lip drops below the centre. A higher deck is
        // preferable to a longer chain, but shafts through the occupied deck are never acceptable.
        for(int drop=3;drop<=26;drop++){
            int y=lid-height-drop;
            if(y-depth<=low || !clear(center,y-depth,lid-1))break;
            boolean fits=true;
            for(var a:cols) {
                if(!clear(a,y-Math.min(depth,5),y+height-2)){fits=false;break;}
            }
            if(!fits)continue;
            for(int i=0;i<anchors.size();i++){
                var a=anchors.get(i);
                int start=y+local.get(i).getY();
                if(start<y){
                    if(!clear(a,start,y)){fits=false;break;}
                }else if(!clear(a,y,start-1) || ceiling(a,start,Math.min(top-1,start+46))>Math.min(top-1,start+46)){
                    fits=false;break;
                }
            }
            if(fits)return y;
        }
        return -1;
    }

    private int cavern(String site,Rotation r,List<BlockPos> ties) {
        boolean mine=site.equals("deep_mine"),hive=site.equals("hive"),nether=site.equals("nether");
        boolean temple=site.equals("deep_temple");
        int min=nether?35:hive?Math.max(12,sea+1):151;
        int max=(nether?120:hive?Math.min(top-5,220):300)-height;
        if(max<min)return -1;
        int gap=mine?5:nether?9:Math.min(10,height-1);
        var ledges=new ArrayList<Integer>();
        for(int y=min;y<=max;y++)if(solid(center,y) && clear(center,y+1,y+gap) &&
                context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x),
                    QuartPos.fromBlock(y),QuartPos.fromBlock(z),context.randomState().sampler())))ledges.add(y);
        if(ledges.isEmpty())return -1;
        int start=context.random().nextInt(ledges.size());
        int foundation=temple?17:mine?32:24;
        boolean deep=site.startsWith("deep_");
        if(deep) {
            // Union of all possible grid, doorway and pier reads, including failed
            // candidates. Rotation only changes X/Z. Do not narrow to the winning Y.
            int below=mine?16:18, above=Math.max(gap,5);
            for(var tie:ties) {
                below=Math.max(below,foundation-tie.getY());
                above=Math.max(above,tie.getY());
            }
            limitDeepProbes(ledges.get(0)-below,ledges.get(ledges.size()-1)+above);
        }
        int best=-1,rank=Integer.MIN_VALUE;
        var cols=grid(false);
        int minGround=temple?11:mine?6:8, minOpen=temple?6:mine?4:9, minHead=temple?4:mine?3:7;
        candidate:
        for(int k=0;k<ledges.size();k++){
            int y=ledges.get((start+k)%ledges.size());
            if(temple && !solid(center,y-1))continue;
            int clearHead=0,open=0,ground=0,remaining=cols.size();
            boolean wet=false;
            for(var a:cols){
                if(!a.getBlock(y+1).getFluidState().isEmpty())wet=true;
                if(floor(a,y,y-(mine?16:18))>=y-(mine?16:18))ground++;
                if(clear(a,y+1,y+3))open++;
                if(clear(a,y+1,y+gap))clearHead++;
                remaining--;
                // Other dimensions keep their original full grid and pier traversal.
                if((deep || remaining==0) && (wet || ground+remaining<minGround ||
                        open+remaining<minOpen || clearHead+remaining<minHead))
                    continue candidate;
            }
            // A tie always keeps the first accepted ledge in the original random order.
            int score=clearHead+2*ground+(mine?Math.min(open,8):open);
            if((deep && score<=rank) || (temple && !templeApproach(y,r)))continue;
            for(var p:ties) {
                var q=p.rotate(r);
                int pier=y+q.getY(),stop=pier-foundation;
                if(floor(column(q.getX(),q.getZ()),pier,stop)<stop)continue candidate;
            }
            if(score>rank){rank=score;best=y;}
        }
        return best;
    }

    private boolean templeApproach(int y,Rotation rotation) {
        // Local west is the maze entrance. The outer probe lies two blocks beyond
        // the template, so an open interior cannot conceal a sealed doorway.
        for(int dx : new int[]{-20,-23}) {
            var p=new BlockPos(dx,0,0).rotate(rotation);
            var a=column(p.getX(),p.getZ());
            if(!clear(a,y+2,y+5) || floor(a,y+1,y-4)<y-4)return false;
        }
        return true;
    }

    private int asteroid(Rotation rot,List<BlockPos> local) {
        int g=floor(center,top,12);
        if(g<12||!solid(center,g-4))return -1;
        int high=g,low=g;
        var anchors=lazyColumns(local,rot);
        for(var a:anchors) {
            int floor=floor(a,top,8);
            if(floor<8 || !solid(a,floor-1))return -1;
            high=Math.max(high,floor);
            low=Math.min(low,floor);
            if(high-low>19)return -1;
        }
        int y=high+3;
        for(var a:grid(false))if(!clear(a,y,y+height))return -1;
        return y;
    }

    private int orbit() {
        int y=top-height-1-context.random().nextInt(4);
        boolean upper=true,lower=true;
        for(var a:grid(true)) {
            if(upper && !clear(a,y-2,y+height))upper=false;
            if(lower && !clear(a,3,5+height+2))lower=false;
            if(!upper && !lower)return -1;
        }
        return upper?y:5;
    }
}

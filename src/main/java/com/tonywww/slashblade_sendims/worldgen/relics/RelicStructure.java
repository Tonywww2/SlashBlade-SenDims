package com.tonywww.slashblade_sendims.worldgen.relics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Mirror;
import java.util.*;
import twilightforest.util.LegacyLandmarkPlacements;

/** The anchor is the local deck centre. All variants in one pool share that point. */
public final class RelicStructure extends Structure {
    private static final ResourceKey<NoiseGeneratorSettings> DEEP_ONE = ResourceKey.create(
            Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("sdbf", "deep_realm_level_1"));

    public static boolean isDeepOne(GenerationContext context) {
        return isDeepOne(context.chunkGenerator());
    }

    public static boolean isDeepOne(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.stable(DEEP_ONE);
    }

    private record Part(ResourceLocation id, BlockPos offset) {
        static final Codec<Part> CODEC=RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Part::id),
            BlockPos.CODEC.fieldOf("offset").forGetter(Part::offset)
        ).apply(i,Part::new));
    }
    // Vanilla placement permits just one exclusion zone. Reserve the footprints of additional
    // neighbours without recursively asking for other starts or touching unloaded chunks.
    private record Buffer(ResourceLocation set,int radius) {
        static final Codec<Buffer> CODEC=RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("set").forGetter(Buffer::set),
            Codec.intRange(1,16).fieldOf("radius").forGetter(Buffer::radius)
        ).apply(i,Buffer::new));
        boolean reserved(GenerationContext c) {
            var other=c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(set);
            if(other==null || !(other.placement() instanceof RandomSpreadStructurePlacement p))return false;
            int x=c.chunkPos().x,z=c.chunkPos().z,s=p.spacing();
            for(int u=Math.floorDiv(x-radius,s);u<=Math.floorDiv(x+radius,s);u++)
                for(int v=Math.floorDiv(z-radius,s);v<=Math.floorDiv(z+radius,s);v++){
                    var at=p.getPotentialStructureChunk(c.seed(),u*s,v*s);
                    if(Math.abs(at.x-x)<=radius && Math.abs(at.z-z)<=radius)return true;
                }
            return false;
        }
    }
    public static final Codec<RelicStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
        settingsCodec(i), Codec.STRING.fieldOf("site").forGetter(s -> s.site),
        ResourceLocation.CODEC.listOf().fieldOf("templates").forGetter(s -> s.ids),
        BlockPos.CODEC.fieldOf("deck").forGetter(s -> s.deck),
        BlockPos.CODEC.optionalFieldOf("bounds",BlockPos.ZERO).forGetter(s -> s.bounds),
        Part.CODEC.listOf().optionalFieldOf("wings",List.of()).forGetter(s -> s.wings),
        BlockPos.CODEC.listOf().optionalFieldOf("ties",List.of()).forGetter(s -> s.ties),
        Buffer.CODEC.listOf().optionalFieldOf("buffers",List.of()).forGetter(s -> s.buffers),
        Codec.intRange(0,16).optionalFieldOf("landmark_clearance",0).forGetter(s -> s.landmarkClearance),
        Codec.intRange(1,64).optionalFieldOf("bottom_clearance",1).forGetter(s -> s.bottomClearance)
    ).apply(i, RelicStructure::new));
    private final String site;
    private final List<ResourceLocation> ids;
    private final BlockPos deck;
    private final BlockPos bounds;
    private final List<Part> wings;
    private final List<BlockPos> ties;
    private final List<Buffer> buffers;
    private final int landmarkClearance, bottomClearance;

    RelicStructure(StructureSettings settings, String site, List<ResourceLocation> ids, BlockPos deck,
          BlockPos bounds,List<Part> wings,List<BlockPos> ties,List<Buffer> buffers, int landmarkClearance, int bottomClearance) {
        super(settings);
        this.site=site;
        this.ids=List.copyOf(ids);
        this.deck=deck;
        this.bounds=bounds;
        this.wings=List.copyOf(wings);
        this.ties=List.copyOf(ties);
        this.buffers=List.copyOf(buffers);
        this.landmarkClearance=landmarkClearance;
        this.bottomClearance=bottomClearance;
        if (ids.isEmpty() || !Set.of("deep_mine","deep_cave","deep_temple","deep_apron","deep_acid","deep_roof","deep_shore",
            "under","cloud","ring","belt","tree","surface","end","nether","hive").contains(site))
            throw new IllegalArgumentException("Invalid site " + site);
    }

    @Override public StructureType<?> type() { return SaturnRingWorldGenRegistry.RELIC_SITE.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (site.startsWith("deep_") && !isDeepOne(c)) return Optional.empty();
        // Twilight's forced landmarks share this centre grid, independent of the chosen boss.
        // Check chunk coordinates directly, including across region boundaries.
        if (landmarkClearance > 0) {
            var at = c.chunkPos();
            for (int dx = -landmarkClearance; dx <= landmarkClearance; dx++)
                for (int dz = -landmarkClearance; dz <= landmarkClearance; dz++)
                    if (LegacyLandmarkPlacements.chunkHasLandmarkCenter(at.x + dx, at.z + dz))
                        return Optional.empty();
        }
        for(var buffer:buffers)if(buffer.reserved(c))return Optional.empty();
        var rand=c.random();
        var id=ids.get(rand.nextInt(ids.size()));
        var t=c.structureTemplateManager().getOrCreate(id);
        if (t.getSize().getX()==0) return Optional.empty();
        var size=wings.isEmpty()?t.getSize():bounds;
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        if (site.equals("end") && (long)x*x+(long)z*z<1050L*1050L) return Optional.empty();
        Rotation r=Rotation.values()[rand.nextInt(4)];
        int h=size.getY()-deck.getY();
        var ground=new Siting(c,x,z,size.getX()/2,size.getZ()/2,h,deck.getY());
        // Measure clearance from the template floor, including any pods below the deck.
        int minDeck = Math.max(0, c.heightAccessor().getMinBuildHeight() + deck.getY() + bottomClearance);
        int y=ground.pick(site,r,ties);
        // Rotate the same building to put its tall bay and active entrances on a clearer side.
        if(y<minDeck && !ties.isEmpty() && !site.equals("belt")) {
            int attempts=site.equals("deep_mine")?2:4;
            for(int turn=1;turn<attempts && y<minDeck;turn++){
                r=r.getRotated(Rotation.CLOCKWISE_90);
                y=ground.pick(site,r,ties);
            }
        }
        if (y<minDeck
            || y+h>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        var pos=new BlockPos(x,y,z);
        var origin=pos.subtract(StructureTemplate.transform(deck,Mirror.NONE,r,BlockPos.ZERO));
        var facing=r;
        return Optional.of(new GenerationStub(pos,b -> {
            b.addPiece(new RelicPiece(c.structureTemplateManager(),id,origin,facing));
            for (Part part:wings) {
                var p=origin.offset(StructureTemplate.transform(part.offset,Mirror.NONE,facing,BlockPos.ZERO));
                b.addPiece(new RelicPiece(c.structureTemplateManager(),part.id,p,facing));
            }
        }));
    }

}

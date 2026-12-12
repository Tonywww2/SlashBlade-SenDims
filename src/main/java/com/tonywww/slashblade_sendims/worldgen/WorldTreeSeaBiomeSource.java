package com.tonywww.slashblade_sendims.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.*;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldTreeSeaBiomeSource extends BiomeSource {
    public static final Codec<WorldTreeSeaBiomeSource> CODEC=RecordCodecBuilder.create(i->i.group(
        Biome.CODEC.fieldOf("roots").forGetter(s->s.roots),
        Biome.CODEC.fieldOf("shallows").forGetter(s->s.shallows),
        Biome.CODEC.fieldOf("depths").forGetter(s->s.depths),
        Codec.LONG.optionalFieldOf("layout_seed",20261004L).forGetter(s->s.field.seed),
        Codec.intRange(16,96).optionalFieldOf("sea_level",64).forGetter(s->s.field.seaLevel),
        Codec.intRange(280,600).optionalFieldOf("tree_spacing",360).forGetter(s->s.field.spacing),
        Codec.intRange(120,400).optionalFieldOf("crown_radius",289).forGetter(s->s.field.crownRadius),
        // Optional hallowed trees: one tree in hallow_rarity uses these three biomes around its island.
        Biome.CODEC.optionalFieldOf("hallow_roots").forGetter(s->s.hallowRoots),
        Biome.CODEC.optionalFieldOf("hallow_shallows").forGetter(s->s.hallowShallows),
        Biome.CODEC.optionalFieldOf("hallow_depths").forGetter(s->s.hallowDepths),
        Codec.intRange(0,64).optionalFieldOf("hallow_rarity",0).forGetter(s->s.hallowRarity)
    ).apply(i,WorldTreeSeaBiomeSource::new));
    private final Holder<Biome> roots,shallows,depths;
    private final Optional<Holder<Biome>> hallowRoots,hallowShallows,hallowDepths;
    private final int hallowRarity;
    private final boolean hallowEnabled;
    public final WorldTreeField field;
    // Altitude does not affect this classifier. Bound the cache to this source/seed instance.
    private final ConcurrentHashMap<Long,Holder<Biome>> horizontalBiomes=new ConcurrentHashMap<>();
    public WorldTreeSeaBiomeSource(Holder<Biome> roots,Holder<Biome> shallows,Holder<Biome> depths,long seed,int sea,int spacing,int crown){
        this(roots,shallows,depths,seed,sea,spacing,crown,Optional.empty(),Optional.empty(),Optional.empty(),0);
    }
    public WorldTreeSeaBiomeSource(Holder<Biome> roots,Holder<Biome> shallows,Holder<Biome> depths,long seed,int sea,int spacing,int crown,
            Optional<Holder<Biome>> hallowRoots,Optional<Holder<Biome>> hallowShallows,Optional<Holder<Biome>> hallowDepths,int hallowRarity){
        this.roots=roots;this.shallows=shallows;this.depths=depths;
        this.hallowRoots=hallowRoots;this.hallowShallows=hallowShallows;this.hallowDepths=hallowDepths;this.hallowRarity=hallowRarity;
        hallowEnabled=hallowRarity>0&&hallowRoots.isPresent()&&hallowShallows.isPresent()&&hallowDepths.isPresent();
        field=new WorldTreeField(seed,sea,spacing,crown,hallowEnabled?hallowRarity:0);
    }
    @Override protected Codec<? extends BiomeSource> codec(){return CODEC;}
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes(){
        return hallowEnabled ? Stream.of(roots,shallows,depths,hallowRoots.get(),hallowShallows.get(),hallowDepths.get())
                : Stream.of(roots,shallows,depths);
    }
    @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler){
        long key=WorldTreeField.mix(((long)x<<32)^(z&0xffffffffL));
        Holder<Biome> cached=horizontalBiomes.get(key);
        if(cached!=null)return cached;
        Holder<Biome> result=horizontalBiomes.computeIfAbsent(key,k->{
            long surface=field.surfaceAt(x<<2,z<<2);
            int floor=WorldTreeField.surfaceFloor(surface);
            if(hallowEnabled&&WorldTreeField.surfaceHallowed(surface))
                return floor>=field.seaLevel ? hallowRoots.get() : floor>=field.seaLevel-11 ? hallowShallows.get() : hallowDepths.get();
            return floor>=field.seaLevel ? roots : floor>=field.seaLevel-11 ? shallows : depths;
        });
        if(horizontalBiomes.size()>16384){
            int removed=0;
            for(Long old:horizontalBiomes.keySet()){horizontalBiomes.remove(old);if(++removed==2048)break;}
        }
        return result;
    }
}

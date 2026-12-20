package com.tonywww.slashblade_sendims.worldgen.relics;

import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.event.ForgeEventFactory;

public final class RelicPiece extends FixedTemplatePiece {
    private static StructurePlaceSettings settings(Rotation r) {
        return new StructurePlaceSettings().setRotation(r).setIgnoreEntities(true).setKeepLiquids(false)
            .setKnownShape(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
            .addProcessor(StationRotation.INSTANCE);
    }
    RelicPiece(StructureTemplateManager manager,ResourceLocation id,BlockPos origin,Rotation r) {
        super(SaturnRingWorldGenRegistry.RELIC_PIECE.get(),manager,id,settings(r),origin);
    }
    public RelicPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(SaturnRingWorldGenRegistry.RELIC_PIECE.get(),tag,context.structureTemplateManager(),
            id -> settings(Rotation.valueOf(tag.getString("Rot"))));
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag) {
        super.addAdditionalSaveData(c,tag);
        tag.putString("Rot",getRotation().name());
    }
    @Override protected void handleDataMarker(String marker,BlockPos pos,ServerLevelAccessor level,
                                               RandomSource random,BoundingBox clip) {
        if (!clip.isInside(pos)) return;
        if(marker.startsWith("grade/") || marker.startsWith("fill/")){
            embankment(marker,pos,level,clip);
            return;
        }
        if(marker.startsWith("quay/")){
            quay(marker,pos,level,clip);
            return;
        }
        if (marker.startsWith("guard/")) {
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            if (!level.getBlockState(pos.above()).isAir()) return;
            var kind=BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(marker.substring(6)));
            if (kind.isEmpty() || !(kind.get().create(level.getLevel()) instanceof Mob guard)) return;
            guard.moveTo(pos,random.nextFloat()*360,0);
            ForgeEventFactory.onFinalizeSpawn(guard,level,level.getCurrentDifficultyAt(pos),MobSpawnType.STRUCTURE,null,null);
            if (!guard.isSpawnCancelled()) {
                guard.setPersistenceRequired();
                level.addFreshEntityWithPassengers(guard);
            }
            return;
        }
        boolean up=marker.startsWith("up/");
        if (!up && !marker.startsWith("down/")) return;
        var state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(marker.substring(marker.indexOf('/')+1))).defaultBlockState();
        // A chain through leaves or a pile through kelp should reach the actual load-bearing layer.
        // Skip the entire run if there is no anchor within reach.
        Direction dir=up?Direction.UP:Direction.DOWN;
        int length=gap(level,pos,dir,up?48:76,clip);
        if(length<=0)return;
        for(int i=0;i<length;i++)level.setBlock(pos.relative(dir,i),state,2);
    }
    private static boolean permeable(BlockState b) {
        if(b.hasBlockEntity())return false;
        if(b.isAir() || b.canBeReplaced() || b.is(Blocks.POWDER_SNOW) || b.is(BlockTags.LEAVES) || b.getBlock() instanceof BushBlock
                || b.getBlock() instanceof GrowingPlantBlock || b.is(Blocks.BIG_DRIPLEAF_STEM) || b.is(Blocks.BIG_DRIPLEAF)
                || b.is(BlockTags.FLOWERS) || b.is(Blocks.LILY_PAD) || b.is(Blocks.VINE)
                || (!b.getFluidState().isEmpty() && !b.blocksMotion()))return true;
        if(b.blocksMotion())return false;
        // These modded decorations touch the bottom of the island after the noise pass.
        var key=BuiltInRegistries.BLOCK.getKey(b.getBlock());
        return key.getNamespace().equals("aether") && key.getPath().endsWith("_aercloud")
            || key.getNamespace().equals("undergarden") && key.getPath().startsWith("droopvine");
    }
    private static int gap(ServerLevelAccessor level,BlockPos pos,Direction dir,int limit,BoundingBox clip){
        for(int i=0;i<=limit;i++) {
            var p=pos.relative(dir,i);
            if(!clip.isInside(p) || level.isOutsideBuildHeight(p))return -1;
            var state=level.getBlockState(p);
            if(!permeable(state))return state.blocksMotion()?i:-1;
        }
        return -1;
    }
    private void embankment(String marker,BlockPos pos,ServerLevelAccessor level,BoundingBox clip) {
        // Work in this column only. The terrain is already carved. Do not write through solid rock.
        boolean stair=marker.startsWith("grade/");
        var bits=marker.split("/");
        int drop=Integer.parseInt(bits[1]);
        int distance=gap(level,pos,Direction.DOWN,stair?21:18,clip);
        if(distance<=drop)return;
        var stone=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(bits[2])).defaultBlockState();
        for(int n=distance-1;n>=drop;n--)level.setBlock(pos.below(n),stone,2);
        if(stair){
            var facing=getRotation().rotate(Direction.byName(bits[3]));
            var step=Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,facing);
            level.setBlock(pos.below(drop),step,2);
        }
    }
    private void quay(String marker,BlockPos pos,ServerLevelAccessor level,BoundingBox clip){
        int ix=Integer.parseInt(marker.split("/")[1]);
        int above=Math.max(0,pos.getY()-level.getLevel().getSeaLevel());
        int drop=Math.min(ix,above);
        // Settle against a rising bank or continue as a flat jetty above the water.
        int free=gap(level,pos,Direction.DOWN,drop+1,clip);
        if(free==0)return;
        if(free>0)drop=Math.min(drop,free-1);
        var p=pos.below(drop);
        if(!clip.isInside(p) || level.isOutsideBuildHeight(p) || !permeable(level.getBlockState(p)))return;
        boolean edge=marker.endsWith("/edge");
        var wood=Blocks.SPRUCE_PLANKS.defaultBlockState();
        var stairs=Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,getRotation().rotate(Direction.NORTH));
        level.setBlock(p,edge || ix>above || drop<ix?wood:stairs,2);
        if(edge && ix%3==0){
            int height=gap(level,p.below(),Direction.DOWN,76,clip);
            for(int n=1;n<=height;n++)level.setBlock(p.below(n),Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),2);
            if(clip.isInside(p.above()) && permeable(level.getBlockState(p.above()))){
                level.setBlock(p.above(),Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),2);
                if(ix==9 && clip.isInside(p.above(2)) && permeable(level.getBlockState(p.above(2))))
                    level.setBlock(p.above(2),Blocks.LANTERN.defaultBlockState(),2);
            }
        }
    }
}

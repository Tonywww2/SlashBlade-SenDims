package com.tonywww.slashblade_sendims.registeries;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class SBSDBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SenDims.MOD_ID);

    public static final RegistryObject<Block> SATURN_STONE = register("saturn_stone", Blocks.STONE, MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> SATURN_COBBLESTONE = register("saturn_cobblestone", Blocks.COBBLESTONE, MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> SATURN_DEEPSLATE = register("saturn_deepslate", Blocks.DEEPSLATE, MapColor.DIRT);
    public static final RegistryObject<Block> SATURN_COBBLED_DEEPSLATE = register("saturn_cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, MapColor.DIRT);
    public static final RegistryObject<Block> SATURN_SANDSTONE = register("saturn_sandstone", Blocks.SANDSTONE, MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> POROUS_SATURN_STONE = register("porous_saturn_stone", Blocks.TUFF);
    public static final RegistryObject<Block> SOUL_CRYSTAL_CLUSTER = BLOCKS.register("soul_crystal_cluster", () ->
            new Block(BlockBehaviour.Properties.copy(Blocks.SEA_LANTERN)
                    .noOcclusion()
                    .explosionResistance(8)
                    .strength(16)
            ));

    private static final ResourceKey<ConfiguredFeature<?, ?>> PROUD_SOUL_TREE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, SenDims.prefix("proud_soul_tree"));

    public static final RegistryObject<Block> PROUD_SOUL_LOG = BLOCKS.register("proud_soul_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_LOG).mapColor(MapColor.COLOR_CYAN)));
    public static final RegistryObject<Block> PROUD_SOUL_LEAVES = BLOCKS.register("proud_soul_leaves",
            () -> new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_LEAVES).mapColor(MapColor.COLOR_CYAN)));
    public static final RegistryObject<Block> PROUD_SOUL_SAMPLING = BLOCKS.register("proud_soul_sampling",
            () -> new SaplingBlock(new AbstractTreeGrower() {
                @Override
                protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
                    return PROUD_SOUL_TREE;
                }
            }, BlockBehaviour.Properties.copy(Blocks.CHERRY_SAPLING)));
    public static final RegistryObject<Block> PROUD_SOUL_ORE = register("proud_soul_ore", Blocks.DIAMOND_ORE);
    public static final RegistryObject<Block> DEEP_PROUD_SOUL_ORE = register("deep_proud_soul_ore", Blocks.DEEPSLATE_DIAMOND_ORE);

    private static RegistryObject<Block> register(String name, Block baseBlock) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(baseBlock)));
    }

    private static RegistryObject<Block> register(String name, Block baseBlock, MapColor mapColor) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(baseBlock).mapColor(mapColor)));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}

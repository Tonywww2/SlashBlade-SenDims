package com.tonywww.slashblade_sendims.worldgen.relics;

import com.mojang.serialization.Codec;
import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Only installed on our own sites. Vanilla rotates the resulting state after all processors. */
public final class StationRotation extends StructureProcessor {
    public static final StationRotation INSTANCE = new StationRotation();
    public static final Codec<StationRotation> CODEC = Codec.unit(INSTANCE);

    private StationRotation() {}

    @Override
    protected StructureProcessorType<?> getType() {
        return SaturnRingWorldGenRegistry.STATION_ROTATION.get();
    }

    @Override
    public StructureBlockInfo process(LevelReader level, BlockPos origin, BlockPos pivot,
                                      StructureBlockInfo original, StructureBlockInfo info,
                                      StructurePlaceSettings settings, StructureTemplate template) {
        Rotation turn = settings.getRotation();
        BlockState state = info.state();
        if (turn == Rotation.NONE || info.nbt() != null || !state.hasBlockEntity()) return info;
        // Do not double-rotate a block if a mod subsequently implements native rotation.
        if (state.rotate(turn) != state) return info;
        BlockState result = switch (BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()) {
            case "sakura:fermenter", "sakura:chopping_board", "ae2:charger", "ae2:inscriber", "enderio:sag_mill" ->
                face(state, turn);
            case "integrateddynamics:squeezer" -> {
                var axis = BlockStateProperties.HORIZONTAL_AXIS;
                yield turn != Rotation.CLOCKWISE_180 && state.hasProperty(axis) ? state.cycle(axis) : state;
            }
            default -> state;
        };
        return result == state ? info : new StructureBlockInfo(info.pos(), result, info.nbt());
    }

    private static BlockState face(BlockState state, Rotation turn) {
        var horizontal = BlockStateProperties.HORIZONTAL_FACING;
        var facing = BlockStateProperties.FACING;
        if (state.hasProperty(horizontal)) return state.setValue(horizontal, turn.rotate(state.getValue(horizontal)));
        if (state.hasProperty(facing)) return state.setValue(facing, turn.rotate(state.getValue(facing)));
        return state;
    }
}

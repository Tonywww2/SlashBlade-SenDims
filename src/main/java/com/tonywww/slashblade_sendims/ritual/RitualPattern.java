package com.tonywww.slashblade_sendims.ritual;

import com.google.gson.Gson;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Compiled once per ritual definition, owned by the current script reload. */
public final class RitualPattern {
    private record Definition(String[][] patterns, Map<String, String> blocks) {}
    public record Cell(int dx, int dy, int dz, Block expected, String id) {
        BlockPos at(BlockPos origin) { return origin.offset(dx, dy, dz); }
    }
    public record Issue(BlockPos location, Cell cell, boolean obstructed) {}
    private final List<Cell> solid = new ArrayList<>();
    private final List<Cell> air = new ArrayList<>();

    public RitualPattern(String json, boolean weak) {
        Definition spec = new Gson().fromJson(json, Definition.class);
        for (int i = 0; i < spec.patterns.length; i++) {
            String[] layer = spec.patterns[i];
            for (int z = 0; z < layer.length; z++) {
                for (int x = 0; x < layer[z].length(); x++) {
                    String key = layer[z].substring(x, x + 1);
                    if (key.equals(" ")) {
                        if (!weak) air.add(new Cell(x - 1, 1 - i, z - 1, null, null));
                        continue;
                    }
                    String name = spec.blocks.get(key);
                    ResourceLocation id = name == null ? null : ResourceLocation.tryParse(name);
                    if (id == null || !ForgeRegistries.BLOCKS.containsKey(id))
                        throw new IllegalArgumentException("Invalid ritual block " + key + " = " + name);
                    solid.add(new Cell(x - 1, 1 - i, z - 1, ForgeRegistries.BLOCKS.getValue(id), name));
                }
            }
        }
        if (solid.isEmpty()) throw new IllegalArgumentException("Empty ritual");
    }

    public Cell[] cells() { return solid.toArray(Cell[]::new); }
    public Cell[] shell() {
        return solid.stream().filter(c -> c.dx != 0 || c.dy != 0 || c.dz != 0).toArray(Cell[]::new);
    }

    public boolean matches(Level level, BlockPos origin) {
        for (Cell c : solid) if (!level.getBlockState(c.at(origin)).is(c.expected)) return false;
        for (Cell c : air) if (!level.isEmptyBlock(c.at(origin))) return false;
        return true;
    }

    public Issue[] inspect(Level level, BlockPos origin) {
        List<Issue> issues = new ArrayList<>();
        for (Cell c : solid) {
            BlockPos pos = c.at(origin);
            var state = level.getBlockState(pos);
            if (!state.is(c.expected)) issues.add(new Issue(pos, c, !state.isAir()));
        }
        for (Cell c : air) {
            BlockPos pos = c.at(origin);
            if (!level.isEmptyBlock(pos)) issues.add(new Issue(pos, c, true));
        }
        return issues.toArray(Issue[]::new);
    }

    public Component summary(Issue[] issues) {
        var counts = new LinkedHashMap<Block, Integer>();
        for (Issue issue : issues) counts.merge(issue.cell.expected, 1, Integer::sum);
        var list = Component.empty();
        int index = 0;
        for (var entry : counts.entrySet()) {
            if (index++ > 0) list.append("、");
            list.append(entry.getKey() == null ? Component.translatable("info.kubejs.ritual.empty_slot")
                    : entry.getKey().getName()).append(" ×" + entry.getValue());
        }
        return Component.translatable("info.kubejs.ritual.missing", Integer.toString(issues.length), list)
                .withStyle(ChatFormatting.YELLOW);
    }

    public boolean inRange(ServerPlayer player, Level level, BlockPos pos, double maxDistanceSquared) {
        return player.isAlive() && !player.hasDisconnected() && player.level() == level
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= maxDistanceSquared;
    }

    /** All cells for immediate removal, or corners, sides, center for delayed removal. */
    public void crumble(Level level, BlockPos origin, int batch) {
        if (level.isClientSide) return;
        for (Cell c : solid) {
            if (batch != -1 && Math.abs(c.dx) + Math.abs(c.dz) != 2 - batch) continue;
            BlockPos pos = c.at(origin);
            // A player can replace a block between batches. Never delete the replacement.
            if (level.getBlockState(pos).is(c.expected)) level.destroyBlock(pos, false);
        }
    }
}

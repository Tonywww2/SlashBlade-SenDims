package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Adjacent departments on the same floor share a 31-wide structural bay. The 7 rows
 * between sockets and the two 5-row facade replacements are cut from one section.
 * Only its roof members extend into the furnished rooms. No overlapping writes between
 * pieces, no neighbour lookups during chunk generation, no change to the room draw.
 */
final class ExpanseHalls {
    static final BlockPos PIVOT = new BlockPos(15, 3, 3);
    static final BlockPos CORNER = new BlockPos(30, 23, 6);
    private static final int CENTER = 20, SIDE = 15, WALL = 16, ROOF = 3 + 14;
    private static final BlockState GLASS = Blocks.TINTED_GLASS.defaultBlockState();

    private ExpanseHalls() {}

    static ResourceLocation bay(String site, int zone) {
        return new ResourceLocation("sdbf", "mega/" + site + "/district/bay_" + zone);
    }

    static ResourceLocation wing(String site, int zone) {
        return new ResourceLocation("sdbf", "mega/" + site + "/district/wing_" + zone);
    }

    static MegaBlocks merge(MegaBlocks room, MegaBlocks wing, int local) {
        if (room.width != 41 || room.depth != 41 || room.height != 24 ||
                wing.width != 31 || wing.depth != 21 || wing.height != 24 || (local & ~15) != 0)
            throw new IllegalArgumentException("Invalid district bay");
        BlockState[] shape = new BlockState[room.cells.length];
        BlockState[] original = room.palette[0];
        for (int i = 0; i < shape.length; i++) {
            int id = room.cells[i];
            if (id != MegaBlocks.KEEP) shape[i] = original[id];
        }
        for (int turn = 0; turn < 4; turn++) {
            if ((local & (1 << ((turn + 2) & 3))) == 0) continue;
            int dx = turn == 1 ? -1 : turn == 3 ? 1 : 0;
            int dz = turn == 0 ? 1 : turn == 2 ? -1 : 0;
            BlockState[] materials = wing.palette[turn];
            for (int z = 0; z <= CENTER; z++) for (int x = -SIDE; x <= SIDE; x++) {
                int from = wing.index(SIDE + x, z);
                int to = room.index(CENTER + z*dx + x*dz, CENTER + z*dz - x*dx);
                if (z < WALL) {
                    // Crossing trusses meet over the middle. A missing rib never erases the other one.
                    for (int y = ROOF; y <= wing.last(from); y++) {
                        int id = wing.cells[from+y];
                        if (id > 0) shape[to+y] = materials[id];
                    }
                } else {
                    for (int y = 0; y < room.height; y++) {
                        int id = wing.cells[from+y];
                        shape[to+y] = id == MegaBlocks.KEEP ? null : materials[id];
                    }
                    if (z == WALL) {
                        // Close any step above the header against the taller original roof.
                        // Use the unmodified roof so the result is independent of face order.
                        int back = to - (dx + dz*room.width)*room.height;
                        int cap = room.last(back);
                        for (int y = wing.last(from)+1; y <= cap; y++) shape[to+y] = GLASS;
                    }
                }
            }
        }
        return MegaBlocks.reshape(room, shape);
    }
}

package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import java.util.List;

/**
 * Fixed plant linking a central frame to a closed exterior bay. Like the
 * original scenery this has no door, room ID, encounter or admission volume.
 * No segment owns the empty space under it or opens either of the end walls.
 */
record ExpanseServiceSpan(BlockPos start, Direction out, int length, int rise, boolean mine,
                          BoundingBox bounds) {
    // Match the pads on crystal's crosshead and the two axes of the orbital jacket.
    // The central frame rotates with the landmark, the district with the entrance.
    static ExpanseServiceSpan between(BlockPos base, MegaRoom entry, BlockPos landing, List<StructurePiece> core) {
        boolean mine = entry.site().equals("well");
        Direction out = mine ? entry.facing().getClockWise() : entry.facing().getOpposite();
        Direction axis = null;
        for (var piece : core) {
            if (piece instanceof MegaPiece p && p.room().role().equals("scenery") && !p.room().kind().equals("atrium")) {
                axis = p.room().facing();
                break;
            }
        }
        if (axis == null) return null;
        boolean beam = axis.getAxis() != out.getAxis();
        int pad = mine ? (beam ? 76 : 63) : (beam ? 115 : 79);
        var start = base.relative(out, pad + 1).above(mine ? 51 : 30);
        var end = landing.relative(out.getOpposite(), 21).above(7);
        int length = Math.abs(end.getX() - start.getX()) + Math.abs(end.getZ() - start.getZ());
        int rise = end.getY() - start.getY();
        if (length < 60 || Math.abs(rise) * 2 > length) return null;
        // Expand across, never along, the line. Neither end enters a room.
        var side = out.getClockWise();
        var box = BoundingBox.fromCorners(
                start.relative(side, 3).atY(Math.min(start.getY(), end.getY()) - (mine ? 13 : 2)),
                end.relative(side.getOpposite(), 3).atY(Math.max(start.getY(), end.getY()) + 4));
        for (var part : core) if (part instanceof MegaPiece p && !p.room().role().equals("scenery")
                && p.room().box().intersects(box)) return null;
        return new ExpanseServiceSpan(start, out, length, rise, mine, box);
    }

    // Sweep just the courses inside this chunk. Earth and late block entities
    // can interrupt a run, but laying the line must never excavate a tunnel.
    void draw(WorldGenLevel world, ChunkPos chunk) {
        if (!bounds.intersects(chunk.getMinBlockX(), chunk.getMinBlockZ(),
                               chunk.getMaxBlockX(), chunk.getMaxBlockZ())) return;
        int dx = out.getStepX(), dz = out.getStepZ();
        int a = (chunk.getMinBlockX() - start.getX()) * dx + (chunk.getMinBlockZ() - start.getZ()) * dz;
        int b = a + 15 * (dx + dz);
        var section = new Section(world, chunk, out);
        for (int t = Math.max(0, Math.min(a, b)); t <= Math.min(length, Math.max(a, b)); t++) {
            section.x = start.getX() + t*dx;
            section.z = start.getZ() + t*dz;
            section.y = start.getY() + level(t);
            if (mine) ropeway(section, t);
            else heatLoop(section, t);
            section.flush();
        }
    }

    private int level(int t) {
        double f = (double)t / length;
        return (int)Math.round(rise*f - (mine ? 20*f*(1-f) : 0));
    }

    // Ore skips run in opposite directions. A sheave, brake shoes and a
    // suspended open cradle break the line without forming a walkable deck.
    private void ropeway(Section s, int t) {
        int end = Math.min(t, length-t);
        if (end < 3) {
            for (int u = -3; u <= 3; u++) {
                int w = Math.abs(u);
                s.band(u, -1, 1, end == 1 ? Blocks.POLISHED_ANDESITE : Blocks.DEEPSLATE_TILES);
                if (w != 3) s.put(u, 2, w == 2 ? Blocks.OCHRE_FROGLIGHT : Blocks.POLISHED_DEEPSLATE);
            }
        }
        for (int sign = -1; sign <= 1; sign += 2) {
            int u = 2*sign;
            s.band(u, 0, 1, Blocks.DEEPSLATE_TILES);
            if (end < 10) {
                int h = Math.min(3, Math.min(end, 9-end));
                s.band(u, h, h+1, Blocks.DEEPSLATE_BRICKS);
                s.band(u+sign, -h, 0, end == 4 || end == 5 ? Blocks.ORANGE_TERRACOTTA : Blocks.POLISHED_ANDESITE);
                if (end == 2 || end == 7) s.band(u, -h, h, Blocks.DEEPSLATE_TILES);
                if (h == 3) s.put(u+sign, 1, Blocks.CALCITE);
            }
            int center = sign < 0 ? length/3 : length*3/4;
            int offset = Math.abs(t-center);
            if (offset > 3) continue;
            int h = level(center)-level(t);
            if (offset == 2) s.band(u, h-4, 0, Blocks.DARK_OAK_LOG);
            if (offset <= 2) s.put(u, -1, Blocks.POLISHED_ANDESITE);
            for (int i = -1; i <= 1; i++) {
                s.put(u+i, h-7, Blocks.DEEPSLATE_TILES);
                if (i != 0 || offset == 3) {
                    s.band(u+i, h-6, h-5, offset == 2 ? Blocks.POLISHED_ANDESITE : Blocks.ORANGE_TERRACOTTA);
                    s.put(u+i, h-4, Blocks.POLISHED_DEEPSLATE);
                } else if (sign < 0) s.band(u+i, h-6, h-5, offset < 2 ? Blocks.CALCITE : Blocks.TUFF);
            }
        }
    }

    // Insulated supply and return with a pair of isolation valves and
    // intermittent open web frames. The inner maintenance ring stays clear.
    private void heatLoop(Section s, int t) {
        int end = Math.min(t, length-t);
        int step = (t + 8) % 16;
        int seal = Math.abs(t - length/3);
        boolean clamp = end < 4 || step == 0 || step == 15 || seal == 4;
        for (int sign = -1; sign <= 1; sign += 2) {
            int u = 2*sign;
            Block stripe = sign == 1 ? Blocks.CYAN_CONCRETE : Blocks.ORANGE_CONCRETE;
            s.band(u, -1, 1, clamp ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
            s.put(u-sign, 0, Blocks.GRAY_CONCRETE);
            s.put(u+sign, 0, clamp ? Blocks.WHITE_CONCRETE : stripe);
            if (clamp || seal <= 3) {
                for (int v = -1; v <= 1; v++) {
                    s.put(u+v, 1, seal <= 3 ? stripe : Blocks.SMOOTH_STONE);
                    s.put(u+v, -1, Blocks.POLISHED_DEEPSLATE);
                }
                s.put(u, 2, clamp ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
                s.put(u, -2, Blocks.GRAY_CONCRETE);
            }
            if (seal <= 2) {
                s.put(u, 3, Blocks.GRAY_CONCRETE);
                for (int v = -1; v <= 1; v++)
                    if (Math.abs(v) == 1 || seal == 2 || seal == 0) s.put(u+v, 4, stripe);
            }
            if (clamp && end > 3 && seal > 4) s.put(u+sign, 1, Blocks.SEA_LANTERN);
        }
        if (clamp || seal <= 3) s.band(0, -1, 1, Blocks.POLISHED_ANDESITE);
        else s.put(0, 0, Blocks.GRAY_CONCRETE);
    }

    private static final class Section {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final WorldGenLevel world;
        final ChunkPos chunk;
        // Resolve the overlapping trims in memory, then write each block once.
        final Block[] profile = new Block[7*16];
        final int dx, dz;
        int x, y, z;

        Section(WorldGenLevel world, ChunkPos chunk, Direction out) {
            this.world = world;
            this.chunk = chunk;
            dx = out.getStepZ();
            dz = -out.getStepX();
        }

        void band(int u, int lo, int hi, Block block) {
            for (int h = lo; h <= hi; h++) put(u, h, block);
        }

        void put(int u, int h, Block block) {
            profile[(u+3)*16 + h+10] = block;
        }

        void flush() {
            for (int i = 0; i < profile.length; i++) {
                Block block = profile[i];
                if (block == null) continue;
                profile[i] = null;
                int u = i/16 - 3;
                pos.set(x + dx*u, y + (i & 15) - 10, z + dz*u);
                if ((pos.getX() >> 4) != chunk.x || (pos.getZ() >> 4) != chunk.z
                        || world.isOutsideBuildHeight(pos) || !world.getBlockState(pos).isAir()) continue;
                world.setBlock(pos, block.defaultBlockState(), 18);
            }
        }
    }
}

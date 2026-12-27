package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Rearrange the actual Jigsaw draws within a single workplace. Do not redraw
 * a template, move a doorway, change a room's function or touch the RNG stream.
 * Only run while materialising a site, never during chunk decoration. */
final class ExpanseNeighbors {
    // The busiest pool on the six plans has eleven positions. Keep both the
    // search depth and total attempts bounded, including for custom data.
    private static final int LIMIT = 12;
    private final int[] slots = new int[LIMIT];
    private final int[] adjacent = new int[LIMIT];
    private final ResourceLocation[] order = new ResourceLocation[LIMIT];
    private int count, budget;

    static void separate(List<ExpansePlan.Cell> cells, ResourceLocation[] picks, int pools) {
        // One-based list heads preserve plan traversal order without boxed keys.
        int[] first = new int[pools], next = new int[picks.length];
        for (int i = picks.length - 1; i >= 0; i--) {
            int pool = cells.get(i).pool();
            next[i] = first[pool];
            first[pool] = i + 1;
        }
        var batch = new ExpanseNeighbors();
        for (int head : first) {
            int n = 0;
            for (int p = head; p != 0 && n <= LIMIT; p = next[p - 1]) {
                if (n < LIMIT) batch.slots[n] = p - 1;
                n++;
            }
            // Two matching rooms on their own cannot profit from swapping.
            if (n > 2 && n <= LIMIT) batch.arrange(cells, picks, n);
        }
    }

    private void arrange(List<ExpansePlan.Cell> cells, ResourceLocation[] picks, int size) {
        var first = cells.get(slots[0]);
        boolean clash = false, varied = false;
        for (int i = 0; i < size; i++) {
            int at = slots[i];
            var cell = cells.get(at);
            if (cell.zone() != first.zone() || cell.mode() != first.mode()) return;
            order[i] = picks[at];
            varied |= !order[i].equals(order[0]);
            adjacent[i] = 0;
            for (int j = 0; j < i; j++) {
                var other = cells.get(slots[j]);
                if (Math.abs(cell.x()-other.x()) + Math.abs(cell.z()-other.z()) != 1) continue;
                adjacent[i] |= 1 << j;
                clash |= order[i].equals(order[j]);
            }
        }
        if (!clash || !varied) return;
        count = size;
        budget = 512;
        // Try a single exchange before shifting a longer row. A failed search
        // leaves the original bag intact, even when a site has a fixed run.
        if (assign(0, 2, picks) || assign(0, size, picks))
            for (int i = 0; i < count; i++) picks[slots[i]] = order[i];
    }

    private boolean assign(int pos, int changes, ResourceLocation[] original) {
        if (pos == count) return true;
        if (--budget < 0) return false;
        candidates:
        for (int i = pos; i < count; i++) {
            var choice = order[i];
            int left = choice.equals(original[slots[pos]]) ? changes : changes - 1;
            if (left < 0) continue;
            for (int j = pos; j < i; j++) if (order[j].equals(choice)) continue candidates;
            for (int mask = adjacent[pos]; mask != 0; mask &= mask - 1)
                if (order[Integer.numberOfTrailingZeros(mask)].equals(choice)) continue candidates;
            order[i] = order[pos];
            order[pos] = choice;
            if (assign(pos + 1, left, original)) return true;
            order[pos] = order[i];
            order[i] = choice;
        }
        return false;
    }
}

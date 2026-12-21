package com.tonywww.slashblade_sendims.kubejs;

import java.util.Arrays;
import java.util.Collection;

/** Geometry shared by all gem rules reading one immutable placement snapshot. */
public final class AstralBoard {
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};
    private final int width, height;
    private final boolean[] free, producer;
    private final String[] effective;

    public AstralBoard(int width, int height) {
        this.width = width;
        this.height = height;
        int size = Math.multiplyExact(width, height);
        free = new boolean[size];
        producer = new boolean[size];
        effective = new String[size];
    }

    // Collections returned by another mod may have non-public runtime classes.
    public static Object[] elements(Collection<?> values) { return values.toArray(); }

    public void cell(int i, boolean open, boolean occupied, boolean active, String item, boolean root) {
        free[i] = open && !occupied;
        producer[i] = open && active && root;
        effective[i] = active ? item : null;
    }

    private int index(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? -1 : x + width * y;
    }

    public int[] neighbors(int x, int y) {
        return new int[]{index(x, y-1), index(x+1, y), index(x, y+1), index(x-1, y)};
    }

    public int[] diagonal(int x, int y) {
        return new int[]{index(x-1, y-1), index(x+1, y-1), index(x+1, y+1), index(x-1, y+1)};
    }

    public int mirror(int x, int y) { return index(width - x - 1, height - y - 1); }

    public int[] gapTwo(int x, int y) {
        int[] result = new int[4];
        int n = 0;
        for (int d = 0; d < 4; d++) {
            int i = index(x + DX[d], y + DY[d]);
            if (i >= 0 && free[i]) result[n++] = index(x + 2 * DX[d], y + 2 * DY[d]);
        }
        return Arrays.copyOf(result, n);
    }

    public int[][] rays(int x, int y) {
        int[][] result = new int[4][];
        int[] ray = new int[Math.max(width, height)];
        for (int d = 0; d < 4; d++) {
            int n = 0;
            while (true) {
                int i = index(x + (n + 1) * DX[d], y + (n + 1) * DY[d]);
                if (i < 0 || !producer[i]) break;
                ray[n++] = i;
            }
            result[d] = Arrays.copyOf(ray, n);
        }
        return result;
    }

    public int[] cluster(int start, String item) {
        if (start < 0 || start >= effective.length || !item.equals(effective[start])) return new int[0];
        boolean[] seen = new boolean[effective.length];
        int[] queue = new int[effective.length];
        int count = 1;
        queue[0] = start;
        seen[start] = true;
        for (int i = 0; i < count; i++) {
            int x = queue[i] % width, y = queue[i] / width;
            for (int d = 0; d < 4; d++) {
                int cell = index(x + DX[d], y + DY[d]);
                if (cell >= 0 && !seen[cell] && item.equals(effective[cell])) {
                    seen[cell] = true;
                    queue[count++] = cell;
                }
            }
        }
        return Arrays.copyOf(queue, count);
    }
}

package com.tonywww.slashblade_sendims.performance;

/** The region selector is strictly 2D. Biome and climate results still depend on Y. */
public interface RegionalIndex {
    int sendims$column(int x, int z);

    final class Columns {
        public final long[] keys = new long[16];
        public final int[] values = new int[16];
        public int valid;
    }
}

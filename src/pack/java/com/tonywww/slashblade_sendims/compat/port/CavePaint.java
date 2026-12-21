package com.tonywww.slashblade_sendims.compat.port;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.confluence.lib.util.*;

/** Deduplicate writes within one constant-value stroke. The storage belongs to one generation call. */
public final class CavePaint {
    private final long[] bits = new long[32768];
    private int phase = -1;

    public long[] begin(int stroke) {
        if (phase != stroke) {
            if (phase != -1) java.util.Arrays.fill(bits, 0L);
            phase = stroke;
        }
        return bits;
    }

    // One bit per voxel. A run can straddle bit 63, but never the end of its 128-bit column.
    // Return only previously untouched bits, relative to the start of the run.
    private static long sdbf$take(long[] bits, int start, int width) {
        int slot = start >>> 6;
        int shift = start & 63;
        long mask = (1L << width) - 1;
        long old = bits[slot];
        bits[slot] = old | (mask << shift);
        long existing = old >>> shift;
        if (shift + width > 64) {
            long high = bits[slot + 1];
            existing |= high << (64 - shift);
            bits[slot + 1] = high | (mask >>> (64 - shift));
        }
        return mask & ~existing;
    }

    private static void sdbf$pair(Object2IntMap<BlockPos> map, int x, int y, int z, int dz,
                                   int value, long mask, long positive, long negative) {
        if ((mask & positive) != 0) map.put(new BlockPos(x, y, z + dz), value);
        if ((mask & negative) != 0) map.put(new BlockPos(x, y, z - dz), value);
    }

    // Keep the library's float arithmetic (including evaluation order) and ball8 sign order.
    private static boolean sdbf$paint(float rx, float ry, float rz, BlockPos center, int above, int below,
                                     int cut, boolean sphere, Object2IntMap<BlockPos> map, BlockPos origin, long[] bits) {
        if (bits == null || !(rx > 0 && rx <= 24 && ry > 0 && ry <= 24 && rz > 0 && rz <= 24)) return false;
        int x = center.m_123341_(), y = center.m_123342_(), z = center.m_123343_();
        int bx = x - origin.m_123341_() + 64;
        int by = y - origin.m_123342_() + 64;
        int bz = z - origin.m_123343_() + 64;
        int mx = (int)Math.ceil(rx) - 1, my = (int)Math.ceil(ry) - 1, mz = (int)Math.ceil(rz) - 1;
        if (bx < mx || bx >= 128 - mx || by < my || by >= 128 - my || bz < mz || bz >= 128 - mz) return false;
        float xx = 1f / (rx * rx), yy = 1f / (ry * ry), zz = 1f / (rz * rz);
        float radius2 = rx * rx;
        for (int i = 0; i <= mx; i++) {
            int reach = mz;
            for (int j = 0; j <= my; j++) {
                int ij = i * i + j * j;
                float xy = (i * i) * xx + (j * j) * yy;
                while (reach >= 0 && (sphere ? ij + reach * reach > radius2 : xy + (reach * reach) * zz > 1f)) reach--;
                if (reach < 0) break;
                int start = ((bx + i) << 14) + ((by + j) << 7) + bz - reach;
                int width = 2 * reach + 1;
                long pp = sdbf$take(bits, start, width);
                long pn = j == 0 ? 0 : sdbf$take(bits, start - (j << 8), width);
                long np = i == 0 ? 0 : sdbf$take(bits, start - (i << 15), width);
                long nn = i == 0 || j == 0 ? 0 : sdbf$take(bits, start - (i << 15) - (j << 8), width);
                long todo = pp | pn | np | nn;
                if (todo == 0) continue;
                int up = y + j > cut ? above : below, down = y - j > cut ? above : below;
                for (int k = 0; todo != 0; k++) {
                    long pos = 1L << (reach + k), neg = k == 0 ? 0 : 1L << (reach - k);
                    long both = pos | neg;
                    if ((pp & both) != 0) sdbf$pair(map,x+i,y+j,z,k,up,pp,pos,neg);
                    if ((pn & both) != 0) sdbf$pair(map,x+i,y-j,z,k,down,pn,pos,neg);
                    if ((np & both) != 0) sdbf$pair(map,x-i,y+j,z,k,up,np,pos,neg);
                    if ((nn & both) != 0) sdbf$pair(map,x-i,y-j,z,k,down,nn,pos,neg);
                    todo &= ~both;
                }
            }
        }
        return true;
    }

    public static void sdbf$ellipsoid(float a, float b, float c, BlockPos p, int v, boolean replace,
                                       Object2IntMap<BlockPos> map, BlockPos origin, long[] bits) {
        if (!replace || !sdbf$paint(a,b,c,p,v,v,0,false,map,origin,bits))
            LibStructureUtils.ellipsoid(a,b,c,p,v,replace,map);
    }

    public static void sdbf$lake(List<Vector3f> points, float a, float b, int v, boolean replace,
                                 Object2IntMap<BlockPos> map, BlockPos origin, long[] bits) {
        if (a != b || !replace || bits == null) {
            LibStructureUtils.lineSet(points,a,b,v,replace,map);
            return;
        }
        sdbf$lakeSplit(points,a,b,v,v,true,map,0,origin,bits);
    }

    public static void sdbf$lakeSplit(List<Vector3f> points, float a, float b, int high, int low,
                                      boolean replace, Object2IntMap<BlockPos> map, int cut, BlockPos origin, long[] bits) {
        if (a != b || !replace || bits == null) {
            LibStructureUtils.lineSet(points,a,b,high,low,replace,map,cut);
            return;
        }
        for (Vector3f point : points) {
            BlockPos p = LibMathUtils.fromVector3f(point);
            if (!sdbf$paint(a,a,a,p,high,low,cut,true,map,origin,bits))
                LibStructureUtils.ball(a,p,high,low,true,map,cut);
        }
    }

    // Original ballPos makes every random decision before either constant-value stroke.
    public static void sdbf$room(int radius, int thickness, BlockPos center, Object2IntMap<BlockPos> map,
                                  float chance, WorldgenRandom random, int shell, int inside) {
        List<Vector3f> points = LibGeometryUtils.ballPos(radius,center,chance,random);
        long[] bits = new long[32768];
        sdbf$lake(points,radius,radius,shell,true,map,center,bits);
        java.util.Arrays.fill(bits,0L);
        sdbf$lake(points,radius-thickness,radius-thickness,inside,true,map,center,bits);
    }
}

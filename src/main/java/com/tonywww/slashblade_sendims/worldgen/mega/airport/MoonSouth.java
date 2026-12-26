package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/**
 * Wangshu south service district. Datum 0 is the finished paving, north is -Z.
 * The two gaps between precincts are runway approaches. Only the flush road at
 * Z 2570 crosses them. The paired carriageways continue at both ends of the site.
 */
final class MoonSouth {
    private MoonSouth() {}

    static void build(PortTile t) {
        if (!t.near(-2230, 2050, 2940, 3420)) return;
        if (t.near(-2180, 2200, -1770, 3040)) academy(t);
        if (t.near(-860, 2050, 860, 3420)) {
            if (t.near(-832, 2198, -148, 2460)) buses(t);
            if (t.near(148, 2198, 832, 2460)) logistics(t);
            if (t.near(-832, 2670, -148, 3170)) railWorks(t);
            if (t.near(148, 2670, 832, 3170)) customs(t);
            grid(t);
        }
        if (t.near(1800, 2110, 2860, 3190)) {
            if (t.near(1800, 2110, 2860, 2520)) flightLine(t);
            if (t.near(1800, 2670, 2230, 3150)) utilities(t);
            if (t.near(2280, 2680, 2830, 3160)) solar(t);
            eastRoads(t);
        }
        across(t, -2230, 2940, 2570, 7);
        if (t.near(-102, 2050, 102, 3420)) avenue(t);
        if (t.near(-2200, 2548, 2880, 2592)) {
            junction(t, -2000, 2570, 7, 5, ALL);
            for (int s = -1; s <= 1; s += 2) {
                junction(t, s * 850, 2570, 7, 5, ALL);
                junction(t, s * 128, 2570, 7, 5, ALL);
            }
            junction(t, 490, 2570, 7, 7, E | S | W);
            junction(t, 1980, 2570, 7, 5, ALL);
            junction(t, 2260, 2570, 7, 5, E | S | W);
            junction(t, 2620, 2570, 7, 5, W | E | N);
            junction(t, 2850, 2570, 7, 5, E | S | W);
        }
    }

    // Return the first member of a repeating row touching the visible interval.
    private static int first(int base, int step, int low) {
        return low <= base ? base : low + Math.floorMod(base - low, step);
    }

    private static int wear(PortTile t, int x, int z) {
        long h = t.seed ^ (x * 341873128712L + z * 132897987541L);
        h = (h ^ (h >>> 29)) * 0x94d049bb133111ebL;
        return (int)(h ^ (h >>> 31)) & 255;
    }

    // Chamfered concrete panels. Subtle changes in batches follow the casting joints.
    private static void yard(PortTile t, int a, int n, int b, int s, int cut) {
        if (!t.near(a, n, b, s)) return;
        for (int x = Math.max(a, t.x0); x <= Math.min(b, t.x1); x++) {
            int dx = Math.min(x - a, b - x), inset = Math.max(0, cut - dx);
            int lo = Math.max(t.z0, n + inset), hi = Math.min(t.z1, s - inset);
            if (lo > hi) continue;
            t.pad(x, lo, x, hi, TILE);
            for (int z = lo; z <= hi; z++) {
                int dz = Math.min(z - n, s - z);
                if (dx == 0 || dz == 0 || dx + dz == cut) t.set(x, 0, z, BRICK);
                else if ((x & 15) == 0 || (z & 15) == 0) t.set(x, 0, z, STONE);
                else {
                    int v = wear(t, x >> 4, z >> 4);
                    if (v < 30) t.set(x, 0, z, v < 6 ? STONE : ROCK);
                }
            }
        }
    }

    private static void across(PortTile t, int a, int b, int z, int r) {
        if (!t.near(a, z - r, b, z + r)) return;
        t.pad(a, z-r, b, z+r, GRAY);
        t.pad(a, z-r, b, z-r, WHITE);
        t.pad(a, z+r, b, z+r, WHITE);
        for (int x = Math.max(a, t.x0); x <= Math.min(b, t.x1); x++)
            if (Math.floorMod(x, 16) < 6) t.set(x, 0, z, WHITE);
    }

    private static void along(PortTile t, int x, int n, int s, int r, boolean divided) {
        if (!t.near(x-r, n, x+r, s)) return;
        t.pad(x-r, n, x+r, s, GRAY);
        t.pad(x-r, n, x-r, s, WHITE);
        t.pad(x+r, n, x+r, s, WHITE);
        int d = divided ? 2 : 0;
        for (int z = Math.max(n, t.z0); z <= Math.min(s, t.z1); z++) {
            if (Math.floorMod(z, 16) >= 6) continue;
            t.set(x-d, 0, z, WHITE);
            if (divided) t.set(x+d, 0, z, WHITE);
        }
    }

    private static final int N = 1, E = 2, S = 4, W = 8, ALL = 15;

    // Stop bars and nine-metre turning fillets. Inclusive edges of a T remain painted.
    private static void junction(PortTile t, int x, int z, int rz, int rx, int arms) {
        if (!t.near(x-rx-10, z-rz-10, x+rx+10, z+rz+10)) return;
        t.pad(x-rx, z-rz, x+rx, z+rz, GRAY);
        for (int i = -1; i <= 1; i += 2) {
            int a = x+i*rx, b = z+i*rz;
            if ((arms & (i < 0 ? W : E)) == 0) t.pad(a, z-rz, a, z+rz, WHITE);
            if ((arms & (i < 0 ? N : S)) == 0) t.pad(x-rx, b, x+rx, b, WHITE);
            else t.pad(x-i, b+i*9, x-i*(rx-1), b+i*9, WHITE);
            if ((arms & (i < 0 ? W : E)) == 0) continue;
            for (int j = -1; j <= 1; j += 2) {
                if ((arms & (j < 0 ? N : S)) == 0) continue;
                int c = z+j*rz;
                if (!t.near(a, c, a+9*i, c+9*j)) continue;
                for (int u = 0; u <= 9; u++) {
                    int v = 9 - (int)Math.sqrt(81 - (9-u)*(9-u));
                    t.pad(a+i*u, c, a+i*u, c+j*v, GRAY);
                    t.set(a+i*u, 0, c+j*v, WHITE);
                }
            }
        }
    }

    private static void grid(PortTile t) {
        if (!t.near(-860, 2160, 860, 3210)) return;
        across(t, -850, 850, 2180, 5);
        across(t, -850, 850, 3190, 5);
        across(t, -850, -128, 2480, 5);
        across(t, 128, 850, 2480, 5);
        across(t, -850, -128, 2650, 5);
        across(t, 128, 850, 2650, 5);
        across(t,-800,-180,2420,5);
        along(t, -470, 2180, 2480, 5, false);
        junction(t,-470,2420,5,5,ALL);
        along(t,490,2180,2480,5,false);
        junction(t,490,2180,5,5,W | E | S);
        junction(t,490,2480,5,5,W | E | N);
        junction(t,490,2420,5,5,ALL);
        along(t,-482,2650,2680,5,false);
        junction(t,-482,2650,5,5,W | S | E);
        junction(t, -470, 2180, 5, 5, W | S | E);
        junction(t, -470, 2480, 5, 5, W | N | E);
        for (int i = -1; i <= 1; i += 2) {
            int side = i < 0 ? E : W;
            along(t, i*850, 2180, 3190, 5, false);
            along(t, i*128, 2180, 3190, 5, false);
            junction(t, i*850, 2180, 5, 5, S | side);
            junction(t, i*850, 3190, 5, 5, N | side);
            junction(t, i*128, 2180, 5, 5, W | E | S);
            junction(t, i*128, 3190, 5, 5, W | E | N);
            for (int k = 2480; k <= 2650; k += 170) {
                junction(t, i*850, k, 5, 5, N | S | side);
                junction(t, i*128, k, 5, 5, N | S | (i < 0 ? W : E));
            }
            // Short truck throats on the longitudinal roads, clear of the buildings.
            for (int k = 2420; k <= 2750; k += 330) {
                across(t, i < 0 ? -850 : 800, i < 0 ? -800 : 850, k, 5);
                junction(t, i*850, k, 5, 5, N | S | side);
                across(t, i < 0 ? -180 : 128, i < 0 ? -128 : 180, k, 5);
                junction(t, i*128, k, 5, 5, N | S | (i < 0 ? W : E));
            }
        }
        along(t, 490, 2570, 2740, 7, false);
        along(t, 490, 3150, 3190, 7, false);
        junction(t, 490, 2650, 5, 7, ALL);
        junction(t, 490, 3190, 5, 7, W | E | N);
    }

    private static void avenue(PortTile t) {
        for (int i = -1; i <= 1; i += 2) {
            int x = i*30;
            along(t, x, 2050, 2500, 7, true);
            along(t, x, 2640, 3420, 7, true);
            junction(t, x, 2180, 5, 7, ALL);
            junction(t, x, 3190, 5, 7, ALL);
            for (int z = first(2080, 40, t.z0); z <= Math.min(3400, t.z1); z += 40) {
                if (Math.abs(z-2570) < 108 || Math.abs(z-3190) < 22 || Math.abs(z-2180) < 22) continue;
                mast(t, x+i*10, z, -i);
            }
        }
        // A walk through the median continues over the splitter islands to the lunar dial.
        for (int z = Math.max(t.z0, 2050); z <= Math.min(t.z1, 3420); z++) {
            if (Math.abs(z-2180) <= 5 || Math.abs(z-3190) <= 5) {
                t.pad(-5, z, 5, z, (z & 1) == 0 ? WHITE : GRAY);
            } else {
                t.pad(-5, z, 5, z, SMOOTH);
                t.set(-4, 0, z, (z & 31) == 0 ? BLUE_LAMP : CYAN);
                t.set(4, 0, z, CYAN);
            }
        }
        if (!t.near(-100, 2470, 100, 2670)) return;
        for (int x = Math.max(t.x0, -100); x <= Math.min(t.x1, 100); x++)
            for (int z = Math.max(t.z0, 2470); z <= Math.min(t.z1, 2670); z++) {
                int u = Math.abs(x), v = Math.abs(z-2570);
                int d = u*u + v*v;
                if (d > 10000) continue;
                int r = (int)Math.sqrt(d);
                if (r > 92) {
                    if (v >= 7 && v <= 7+(100-r) || Math.abs(u-30) >= 7 && Math.abs(u-30) <= 7+(100-r))
                        t.set(x, 0, z, v == 107-r || Math.abs(u-30) == 107-r ? WHITE : GRAY);
                    continue;
                }
                if (r >= 73) {
                    boolean exit = v <= 15 || Math.abs(u-30) <= 15;
                    boolean dash = (r == 80 || r == 86) && ((u+v*2) % 15 < 6);
                    t.set(x, 0, z, r == 73 || r == 92 && !exit || dash ? WHITE : GRAY);
                } else {
                    boolean spoke = u <= 4 || v <= 4 || Math.abs(u-v) < 3;
                    PortBlock m = r == 70 || r == 56 || r == 24 ? CYAN : spoke || r > 63 ? SMOOTH
                            : r % 8 == 0 ? STEEL : r < 24 ? TILE : ROCK;
                    t.set(x, 0, z, m);
                    if (r == 60 && (u == 6 || v == 6)) t.set(x, 0, z, BLUE_LAMP);
                }
            }
        // Two broken standing arcs clasp a vacant hub. The wider arc has bronze inner ribs.
        for (int i = -1; i <= 1; i += 2) {
            int a = 2570+i*7;
            if (!t.near(-30, a-2, 30, a+2)) continue;
            for (int x = Math.max(-28,t.x0); x <= Math.min(28,t.x1); x++) {
                int u = i*x;
                if (u > 16) continue;
                int h = (int)Math.sqrt(784-x*x), w = (int)Math.sqrt(Math.max(0, 576-x*x));
                t.box(x, 21+w, a-1, x, 21+h, a+1, WHITE);
                t.box(x, 21+w, a, x, 21+w, a, u%6 == 0 ? AMBER : RUST);
                if (u <= -13) {
                    t.box(x, Math.max(1,21-h), a-1, x, 21-w, a+1, METAL);
                    if (u >= -21) t.box(x, 1, a-2, x, Math.max(1,21-h), a+2, STEEL);
                }
            }
        }
    }

    private static void mast(PortTile t, int x, int z, int dir) {
        if (!t.near(x, z, x+dir*5, z)) return;
        t.pad(x, z, x+dir*2, z, TILE);
        t.box(x, 1, z, x, 2, z, STEEL);
        t.box(x, 3, z, x, 10, z, PIPE);
        t.box(x, 11, z, x+dir*5, 11, z, XPIPE);
        t.set(x+dir*4, 10, z, wear(t,x,z) < 65 ? FROST : AMBER);
    }

    private static final int BUS = 0, FREIGHT = 1, TRACK = 2, FIRE = 3, FLIGHT = 4, PLANT = 5;

    // A 24 m structural grid. Short shells share valleys, the flight sheds span
    // six grid bays without columns. The roof profile is evaluated only over this tile.
    private static void shed(PortTile t, int cx, int n, int s, int bays, int kind) {
        int a = cx-12*bays, b = cx+12*bays;
        if (!t.near(a-3, n-3, b+3, s+5)) return;
        boolean air = kind == FLIGHT;
        int span = air ? 144 : 24;
        int eaves = air ? 27 : kind == FIRE ? 12 : kind == FREIGHT || kind == PLANT ? 17 : 14;
        PortBlock trim = kind == FIRE ? RED : kind == FREIGHT ? ICE : CYAN;
        t.pad(a, n, b, s, SMOOTH);
        for (int x = Math.max(t.x0,a-2); x <= Math.min(t.x1,b+2); x++) {
            int d = Math.abs(Math.floorMod(x-a,span)-span/2);
            int h = eaves + (air ? 14 : 4)*(span*span-4*d*d)/(span*span);
            boolean edge = x < a || x > b;
            boolean skylight = air ? Math.abs(d-27) <= 3 || d <= 3 : d <= 1;
            PortBlock skin = skylight ? AZURE : d == span/2 ? STEEL : d%6 == 3 ? METAL : WHITE;
            t.box(x,h,n-2,x,h,s+2,edge ? LIGHT : skin);
            if (edge) continue;
            for (int z = first(n,12,t.z0-1); z <= Math.min(t.z1+1,s); z += 12) {
                t.box(x,h-1,z,x,h+1,z,METAL);
                t.set(x,eaves-1,z,STEEL);
                if ((x-a)%6 == 0) t.box(x,eaves,z,x,h-1,z,GRATE);
                else if (air) {
                    int step = (x-a)%12, k = Math.min(step,12-step);
                    int low = (h-eaves)*k/6;
                    t.box(x,eaves-1+low,z,x,Math.min(h-1,eaves+1+low),z,LIGHT);
                }
                if (d == 4 && (z-n)%24 == 0) t.set(x,eaves-2,z,LAMP);
            }
            if (skylight) {
                // A few missing panes between intact transoms.
                for (int z = first(n+4,12,t.z0-3); z <= Math.min(t.z1,s-4); z += 12)
                    if (wear(t,x-d*(Math.floorMod(x-a,span) < span/2 ? -1 : 1),z) < 13)
                        t.box(x,h,z,x,h,z+2,AIR);
            }
            for (int z = n; z <= s; z += s-n) {
                if (z < t.z0 || z > t.z1) continue;
                t.box(x,1,z,x,eaves-5,z,LIGHT);
                t.box(x,eaves-4,z,x,eaves-2,z,(x-a)%6 == 0 ? STEEL : AZURE);
                t.box(x,eaves-1,z,x,h-1,z,WHITE);
                if (z == n) {
                    t.box(x,3,z,x,4,z,(x-a)%6 == 0 ? STEEL : TINT);
                    t.box(x,8,z,x,10,z,(x-a)%6 == 0 ? METAL : AZURE);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int x = side < 0 ? a : b;
            if (!t.near(x,n,x+side*2,s)) continue;
            t.box(x,1,n,x,eaves-1,s,WHITE);
            t.box(x,1,n,x,2,s,STEEL);
            t.box(x,4,n,x,6,s,TINT);
            t.box(x,eaves-5,n,x,eaves-3,s,AZURE);
            t.box(x+side,7,n,x+side,7,s,trim);
            for (int z = first(n,12,t.z0-8); z <= Math.min(t.z1,s); z += 12) {
                t.box(x,1,z,x+side,eaves,z,METAL);
                t.box(x+2*side,1,z,x+2*side,4,z,wear(t,x,z)<46 ? RUST : STEEL);
                if (z+12 < s && (z-n)%48 == 12) t.box(x,1,z+4,x,5,z+8,AIR);
            }
        }
        for (int x = first(a,span,t.x0-2); x <= Math.min(t.x1+2,b); x += span) {
            t.box(x,1,n-1,x,eaves,n,STEEL);
            t.box(x,1,s,x,eaves,s+1,STEEL);
            t.box(x,eaves-2,n,x,eaves-2,s,ZPIPE);
            for (int z = first(n+24,24,t.z0-1); z <= Math.min(t.z1+1,s-12); z += 24) {
                t.box(x,1,z,x,eaves,z,METAL);
                t.box(x,1,z-1,x,3,z+1,STEEL);
                t.set(x,4,z,trim);
            }
        }
        t.box(a,eaves-1,s+1,b,eaves-1,s+1,trim);
        t.box(a,6,n-1,b,6,n-1,trim);
        int door = air ? 57 : kind == FIRE || kind == TRACK ? 6 : 8;
        int high = air ? 23 : kind == FREIGHT ? 7 : 8;
        // Retracted airframe doors stack outside the opening on both sides.
        int extent = door + (air ? 12 : 3);
        for (int x = first(a+span/2,span,t.x0-extent); x <= Math.min(t.x1+extent,b); x += span) {
            if (t.near(x-extent,s-2,x+extent,s+5)) {
                t.box(x-door,1,s,x+door,high,s,AIR);
                t.box(x-door-2,high+1,s+1,x+door+2,high+1,s+3,STEEL);
                t.box(x-door-2,high+2,s+1,x+door+2,high+2,s+3,WHITE);
                for (int j = -1; j <= 1; j += 2) {
                    int u = x+j*(door+1);
                    t.box(u,1,s,u,high,s+1,METAL);
                    t.box(u,1,s+2,u,2,s+2,YELLOW);
                    t.set(u,high,s+2,AMBER);
                    if (air) {
                        t.box(u+j,1,s+1,u+j*11,high,s+2,STEEL);
                        for (int k = 3; k <= 11; k += 3)
                            t.box(u+j*k,1,s+3,u+j*k,high,s+3,LIGHT);
                    }
                }
                if (kind == FREIGHT) {
                    t.box(x-10,8,s+1,x+10,8,s+5,WHITE);
                    t.box(x-10,8,s+5,x+10,8,s+5,trim);
                    t.pad(x-8,s-1,x+8,s+1,GRATE);
                }
            }
            if (t.near(x-3,n-2,x+3,n)) t.box(x-2,1,n,x+2,4,n,AIR);
        }
        gallery(t,a,n,b,trim);
    }

    // Rear operations gallery. Stairs land against the open edge, never through a slab.
    private static void gallery(PortTile t, int a, int n, int b, PortBlock trim) {
        if (!t.near(a+1,n+1,b-1,n+20)) return;
        t.box(a+1,6,n+1,b-1,6,n+12,METAL);
        t.box(a+1,6,n+12,b-1,6,n+12,trim);
        t.box(a+1,7,n+12,b-1,7,n+12,TINT);
        for (int x = first(a+12,24,t.x0-9); x <= Math.min(t.x1+9,b); x += 24) {
            t.box(x-8,1,n+10,x-8,5,n+10,STEEL);
            t.box(x+8,1,n+10,x+8,5,n+10,STEEL);
            t.box(x-5,7,n+4,x+5,7,n+5,WOOD);
            t.box(x-4,8,n+5,x-2,8,n+5,NIGHT);
            t.box(x+1,8,n+5,x+3,8,n+5,AQUA);
            t.box(x-4,7,n+7,x-3,7,n+7,UP_N);
            if (wear(t,x,n)>60) t.box(x+1,7,n+7,x+2,7,n+7,UP_N);
            t.box(x-8,1,n+3,x-6,3,n+6,GRATE);
            t.box(x+5,1,n+4,x+8,1,n+7,CRATE);
            t.set(x,5,n+8,LAMP);
        }
        for (int i = -1; i <= 1; i += 2) {
            int x = i < 0 ? a+6 : b-6;
            t.box(x-2,7,n+12,x+2,7,n+12,AIR);
            stair(t,x,n+18,0,6,-1);
        }
    }

    private static void stair(PortTile t, int x, int z, int base, int rise, int dir) {
        if (!t.near(x-3,z,x+3,z+dir*(rise-1))) return;
        for (int j = 0; j < rise; j++) {
            int y = base+j+1, v = z+j*dir;
            if (v < t.z0 || v > t.z1) continue;
            t.box(x-2,y,v,x+2,y,v,dir > 0 ? UP_S : UP_N);
            if (j > 0) t.box(x-2,y-1,v,x+2,y-1,v,METAL);
            for (int k = -1; k <= 1; k += 2) {
                t.box(x+k*3,y-1,v,x+k*3,y,v,STEEL);
                t.set(x+k*3,y+1,v,BAR);
            }
        }
    }

    private static void buses(PortTile t) {
        yard(t,-832,2198,-490,2460,24);
        yard(t,-450,2198,-148,2460,24);
        shed(t,-664,2228,2396,11,BUS);
        if (t.near(-794,2249,-534,2459)) {
            for (int x = first(-784,24,t.x0-10); x <= Math.min(t.x1+10,-544); x += 24) {
                t.pad(x,2252,x,2440,YELLOW);
                for (int j = -1; j <= 1; j += 2) {
                    t.pad(x+6*j,2252,x+6*j,2410,WHITE);
                    t.pad(x+j,2274,x+j,2364,GRATE);
                    t.box(x+9*j,8,2270,x+9*j,8,2368,ZPIPE);
                    for (int z = first(2270,24,t.z0-4); z <= Math.min(2366,t.z1+4); z += 24) {
                        t.box(x+9*j,1,z,x+9*j,8,z,METAL);
                        t.box(x+9*j,1,z+2,x+8*j,2,z+4,STEEL);
                        t.set(x+8*j,3,z+3,ORANGE);
                    }
                }
                if (wear(t,x,2282) > 72) coach(t,x,2282,true);
                if (wear(t,x,2346) > 100) coach(t,x,2346,false);
            }
        }
        if (t.near(-440,2210,-165,2455)) {
            for (int z = first(2248,72,t.z0-28); z <= Math.min(t.z1+28,2392); z += 72) {
                for (int x = first(-426,9,t.x0-5); x <= Math.min(t.x1+5,-174); x += 9) {
                    int offset = Math.floorMod(x+426,45)/3;
                    int v = z+offset-6;
                    t.pad(x-4,v-11,x-4,v+11,WHITE);
                    t.pad(x-3,v-11,x+3,v-11,WHITE);
                    t.pad(x-2,v-9,x+2,v-9,DARK);
                    if (wear(t,x,z) < (z == 2320 ? 188 : 88)) coach(t,x,v,false);
                }
                if (z != 2320) continue;
                t.box(-430,7,z-19,-170,7,z+19,METAL);
                for (int x = first(-430,18,t.x0-3); x <= Math.min(-178,t.x1+3); x += 18) {
                    t.box(x,8,z-19,x,8,z+19,WHITE);
                    t.box(x,1,z-10,x,6,z-10,STEEL);
                    t.box(x,1,z+10,x,6,z+10,STEEL);
                    t.box(x,7,z-2,x+2,7,z+2,AZURE);
                }
            }
        }
    }

    // A retired apron bus with an open passenger side and an aisle between the seats.
    private static void coach(PortTile t, int x, int z, boolean lifted) {
        if (!t.near(x-3,z-8,x+3,z+8)) return;
        int y = lifted ? 3 : 1;
        PortBlock livery = wear(t,x,z) < 64 ? ICE : CYAN;
        t.box(x-2,y,z-8,x+2,y,z+8,STEEL);
        t.box(x-2,y+1,z-8,x+2,y+1,z+8,WHITE);
        t.box(x-1,y+1,z-7,x+1,y+1,z+7,AIR);
        t.box(x-2,y+2,z-8,x+2,y+2,z-8,TINT);
        t.box(x-2,y+2,z+8,x+2,y+2,z+8,TINT);
        t.box(x-2,y+3,z-8,x+2,y+3,z+8,WHITE);
        t.box(x-1,y+4,z-4,x+1,y+4,z,SLAB);
        for (int i = -1; i <= 1; i += 2) {
            int u = x+2*i;
            t.box(u,y+2,z-7,u,y+2,z+7,AZURE);
            t.box(u,y+1,z-8,u,y+1,z+8,livery);
            t.set(x+i,y+1,z+8,GOLD);
            for (int j = -1; j <= 1; j += 2) {
                int v = z+5*j;
                t.box(u,y,v-1,u,y,v+1,BLACK);
                if (lifted) {
                    t.box(x+i*3,1,v,x+i*3,5,v,YELLOW);
                    t.box(x+i,y-1,v,x+i*3,y-1,v,METAL);
                }
            }
            for (int v = z-6; v <= z+4; v += 3) {
                t.set(u,y+2,v,METAL);
                t.set(x+i,y+1,v,UP_N);
            }
        }
        t.box(x+2,y+1,z+5,x+2,y+2,z+6,AIR);
        t.set(x-1,y+1,z+7,BLACK);
    }

    private static void logistics(PortTile t) {
        yard(t,148,2198,832,2460,28);
        for (int cx = 310; cx <= 664; cx += 354) {
            if (!t.near(cx-151,2210,cx+151,2455)) continue;
            shed(t,cx,2228,2372,11,FREIGHT);
            for (int x = first(cx-120,24,t.x0-10); x <= Math.min(cx+120,t.x1+10); x += 24) {
                for (int i = -1; i <= 1; i += 2) {
                    int u = x+i*7;
                    t.pad(u,2254,u,2366,YELLOW);
                    for (int z = first(2256,36,t.z0-25); z <= Math.min(2328,t.z1); z += 36)
                        rack(t,u,z,cx == 310 ? 3 : 2);
                }
                if (cx == 664) {
                    t.box(x-1,1,2260,x+1,1,2358,GRATE);
                    for (int z = first(2264,12,t.z0-3); z <= Math.min(2350,t.z1); z += 12)
                        if (wear(t,x,z) < 110) t.box(x-1,2,z,x+1,3,z+2,CRATE);
                }
                t.pad(x-6,2376,x-6,2405,WHITE);
                t.pad(x+6,2376,x+6,2405,WHITE);
                if (wear(t,x,cx) < 136) truck(t,x,2385);
            }
            // Clear cross aisle, with separate parking opposite the loading doors.
            for (int x = first(cx-126,9,t.x0-4); x <= Math.min(t.x1+4,cx+126); x += 9) {
                t.pad(x-4,2432,x-4,2454,WHITE);
                if (wear(t,x,2440) < 80) truck(t,x,2442);
            }
        }
        across(t,180,800,2420,5);
    }

    private static void rack(PortTile t, int x, int z, int levels) {
        if (!t.near(x-2,z,x+2,z+24)) return;
        for (int k = 0; k < levels; k++) {
            int y = k*4+1;
            t.box(x-2,y,z,x+2,y,z+24,METAL);
            for (int j = 0; j < 24; j += 6) {
                int p = wear(t,x+7*k,z+j);
                if (p < 69) continue;
                t.box(x-1,y+1,z+j+1,x+1,y+(p<115 ? 1 : 2),z+j+4,p<160 ? PALE : CRATE);
                if (p > 180) t.box(x-1,y+2,z+j+2,x+1,y+2,z+j+2,STEEL);
            }
        }
        for (int v = z; v <= z+24; v += 6)
            for (int i = -1; i <= 1; i += 2)
                t.box(x+2*i,1,v,x+2*i,levels*4,v,i < 0 ? STEEL : RUST);
    }

    private static void truck(PortTile t, int x, int z) {
        if (!t.near(x-2,z-9,x+2,z+10)) return;
        t.box(x-1,1,z-9,x+1,1,z+10,STEEL);
        t.box(x-2,2,z-9,x+2,4,z+4,wear(t,x,z)<128 ? LIGHT : ICE);
        t.box(x-2,5,z-9,x+2,5,z+4,SLAB);
        t.box(x-2,2,z+6,x+2,2,z+10,WHITE);
        t.box(x-2,3,z+6,x+2,3,z+10,TINT);
        t.box(x-2,4,z+6,x+2,4,z+10,WHITE);
        for (int i = -1; i <= 1; i += 2) {
            t.box(x+i*2,1,z-7,x+i*2,1,z-4,BLACK);
            t.box(x+i*2,1,z+3,x+i*2,1,z+4,BLACK);
            t.box(x+i*2,1,z+8,x+i*2,1,z+9,BLACK);
            t.set(x+i,2,z+10,GOLD);
            t.box(x+i,2,z-9,x+i,4,z-9,STEEL);
        }
    }

    private static void railWorks(PortTile t) {
        yard(t,-832,2670,-148,2910,22);
        yard(t,-832,2900,-148,3170,34);
        shed(t,-624,2720,2912,8,TRACK);
        offices(t,-300,2800,78,3,ICE);
        if (t.near(-795,2680,-200,3150)) {
            // Disconnected maintenance siding. A transverse transfer table replaces a
            // turnout fan. Only one pair of running rails crosses the transfer pit.
            for (int x = first(-708,24,t.x0-10); x <= Math.min(-540,t.x1+10); x += 24) {
                siding(t,x,2694,2961);
                siding(t,x,3023,3140);
                if (wear(t,x,3070) < 166) consist(t,x,3052,3);
                if (wear(t,x,2790) > 75) consist(t,x,2790,4);
                if (x == -708 || x == -540) continue;
                for (int i = -1; i <= 1; i += 2) {
                    int u = x+6*i;
                    t.box(u-1,2,2760,u+1,2,2880,GRATE);
                    for (int v = first(2760,12,t.z0); v <= Math.min(2880,t.z1); v += 12)
                        t.set(u,1,v,METAL);
                    stair(t,u,2758,0,2,1);
                    stair(t,u,2882,0,2,-1);
                }
            }
            for (int x = first(-420,24,t.x0-10); x <= Math.min(-228,t.x1+10); x += 24) {
                siding(t,x,3023,3140);
                if (wear(t,x,3090) < 105) consist(t,x,3068,2);
            }
            if (t.near(-778,2962,-202,3022)) {
                t.pad(-778,2962,-202,3022,STEEL);
                for (int v = 2964; v <= 3020; v += 14) {
                    t.pad(-778,v,-202,v,GRATE);
                    t.box(-778,1,v,-202,1,v,RAIL_E);
                }
                t.box(-547,1,2962,-533,1,3022,METAL);
                for (int i = -1; i <= 1; i += 2) {
                    t.box(-540+i*6,1,2962,-540+i*6,1,3022,YELLOW);
                    t.box(-540+i*2,1,2962,-540+i*2,1,3022,RAIL_N);
                }
                t.box(-547,2,2984,-545,3,2992,CYAN);
                t.box(-547,4,2984,-545,5,2992,AZURE);
                t.box(-547,6,2984,-545,6,2992,WHITE);
            }
        }
        along(t,-482,2680,2944,5,false);
        if (t.near(-442,2850,-156,2944)) {
            shed(t,-302,2856,2928,9,BUS);
            for (int x = first(-398,24,t.x0-8); x <= Math.min(-206,t.x1+8); x += 24) {
                rack(t,x-6,2884,2);
                bogie(t,x+3,2892);
                bogie(t,x+3,2912);
            }
        }
    }

    private static void bogie(PortTile t, int x, int z) {
        if (!t.near(x-2,z-3,x+2,z+3)) return;
        t.box(x-1,1,z-3,x+1,1,z+3,STEEL);
        t.box(x-1,2,z-1,x+1,2,z+1,METAL);
        for (int i = -1; i <= 1; i += 2)
            for (int j = -1; j <= 1; j += 2)
                t.box(x+2*i,1,z+2*j,x+2*i,2,z+2*j,BLACK);
    }

    private static void siding(PortTile t, int x, int n, int s) {
        if (!t.near(x-4,n,x+4,s)) return;
        t.pad(x-3,n,x+3,s,ROCK);
        for (int z = first(n,3,t.z0); z <= Math.min(s,t.z1); z += 3)
            t.pad(x-3,z,x+3,z,STEEL);
        for (int i = -1; i <= 1; i += 2) {
            int u = x+2*i;
            t.box(u,1,n,u,1,s,RAIL_N);
            t.pad(x+4*i,n,x+4*i,s,YELLOW);
        }
        int stop = n < 2800 ? n : s;
        t.box(x-3,1,stop,x+3,2,stop,STEEL);
        t.box(x-2,2,stop,x+2,2,stop,RED);
    }

    private static void consist(PortTile t, int x, int z, int cars) {
        if (!t.near(x-4,z-13,x+4,z+26*cars-13)) return;
        for (int k = 0; k < cars; k++) {
            int v = z+26*k;
            if (!t.near(x-4,v-13,x+4,v+13)) continue;
            t.box(x-1,2,v-13,x+1,2,v+13,STEEL);
            t.box(x-2,2,v-12,x+2,2,v+12,METAL);
            t.box(x-2,5,v-11,x+2,5,v+11,WHITE);
            t.box(x-1,6,v-4,x+1,6,v+4,SLAB);
            for (int j = -1; j <= 1; j += 2) {
                int u = x+j*2;
                t.box(u,3,v-11,u,3,v+11,CYAN);
                t.box(u,4,v-11,u,4,v+11,AZURE);
                for (int d = -6; d <= 6; d += 3) {
                    t.set(u,4,v+d,WHITE);
                    t.set(x+j,3,v+d,j == 1 ? UP_E : UP_W);
                }
                t.box(u,3,v+7,u,4,v+9,AIR);
                t.box(u,2,v-10,u,2,v-7,BLACK);
                t.box(u,2,v+7,u,2,v+10,BLACK);
                if (j < 0 ? k == 0 : k == cars-1) {
                    t.box(x-2,3,v+j*11,x+2,4,v+j*11,NIGHT);
                    t.box(x-1,3,v+j*12,x+1,3,v+j*12,WHITE);
                } else {
                    t.box(x-2,3,v+j*11,x+2,4,v+j*11,STEEL);
                    t.box(x-1,3,v+j*11,x+1,4,v+j*11,AIR);
                }
            }
            t.box(x+3,1,v+7,x+3,1,v+9,UP_W);
        }
    }

    // Glazed duty rooms, canteen and dispatch. North and south doors share a
    // ten-metre lobby. Each stair is offset from the one on the floor below.
    private static void offices(PortTile t, int x, int z, int w, int floors, PortBlock trim) {
        int a = x-w, b = x+w, n = z-24, s = z+24, roof = 6*floors;
        if (!t.near(a-3,n-7,b+3,s+7)) return;
        t.pad(a,n,b,s,SMOOTH);
        for (int floor = 0; floor < floors; floor++) {
            int y = floor*6;
            t.box(a-1,y+6,n-1,b+1,y+6,s+1,WHITE);
            for (int i = -1; i <= 1; i += 2) {
                int u = x+i*w, v = z+i*24;
                t.box(a,y+1,v,b,y+1,v,LIGHT);
                t.box(a,y+2,v,b,y+4,v,y == 0 ? AZURE : TINT);
                t.box(a,y+5,v,b,y+5,v,STEEL);
                t.box(u,y+1,n,u,y+5,s,WHITE);
                t.box(u,y+2,n+1,u,y+4,s-1,AZURE);
                t.box(u+i,y+5,n,u+i,y+5,s,trim);
                for (int r = first(a,6,t.x0); r <= Math.min(t.x1,b); r += 6)
                    t.box(r,y+1,v,r,y+5,v,METAL);
                if (y == 0) {
                    t.box(x-4,1,v,x+4,5,v,AIR);
                    t.box(x-10,5,v+i,x+10,5,v+7*i,METAL);
                    t.box(x-10,5,v+7*i,x+10,5,v+7*i,trim);
                    t.box(x-8,1,v+5*i,x-8,4,v+5*i,STEEL);
                    t.box(x+8,1,v+5*i,x+8,4,v+5*i,STEEL);
                }
                // Cross corridor at Z centre, glazed meeting rooms on the south side.
                t.box(x+i*6,y+1,z+5,x+i*(w-16),y+5,z+5,FROST);
                int inner = x+i*7;
                t.box(inner,y+1,z+5,inner,y+5,s-1,METAL);
                t.box(x+i*13,y+1,z+5,x+i*17,y+4,z+5,AIR);
                for (int d = first(18,18,i > 0 ? t.x0-x-8 : x-t.x1-8);
                     d <= Math.min(w-16,(i > 0 ? t.x1-x : x-t.x0)+8); d += 18) {
                    int c = x+i*d;
                    t.box(c-4,y+1,z+13,c+4,y+1,z+15,WOOD);
                    t.box(c-3,y+1,z+11,c+3,y+1,z+11,UP_N);
                    t.box(c-3,y+1,z+17,c+3,y+1,z+17,UP_S);
                    t.set(c,y+5,z+14,LAMP);
                    if (floor == 1) {
                        t.box(c-6,y+1,z-17,c+6,y+1,z-9,OAK);
                        t.box(c-5,y+2,z-16,c+5,y+2,z-10,ICE);
                        t.box(c-4,y+2,z-13,c+4,y+2,z-13,WHITE);
                    } else {
                        t.box(c-6,y+1,z-14,c+6,y+1,z-13,METAL);
                        t.box(c-4,y+2,z-14,c-1,y+2,z-14,NIGHT);
                        t.box(c+1,y+2,z-14,c+4,y+2,z-14,AQUA);
                        t.box(c-3,y+1,z-11,c-2,y+1,z-11,UP_S);
                        t.box(c+3,y+1,z-10,c+4,y+1,z-10,UP_S);
                    }
                    t.set(c,y+5,z-13,LAMP);
                }
            }
            if (floor+1 < floors) {
                int u = (floor&1) == 0 ? a+8 : b-8;
                t.box(u-3,y+6,z-3,u+3,y+6,z+2,AIR);
                stair(t,u,z+2,y,6,-1);
                t.box(u-3,y+7,z+3,u+3,y+7,z+3,TINT);
                for (int i = -1; i <= 1; i += 2)
                    t.box(u+i*4,y+7,z-3,u+i*4,y+7,z+3,TINT);
            }
        }
        t.box(a+2,roof+1,n+2,b-2,roof+1,s-2,METAL);
        t.box(x-4,roof+1,n+3,x+4,roof+1,s-3,AZURE);
        for (int u = first(a+9,18,t.x0-4); u <= Math.min(b-8,t.x1+4); u += 18) {
            if (Math.abs(u-x) < 10) continue;
            t.box(u-4,roof+2,z-5,u+4,roof+3,z+5,LIGHT);
            t.box(u-3,roof+4,z-4,u+3,roof+4,z+4,GRATE);
            t.box(u,roof+2,z+6,u,roof+2,z+13,ZPIPE);
            t.set(u,roof+2,z+14,STEEL);
        }
    }

    private static void customs(PortTile t) {
        yard(t,148,2670,832,3170,36);
        along(t,490,2700,3170,7,false);
        across(t,174,802,2750,5);
        across(t,174,802,2960,5);
        junction(t,490,2750,5,7,ALL);
        junction(t,490,2960,5,7,ALL);
        offices(t,272,3060,78,3,CYAN);
        shed(t,706,3012,3108,7,FREIGHT);
        for (int x = first(634,24,t.x0-9); x <= Math.min(t.x1+9,778); x += 24) {
            if (!t.near(x-9,3028,x+9,3140)) continue;
            rack(t,x-6,3040,2);
            t.pad(x-2,3044,x+5,3096,STEEL);
            t.pad(x,3044,x+3,3096,GRATE);
            t.box(x-2,1,3076,x-2,7,3078,CYAN);
            t.box(x+5,1,3076,x+5,7,3078,CYAN);
            t.box(x-2,8,3076,x+5,8,3078,WHITE);
            if (wear(t,x,3088)<140) truck(t,x+1,3084);
        }
        for (int cx = 306; cx <= 674; cx += 368) {
            if (!t.near(cx-142,2684,cx+142,2940)) continue;
            for (int x = first(cx-120,20,t.x0-4); x <= Math.min(cx+120,t.x1+4); x += 20) {
                t.pad(x-4,2690,x-4,2734,WHITE);
                if (wear(t,x,2710) < 134) truck(t,x,2716);
            }
            for (int x = first(cx-114,38,t.x0-12); x <= Math.min(cx+114,t.x1+12); x += 38) {
                for (int v = first(2784,22,t.z0-8); v <= Math.min(2916,t.z1+8); v += 22) {
                    for (int i = -1; i <= 1; i += 2) {
                        int u = x+i*5;
                        int count = wear(t,u,v)%4;
                        t.pad(u-4,v-8,u-4,v+8,WHITE);
                        t.pad(u-3,v+8,u+3,v+8,WHITE);
                        for (int k = 0; k < count; k++) container(t,u,1+k*4,v);
                    }
                }
            }
            for (int i = -1; i <= 1; i += 2) {
                int axis = cx+i*72;
                for (int j = -1; j <= 1; j += 2) {
                    int u = axis+j*59;
                    t.pad(u-1,2770,u+1,2930,STEEL);
                    t.pad(u,2770,u,2930,METAL);
                }
                if (i > 0 || cx == 306) crane(t,axis,59,2850+i*44,22,15);
            }
        }
        if (!t.near(390,2970,590,3150)) return;
        // Splayed queue lanes leading to nine inspection islands.
        for (int z = Math.max(t.z0,2970); z <= Math.min(t.z1,3150); z++) {
            int d = Math.min(60,Math.min(z-2970,3150-z));
            int width = 7+d*74/60;
            t.pad(490-width,z,490+width,z,GRAY);
            t.set(490-width,0,z,WHITE);
            t.set(490+width,0,z,WHITE);
            if ((z&7)<5 && d > 14)
                for (int i = -7; i <= 7; i += 2) t.set(490+9*i*d/60,0,z,WHITE);
        }
        t.box(405,10,3039,575,10,3081,WHITE);
        t.box(405,10,3039,575,10,3039,CYAN);
        t.box(405,10,3081,575,10,3081,ICE);
        for (int x = first(409,18,t.x0-8); x <= Math.min(t.x1+8,571); x += 18) {
            t.box(x-2,1,3044,x+2,1,3076,SMOOTH);
            t.box(x-2,1,3044,x+2,2,3045,YELLOW);
            t.box(x-2,1,3075,x+2,2,3076,YELLOW);
            t.box(x-1,2,3051,x+1,9,3052,STEEL);
            t.box(x-1,2,3068,x+1,9,3069,STEEL);
            t.box(x-2,2,3055,x+2,3,3065,METAL);
            t.box(x-2,4,3055,x+2,5,3065,AZURE);
            t.box(x-1,2,3056,x+1,5,3064,AIR);
            t.box(x-1,2,3065,x+1,4,3065,AIR);
            t.box(x-2,6,3055,x+2,6,3065,WHITE);
            t.box(x,11,3040,x,11,3080,METAL);
            t.box(x-2,11,3056,x+2,11,3064,AZURE);
            t.set(x,9,3042,AMBER);
            t.set(x,9,3078,wear(t,x,3078)<80 ? RED : BLUE_LAMP);
        }
    }

    private static void container(PortTile t, int x, int y, int v) {
        PortBlock m = switch (wear(t,x+y,v)%6) {
            case 0 -> RUST;
            case 1 -> CYAN;
            case 2 -> WHITE;
            case 3 -> ICE;
            case 4 -> LIGHT;
            default -> STEEL;
        };
        t.box(x-3,y,v-7,x+3,y+3,v+7,m);
        for (int i = -1; i <= 1; i += 2) {
            t.box(x-3,y,v+i*7,x+3,y+3,v+i*7,METAL);
            t.box(x+i,y+1,v-7,x+i,y+2,v-7,STEEL);
            t.box(x+i,y+1,v+7,x+i,y+2,v+7,STEEL);
        }
    }

    private static void crane(PortTile t, int x, int w, int z, int h, int hook) {
        if (!t.near(x-w-3,z-8,x+w+3,z+8)) return;
        for (int i = -1; i <= 1; i += 2) {
            int u = x+i*w;
            t.box(u-2,1,z-8,u+2,2,z+8,STEEL);
            t.box(u-1,3,z-4,u+1,h,z+4,ORANGE);
            t.box(u-1,4,z-2,u+1,h-3,z+2,STEEL);
            t.box(x-w,h,z+i*4,x+w,h+2,z+i*4,ORANGE);
            t.box(x-w,h+5,z+i*4,x+w,h+5,z+i*4,STEEL);
            for (int r = first(x-w,6,t.x0); r <= Math.min(t.x1,x+w); r += 6) {
                t.box(r,h+3,z+i*4,r,h+4,z+i*4,LIGHT);
                t.box(r,h+1,z-3,r,h+1,z+3,METAL);
            }
        }
        int c = x+w/3;
        t.box(c-5,h+3,z-5,c+5,h+6,z+5,STEEL);
        t.box(c-4,h+7,z-3,c+4,h+7,z+3,WHITE);
        for (int i = -1; i <= 1; i += 2)
            t.box(c+i*3,hook+1,z,c+i*3,h+2,z,BAR);
        t.box(c-4,hook,z-1,c+4,hook+1,z+1,YELLOW);
    }

    private static void academy(PortTile t) {
        if (t.near(-2170,2210,-1800,2480)) {
            yard(t,-2170,2210,-1800,2480,24);
            shed(t,-2072,2240,2312,7,FIRE);
            offices(t,-1876,2276,66,2,RED);
            tower(t,-1852,2410,true);
            for (int x = first(-2144,24,t.x0-8); x <= Math.min(t.x1+8,-2000); x += 24) {
                t.pad(x-7,2264,x-7,2344,RED);
                t.pad(x+7,2264,x+7,2344,RED);
                t.pad(x,2284,x,2356,YELLOW);
                if (x != -2096 && x != -2000) tender(t,x,2294);
                if (x == -2096) tender(t,x,2332);
                for (int k = -1; k <= 1; k += 2) {
                    int a = x+k*8;
                    t.box(a,1,2266,a,3,2280,STEEL);
                    t.box(a,4,2266,a,4,2280,RED);
                    t.box(a-k,2,2270,a-k,2,2276,GRATE);
                    t.box(a,5,2278,a,9,2278,PIPE);
                    t.set(a,6,2278,YELLOW);
                }
            }
            circle(t,-2096,2414,52,false);
            across(t,-2140,-1824,2356,5);
            for (int i = 0; i < 3; i++) {
                int x = -1960+34*i;
                if (!t.near(x-8,2380,x+8,2458)) continue;
                t.pad(x-8,2380,x-8,2458,WHITE);
                t.pad(x+8,2380,x+8,2458,WHITE);
                t.pad(x,2380,x,2458,GRATE);
                for (int z = first(2386,16,t.z0-1); z <= Math.min(t.z1+1,2450); z += 16) {
                    t.box(x-7,1,z,x-7,6,z,RED);
                    t.box(x+7,1,z,x+7,6,z,RED);
                    t.box(x-7,7,z,x+7,7,z,XPIPE);
                    t.set(x,6,z,STEEL);
                }
            }
        }
        along(t,-2000,2356,2706,5,false);
        junction(t,-2000,2356,5,5,W | S | E);
        if (!t.near(-2168,2660,-1780,3028)) return;
        circle(t,-2000,2860,168,true);
        yard(t,-1864,2670,-1780,2778,14);
        across(t,-2000,-1824,2680,5);
        junction(t,-2000,2680,5,5,N | E | S);
        tower(t,-1824,2734,false);
        fuselage(t,-2000,2860,true);
        for (int k = -1; k <= 1; k += 2) {
            for (int j = -1; j <= 1; j += 2) {
                monitor(t,-2000+k*63,2860+j*60,-k);
                monitor(t,-2000+k*94,2860+j*16,-k);
                monitor(t,-2000+k*24,2860+j*95,-k);
            }
            tender(t,-2000+k*50,2740);
        }
    }

    // The training basin has only vitrified paving, a dry trench and flush radials.
    private static void circle(PortTile t, int cx, int cz, int r, boolean burnt) {
        if (!t.near(cx-r,cz-r,cx+r,cz+r)) return;
        for (int x = Math.max(cx-r,t.x0); x <= Math.min(cx+r,t.x1); x++) {
            int u = Math.abs(x-cx);
            for (int z = Math.max(cz-r,t.z0); z <= Math.min(cz+r,t.z1); z++) {
                int v = Math.abs(z-cz), rr = u*u+v*v;
                if (rr > r*r) continue;
                int d = (int)Math.sqrt(rr);
                boolean axis = u == 0 || v == 0 || u == v;
                PortBlock m;
                if (burnt) {
                    int scorch = wear(t,x>>2,z>>2)/13;
                    m = d < 55+scorch ? d < 31+scorch ? BLACK : DARK : d < 108 ? SLATE : TILE;
                    if (d == 78 || d == 107 || d == 108) m = GRATE;
                    if (d == 115 || d == 140 || d == 164) m = WHITE;
                    if (d >= 147 && d < 163) m = d == 155 && (u+v)%12 < 5 ? WHITE : GRAY;
                    if (axis && d > 80 && d < 140) m = RUST;
                    if (z < cz && u < 6 && d >= 148) m = u == 5 ? WHITE : GRAY;
                } else {
                    m = d < r-6 ? GRAY : METAL;
                    if (d == r-7 || d == r-8 || d == r/2) m = WHITE;
                    if (axis && d > r/2 && d < r-11) m = YELLOW;
                    if (u < 13 && v <= 2 || u <= 2 && v < 13) m = WHITE;
                    if (d == 17 || d == 18) m = RED;
                    if (r > 100) {
                        // Compass rose, concentric swing marks and twelve paired radial bearings.
                        int a = Math.max(u,v), b = Math.min(u,v);
                        boolean bearing = Math.abs(a*577-b*1000) < 1200;
                        if (d == 108 || d == 136 || d == 137) m = WHITE;
                        if (d > 108 && d < 136 && (bearing || b <= 1)) m = YELLOW;
                        if (d < 102 && (a+6*b < 102 || a+5*(a-b) < 62)) m = z < cz && v > u ? CYAN : WHITE;
                        if (d < 13) m = d < 8 ? STEEL : LIGHT;
                    }
                }
                t.set(x,0,z,m);
                if (d == r-3 && axis) t.set(x,0,z,AMBER);
            }
        }
    }

    private static void tender(PortTile t, int x, int z) {
        if (!t.near(x-3,z-8,x+3,z+9)) return;
        t.box(x-2,1,z-8,x+2,1,z+8,STEEL);
        t.box(x-2,2,z-8,x+2,4,z+8,RED);
        t.box(x-2,4,z+4,x+2,4,z+8,TINT);
        t.box(x-2,5,z-8,x+2,5,z+7,WHITE);
        t.box(x-1,5,z-6,x+1,5,z+1,GRATE);
        for (int i = -1; i <= 1; i += 2) {
            int u = x+i*2;
            t.box(u,3,z-7,u,4,z+2,METAL);
            t.box(u,3,z-3,u,4,z-2,RED);
            t.set(u,6,z+5,RED);
            t.set(x+i,2,z+8,GOLD);
            for (int j = -6; j <= 6; j += 4) t.box(u,1,z+j,u,2,z+j+1,BLACK);
        }
        t.box(x,6,z+2,x,7,z+2,STEEL);
        t.box(x,7,z+3,x,7,z+9,ZPIPE);
        t.set(x,7,z+9,YELLOW);
    }

    private static void monitor(PortTile t, int x, int z, int dir) {
        if (!t.near(x-6,z-2,x+6,z+2)) return;
        t.pad(x-2,z-2,x+2,z+2,METAL);
        t.box(x-1,1,z-1,x+1,2,z+1,STEEL);
        t.box(x,3,z,x,5,z,PIPE);
        t.box(x-2*dir,5,z,x+5*dir,5,z,RED);
        t.set(x+6*dir,5,z,GRATE);
        t.box(x-2*dir,3,z,x-2*dir,4,z,STEEL);
    }

    // Alternating stair flights with an open landing at either end. The drill
    // building has soot-stained window openings, the watch post a cantilevered cab.
    private static void tower(PortTile t, int x, int z, boolean drill) {
        if (!t.near(x-19,z-19,x+19,z+19)) return;
        int levels = drill ? 5 : 4;
        for (int k = 0; k <= levels; k++) {
            boolean top = k == levels;
            int y = k*6, w = top ? 16 : 11;
            t.box(x-w,y,z-w,x+w,y,z+w,top ? STEEL : METAL);
            if (k > 0) {
                int i = (k&1) == 1 ? 1 : -1, c = x-i*5;
                t.box(c-3,y,z-3,c+3,y,z+3,AIR);
                stair(t,c,z-2*i,y-6,6,i);
                t.box(c-3,y+1,z-4*i,c+3,y+1,z-4*i,TINT);
                for (int side = -1; side <= 1; side += 2)
                    t.box(c+4*side,y+1,z-3,c+4*side,y+1,z+3,TINT);
            }
            for (int i = -1; i <= 1; i += 2) {
                int u = x+w*i, v = z+w*i;
                PortBlock glass = top ? AZURE : drill ? GRAY : TINT;
                t.box(u,y+1,z-w,u,y+5,z+w,glass);
                t.box(x-w,y+1,v,x+w,y+5,v,glass);
                t.box(x-w,y+1,v,x+w,y+1,v,WHITE);
                t.box(u,y+1,z-w,u,y+1,z+w,WHITE);
                for (int j = -1; j <= 1; j += 2) {
                    t.box(u,y+1,z+j*w,u,y+5,z+j*w,PIPE);
                    if (drill && !top) {
                        t.box(u,y+2,z+j*4,u,y+4,z+j*7,AIR);
                        t.box(x+j*4,y+2,v,x+j*7,y+4,v,AIR);
                        t.box(u,y+5,z+j*4,u,y+5,z+j*7,BLACK);
                    }
                }
                if (k == 0) t.box(x-2,1,v,x+2,4,v,AIR);
                if (top) {
                    t.box(x-10,y+1,z+i*12,x+10,y+1,z+i*12,STEEL);
                    t.box(x-6,y+2,z+i*12,x+6,y+2,z+i*12,AQUA);
                    t.box(x-2,y+1,z+i*10,x+2,y+1,z+i*10,i > 0 ? UP_N : UP_S);
                }
            }
            // Keep the two entire landings clear between the staggered stair runs.
            if (!top) {
                int side = (k&1) == 0 ? 1 : -1;
                int u = x+side*9;
                t.box(u,y+1,z-9,u,y+5,z-9,PIPE);
                t.box(u,y+1,z+9,u,y+5,z+9,PIPE);
                if (drill) {
                    t.box(x-8,y+1,z+9,x-4,y+2,z+9,STEEL);
                    t.box(x-7,y+2,z+9,x-5,y+2,z+9,RED);
                    t.box(x+4,y+1,z-9,x+8,y+1,z-8,GRATE);
                    t.box(x+6,y+2,z-9,x+7,y+3,z-9,METAL);
                } else {
                    t.box(x+4,y+1,z+9,x+9,y+3,z+9,METAL);
                    t.box(x+5,y+2,z+9,x+8,y+2,z+9,GRATE);
                    t.box(x-8,y+1,z-9,x-4,y+1,z-9,WOOD);
                    t.box(x-7,y+2,z-9,x-5,y+2,z-9,NIGHT);
                }
            }
            t.set(x,y+5,z,LAMP);
        }
        int h = levels*6+6;
        t.box(x-18,h,z-18,x+18,h,z+18,WHITE);
        t.box(x-15,h+1,z-15,x+15,h+1,z+15,METAL);
        t.box(x-11,h+1,z-11,x+11,h+1,z+11,drill ? RED : CYAN);
        t.box(x-8,h+2,z-8,x+8,h+2,z+8,GRATE);
        t.box(x,h+3,z,x,h+10,z,PIPE);
        t.box(x-4,h+8,z,x+4,h+8,z,XPIPE);
        t.set(x,h+11,z,AMBER);
    }

    // Burn trainer or stripped lunar transport. Side doors meet a six-metre
    // maintenance dock. Radial shell sections and swept wings use local slices.
    private static void fuselage(PortTile t, int x, int z, boolean burnt) {
        if (!t.near(x-50,z-49,x+50,z+48)) return;
        PortBlock skin = burnt ? DARK : WHITE;
        PortBlock rib = burnt ? RUST : METAL;
        for (int v = Math.max(z-46,t.z0); v <= Math.min(z+46,t.z1); v++) {
            int d = v-z, r = Math.min(6,Math.min(1+(46-d)/2,2+(46+d)/4));
            boolean frame = Math.floorMod(d,6) == 0;
            boolean peeled = burnt ? d >= -16 && d <= 13 : d >= -23 && d < -10;
            for (int u = Math.max(t.x0,x-r); u <= Math.min(t.x1,x+r); u++) {
                int a = Math.abs(u-x);
                int h = (int)Math.sqrt(r*r-a*a);
                int bottom = Math.max(2,7-h), top = 7+h;
                PortBlock m = frame ? rib : skin;
                t.set(u,bottom,v,m);
                if (!peeled || frame || u < x-2) t.set(u,top,v,m);
                if (a == r) {
                    t.box(u,5,v,u,9,v,m);
                    if (r >= 5 && !frame) t.set(u,8,v,burnt ? AIR : AZURE);
                    if (peeled && u > x && !frame) t.box(u,7,v,u,9,v,AIR);
                } else if (a == r-1) {
                    t.box(u,bottom,v,u,5,v,m);
                    if (!peeled || frame || u < x) t.box(u,10,v,u,top,v,m);
                }
                if (d > 35 && d < 42 && top >= 9 && top <= 11) t.set(u,top,v,TINT);
                if (a < r && r >= 4) t.set(u,6,v,frame ? STEEL : GRATE);
            }
            if (r < 5) continue;
            if (frame) {
                t.set(x,11,v,burnt ? GRATE : FROST);
                t.set(x,12,v,STEEL);
            }
            if (Math.floorMod(d,4) == 0 && d < 35 && d > -28) {
                for (int side = -1; side <= 1; side += 2) {
                    if (d >= 18 && d <= 30 || burnt && wear(t,v,side)<100) continue;
                    t.box(x+2*side,7,v,x+4*side,7,v,burnt ? STEEL : UP_N);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int reach = burnt && side > 0 ? 26 : 48;
            int lo = Math.max(t.x0,Math.min(x+side*6,x+side*reach));
            int hi = Math.min(t.x1,Math.max(x+side*6,x+side*reach));
            for (int u = lo; u <= hi; u++) {
                int a = Math.abs(u-x), v = z+13-a*2/3;
                int chord = 22-a*2/5;
                int y = 5+(a-6)/15;
                boolean broken = burnt && a > 14 && a%7 > 1;
                t.box(u,y,v-chord,u,y,v-chord+1,STEEL);
                t.box(u,y,v-1,u,y,v,rib);
                if (!broken) t.box(u,y,v-chord+2,u,y,v-2,skin);
                if (a <= 20) t.box(u,9,z-33-a/2,u,9,z-22-a,rib);
                if (a == 48) t.box(u,y+1,v-chord,u,y+4,v,rib);
            }
            // Incised side door, gangway, braced landing and independent stairs.
            int c = x+side*11;
            if (t.near(x+side*5,z+12,x+side*16,z+33)) {
                t.box(x+side*5,7,z+21,x+side*6,10,z+27,AIR);
                t.box(x+side*6,6,z+19,x+side*15,6,z+32,GRATE);
                t.box(x+side*15,7,z+19,x+side*15,7,z+32,YELLOW);
                t.box(x+side*7,7,z+32,x+side*15,7,z+32,STEEL);
                t.box(c,1,z+20,c,5,z+20,METAL);
                t.box(c,1,z+30,c,5,z+30,METAL);
                stair(t,c,z+13,0,6,1);
            }
            for (int j = -1; j <= 1; j += 2) {
                int u = x+side*3, v = z+j*23;
                t.box(u,1,v-1,u,4,v+1,STEEL);
                t.box(u-1,1,v-2,u+1,1,v+2,BLACK);
            }
            if (!burnt || side < 0) nacelle(t,x+side*20,z-5,burnt);
        }
        for (int v = Math.max(z-44,t.z0); v <= Math.min(z-25,t.z1); v++) {
            int h = 9+(z-v-25)*(burnt ? 10 : 15)/19;
            t.box(x-1,9,v,x+1,h,v,skin);
            t.box(x,h,v,x,h,v,rib);
            if (h > 15) t.box(x-1,14,v,x+1,15,v,burnt ? BLACK : CYAN);
        }
        t.box(x-3,7,z+34,x+3,7,z+34,STEEL);
        t.box(x-2,8,z+34,x+2,8,z+34,burnt ? BLACK : AQUA);
    }

    private static void nacelle(PortTile t, int x, int z, boolean burnt) {
        if (!t.near(x-4,z-8,x+4,z+8)) return;
        for (int i = -3; i <= 3; i++) {
            int h = (int)Math.sqrt(12-i*i);
            t.box(x+i,5-h,z-8,x+i,5-h,z+8,STEEL);
            t.box(x+i,5+h,z-8,x+i,5+h,z+8,burnt ? DARK : WHITE);
            t.box(x+i,5-h,z+8,x+i,5+h,z+8,METAL);
            t.box(x+i,5-h,z-8,x+i,5+h,z-8,GRATE);
            if (Math.abs(i) == 3) t.box(x+i,4,z-8,x+i,6,z+8,METAL);
            if (Math.abs(i)<3) t.box(x+i,4,z+8,x+i,6,z+8,BLACK);
        }
        t.set(x,5,z+8,GRATE);
        t.box(x-2,1,z-5,x+2,2,z-4,STEEL);
        t.box(x-2,1,z+4,x+2,2,z+5,STEEL);
    }

    private static void flightLine(PortTile t) {
        // Two deep overhaul bays and a swept tow lead to a compass calibration pad.
        yard(t,1820,2120,2350,2510,42);
        yard(t,2340,2390,2690,2490,16);
        circle(t,2620,2290,162,false);
        yard(t,2670,2380,2820,2510,16);
        tower(t,2760,2440,false);
        shed(t,2092,2168,2360,12,FLIGHT);
        if (t.near(1920,2180,2264,2490)) {
            fuselage(t,2020,2278,false);
            for (int x = 2020; x <= 2164; x += 144) {
                if (!t.near(x-70,2180,x+70,2490)) continue;
                t.pad(x,2200,x,2440,YELLOW);
                t.pad(x-18,2336,x+18,2336,YELLOW);
                for (int i = -1; i <= 1; i += 2) {
                    int u = x+i*64;
                    t.box(u,24,2190,u,24,2352,ZPIPE);
                    t.pad(u,2190,u,2352,WHITE);
                    for (int z = first(2204,36,t.z0-10); z <= Math.min(2348,t.z1+10); z += 36) {
                        t.box(u,1,z,u,23,z,STEEL);
                        t.box(u-1,1,z-1,u+1,3,z+1,YELLOW);
                        if (z < 2330) {
                            t.box(u-3*i,1,z+4,u-8*i,1,z+10,METAL);
                            t.box(u-4*i,2,z+5,u-7*i,4,z+9,CRATE);
                        }
                    }
                }
                int v = x == 2020 ? 2290 : 2240;
                t.box(x-64,23,v-2,x+64,24,v+2,ORANGE);
                t.box(x-12,22,v-3,x-4,22,v+3,STEEL);
                t.box(x-8,17,v,x-8,21,v,BAR);
                t.box(x-10,16,v,x-6,16,v,STEEL);
            }
            if (t.near(2110,2200,2218,2340)) {
                // Empty keel cradle and two detached engine pairs.
                for (int i = -1; i <= 1; i += 2) {
                    int c = 2164+i*12;
                    t.box(c-2,6,2218,c+2,6,2324,GRATE);
                    t.box(c+2*i,7,2218,c+2*i,7,2324,YELLOW);
                    stair(t,c,2330,0,6,-1);
                    stair(t,c,2212,0,6,1);
                    for (int z = first(2220,16,t.z0-1); z <= Math.min(t.z1+1,2320); z += 16) {
                        t.box(c,1,z,c,5,z,STEEL);
                        t.box(c-i,4,z,c-6*i,4,z,METAL);
                        t.box(c-6*i,5,z,c-6*i,8,z,ORANGE);
                    }
                    nacelle(t,2164+i*37,2240,false);
                    nacelle(t,2164+i*37,2304,false);
                }
            }
        }
        offices(t,1882,2248,42,2,SKY);
        if (t.near(1810,2320,1928,2478)) {
            for (int x = first(1848,24,t.x0-6); x <= Math.min(t.x1+6,1920); x += 24) {
                t.pad(x-6,2332,x-6,2450,WHITE);
                for (int z = first(2348,34,t.z0-10); z <= Math.min(2440,t.z1+10); z += 34)
                    if (wear(t,x,z)<122) truck(t,x,z);
            }
        }
        t.pad(2020,2440,2620,2440,YELLOW);
        t.pad(2620,2398,2620,2440,YELLOW);
        for (int x = first(2270,48,t.x0-5); x <= Math.min(t.x1+5,2430); x += 48)
            mast(t,x,2400,1);
    }

    private static void eastRoads(PortTile t) {
        along(t,1980,2470,2710,5,false);
        along(t,2620,2470,2570,5,false);
        along(t,2260,2570,3180,5,false);
        along(t,2850,2570,3180,5,false);
        across(t,2260,2850,2660,5);
        across(t,2260,2850,2920,5);
        across(t,1980,2850,3180,5);
        along(t,1980,3126,3180,5,false);
        along(t,2555,2660,3180,5,false);
        across(t,2180,2260,2900,5);
        junction(t,2260,2900,5,5,W | N | S);
        for (int z = 2660; z <= 2920; z += 260) {
            junction(t,2260,z,5,5,E | N | S);
            junction(t,2850,z,5,5,W | N | S);
            junction(t,2555,z,5,5,z == 2660 ? W | S | E : ALL);
        }
        junction(t,1980,3180,5,5,N | E);
        junction(t,2260,3180,5,5,N | E | W);
        junction(t,2555,3180,5,5,N | E | W);
        junction(t,2850,3180,5,5,N | W);
        // Switchyard entrances on both sides of the central collector road.
        for (int i = -1; i <= 1; i += 2) {
            int z = 2920+i*124;
            across(t,2524,2586,z,5);
            junction(t,2555,z,5,5,ALL);
        }
    }

    private static void utilities(PortTile t) {
        yard(t,1800,2670,2230,3150,36);
        if (t.near(1810,2670,2220,2932)) {
            for (int cx = 1872; cx <= 1996; cx += 124) {
                vessel(t,cx,2740,38,28,true);
                vessel(t,cx,2860,34,23,true);
                t.box(cx-2,10,2776,cx-2,10,2828,ZPIPE);
                t.box(cx+2,10,2776,cx+2,10,2828,ZPIPE);
            }
            for (int cx = 2112; cx <= 2176; cx += 64) {
                for (int z = 2730; z <= 2850; z += 60) {
                    vessel(t,cx,z,15,cx == 2112 ? 45 : 33,false);
                    t.box(cx,10,z,cx-20,10,z,XPIPE);
                    t.box(cx-20,10,z,cx-20,10,2800,ZPIPE);
                }
            }
            t.box(1870,10,2800,2178,10,2800,XPIPE);
            t.box(1870,10,2804,2178,10,2804,XPIPE);
            for (int x = first(1872,24,t.x0-1); x <= Math.min(t.x1+1,2176); x += 24) {
                t.box(x,1,2798,x,9,2798,STEEL);
                t.box(x,1,2806,x,9,2806,STEEL);
                t.box(x,9,2798,x,9,2806,METAL);
                t.set(x,3,2798,YELLOW);
            }
            t.box(2048,10,2800,2048,10,2930,ZPIPE);
            t.box(2052,10,2800,2052,10,2930,ZPIPE);
            for (int z = first(2820,24,t.z0); z <= Math.min(t.z1,2920); z += 24) {
                t.box(2046,1,z,2046,9,z,STEEL);
                t.box(2054,1,z,2054,9,z,STEEL);
                t.box(2046,9,z,2054,9,z,METAL);
            }
        }
        shed(t,2018,2930,3098,12,PLANT);
        if (t.near(1874,2952,2162,3096)) {
            for (int x = first(1886,24,t.x0-8); x <= Math.min(2150,t.x1+8); x += 24) {
                t.box(x,12,2952,x,12,3078,ZPIPE);
                for (int z = first(2966,32,t.z0-9); z <= Math.min(3062,t.z1+9); z += 32) {
                    t.pad(x-8,z-9,x+8,z+9,STEEL);
                    t.box(x-6,1,z-7,x+6,2,z+7,METAL);
                    t.box(x-4,3,z-6,x+4,5,z+6,WHITE);
                    t.box(x-3,6,z-5,x+3,6,z+5,GRATE);
                    t.box(x,7,z,x,11,z,PIPE);
                    for (int i = -1; i <= 1; i += 2) {
                        t.box(x+5*i,3,z-6,x+5*i,4,z+6,CYAN);
                        t.box(x+4*i,5,z+2,x+4*i,7,z+4,STEEL);
                        t.set(x+4*i,6,z+3,AQUA);
                    }
                }
            }
        }
    }

    // Double-skin pressure vessels with a dry interior and a stepped crown.
    // Each slice gets the two walls at this X, including the steep parts near
    // the tangent, without iterating around the circumference or filling a core.
    private static void vessel(PortTile t, int cx, int cz, int r, int h, boolean store) {
        if (!t.near(cx-r-2,cz-r-2,cx+r+2,cz+r+2)) return;
        PortBlock trim = store ? CYAN : ICE;
        for (int x = Math.max(cx-r,t.x0); x <= Math.min(cx+r,t.x1); x++) {
            int d = Math.abs(x-cx);
            int a = (int)Math.sqrt(r*r-d*d);
            int b = 1+(int)Math.sqrt(Math.max(0,(r-2)*(r-2)-d*d));
            if (d >= r-2) b = 0;
            t.pad(x,cz-a,x,cz+a,STEEL);
            for (int i = -1; i <= 1; i += 2) {
                int u = cz+a*i, v = cz+b*i;
                if (t.near(x,u,x,v)) {
                    t.box(x,1,u,x,h,v,WHITE);
                    t.box(x,1,u,x,3,v,METAL);
                    t.box(x,h-6,u,x,h-4,v,trim);
                    t.box(x,h,u,x,h,v,STEEL);
                    if (d%9 == 0) t.box(x,4,u,x,h-7,u,wear(t,x,u)<30 ? RUST : LIGHT);
                    if (!store) for (int y = 8; y < h-7; y += 8) t.box(x,y,u,x,y,v,METAL);
                }
            }
            for (int z = Math.max(cz-a,t.z0); z <= Math.min(cz+a,t.z1); z++) {
                int radius = (int)Math.sqrt(d*d+(z-cz)*(z-cz));
                int y = h+1+(r-radius)/4;
                boolean seam = (d == 0 || z == cz || Math.abs(z-cz) == d);
                t.set(x,y,z,seam ? METAL : radius < r/3 ? trim : WHITE);
                if ((r-radius)%4 == 0) t.set(x,y-1,z,STEEL);
                if (store && radius < r-4 && radius%9 == 0) t.set(x,0,z,GRATE);
            }
        }
        int cap = h+1+r/4;
        t.box(cx-3,cap,cz-3,cx+3,cap+1,cz+3,STEEL);
        t.box(cx-2,cap+2,cz-2,cx+2,cap+2,cz+2,GRATE);
        t.box(cx,cap+3,cz,cx,cap+6,cz,PIPE);
        t.set(cx,cap+7,cz,AMBER);
        if (!store) return;
        for (int i = -1; i <= 1; i += 2) {
            int z = cz+i*r;
            t.box(cx-4,1,z-i*4,cx+4,6,z+i,AIR);
            t.box(cx-6,7,z-i*2,cx+6,7,z+i*2,trim);
            t.box(cx-5,1,z,cx-5,6,z,STEEL);
            t.box(cx+5,1,z,cx+5,6,z,STEEL);
            int u = cx+i*22;
            t.box(u,1,cz-9,u,h-3,cz-9,PIPE);
            t.box(u,1,cz+9,u,h-3,cz+9,PIPE);
            t.box(u,h-3,cz-9,u,h-3,cz+9,ZPIPE);
            t.box(u-3,1,cz-11,u+3,2,cz-7,METAL);
            t.box(u-3,1,cz+7,u+3,2,cz+11,METAL);
        }
        t.box(cx-19,10,cz-3,cx+19,10,cz+3,GRATE);
        t.box(cx-19,11,cz-3,cx+19,11,cz-3,STEEL);
        t.box(cx-19,11,cz+3,cx+19,11,cz+3,STEEL);
        for (int i = -1; i <= 1; i += 2) {
            int u = cx+i*15;
            t.box(u-3,11,cz+3*i,u+3,11,cz+3*i,AIR);
            t.box(cx+i*19,1,cz,cx+i*19,10,cz,STEEL);
            stair(t,u,cz+13*i,0,10,-i);
        }
    }

    private static void solar(PortTile t) {
        // Four electrically independent fields. Full blocks under the dark cell
        // surfaces avoid layers of translucent panels. Cable ducts meet the inner aisle.
        for (int i = -1; i <= 1; i += 2) {
            int x = 2555+i*146;
            for (int j = -1; j <= 1; j += 2) {
                int z = 2920+j*130;
                if (!t.near(x-129,z-110,x+129,z+110)) continue;
                yard(t,x-129,z-110,x+129,z+110,10);
                int spine = x-i*119;
                t.pad(spine-1,z-100,spine+1,z+100,GRATE);
                for (int v = first(z-90,20,t.z0-7); v <= Math.min(z+90,t.z1+7); v += 20) {
                    t.pad(x-114,v,x+114,v,STEEL);
                    if (Math.abs(v-(2920+j*124)) > 8) {
                        t.box(spine-2,1,v-2,spine+2,2,v+2,LIGHT);
                        t.box(spine-1,3,v-1,spine+1,3,v+1,GRATE);
                    }
                    for (int u = first(x-95,38,t.x0-17); u <= Math.min(x+95,t.x1+17); u += 38) {
                        int id = wear(t,u,v);
                        if (id < 8) continue;
                        for (int k = -1; k <= 1; k += 2) {
                            int p = u+11*k;
                            t.box(p-1,1,v-2,p+1,1,v+2,STEEL);
                            t.box(p,2,v,p,5,v,PIPE);
                            t.box(p,5,v-4,p,5,v+3,METAL);
                            t.box(p,6,v-4,p,6,v,STEEL);
                        }
                        t.box(u-17,5,v,u+17,5,v,XPIPE);
                        for (int w = Math.max(t.z0,v-7); w <= Math.min(t.z1,v+7); w++) {
                            int h = 4+(v+7-w)/4;
                            boolean rail = Math.abs(w-v) == 7;
                            for (int p = Math.max(t.x0,u-17); p <= Math.min(t.x1,u+17); p++) {
                                int a = p-u+17;
                                boolean frame = a == 0 || a == 34 || a%7 == 0 || rail;
                                if (!frame && id < 26 && a > 14 && w < v+3) continue;
                                t.set(p,h,w,frame ? METAL : id < 40 ? BLACK : (w-v+7)%4 == 0 ? CYAN : BLUE);
                            }
                        }
                    }
                }
            }
        }
    }
}

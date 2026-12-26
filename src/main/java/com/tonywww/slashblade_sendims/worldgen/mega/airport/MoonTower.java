package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Wangshu control campus. The public north-south walk passes under the spiral's central riser. */
final class MoonTower {
    private static final int Z = 304;
    private final PortTile t;

    static void build(PortTile t) {
        if (!t.near(-139, 170, 139, 446)) return;
        new MoonTower(t).place();
    }

    private MoonTower(PortTile tile) {
        t = tile;
    }

    private void place() {
        walks();
        for (int s = -1; s <= 1; s += 2) {
            if (near(s, 24, -7, 54, 7)) bridge(s);
            if (near(s, 50, -38, 102, 66)) wing(s);
        }
        if (t.near(-100, 364, -52, 412)) trackingDish();
        if (t.near(52, 198, 100, 242)) instruments();
        if (!t.near(-25, Z - 38, 25, Z + 38)) return;
        rotunda();
        if (t.near(-20, Z - 20, 20, Z + 20)) stem();
        if (t.near(-22, Z - 22, 22, Z + 22)) crown();
        if (t.near(-7, Z - 7, 7, Z + 7)) spiral();
    }

    // Four faces, clockwise from north. Positive u follows the ascent, d points outwards.
    private boolean sector(int q, int halfWidth, int start, int end) {
        int s = q < 2 ? 1 : -1;
        return (q & 1) == 0 ? t.near(-halfWidth, Z - s * start, halfWidth, Z - s * end)
                : t.near(s * start, Z - halfWidth, s * end, Z + halfWidth);
    }

    private void face(int q, int u, int y, int d, int end, int h, int far, PortBlock b) {
        switch (q & 3) {
            case 0 -> t.box(u, y, Z - d, end, h, Z - far, b);
            case 1 -> t.box(d, y, Z + u, far, h, Z + end, b);
            case 2 -> t.box(-u, y, Z + d, -end, h, Z + far, b);
            default -> t.box(-d, y, Z - u, -far, h, Z - end, b);
        }
    }

    private static int clip(int r) {
        return r + (r * 41 + 50) / 100;
    }

    // All decks above ground stop at the same square stair well. A null body draws a rim only.
    private void octagon(int y, int r, PortBlock body, PortBlock rim) {
        int limit = clip(r);
        for (int z = Math.max(t.z0, Z - r); z <= Math.min(t.z1, Z + r); z++) {
            int v = Math.abs(z - Z);
            int w = Math.min(r, limit - v);
            if (v == r) {
                t.box(-w, y, z, w, y, z, rim);
                continue;
            }
            if (body != null) {
                if (y > 0 && v < 7) {
                    t.box(-w, y, z, -7, y, z, body);
                    t.box(7, y, z, w, y, z, body);
                } else {
                    t.box(-w, y, z, w, y, z, body);
                }
            }
            t.set(-w, y, z, rim);
            t.set(w, y, z, rim);
        }
    }

    private static boolean stop(int y) {
        return y <= 12 || y == 24 || y == 48 || y >= 72;
    }

    private void spiral() {
        // Six rises per quadrant. The three-wide runs never share a column with a floor,
        // the inner guard, or the outer guard. Each corner has a 4 x 3 turning landing.
        for (int y = 0; y <= 96; y += 6) {
            int q = y / 6;
            face(q, 3, y, 4, 6, y, 6, SMOOTH);
            face(q, 3, y - (y == 0 ? 0 : 1), 4, 6, y, 4, METAL);
            if (stop(y)) {
                if (y != 0) {
                    for (int i = 0; i < 4; i++) {
                        int a = i == ((q + 1) & 3) ? -3 : -7;
                        int b = i == (q & 3) ? 2 : 7;
                        face(i, a, y + 1, 7, b, y + 1, 7, STEEL);
                    }
                }
                face(q, 4, y, 6, 6, y, 7, CYAN);
                face(q, 5, y, 7, 5, y, 7, BLUE_LAMP);
            } else {
                face(q, 3, y - 1, 7, 7, y + 1, 7, STEEL);
                face(q + 1, -6, y - 1, 7, -4, y + 1, 7, METAL);
                face(q, 5, y + 1, 7, 5, y + 1, 7, LAMP);
            }
            if (y == 96) {
                face(q + 1, -3, y + 1, 3, -3, y + 1, 6, STEEL);
                break;
            }
            q++;
            PortBlock up = switch (q & 3) {
                case 0 -> UP_E;
                case 1 -> UP_S;
                case 2 -> UP_W;
                default -> UP_N;
            };
            for (int u = -3; u <= 2; u++) {
                int h = y + u + 4;
                face(q, u, h - 1, 4, u, h - 1, 6, STEEL);
                face(q, u, h, 4, u, h, 6, up);
                face(q, u, h - 1, 3, u, h + 1, 3, u == -3 ? PIPE : METAL);
                face(q, u, h, 7, u, h + 1, 7, GRAY);
                face(q, u, h + 1, 7, u, h + 1, 7, LIGHT);
            }
        }
        // The conduit is suspended over a five-metre through passage. Its cables are
        // visible behind inspection slots from successive sides on the way up.
        t.box(-2, 5, Z - 2, 2, 5, Z + 2, STEEL);
        t.set(0, 5, Z, LAMP);
        t.box(-1, 6, Z - 1, 1, 96, Z + 1, PIPE);
        for (int q = 0; q < 4; q++) {
            face(q, -2, 6, 2, 2, 96, 2, STEEL);
            face(q, 0, 6, 1, 0, 96, 1, q % 2 == 0 ? CYAN : SKY);
            for (int y = 6; y <= 90; y += 6) {
                face(q, -1, y, 2, 1, y, 2, METAL);
                face(q, 0, y + 1, 2, 0, y + 4, 2, AQUA);
            }
        }
    }

    private void rotunda() {
        if (t.near(-25, Z - 25, 25, Z + 25)) {
            octagon(0, 24, SMOOTH, STEEL);
            octagon(6, 24, TILE, WHITE);
            octagon(12, 25, LIGHT, WHITE);
            octagon(13, 25, null, METAL);
            for (int y = 1; y <= 11; y++) {
                if (y == 6) continue;
                int k = y % 6;
                octagon(y, 24, null, k == 1 ? SLATE : k == 5 ? STEEL : k == 4 ? TINT : AZURE);
            }
            for (int q = 0; q < 4; q++) {
                boolean axial = (q & 1) == 0;
                int width = axial ? 5 : 4;
                face(q, -width, 1, 24, width, 4, 24, AIR);
                if (!axial) {
                    face(q, -4, 7, 24, 4, 10, 24, AIR);
                    face(q, -4, 13, 25, 4, 13, 25, AIR);
                } else {
                    // The two entrance halls have an open mezzanine overlooking the route.
                    face(q, -5, 6, 17, 5, 6, 23, AIR);
                    face(q, -5, 7, 16, 5, 7, 16, METAL);
                    face(q, -2, 0, 0, 2, 0, 24, SMOOTH);
                    face(q, -2, 0, 0, -2, 0, 24, CYAN);
                    face(q, 2, 0, 0, 2, 0, 24, CYAN);
                }
                for (int s = -1; s <= 1; s += 2) {
                    face(q, s * 6, 1, 23, s * 7, 11, 24, WHITE);
                    face(q, s * 6, 5, 23, s * 7, 6, 24, STEEL);
                    face(q, s * 6, 7, 17, s * 6, 7, 23, METAL);
                    face(q, s * 10, 1, 23, s * 10, 11, 24, METAL);
                    face(q, s * 14, 1, 19, s * 14, 11, 20, WHITE);
                    face(q, s * 16, 1, 17, s * 16, 11, 18, STEEL);
                    face(q, s * 9, 1, 17, s * 12, 1, 17, STEEL);
                    face(q, s * 9, 2, 17, s * 12, 2, 17, TOP);
                    face(q, s * 10, 2, 17, s * 10, 2, 17, ICE);
                    face(q, s * 10, 1, 19, s * 10, 1, 19, SLAB);
                    face(q, s * 9, 7, 19, s * 12, 7, 19, SLAB);
                    face(q, s * 9, 7, 20, s * 12, 7, 20, WOOD);
                    face(q, s * 11, 11, 16, s * 11, 11, 16, LAMP);
                }
                face(q, -5, 5, 23, 5, 5, 24, CYAN);
                face(q, 0, 5, 23, 0, 5, 23, BLUE_LAMP);
            }
            // The inlay turns off the axial walk at the first flight and resumes
            // between each bridge and its landing on the two public decks.
            t.pad(2, Z - 8, 5, Z - 8, CYAN);
            for (int y = 6; y <= 12; y += 6) {
                int s = y == 6 ? 1 : -1;
                t.box(8 * s, y, Z, 24 * s, y, Z, CYAN);
                t.box(8 * s, y, Z, 8 * s, y, Z + 5, CYAN);
                t.set(7 * s, y, Z + 5, CYAN);
            }
        }
        for (int q = 0; q <= 2; q += 2) {
            int dir = q == 0 ? -1 : 1;
            if (!t.near(-10, Z + dir * 25, 10, Z + dir * 38)) continue;
            face(q, -9, 6, 25, 9, 6, 35, WHITE);
            face(q, -5, 6, 26, 5, 6, 35, LIGHT);
            face(q, -7, 6, 36, 7, 6, 37, STEEL);
            face(q, -5, 6, 38, 5, 6, 38, TOP);
            for (int s = -1; s <= 1; s += 2) {
                face(q, s * 8, 1, 31, s * 8, 4, 32, METAL);
                face(q, s * 7, 4, 30, s * 7, 5, 34, STEEL);
                face(q, s * 6, 5, 25, s * 6, 5, 36, WHITE);
                face(q, s * 6, 5, 34, s * 6, 5, 34, LAMP);
                face(q, s * 3, 6, 25, s * 3, 6, 34, FROST);
            }
        }
    }

    // The shaft pinches in below the upper service gallery. Sample columns once,
    // skipping the empty bore and the outside of the largest possible radius.
    private static double radius(int y) {
        if (y <= 12) return 13.0;
        double h = y - 46;
        return 9.85 + h * h * (h < 0 ? 0.00275 : 0.0038);
    }

    private void stem() {
        if (t.near(-14, Z - 14, 14, Z + 14)) {
            for (int x = Math.max(t.x0, -14); x <= Math.min(t.x1, 14); x++) {
                for (int z = Math.max(t.z0, Z - 14); z <= Math.min(t.z1, Z + 14); z++) {
                    int v = z - Z;
                    int dd = x * x + v * v;
                    if (dd < 81 || dd > 196) continue;
                    int axis = Math.min(Math.abs(x), Math.abs(v));
                    int wear = weather(x, z);
                    for (int y = 1; y < 72; y++) {
                        double r = radius(y);
                        if (dd > (r + .55) * (r + .55) || dd <= (r - .7) * (r - .7)) continue;
                        if (y <= 16 && y % 6 < 5 && y % 6 > 0 && axis <= 3) continue;
                        if ((y > 24 && y < 30 || y > 48 && y < 54) && axis != 5) continue;
                        PortBlock b = WHITE;
                        if (y <= 12) {
                            b = axis == 4 ? METAL : axis <= 3 ? STEEL : LIGHT;
                        } else if (axis <= 1) {
                            b = y % 6 == 0 ? STEEL : axis == 0 ? AZURE : TINT;
                        } else if (axis == 2 || y == 30 || y == 54) {
                            b = METAL;
                        } else if (axis == 5 || y >= 68) {
                            b = STEEL;
                        } else if (wear < 32 && (y + wear) % 23 < 8) {
                            b = wear < 6 ? ROCK : LIGHT;
                        }
                        t.set(x, y, z, b);
                    }
                }
            }
        }
        // Split fins run past the two open inspection rings. They terminate in heavy
        // shoes at the rotunda and feed into the forks under the control rooms.
        for (int q = 0; q < 4; q++) {
            if (!sector(q, 6, 8, 19)) continue;
            for (int s = -1; s <= 1; s += 2) {
                int a = s * 5;
                for (int y = 13; y <= 71; y++) {
                    int d = (int) Math.round(Math.sqrt(radius(y) * radius(y) - 25));
                    int foot = Math.max(0, 6 - (y - 13) / 2);
                    face(q, a, y, d, a, y, d + 1 + foot, y < 18 ? STEEL : METAL);
                    face(q, a, y, d + 1 + foot, a + s, y, d + 1 + foot, WHITE);
                    if (foot >= 2) face(q, a + s, y, d + 1, a + s, y, d + foot, LIGHT);
                }
            }
        }
        gallery(24, 16);
        gallery(48, 14);
        cradle();
    }

    private void gallery(int y, int r) {
        if (!t.near(-r - 2, Z - r, r + 2, Z + r)) return;
        octagon(y - 1, r - 1, null, STEEL);
        octagon(y, r, GRATE, WHITE);
        octagon(y + 1, r, null, METAL);
        for (int q = 0; q < 4; q++) {
            face(q, -2, y, 8, 2, y, r - 1, TILE);
            face(q, -2, y + 1, r, 2, y + 1, r, TINT);
            face(q, -4, y + 1, r, -4, y + 2, r, STEEL);
            face(q, 4, y + 1, r, 4, y + 2, r, STEEL);
            if (q == (y == 24 ? 1 : 3)) {
                face(q, 0, y + 1, r - 1, 0, y + 2, r - 1, PIPE);
                face(q, 0, y + 3, r - 2, 0, y + 3, r + 1, XPIPE);
                face(q, 0, y + 3, r + 2, 0, y + 3, r + 2, AQUA);
            }
        }
    }

    private void cradle() {
        // Each pair of radial ribs frames a diamond between the cylindrical drum
        // and the outer bearings. The space behind the lattice remains open.
        for (int q = 0; q < 4; q++) {
            if (!sector(q, 10, 8, 16)) continue;
            for (int n = 0; n <= 16; n++) {
                int y = 61 + n;
                int d = 11 + (n + 2) / 4;
                int fork = (Math.abs(8 - n) * 5 + 4) / 8;
                for (int s = -1; s <= 1; s += 2) {
                    face(q, s * 5, y, d - 1, s * 6, y, d, METAL);
                    face(q, s * 6, y, d, s * 6, y, d + 1, WHITE);
                    face(q, s * fork, y, d, s * (fork + 1), y, d, STEEL);
                    int corner = 8 + (n + 4) / 8;
                    face(q, s * corner, y, corner, s * corner, y, corner + 1, LIGHT);
                }
                if (n == 8 || n == 16) face(q, -6, y, d, 6, y, d, METAL);
                if (n == 8) face(q, 0, y, d + 1, 0, y, d + 1, BLUE_LAMP);
            }
        }
        octagon(71, 12, null, GRAY);
        octagon(72, 12, METAL, STEEL);
        for (int y = 73; y <= 77; y++)
            octagon(y, 12, null, y == 75 ? TINT : y == 76 ? GRATE : LIGHT);
        octagon(77, 15, null, STEEL);
        for (int q = 0; q < 4; q++) {
            face(q, -3, 73, 11, -2, 76, 11, PIPE);
            face(q, 2, 73, 11, 3, 76, 11, PIPE);
            face(q, -2, 76, 11, 2, 76, 11, GRATE);
            face(q, 0, 76, 11, 0, 76, 11, LAMP);
        }
    }

    private void crown() {
        // Approach, surface movement, then the tower cab. Each successive visor
        // projects beyond the glass below it. Keep the middle of every face clear.
        octagon(78, 15, TILE, WHITE);
        octagon(79, 14, null, STEEL);
        glazing(80, 14, 14, TINT);
        glazing(81, 14, 14, AQUA);
        octagon(82, 14, null, LIGHT);
        octagon(83, 14, null, STEEL);
        octagon(83, 16, null, METAL);

        octagon(84, 17, SMOOTH, WHITE);
        octagon(85, 16, null, METAL);
        glazing(86, 16, 16, AQUA);
        glazing(87, 16, 16, AZURE);
        glazing(88, 17, 16, TINT);
        octagon(89, 17, null, STEEL);
        octagon(89, 18, null, GRAY);

        octagon(90, 19, LIGHT, WHITE);
        octagon(91, 17, null, STEEL);
        glazing(92, 17, 17, AZURE);
        glazing(93, 18, 17, AZURE);
        glazing(94, 19, 18, AZURE);
        glazing(95, 20, 19, TINT);
        octagon(95, 21, null, STEEL);
        octagon(96, 22, TILE, WHITE);
        octagon(96, 20, null, LIGHT);
        octagon(97, 22, null, METAL);
        for (int q = 0; q < 4; q++) {
            if (!sector(q, 10, 8, 22)) continue;
            for (int s = -1; s <= 1; s += 2) {
                // Paired consoles, recessed flight strips and abandoned chairs.
                face(q, s * 2, 79, 12, s * 5, 79, 12, GRAY);
                face(q, s * 2, 80, 12, s * 4, 80, 12, q == 2 ? BLACK : AQUA);
                face(q, s * 3, 79, 10, s * 3, 79, 10, SLAB);
                face(q, s * 2, 85, 13, s * 6, 85, 13, STEEL);
                face(q, s * 2, 86, 13, s * 5, 86, 13, SLAB);
                face(q, s * 3, 86, 14, s * 5, 86, 14, TINT);
                face(q, s * 4, 85, 11, s * 4, 85, 11, WOOD);
                face(q, s * 2, 91, 14, s * 6, 91, 14, GRAY);
                face(q, s * 2, 92, 14, s * 6, 92, 14, SLAB);
                face(q, s * 3, 91, 15, s * 5, 91, 15, STEEL);
                face(q, s * 3, 92, 15, s * 5, 92, 15, q == 3 ? NIGHT : AQUA);
                face(q, s * 6, 92, 14, s * 6, 92, 14, ICE);
                int seat = q == 2 && s == 1 ? 6 : 4;
                face(q, s * seat, 91, 12, s * seat, 91, 12, WOOD);
                face(q, s * seat, 91, 11, s * seat, 92, 11, GRAY);
                face(q, s * 6, 95, 8, s * 6, 95, 18, METAL);
                face(q, s * 6, 95, 12, s * 6, 95, 12, LAMP);
                face(q, s * 8, 97, 22, s * 8, 98, 22, STEEL);
            }
            face(q, -1, 90, 8, 1, 90, 16, SMOOTH);
            face(q, 0, 90, 16, 0, 90, 16, CYAN);
            face(q, 8, 79, 8, 9, 82, 9, STEEL);
            face(q, 8, 80, 8, 8, 81, 8, GRATE);
            face(q, 0, 83, 9, 0, 83, 9, LAMP);
            face(q, 0, 89, 10, 0, 89, 10, LAMP);
            face(q, 9, 85, 9, 10, 85, 10, GRAY);
            face(q, 9, 86, 9, 10, 86, 10, AQUA);
            face(q, 8, 91, 10, 10, 91, 11, METAL);
            face(q, 8, 92, 11, 10, 92, 11, q == 0 ? SKY : TINT);
            face(q, 8, 91, 8, 8, 91, 8, SLAB);
            face(q, -2, 97, 22, 2, 97, 22, FROST);
            face(q, 8, 98, 22, 8, 98, 22, AMBER);
            face(q, -2, 96, 19, 2, 96, 19, CYAN);
        }
        aerial();
    }

    private void glazing(int y, int r, int previous, PortBlock glass) {
        int cut = clip(r);
        int inside = clip(previous);
        for (int x = Math.max(t.x0, -r); x <= Math.min(t.x1, r); x++) {
            for (int z = Math.max(t.z0, Z - r); z <= Math.min(t.z1, Z + r); z++) {
                int a = Math.abs(x), b = Math.abs(z - Z);
                int d = Math.max(a, b), sum = a + b;
                if (d > r || sum > cut || d < previous && sum < inside) continue;
                // Lap panes at every batter step, including along the bevels.
                int offset = Math.min(a, b);
                boolean post = offset == cut - r || offset == 4 && d >= previous;
                PortBlock material = post ? STEEL : a == b ? METAL : glass;
                if (!post && x < -10 && z > Z + 1 && z < Z + 4 && y == 87) material = GRATE;
                t.set(x, y, z, material);
            }
        }
    }

    private void aerial() {
        if (!t.near(-16, Z - 16, 16, Z + 16)) return;
        // The azimuth bearing sits on the conduit. The open array has a deep back
        // truss and a thin, interrupted face. Its sweep clears the public deck.
        t.box(-2, 97, Z - 2, 2, 98, Z + 2, METAL);
        t.box(-1, 99, Z - 1, 1, 101, Z + 1, STEEL);
        t.box(-2, 102, Z - 2, 2, 102, Z + 2, WHITE);
        t.box(-8, 103, Z, 8, 103, Z + 1, STEEL);
        t.box(-8, 106, Z, 8, 106, Z + 1, LIGHT);
        for (int x = Math.max(-8, t.x0); x <= Math.min(8, t.x1); x++) {
            t.box(x, 104, Z, x, 105, Z, x % 4 == 0 ? METAL : GRATE);
            t.set(x, 103 + Math.abs(Math.floorMod(x, 6) - 3), Z + 1, WHITE);
        }
        t.box(0, 103, Z, 0, 108, Z, PIPE);
        t.set(0, 109, Z, AMBER);
        t.set(0, 110, Z, BAR);
        for (int s = -1; s <= 1; s += 2) {
            t.box(s * 8, 103, Z, s * 8, 106, Z, RED);
            int x = s * 14, z = Z + s * 10;
            t.box(x - 1, 97, z - 1, x + 1, 97, z + 1, STEEL);
            t.box(x, 98, z, x, 101, z, PIPE);
            t.box(x - 1, 101, z, x + 1, 101, z, XPIPE);
            t.box(x, 102, z, x, 103 + s, z, BAR);
        }
    }

    // The east meteorology block and west dispatch block are rotated half a turn.
    // u grows away from the tower, v towards the long end of the respective wing.
    private boolean near(int s, int a, int n, int b, int f) {
        return t.near(s * a, Z + s * n, s * b, Z + s * f);
    }

    private void bay(int s, int a, int y, int n, int b, int h, int f, PortBlock block) {
        t.box(s * a, y, Z + s * n, s * b, h, Z + s * f, block);
    }

    private void point(int s, int u, int y, int v, PortBlock block) {
        t.set(s * u, y, Z + s * v, block);
    }

    private void bridge(int s) {
        bay(s, 25, 0, -5, 53, 0, 5, TILE);
        bay(s, 25, 0, -3, 53, 0, 3, SMOOTH);
        bay(s, 25, 6, -5, 53, 6, 5, WHITE);
        bay(s, 25, 6, -4, 53, 6, 4, TILE);
        bay(s, 26, 12, -6, 53, 12, 6, WHITE);
        bay(s, 26, 12, -4, 53, 12, 4, LIGHT);
        for (int k = -1; k <= 1; k += 2) {
            int v = k * 5;
            bay(s, 25, 0, k * 4, 53, 0, k * 4, CYAN);
            bay(s, 25, 5, v, 53, 5, v, STEEL);
            bay(s, 25, 7, v, 53, 7, v, METAL);
            bay(s, 25, 8, v, 53, 9, v, AZURE);
            bay(s, 25, 10, v, 53, 10, v, TINT);
            bay(s, 25, 11, v, 53, 11, v, STEEL);
            bay(s, 26, 13, k * 6, 53, 13, k * 6, METAL);
            for (int u = 29; u <= 49; u += 10) {
                if (!near(s, u - 4, v, u + 4, k * 7)) continue;
                bay(s, u - 1, 1, v, u + 1, 1, k * 6, SLATE);
                bay(s, u, 2, v, u, 4, k * 6, PIPE);
                bay(s, u, 7, v, u, 11, v, STEEL);
                for (int i = 0; i < 4; i++) {
                    bay(s, u - i, 2 + i, v, u - i, 2 + i, k * 6, WHITE);
                    bay(s, u + i, 2 + i, v, u + i, 2 + i, k * 6, WHITE);
                    bay(s, u - i, 7 + i, k * 6, u - i - 1, 7 + i, k * 6, LIGHT);
                    bay(s, u + i, 7 + i, k * 6, u + i + 1, 7 + i, k * 6, LIGHT);
                }
                point(s, u, 5, v, BLUE_LAMP);
            }
        }
    }

    private void wing(int s) {
        int low = Math.max(-34, s > 0 ? t.z0 - Z : Z - t.z1);
        int high = Math.min(62, s > 0 ? t.z1 - Z : Z - t.z0);
        for (int v = low; v <= high; v++) {
            int offset = Math.max(0, Math.abs(v - 14) - 36);
            int left = 54 + offset, right = 98 - offset;
            // Overhanging white rim and a darker inset reveal at both bevelled ends.
            bay(s, left - 2, 12, v, right + 2, 12, v, WHITE);
            if (v == -34 || v == 62) {
                bay(s, left - 2, 13, v, right + 2, 13, v, METAL);
            } else {
                if (Math.abs(v) > 4) point(s, left - 2, 13, v, METAL);
                point(s, right + 2, 13, v, METAL);
            }
            if (v < -32 || v > 60) continue;
            bay(s, left, 12, v, right, 12, v, v % 8 == 0 ? TILE : LIGHT);
            boolean end = v == -32 || v == 60;
            for (int y = 0; y <= 6; y += 6) {
                bay(s, left, y, v, right, y, v, y == 0 ? TILE : SMOOTH);
                bay(s, 73, y, v, 79, y, v, LIGHT);
                point(s, 73, y, v, s > 0 ? CYAN : ICE);
                point(s, 79, y, v, s > 0 ? CYAN : ICE);
                if (end) {
                    int u0 = Math.max(left, s > 0 ? t.x0 : -t.x1);
                    int u1 = Math.min(right, s > 0 ? t.x1 : -t.x0);
                    for (int u = u0; u <= u1; u++) {
                        if (y == 0 && Math.abs(u - 76) <= 3) {
                            point(s, u, 5, v, CYAN);
                        } else {
                            panel(s, u, y, v, (u - 76) % 6 == 0);
                        }
                    }
                } else {
                    boolean rib = Math.floorMod(v, 8) == 4;
                    if (Math.abs(v) >= 5) panel(s, left, y, v, rib);
                    if (Math.abs(v) >= 4 || y == 6) panel(s, right, y, v, rib);
                }
            }
        }
        for (int v = -20; v <= 44; v += 8) {
            if (!near(s, 51, v, 101, v + 7)) continue;
            for (int k = -1; k <= 1; k += 2) {
                int u = 76 + k * 22;
                bay(s, u + k, 1, v, u + k, 7, v, METAL);
                bay(s, u + k, 8, v, u + 2 * k, 11, v, WHITE);
                bay(s, u + 2 * k, 11, v, u + 3 * k, 12, v, LIGHT);
                bay(s, u, 6, v, u + k, 6, v + 7, STEEL);
            }
            for (int y = 5; y <= 11; y += 6) {
                bay(s, 55, y, v, 97, y, v, LIGHT);
                if (Math.floorMod(v, 16) == 4) point(s, 76, y, v, LAMP);
            }
        }
        for (int k = -1; k <= 1; k += 2) {
            int v = 14 + k * 46;
            if (!near(s, 68, v, 84, v + k * 6)) continue;
            bay(s, 68, 6, v, 84, 6, v + k * 4, WHITE);
            bay(s, 71, 6, v + k * 5, 81, 6, v + k * 6, TOP);
            for (int a = 70; a <= 82; a += 12) {
                bay(s, a, 1, v + k * 3, a, 5, v + k * 3, STEEL);
                point(s, a, 5, v + k * 2, LAMP);
            }
        }
        if (near(s, 54, -31, 98, 59)) {
            for (int y = 0; y <= 6; y += 6) {
                lobby(s, y);
                rooms(s, y);
            }
        }
        if (near(s, 61, 4, 68, 11)) wingStairs(s);
        if (near(s, 55, -29, 97, 55)) roof(s);
    }

    private void panel(int s, int u, int y, int v, boolean rib) {
        int wear = weather(s * u, Z + s * v + y);
        if (rib) {
            bay(s, u, y + 1, v, u, y + 5, v, WHITE);
        } else if (y == 0 && (s < 0 && v >= 37 || s > 0 && v >= 16 && v <= 35)) {
            // Opaque bunks and shielded receiver bays have high strip windows.
            point(s, u, 1, v, SLATE);
            bay(s, u, 2, v, u, 3, v, wear < 24 ? LIGHT : WHITE);
            point(s, u, 4, v, s < 0 ? TINT : GRATE);
            point(s, u, 5, v, METAL);
        } else {
            point(s, u, y + 1, v, y == 0 ? SLATE : METAL);
            PortBlock pane = wear < 8 ? GRATE : y == 0 ? TINT : AZURE;
            bay(s, u, y + 2, v, u, y + 3, v, pane);
            point(s, u, y + 4, v, wear < 6 ? MUD : y == 0 ? METAL : TINT);
            point(s, u, y + 5, v, wear < 22 ? LIGHT : WHITE);
        }
    }

    private void wingStairs(int s) {
        // Parallel runs. The long landing at v=11 returns along the central aisle.
        for (int y = 0; y <= 6; y += 6) {
            bay(s, 63, y + 6, 5, 66, y + 6, 10, AIR);
            for (int u = 62; u <= 67; u += 5) {
                bay(s, u, y + 1, 5, u, y + 5, 10, STEEL);
                bay(s, u, y + 2, 5, u, y + 4, 10, TINT);
                bay(s, u, y + 7, 5, u, y + 7, 10, METAL);
            }
            for (int n = 1; n <= 6; n++) {
                bay(s, 63, y + n - 1, 4 + n, 66, y + n - 1, 4 + n, METAL);
                bay(s, 63, y + n, 4 + n, 66, y + n, 4 + n, s == 1 ? UP_S : UP_N);
            }
            bay(s, 63, y + 6, 11, 66, y + 6, 11, CYAN);
        }
        bay(s, 62, 13, 4, 67, 13, 4, METAL);
    }

    private void lobby(int s, int y) {
        if (!near(s, 54, -14, 98, 14)) return;
        bay(s, 54, y, -3, 98, y, 3, SMOOTH);
        for (int k = -1; k <= 1; k += 2) {
            bay(s, 54, y, k * 3, 98, y, k * 3, CYAN);
            for (int u = 70; u <= 82; u += 12) {
                bay(s, u, y + 1, k * 6, u, y + 5, k * 6, METAL);
                point(s, u, y + 4, k * 6, BLUE_LAMP);
            }
        }
        // Flight counters face the bridge. A gap at the back enters the working side.
        bay(s, 58, y + 1, -7, 68, y + 1, -7, STEEL);
        bay(s, 58, y + 2, -7, 68, y + 2, -7, SLAB);
        bay(s, 58, y + 1, -11, 58, y + 2, -8, METAL);
        for (int u = 60; u <= 68; u += 4) {
            point(s, u, y + 2, -7, s > 0 ? AQUA : TINT);
            point(s, u, y + 1, -9, WOOD);
            bay(s, u - 1, y + 1, -13, u + 1, y + 3, -13, METAL);
            point(s, u, y + 3, -13, GRATE);
        }
        for (int v = -12; v <= -7; v += 5) {
            bay(s, 85, y + 1, v, 93, y + 1, v, SLAB);
            bay(s, 85, y + 1, v - 1, 93, y + 1, v - 1, WOOD);
            point(s, 89, y + 1, v, STEEL);
            if (v == -12 && y == 0) bay(s, 91, 1, v, 92, 1, v - 1, AIR);
        }
        if (y == 6 && s < 0) {
            fieldModel(89, y, 10);
        } else if (y == 6) {
            // The weather office kept an orrery. One of the two arcs is incomplete.
            bay(1, 85, 7, 8, 93, 7, 12, STEEL);
            bay(1, 86, 7, 9, 92, 7, 11, TILE);
            for (int k = -1; k <= 1; k += 2) {
                bay(1, 86, 9 + k, 10, 92, 9 + k, 10, METAL);
                point(1, 89 + 4 * k, 9, 10, STEEL);
                bay(1, 86, 9, 10 + k * 2, 91, 9, 10 + k * 2, XPIPE);
                bay(1, 86, 9, 10, 86, 9, 10 + k, METAL);
            }
            point(1, 89, 8, 10, PIPE);
            point(1, 89, 9, 10, SKY);
            point(1, 92, 9, 10, METAL);
            point(1, 92, 9, 11, FROST);
        } else {
            bay(s, 85, 1, 8, 94, 1, 12, GRAY);
            bay(s, 86, 1, 9, 93, 1, 11, LIGHT);
            for (int u = 87; u <= 92; u += 5) {
                bay(s, u, 2, 10, u, 3, 10, PIPE);
                bay(s, u - 1, 4, 10, u + 1, 4, 10, METAL);
            }
            bay(s, 87, 4, 10, 92, 4, 10, XPIPE);
            bay(s, 89, 2, 10, 90, 2, 10, s < 0 ? AZURE : AQUA);
        }
    }

    private void rooms(int s, int y) {
        for (int side = -1; side <= 1; side += 2) {
            int wall = 76 + side * 4;
            int outer = 76 + side * 21;
            if (!near(s, wall, -31, outer, 59)) continue;
            for (int i = 0; i < 3; i++) {
                int n = i == 0 ? -31 : i == 1 ? 16 : 37;
                int f = i == 0 ? -16 : i == 1 ? 35 : 59;
                int c = i == 0 ? -23 : i == 1 ? 25 : 46;
                int divider = i == 0 ? -15 : n - 1;
                if (!near(s, wall, Math.min(n, divider), outer, Math.max(f, divider))) continue;
                bay(s, wall, y + 1, divider, outer, y + 5, divider, LIGHT);
                bay(s, wall, y + 1, n, wall, y + 1, c - 3, STEEL);
                bay(s, wall, y + 1, c + 3, wall, y + 1, f, STEEL);
                bay(s, wall, y + 2, n, wall, y + 3, c - 3, TINT);
                bay(s, wall, y + 2, c + 3, wall, y + 3, f, TINT);
                bay(s, wall, y + 4, n, wall, y + 4, c - 3, LIGHT);
                bay(s, wall, y + 4, c + 3, wall, y + 4, f, LIGHT);
                bay(s, wall, y + 1, c - 3, wall, y + 4, c - 3, METAL);
                bay(s, wall, y + 1, c + 3, wall, y + 4, c + 3, METAL);
                bay(s, wall, y + 5, n, wall, y + 5, f, WHITE);
                int u = 76 + side * 12;
                point(s, u, y + 5, c, LAMP);
                if (s < 0) dispatchRoom(u, y, c, i, side);
                else weatherRoom(u, y, c, i, side);
            }
        }
    }

    private void dispatchRoom(int u, int y, int c, int room, int side) {
        if (room == 0 && y == 0) {
            // Short-stay crew lockers. A few have been stripped to their ribs.
            for (int i = -3; i <= 3; i++) {
                int x = u + i - side;
                bay(-1, x, 1, c + 6, x, 3, c + 6, i == side ? GRATE : i % 2 == 0 ? LIGHT : METAL);
                point(-1, x, 3, c + 6, i == side ? MUD : ICE);
            }
            bay(-1, u - 2, 1, c + 2, u + 2, 1, c + 2, SLAB);
            bay(-1, u - 2, 1, c - 3, u - 1, 1, c - 3, STEEL);
            point(-1, u - 1, 2, c - 3, FROST);
        } else if (room == 1 && y == 0 && side > 0) {
            simulator(u, c);
        } else if (room == 1 && y == 0) {
            // The briefing room faces a dark projection surface.
            bay(-1, u - 5, 1, c - 8, u + 5, 4, c - 8, STEEL);
            bay(-1, u - 4, 2, c - 8, u + 4, 4, c - 8, NIGHT);
            bay(-1, u - 3, 1, c - 6, u - 2, 2, c - 6, METAL);
            for (int row = -3; row <= 6; row += 3) {
                for (int k = -1; k <= 1; k += 2) {
                    int n = row == 6 && k == side ? 3 : 5;
                    bay(-1, u + k * 2, 1, c + row, u + k * n, 1, c + row, SLAB);
                    bay(-1, u + k * 2, 1, c + row + 1, u + k * n, 1, c + row + 1, WOOD);
                }
            }
        } else if (room == 2 && y == 0) {
            for (int v = c - 6; v <= c + 6; v += 6) {
                int a = u + 4 * side;
                bay(-1, a, 1, v - 1, a - side * 6, 3, v - 1, LIGHT);
                for (int k = 1; k <= 3; k += 2) {
                    bay(-1, a, k, v, a - side * 5, k, v + 1, k == 1 ? WOOD : METAL);
                    bay(-1, a, k, v, a, k, v + 1, FROST);
                }
                bay(-1, a, 1, v + 2, a, 3, v + 2, PIPE);
            }
        } else if (room == 1 || (room == 2 && side == 1)) {
            deskRows(-1, u, y, c);
        } else {
            bay(-1, u - 1, y + 1, c - 4, u + 1, y + 1, c + 4, WOOD);
            for (int k = -1; k <= 1; k += 2)
                for (int v = -3; v <= 3; v += 3) point(-1, u + k * 3, y + 1, c + v, SLAB);
            bay(-1, u, y + 2, c - 1, u, y + 2, c + 1, AZURE);
        }
    }

    private void simulator(int u, int c) {
        // Cutaway cockpit. The back is open onto the briefing aisle. The nose
        // and windscreen wrap around two sets of controls and a central gangway.
        bay(-1, u - 5, 0, c - 4, u + 5, 0, c + 6, GRATE);
        bay(-1, u - 3, 0, c - 3, u + 3, 0, c + 6, TILE);
        bay(-1, u - 2, 1, c - 6, u + 2, 2, c - 6, WHITE);
        bay(-1, u - 2, 3, c - 6, u + 2, 4, c - 6, AZURE);
        bay(-1, u, 3, c - 6, u, 4, c - 6, STEEL);
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i <= 2; i++) {
                int a = u + k * (3 + i), v = c - 5 + i;
                bay(-1, a, 1, v - 1, a, 2, v, METAL);
                bay(-1, a, 3, v - 1, a, 4, v, i == 2 ? STEEL : TINT);
            }
            int x = u + k * 5;
            bay(-1, x, 1, c - 2, x, 2, c + 5, LIGHT);
            bay(-1, x, 3, c - 2, x, 4, c + 1, AZURE);
            bay(-1, x, 3, c + 2, x, 4, c + 2, STEEL);
            bay(-1, u + k * 2, 1, c - 3, u + k * 4, 1, c - 3, STEEL);
            bay(-1, u + k * 2, 2, c - 3, u + k * 4, 2, c - 3, k > 0 ? AQUA : NIGHT);
            point(-1, u + k * 3, 1, c, SLAB);
            bay(-1, u + k * 3, 1, c + 1, u + k * 3, 2, c + 1, GRAY);
            bay(-1, u + k * 2, 0, c + 3, u + k * 2, 0, c + 6, CYAN);
        }
    }

    private void deskRows(int s, int u, int y, int c) {
        for (int i = -5; i <= 5; i += 5) {
            int v = c + i;
            bay(s, u - 4, y + 1, v, u + 4, y + 1, v, GRAY);
            for (int k = -3; k <= 3; k += 3) {
                bay(s, u + k, y + 2, v, u + k + 1, y + 2, v, k == i ? BLACK : TINT);
                point(s, u + k, y + 1, v + 2, WOOD);
            }
        }
    }

    private void fieldModel(int u, int y, int c) {
        // Five parallel strips set into a relief table, with a small offset central concourse.
        bay(-1, u - 5, y + 1, c - 3, u + 5, y + 1, c + 3, STEEL);
        for (int i = -2; i <= 2; i++) {
            int a = u - (2 * i + (i < 0 ? -1 : 1));
            bay(-1, a, y + 1, c - 3, a, y + 1, c + 3, LIGHT);
        }
        bay(-1, u + 1, y + 2, c - 1, u, y + 2, c + 1, SLAB);
        point(-1, u, y + 2, c, AZURE);
    }

    private void weatherRoom(int u, int y, int c, int room, int side) {
        if (y == 6 && room == 1) {
            deskRows(1, u, y, c);
        } else if ((y == 0 && room == 1) || (y == 6 && room == 2 && side < 0)) {
            // Once-redundant receiver banks with service aisles between the rows.
            for (int k = -4; k <= 4; k += 4) {
                int a = u + k;
                bay(1, a, y + 1, c - 6, a, y + 4, c - 2, STEEL);
                bay(1, a, y + 1, c + 2, a, y + 4, c + 6, METAL);
                bay(1, a, y + 3, c - 6, a, y + 3, c - 2, GRATE);
                bay(1, a, y + 3, c + 2, a, y + 3, c + 6, ICE);
                bay(1, a, y + 5, c - 6, a, y + 5, c + 6, ZPIPE);
                if (k == 0) bay(1, a, y + 2, c + 2, a, y + 4, c + 3, AIR);
            }
        } else if (room == 0) {
            // Paired calibration benches and vacuum hoods facing the instrument court.
            for (int k = -1; k <= 1; k += 2) {
                int v = c + k * 4;
                bay(1, u - 3, y + 1, v, u + 3, y + 1, v, METAL);
                bay(1, u - 2, y + 2, v, u, y + 3, v, AZURE);
                bay(1, u - 2, y + 4, v, u, y + 4, v, GRATE);
                point(1, u + 2, y + 2, v, STEEL);
            }
        } else {
            for (int k = -4; k <= 4; k += 8) {
                bay(1, u - 2, y + 1, c + k - 2, u + 2, y + 1, c + k + 2, SLATE);
                bay(1, u - 1, y + 2, c + k - 1, u + 1, y + 3, c + k + 1, AQUA);
                point(1, u, y + 2, c + k, PIPE);
                bay(1, u - 1, y + 4, c + k - 1, u + 1, y + 4, c + k + 1, METAL);
                point(1, u, y + 5, c + k, PIPE);
            }
        }
    }

    private void roof(int s) {
        if (s > 0 && near(1, 69, 29, 91, 51)) radome();
        for (int u = 63; u <= 89; u += 26) {
            if (!near(s, u - 4, -23, u + 4, -6)) continue;
            bay(s, u - 3, 13, -21, u + 3, 13, -8, STEEL);
            for (int n = -20; n <= -10; n += 5) {
                bay(s, u - 2, 14, n, u + 2, 14, n + 3, LIGHT);
                bay(s, u - 1, 14, n + 1, u + 1, 14, n + 2, GRATE);
                bay(s, u - 3, 14, n, u - 3, 15, n + 1, PIPE);
            }
            bay(s, u - 3, 16, -20, u - 3, 16, -9, ZPIPE);
            bay(s, u + 3, 13, -23, u + 3, 13, -21, ZPIPE);
            point(s, u + 3, 13, -23, METAL);
        }
        if (s > 0) {
            if (near(1, 56, 15, 68, 45)) {
                for (int u = 58; u <= 66; u += 4) {
                    bay(1, u, 13, 20, u, 13, 43, ZPIPE);
                    bay(1, u, 14, 20, u, 15, 20, PIPE);
                    point(1, u, 13, 43, GRATE);
                }
                bay(1, 58, 16, 20, 66, 16, 20, XPIPE);
            }
        } else {
            // North-facing radiators with one sheared mounting and a displaced panel.
            for (int u = 64; u <= 88; u += 24) {
                if (!near(-1, u - 6, 16, u + 6, 49)) continue;
                for (int v = 18; v <= 45; v += 9) {
                    if (!near(-1, u - 6, v, u + 6, v + 4)) continue;
                    for (int i = 0; i <= 4; i++) {
                        int y = 13 + i / 2;
                        bay(-1, u - 6, y, v + i, u + 6, y, v + i, METAL);
                        if (i == 0 || i == 4) continue;
                        bay(-1, u - 5, y, v + i, u - 1, y, v + i, ICE);
                        bay(-1, u + 1, y, v + i, u + 5, y, v + i, NIGHT);
                    }
                    for (int k = -4; k <= 4; k += 8) {
                        bay(-1, u + k, 13, v + 4, u + k, 14, v + 4, STEEL);
                    }
                }
            }
            bay(-1, 89, 13, 27, 94, 15, 30, AIR);
            bay(-1, 89, 13, 25, 93, 13, 27, GRATE);
            bay(-1, 92, 13, 28, 92, 13, 31, MUD);
        }
    }

    private void radome() {
        int cx = 80, cz = Z + 40;
        for (int x = Math.max(t.x0, cx - 11); x <= Math.min(t.x1, cx + 11); x++) {
            for (int z = Math.max(t.z0, cz - 11); z <= Math.min(t.z1, cz + 11); z++) {
                int u = x - cx, v = z - cz;
                int d = u * u + v * v;
                if (d > 126) continue;
                t.set(x, 12, z, d >= 86 ? STEEL : TILE);
                for (int y = 13; y <= 29; y++) {
                    int h = y - 18;
                    int rr = d + h * h;
                    if (rr < 99 || rr > 126) continue;
                    if (v < 0 && Math.abs(u) <= 2 && y <= 16) continue;
                    // A lost gore exposes the bearing from the eastern apron.
                    if (u > 6 && v >= 0 && v < 6 && h >= 0 && h < 8 - v) continue;
                    int seam = Math.abs(u) + 2 * Math.abs(v) + h;
                    PortBlock b = y == 13 ? STEEL : y == 14 || h == 0 || seam % 9 == 0 ? LIGHT : WHITE;
                    if (h > 0 && u > 5 && v == -1) b = GRATE;
                    t.set(x, y, z, b);
                }
            }
        }
        t.box(cx - 2, 13, cz - 2, cx + 2, 13, cz + 2, STEEL);
        t.box(cx - 1, 14, cz - 1, cx + 1, 16, cz + 1, METAL);
        t.box(cx, 17, cz, cx, 20, cz, PIPE);
        t.box(cx - 5, 20, cz, cx + 5, 20, cz, XPIPE);
        for (int i = -5; i <= 5; i++) {
            int y = 19 + Math.abs(i) / 2;
            t.box(cx + i, y, cz - 1, cx + i, y, cz + 1, i == 0 ? AQUA : GRATE);
        }
        t.set(cx, 24, cz, BLUE_LAMP);
        t.box(cx, 25, cz, cx, 28, cz, PIPE);
    }

    private void trackingDish() {
        int cx = -76, cz = 388;
        court(cx, cz, 23);
        if (!t.near(cx - 16, cz - 16, cx + 16, cz + 16)) return;
        // Canted reflector. The steel annulus, radial ribs and fragment edges share
        // the same height function so loading opposite tiles first cannot split it.
        for (int x = Math.max(t.x0, cx - 16); x <= Math.min(t.x1, cx + 16); x++) {
            for (int z = Math.max(t.z0, cz - 16); z <= Math.min(t.z1, cz + 16); z++) {
                int u = x - cx, v = z - cz;
                int d = u * u + v * v;
                if (d > 250) continue;
                int y = 13 + Math.floorDiv(d + 24 * v + 20, 40);
                boolean rib = u == 0 || v == 0 || Math.abs(u) == Math.abs(v);
                if (!rib && u < -7 && v > 1 && v < -u - 2 && d < 211) continue;
                PortBlock b = d >= 218 ? METAL : rib ? LIGHT : weather(x, z) < 21 ? PALE : WHITE;
                t.set(x, y, z, b);
                if (rib || d >= 218 || v >= 8) t.set(x, y - 1, z, rib ? STEEL : LIGHT);
                if (u == -7 && v > 1 && v < 6) t.set(x, y - 1, z, RUST);
            }
        }
        t.box(cx - 5, 1, cz - 5, cx + 5, 1, cz + 5, SLATE);
        t.box(cx - 4, 2, cz - 4, cx + 4, 3, cz + 4, METAL);
        t.box(cx - 3, 4, cz - 3, cx + 3, 5, cz + 3, STEEL);
        t.box(cx - 6, 6, cz - 2, cx + 6, 6, cz + 2, WHITE);
        for (int s = -1; s <= 1; s += 2) {
            int x = cx + s * 6;
            t.box(x - 1, 4, cz - 1, x + 1, 12, cz + 1, STEEL);
            t.box(x - 1, 11, cz - 2, x + 1, 13, cz + 2, METAL);
            t.box(x, 6, cz, x, 10, cz, PIPE);
            for (int i = 0; i <= 14; i++) {
                int h = 18 + i / 2;
                int a = cx + s * (14 - i);
                int last = Math.max(i - 1, 0);
                t.box(a, 18 + last / 2, cz - last / 3, a, h, cz - i / 3, GRAY);
            }
        }
        for (int i = 0; i <= 18; i++) {
            t.box(cx, 26 - Math.max(0, i - 1) / 10, cz + 14 - i, cx, 26 - i / 10, cz + 14 - i, STEEL);
        }
        t.box(cx - 1, 24, cz - 5, cx + 1, 26, cz - 3, METAL);
        t.set(cx, 23, cz - 4, AQUA);
        t.set(cx, 27, cz - 4, AMBER);
        // Fallen aluminium sheets from the open sector, away from the access walk.
        t.box(cx - 13, 1, cz + 3, cx - 10, 1, cz + 7, GRATE);
        t.box(cx - 14, 1, cz + 5, cx - 12, 1, cz + 8, SLAB);
        t.box(cx - 11, 2, cz + 4, cx - 10, 2, cz + 7, WHITE);
    }

    private void instruments() {
        int cx = 76, cz = 220;
        court(cx, cz, 22);
        // A lunar weather baseline. The unequal booms carry collectors and sun
        // shields. The central sampling lane remains open to the south entrance.
        for (int i = -1; i <= 1; i++) {
            int x = cx + i * 13, z = cz + (i == 0 ? -12 : 7);
            if (!t.near(x - 6, z - 6, x + 6, z + 6)) continue;
            int h = i == 0 ? 19 : i < 0 ? 10 : 6;
            t.pad(x - 3, z - 3, x + 3, z + 3, GRAY);
            t.box(x - 2, 1, z - 2, x + 2, 1, z + 2, METAL);
            t.box(x, 2, z, x, h, z, PIPE);
            for (int k = -1; k <= 1; k += 2) {
                t.box(x + k * 2, 2, z, x + k * 2, 3, z, STEEL);
                t.box(x + k, 3, z, x + k, 5, z, LIGHT);
                t.box(x, h - 2, z, x + k * 4, h - 2, z, XPIPE);
                t.box(x + k * 4, h - 1, z, x + k * 4, h, z, BAR);
                t.set(x + k * 4, h, z, k == 1 ? FROST : AQUA);
            }
            if (i == 0) {
                t.box(x, h - 7, z - 5, x, h - 7, z + 5, ZPIPE);
                t.box(x - 1, h - 6, z - 5, x + 1, h - 6, z - 4, GRATE);
                t.box(x - 1, h - 6, z + 4, x + 1, h - 6, z + 5, WHITE);
                t.set(x, h + 1, z, AMBER);
                t.box(x, h + 2, z, x, h + 4, z, BAR);
            } else {
                t.box(x - 1, h + 1, z - 1, x + 1, h + 1, z + 1, SLAB);
            }
        }
    }

    private void walks() {
        if (t.near(-10, 170, 10, 446)) {
            t.pad(-6, 170, 6, Z, SMOOTH);
            t.pad(-9, Z + 1, 9, 446, SMOOTH);
            for (int s = -1; s <= 1; s += 2) {
                t.pad(s * 4, 170, s * 4, Z, CYAN);
                t.pad(s * 8, Z + 1, s * 8, 446, SKY);
                for (int z = Math.max(170, t.z0); z <= Math.min(446, t.z1); z++) {
                    if (z < Z && z % 16 == 0) t.set(s * 5, 0, z, LAMP);
                    if (z > Z && z % 18 == 0) t.set(s * 7, 0, z, BLUE_LAMP);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            if (t.near(71 * s, 220, 81 * s, 388)) {
                t.pad(s * 71, 220, s * 81, 388, TILE);
                t.pad(s * 73, 220, s * 79, 388, SMOOTH);
                t.pad(s * 72, 220, s * 72, 388, WHITE);
                t.pad(s * 80, 220, s * 80, 388, WHITE);
            }
            if (t.near(s * 93, Z - 13, s * 119, Z + 13)) {
                court(s * 106, Z, 13);
                t.pad(s * 98, Z - 3, s * 114, Z + 3, SMOOTH);
            }
        }
        for (int z = 220; z <= 388; z += 168) {
            if (!t.near(-89, z - 29, 89, z + 29)) continue;
            if (t.near(-81, z - 5, 81, z + 5)) {
                t.pad(-81, z - 5, 81, z + 5, TILE);
                t.pad(-81, z - 3, 81, z + 3, SMOOTH);
                t.pad(-81, z - 4, 81, z - 4, WHITE);
                t.pad(-81, z + 4, 81, z + 4, WHITE);
            }
            if (t.near(-29, z - 29, 29, z + 29)) {
                court(0, z, z == 220 ? 29 : 24);
                if (z == 220) crescent(z);
            }
            for (int s = -1; s <= 1; s += 2) {
                if (s == -1 && z == 220 || s == 1 && z == 388) court(s * 76, z, 13);
                for (int k = -1; k <= 1; k += 2) {
                    int x = s * (z == 220 ? 20 : 16), a = z + k * 12;
                    if (!t.near(x - 3, a - 5, x + 3, a + 5)) continue;
                    t.box(x, 1, a - 4, x, 1, a + 4, STEEL);
                    t.box(x - s, 1, a - 3, x - s, 1, a + 3, SLAB);
                    t.box(x, 2, a - 4, x, 2, a + 4, TOP);
                    t.box(x + s, 1, a, x + s, 5, a, PIPE);
                    t.box(x, 5, a, x - 2 * s, 5, a, METAL);
                    t.set(x - 2 * s, 4, a, weather(x, a) < 48 ? GRATE : LAMP);
                }
            }
        }
    }

    private void court(int cx, int cz, int r) {
        if (!t.near(cx - r, cz - r, cx + r, cz + r)) return;
        for (int x = Math.max(t.x0, cx - r); x <= Math.min(t.x1, cx + r); x++) {
            for (int z = Math.max(t.z0, cz - r); z <= Math.min(t.z1, cz + r); z++) {
                int u = Math.abs(x - cx), v = Math.abs(z - cz);
                int d = u * u + v * v;
                if (d > r * r) continue;
                int axis = Math.min(u, v);
                PortBlock b = axis < 4 ? SMOOTH : TILE;
                if (d > (r - 2) * (r - 2)) b = axis <= 3 ? SMOOTH : SLATE;
                else if (d > (r - 3) * (r - 3)) b = axis == 0 ? BLUE_LAMP : LIGHT;
                else if (d > (r - 6) * (r - 6) && (u == v || axis == 4)) b = WHITE;
                else if (axis == 4) b = CYAN;
                else if (axis > 4 && weather(x, z) < 11) b = ROCK;
                t.set(x, 0, z, b);
            }
        }
    }

    private void crescent(int cz) {
        for (int x = Math.max(t.x0, -13); x <= Math.min(t.x1, 13); x++) {
            for (int z = Math.max(t.z0, cz - 13); z <= Math.min(t.z1, cz + 13); z++) {
                int v = z - cz;
                int d = v * v + x * x;
                if (d > 169) continue;
                PortBlock b = d > 144 ? LIGHT : d > 121 ? STEEL : ICE;
                if (d <= 100 && (x - 5) * (x - 5) + (v + 3) * (v + 3) > 92) b = WHITE;
                if (x == 5 && v == -3) b = BLUE_LAMP;
                t.set(x, 0, z, b);
            }
        }
    }

    private int weather(int x, int z) {
        long a = t.seed ^ (x * 341873128712L) ^ (z * 132897987541L);
        a = (a ^ (a >>> 30)) * 0xbf58476d1ce4e5b9L;
        a = (a ^ (a >>> 27)) * 0x94d049bb133111ebL;
        return (int) (a ^ (a >>> 31)) & 255;
    }
}

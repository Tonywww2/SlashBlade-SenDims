package com.tonywww.slashblade_sendims.client;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Local coordinates, in blocks. The four doors face outwards, with the main gable facing +Z. */
final class MalevolentShrineModel {
    private static final int VOID = 0x0F0913, BARK = 0x3C1E27, LACQUER = 0x87222B,
            GILT = 0xDC9960, ENAMEL = 0xFFEDD0, BONE = 0xDFC59D, SLATE = 0x303045;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int[] SIDES = {-1, 1};

    record Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 normal, int rgb) {}

    // Only two shared meshes, regardless of the number of active domains or lease packets.
    static final Face[] NEAR = new MalevolentShrineModel(true).faces.toArray(Face[]::new);
    static final Face[] FAR = new MalevolentShrineModel(false).faces.toArray(Face[]::new);
    private final List<Face> faces = new ArrayList<>();
    private final boolean detail;
    private int turn;

    private MalevolentShrineModel(boolean detail) {
        this.detail = detail;
        quad(BARK, p(-2.65,.06,-2.65), p(2.65,.06,-2.65), p(2.65,.06,2.65), p(-2.65,.06,2.65));
        quad(VOID, p(-2.69,5.16,-2.69), p(2.69,5.16,-2.69), p(2.69,5.16,2.69), p(-2.69,5.16,2.69));
        for (turn = 0; turn < 4; turn++) {
            eaves();
            doorway();
            pool();
            tree();
            if (turn % 2 == 0) gable();
            skull(2.40, .69, 3.24, .91, .34, -.28, true);
            if (detail) {
                skull(3.97, 5.14, 3.97, .52, Math.PI / 4, 0, false);
                skull(-1.47, .36, 3.48, .61, -.30, .48, true);
                skull(3.92, .32, 3.11, .57, 1.09, -.62, true);
            }
        }
        turn = 0;
        for (int sign : SIDES) horn(sign);
        skull(0, 8.04, 2.73, .84, 0, 0, true);
    }

    private static Vec3 p(double x, double y, double z) { return new Vec3(x, y, z); }

    private Vec3 rotate(Vec3 v) {
        return switch (turn) {
            case 1 -> p(v.z, v.y, -v.x);
            case 2 -> p(-v.x, v.y, -v.z);
            case 3 -> p(-v.z, v.y, v.x);
            default -> v;
        };
    }

    private void quad(int rgb, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        Vec3 normal = c.subtract(a).cross(d.subtract(b)).normalize();
        faces.add(new Face(rotate(a), rotate(b), rotate(c), rotate(d), rotate(normal), rgb));
    }

    private void band(int rgb, Vec3 a, Vec3 b, double height) {
        quad(rgb, a, b, b.add(0, height, 0), a.add(0, height, 0));
    }

    /** Tapered, bent branches and horns. Transport the cross section along the centreline. */
    private record Joint(Vec3 center, double radius) {}
    private static Joint j(double x, double y, double z, double radius) { return new Joint(p(x,y,z), radius); }

    private void sweep(int rgb, int sides, Joint... joints) {
        sweep(new int[]{rgb}, sides, joints);
    }

    private void sweep(int[] colors, int sides, Joint... joints) {
        Vec3[] prev = null;
        Vec3 across = null;
        for (int i = 0; i < joints.length; i++) {
            Vec3 direction = joints[Math.min(i+1, joints.length-1)].center
                    .subtract(joints[Math.max(0, i-1)].center).normalize();
            if (across == null) across = Math.abs(direction.y) < .95 ? UP : p(1, 0, 0);
            Vec3 radial = direction.cross(across).normalize();
            across = radial.cross(direction);
            Vec3[] ring = new Vec3[sides];
            for (int k = 0; k < sides; k++) {
                double angle = k * (Math.PI * 2 / sides);
                ring[k] = joints[i].center.add(across.scale(joints[i].radius * Math.cos(angle)))
                        .add(radial.scale(joints[i].radius * Math.sin(angle)));
            }
            if (prev != null) for (int k = 0; k < sides; k++) {
                int next = (k + 1) % sides;
                quad(colors[(i-1)%colors.length], prev[k], prev[next], ring[next], ring[k]);
            }
            prev = ring;
        }
    }

    // The hip folds up at the corners. All four patches share their edge curves.
    private Vec3 tile(double u, double t) {
        double x = 1.78, z = 2.25;
        double along = turn % 2 == 0 ? x : z, depth = turn % 2 == 0 ? z : x;
        return p(u * (along + (4.18 - along) * t),
                6.47 - 1.53 * t + .71 * t * t + .75 * Math.pow(u, 4) * t * t,
                depth + (4.18 - depth) * t);
    }

    private void eaves() {
        int n = detail ? 18 : 8, rows = detail ? 4 : 2;
        for (int i = 0; i < n; i++) {
            double u = i * 2.0 / n - 1, v = (i+1) * 2.0 / n - 1;
            for (int r = 0; r < rows; r++) {
                double t = (double)r / rows, h = (double)(r+1) / rows;
                Vec3 a = tile(u,t), b = tile(v,t), c = tile(v,h), d = tile(u,h);
                quad(i % 2 == 0 ? SLATE : 0x37374D, a,d,c,b);
                if (detail) quad(0x525068, a.add(0,.023,0), d.add(0,.023,0),
                        d.lerp(c,.13).add(0,.023,0), a.lerp(b,.13).add(0,.023,0));
            }
            Vec3 a = tile(u,1), b = tile(v,1);
            band(0x181420, a.add(0,-.12,0), b.add(0,-.12,0), .125);
            band(GILT, a.add(0,-.16,0), b.add(0,-.16,0), .04);
            band(LACQUER, a.add(0,-.32,0), b.add(0,-.32,0), .16);
            quad(BARK, a.add(0,-.32,0), b.add(0,-.32,0), p(v*2.6,5.15,2.6), p(u*2.6,5.15,2.6));
            if (detail) {
                Vec3 tip = a.lerp(b,.5).add(0,-.29,-.14);
                sweep(i%3 == 0 ? GILT : 0xCB4937, 4, new Joint(p((u+v)*1.29,5.11,2.58),.095), new Joint(tip,.075));
            }
        }
        // Hip ridge, extended beyond the eave into a short finial.
        sweep(0x181323, detail ? 6 : 4, new Joint(tile(1,0),.14), new Joint(tile(1,.48),.14),
                j(4.15,6.42,4.15,.17), j(4.47,6.87,4.47,.012));
        if (detail) {
            sweep(GILT, 5, j(3.97,5.31,3.97,.034), j(3.97,6.12,3.97,.034));
            sweep(0xCA2529, 5, j(3.97,4.39,3.97,.01), j(3.97,4.57,3.97,.095), j(3.97,4.96,3.97,.04));
        }
    }

    private void gable() {
        for (int s : SIDES) {
            for (int i = 0; i < 4; i++) {
                double a = i * .25, b = a + .25;
                Vec3 l = p(s * 2.12 * a, 8.01 - 2.32*a + .82*a*a, 2.59),
                        r = p(s * 2.12 * b, 8.01 - 2.32*b + .82*b*b, 2.59);
                Vec3 u = l.add(0,-.18,-2.59), v = r.add(0,-.18,-2.59);
                quad(SLATE, l,r,v,u);
                band(0xDDB27B, l.add(0,-.10,0), r.add(0,-.10,0), .10);
                band(0x751A29, l.add(0,-.26,0), r.add(0,-.26,0), .16);
                quad(0x2B1220, l.add(0,0,-.32), r.add(0,0,-.32), p(r.x,6.37,2.27), p(l.x,6.37,2.27));
                if (detail) sweep(0x514F68, 4, new Joint(r,.047), new Joint(v,.047));
            }
        }
        sweep(0x261929, 6, j(0,7.81,0,.18), j(0,8.03,2.66,.18), j(0,8.18,2.82,.08));
        // A second, smaller set of jaws fills the triangular gable.
        for (int i = -4; i < 4; i++) {
            double x = i * .25, y = x + .25;
            Vec3 a = p(x, 7.31 - .61*Math.abs(x), 2.47), b = p(y, 7.31 - .61*Math.abs(y), 2.47);
            band(0xCD3A43, a, b, .10);
            quad(VOID, p(x,6.47,2.42), p(y,6.47,2.42), b, a);
            quad(ENAMEL, a, b, b.lerp(a,.44).add(0,-.25,.06), a.lerp(b,.44).add(0,-.25,.06));
        }
        band(LACQUER, p(-1.22,6.45,2.52), p(1.22,6.45,2.52), .12);
    }

    private void horn(int s) {
        int black = 0x281B2D;
        int[] bands = {black, 0x89403A, black, 0x74414A, black, 0x362233, 0xBF7456, 0x412537, black};
        sweep(bands, detail ? 9 : 5, j(s*2.06,5.96,.27,.77), j(s*2.57,6.78,.20,.71),
                j(s*2.74,6.87,.20,.70), j(s*3.52,7.22,.17,.57), j(s*3.63,7.30,.16,.56),
                j(s*4.17,7.91,.11,.40), j(s*4.52,8.67,0,.26), j(s*4.55,8.80,-.02,.24),
                j(s*4.56,9.44,-.16,.13), j(s*4.27,10.38,-.4,.006));
    }

    private void pool() {
        // A shallow pool, local to the foot of the shrine, with broken arcs on its surface.
        int count = detail ? 12 : 6;
        for (int i = 0; i < count; i++) {
            double a = (i/(double)count - .5)*Math.PI/2, b = a+Math.PI/(2*count);
            Vec3 u = p(Math.sin(a),0,Math.cos(a)), v = p(Math.sin(b),0,Math.cos(b));
            Vec3 x = u.scale(5.23+.22*Math.cos(12*a)), y = v.scale(5.23+.22*Math.cos(12*b));
            Vec3 base = p(0,.018,0);
            quad(0x1B0D1A, base.add(u.scale(2)), base.add(x), base.add(y), base.add(v.scale(2)));
            if (detail) {
                double r = i % 3 == 0 ? 4.98 : 4.60;
                Vec3 h = p(0,.026,0);
                quad(i % 3 == 0 ? 0x7E2333 : 0x452037, h.add(u.scale(r)), h.add(u.scale(r+.044)),
                        h.add(v.scale(r+.02)), h.add(v.scale(r-.01)));
            }
        }
    }

    private void doorway() {
        // The enclosure is recessed behind the lips, leaving space for the tongue and roots.
        band(BARK, p(-2.65,.06,2.65), p(2.65,.06,2.65), .70);
        band(0xB7312D, p(-2.74,.61,2.74), p(2.74,.61,2.74), .14);
        band(LACQUER, p(-2.72,4.86,2.72), p(2.72,4.86,2.72), .39);
        band(GILT, p(-2.74,4.99,2.74), p(2.74,4.99,2.74), .056);

        int slices = detail ? 20 : 12;
        band(0xAB1624, p(-.12,2.96,.28), p(.12,2.96,.28), .4);
        // Recessed throat, with a dim red core at the back of each passage.
        double[] radius = detail ? new double[]{.76,.63,.50,.44,.32,.20,.11,.015} : new double[]{.76,.45,.23,.015};
        int[] throat = detail ? new int[]{0x2C0A1C,0x170819,0x34091B,0x1B0718,0x43081E,0x821027,0xDC282E}
                : new int[]{0x1C081A,0x37091E,0x89152B};
        for (int i = 0; i < slices; i++) {
            double a = i * Math.PI * 2 / slices, b = (i+1) * Math.PI * 2 / slices;
            quad(0x301323, frame(a), frame(b), lip(b,1.13,2.37), lip(a,1.13,2.37));
            quad(0x591A2A, lip(a,1.13,2.37), lip(b,1.13,2.37), lip(b,1,2.89), lip(a,1,2.89));
            quad(0xC93143, lip(a,1,2.89), lip(b,1,2.89), lip(b,.90,2.95), lip(a,.90,2.95));
            quad(0x78152B, lip(a,.90,2.95), lip(b,.90,2.95), lip(b,.76,2.38), lip(a,.76,2.38));
            for (int k = 0; k < throat.length; k++) {
                double outer = radius[k], inner = radius[k+1];
                quad(throat[k], fold(a,outer), fold(b,outer), fold(b,inner), fold(a,inner));
            }
        }

        for (int s : SIDES) {
            for (int i = -5; i <= 5; i++) {
                double u = i / 5.7;
                double a = s * Math.acos(u);
                double length = i == -3 || i == 3 ? 1.03 : .51 + .11 * Math.cos(i*2.3);
                tooth(lip(a,.93,2.86), s, u, length * (s < 0 ? .84 : 1));
            }
            if (detail) {
                // Fanged corners directly below the lintel.
                Vec3 corner = p(s*2.04,4.68,2.89);
                sweep(0xA12331,5, new Joint(corner.add(-s*.46,.16,0),.10), new Joint(corner,.22),
                        new Joint(corner.add(s*.16,-.43,0),.11));
                for (int i = 0; i < 3; i++) {
                    Vec3 a = corner.add(-s*i*.18,i*.10,.035);
                    sweep(BONE, 4, new Joint(a,.116), new Joint(a.add(-s*.12,-.40 + i*.05,.11),.007));
                }
            }
        }
        tongue();
    }

    private static Vec3 frame(double angle) {
        double x = Math.cos(angle), y = Math.sin(angle);
        double r = Math.min(2.66 / Math.abs(x), (y < 0 ? 2.34 : 2.4) / Math.abs(y));
        return p(x*r, 2.82+y*r, 2.62);
    }

    private static Vec3 lip(double angle, double size, double z) {
        double u = Math.cos(angle), v = Math.sin(angle);
        return p(2.34 * u * size, 2.82 + 1.97*v*size - .12*size*Math.cos(4*angle), z - .30*size*u*u);
    }

    private static Vec3 fold(double angle, double size) {
        double t = 1-size/.76;
        double r = size*(1 + t*.12*Math.cos(5*angle+t*4));
        return lip(angle + .65*t, r, .30 + 2.08*size/.76).add(0, .34*t, 0);
    }

    private void tooth(Vec3 base, int sign, double u, double length) {
        double w = .19 * (1 - .32 * u*u), lean = -.19 * u;
        Vec3 tip = base.add(lean, -sign*length, .10);
        double t = w * (length > .65 ? .10 : .67);
        Vec3 a = base.add(-w,0,0), b = base.add(w,0,0), c = tip.add(t,0,0), d = tip.add(-t,0,0);
        if (sign > 0) quad(ENAMEL,d,c,b,a);
        else quad(ENAMEL,a,b,c,d);
        if (detail) {
            Vec3 e = a.add(.03,0,-.19), f = b.add(-.03,0,-.19), g = c.add(0,0,-.115), h = d.add(0,0,-.115);
            quad(0xB78B71, a,d,h,e);
            quad(0xE5B991, b,f,g,c);
            quad(BONE, d,c,g,h);
            quad(0x94554A, e,h,g,f);
        }
    }

    private void tongue() {
        // A shallow central groove, two lobes and a rolled tip projecting over the lower teeth.
        double[] y = {2.15,2.31,1.86,1.14,.71,.65};
        double[] z = {1.52,2.96,3.3,3.54,3.66,3.54};
        double[] width = {.63,.85,.79,.62,.43,.15};
        int[] colors = {0xA41D36,0xEC4555,0xD92D4D,0x6E102C};
        Vec3[] prev = null;
        for (int i = 0; i < y.length; i++) {
            Vec3[] row = new Vec3[9];
            for (int k = -4; k <= 4; k++) {
                double x = k / 4.0;
                double height = Math.abs(k)==4 ? -.14 : k==0 ? -.055 : .08 * Math.sin(Math.PI*Math.abs(x));
                row[k+4] = p(x*width[i] + Math.sin(i*1.32)*.08, y[i] + height, z[i] + height);
            }
            if (prev != null) {
                for (int k = 0; k < 8; k++) quad(colors[k<4 ? 3-k : k-4],
                        row[k], row[k+1], prev[k+1], prev[k]);
                quad(0x550E24, prev[0], row[0], row[8], prev[8]);
            }
            prev = row;
        }
    }

    private void tree() {
        int sides = detail ? 8 : 5;
        sweep(BARK, sides, j(2.65,.05,2.6,.73), j(2.55,.9,2.52,.50), j(2.81,2.22,2.34,.40),
                j(2.54,3.64,2.57,.37), j(2.58,4.58,2.58,.45), j(2.55,5.12,2.55,.67));
        for (int s : SIDES) {
            double dx = s < 0 ? 0 : 1, dz = 1 - dx;
            sweep(0x48222C, sides-1, j(2.58,1.44,2.57,.32),
                    j(2.71+.38*dx,.42,2.71+.38*dz,.32), j(2.59+1.34*dx,.04,2.59+1.34*dz,.08));
            sweep(BARK, sides-1, j(2.58,2.11,2.39,.32), j(2.49+.86*dx,2.88,2.50+.86*dz,.23),
                    j(2.56+1.72*dx,3.16,2.55+1.72*dz,.135), j(2.45+2.31*dx,3.91,2.48+2.31*dz,.012));
            if (detail) {
                sweep(0x50202C,5, j(2.49+.86*dx,2.88,2.50+.86*dz,.15),
                        j(2.69+.67*dx,3.60,2.69+.67*dz,.093), j(2.61+1.12*dx,4.14,2.61+1.12*dz,.007));
                sweep(0x271624,4, j(2.56+1.71*dx,3.14,2.56+1.71*dz,.095),
                        j(2.74+2.22*dx,2.96,2.72+2.22*dz,.067), j(2.63+2.93*dx,3.25,2.58+2.93*dz,.007));
            }
        }
        if (detail) {
            sweep(LACQUER, 8, j(2.55,4.52,2.58,.49), j(2.55,4.92,2.56,.64));
            sweep(GILT, 8, j(2.55,4.58,2.58,.54), j(2.55,4.66,2.58,.57));
            sweep(0xB42C32, 5, j(2.86,1.12,2.84,.008), j(3.09,2.1,2.61,.059),
                    j(2.91,2.70,2.65,.01));
        }
    }

    private void skull(double x, double y, double z, double scale, double yaw, double roll, boolean bull) {
        // Sloping cranium, sockets under the brow and a tapered nasal bridge.
        Vec3 right = p(Math.cos(yaw),0,-Math.sin(yaw)).scale(scale);
        Vec3 forward = p(Math.sin(yaw),0,Math.cos(yaw)).scale(scale);
        Vec3 up = UP.scale(scale);
        Vec3 axis = right.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
        Vec3 vertical = up.scale(Math.cos(roll)).subtract(right.scale(Math.sin(roll)));
        Vec3 origin = p(x,y,z);
        Vec3 brow = origin.add(vertical.scale(.24));
        Vec3 bridge = origin.subtract(vertical.scale(.12)).add(forward.scale(.11));
        Vec3 muzzle = origin.subtract(vertical.scale(bull ? .72 : .39)).add(forward.scale(bull ? .38 : .09));
        for (int s : SIDES) {
            Vec3 side = axis.scale(s);
            if (bull) {
                sweep(0x291923, detail ? 6 : 4, new Joint(brow.add(side.scale(.29)),.19*scale),
                        new Joint(brow.add(side.scale(.87)).add(vertical.scale(.19)),.125*scale),
                        new Joint(brow.add(side.scale(1.18)).add(vertical.scale(.63)),.012*scale));
            }
            Vec3 cap = brow.add(vertical.scale(.31)), a = cap.add(side.scale(.28)),
                    b = brow.add(side.scale(.54)), c = bridge.add(side.scale(.40)), d = muzzle.add(side.scale(.17));
            Vec3 f = forward.scale(.32);
            quad(BONE, cap, a, b, brow.add(f));
            quad(0xFFF0CA, brow.add(f), b, c, bridge.add(f));
            quad(BONE, bridge.add(f), c, d, muzzle.add(f.scale(.58)));
            quad(VOID, brow.add(f.scale(.85)).add(side.scale(.21)).subtract(vertical.scale(.065)), b.add(f.scale(.19)),
                    c.add(f.scale(.20)), bridge.add(f.scale(.72)).add(side.scale(.16)).add(vertical.scale(.047)));
            quad(0x431D27, muzzle.add(f.scale(.71)), d.add(f.scale(.24)),
                    muzzle.add(f.scale(.83)).add(vertical.scale(.16)).add(side.scale(.08)), muzzle.add(f.scale(.82)).add(vertical.scale(.11)));
            Vec3 back = origin.subtract(forward.scale(.27));
            quad(0x917563, cap, a, back.add(side.scale(.21)), back);
            quad(0xAC8D71, a, b, c, back.add(side.scale(.21)));
            quad(0x725142, back, back.add(side.scale(.21)), c, d);
            band(ENAMEL, muzzle.add(f.scale(.54)), d, -.10*scale);
        }
    }
}

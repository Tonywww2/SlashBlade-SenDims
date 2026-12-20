package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Only used by the named models during a shadow pass. Never suppress a caster entirely. */
public final class DistantShadow {
    private static final ResourceLocation OPAQUE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/iron_block.png");
    private static final Mesh GATE = ring(24, 2.625f, 3.5f, 0.4375f);
    private static final Mesh SHARD = new Mesh(10);
    private static final Mesh STATUE = new Mesh(60);

    static {
        // A short, tapered crystal in the feeder's own per-slot transform.
        for (int i = 0; i < 5; ++i) {
            double a = i * Math.PI * 0.4, b = (i+1) * Math.PI * 0.4;
            float x = (float)Math.cos(a)*0.24f, y = (float)Math.sin(a)*0.26f;
            float u = (float)Math.cos(b)*0.24f, v = (float)Math.sin(b)*0.26f;
            SHARD.quad(x,y,0, u,v,0, u*.18f,v*.18f,.23f, x*.18f,y*.18f,.23f);
            SHARD.quad(u,v,0, x,y,0, x*.18f,y*.18f,-.23f, u*.18f,v*.18f,-.23f);
        }
        STATUE.box(-.87f,0,-.80f, .87f,.25f,.80f);
        figure(0,.375f);
        figure(.375f,-.172f);
        figure(-.375f,-.172f);
    }

    private static final Mesh TRADER = new Mesh(30);
    private static final Mesh PLATE = new Mesh(6);

    static {
        // Feet are at the origin of the villager renderer. Keep its folded arms and nose.
        TRADER.box(-.23f, 0, -.13f, .23f, .75f, .13f);
        TRADER.box(-.30f, .64f, -.18f, .30f, 1.48f, .18f);
        TRADER.box(-.40f, .94f, -.32f, .40f, 1.25f, -.04f);
        TRADER.box(-.25f, 1.48f, -.25f, .25f, 2.10f, .25f);
        TRADER.box(-.06f, 1.45f, -.37f, .06f, 1.68f, -.23f);
        PLATE.box(-.42f, -.42f, -.03125f, .42f, .42f, .03125f);
    }

    public static void trader(PoseStack pose, MultiBufferSource buffers, int light) {
        TRADER.draw(pose, buffers, light);
    }

    public static boolean isPlate(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        return switch (id.getNamespace()) {
            case "ae2" -> switch (id.getPath()) {
                case "calculation_processor_press", "engineering_processor_press", "logic_processor_press",
                        "silicon_press", "calculation_processor", "engineering_processor", "logic_processor",
                        "printed_calculation_processor", "printed_engineering_processor", "printed_logic_processor",
                        "printed_silicon", "silicon", "spatial_storage_cell_2", "spatial_storage_cell_16",
                        "spatial_storage_cell_128" -> true;
                default -> false;
            };
            case "netmusic" -> id.getPath().equals("music_cd");
            default -> false;
        };
    }

    public static void plate(PoseStack pose, MultiBufferSource buffers, int light) {
        PLATE.draw(pose, buffers, light);
    }

    private DistantShadow() {}

    private static void figure(float x, float z) {
        STATUE.box(x-.24f,.25f,z-.14f, x+.24f,1.05f,z+.14f);
        STATUE.box(x-.39f,.98f,z-.17f, x+.39f,1.69f,z+.17f);
        STATUE.box(x-.25f,1.69f,z-.25f, x+.25f,2.24f,z+.25f);
    }

    public static boolean use(BlockEntity tile) {
        int radius = ClientPerformanceOptions.fullShadowRadius;
        if (radius == 0 || !IrisShadowPass.isActive() || tile.getLevel() == null) return false;
        var mc = Minecraft.getInstance();
        if (tile.getLevel() != mc.level) return false;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        return tile.getBlockPos().distToCenterSqr(eye) > (double)radius * radius;
    }

    public static void gate(PoseStack pose, MultiBufferSource buffers, int light) {
        GATE.draw(pose, buffers, light);
    }

    public static void shard(PoseStack pose, MultiBufferSource buffers, int light) {
        SHARD.draw(pose, buffers, light);
    }

    public static void statue(Direction facing, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        try {
            pose.translate(.5, 0, .5);
            pose.mulPose(Axis.YN.rotationDegrees(facing.toYRot()));
            STATUE.draw(pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }

    // Front, back, outer wall and inner wall. The hole remains open at every angle.
    public static Mesh ring(int segments, float inner, float outer, float depth) {
        Mesh m = new Mesh(4 * segments);
        float z = depth / 2;
        for (int i = 0; i < segments; ++i) {
            double a = i * Math.PI * 2 / segments, b = (i + 1) * Math.PI * 2 / segments;
            float ax = (float)Math.cos(a), ay = (float)Math.sin(a);
            float bx = (float)Math.cos(b), by = (float)Math.sin(b);
            float x = ax*outer, y = ay*outer, u = bx*outer, v = by*outer;
            float j = ax*inner, k = ay*inner, p = bx*inner, q = by*inner;
            m.quad(x,y,z, u,v,z, p,q,z, j,k,z);
            m.quad(u,v,-z, x,y,-z, j,k,-z, p,q,-z);
            m.quad(x,y,-z, u,v,-z, u,v,z, x,y,z);
            m.quad(p,q,-z, j,k,-z, j,k,z, p,q,z);
        }
        return m;
    }

    /** Precompute quad normals and positions once. Poses, buffers and lighting belong to the current pass. */
    public static final class Mesh {
        private final float[] data;
        private int used;

        private Mesh(int quads) { data = new float[quads * 15]; }

        private void quad(float... points) {
            float x = points[3]-points[0], y = points[4]-points[1], z = points[5]-points[2];
            float u = points[6]-points[0], v = points[7]-points[1], w = points[8]-points[2];
            float nx = y*w-z*v, ny = z*u-x*w, nz = x*v-y*u;
            float len = (float)Math.sqrt(nx*nx + ny*ny + nz*nz);
            data[used++] = nx/len;
            data[used++] = ny/len;
            data[used++] = nz/len;
            System.arraycopy(points, 0, data, used, 12);
            used += 12;
        }

        private void box(float x,float y,float z,float u,float v,float w) {
            quad(x,y,w, u,y,w, u,v,w, x,v,w);
            quad(u,y,z, x,y,z, x,v,z, u,v,z);
            quad(x,v,w, u,v,w, u,v,z, x,v,z);
            quad(x,y,z, u,y,z, u,y,w, x,y,w);
            quad(u,y,w, u,y,z, u,v,z, u,v,w);
            quad(x,y,z, x,y,w, x,v,w, x,v,z);
        }

        public void draw(PoseStack stack, MultiBufferSource buffers, int light) {
            var pose = stack.last();
            VertexConsumer out = buffers.getBuffer(RenderType.entitySolid(OPAQUE));
            for (int i = 0; i < used; i += 15) {
                for (int j = 0; j < 4; j++) {
                    int k = i + 3 + 3*j;
                    out.vertex(pose.pose(), data[k], data[k+1], data[k+2])
                            .color(255,255,255,255).uv(j == 1 || j == 2 ? 1 : 0, j >= 2 ? 1 : 0)
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                            .normal(pose.normal(), data[i], data[i+1], data[i+2]).endVertex();
                }
            }
        }
    }
}

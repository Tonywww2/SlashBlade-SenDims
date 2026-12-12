package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import mods.flammpfeil.slashblade.capability.concentrationrank.IConcentrationRank;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 重画拔刀剑的斩击刀光（{@link EntitySlashEffect}）：沿用原来的朝向、横滚、扫动与淡出，
 * 把模糊的环形贴图换成和刀轨迹同材质、同配色的新月：刃口白芯在外缘，主体主色，内侧渐隐，头亮尾暗。
 * 只处理新特效刀砍出来的刀光；带特殊标记色（役满、黄金穿刺）的仍交给原渲染。
 */
public final class BladeSlashCrescent {
    /** 模型单位下的内外半径（原 slash.obj 的环是 54–100）。 */
    private static final float R_IN = 56.0F, R_OUT = 100.0F;
    // 刀光头部在模型平面里的角度与弧长见 BladeVfxVariation（头部约 -50°，往角度增大的方向扫）
    private static final int SEGMENTS = 28;
    private static final float[] BODY_V = {0.0F, 0.5F, 0.82F, 0.94F, 1.0F};
    private static final float[] BODY_A = {0.0F, 0.24F, 0.46F, 0.62F, 0.38F};
    private static final float[] CORE_V = {0.55F, 0.82F, 0.95F, 1.0F};

    private BladeSlashCrescent() {
    }

    /** 画了返回 true（调用方取消原渲染）。 */
    public static boolean render(EntitySlashEffect effect, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (!BladeVfxTable.enabled() || !SenDimsConfig.BLADE_VFX_SLASHES.get()) return false;
        // 颜色的 alpha 字节是标记（役满 0x59、黄金穿刺 0x47）时交给原渲染；拔刀剑自己的颜色 alpha 为 0 或 0xFF
        int marker = effect.getColor() >>> 24;
        if (marker != 0 && marker != 0xFF) return false;
        Entity shooter = effect.getShooter();
        BladeVfxTable.Entry entry = shooter == null ? null : BladeVfxTable.lookup(shooter);
        if (entry == null || !BladeVfxTextures.ensure()) return false;
        // 光影的阴影阶段：新旧刀光都不画，免得刀光投影
        if (VfxShaders.shadowPass()) return true;
        BladeVfxStyle.Palette pal = BladeVfxStyle.Palette.of(entry);

        int lifetime = Math.max(1, effect.getLifetime());
        float time = effect.tickCount + partialTick;
        float progress = Math.min(lifetime, time) / lifetime;
        float remain = Math.min(lifetime, Math.max(0, lifetime - time)) / lifetime;
        float life = 1.0F - (float) Math.pow(remain - 1.0F, 4);
        float rank = effect.getRankCode().level < IConcentrationRank.ConcentrationRanks.C.level ? 0.75F : 1.0F;
        if (life <= 0.01F) return true;

        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, effect.yRotO, effect.getYRot()) - 90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, effect.xRotO, effect.getXRot())));
            pose.mulPose(Axis.XP.rotationDegrees(effect.getRotationRoll()));
            pose.mulPose(Axis.YP.rotationDegrees(effect.getRotationOffset() - 135.0F * progress));
            float s = 1.2F * effect.getBaseSize() * Mth.lerp(progress, 0.03F, 0.035F);
            pose.scale(s, s, s);
            draw(pose.last().pose(), pose.last().normal(), pal, progress, life * rank, buffers,
                    (float) (Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime() % 64) / 64.0F);
        } finally {
            pose.popPose();
        }
        return true;
    }

    // 每次绘制复用的数组（只在渲染线程用）
    private static final float[] COS = new float[SEGMENTS + 1], SIN = new float[SEGMENTS + 1];
    private static final float[] ALONG = new float[SEGMENTS + 1], U = new float[SEGMENTS + 1];
    private static final int[] BODY_C = new int[BODY_V.length], CORE_C = new int[CORE_V.length];

    private static void draw(Matrix4f m, Matrix3f n, BladeVfxStyle.Palette pal, float progress, float life,
            MultiBufferSource buffers, float scroll) {
        boolean dark = pal.style().darkBody;
        float intensity = SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue() * life;
        // 刀光先快速展开，再从尾部往头部收
        float grow = smooth(progress / 0.22F);
        float head = pal.var().crescentHead();
        float span = pal.var().crescentSpan() * (0.25F + 0.75F * grow);
        float tailCut = smooth((progress - 0.45F) / 0.55F);
        int prim = pal.style() == BladeVfxStyle.PRISM ? BladeVfxStyle.hue(scroll) : pal.primary();
        float bodyK = pal.var().bodyAlpha();
        float uScale = pal.var().uScale();
        // 弧上各点的角度、亮度、贴图坐标和各层颜色每次只算一遍
        for (int i = 0; i <= SEGMENTS; i++) {
            float sI = i / (float) SEGMENTS;
            float t = (float) Math.toRadians(head - span * sI);
            COS[i] = Mth.cos(t);
            SIN[i] = Mth.sin(t);
            ALONG[i] = along(sI, tailCut);
            U[i] = sI * uScale + scroll;
        }
        for (int b = 0; b < BODY_V.length; b++) BODY_C[b] = bodyColor(b, dark, prim, pal);
        for (int b = 0; b < CORE_V.length; b++) CORE_C[b] = coreColor(b, dark, prim, pal);
        float darkK = dark ? 1.2F : 1.0F;
        // 两遍：先半透明主体，再加色白芯（每把刀贴图不同，不能交错写同一个缓冲）
        VertexConsumer body = buffers.getBuffer(BladeVfxTextures.trailBody(pal));
        for (int i = 0; i < SEGMENTS; i++) {
            float f0 = ALONG[i] * bodyK, f1 = ALONG[i + 1] * bodyK;
            if (f0 + f1 < 0.004F) continue;
            float c0 = COS[i], z0 = SIN[i], c1 = COS[i + 1], z1 = SIN[i + 1];
            float u0 = U[i], u1 = U[i + 1];
            for (int b = 0; b < BODY_V.length - 1; b++) {
                float va = BODY_V[b], vb = BODY_V[b + 1];
                float ra = Mth.lerp(va, R_IN, R_OUT), rb = Mth.lerp(vb, R_IN, R_OUT);
                int ca = BODY_C[b], cb = BODY_C[b + 1];
                float aa = BODY_A[b] * darkK * life, ab = BODY_A[b + 1] * darkK * life;
                if ((aa + ab) * (f0 + f1) < 0.004F) continue;
                VfxDraw.alpha(body, m, n, c0 * ra, 0, z0 * ra, u0, va, ca, aa * f0);
                VfxDraw.alpha(body, m, n, c1 * ra, 0, z1 * ra, u1, va, ca, aa * f1);
                VfxDraw.alpha(body, m, n, c1 * rb, 0, z1 * rb, u1, vb, cb, ab * f1);
                VfxDraw.alpha(body, m, n, c0 * rb, 0, z0 * rb, u0, vb, cb, ab * f0);
            }
        }
        VertexConsumer core = buffers.getBuffer(BladeVfxTextures.trailCore(pal));
        intensity *= pal.var().coreBoost();
        for (int i = 0; i < SEGMENTS; i++) {
            float f0 = ALONG[i], f1 = ALONG[i + 1];
            if (f0 + f1 < 0.004F) continue;
            float c0 = COS[i], z0 = SIN[i], c1 = COS[i + 1], z1 = SIN[i + 1];
            float u0 = U[i], u1 = U[i + 1];
            float k0 = intensity * f0 * (i < SEGMENTS * 0.12F ? 1.3F : 1.0F);
            float k1 = intensity * f1 * (i + 1 < SEGMENTS * 0.12F ? 1.3F : 1.0F);
            for (int b = 0; b < CORE_V.length - 1; b++) {
                int ca = CORE_C[b], cb = CORE_C[b + 1];
                if ((ca | cb) == 0) continue;
                float va = CORE_V[b], vb = CORE_V[b + 1];
                float ra = Mth.lerp(va, R_IN, R_OUT), rb = Mth.lerp(vb, R_IN, R_OUT);
                VfxDraw.add(core, m, n, c0 * ra, 0, z0 * ra, u0, va, ca, k0);
                VfxDraw.add(core, m, n, c1 * ra, 0, z1 * ra, u1, va, ca, k1);
                VfxDraw.add(core, m, n, c1 * rb, 0, z1 * rb, u1, vb, cb, k1);
                VfxDraw.add(core, m, n, c0 * rb, 0, z0 * rb, u0, vb, cb, k0);
                VfxDraw.add(core, m, n, c0 * rb, 0, z0 * rb, u0, vb, cb, k0);
                VfxDraw.add(core, m, n, c1 * rb, 0, z1 * rb, u1, vb, cb, k1);
                VfxDraw.add(core, m, n, c1 * ra, 0, z1 * ra, u1, va, ca, k1);
                VfxDraw.add(core, m, n, c0 * ra, 0, z0 * ra, u0, va, ca, k0);
            }
        }
    }

    /** 沿弧的亮度：头部软起、往尾部渐暗；收尾阶段尾部先消失。 */
    private static float along(float s, float tailCut) {
        float head = smooth(s / 0.05F);
        float tail = (float) Math.pow(1.0F - s, 1.3);
        float cut = 1.0F - smooth((s - (1.0F - tailCut)) / 0.15F + 1.0F);
        return head * tail * (tailCut <= 0 ? 1.0F : Math.max(0, cut));
    }

    private static int bodyColor(int stop, boolean dark, int primary, BladeVfxStyle.Palette pal) {
        int s = pal.secondary();
        if (dark) {
            return switch (stop) {
                case 0, 1 -> s;
                case 2 -> BladeVfxStyle.mix(s, primary, 0.35F);
                default -> primary;
            };
        }
        return switch (stop) {
            case 0 -> s;
            case 1 -> BladeVfxStyle.mix(s, primary, 0.6F);
            case 2 -> primary;
            case 3 -> BladeVfxStyle.mix(primary, 0xFFFFFF, 0.45F);
            default -> s;
        };
    }

    private static int coreColor(int stop, boolean dark, int primary, BladeVfxStyle.Palette pal) {
        return switch (stop) {
            case 0 -> 0;
            case 1 -> BladeVfxStyle.scale(primary, dark ? 0.15F : 0.3F);
            case 2 -> dark ? BladeVfxStyle.scale(pal.core(), 0.8F) : pal.core();
            default -> BladeVfxStyle.scale(primary, 0.4F);
        };
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}

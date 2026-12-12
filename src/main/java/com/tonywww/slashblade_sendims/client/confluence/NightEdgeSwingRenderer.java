package com.tonywww.slashblade_sendims.client.confluence;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.compat.confluence.NightEdgeSwing;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * 特供模组放出的永夜刃环斩的渲染（环的位置见 NightEdgeSwing）。拖尾用 Confluence 自己的绘制方法，画两道：
 * 一道沿环面，一道绕视线轴再转 22° 并缩小到 0.85，两道交叉成 X。
 */
public final class NightEdgeSwingRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String RENDERER_CLASS = "org.confluence.mod.client.renderer.entity.projectile.sword.SwordProjectileRenderer";
    private static final float CROSS_ANGLE = 22.0F;
    private static final float CROSS_SCALE = 0.85F;
    private static Method trail;
    private static boolean disabled;

    private NightEdgeSwingRenderer() {
    }

    /** 画完返回 true，由调用方取消 Confluence 原来的渲染；不是特供模组放出的环或出错时返回 false。 */
    public static boolean render(Entity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (disabled || NightEdgeSwing.roll(entity) == null) return false;
        if (!(entity instanceof Projectile projectile) || !(projectile.getOwner() instanceof LivingEntity owner)) return false;
        Method method = trailMethod();
        if (method == null) return false;
        Vec3 relative = new Vec3(
                Mth.lerp(partialTick, entity.xo - owner.xo, entity.getX() - owner.getX()),
                Mth.lerp(partialTick, entity.yo - owner.yo, entity.getY() - owner.getY()),
                Mth.lerp(partialTick, entity.zo - owner.zo, entity.getZ() - owner.getZ()));
        Vec3 forward = Vec3.directionFromRotation(
                Mth.lerp(partialTick, owner.xRotO, owner.getXRot()),
                Mth.lerp(partialTick, owner.yRotO, owner.getYRot()));
        Vec3 center = NightEdgeSwing.center(owner, forward).subtract(relative);
        try {
            method.invoke(null, entity, relative, partialTick, poseStack, buffers, light);
            poseStack.pushPose();
            try {
                poseStack.translate(center.x, center.y, center.z);
                poseStack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(CROSS_ANGLE),
                        (float) forward.x, (float) forward.y, (float) forward.z));
                poseStack.scale(CROSS_SCALE, CROSS_SCALE, CROSS_SCALE);
                poseStack.translate(-center.x, -center.y, -center.z);
                method.invoke(null, entity, relative, partialTick, poseStack, buffers, light);
            } finally {
                poseStack.popPose();
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disabled = true;
            LOGGER.warn("[SenDims] Night's Edge swing rendering failed, Confluence's renderer is used", exception);
            return false;
        }
    }

    private static Method trailMethod() {
        if (trail != null) return trail;
        try {
            for (Method method : Class.forName(RENDERER_CLASS).getDeclaredMethods()) {
                if (method.getName().equals("renderNightEdgeTrail") && method.getParameterCount() == 6) {
                    method.setAccessible(true);
                    trail = method;
                    return method;
                }
            }
            throw new NoSuchMethodException(RENDERER_CLASS + "#renderNightEdgeTrail");
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disabled = true;
            LOGGER.warn("[SenDims] Night's Edge swing rendering failed, Confluence's renderer is used", exception);
            return null;
        }
    }
}

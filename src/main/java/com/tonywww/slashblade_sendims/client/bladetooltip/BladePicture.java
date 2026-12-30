package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.SlashBladeTEISR;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.item.SwordType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 横放的刀和刀鞘，刀柄朝左；和手里拿的用同一个模型、贴图和替换规则。 */
final class BladePicture {
    /** 占的范围，单位是模型坐标，y 向上。 */
    record Box(float left, float bottom, float right, float top) {
        float width() {
            return right - left;
        }

        float height() {
            return top - bottom;
        }

        private boolean empty() {
            return !(left < right && bottom < top);
        }

        private Box lowered(float distance) {
            return new Box(left, bottom - distance, right, top - distance);
        }

        private Box with(Box other) {
            return new Box(Math.min(left, other.left), Math.min(bottom, other.bottom),
                    Math.max(right, other.right), Math.max(top, other.top));
        }
    }

    /** 刀鞘比刀低多少、靠后多少。 */
    private static final float DROP = 18, BEHIND = 20;
    /** 量过的范围；模型重新加载后旧的自动丢掉。 */
    private static final Map<WavefrontObject, Map<String, Box>> BOXES = new WeakHashMap<>();

    private final ItemStack stack;
    private final WavefrontObject model;
    private final ResourceLocation texture;
    private final String part;
    private final boolean sheath;
    /** 刀本身的范围，和加上刀鞘以后的范围。 */
    final Box blade, whole;

    private BladePicture(BladeInfo info, SlashBladeTEISR renderer) {
        stack = info.stack;
        model = BladeModelManager.getInstance()
                .getModel(info.state.getModel().orElseGet(() -> renderer.stackDefaultModel(stack)));
        texture = info.state.getTexture().orElseGet(() -> renderer.stackDefaultTexture(stack));
        part = info.broken ? "blade_damaged" : "blade";
        blade = measure(part);
        Box cover = info.types.contains(SwordType.NOSCABBARD) ? null : measure("sheath").lowered(DROP);
        sheath = cover != null && !cover.empty();
        whole = sheath ? blade.with(cover) : blade;
    }

    /** 不用刀的模型显示时为空，例如开了简化渲染。 */
    @Nullable
    static BladePicture of(BladeInfo info) {
        if (SimplifiedBladeRendering.enabled() || !(IClientItemExtensions.of(info.stack).getCustomRenderer()
                instanceof SlashBladeTEISR renderer)) return null;
        BladePicture picture = new BladePicture(info, renderer);
        return picture.blade.empty() ? null : picture;
    }

    /** 把部件画到只记顶点的缓冲里，量出范围；换模型的事件照常触发。 */
    private Box measure(String target) {
        String key = target + ' ' + stack.getDescriptionId() + ' ' + texture;
        return BOXES.computeIfAbsent(model, any -> new HashMap<>()).computeIfAbsent(key, any -> {
            Ruler ruler = new Ruler();
            render(target, new PoseStack(), type -> ruler);
            return new Box(ruler.left, ruler.bottom, ruler.right, ruler.top);
        });
    }

    private void render(String target, PoseStack pose, MultiBufferSource buffers) {
        pose.mulPose(Axis.YP.rotationDegrees(180));
        BladeRenderState.renderOverrided(stack, model, target, texture, pose, buffers, LightTexture.FULL_BRIGHT);
        BladeRenderState.renderOverridedLuminous(stack, model, target + "_luminous", texture, pose, buffers,
                LightTexture.FULL_BRIGHT);
    }

    /** x、y 是模型原点在界面上的位置。 */
    void draw(GuiGraphics g, float x, float y, float scale) {
        PoseStack pose = g.pose();
        g.flush();
        Lighting.setupForFlatItems();
        pose.pushPose();
        pose.translate(x, y, 50);
        pose.mulPoseMatrix(new Matrix4f().scaling(1, -1, 1));
        pose.scale(scale, scale, scale);
        if (sheath) {
            pose.pushPose();
            pose.translate(0, -DROP, -BEHIND);
            render("sheath", pose, g.bufferSource());
            pose.popPose();
        }
        render(part, pose, g.bufferSource());
        pose.popPose();
        g.flush();
        Lighting.setupFor3DItems();
    }

    /** 只记录顶点的范围。 */
    private static final class Ruler implements VertexConsumer {
        private float left = Float.MAX_VALUE, bottom = Float.MAX_VALUE;
        private float right = -Float.MAX_VALUE, top = -Float.MAX_VALUE;

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            left = Math.min(left, (float) x);
            right = Math.max(right, (float) x);
            bottom = Math.min(bottom, (float) y);
            top = Math.max(top, (float) y);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {}

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {}

        @Override
        public void unsetDefaultColor() {}
    }
}

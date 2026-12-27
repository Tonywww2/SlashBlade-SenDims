package com.tonywww.slashblade_sendims.client.astral;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.config.SenDimsConfig.AstralMedalMode;
import com.tonywww.slashblade_sendims.items.AstralMedal;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Capture the animated torso, not the camera-facing player origin. No server-side cosmetic ticks. */
public final class AstralMedalRenderer implements ICurioRenderer {
    private static final ResourceLocation RUNE = ResourceLocation.fromNamespaceAndPath("elder_bosses", "great_rune_arc");
    private static final RenderType FULL = RenderType.entityTranslucentEmissive(SenDims.prefix("textures/effect/astral_medal.png"), false);
    private static final RenderType RIM = RenderType.entityTranslucentEmissive(SenDims.prefix("textures/effect/astral_medal_rim.png"), false);

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack poses,
            RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float swing, float amplitude,
            float partial, float age, float yaw, float pitch) {
        LivingEntity owner = slot.entity();
        if (slot.cosmetic() || !slot.visible() || slot.index() != 0 || !AstralMedal.SLOT.equals(slot.identifier())
                || owner.isInvisible() || owner.isSpectator() || IrisShadowPass.isActive()) return;
        AstralMedalMode mode = SenDimsConfig.ASTRAL_MEDAL_MODE.get();
        if (mode == AstralMedalMode.OFF) return;
        Minecraft mc = Minecraft.getInstance();
        boolean world = AstralWorldPass.inWorld();
        double distance = 0;
        if (world) {
            if (owner == mc.getCameraEntity() && !mc.gameRenderer.getMainCamera().isDetached()) return;
            distance = mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(owner.position());
            if (distance >= 48 * 48) return;
        }
        int runes = visibleRunes(owner);
        float size = size(runes);
        poses.pushPose();
        try {
            if (parent.getModel() instanceof HumanoidModel<?> human) human.body.translateAndRotate(poses);
            poses.translate(0, -.08, runes == 0 ? .545 : .617);
            if (world && AstralWorldPass.ready()) {
                Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
                AstralWorldPass.capture(owner.getId(), view, size, runes > 0, (float) Math.sqrt(distance),
                        mode == AstralMedalMode.REDUCED);
            } else {
                // GUI previews and shader reload fallback use an ordinary entity texture and the caller's batch.
                var sink = buffers.getBuffer(runes == 0 ? FULL : RIM);
                float r = size * 1.16F;
                vertex(sink, poses.last(), -r, -r, 0, 0);
                vertex(sink, poses.last(), -r,  r, 0, 1);
                vertex(sink, poses.last(),  r,  r, 1, 1);
                vertex(sink, poses.last(),  r, -r, 1, 0);
            }
        } finally {
            poses.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v) {
        out.vertex(pose.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 0, 1).endVertex();
    }

    private static float size(int runes) {
        return runes == 0 ? .90F : 1.19F + .19F * (runes - 1);
    }

    // YSM and other replacement renderers can skip every vanilla player layer. Use the
    // synced Curios slot directly only when the animated torso wasn't captured this frame.
    static void fallback(Player player, Vec3 camera, Matrix4f view, float partial, AstralMedalMode mode) {
        if (player.isSpectator() || player.isInvisible() || player.isSleeping() || player.isRemoved()) return;
        double d2 = player.distanceToSqr(camera.x, camera.y, camera.z);
        if (d2 >= 48 * 48) return;
        var inventory = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        if (inventory == null) return;
        var slot = inventory.getStacksHandler(AstralMedal.SLOT).orElse(null);
        if (slot == null || slot.getStacks().getSlots() == 0 || slot.getRenders().isEmpty()
                || !slot.getRenders().get(0) || !slot.getStacks().getStackInSlot(0).is(SBSDItems.ASTRAL_MEDAL.get())) return;
        int runes = visibleRunes(player);
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        float pitch = player.isSwimming() || player.isFallFlying() ? 90 + player.getViewXRot(partial)
                : player.isCrouching() ? 24 : 0;
        float height = player.getBbHeight() * .72F;
        Matrix4f anchor = new Matrix4f(view)
                .translate((float) (Mth.lerp(partial, player.xOld, player.getX()) - camera.x),
                        (float) (Mth.lerp(partial, player.yOld, player.getY()) - camera.y) + height,
                        (float) (Mth.lerp(partial, player.zOld, player.getZ()) - camera.z))
                .rotateY((180 - yaw) * Mth.DEG_TO_RAD).rotateX(-pitch * Mth.DEG_TO_RAD)
                .translate(0, 0, runes == 0 ? .545F : .617F).scale(1, -1, 1);
        AstralWorldPass.capture(player.getId(), anchor, size(runes), runes > 0, (float) Math.sqrt(d2),
                mode == AstralMedalMode.REDUCED);
    }

    private static int visibleRunes(LivingEntity owner) {
        var inventory = CuriosApi.getCuriosInventory(owner).resolve().orElse(null);
        if (inventory == null) return 0;
        var handler = inventory.getStacksHandler("great_rune").orElse(null);
        if (handler == null || handler.getStacks().getSlots() < 1
                || handler.getRenders().isEmpty() || !handler.getRenders().get(0)) return 0;
        ItemStack rune = handler.getStacks().getStackInSlot(0);
        if (rune.isEmpty() || !RUNE.equals(ForgeRegistries.ITEMS.getKey(rune.getItem()))) return 0;
        var data = rune.getTagElement("ElderBossesRuneArc");
        return data == null ? 0 : Math.min(4, data.getList("ActiveRunes", Tag.TAG_STRING).size());
    }
}

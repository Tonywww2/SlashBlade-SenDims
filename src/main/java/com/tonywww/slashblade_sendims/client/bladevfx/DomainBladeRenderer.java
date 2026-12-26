package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import com.tonywww.slashblade_sendims.client.SukunaVisualClient;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.UnlimitedVoidVisuals;
import com.tonywww.slashblade_sendims.sa.SukunaArts;
import com.tonywww.slashblade_sendims.sa.UnlimitedVoid;
import com.tonywww.slashblade_sendims.se.NamelessSeries;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.event.client.RenderOverrideEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 刀装具直接用原生 OBJ 的实体层和发光层，跟随施术者的领域时钟。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class DomainBladeRenderer {
    private static final ResourceLocation LIMITLESS = SenDims.prefix("model/limitless/limitless.png");
    private static final ResourceLocation MIZUSHI = SenDims.prefix("model/sukuna/mizushi.png");
    private static final String[] EMBERS = {"shrine_embers_0", "shrine_embers_1", "shrine_embers_2"};

    private DomainBladeRenderer() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void render(RenderOverrideEvent event) {
        ResourceLocation texture = event.getTexture();
        boolean voidBlade = LIMITLESS.equals(texture);
        if (!voidBlade && !MIZUSHI.equals(texture)) return;
        String part = event.getTarget();
        boolean lit = "blade_luminous".equals(part) || "blade_damaged_luminous".equals(part);
        if (!lit && !"blade".equals(part) && !"blade_damaged".equals(part)) return;
        if (SimplifiedBladeRendering.enabled() || event.getModel() == null) return;

        // A blade on a stand or used as a skin still needs the closed hardware.
        float age = part.contains("damaged") ? -1 : age(event, voidBlade);
        if (voidBlade && lit && age < 0) return;
        // Use the exact material of the parent pass. Direct tessellation avoids
        // re-entering RenderOverrideEvent or resetting SlashBlade's global tint/UVs.
        var material = event.getGetRenderType().apply(texture);
        draw(event, event.getBuffer().getBuffer(material), voidBlade, lit, age);
        if (!lit && event.isEnableEffect() && event.getStack().hasFoil())
            draw(event, event.getBuffer().getBuffer(BladeRenderState.SLASHBLADE_GLINT), voidBlade, false, age);
    }

    private static float age(RenderOverrideEvent event, boolean voidBlade) {
        var holder = BladeTrailClient.currentHolder(event.getStack());
        if (holder == null) return -1;
        float age = voidBlade
                ? UnlimitedVoidVisuals.bladeAge(holder.getUUID(), holder.getBoundingBox().getCenter())
                : SukunaVisualClient.bladeAge(holder.getUUID());
        if (age < 0) return -1;
        var state = NamelessSeries.getBladeState(holder);
        var art = voidBlade ? UnlimitedVoid.ID : SukunaArts.ID;
        return state != null && !state.isBroken() && !state.isSealed() && art.equals(state.getSlashArtsKey())
                ? age : -1;
    }

    private static void draw(RenderOverrideEvent e, VertexConsumer buffer, boolean voidBlade, boolean lit, float age) {
        if (voidBlade) {
            // Six ticks to open. Start closing only on the server-confirmed collapse.
            float open = smooth(age / 6F) * (1 - smooth((age - UnlimitedVoid.DURATION) / 7F));
            if (lit) {
                float glow = smooth((open - .42F) / .50F);
                if (glow > 0) {
                    float pulse = 1 - smooth((age % UnlimitedVoid.INTERVAL) / 5F);
                    part(e, buffer, "void_eye_luminous", glow * (.73F + .27F * pulse));
                }
            } else {
                veil(e, buffer, "void_veil_upper", -1, open);
                veil(e, buffer, "void_veil_lower", 1, open);
            }
        } else {
            // One 45-degree detent per cut. The wheel is eightfold symmetric,
            // so a full step lands exactly on its resting silhouette.
            boolean active = age >= 0 && age < SukunaArts.DURATION;
            float phase = active ? age % SukunaArts.INTERVAL : 0;
            float step = active ? Mth.floor(age / SukunaArts.INTERVAL) + smooth(phase / 7.5F) : 0;
            float pulse = active ? 1 - smooth(phase / 7.5F) : 0;
            PoseStack pose = e.getPoseStack();
            pose.pushPose();
            try {
                if (active) pose.mulPose(Axis.XP.rotationDegrees(45 * step));
                if (lit) part(e, buffer, "shrine_wheel_luminous", .68F + .32F * pulse);
                else part(e, buffer, "shrine_wheel", 1);
            } finally {
                pose.popPose();
            }
            if (lit && active) {
                float fade = smooth((SukunaArts.DURATION - age) / 6F);
                for (int i = 0; i < EMBERS.length; ++i) {
                    float ignition = smooth((age - 2 * i) / 3F);
                    float wave = 1 - smooth(((phase + SukunaArts.INTERVAL - 2 * i) % SukunaArts.INTERVAL) / 6F);
                    part(e, buffer, EMBERS[i], ignition * fade * (.46F + .54F * wave));
                }
            }
        }
    }

    private static void veil(RenderOverrideEvent e, VertexConsumer buffer, String group, int side, float t) {
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        try {
            // Local X points towards the pommel. Fold both sides of the cloth
            // into the rim around the iris at (-33, 2.4, 0).
            pose.translate(-33 + side * 6.35F * t, 2.4F, 0);
            pose.scale(1 - .76F * t, 1 - .46F * t, 1 - .24F * t * t);
            pose.translate(33, -2.4F, 0);
            part(e, buffer, group, 1);
        } finally {
            pose.popPose();
        }
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0F, 1F);
        return t * t * (3 - 2 * t);
    }

    private static void part(RenderOverrideEvent e, VertexConsumer buffer, String group, float intensity) {
        int light = Math.round(255 * intensity);
        if (light <= 0) return;
        e.getModel().tessellateOnly(buffer, e.getPoseStack(), e.getPackedLightIn(),
                0xFF000000 | light * 0x010101, group);
    }
}

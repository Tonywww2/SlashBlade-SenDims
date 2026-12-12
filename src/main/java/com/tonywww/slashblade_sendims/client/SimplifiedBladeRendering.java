package com.tonywww.slashblade_sendims.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.ClientPerformanceOptions;
import com.tonywww.slashblade_sendims.config.ClientPerformanceConfig.SlashBladeVisualMode;
import mods.flammpfeil.slashblade.item.BladeStandItem;
import mods.flammpfeil.slashblade.item.ItemProudSoul;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SimplifiedBladeRendering {
    private static final ResourceLocation BLADE_ICON = ResourceLocation.fromNamespaceAndPath(SenDims.MOD_ID, "item/simplified_iron_sword");
    private static final ResourceLocation LEGACY_SOUL = ResourceLocation.fromNamespaceAndPath(SenDims.MOD_ID, "item/legacy_proudsoul");
    private static final ResourceLocation LEGACY_TINY_SOUL = ResourceLocation.fromNamespaceAndPath(SenDims.MOD_ID, "item/legacy_proudsoul_tiny");

    private SimplifiedBladeRendering() {}

    public static boolean enabled() {
        return ClientPerformanceOptions.slashbladeVisualMode != SlashBladeVisualMode.OFF;
    }

    public static boolean namesOnly() {
        return ClientPerformanceOptions.slashbladeVisualMode == SlashBladeVisualMode.NAME_ONLY;
    }

    public static boolean isBlade(ItemStack stack) {
        return stack.getItem() instanceof ItemSlashBlade;
    }

    public static BakedModel replacementModel(ItemStack stack) {
        if (!enabled()) return null;
        Item item = stack.getItem();
        Minecraft minecraft = Minecraft.getInstance();
        if (item instanceof ItemSlashBlade || item instanceof BladeStandItem) {
            return minecraft.getModelManager().getModel(BLADE_ICON);
        }
        if (item instanceof ItemProudSoul) {
            return minecraft.getModelManager().getModel(stack.is(SlashBladeItems.PROUDSOUL_TINY.get())
                    ? LEGACY_TINY_SOUL : LEGACY_SOUL);
        }
        return null;
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(BLADE_ICON);
        event.register(LEGACY_SOUL);
        event.register(LEGACY_TINY_SOUL);
    }

    @SubscribeEvent
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (item instanceof ItemSlashBlade) {
                event.register(item, SimplifiedBladeRendering::decorate);
            }
        }
    }

    private static boolean decorate(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (ClientPerformanceOptions.slashbladeVisualMode != SlashBladeVisualMode.TEXTURE) return false;
        drawGuiName(graphics, font, stack, x, y);
        return true;
    }

    public static void drawGuiName(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        String name = stack.getHoverName().getString();
        int maxWidth = 40;
        if (font.width(name) > maxWidth) {
            name = font.plainSubstrByWidth(name, maxWidth - font.width("…")) + "…";
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x + 8, y + 1, 256);
            pose.scale(0.4F, 0.4F, 1);
            graphics.drawString(font, name, -font.width(name) / 2, 0, 0xFFFFFFFF, true);
        } finally {
            pose.popPose();
        }
    }

    public static void drawWorldName(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers) {
        if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.NONE) return;

        Font font = Minecraft.getInstance().font;
        String name = stack.getHoverName().getString();
        // Preserve the item's position in view space while facing the text toward the camera.
        Matrix4f origin = pose.last().pose();
        float height = context.firstPerson() ? 0.22F : 0.33F;
        float scale = context.firstPerson() ? 0.009F : 0.014F;
        Matrix4f label = new Matrix4f().translation(origin.m30(), origin.m31() + height, origin.m32() + 0.02F)
                .scale(scale, -scale, scale);
        font.drawInBatch(name, -font.width(name) / 2.0F, 0, 0xFFFFFFFF, true,
                label, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    public static void renderItem(ItemStack stack, ItemDisplayContext display, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!stack.isEmpty()) {
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, display, light, OverlayTexture.NO_OVERLAY,
                    pose, buffers, null, 0);
        }
    }
}

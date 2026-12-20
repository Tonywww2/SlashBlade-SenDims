package com.tonywww.slashblade_sendims.tutorial;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;

/** Static illustrations baked by tools/tutorials/handbook. Never load a scene or model here. */
final class HandbookPreview implements AutoCloseable {
    private static final int WIDTH = 576, HEIGHT = 288, CAPACITY = 3;
    private final LinkedHashSet<ResourceLocation> recent = new LinkedHashSet<>();
    private ResourceLocation selected;

    void select(AutoRules.Entry entry) {
        if (entry.ponder()) {
            selected = null;
            return;
        }
        ResourceLocation id = new ResourceLocation(entry.target());
        selected = new ResourceLocation("sdbf_guide", "textures/handbook/" + id.getNamespace()
                + "/" + id.getPath() + ".png");
        recent.remove(selected);
        recent.add(selected);
        if (recent.size() > CAPACITY) {
            var it = recent.iterator();
            Minecraft.getInstance().getTextureManager().release(it.next());
            it.remove();
        }
    }

    void render(GuiGraphics g, boolean locked, int x, int y, int w, int h) {
        if (selected == null || w < 2 || h < 1) return;
        // One scale for both axes. The reveal scissor clips the finished plate without resizing it.
        int height = Math.min(h, w/2);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (locked) RenderSystem.setShaderColor(1, 1, 1, .55f);
        g.blit(selected, x+w/2-height, y+(h-height)/2, height*2, height, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        if (locked) RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    @Override public void close() {
        recent.forEach(Minecraft.getInstance().getTextureManager()::release);
        recent.clear();
        selected = null;
    }
}

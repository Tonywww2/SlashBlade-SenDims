package com.tonywww.slashblade_sendims.client.confluence;

import com.tonywww.slashblade_sendims.SenDims;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.UncheckedIOException;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class ConfluenceClientAssets {
    private static int gap = 4;
    private static int languageButtonHeight = 20;

    private ConfluenceClientAssets() {}

    public static void blade(AssetJsonGenerator assets, String legacy, String current) {
        var texture = new ResourceLocation("confluence", "textures/item/weapon/melee/" + current + ".png");
        String directory = switch (current) {
            case "green_phaseblade_item" -> "phaseblade";
            case "green_phasesaber_item" -> "phasesaber";
            default -> "sword";
        };
        alias(assets, "textures/item/" + directory + "/" + current + ".png", texture);
        if (!legacy.isEmpty()) {
            alias(assets, "textures/item/projectile/zenith/" + legacy + ".png", texture);
        }
    }

    private static void alias(AssetJsonGenerator assets, String path, ResourceLocation texture) {
        var oldId = new ResourceLocation("confluence", path);
        // Resolve lazily so the selected resource pack wins, including on F3+T.
        assets.add(oldId, () -> {
            try (var stream = Minecraft.getInstance().getResourceManager().open(texture)) {
                return stream.readAllBytes();
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot resolve " + oldId + " from " + texture, e);
            }
        });
    }

    public static void menuSpacing(int margin, int height) {
        gap = margin;
        languageButtonHeight = height;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void positionButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen)) return;
        for (var listener : event.getListenersList()) {
            if (listener instanceof AbstractWidget button
                    && button.getClass().getName().equals("org.confluence.mod.client.event.GameClientEvents$1")) {
                button.setPosition(screen.width - button.getWidth() - gap, 2 * gap + languageButtonHeight);
                return;
            }
        }
    }
}

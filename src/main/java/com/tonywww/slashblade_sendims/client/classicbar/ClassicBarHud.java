package com.tonywww.slashblade_sendims.client.classicbar;

import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import tfar.classicbar.api.BarSettings;
import tfar.classicbar.api.BarSide;
import tfar.classicbar.impl.BarInfo;
import tfar.classicbar.impl.overlays.templates.BarOverlayImpl;
import tfar.classicbar.impl.overlays.vanilla.Absorption;
import tfar.classicbar.impl.overlays.vanilla.Air;
import tfar.classicbar.impl.overlays.vanilla.Armor;
import tfar.classicbar.impl.overlays.vanilla.ArmorToughness;
import tfar.classicbar.impl.overlays.vanilla.Food;
import tfar.classicbar.impl.overlays.vanilla.Health;
import tfar.classicbar.impl.overlays.vanilla.MountHealth;

/** Client-local drawing state owned by one ClassicBar overlay. No HUD packets or tick scans. */
public final class ClassicBarHud {
    private enum Gauge {
        LIFE(0), FOOD(5), AIR(7), ARMOR(8), TOUGHNESS(9), ABSORPTION(10), MOUNT(11), OTHER(-1);

        final int icon;

        Gauge(int icon) {
            this.icon = icon;
        }

        static Gauge of(BarOverlayImpl overlay) {
            // Keep other mods' bars, including derived food-like bars, on their own renderers.
            Class<?> type = overlay.getClass();
            if (type == Health.class) return LIFE;
            if (type == Food.class) return FOOD;
            if (type == Air.class) return AIR;
            if (type == Armor.class) return ARMOR;
            if (type == ArmorToughness.class) return TOUGHNESS;
            if (type == Absorption.class) return ABSORPTION;
            if (type == MountHealth.class) return MOUNT;
            return OTHER;
        }
    }

    private static final int WIDTH = BarOverlayImpl.WIDTH;
    private final BarOverlayImpl overlay;
    private final BarInfo info;
    private final BarSettings settings;
    private final Gauge gauge;
    private final boolean stacked, right, reverse, customIcon;
    private final BarSprites sprites = new BarSprites();
    private final HealthTrail trail;
    private final FoodGauge food;

    public ClassicBarHud(BarOverlayImpl overlay, BarInfo info) {
        this.overlay = overlay;
        this.info = info;
        settings = overlay.getBarSettings();
        gauge = Gauge.of(overlay);
        stacked = gauge == Gauge.ARMOR || gauge == Gauge.TOUGHNESS || gauge == Gauge.ABSORPTION;
        right = settings.side() == BarSide.RIGHT;
        reverse = right && gauge != Gauge.FOOD && gauge != Gauge.AIR;
        customIcon = !settings.icon().equals(BarOverlayImpl.GUI_ICONS_LOCATION)
                && !(gauge == Gauge.TOUGHNESS && settings.icon().equals(BarOverlayImpl.BAR));
        trail = gauge == Gauge.LIFE || gauge == Gauge.MOUNT ? new HealthTrail() : null;
        food = gauge == Gauge.FOOD ? new FoodGauge((Food) overlay) : null;
    }

    static int pixels(float value, float capacity) {
        if (!(value > 0) || !(capacity > 0)) return 0;
        if (value >= capacity) return WIDTH;
        return Math.min(WIDTH - 1, (int) Math.ceil(WIDTH * (double) value / capacity));
    }

    public boolean render(GuiGraphics graphics, Player player, int screenWidth, int screenHeight, int offset) {
        if (gauge == Gauge.OTHER) return false;
        float capacity = info.denominator().getValue(player);
        float value = Math.max(0, info.numerator().getValue(player));
        if (!Float.isFinite(value)) value = 0;
        if (!Float.isFinite(capacity) || capacity <= 0) capacity = 1;
        if (!stacked) value = Math.min(value, capacity);
        float ratio = value / capacity;

        // Absorption uses the player's HP capacity. Armor and toughness each use
        // their own ClassicBar denominator. Exact multiples end on a full layer.
        int layer = stacked ? Math.max(0, (int) Math.ceil((double) value / capacity) - 1) : 0;
        float remainder = layer == 0 ? value : value % capacity;
        int fill = layer > 0 && remainder == 0 ? WIDTH : pixels(remainder, capacity);
        int color = settings.colorProvider().getColor(player, ratio, layer).colorToText();
        int previous = 0;
        if (layer > 0 && fill < WIDTH) {
            int under = settings.colorProvider().getColor(player, ratio, layer - 1).colorToText();
            // Preserve the boundary even after ClassicBar runs out of distinct tier colors.
            previous = FastColor.ARGB32.lerp(0.48f, 0xff142138, under);
        }

        boolean motion = !stacked && SenDimsConfig.CLASSIC_BAR_MOTION.get();
        double time = motion ? player.tickCount + (double) Minecraft.getInstance().getFrameTime() : 0;
        int extent = fill;
        if (trail != null) {
            LivingEntity target = gauge == Gauge.MOUNT && player.getVehicle() instanceof LivingEntity mount ? mount : player;
            extent = trail.update(target, value, capacity, time, motion);
        } else if (food != null) {
            extent = food.update(player, value, capacity, fill, time, motion);
        }
        int track = settings.fitted() && layer == 0 ? Mth.clamp(extent, 7, WIDTH) : WIDTH;
        int x = screenWidth / 2 + overlay.getHOffset() + (reverse ? WIDTH - track : 0);
        int y = screenHeight - offset;
        int iconX = screenWidth / 2 + overlay.getIconOffset();
        int icon = settings.show_icon() && !customIcon ? icon(player) : -1;
        boolean warning = (gauge == Gauge.LIFE && ratio <= 0.25f) || (gauge == Gauge.AIR && ratio <= 0.20f);

        // Resolve mod callbacks and food properties before opening the shared tessellator.
        sprites.begin(graphics, x, y, track, right, reverse);
        try {
            sprites.frame(0, 0xffffffff);
            if (food != null) {
                food.draw(sprites, color);
            } else {
                if (layer > 0) sprites.segment(fill, WIDTH, 0, 5, 18, previous);
                if (trail != null) sprites.segment(fill, extent, 0, 5, 18, 0xffffd9c4);
                sprites.solid(fill, 5, color);
                if (fill > 0 && fill < WIDTH && (layer > 0 || extent > fill)) sprites.edge(fill);
            }
            sprites.frame(9, 0xffffffff);
            if (food != null) food.drawExhaustion(sprites, track);
            if (warning) {
                int alpha = motion ? 168 + (int) (72 * Math.sin(time * 0.32)) : 200;
                sprites.frame(55, alpha << 24 | 0xff354a);
            }
            if (icon >= 0) sprites.icon(iconX, icon);
            if (settings.show_text()) {
                int anchor = right ? iconX + (settings.show_icon() ? 10 : 0) : iconX + (settings.show_icon() ? -2 : 8);
                int displayed = trail != null ? Mth.ceil(value) : (value > 0 ? Math.max(1, (int) value) : 0);
                int max = gauge == Gauge.LIFE ? Mth.ceil(capacity) : 0;
                sprites.number(anchor, displayed, max, FastColor.ARGB32.lerp(0.53f, color, 0xffffffff));
            }
        } finally {
            sprites.end();
        }
        if (settings.show_icon() && customIcon) overlay.renderIcon(graphics, player, screenWidth, screenHeight, offset);
        return true;
    }

    private int icon(Player player) {
        if (gauge == Gauge.LIFE) {
            return switch (BarOverlayImpl.getHealthEffect(player)) {
                case POISON -> 1;
                case WITHER -> 2;
                case FROZEN -> 3;
                case NONE -> player.level().getLevelData().isHardcore() ? 4 : gauge.icon;
            };
        }
        if (gauge == Gauge.FOOD && player.hasEffect(MobEffects.HUNGER)) return 6;
        return gauge.icon;
    }
}

package com.tonywww.slashblade_sendims.client.classicbar;

import com.tonywww.slashblade_sendims.mixin.classicbar.FoodSettingsAccessor;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import tfar.classicbar.config.ClassicBarsConfig;
import tfar.classicbar.impl.overlays.vanilla.Food;
import tfar.classicbar.network.PacketHandler;

/** Keep the food, saturation and exhaustion meters legible even at full hunger. */
final class FoodGauge {
    private final Food overlay;
    private final boolean showSaturation, showExhaustion, showPrediction;
    private int food, predicted, saturation, predictedSaturation;
    private int secondary, previewAlpha;
    private float exhaustion;

    FoodGauge(Food overlay) {
        this.overlay = overlay;
        FoodSettingsAccessor options = (FoodSettingsAccessor) overlay;
        showSaturation = options.sendims$showSaturation();
        showExhaustion = options.sendims$showExhaustion();
        showPrediction = options.sendims$showPredictedHealing();
    }

    int update(Player player, float amount, float capacity, int pixels, double time, boolean motion) {
        food = predicted = pixels;
        saturation = predictedSaturation = 0;
        exhaustion = showExhaustion && PacketHandler.presentOnServer
                ? Mth.clamp(player.getFoodData().getExhaustionLevel() / 4f, 0f, 1f) : 0f;
        float sat = 0;
        if (showSaturation) {
            secondary = overlay.getSecondaryBarColor(player).colorToText();
            sat = Mth.clamp(overlay.getSaturationValue(player), 0, amount);
            saturation = predictedSaturation = ClassicBarHud.pixels(sat, capacity);
        }
        if (!showPrediction || (amount >= capacity && (!showSaturation || sat >= capacity))) return food;
        FoodProperties meal = heldFood(player);
        if (meal == null || meal.getNutrition() <= 0 || !player.canEat(meal.canAlwaysEat())) return food;

        float after = Math.min(capacity, amount + meal.getNutrition());
        predicted = ClassicBarHud.pixels(after, capacity);
        if (showSaturation) {
            float gain = meal.getNutrition() * meal.getSaturationModifier() * 2f;
            predictedSaturation = ClassicBarHud.pixels(Math.min(after, sat + gain), capacity);
        }
        if (predicted <= food && predictedSaturation <= saturation) return food;
        double speed = ClassicBarsConfig.transitionSpeed.get();
        previewAlpha = motion && speed > 0 ? 180 + (int) (64 * Math.sin(time * speed / 20.0)) : 200;
        return predicted;
    }

    private static FoodProperties heldFood(Player player) {
        if (player.isUsingItem()) return properties(player.getUseItem(), player);
        FoodProperties main = properties(player.getMainHandItem(), player);
        return main != null ? main : properties(player.getOffhandItem(), player);
    }

    private static FoodProperties properties(ItemStack stack, Player player) {
        return stack.isEmpty() ? null : stack.getFoodProperties(player);
    }

    void draw(BarSprites sprites, int color) {
        int height = showSaturation ? 3 : 5;
        sprites.solid(food, height, color);
        if (showSaturation) {
            sprites.segment(0, saturation, 4, 1, 18, secondary);
            if (predictedSaturation > saturation) sprites.segment(saturation, predictedSaturation, 4, 1, 23, preview(secondary));
        }
        if (predicted > food) sprites.segment(food, predicted, 0, height, 23, preview(color));
    }

    private int preview(int color) {
        return (previewAlpha << 24) | (FastColor.ARGB32.lerp(0.36f, color, 0xffffffff) & 0xffffff);
    }

    void drawExhaustion(BarSprites sprites, int width) {
        // The thin upper rail is reserved for synced exhaustion, away from saturation.
        if (exhaustion > 0) sprites.segment(3, 3 + Mth.ceil((width - 6) * exhaustion), -1, 1, 34, 0xfffe6752);
    }
}

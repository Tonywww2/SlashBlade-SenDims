package com.tonywww.slashblade_sendims.client.achievement;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/** A snapshot of one player's ordered route. The server alone validates and awards it. */
public record RouteProgress(int completed, int total, int stepSize, List<String> pending, String failure) {
    private static final String KEY = "achievement.slashblade_sendims.route.";
    private static final int BAR_WIDTH = 20;

    @Nullable
    static RouteProgress read(CompoundTag tag) {
        int total = tag.getInt("total");
        int completed = tag.getInt("completed");
        if (total <= 0 || completed < 0 || completed > total) return null;
        var pending = tag.getList("pending", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
        if (completed < total && pending.isEmpty()) return null;
        return new RouteProgress(completed, total, tag.getInt("stepSize"), pending, tag.getString("failure"));
    }

    int percentage() {
        // Only an award can produce FTB's 100% state.
        return Math.min(99, completed * 100 / total);
    }

    public Component summary() {
        if (!failure.isEmpty()) {
            return label("failed", ChatFormatting.RED).append(" · ").append(failure);
        }
        if (completed == total) return label("complete", ChatFormatting.GREEN);
        var next = pending.size() == 1 ? Component.literal(pending.get(0))
                : Component.translatable(KEY + "group", pending.get(0), pending.size());
        return label("valid", ChatFormatting.GREEN).append(" · ")
                .append(label("next", ChatFormatting.AQUA, completed + 1, next));
    }

    public void describe(List<Component> lines) {
        int filled = completed * BAR_WIDTH / total;
        var color = failure.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.RED;
        var header = Component.literal("|".repeat(filled)).withStyle(color)
                .append(Component.literal("|".repeat(BAR_WIDTH - filled)).withStyle(ChatFormatting.DARK_GRAY))
                .append("  ").append(label("count", ChatFormatting.WHITE, completed, total));
        if (!pending.isEmpty() && (!failure.isEmpty() || stepSize > 1)) {
            var prompt = failure.isEmpty()
                    ? label("remaining", ChatFormatting.GOLD, pending.size(), stepSize)
                    : label("expected", ChatFormatting.GOLD, completed + 1);
            header.append("\n").append(prompt).append(Component.literal(String.join("、", pending))
                    .withStyle(ChatFormatting.AQUA));
        }
        lines.set(0, header);

        // Preserve raw description indices, including page breaks, for FTB and Quest Enhance.
        int number = 1;
        for (int i = 1; i < lines.size() && number <= completed + 1; i++) {
            var line = lines.get(i);
            if (!line.getString().startsWith(number + ". ")) continue;
            if (number <= completed) {
                lines.set(i, label("done", ChatFormatting.GREEN).append(line));
            } else if (!failure.isEmpty()) {
                lines.set(i, label("stopped", ChatFormatting.RED).append(line));
            } else {
                lines.set(i, label("current", ChatFormatting.GOLD).append(line));
            }
            number++;
        }
    }

    private static MutableComponent label(String id, ChatFormatting color, Object... args) {
        return Component.translatable(KEY + id, args).withStyle(color);
    }
}

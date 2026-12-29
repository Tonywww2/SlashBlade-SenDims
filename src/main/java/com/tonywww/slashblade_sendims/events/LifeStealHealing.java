package com.tonywww.slashblade_sendims.events;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

/** Server-side life steal only. Other kinds of healing never consume this budget. */
public final class LifeStealHealing {
    private static final double PER_KILL = 0.05;
    private static final double PER_WINDOW = 0.10;
    private static final int WINDOW_TICKS = 20;

    // Accessed on the server thread. Entries never hold a reference back to the entity.
    private static final Map<LivingEntity, ArrayDeque<Heal>> HISTORY = new WeakHashMap<>();

    private record Heal(long tick, double amount) {}

    private LifeStealHealing() {}

    public static void apply(LivingEntity killer, float amount) {
        // Follow LivingEntity.heal, but apply the limits after all Forge healing modifiers.
        // Calling heal again here would apply those modifiers a second time.
        float modified = ForgeEventFactory.onLivingHeal(killer, amount);
        float before = killer.getHealth();
        float maximum = killer.getMaxHealth();
        if (!(modified > 0) || !Float.isFinite(modified) || !(before > 0 && before < maximum)) return;

        long now = killer.level().getGameTime();
        var history = HISTORY.computeIfAbsent(killer, ignored -> new ArrayDeque<>());
        while (!history.isEmpty() && now - history.getFirst().tick() >= WINDOW_TICKS) {
            history.removeFirst();
        }

        double remaining = maximum * PER_WINDOW;
        for (Heal heal : history) remaining -= heal.amount();
        double limit = Math.min(maximum * PER_KILL, remaining);
        if (limit <= 0) return;

        float target = (float) Math.min(maximum, before + Math.min(modified, limit));
        // Rounding the target to a float must not grant more than the available budget.
        if ((double) target - before > limit) target = Math.nextDown(target);
        if (target <= before) return;
        killer.setHealth(target);

        double gained = (double) killer.getHealth() - before;
        if (gained <= 0) return;
        if (!history.isEmpty() && history.getLast().tick() == now) {
            gained += history.removeLast().amount();
        }
        history.addLast(new Heal(now, gained));
    }
}

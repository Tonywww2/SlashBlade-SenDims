package com.tonywww.slashblade_sendims.client.leader;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.network.LeaderParryFeedbackPacket;
import com.tonywww.slashblade_sendims.network.LeaderParryFeedbackPacket.Effect;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** One private impact per swing, independent of whether the target survives the counter. */
public final class LeaderParryFeedback {
    private static final SoundEvent PARRY_CUE = SoundEvent.createVariableRangeEvent(SenDims.prefix("leader.parry"));
    private static final Map<Integer, Long> SOUNDED = new HashMap<>();
    private static ClientLevel level;
    private static Hit current;
    private static Motion motion;

    record Motion(Effect effect, long started) {
        float progress() {
            int millis = switch (effect) {
                case RISE -> 340;
                case RUSH -> 280;
                case SUPER -> 460;
                default -> 225;
            };
            return Math.min(1.0F, (Util.getNanos() - started) / (millis * 1_000_000.0F));
        }
    }

    record Hit(int targetId, boolean absorbed, long started) {
        float age() {
            return (Util.getNanos() - started) / 50_000_000.0F;
        }
    }

    private LeaderParryFeedback() {}

    static void tick(ClientLevel currentLevel, long now) {
        if (level != currentLevel) {
            level = currentLevel;
            current = null;
            motion = null;
            SOUNDED.clear();
        }
        if (!SOUNDED.isEmpty()) {
            SOUNDED.values().removeIf(deadline -> now >= deadline);
        }
    }

    static Hit active() {
        if (current != null && current.age() >= LeaderParryEffects.SHATTER_TICKS) {
            current = null;
        }
        return current;
    }

    // State sync and private confirmation may arrive on opposite sides of a client tick.
    static void playWorldCue(LivingEntity entity) {
        if (SOUNDED.putIfAbsent(entity.getId(), Util.getNanos() + 300_000_000L) == null) {
            level.playLocalSound(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
                    entity.getZ(), PARRY_CUE, SoundSource.HOSTILE, 0.82F, 1.0F, false);
        }
    }

    public static void accept(LeaderParryFeedbackPacket message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = Util.getNanos();
        tick(mc.level, now);
        switch (message.effect()) {
            case BREAK, ABSORB -> {
                motion = null;
                confirm(mc, message.entityId(), message.effect() == Effect.ABSORB, now);
            }
            case RUSH, RISE, LEFT, RIGHT, FORWARD, BACK, SUPER -> {
                if (mc.player.getId() != message.entityId()) return;
                if (current != null && current.age() < 2) return;
                // Multi-stage movement and add-on SA hooks may report one action twice.
                if (motion != null && now - motion.started() < 90_000_000L
                        && (motion.effect() == message.effect() || motion.effect() == Effect.SUPER)) return;
                motion = new Motion(message.effect(), now);
            }
        }
    }

    static Motion activeMotion() {
        if (motion != null && motion.progress() >= 1.0F) motion = null;
        return motion;
    }

    private static void confirm(Minecraft mc, int targetId, boolean absorbed, long now) {
        // A slash can hit multiple targets. Prioritize a break over an absorption.
        boolean together = current != null && now - current.started() < 100_000_000L;
        if (absorbed && together && !current.absorbed()) return;
        if (!absorbed && SOUNDED.put(targetId, now + 300_000_000L) == null
                && (!together || current.absorbed())) {
            mc.getSoundManager().play(new SimpleSoundInstance(PARRY_CUE.getLocation(), SoundSource.PLAYERS,
                    1.0F, 1.0F, SoundInstance.createUnseededRandom(), false, 0,
                    SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        }
        current = new Hit(targetId, absorbed, now);
    }
}

package com.tonywww.slashblade_sendims.client.classicbar;

import java.lang.ref.WeakReference;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Only the lost section lingers. Current HP and the number always update immediately. */
final class HealthTrail {
    private WeakReference<LivingEntity> target = new WeakReference<>(null);
    private ResourceKey<Level> dimension;
    private float lastHealth, lastMaximum, startHealth;
    private double lastTime, hitTime;

    int update(LivingEntity entity, float health, float maximum, double now, boolean motion) {
        if (target.get() != entity || dimension != entity.level().dimension() || !motion
                || maximum != lastMaximum || now < lastTime || now - lastTime > 20) {
            if (target.get() != entity) target = new WeakReference<>(entity);
            startHealth = health;
            hitTime = now - 20;
        } else if (health < lastHealth) {
            startHealth = Math.max(lastHealth, remaining(lastHealth, now));
            hitTime = now;
        } else if (health > lastHealth && health >= startHealth) {
            startHealth = health;
        }
        dimension = entity.level().dimension();
        lastTime = now;
        lastHealth = health;
        lastMaximum = maximum;
        return ClassicBarHud.pixels(remaining(health, now), maximum);
    }

    private float remaining(float health, double now) {
        // Hold for four ticks, then ease out over ten. A second hit starts at
        // the still visible edge so a fast combo does not snap the trail back.
        float t = Mth.clamp((float) (now - hitTime - 4) / 10f, 0, 1);
        return health + Math.max(0, startHealth - health) * (1 - t) * (1 - t);
    }
}

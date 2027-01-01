package com.tonywww.slashblade_sendims.client.flywheel.vanilla;

import net.minecraft.util.Mth;

/** Optional renderers expose just their animation fields, without linking the main visual to either mod. */
public interface BookMotion {
    void sdbf$bookMotion(Frame frame, float tick);

    final class Frame {
        float time, yaw, open, first, second, offset;

        public void sample(float tick, int age, float oldYaw, float yaw, float oldPage, float page,
                           float oldOpen, float open) {
            time = age + tick;
            float delta = yaw - oldYaw;
            if (delta >= Mth.PI || delta < -Mth.PI) {
                delta %= Mth.TWO_PI;
                if (delta >= Mth.PI) delta -= Mth.TWO_PI;
                if (delta < -Mth.PI) delta += Mth.TWO_PI;
            }
            this.yaw = oldYaw + delta * tick;
            this.open = (Mth.sin(time * 0.02F) * 0.1F + 1.25F) * Mth.lerp(tick, oldOpen, open);
            float flip = Mth.lerp(tick, oldPage, page);
            first = pageAngle(flip + 0.25F);
            second = pageAngle(flip + 0.75F);
            offset = Mth.sin(this.open) / 16;
        }

        private float pageAngle(float page) {
            return open - open * 2 * Mth.clamp(Mth.frac(page) * 1.6F - 0.3F, 0, 1);
        }
    }
}

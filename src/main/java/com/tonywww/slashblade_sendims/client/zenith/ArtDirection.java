package com.tonywww.slashblade_sendims.client.zenith;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.ZenithRiftPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Local presentation only. Never changes the player's entity, movement, attack or animation. */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID, value=Dist.CLIENT)
public final class ArtDirection {
    public enum Art { CUT, VOID, SHRINE }
    private static Track active;

    static final class Track {
        final ClientLevel level;
        final long id;
        final Art art;
        final Vec3 origin, front, right;
        final float yaw, pitch;
        int beat;
        long received;
        boolean cancelledCamera;
        SoundInstance lastCue;
        Track(Art art, long id, Vec3 origin, Vec3 front) {
            Minecraft mc = Minecraft.getInstance();
            this.art = art;
            this.id = id;
            this.level = mc.level;
            this.origin = origin;
            this.front = front;
            right = front.cross(new Vec3(0, 1, 0));
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
        }

        float age(float partial) {
            float now = beat + Math.max(0, level.getGameTime() - received) + partial;
            // Never enter a new impact before receiving the corresponding server pulse.
            int next = switch (art) {
                case CUT -> ZenithRiftPacket.nextBeat(beat);
                case VOID, SHRINE -> beat + 10;
            };
            return Math.min(next - 0.001F, now);
        }

        Vec3 local(double x, double y, double z) {
            return origin.add(right.scale(x)).add(0, y, 0).add(front.scale(z));
        }
    }

    private ArtDirection() {}

    public static void accept(Art art, long id, UUID caster, Vec3 origin, Vec3 front, int beat) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean owner = mc.player.getUUID().equals(caster);
        boolean same = active != null && active.level == mc.level && active.art == art && active.id == id;
        if (owner && same && active.beat >= beat) return;
        if (owner && (beat == 0 || same)) {
            if (!same) {
                cancel();
                active = new Track(art, id, origin, front);
            }
            active.beat = beat;
            active.received = mc.level.getGameTime();
        }
        if (art == Art.CUT && beat != 56) return;
        boolean self = owner && mc.getCameraEntity() == mc.player;
        if (!self && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(origin) > 32*32) return;
        float gain = SenDimsConfig.SA_IMPACT_VOLUME.get().floatValue();
        if (gain <= 0) return;
        String clip = switch (art) {
            case CUT -> "cut_0";
            case VOID -> "void_" + beat/10;
            case SHRINE -> "shrine_" + beat/10;
        };
        Vec3 at = self ? Vec3.ZERO : origin;
        SoundInstance cue = new SimpleSoundInstance(
                SenDims.prefix("arts." + clip + (self ? "_self" : "")), SoundSource.PLAYERS,
                gain * (self ? .91F : .78F), 1F, SoundInstance.createUnseededRandom(), false, 0,
                self ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR,
                at.x, at.y, at.z, self);
        if (self && active != null && active.art == art && active.id == id) active.lastCue = cue;
        mc.getSoundManager().play(cue);
    }

    public static void end(Art art, long id) {
        if (active != null && active.art == art && active.id == id) cancel();
    }

    private static void cancel() {
        if (active != null && active.lastCue != null) {
            Minecraft.getInstance().getSoundManager().stop(active.lastCue);
        }
        active = null;
    }

    static Track current() {
        if (active == null) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != active.level || mc.player == null || !mc.player.isAlive()
                || mc.getCameraEntity() != mc.player || mc.player.isSpectator()) return null;
        if (active.art == Art.CUT) {
            if (!SenDimsConfig.ZENITH_ENABLED.get() || !SenDimsConfig.ZENITH_SCREEN_EFFECTS.get()) return null;
        } else if (!SenDimsConfig.SA_DOMAIN_SCREEN.get() || !SenDimsConfig.BLADE_VFX_ENABLED.get()
                || !SenDimsConfig.BLADE_VFX_SLASH_ARTS.get() || !SenDimsConfig.BLADE_VFX_SCREEN_EFFECTS.get()) return null;
        return active;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || active == null) return;
        Minecraft mc = Minecraft.getInstance();
        Track a = active;
        if (mc.level != a.level || mc.player == null || !mc.player.isAlive()) {
            cancel();
            return;
        }
        long limit = switch (a.art) {
            case CUT -> a.beat >= 60 ? 20 : 100;
            case VOID -> a.beat == 60 ? 10 : 50;
            case SHRINE -> a.beat == 140 ? 10 : 50;
        };
        if (a.level.getGameTime() - a.received >= limit) active = null;
    }

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) { cancel(); }
}

package com.tonywww.slashblade_sendims.client.zenith;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.mixin.minecraft.ArtCameraAccess;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Rear-view, opt-in storyboard. The original camera setup runs every frame before our displacement. */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID, value=Dist.CLIENT)
public final class ArtCamera {
    private ArtCamera() {}
    private record Shot(Vec3 position, Vec3 aim, double lens, double roll) {}
    private static double ease(double t, double start, double end) {
        return ZenithRiftClient.smooth((t-start)/(end-start));
    }
    private static Shot shot(ArtDirection.Track a, double t) {
        if (a.art == ArtDirection.Art.VOID) {
            double k=ease(t,0,52), q=ease(t,50,60);
            return new Shot(a.local(1.77-.30*k+.23*q,.41-.19*k+.27*q,-3.63+1.04*k-1.72*q),
                    a.local(-.61-.12*k,.74+.01*k,5+1.7*k),51+6*k-18*q+11*ease(t,60,68),-3.7*Math.sin(k*Math.PI));
        }
        if (a.art == ArtDirection.Art.SHRINE) {
            if (t < 20) {
                double k=ease(t,0,20);
                return new Shot(a.local(1.28+.86*k,.61+.55*k,2.46+1.69*k),a.local(.08,2.72,-4.8),65-9*k,-3+3*k);
            }
            if (t < 50) {
                double k=ease(t,20,49);
                return new Shot(a.local(6.33-.99*k,3.31-1.53*k,4.98-1.49*k),a.local(0,2,-.86),53,2+4*k);
            }
            if (t < 100) {
                double k=ease(t,50,98);
                return new Shot(a.local(3.31-2.07*k,1.5-.8*k,-2.52-.93*k),a.local(.19,1.29,3.53),53-7*k,-4+5*k);
            }
            if (t < 125) {
                double k=ease(t,100,124);
                return new Shot(a.local(5.78+2.04*k,7.33-3.09*k,5.93-2.26*k),a.local(0,1.21,-.42),68-14*k,-3);
            }
            double k=ease(t,125,140);
            return new Shot(a.local(3.18-2.34*k,1.51-.61*k,4.34-.45*k),a.local(0,2.66,-5.78),58-4*k,4-4*k);
        }
        if (t < 8) {
            double k=ease(t,0,8);
            return new Shot(a.local(1.87-.65*k,1.19-.16*k,-3.5+1.14*k),a.local(.38-.22*k,1.36-.10*k,3.45-2.05*k),54-8*k,-2*k);
        }
        if (t < 16) {
            double k=ease(t,8,16);
            return new Shot(a.local(1.45+.51*k,.81-.13*k,-3.3+.6*k),a.local(.24,1.2,2.5),49,-5+3*k);
        }
        if (t < 24) {
            double k=ease(t,16,24);
            return new Shot(a.local(5.18-.74*k,1.29-.05*k,.14+2.02*k),a.local(0,1.21,2.06),55-4*k,6-2*k);
        }
        if (t < 32) {
            double k=ease(t,24,32);
            return new Shot(a.local(3.75-1.22*k,3.5-.82*k,-2.9+.04*k),a.local(.45,1,3.33),52-8*k,-4+4*k);
        }
        double k=ease(t,32,40),q=ease(t,60,71);
        return new Shot(a.local(2.43-.74*k+.64*q,.66+.25*k+.44*q,-2.6-.71*k-q),
                a.local(.27,1.37,3.4),51+6*q,-6+3*k+3*q);
    }

    private static double strength(ArtDirection.Track a, float t) {
        Minecraft mc = Minecraft.getInstance();
        if (a.cancelledCamera || !SenDimsConfig.SA_CINEMA.get()) return 0;
        var p=mc.player;
        var options=mc.options;
        if (options.getCameraType()!=CameraType.THIRD_PERSON_BACK || mc.screen!=null || p.isPassenger()
                || p.isSleeping() || p.isFallFlying() || (t > 3 && p.isUsingItem())
                || Math.abs(Mth.wrapDegrees(p.getYRot()-a.yaw))>1.5F || Math.abs(p.getXRot()-a.pitch)>1.5F
                || p.input.getMoveVector().lengthSquared()>.001F || options.keyJump.isDown()
                || options.keyShift.isDown() || (t>3 && (options.keyAttack.isDown() || options.keyUse.isDown()))) {
            a.cancelledCamera=true;
            return 0;
        }
        double end=switch(a.art) {
            case CUT -> 80;
            case VOID -> 70;
            case SHRINE -> 150;
        };
        // The front/reverse shots must cut away instead of passing through the player.
        return SenDimsConfig.SA_CAMERA.get()*(a.art==ArtDirection.Art.SHRINE?1:
                ease(t,0,3)*(1-ease(t,end-8,end)));
    }

    @SubscribeEvent
    public static void lens(ViewportEvent.ComputeFov event) {
        if (!event.usedConfiguredFov()) return;
        var a=ArtDirection.current();
        if (a==null) return;
        float t=a.age((float)event.getPartialTick());
        double k=strength(a,t);
        if (k>0) event.setFOV(Mth.lerp(k,event.getFOV(),shot(a,t).lens));
    }

    @SubscribeEvent
    public static void place(ViewportEvent.ComputeCameraAngles event) {
        var a=ArtDirection.current();
        if (a==null) return;
        float partial=(float)event.getPartialTick(), t=a.age(partial);
        double k=strength(a,t);
        if (k<=0 || !event.getCamera().isDetached()) return;
        var p=Minecraft.getInstance().player;
        Shot s=shot(a,t);
        Vec3 eye=p.getEyePosition(partial);
        // A reverse angle is an edit, never interpolate it through the player's face.
        boolean reverse = a.art == ArtDirection.Art.SHRINE && (t < 50 || t >= 100);
        Vec3 pos = reverse ? eye.lerp(s.position, .68 + .32 * k)
                : event.getCamera().getPosition().lerp(s.position, k);
        if (pos.y < a.level.getMinBuildHeight() || pos.y >= a.level.getMaxBuildHeight()) {
            a.cancelledCamera = true;
            return;
        }
        double distance = pos.distanceTo(eye);
        double safe = distance;
        for (int i = 0; i < 8 && safe > 1.25; i++) {
            Vec3 d = new Vec3((i & 1) == 0 ? -.14 : .14, (i & 2) == 0 ? -.14 : .14, (i & 4) == 0 ? -.14 : .14);
            Vec3 from = eye.add(d);
            var hit = a.level.clip(new ClipContext(from, pos.add(d), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) {
                safe = Math.min(safe, hit.getLocation().distanceTo(from) - .12);
            }
        }
        if (safe < 1.25 || safe < distance * .45) {
            a.cancelledCamera = true;
            return;
        }
        if (safe < distance) pos = eye.lerp(pos, safe / distance);
        if (!a.level.getEntities(p,new AABB(pos,pos).inflate(.43),e->e.isAlive() && e.isPickable()).isEmpty()) {
            a.cancelledCamera=true;
            return;
        }
        Vec3 v=s.aim.subtract(pos);
        float yaw=(float)Math.toDegrees(Math.atan2(-v.x,v.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()));
        ((ArtCameraAccess)event.getCamera()).sendims$moveView(pos);
        float turn = reverse ? 1F : (float) k;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * turn);
        event.setPitch(Mth.lerp(turn, event.getPitch(), pitch));
        event.setRoll(event.getRoll()+(float)(k*s.roll*SenDimsConfig.SA_ROLL.get()));
    }
}

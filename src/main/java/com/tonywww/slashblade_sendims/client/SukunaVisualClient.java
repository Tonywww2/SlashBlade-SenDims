package com.tonywww.slashblade_sendims.client;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.client.zenith.ArtDirection;
import com.tonywww.slashblade_sendims.client.zenith.ArtEdges;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxShaders;
import com.tonywww.slashblade_sendims.network.SukunaVisualPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.UUID;

@Mod.EventBusSubscriber(modid=SenDims.MOD_ID,value=Dist.CLIENT)
public final class SukunaVisualClient {
    private record Visual(SukunaVisualPacket packet,double began,ShrineImprint imprint) {
        Visual(SukunaVisualPacket packet,double began){this(packet,began,null);}
    }
    private static final LinkedHashMap<UUID,Visual> DOMAINS=new LinkedHashMap<>();
    private static final ArrayDeque<Visual> CUTS=new ArrayDeque<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediateWithBuffers(
            java.util.Map.of(ArtEdges.TYPE, new BufferBuilder(16384)), new BufferBuilder(262144));
    private static final ResourceLocation TEXTURE=SenDims.prefix("textures/effect/holy_sword_light.png");
    private static final RenderType SHRINE=RenderType.entityCutoutNoCull(TEXTURE,false);
    private static final RenderType BODY=RenderType.entityTranslucent(TEXTURE);
    private static final RenderType LIGHT=RenderType.entityTranslucentEmissive(TEXTURE,false);
    /** Shader packs turn LIGHT into an additive layer. Black and gold need this lit one instead. */
    private static final RenderType MARK=ArtCanvas.lit("sukuna",TEXTURE);
    private static Object world;
    private SukunaVisualClient() {}
    private static void world() {
        var level=Minecraft.getInstance().level;
        if(level!=world) {world=level;DOMAINS.clear();CUTS.clear();}
    }

    /** Only an active shrine turns the guard. A space cut or adaptation never opens it. */
    public static float bladeAge(UUID owner) {
        var mc = Minecraft.getInstance();
        Visual domain = DOMAINS.get(owner);
        if (domain == null || mc.level == null || mc.level != world) return -1;
        return Math.min(domain.packet.age() + 9.999F, (float) (mc.level.getGameTime() - domain.began) + mc.getFrameTime());
    }

    public static void accept(SukunaVisualPacket p) {
        world();var level=Minecraft.getInstance().level;
        if(level==null || !p.valid() || !level.dimension().location().equals(p.dimension()))return;
        double now=level.getGameTime();
        if(p.stage()==SukunaVisualPacket.Stage.END) {
            ArtDirection.end(ArtDirection.Art.SHRINE,p.id());
            var old=DOMAINS.get(p.owner());
            if(old!=null && old.packet.id()==p.id())DOMAINS.remove(p.owner());
        } else if(p.stage()==SukunaVisualPacket.Stage.DOMAIN) {
            var prior=DOMAINS.get(p.owner());
            if(p.age()>=150 || p.age()%10!=0 || prior!=null && prior.packet.id()==p.id() && prior.packet.age()>=p.age())return;
            ArtDirection.accept(ArtDirection.Art.SHRINE,p.id(),p.owner(),p.origin(),p.forward(),p.age());
            var imprint=prior!=null && prior.packet.id()==p.id()?prior.imprint:null;
            if(imprint==null && p.origin().distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())<48*48)
                imprint=new ShrineImprint(level,p);
            DOMAINS.put(p.owner(),new Visual(p,now-p.age(),imprint));
            if (DOMAINS.size() > 8) {
                var it = DOMAINS.keySet().iterator();
                UUID key = it.next();
                var player = Minecraft.getInstance().player;
                DOMAINS.remove(player != null && key.equals(player.getUUID()) ? it.next() : key);
            }
        } else {CUTS.addLast(new Visual(p,now));while(CUTS.size()>128)CUTS.removeFirst();}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;world();
        var level=Minecraft.getInstance().level;if(level==null)return;
        double now=level.getGameTime();
        DOMAINS.values().removeIf(v -> now - v.began - v.packet.age() >= (v.packet.age() == 140 ? 10 : 50));
        CUTS.removeIf(v->now-v.began>=(v.packet.stage()==SukunaVisualPacket.Stage.WHEEL?16:6));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || IrisShadowPass.isActive()) return;
        world();
        var mc=Minecraft.getInstance();if(mc.level==null || DOMAINS.isEmpty() && CUTS.isEmpty())return;
        Vec3 camera=e.getCamera().getPosition();double now=mc.level.getGameTime()+e.getPartialTick();
        for(Visual v:DOMAINS.values())draw(v,now,camera,e);
        for(Visual v:CUTS)draw(v,now,camera,e);
        BUFFERS.endBatch(SHRINE);BUFFERS.endBatch(BODY);BUFFERS.endBatch(MARK);BUFFERS.endBatch(LIGHT);
        BUFFERS.endBatch(ArtEdges.TYPE);
    }
    private static void draw(Visual v,double now,Vec3 camera,RenderLevelStageEvent e) {
        var p=v.packet;double dist=p.origin().distanceToSqr(camera);
        if(dist>128*128 || !e.getFrustum().isVisible(new AABB(p.origin(),p.origin()).inflate(21,12,21)))return;
        float age=(float)(now-v.began);
        if (p.stage()==SukunaVisualPacket.Stage.DOMAIN) age=Math.min(age,p.age()+9.999F);
        boolean pack=VfxShaders.packInUse();
        int light=pack?firelight(p.origin()):LightTexture.FULL_BRIGHT;
        if(p.stage()==SukunaVisualPacket.Stage.DOMAIN) {
            drawShrine(e,p,camera,SukunaGeometry.domainAlpha(age),pack,light);
        }
        SukunaGeometry.Sink sink=(a,b,c,d,rgb,alpha,glow)->{
            if(alpha<=.005F)return;
            var type=glow?LIGHT:BODY;
            if(pack) {
                // Packs drop faint texels, so the additive strokes fade by colour. A brighter red keeps its hue there.
                if(rgb==SukunaGeometry.WHITE) {rgb=dim(rgb,alpha*.8F);alpha=1;}
                else if(rgb==SukunaGeometry.RED) {rgb=dim(0xFF2A38,alpha*1.5F);alpha=1;}
                else type=MARK;
            }
            var buffer=BUFFERS.getBuffer(type);
            Vec3 normal=b.subtract(a).cross(c.subtract(a)).normalize();
            vertex(buffer,e.getPoseStack().last(),a.subtract(camera),normal,rgb,alpha,0,0,light);
            vertex(buffer,e.getPoseStack().last(),b.subtract(camera),normal,rgb,alpha,1,0,light);
            vertex(buffer,e.getPoseStack().last(),c.subtract(camera),normal,rgb,alpha,1,1,light);
            vertex(buffer,e.getPoseStack().last(),d.subtract(camera),normal,rgb,alpha,0,1,light);
        };
        if(v.imprint!=null && dist<48*48) v.imprint.draw(sink,age);
        var pose = e.getPoseStack().last();
        SukunaGeometry.draw(p, age, dist < 48 * 48, sink, (from, to, height, gain) ->
                ArtEdges.stroke(BUFFERS.getBuffer(ArtEdges.TYPE), pose.pose(), pose.normal(), camera,
                        from, to, ArtEdges.SHRINE, 1, height, gain));
    }
    private static int dim(int rgb,float k) {
        k=Math.min(1,k);
        return (int)((rgb>>16&255)*k)<<16|(int)((rgb>>8&255)*k)<<8|(int)((rgb&255)*k);
    }
    /** Under a shader pack the shrine takes the local daylight, with its own fire so that it survives the night. */
    private static int firelight(Vec3 at) {
        int packed=LevelRenderer.getLightColor(Minecraft.getInstance().level,BlockPos.containing(at));
        return LightTexture.pack(Math.max(12,LightTexture.block(packed)),LightTexture.sky(packed));
    }
    private static void drawShrine(RenderLevelStageEvent event,SukunaVisualPacket packet,Vec3 camera,float alpha,
            boolean pack,int light) {
        Vec3 forward=packet.forward();
        // Leave the third-person camera in front of the jaws. Only the visual anchor moves.
        Vec3 anchor=packet.origin().subtract(forward.scale(8.5));
        Vec3 middle=anchor.add(0,5,0);
        if(!event.getFrustum().isVisible(new AABB(middle,middle).inflate(6.6,5.7,6.6))) return;
        Vec3 offset=anchor.subtract(camera);
        double sideways=offset.x*forward.z-offset.z*forward.x;
        double clearance=Math.max(Math.abs(sideways),Math.abs(offset.dot(forward)));
        // Prevent a wall of teeth across the screen when walking through a domain.
        double vertical=Math.max(offset.y,-offset.y-6);
        alpha*=Math.max(0,Math.min(1,Math.max(vertical,clearance-3.3)));
        if(alpha<=.005F) return;

        var mesh=offset.lengthSqr()<48*48 ? MalevolentShrineModel.NEAR : MalevolentShrineModel.FAR;
        // Sorting the complete roof and all four jaws is only necessary during fades. Shader packs have already
        // resolved their opaque pass by now, so there the solid shrine has to stay on the translucent one.
        var buffer=BUFFERS.getBuffer(alpha<1 || pack ? BODY : SHRINE);
        var stack=event.getPoseStack();
        stack.pushPose();
        try {
            stack.translate(offset.x,offset.y,offset.z);
            stack.mulPose(Axis.YP.rotation((float)Math.atan2(forward.x,forward.z)));
            var pose=stack.last();
            Vector3f position=new Vector3f(), normal=new Vector3f();
            for(var face:mesh) {
                Vec3 n=face.normal();
                pose.normal().transform((float)n.x,(float)n.y,(float)n.z,normal);
                shrineVertex(buffer,pose,position,normal,face.a(),face.rgb(),alpha,0,0,light);
                shrineVertex(buffer,pose,position,normal,face.b(),face.rgb(),alpha,1,0,light);
                shrineVertex(buffer,pose,position,normal,face.c(),face.rgb(),alpha,1,1,light);
                shrineVertex(buffer,pose,position,normal,face.d(),face.rgb(),alpha,0,1,light);
            }
        } finally {
            stack.popPose();
        }
    }

    /** The four corners need distinct UVs. Shader packs derive a tangent from them and turn white without one. */
    private static void shrineVertex(VertexConsumer buffer,PoseStack.Pose pose,Vector3f position,
            Vector3f normal,Vec3 p,int rgb,float alpha,float u,float v,int light) {
        pose.pose().transformPosition((float)p.x,(float)p.y,(float)p.z,position);
        buffer.vertex(position.x,position.y,position.z,((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,
                (rgb&255)/255f,alpha,u,v,OverlayTexture.NO_OVERLAY,light,
                normal.x,normal.y,normal.z);
    }
    private static void vertex(VertexConsumer b,PoseStack.Pose pose,Vec3 p,Vec3 n,int rgb,float alpha,float u,float v,int light) {
        b.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z)
                .color((rgb>>16)&255,(rgb>>8)&255,rgb&255,(int)(Math.max(0,Math.min(1,alpha))*255))
                .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();
    }
}

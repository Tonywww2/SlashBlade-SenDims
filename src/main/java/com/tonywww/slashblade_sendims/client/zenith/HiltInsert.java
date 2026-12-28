package com.tonywww.slashblade_sendims.client.zenith;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.sa.ZenithRiftArts;
import com.tonywww.slashblade_sendims.se.NamelessSeries;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

/** A short macro pass of the equipped OBJ, never a replacement for the live SlashBlade pose. */
final class HiltInsert {
    private static TextureTarget target;
    private static WavefrontObject model;
    private static ResourceLocation texture;
    private static ResourceLocation modelKey;
    private static float mouth, mouthY, length, sign;
    private static boolean unavailable;

    private HiltInsert() {}

    static void clear() {
        if (target!=null) target.destroyBuffers();
        target=null;
        model=null;
        texture=null;
        modelKey=null;
        unavailable=false;
    }

    private static boolean prepare() {
        var state=NamelessSeries.getBladeState(Minecraft.getInstance().player);
        if (state==null || state.isBroken() || !ZenithRiftArts.ID.equals(state.getSlashArtsKey())) return false;
        var location=state.getModel().orElse(null);
        texture=state.getTexture().orElse(null);
        if(location==null || texture==null) return false;
        if (model != null && location.equals(modelKey)) return true;
        modelKey = null;
        var manager=BladeModelManager.getInstance();
        model=manager.getModel(location);
        if(model==null || model==manager.defaultModel) return false;
        float lo=Float.MAX_VALUE,hi=-Float.MAX_VALUE,tip=0;
        for (GroupObject group:model.groupObjects) {
            boolean blade="blade".equals(group.name);
            if(!blade && !"sheath".equals(group.name)) continue;
            for(Face face:group.faces) for(var v:face.vertices) {
                if(blade) {if(Math.abs(v.x)>Math.abs(tip))tip=v.x;}
                else {lo=Math.min(lo,v.x);hi=Math.max(hi,v.x);}
            }
        }
        length=hi-lo;
        sign=tip<0 ? 1 : -1;
        mouth=tip<0 ? hi : lo;
        // Unsupported axes, naked blades and decorative scabbards keep the live composition.
        if (length <= 1 || Math.abs(tip) <= length * .65F || Math.abs(mouth) >= length * .48F) return false;
        // Center the contact glint on the opening, including models with an offset origin.
        float top = -Float.MAX_VALUE, bottom = Float.MAX_VALUE;
        for (GroupObject group : model.groupObjects) {
            if (!"sheath".equals(group.name)) continue;
            for (Face face : group.faces) for (var v : face.vertices) {
                if (Math.abs(v.x - mouth) > .014F * length) continue;
                top = Math.max(top, v.y);
                bottom = Math.min(bottom, v.y);
            }
        }
        mouthY = .5F * (top + bottom);
        modelKey = location;
        return true;
    }

    static int render(double t,float aspect,boolean macro) {
        if(unavailable) return -1;
        try {
            if (!prepare()) return -1;
            int h=macro?720:480;
            int w=Math.min(2048,Math.max(1,(int)(h*aspect)));
            if(target==null) {
                target=new TextureTarget(w,h,true,Minecraft.ON_OSX);
                target.setClearColor(0,0,0,0);
            } else if(target.width!=w || target.height!=h) target.resize(w,h,Minecraft.ON_OSX);
            RenderSystem.depthMask(true);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            ZenithRiftScreen.beginScreenSpace();
            try {
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.disableBlend();
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                float k=(float)ZenithRiftClient.smooth((t-50.8)/5.2);
                float slide=.11F*(1-k)+.026F*(1-(float)ZenithRiftClient.smooth((t-55.18)/.82));
                float zoom=macro?6.1F+1.9F*k:2.02F+.40F*k;
                draw(false,aspect,macro,zoom,slide);
                draw(true,aspect,macro,zoom,slide);
            } finally {
                ZenithRiftScreen.endScreenSpace();
                RenderSystem.enableCull();
                RenderSystem.depthMask(true);
            }
            return target.getColorTextureId();
        } catch (RuntimeException e) {
            unavailable=true;
            SenDims.LOGGER.warn("Skipping unsupported sheath insert for this cast",e);
            return -1;
        }
    }

    private static void draw(boolean lit,float aspect,boolean macro,float zoom,float slide) {
        RenderSystem.setShaderTexture(0,lit?ZenithRiftBlade.luminous(texture):texture);
        BufferBuilder out=Tesselator.getInstance().getBuilder();
        out.begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        try {
            for(GroupObject group:model.groupObjects) {
                boolean blade=(lit?"blade_luminous":"blade").equals(group.name);
                if(!blade && !(lit?"sheath_luminous":"sheath").equals(group.name))continue;
                for(Face f:group.faces) {
                    if(f.textureCoordinates==null || f.textureCoordinates.length<f.vertices.length) continue;
                    for(int j=1;j+1<f.vertices.length;j++) for(int i=0;i<3;i++) {
                        int k=i==0?0:j+i-1;
                        var v=f.vertices[k];
                        var uv=f.textureCoordinates[k];
                        float x=(v.x-mouth)*sign/length+(blade?slide:0);
                        float y=(v.y-mouthY)/length;
                        float z=v.z/length;
                        float u=(x*.967F-y*.255F)*zoom+(macro?0:.18F);
                        float q=(x*.255F+y*.967F-z*.18F)*zoom+(macro?.018F:-.307F);
                        float depth=-z*4-y*.72F+(blade?.055F:0)-(lit?.003F:0);
                        int light=lit?255:(int)(206+40*Math.min(1,Math.abs(z)*35));
                        out.vertex(u*2/aspect,q*2,depth).uv(uv.u,uv.v).color(light,light,light,255).endVertex();
                    }
                }
            }
        } finally {
            BufferUploader.drawWithShader(out.end());
        }
    }
}

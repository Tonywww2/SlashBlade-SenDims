package com.tonywww.slashblade_sendims.client;

import com.tonywww.slashblade_sendims.network.SukunaVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Bake contact patches once per nearby shrine. Individual triangles never bridge steps or holes. */
final class ShrineImprint {
    private record Tooth(Vec3 root, Vec3 left, Vec3 right, Vec3 tip, int row) {}
    private record Ray(Vec3 a,Vec3 b) {}
    private final List<Tooth> teeth = new ArrayList<>();
    private final List<Ray> disc = new ArrayList<>();
    private final Vec3 sun;
    private final Vec3 front;

    ShrineImprint(ClientLevel level,SukunaVisualPacket p) {
        front=p.forward();
        Vec3 right=front.cross(new Vec3(0,1,0));
        sun=p.origin().subtract(front.scale(13.6)).add(0,3.2,0);
        Vec3 prev=null;
        for(int j=0;j<=48;j++) {
            double a=j*Math.PI/24;
            Vec3 edge=sun.add(right.scale(5.7*Math.cos(a))).add(0,5.7*Math.sin(a),0);
            if (prev!=null) disc.add(new Ray(prev,edge));
            prev=edge;
        }
        for(int i=-6;i<=6;i++) for(int j=0;j<3;j++) {
            Vec3 point=p.origin().add(right.scale(i*1.03)).add(front.scale(1.15+j*1.48-.028*i*i));
            Vec3 a=snap(level,point.subtract(right.scale(.49)));
            Vec3 b=snap(level,point.add(right.scale(.49)));
            Vec3 tip=snap(level,point.add(front.scale(1.36-.025*Math.abs(i))));
            Vec3 root=snap(level,point);
            if(root!=null&&a!=null&&b!=null&&tip!=null && Math.abs(root.y-a.y)<.04
                    && Math.abs(root.y-b.y)<.04 && Math.abs(root.y-tip.y)<.04)
                teeth.add(new Tooth(root,a,b,tip,j));
        }
    }

    private static Vec3 snap(ClientLevel level,Vec3 p) {
        BlockPos at=BlockPos.containing(p.x,p.y+.65,p.z);
        if(!level.hasChunkAt(at))return null;
        for(int i=0;i<3;i++,at=at.below()) {
            var shape=level.getBlockState(at).getCollisionShape(level,at);
            if(shape.isEmpty())continue;
            if(shape.bounds().getXsize()<.99 || shape.bounds().getZsize()<.99)return null;
            double y=at.getY()+shape.bounds().maxY;
            if(y>p.y+.65||y<p.y-1.3)return null;
            return new Vec3(p.x,y+.028,p.z);
        }
        return null;
    }

    void draw(SukunaGeometry.Sink out,float age) {
        float a=SukunaGeometry.domainAlpha(age);
        if(a>.01F)for(Ray ray:disc)
            out.quad(sun,ray.a,ray.b,sun,0xA41B10,a*.85F,false);
        double hit=Math.exp(-(age%10)*.43);
        for(Tooth tooth:teeth) {
            float fill=(float)Math.min(1,Math.max(0,(age-tooth.row*1.6+1)*.68));
            fill*=Math.min(1,(150-age)*.2F);
            if(fill<=.01F)continue;
            Vec3 c=tooth.root.lerp(tooth.tip,(.7+.30*hit)*fill);
            out.quad(tooth.left,c,tooth.right,tooth.root,0x140909,fill*.89F,false);
            Vec3 d=front.scale(.055+.04*hit);
            for(int side=0;side<2;side++) {
                Vec3 end=side==0?tooth.left:tooth.right;
                out.quad(end,c,c.add(d),end.add(d),SukunaGeometry.RED,(float)(fill*(.54+.46*hit)),true);
            }
        }
    }
}

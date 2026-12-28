package com.tonywww.slashblade_sendims.client;

import com.tonywww.slashblade_sendims.network.SukunaVisualPacket;
import net.minecraft.world.phys.Vec3;

/** Domain markings and planar cuts, using standard entity materials. */
public final class SukunaGeometry {
    private static final Vec3 UP=new Vec3(0,1,0);
    static final int RED=0x661C23,BLACK=0x151017,WHITE=0xFFF6EB;
    @FunctionalInterface public interface Sink {
        void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,float alpha,boolean glow);
    }
    @FunctionalInterface public interface Seam {
        void stroke(Vec3 start, Vec3 end, double height, float power);
    }
    private SukunaGeometry() {}
    private static double clamp(double n) {return Math.max(0,Math.min(1,n));}
    private static double noise(long seed,int index) {return HolySwordGeometry.noise(seed,index);}
    static float domainAlpha(float age) {
        return (float)(clamp(age/6)*clamp((150-age)/8));
    }
    public static void draw(SukunaVisualPacket p,float age,boolean detail,Sink s,Seam seam) {
        Vec3 x=p.forward().cross(UP).normalize(),z=p.forward(),o=p.origin();
        switch(p.stage()) {
            case DOMAIN -> {
                float alpha=domainAlpha(age);

                ring(s,o.add(0,.07,0),16,.09,RED,alpha*.75F,detail?64:40);
                ring(s,o.add(0,.08,0),15.7,.025,WHITE,alpha*.45F,detail?64:40);
                domainBoundary(s, o, alpha, detail, age);
                int phase=Math.min(14,(int)(age/10));
                double pulse=age-phase*10,beat=Math.exp(-pulse*.42)*clamp((150-age)/4);
                if (age<9 || phase%5==4) beat*=1.28;
                if (beat<.022) return;
                // Each fifth beat closes the preceding fan. The final cut leaves one horizon.
                double tilt=phase==14?0:(phase<5?.21:phase<10?.76:1.14)*(phase%2==0?1:-1);
                int fan=phase==14?1:phase%5==4?5:phase<5?1:phase<10?2:3;
                for(int j=0;j<fan;j++) {
                    double angle=(j%2==0?tilt:-tilt)+.063*j;
                    Vec3 axis=x.scale(Math.cos(angle)).add(UP.scale(Math.sin(angle)));
                    Vec3 normal=z.cross(axis).normalize();
                    double reach=Math.min(12,(4.45-.2*j)/Math.max(.025,Math.abs(axis.y)));
                    Vec3 center=o.add(z.scale(3.6+1.3*j)).add(0,1.17+j*.12,0);
                    Vec3 left=center.subtract(axis.scale(reach)),right=center.add(axis.scale(reach));
                    double weight=(j==0?1:.54)*(phase%5==4?1.26:1);
                    // A dark bevel, a red-hot seam and a much narrower exposed core.
                    Vec3 d=normal.scale(.092*weight);
                    s.quad(left.subtract(d),left.add(d),right.add(d),right.subtract(d),BLACK,(float)(beat*.59),false);
                    boolean back = ((phase + j) & 1) != 0;
                    seam.stroke(back ? right : left, back ? left : right, 1.46 * weight, (float) beat);
                }
                int cuts=phase==14?0:detail?9:4;
                for(int i=0;i<cuts;i++) {
                    long seed=p.id()+phase*137;
                    double a=noise(seed,i*6)*Math.PI*2, r=Math.sqrt(noise(seed,i*6+1))*12;
                    Vec3 mid=new Vec3(Math.cos(a)*r,-5+noise(seed,i*6+2)*10,Math.sin(a)*r);
                    double direction=Math.atan2(x.z,x.x)+.47*(noise(seed,i*6+3)-.5);
                    Vec3 axis=new Vec3(Math.cos(direction),Math.tan(tilt)*.48+(noise(seed,i*6+4)-.5)*.37,Math.sin(direction)).normalize();
                    double length=8+noise(seed,i*6+5)*6;
                    // Clip each long stroke to the actual cylinder, instead of shortening
                    // every stroke by its midpoint's distance from the outside edge.
                    double horizontal=axis.x*axis.x+axis.z*axis.z;
                    double dot=mid.x*axis.x+mid.z*axis.z;
                    double root=Math.sqrt(dot*dot+horizontal*(16*16-mid.x*mid.x-mid.z*mid.z));
                    double low=Math.max(-length,(-dot-root)/horizontal);
                    double high=Math.min(length,(-dot+root)/horizontal);
                    if(Math.abs(axis.y)>1e-6) {
                        double below=(-6-mid.y)/axis.y,above=(6-mid.y)/axis.y;
                        low=Math.max(low,Math.min(below,above));high=Math.min(high,Math.max(below,above));
                    }
                    Vec3 start=o.add(mid).add(axis.scale(low)),end=o.add(mid).add(axis.scale(high));
                    if (high > low) seam.stroke(start, end, Math.min(.69, (high - low) / 8), (float)(beat * .7));
                }
            }
            case SPACE -> {
                float alpha=(float)clamp(1-age/6);
                Vec3 axis=x.add(UP.scale(.12)).normalize();
                line(s,o.subtract(axis.scale(5)),o.add(axis.scale(5)),z,UP,.045,BLACK,alpha,true);
                line(s,o.subtract(axis.scale(5)),o.add(axis.scale(5)),z,UP,.009,WHITE,alpha,true);
                for(int side:new int[]{-1,1}) {
                    Vec3 edge=o.add(0,side*(.045+age*.012),0);
                    line(s,edge.subtract(axis.scale(5)),edge.add(axis.scale(5)),z,UP,.009,RED,alpha*.7F,true);
                    if(detail)line(s,o.add(0,side*1.3,0).subtract(axis.scale(4)),
                            o.add(0,side*1.3,0).add(axis.scale(4)),z,UP,.006,WHITE,alpha*.35F,true);
                }
            }
            case WHEEL -> {
                float alpha=(float)clamp(1-age/16);if(alpha<=0)return;
                ring(s,o,.7,.08,0xD2BF86,alpha,32);
                for(int i=0;i<8;i++) {
                    double a=i*Math.PI/4+Math.min(age/10,1)*Math.PI/4;
                    Vec3 axis=new Vec3(Math.cos(a),0,Math.sin(a));
                    line(s,o.add(axis.scale(.15)),o.add(axis.scale(1.0)),UP,axis.cross(UP),.035,0xD2BF86,alpha,true);
                }
            }
            case END -> {}
        }
    }
    /** The shrine is open. Mark the two height limits with short inward teeth, leaving the horizon clear. */
    private static void domainBoundary(Sink s, Vec3 o, float alpha, boolean detail, float age) {
        if (alpha <= .005F) return;
        int count = detail ? 32 : 16;
        double pulse = Math.exp(-(age % 10) * .48);
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 side = radial.cross(UP);
            Vec3 rim = o.add(radial.scale(16));
            boolean major = i % (count / 8) == 0;
            double half = major ? .57 : .23;
            double tooth = (major ? .29 : .089) * (1 + .94 * pulse);
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 point = rim.add(0, 6 * sign, 0);
                Vec3 tip = point.add(0, -tooth * sign, 0);
                Vec3 span = side.scale(half);
                s.quad(point.subtract(span), point.add(span), tip.add(span.scale(.08)),
                        tip.subtract(span.scale(.08)), RED, alpha * (.34F + (float)pulse * .44F), true);
            }
        }
    }
    private static void line(Sink s,Vec3 a,Vec3 b,Vec3 x,Vec3 y,double w,int color,float alpha,boolean glow) {
        for(Vec3 axis:new Vec3[]{x,y}) {Vec3 d=axis.scale(w);
            s.quad(a.subtract(d),a.add(d),b.add(d),b.subtract(d),color,alpha,glow);}
    }
    private static void ring(Sink s,Vec3 o,double radius,double width,int color,float alpha,int count) {
        for(int i=0;i<count;i++) {
            double a=i*Math.PI*2/count,b=(i+1)*Math.PI*2/count;
            s.quad(o.add(Math.cos(a)*radius,0,Math.sin(a)*radius),
                    o.add(Math.cos(a)*(radius+width),0,Math.sin(a)*(radius+width)),
                    o.add(Math.cos(b)*(radius+width),0,Math.sin(b)*(radius+width)),
                    o.add(Math.cos(b)*radius,0,Math.sin(b)*radius),color,alpha,true);
        }
    }
}

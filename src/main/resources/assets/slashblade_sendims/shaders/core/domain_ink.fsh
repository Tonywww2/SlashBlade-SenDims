#version 150
// World color after the shader pack resolves, before HUD. Focus.xy is projected, never screen-locked.
uniform sampler2D DiffuseSampler;
uniform sampler2D EdgeSampler;

// Sample a hand-pixelled strip on an integer grid. Only the air outside the blade is filtered.
vec3 pixelEdge(float u, float y, int row) {
    if (abs(u)>=1. || abs(y)>=1.) return vec3(0.);
    ivec2 size=textureSize(EdgeSampler,0);
    int h=max(1,size.y/4);
    ivec2 xy=ivec2((vec2(u,-y)*.5+.5)*vec2(size.x,h));
    xy=clamp(xy,ivec2(0),ivec2(size.x-1,h-1));
    return texelFetch(EdgeSampler,xy+ivec2(0,row*h),0).rgb;
}

uniform float Aspect, Age, Mode, Blur, Invert, Flash, Intensity, Ground;
uniform vec4 Focus;
in vec2 texCoord;
out vec4 fragColor;

const vec3 steel=vec3(1.,.839,.688);
const vec3 shadow=vec3(.028,.006,.015);
const vec3 red=vec3(.99,.092,.026);
const vec3 indigo=vec3(.043,.036,.143);
const vec3 ice=vec3(.80,.89,1.0);
float sat(float x){return clamp(x,0.,1.);}
float lum(vec3 c){return dot(c,vec3(.239,.666,.095));}
float grain(vec2 p){vec3 a=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));a+=dot(a,a.yzx+33.33);return fract((a.x+a.y)*a.z);}
float stroke(float d,float w){return 1.-smoothstep(.23*w,w,abs(d));}
vec2 turn(vec2 p,float a){float s=sin(a),c=cos(a);return vec2(c*p.x+s*p.y,c*p.y-s*p.x);}
vec3 scene(vec2 uv){return texture(DiffuseSampler,clamp(uv,vec2(.001),vec2(.999))).rgb;}
vec3 drag(vec2 uv,vec2 delta,float strength) {
    vec3 col=scene(uv);
    if (strength<.002 || Blur<=0.) return col;
    vec2 m=delta*strength*Blur;
    return col*.45+scene(uv-m*.28)*.25+scene(uv-m*.61)*.19+scene(uv-m)*.11;
}

vec3 iris(vec2 p,vec2 q,vec2 scale,vec3 base,float grainValue) {
    float open=smoothstep(0.,6.,Age),after=max(0.,Age-60.);
    float merge=sat((Age-50.)*.1);
    float collapse=merge*merge;
    float exitFade=1.-smoothstep(62.,70.,Age);
    float radius=max(.005,Focus.z*(.61+.39*min(Age/50.,1.))*open*(1.-collapse));
    float r=length(q),delta=r-radius;
    float beat=exp(-mod(min(Age,59.99),10.)*.77)*(1.-collapse);
    float nearRing=exp(-abs(delta)*20.)*Focus.w;
    float eye=1.-smoothstep(.06,.29,length(p));
    float bend=(.048+.032*beat+.055*collapse)*open*nearRing*(1.-eye*.8);
    vec2 uv=texCoord+clamp(q,-.32,.32)/scale*bend;
    float speed=(beat*.019+.061*smoothstep(54.,60.,Age)*exp(-after*.6))*smoothstep(.16,.7,length(p));
    vec3 col=drag(uv,(texCoord-clamp(Focus.xy,vec2(0.),vec2(1.))),speed);
    float l=lum(col);
    float peel=.19+.4*min(6.,floor(Age/10.)+1.)/6.;
    vec3 blue=mix(vec3(.006,.005,.026),indigo,smoothstep(.04,.42,l));
    blue=mix(blue,ice,smoothstep(.35,.96,l));
    // Keep the original red and cyan orbiting poles in the world layer.
    float poles=smoothstep(.10,.44,max(col.r-col.b,col.b-col.r));
    col=mix(mix(col,blue,peel),col,poles*.85);
    // The last layer sweeps inwards. Keep the inner pupil dark rather than covering the arena.
    float corona=exp(-abs(delta)*42.)*Focus.w*open*(1.-collapse);
    col+=vec3(.16,.32,.92)*corona*(.31+.33*beat);
    col+=ice*exp(-abs(delta)*411.)*Focus.w*open*(1.-collapse)*.28;
    float theta=atan(q.y,q.x+.000001);
    float fibers=grain(vec2(floor(theta*710.),floor(log(.01+r)*9.+Age*.053)));
    float streak=smoothstep(.94,1.,fibers)*smoothstep(.13,.48,r);
    col+=vec3(.34,.42,.89)*streak*(.11+.22*collapse)*Focus.w;
    float arc=stroke(delta,.004)+.18*nearRing;
    col+=ice*arc*open*Focus.w*(1.-collapse)*.47;
    float lens=abs(q.y-q.x*.085)-sqrt(max(0.,radius*radius-q.x*q.x));
    float band=exp(-abs(lens)*164.)*(1.-smoothstep(radius*.7,radius*2.7,abs(q.x)));
    col+=vec3(.28,.29,.89)*band*Focus.w*(1.-collapse)*.68;
    col*=1.-.68*smoothstep(54.,59.98,Age)*(1.-smoothstep(60.,65.,Age))*(1.-.51*eye);
    col+=ice*exp(-r*103.)*collapse*Focus.w;
    if(Age>=60.){
        float k=exp(-after*.67)*Focus.w;
        float beam=.48*exp(-abs(q.y)*43.);
        vec3 horizon=pixelEdge(q.x/(Aspect*.84),q.y/.059,2);
        col+=horizon*k*(.79+.24*Flash)*(1.-smoothstep(.05+after*.73,.13+after*.73,abs(q.x)));
        float wave=stroke(r-after*.094,.009);
        col=mix(col,vec3(1.)-col,Invert*k*.51*smoothstep(.13,.37,l)*(1.-smoothstep(.57,.9,l)));
        col+=Flash*k*(ice*beam+vec3(.53,.38,.92)*wave);
    }
    col+=grainValue*.005;
    return mix(base,col,open*exitFade);
}

vec3 shrine(vec2 p,vec2 scale,vec3 base,float g) {
    float beat=floor(min(Age,149.99)/10.);
    float local=Age-10.*beat;
    float hit=exp(-local*.54);
    float phase=floor(beat/5.);
    float slot=mod(beat,5.);
    bool end=beat>=14.;
    float heavy=(slot==4.||beat==0.)?1.:0.;
    float dir=(mod(beat,2.)<1.?1.:-1.);
    float angle=end?.025:dir*(phase<1.?.19:phase<2.?.76:1.14)+.07*(slot-2.);
    vec2 b=turn(p,angle);
    float line=b.y+.065*b.x*b.x-(end?0.:(slot-2.)*.049);
    float guard=smoothstep(.045,.19,length(p));
    vec2 offset=vec2(cos(angle),sin(angle))*sign(line)*(.004+.009*heavy)*hit*guard/scale;
    vec3 raw=drag(texCoord+offset,p/scale,hit*(.012+heavy*.04)*guard);
    float l=lum(raw);
    // Keep stone, metal and skin readable in the open domain. Warm light lives in its seams.
    float heat=smoothstep(.06,.37,raw.r-max(raw.g,raw.b));
    float shade=.68-.21*smoothstep(.27,1.,l);
    vec3 col=mix(raw,vec3(l),.33)*vec3(1.,.83,.89)*shade;
    col+=shadow*.65;
    col=mix(col,raw*vec3(1.04,.88,.85)+red*.071,heat*.92);
    col+=red*(.021+.044*hit)*smoothstep(.23,.8,length(p))*(1.-heat);
    float px=1./float(textureSize(DiffuseSampler,0).y);
    if (local<7.) {
        float weight=hit*(.79+.32*heavy)*(.33+.67*guard);
        float width=max(.029,px*11.)+.021*heavy;
        float u=b.x*dir;
        float front=mix(-1.22,1.22,smoothstep(0.,1.44,local));
        float edge=abs(line);
        float exposure=exp(-edge*42.);
        float flare=exp(-abs(u-front)*9.);
        vec2 grid=turn((floor(p*221.)+.5)/221.,angle);
        float cutY=grid.y+.065*grid.x*grid.x-(end?0.:(slot-2.)*.049);
        vec3 jagged=pixelEdge(u/(Aspect*.71),cutY/width,3);
        float bevel=exp(-abs(line+width*.34)*169.);
        col*=1.-.61*weight*bevel;
        col+=red*weight*(exposure*.57+.11*exp(-edge*173.));
        col+=jagged*weight*(.8+.36*Flash)*(1.-smoothstep(front+.18,front+.29,u));
        col+=steel*weight*(.36+.35*Flash)*flare*exposure;
        col+=steel*Flash*flare*weight*exp(-edge*98.);
        if (phase>=1. && !end) {
            float opposing=turn(p,-angle).y+.13;
            col+=pixelEdge(-b.x/(Aspect*.68),opposing/(width*.74),3)*weight*.68;
            col+=red*weight*.27*exp(-abs(opposing)*59.);
        }
        if (heavy>.5 || Ground<.5) {
            // Short trails flung from a travelling cut. No HUD-shaped serrated border.
            vec2 cell=vec2(b.x*31.,line*47.);
            float seed=grain(vec2(floor(cell.x),beat));
            float travel=fract(cell.x)-.5;
            float dy=cell.y-(seed-.5)*local*5.+travel*(seed-.5)*3.;
            float spark=exp(-abs(dy)*4.-abs(travel)*7.)*smoothstep(.38,.69,seed);
            col+=steel*spark*weight*1.9*Flash;
        }
        if (end) {
            float contact=stroke(local-1.9,1.8)*exp(-edge*7.);
            col=mix(col,vec3(1.)-col,.32*Invert*contact);
        }
    }
    col+=g*.004;
    float open=.46+.54*smoothstep(0.,6.,Age);
    return mix(base,col,open*(1.-smoothstep(143.,150.,Age)));
}
void main() {
    vec2 scale=vec2(Aspect,1.);
    vec2 p=(texCoord-.5)*scale;
    vec3 base=scene(texCoord);
    float g=grain(gl_FragCoord.xy)-.5;
    vec3 color=Mode<.5?iris(p,(texCoord-Focus.xy)*scale,scale,base,g):shrine(p,scale,base,g);
    color*=1.-.22*smoothstep(.45,1.24,length(p));
    fragColor=vec4(mix(base,color,sat(Intensity)),1.);
}

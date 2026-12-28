#version 150

// Only the caster, after level composition and before HUD.
// 采样实时画面或定格画面，沿线段两侧反向错位，加辉光、色差、褪色发冷和暗角。碎裂阶段不经过这里。
// 线段放在 64×2 的浮点纹理里（原版着色器 JSON 不支持数组 uniform）：
//   第 0 行：端点 a.xy、b.xy（屏幕 uv）；
//   第 1 行：斩痕完整度或裂纹张力、亮度、错位量、斩痕投影半宽或负的裂纹权重。
//   宽度 > 0 为投影到屏幕的世界斩痕：只在线段附近错位，宽度已按深度做了透视；
//   宽度 <= 0 为碎裂裂纹，端点决定伸展范围，张力决定错位。入鞘后权重归零。
uniform sampler2D DiffuseSampler;
uniform sampler2D LineSampler;
uniform float LineCount;
uniform float Darken;
uniform sampler2D HiltSampler;
uniform float Age, Blur, Flash, Invert, Insert;
uniform vec2 Focus;
uniform float Freeze;
uniform float Aspect;

in vec2 texCoord;
out vec4 fragColor;

const vec3 frost = vec3(.60,.91,1.);
const vec3 cobalt = vec3(.035,.31,.86);
const vec3 azure = vec3(.03,.63,1.);
float sat(float x) { return clamp(x,0.,1.); }
float luma(vec3 c) { return dot(c,vec3(.23,.66,.11)); }
vec3 sampleWorld(vec2 p) { return texture(DiffuseSampler,clamp(p,.001,.999)).rgb; }

void main() {
    vec2 scale = vec2(Aspect,1.);
    vec2 v = (texCoord-Focus)*scale;
    float r = length(v);
    float px = 1./float(textureSize(DiffuseSampler,0).y);
    float hit = clamp(floor((Age-8.)*.5),0.,15.);
    float phase = mod(Age-8.,2.);
    float major = (mod(hit,4.)==0. || hit==15.) ? 1. : .52;
    float impact = Age>=8. && Age<40. ? exp(-phase*1.75)*major : 0.;
    float seat = smoothstep(55.65,56.,Age)*exp(-max(0.,Age-56.)*1.65);
    float cold = smoothstep(.1,7.,Age-r*1.3);
    float held = smoothstep(40.,44.,Age);
    float seal = smoothstep(56.,59.,Age);
    vec2 shift = vec2(0.);
    vec2 tilt = vec2(0.);
    float core = 0., rim = 0., spill = 0.;
    float edge = 0., aura = 0., prism = 0., sheen = 0.;
    int count = int(LineCount + .5);
    for (int i=0; i<64; ++i) {
        if (i>=count) break;
        vec4 seg = texelFetch(LineSampler,ivec2(i,0),0);
        vec4 prm = texelFetch(LineSampler,ivec2(i,1),0);
        vec2 ba = (seg.zw-seg.xy)*scale;
        float len = length(ba);
        if (len < .0001 || prm.x <= 0.) continue;
        vec2 dir = ba/len;
        vec2 pa = (texCoord-seg.xy)*scale;
        float along = dot(pa,dir);
        float side = dot(pa,vec2(-dir.y,dir.x));
        float d = abs(side);
        float span = step(0.,along)*step(along,len);
        if (prm.w > 0.) {
            // The core follows the projected ribbon. Its softer falloff reaches the nearby scene.
            float radius = clamp(prm.w*6.5,.014,.105);
            if (span==0. || d>3.5*radius) continue;
            float taper = smoothstep(0.,min(.08,len*.27),min(along,len-along));
            float pressure = exp(-d/max(.0029,prm.w*.91))*taper;
            shift += dir/scale*sign(side)*prm.z*pressure*.39;
            prism = max(prism,pressure*abs(prm.z)*.105);
            float energy = taper*prm.y*(1.-.87*held);
            float width = max(.84*px,prm.w*.32);
            float hot = d/width;
            float haze = d/radius;
            core = max(core,energy*exp(-hot*hot));
            rim = max(rim,energy*exp(-d/max(2.*px,prm.w*1.12)));
            spill += energy*exp(-haze)*(1.-smoothstep(2.5,3.5,haze));
        } else {
            // Adjacent panes bend the scene in different directions, even after the crack has stopped.
            float advance = (prm.x>.998) ? 1. : span;
            float coverage = advance*prm.x;
            tilt += dir*sign(side)*prm.z*coverage;
            shift += dir/scale*sign(side)*prm.z*coverage*1.36;
            if (advance==0. || d>.035) continue;
            float glint = exp(-abs(along/max(len,.001)-fract(float(i)*.71+Age*.063))*22.);
            // Let the outer glass facets open wide. Keep the crossing at the target easy to read.
            float relief = -prm.w*(.60+.40*smoothstep(.025,.19,r));
            float w = max(.00049,px*.69)*(.85+.18*seal+.33*seat)
                    + max(.00099,px*.83)*relief*(.87+.13*glint);
            float power = prm.y*(.49+.56*glint+.17*seal+.06*relief);
            edge = max(edge,power*exp(-d*d/(w*w)));
            aura += power*exp(-d*260.)*.35;
            sheen = max(sheen,glint*exp(-d*240.)*prm.x);
            prism = max(prism,.0018*exp(-d*55.));
        }
    }

    float drag = Blur*smoothstep(.17,.76,r)*(.074*impact+.019*seat);
    vec2 uv = texCoord+clamp(shift,vec2(-.039),vec2(.039));
    vec3 col = sampleWorld(uv);
    if (prism>.00006) {
        vec2 split = (v+vec2(.29,.07))*prism/scale;
        col.r = sampleWorld(uv+split).r;
        col.b = sampleWorld(uv-split).b;
    }
    if (drag>.0002) {
        vec2 velocity = (texCoord-Focus)*drag;
        col = .49*col+.29*sampleWorld(uv-velocity*.39)+.22*sampleWorld(uv-velocity);
    }
    // Hold some of the original material colour. Reserve whites for the cutting edge.
    float l = luma(col);
    vec3 dusk = mix(vec3(l),col,.39-.16*held)*vec3(.50,.63,.79);
    dusk *= (1.-.26*held)*(.93-.27*smoothstep(.24,1.,l));
    dusk += vec3(.005,.019,.043)*(.6+.4*l);
    col = mix(col,dusk,cold);
    col *= 1.-Darken*smoothstep(.27,1.16,r);
    if (held>0.) {
        float angle = dot(tilt,vec2(42.,-28.));
        float plane = clamp(angle,-.42,.33);
        float glint = exp(-abs(v.x*.76+v.y+angle+1.-(Age-40.)*.09)*16.);
        col *= 1.+plane*.68;
        col += frost*(.065+.09*Flash)*glint*smoothstep(.002,.013,length(tilt));
        col = mix(col,vec3(.70,.84,1.)-col,.16*Invert*seal*smoothstep(.25,.68,angle));
    }
    float luminance = 1.-exp(-aura*1.04);
    col += cobalt*luminance*(.81+.18*Flash);
    col += azure*min(.42,.43*edge);
    col += frost*sat(edge*.62+sheen*.27)*(.65+.22*Flash);
    col += vec3(.24,.39,.54)*min(1.,Freeze)*seat*Flash;

    // The lead glint travels with the cut, then leaves a hairline afterimage.
    if (Age>=3. && Age<43.) {
        float a = hit<4.?.16:hit<8.?-.51:hit<12.?.91:.27;
        a = hit==15.?.12:a*(mod(hit,4.)==2.?-.86:1.)+(mod(hit,4.)==3.?.27:0.);
        vec2 tangent = vec2(cos(a),sin(a));
        float u = dot(v,tangent)*(mod(hit,2.)<1.?1.:-1.);
        float y = dot(v,vec2(-tangent.y,tangent.x))+.018*u*u;
        float lead = smoothstep(3.,7.99,Age)*(1.-step(8.,Age));
        float hold = hit==15.?1.-smoothstep(40.,43.,Age):0.;
        float front = -1.13+2.36*smoothstep(0.,.81,phase);
        float glint = exp(-abs(u-front)*9.)*step(8.,Age)*(1.-step(40.,Age));
        float shown = Age<8. || Age>=40. ? 1. : 1.-smoothstep(front-.04,front+.04,u);
        float tail = major*exp(-phase*1.14)*step(8.,Age)*(1.-step(40.,Age));
        float gain = (.23*lead+.25*hold+tail)*shown+.75*glint;
        float width = max(.90*px,.0011+.0016*major+.0012*glint);
        float hot = y/width;
        core = max(core,gain*exp(-hot*hot));
        rim = max(rim,gain*exp(-abs(y)/(.006+.007*major)));
        spill += (.65*gain+.48*impact*shown)*exp(-abs(y)/(.052+.045*major));
    }

    // Compress overlapping light before adding the white edge. Preserve the surface detail
    // under the moving pool of light and let the long cracks take over during the freeze.
    float lift = 1.-exp(-spill*(.90+.34*Flash));
    col += (vec3(.055,.155,.31)+col*vec3(.32,.56,.77))*lift;
    col += (azure*.57+frost*.20)*rim*(.82+.28*Flash);
    col += vec3(.94,.99,1.)*core*(1.02+.36*Flash);
    if (Age>50. && Age<59.) {
        bool macro = Insert>1.5;
        vec2 pivot = Insert<.5 ? Focus : vec2(.5)+(macro?vec2(0.,.018):vec2(.18/Aspect,-.307));
        vec2 p = (texCoord-pivot)*scale;
        if (Insert>.5) {
            vec4 hilt = texture(HiltSampler,texCoord);
            float mask = smoothstep(50.8,51.8,Age)*(1.-smoothstep(57.,59.,Age));
            col *= 1.-mask*(macro?.89:.7*exp(-abs(p.y-.25*p.x)*6.));
            vec3 steel = hilt.rgb*vec3(.9,.98,1.06)+vec3(.02,.04,.08)*luma(hilt.rgb);
            col = mix(col,steel,mask*hilt.a);
        }
        float contactLine = abs(p.y-.26*p.x);
        col += Flash*seat*(frost*1.3*exp(-contactLine*551.-abs(p.x)*4.)
                +azure*exp(-length(p)*16.)+vec3(1.)*exp(-length(p)*82.)*2.5);
    }
    fragColor = vec4(col,1.);
}

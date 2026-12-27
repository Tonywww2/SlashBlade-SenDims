#version 150

uniform sampler2D Sampler0;
uniform float Time;
uniform float Day;
in vec2 q;
flat in float layer;
flat in float aux;
flat in float vertical;
flat in float fade;
out vec4 fragColor;

vec4 boundary() {
    vec3 c = vec3(.36, 1., .76);
    if (layer == 7.) c = vec3(.29, .44, .63);
    if (layer == 9.) c = vec3(1., .59, .13);
    if (layer == 10.) c = vec3(1., .21, .045);
    if (layer == 11.) c = vec3(.76, .39, 1.);
    float stripe = 1. - smoothstep(.005, .93, abs(q.y));
    float glow = .2 + .8 * stripe * stripe;
    if (vertical > .5) glow *= .41 * (1. - abs(q.y));
    if (aux > .5) {
        float warning = .5 + .5 * sin(Time * 8.);
        c = mix(c, vec3(1., .78, .26), .78 * warning);
        glow *= .8 + .48 * warning;
    }
    if (layer == 7.) glow *= .48;
    if (layer == 10.) glow *= 1.12 + .18 * sin(q.x * 6.283 - Time * 9.);
    return vec4(c * glow, min(.86, glow * .82));
}

void main() {
    if (layer >= 6.) {
        fragColor = boundary();
        return;
    }
    vec2 uv = q * vec2(.43103448, -.43103448) + .5;
    vec2 tile = vec2(mod(layer, 3.), floor(layer / 3.));
    vec3 sampleRGB = texture(Sampler0, (uv + tile) / vec2(3., 2.)).rgb;
    float t=Time,r=length(q);
    float x=q.x/max(.001,r);float y=q.y/max(.001,r);
    float strength=1.;
    if(layer==2.){
     float c=x*x-y*y;float s=2.*x*y;
     float v=c*c-s*s;float w=2.*c*s;
     float z=v*cos(t*1.6)+w*sin(t*1.6);
     float wave=sin(x*32.+5.*t)*cos(y*26.-t*2.);
     float spark=sin((x+y)*14.+t*2.)*sin(x*19.-y*23.-t);
     float f=abs(r-.868-.025*wave-.024*z-.012*spark);
     float arm=max(0.,1.-f*56.);
     sampleRGB+=vec3(.31,.24,.64)*arm*arm*max(0.,.47+.8*z+.26*wave);
     float spiral=.874+.009*wave+.014*z;
     float energy=max(0.,1.-abs(r-spiral)*11.);
     sampleRGB+=vec3(.18,.095,.56)*energy*energy*(.47+.3*z);
     strength=.80+.18*z+.12*wave;
    }
    if(layer==1.){
     float h=max(0.,x*cos(t*.86)+y*sin(t*.86));
     float halo=max(0.,1.-abs(r-.72)*8.);
     sampleRGB+=vec3(.058,.044,.16)*halo*halo;
     strength=.91+.38*h*h*h*h;
     if(aux>.5)strength*=smoothstep(.56,.71,r);
    }
    if(layer==0.){
     float sweep=max(0.,1.-abs(q.y-(fract(t*.1875)*1.42-.71))/.14);
     strength=.93+.12*sin(t*2.)+.42*sweep*sweep;
     if(r<.76){
      float u=fract((t+1.7)/8.);
      float aperture=.68*(1.-smoothstep(.50,.90,u));
      vec2 spin=vec2(cos(.065*sin(t*.27)),sin(.065*sin(t*.27)));
      vec2 xy=vec2(dot(q,spin),q.y*spin.x-q.x*spin.y);
      float ray=abs(abs(xy.x)-abs(xy.y));
      float wave1=max(0.,1.-abs(r-aperture)*8.);
      float trail=1.-smoothstep(.0,.026,ray);
      float strength1=smoothstep(.42,.58,u)*(1.-smoothstep(.83,.92,u));
      sampleRGB+=vec3(.47,.72,1.)*trail*strength1*(.10+wave1*wave1*1.35);
      sampleRGB+=vec3(.31,.53,.82)*max(0.,1.-r*3.)*(1.-smoothstep(.0,.115,abs(u-.89)));
     }
    }
    if(layer==3.)strength=.86+.13*sin(t*1.61);
    vec3 rgb = sampleRGB * (strength * fade);
    float a = clamp(max(rgb.r, max(rgb.g, rgb.b)) * (.38 + .46 * clamp(Day, 0., 1.)), 0., .96);
    fragColor = vec4(rgb, a);
}

#version 150
in vec2 ndcPos;
uniform vec3 rayForward, rayRight, rayUp;
uniform float time, breakAmount, fade;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031,.11369,.13787));
    q += dot(q, q.yzx + 19.19);
    return fract((q.x + q.y)*q.z);
}
float jag(float x) {
    vec2 i = vec2(floor(x), 7.);
    return mix(hash(i),hash(i+vec2(1,0)),fract(x))-.5;
}
float fault(float x) {
    return jag(9.*x)+.43*jag(31.*x)+.21*jag(92.*x)+.09*jag(287.*x);
}
float cloud(vec2 p) {
    vec2 i=floor(p), a=fract(p);
    a=a*a*(3.-2.*a);
    return mix(mix(hash(i),hash(i+vec2(1,0)),a.x),
               mix(hash(i+vec2(0,1)),hash(i+1.),a.x),a.y);
}
float mist(vec2 p) {
    float n=0.;
    for(int i=0;i<4;i++) {
        n+=cloud(p)*exp2(-float(i)-1.);
        p=mat2(1.63,1.21,-1.21,1.63)*p+2.71;
    }
    return n;
}
// Vanilla draws a 32x32 moon phase on a 40-unit quad 100 units away.
// Quantize each skybox face before evaluating the shape, independent of stage and FOV.
const float PIXEL = 40.0 / (100.0 * 32.0);
vec2 skyUV(vec3 d) {
    d=normalize(d);
    return vec2(atan(d.x,max(d.y,1e-7))*.63661977237,d.z);
}
float boundary(vec2 uv, float f, float a) {
    float x=uv.x/a;
    if(abs(x)>=1.) return 1.;
    float w=1.25*f/a*(1.-x*x*x*x);
    float width=w+min(.42*w,.16*(1.-w))*(fault(x)-fault(-x));
    float center=min(.23,.90*(1.-width))*fault(.76*x+2.7)*smoothstep(0.,.04,f);
    return abs(uv.y-center)-width;
}
void main() {
    vec3 d=normalize(rayForward+ndcPos.x*rayRight+ndcPos.y*rayUp);
    if (d.y<=0. || fade<=0. || breakAmount<=0.) discard;
    vec3 ad=abs(d);
    vec3 axis=ad.y>=max(ad.x,ad.z) ? vec3(0,1,0) :
              (ad.x>=ad.z ? vec3(1,0,0) : vec3(0,0,1));
    vec3 dx=PIXEL*axis.yzx, dy=PIXEL*axis.zxy;
    vec3 plane=d/dot(ad,axis);
    vec3 cell=axis*sign(d)+(1.-axis)*PIXEL*floor(plane/PIXEL+.5);
    vec2 uv=skyUV(cell);
    float u=uv.x, v=uv.y;
    float f=min(.65,breakAmount);
    float a=min(.997,1.18*pow(f,.27));
    float dist=boundary(uv,f,a);
    float power=smoothstep(0.,.035,f);
    float lengthRay=.43*power;
    if (dist>max(.035,lengthRay)) discard;
    float mask=step(dist,0.);
    // The four cardinal neighbours give a one-cell outline even on vertical steps.
    float rim=0.;
    if (mask>0.) {
        bool edge=boundary(skyUV(cell+dx),f,a)>0. || boundary(skyUV(cell-dx),f,a)>0.
               || boundary(skyUV(cell+dy),f,a)>0. || boundary(skyUV(cell-dy),f,a)>0.;
        rim=edge ? 1. : 0.;
    }
    float glow=exp(-abs(dist)*77.);
    vec3 col=vec3(.43,.15,.87);
    if (mask>0.) {
        vec2 p=skyUV(d)*vec2(4.,7.);
        float gas=mist(p+vec2(.009*time,0.));
        float veins=mist(p*2.4+gas*3.-vec2(0.,time*.014));
        float stars=step(.989,hash(floor(p*33.)))*(1.-smoothstep(.01,.21,length(fract(p*33.)-.5)));
        col=vec3(.025,.009,.081)+vec3(.39,.075,.62)*gas*gas+
            vec3(.44,.18,.57)*smoothstep(.43,.84,veins)*gas+vec3(.84,.75,1.)*stars;
    }
    col+=glow*vec3(.42,.095,.57)+rim*vec3(.64,.86,.66);
    float alpha=max(.98*mask,power*(.55*glow+.5*rim));
    if(dist>0. && dist<lengthRay) {
        // Thin groups of scattered rays from the broken lip toward the horizon.
        float s=u*37.+.21*sin(time*.14+v);
        float beam=pow(.5+jag(s),3.)*(.6+.7*jag(4.*s)+.4*jag(13.*s));
        beam*=.42*(1.-smoothstep(0.,lengthRay,dist))*smoothstep(0.,.12,d.y);
        alpha+=beam*power*(1.-alpha);
        col+=vec3(.24,.19,.18)*beam;
    }
    // Sub-pixel stage zero remains a very faint trace on the fixed grid.
    alpha*=fade*mix(.055,1.,smoothstep(.0002,.006,f));
    if(alpha<.0001) discard;
    fragColor=vec4(min(col,vec3(1.)),min(1.,alpha));
}

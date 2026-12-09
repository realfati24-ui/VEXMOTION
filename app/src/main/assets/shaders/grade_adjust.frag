#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying vec2 vUv;
uniform sampler2D uTex;
// Semua nilai -1..1 (slider -100..100 dibagi 100)
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform float uHighlights;
uniform float uShadows;
uniform float uTemperature;
float luma(vec3 c){return dot(c,vec3(0.299,0.587,0.114));}
void main(){
  vec3 c=texture2D(uTex,vUv).rgb;
  // exposure: +-2 stop
  c*=pow(2.0,uExposure*1.5);
  // temperature: hangat menambah merah, mengurangi biru
  c.r+=uTemperature*0.12; c.b-=uTemperature*0.12; c.g+=uTemperature*0.02;
  // shadows / highlights berdasarkan luma
  float l=clamp(luma(c),0.0,1.0);
  float sh=1.0-smoothstep(0.0,0.55,l);
  float hi=smoothstep(0.45,1.0,l);
  c+=uShadows*0.35*sh;
  c+=uHighlights*0.35*hi;
  // contrast
  c=(c-0.5)*(1.0+uContrast*0.9)+0.5;
  // saturation
  float g=luma(c);
  c=mix(vec3(g),c,1.0+uSaturation);
  gl_FragColor=vec4(clamp(c,0.0,1.0),1.0);
}

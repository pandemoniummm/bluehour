import { Color, ShaderChunk } from 'three';

// #region 새벽 높이 안개 (땅 가까이 짙고 위로 갈수록 옅어진다)
// 거리 안개(scene.fog)는 멀어질수록 고르게 흐려질 뿐이라, 새벽에 땅에 깔린 안개 느낌이 안 난다.
// three.js의 안개 계산에 높이를 더한다. 그리는 물체가 늘지 않아서 부담이 거의 없다
const MIST = {
  // 새벽 안개. 회백색이면 어두운 땅과 그늘이 통째로 들떠서 화면이 허옇게 뜬다. 거리 안개와 같은 계열의 짙은 파랑
  color: '#4F699C',
  strength: 0.4, // 땅 높이에서 가장 짙을 때 덮는 정도 (0~1). 높고 먼 장면에서 건물이 묻히지 않게
  base: 0, // 이 높이(m) 아래는 가장 짙다 (앞마당 높이)
  falloff: 3.2, // 이만큼(m) 올라갈 때마다 옅어진다. 3층 높이쯤이면 거의 걷힌다
  start: 6, // 카메라에서 이 거리(m)까지는 안개가 없다 (바로 앞은 맑게)
  reach: 120, // 이 거리(m)에서 가장 짙어진다 (멀수록 안개가 두껍게 쌓여 보인다)
  // 지하 안개(far 18)처럼 거리 안개가 짧으면 높이 안개를 끈다. 지하는 땅보다 낮아서 켜 두면 온통 뿌옇다
  minFogFar: 50,
};
// #endregion

const num = (n: number) => n.toFixed(4);
let installed = false;

/**
 * 장면의 모든 재질 안개 계산에 높이 안개를 더한다. 재질이 처음 준비(컴파일)되기 전에 한 번만 부른다.
 * 정점마다 월드 높이를 구해 넘기고, 픽셀마다 높이·거리로 안개 진하기를 정해 거리 안개와 겹친다
 */
export function installHeightFog() {
  if (installed) return;
  installed = true;
  const color = new Color(MIST.color); // 셰이더 안 계산용 (선형 색)

  ShaderChunk.fog_pars_vertex = /* glsl */ `
#ifdef USE_FOG
  varying float vFogDepth;
  varying float vFogWorldY;
#endif
`;
  // 보는 쪽 좌표(mvPosition)를 월드 좌표로 되돌려 높이를 얻는다 (카메라 행렬은 회전 + 이동이라 전치로 되돌린다)
  ShaderChunk.fog_vertex = /* glsl */ `
#ifdef USE_FOG
  vFogDepth = - mvPosition.z;
  vFogWorldY = ( transpose( mat3( viewMatrix ) ) * ( mvPosition.xyz - viewMatrix[ 3 ].xyz ) ).y;
#endif
`;
  ShaderChunk.fog_pars_fragment = /* glsl */ `
#ifdef USE_FOG
  uniform vec3 fogColor;
  varying float vFogDepth;
  varying float vFogWorldY;
  #ifdef FOG_EXP2
    uniform float fogDensity;
  #else
    uniform float fogNear;
    uniform float fogFar;
  #endif
#endif
`;
  ShaderChunk.fog_fragment = /* glsl */ `
#ifdef USE_FOG
  #ifdef FOG_EXP2
    float fogFactor = 1.0 - exp( - fogDensity * fogDensity * vFogDepth * vFogDepth );
  #else
    float fogFactor = smoothstep( fogNear, fogFar, vFogDepth );
    float mist = ${num(MIST.strength)}
      * exp( - max( vFogWorldY - ${num(MIST.base)}, 0.0 ) / ${num(MIST.falloff)} )
      * smoothstep( ${num(MIST.start)}, ${num(MIST.reach)}, vFogDepth )
      * step( ${num(MIST.minFogFar)}, fogFar );
    gl_FragColor.rgb = mix( gl_FragColor.rgb, vec3( ${num(color.r)}, ${num(color.g)}, ${num(color.b)} ), mist );
  #endif
  gl_FragColor.rgb = mix( gl_FragColor.rgb, fogColor, fogFactor );
#endif
`;
}

import { useMemo } from 'react';
import { Color } from 'three';
import type { WebGLProgramParametersWithUniforms } from 'three';

/**
 * 창 무늬: 상자 벽면에 창을 바둑판으로 그려 넣는다 (창 하나하나를 물체로 만들지 않는다).
 * 셰이더 안에서 월드 좌표로 칸을 나누니, 상자 크기가 제각각이어도 창 크기가 같다.
 * 칸마다 정해진 난수로 일부 창에만 불을 켠다.
 */
export interface WindowPattern {
  cell: [number, number]; // 창 칸 하나의 폭과 높이(m). 높이는 층 높이
  window: [number, number]; // 칸 안에서 창이 차지하는 비율 (폭, 높이)
  base: number; // 이 높이(m)부터 창이 시작된다 (1층 바닥)
  glass: string; // 꺼진 창 유리색
  lit: [string, string]; // 켜진 창 빛 (차가운 형광등, 따뜻한 스탠드)
  litChance: number; // 불 켜진 창 비율 (0~1)
  glow: number; // 켜진 창 밝기
}

const num = (n: number) => n.toFixed(4);
const vec3 = (hex: string) => {
  const c = new Color(hex); // 셰이더 계산용 선형 색
  return `vec3(${num(c.r)}, ${num(c.g)}, ${num(c.b)})`;
};

/** 재질이 준비될 때 셰이더에 창 무늬를 끼워 넣는 함수와, 무늬마다 다른 프로그램 이름표 */
export function useWindowPattern(p: WindowPattern) {
  return useMemo(() => {
    const key = `windows:${JSON.stringify(p)}`;
    const onBeforeCompile = (shader: WebGLProgramParametersWithUniforms) => {
      shader.vertexShader = shader.vertexShader
        .replace(
          '#include <common>',
          `#include <common>
varying vec3 vWinPos;
varying vec3 vWinNormal;
varying float vWinSeed;`,
        )
        .replace(
          '#include <fog_vertex>',
          `#include <fog_vertex>
// 묶어 그리는 상자(인스턴스)면 상자마다 자리를 반영해 월드 좌표와 면 방향을 구한다
vec4 winWorld = vec4( transformed, 1.0 );
vec3 winNormal = objectNormal;
vec3 winOrigin = vec3( 0.0 );
#ifdef USE_INSTANCING
  winWorld = instanceMatrix * winWorld;
  winNormal = mat3( instanceMatrix ) * winNormal;
  winOrigin = instanceMatrix[ 3 ].xyz;
#endif
winWorld = modelMatrix * winWorld;
vWinPos = winWorld.xyz;
vWinNormal = normalize( mat3( modelMatrix ) * winNormal );
vWinSeed = fract( sin( dot( winOrigin.xz, vec2( 12.9898, 78.233 ) ) ) * 43758.5453 );`,
        );
      shader.fragmentShader = shader.fragmentShader
        .replace(
          '#include <common>',
          `#include <common>
varying vec3 vWinPos;
varying vec3 vWinNormal;
varying float vWinSeed;
// sin을 쓰지 않는 난수: sin에 큰 수를 넣으면 GPU 정밀도 때문에 같은 창 안에서도 값이 튀어 지글거린다
float winHash( vec2 c ) {
  vec3 p = fract( vec3( c.xyx ) * 0.1031 );
  p += dot( p, p.yzx + 33.33 );
  return fract( ( p.x + p.y ) * p.z );
}`,
        )
        .replace(
          '#include <map_fragment>',
          `#include <map_fragment>
// 벽면(옆면)에서만 칸을 나눈다. 면이 x를 보면 z를 따라, z를 보면 x를 따라 늘어선다
float winWall = step( abs( vWinNormal.y ), 0.5 );
float winAlong = abs( vWinNormal.x ) > 0.5 ? vWinPos.z : vWinPos.x;
vec2 winP = vec2( winAlong / ${num(p.cell[0])}, ( vWinPos.y - ${num(p.base)} ) / ${num(p.cell[1])} );
vec2 winCell = floor( winP );
vec2 winF = fract( winP );
vec2 winEdge = ( 1.0 - vec2( ${num(p.window[0])}, ${num(p.window[1])} ) ) / 2.0;
float winIn = winWall * step( 0.0, winP.y )
  * step( winEdge.x, winF.x ) * step( winF.x, 1.0 - winEdge.x )
  * step( winEdge.y, winF.y ) * step( winF.y, 1.0 - winEdge.y );
// 창 번호: 칸 위치, 상자 번호, 면 방향을 모두 정수로 맞춘다 (보간된 값이 조금씩 흔들려도 같은 창은 같은 번호).
// 면 방향은 -1, 0, 1 가운데에서 반올림한다 (경계값에서 내림하면 픽셀마다 번호가 바뀌어 지글거린다)
vec2 winId = winCell + floor( vWinSeed * 97.0 ) + floor( vWinNormal.xz + 0.5 ) * 13.0;
float winLit = winIn * step( ${num(1 - p.litChance)}, winHash( winId ) );
diffuseColor.rgb = mix( diffuseColor.rgb, ${vec3(p.glass)}, winIn );`,
        )
        .replace(
          '#include <emissivemap_fragment>',
          `#include <emissivemap_fragment>
// 켜진 창: 차가운 형광등과 따뜻한 스탠드를 섞고, 창마다 밝기가 조금씩 다르다
float winTone = winHash( winId + 7.0 );
vec3 winLight = mix( ${vec3(p.lit[0])}, ${vec3(p.lit[1])}, step( 0.7, winTone ) );
totalEmissiveRadiance += winLight * winLit * ${num(p.glow)} * ( 0.55 + 0.45 * winHash( winId + 3.0 ) );`,
        );
    };
    return { onBeforeCompile, customProgramCacheKey: () => key };
  }, [p]);
}

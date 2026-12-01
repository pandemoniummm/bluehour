import { ShaderMaterial } from 'three';
import type { Texture } from 'three';

/**
 * 인테리어 매핑: 창 유리 한 장 뒤에 상자 모양 방이 있는 것처럼 그린다.
 * 유리의 각 점에서 카메라 반대 방향으로 광선을 쏴서, 방의 뒷벽·옆벽·천장·바닥 중
 * 어디에 먼저 닿는지 계산하고 그 면의 색을 칠한다. 그래서 비스듬히 보면 방 안쪽이 어긋나 보인다.
 * (레이캐스팅과 같은 생각: 칸 대신 상자 하나, 화면 대신 창 한 장)
 *
 * - 뒷벽: 방 그림 그대로
 * - 천장: 방 그림 맨 위 줄(천장과 형광등)을 깊이 방향으로 늘인다
 * - 바닥: 방 그림 맨 아래 줄을 어둡게
 * - 옆벽: 방 그림 가장자리 세로 줄을 어둡게
 * 창마다 곱하는 밝기는 instanceColor로 받는다 (Instances의 color).
 */

const ROOM_DEPTH = 3; // 창에서 뒷벽까지 거리(m)
const CEILING_ROW = 0.915; // 천장으로 쓸 방 그림 높이 (형광등 줄이 지나간다)
const FLOOR_ROW = 0.05;
const CEILING_SHADE = 0.95;
const FLOOR_SHADE = 0.55;
const SIDE_SHADE = 0.7;
const DEEP_SHADE = 0.7; // 뒤로 갈수록 이만큼까지 어두워진다

const vertexShader = /* glsl */ `
  varying vec2 vUv;
  varying vec3 vView;  // 유리 위 점에서 카메라 쪽 방향 (창 기준 좌표: 오른쪽, 위, 바깥)
  varying vec2 vSize;  // 창 가로·세로 (m)
  varying vec3 vTint;
  void main() {
    vUv = uv;
    mat4 m = modelMatrix;
    #ifdef USE_INSTANCING
      m = modelMatrix * instanceMatrix;
    #endif
    vec3 right = m[0].xyz;
    vec3 up = m[1].xyz;
    vec3 out_ = m[2].xyz;
    vSize = vec2(length(right), length(up));
    vec4 world = m * vec4(position, 1.0);
    vec3 toCamera = cameraPosition - world.xyz;
    vView = vec3(
      dot(toCamera, normalize(right)),
      dot(toCamera, normalize(up)),
      dot(toCamera, normalize(out_))
    );
    #ifdef USE_INSTANCING_COLOR
      vTint = instanceColor;
    #else
      vTint = vec3(1.0);
    #endif
    gl_Position = projectionMatrix * viewMatrix * world;
  }
`;

const fragmentShader = /* glsl */ `
  uniform sampler2D map;
  uniform float depth;
  uniform float opacity;
  varying vec2 vUv;
  varying vec3 vView;
  varying vec2 vSize;
  varying vec3 vTint;

  void main() {
    vec3 p = vec3((vUv - 0.5) * vSize, 0.0);
    vec3 d = normalize(-vView); // 방 안쪽으로
    d.x = sign(d.x) * max(abs(d.x), 1e-4);
    d.y = sign(d.y) * max(abs(d.y), 1e-4);
    d.z = min(d.z, -1e-4);

    vec2 halfSize = vSize * 0.5;
    float tx = (sign(d.x) * halfSize.x - p.x) / d.x;
    float ty = (sign(d.y) * halfSize.y - p.y) / d.y;
    float tz = (-depth - p.z) / d.z;
    float t = min(tx, min(ty, tz));
    vec3 hit = p + d * t;
    vec2 onBack = hit.xy / vSize + 0.5;

    vec3 color;
    if (t == tz) {
      color = texture2D(map, onBack).rgb;
    } else if (t == ty) {
      color = d.y > 0.0
        ? texture2D(map, vec2(onBack.x, ${CEILING_ROW})).rgb * ${CEILING_SHADE}
        : texture2D(map, vec2(onBack.x, ${FLOOR_ROW})).rgb * ${FLOOR_SHADE};
    } else {
      color = texture2D(map, vec2(d.x > 0.0 ? 0.97 : 0.03, onBack.y)).rgb * ${SIDE_SHADE};
    }
    color *= mix(1.0, ${DEEP_SHADE}, clamp(-hit.z / depth, 0.0, 1.0));

    gl_FragColor = vec4(color * vTint, opacity);
    #include <colorspace_fragment>
  }
`;

/**
 * 방 그림 하나로 인테리어 매핑 재질을 만든다.
 * opacity가 1보다 작으면 반투명이라, 아래에 깔린 어두운 유리 반사가 비친다 (불 꺼진 방용).
 */
export function makeInteriorMaterial(map: Texture, opacity = 1) {
  return new ShaderMaterial({
    uniforms: {
      map: { value: map },
      depth: { value: ROOM_DEPTH },
      opacity: { value: opacity },
    },
    vertexShader,
    fragmentShader,
    toneMapped: false,
    transparent: opacity < 1,
    depthWrite: opacity >= 1,
  });
}

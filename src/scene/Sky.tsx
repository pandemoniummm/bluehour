import { useMemo } from 'react';
import { BackSide, Color, Vector2 } from 'three';
import {
  SKY_BELOW,
  SKY_DAWN,
  SKY_HORIZON,
  SKY_MID,
  SKY_ZENITH,
  STAR_COLOR,
} from '@/constants';

const SKY_RADIUS = 450;
const STAR_DISTANCE = 400;
const STAR_RADIUS = 2;
const STAR_GLOW = 9; // 1보다 크면 블룸으로 번진다
// 저녁별(금성)은 건물 왼쪽 위 빈 하늘에 떠 있다 (도시 건물에 가리지 않을 높이)
const STAR_DIRECTION: [number, number, number] = [-0.305, 0.407, -0.862];
// 해가 뜰 쪽 (Exterior.tsx 새벽빛과 같은 방향, 건물 뒤 오른쪽 지평선). 수평 방향만 쓴다
const DAWN_AZIMUTH: [number, number] = [70, -90];
const DAWN_STRENGTH = 0.55; // 살구빛 띠가 지평선 파랑을 덮는 정도

// 지평선은 옅은 파랑, 위로 갈수록 짙은 남색. 해는 아직 지평선 아래에 있다.
const vertexShader = /* glsl */ `
  varying vec3 vDir;
  void main() {
    vDir = normalize(position);
    gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
  }
`;

const fragmentShader = /* glsl */ `
  uniform vec3 zenith;
  uniform vec3 mid;
  uniform vec3 horizon;
  uniform vec3 below;
  uniform vec3 dawn;
  uniform vec2 dawnDir;
  varying vec3 vDir;

  // 방향마다 정해진 난수 (같은 칸은 늘 같은 값)
  float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
  }

  void main() {
    float h = vDir.y;
    vec3 sky = mix(horizon, mid, smoothstep(0.0, 0.22, h));
    sky = mix(sky, zenith, smoothstep(0.18, 0.75, h));

    // 해 뜰 쪽 지평선에만 옅은 살구빛 띠 (그쪽을 볼수록, 지평선에 가까울수록 진하다)
    float facing = max(dot(normalize(vDir.xz + 1e-5), dawnDir), 0.0);
    float band = pow(facing, 3.0) * (1.0 - smoothstep(0.0, 0.16, h));
    sky = mix(sky, dawn, band * ${DAWN_STRENGTH.toFixed(2)});

    // 별: 블루아워라 가장 밝은 몇 개만 머리 위에 남는다 (촘촘하면 한밤중처럼 보인다)
    vec3 cell = floor(vDir * 380.0);
    float star = step(0.9997, hash(cell));
    float twinkle = 0.55 + 0.45 * hash(cell + 7.0);
    sky += vec3(0.85, 0.9, 1.0) * star * twinkle * smoothstep(0.45, 0.8, h);
    vec3 color = h > 0.0 ? sky : mix(horizon * 0.45, below, smoothstep(0.0, -0.1, h));
    gl_FragColor = vec4(color, 1.0);
    #include <colorspace_fragment>
  }
`;

/** 푸른 블루아워 하늘과 저녁별 하나 */
export function Sky() {
  const uniforms = useMemo(
    () => ({
      zenith: { value: new Color(SKY_ZENITH) },
      mid: { value: new Color(SKY_MID) },
      horizon: { value: new Color(SKY_HORIZON) },
      below: { value: new Color(SKY_BELOW) },
      dawn: { value: new Color(SKY_DAWN) },
      dawnDir: { value: new Vector2(...DAWN_AZIMUTH).normalize() },
    }),
    [],
  );
  const star = useMemo(
    () => new Color(STAR_COLOR).multiplyScalar(STAR_GLOW),
    [],
  );

  return (
    <>
      <mesh renderOrder={-1}>
        <sphereGeometry args={[SKY_RADIUS, 48, 24]} />
        <shaderMaterial
          side={BackSide}
          depthWrite={false}
          fog={false}
          uniforms={uniforms}
          vertexShader={vertexShader}
          fragmentShader={fragmentShader}
        />
      </mesh>
      <mesh
        position={
          STAR_DIRECTION.map((v) => v * STAR_DISTANCE) as [
            number,
            number,
            number,
          ]
        }
      >
        <sphereGeometry args={[STAR_RADIUS, 16, 8]} />
        <meshBasicMaterial color={star} toneMapped={false} fog={false} />
      </mesh>
    </>
  );
}

import { useMemo } from 'react';
import { AdditiveBlending, CanvasTexture } from 'three';

type Vec = [number, number, number];

// 빛 웅덩이 그림 한 장을 모든 웅덩이가 같이 쓴다
let shared: CanvasTexture | null = null;

/** 가운데가 밝고 가장자리로 갈수록 투명해지는 둥근 빛 그림 */
function glowTexture() {
  if (shared) return shared;
  const canvas = document.createElement('canvas');
  canvas.width = 128;
  canvas.height = 128;
  const g = canvas.getContext('2d');
  if (g) {
    const grad = g.createRadialGradient(64, 64, 0, 64, 64, 64);
    grad.addColorStop(0, 'rgba(255,255,255,1)');
    grad.addColorStop(0.35, 'rgba(255,255,255,0.45)');
    grad.addColorStop(1, 'rgba(255,255,255,0)');
    g.fillStyle = grad;
    g.fillRect(0, 0, 128, 128);
  }
  shared = new CanvasTexture(canvas);
  return shared;
}

interface GlowPoolProps {
  position: Vec;
  size: number; // 지름(m)
  color: string;
  opacity: number;
}

/**
 * 바닥에 고인 빛 (가로등 아래, 새는 비상등 앞). 진짜 조명 대신 바닥에 빛 그림을 더해 그린다.
 * 진짜 조명은 화면의 모든 점이 하나하나 계산해서 폰에서 무겁다. 이건 바닥 몇 점만 칠한다
 */
export function GlowPool({ position, size, color, opacity }: GlowPoolProps) {
  const map = useMemo(() => glowTexture(), []);
  return (
    <mesh position={position} rotation={[-Math.PI / 2, 0, 0]} renderOrder={1}>
      <planeGeometry args={[size, size]} />
      <meshBasicMaterial
        map={map}
        color={color}
        transparent
        opacity={opacity}
        depthWrite={false}
        blending={AdditiveBlending}
        toneMapped={false}
      />
    </mesh>
  );
}

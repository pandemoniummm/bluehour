import { useMemo } from 'react';
import { Instance, Instances } from '@react-three/drei';
import { Color } from 'three';
import { LAMP_COLOR, TRIM_COLOR } from '@/constants';
import { GlowPool } from './GlowPool';

type Vec = [number, number, number];

// #region 가로등 생김새 (요즘 캠퍼스에 흔한 LED 가로등)
const HEIGHT = 5; // 기둥 높이
const ARM_LENGTH = 1.1;
const ARM_RISE = 0.2; // 팔이 위로 들린 각도(라디안)
const HEAD_REACH = 1.25; // 기둥에서 등갓 가운데까지 거리
const HEAD_TILT = 0.1; // 등갓 바깥쪽이 살짝 들린 각도(라디안)
const GLOW = 6; // 1보다 크면 블룸으로 번진다
// 바닥에 고인 빛 (진짜 조명 대신. 폰에서 조명 하나하나가 화면 전체를 무겁게 한다)
const POOL = { size: 10, opacity: 0.22 };
// #endregion

interface Part {
  position: Vec;
  rotation: Vec;
}

/**
 * 가로등 여러 개. 받침 → 위로 갈수록 가늘어지는 둥근 기둥 → 비스듬히 들린 팔
 * → 얇은 등갓 → 아래쪽만 빛나는 LED 판. 같은 부품은 묶어서 한 번에 그린다.
 * lamps: [x, z] 목록. 등갓은 길(x=0) 쪽을 향한다.
 */
export function StreetLamps({ lamps }: { lamps: [number, number][] }) {
  const parts = useMemo(() => {
    const bases: Part[] = [];
    const poles: Part[] = [];
    const arms: Part[] = [];
    const heads: Part[] = [];
    const leds: Part[] = [];
    const pools: Vec[] = [];
    for (const [x, z] of lamps) {
      const toward = x < 0 ? 1 : -1;
      const headY = HEIGHT + Math.sin(ARM_RISE) * ARM_LENGTH + 0.02;
      bases.push({ position: [x, 0.22, z], rotation: [0, 0, 0] });
      poles.push({ position: [x, HEIGHT / 2, z], rotation: [0, 0, 0] });
      arms.push({
        position: [
          x + toward * Math.cos(ARM_RISE) * (ARM_LENGTH / 2),
          HEIGHT + Math.sin(ARM_RISE) * (ARM_LENGTH / 2),
          z,
        ],
        rotation: [0, 0, -toward * (Math.PI / 2 - ARM_RISE)],
      });
      heads.push({
        position: [x + toward * HEAD_REACH, headY, z],
        rotation: [0, 0, toward * HEAD_TILT],
      });
      leds.push({
        position: [x + toward * HEAD_REACH, headY - 0.056, z],
        rotation: [Math.PI / 2, 0, toward * HEAD_TILT],
      });
      pools.push([x + toward * HEAD_REACH, 0.05, z]);
    }
    return { bases, poles, arms, heads, leds, pools };
  }, [lamps]);

  const glow = useMemo(() => new Color(LAMP_COLOR).multiplyScalar(GLOW), []);

  const metal = (
    <meshStandardMaterial color={TRIM_COLOR} metalness={0.7} roughness={0.35} />
  );

  return (
    <group>
      <Instances limit={parts.bases.length} castShadow>
        <cylinderGeometry args={[0.2, 0.26, 0.45, 16]} />
        {metal}
        {parts.bases.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>
      <Instances limit={parts.poles.length} castShadow>
        <cylinderGeometry args={[0.055, 0.095, HEIGHT, 16]} />
        {metal}
        {parts.poles.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>
      <Instances limit={parts.arms.length} castShadow>
        <cylinderGeometry args={[0.035, 0.05, ARM_LENGTH, 10]} />
        {metal}
        {parts.arms.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>
      <Instances limit={parts.heads.length} castShadow>
        <boxGeometry args={[0.85, 0.1, 0.34]} />
        {metal}
        {parts.heads.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>
      {/* LED 판: 등갓 아래쪽만 빛난다 */}
      <Instances limit={parts.leds.length}>
        <planeGeometry args={[0.7, 0.24]} />
        <meshBasicMaterial color={glow} toneMapped={false} />
        {parts.leds.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>
      {parts.pools.map((p) => (
        <GlowPool
          key={p.join()}
          position={p}
          size={POOL.size}
          color={LAMP_COLOR}
          opacity={POOL.opacity}
        />
      ))}
    </group>
  );
}

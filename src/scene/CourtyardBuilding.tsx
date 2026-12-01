import { useMemo } from 'react';
import { Instance, Instances } from '@react-three/drei';
import {
  BRICK_TINT,
  CREAM_TINT,
  FLOOR_HEIGHT,
  LEDGE_COLOR,
  PLAZA_COLOR,
} from '@/constants';
import { Boxes } from './Boxes';
import type { Box } from './Boxes';
import {
  makeTiledBox,
  makeTiledPlane,
  useBrick,
  useConcrete,
  usePavement,
} from './textures';
import { useWindowPattern } from './windowPattern';
import type { WindowPattern } from './windowPattern';

type Vec = [number, number, number];

// #region 안뜰 건너편 동 (실제 안뜰 사진: 공학관 왼쪽 동 맞은편에 길게 선 동, 끝에 선큰 광장)
// 아래 두 층은 붉은 벽돌에 키 큰 창, 위층은 크림색 콘크리트에 띠 창. 공학관 쪽(+x)을 본다
const OPPOSITE = { x0: -60, x1: -42, z0: -10, z1: 34, floors: 7 };
const BRICK_FLOORS = 2;
const PARAPET = 0.9; // 옥상 난간 높이
const LEDGE = { depth: 0.5, height: 0.22 }; // 층마다 튀어나온 차양 띠
const CONCRETE_TILE = 4; // 콘크리트 사진 한 장이 덮는 길이(m)
// 두 동 사이 안뜰 바닥 (공학관 앞마당 헤링본과 이어진다)
const COURTYARD = { x0: OPPOSITE.x1, x1: -30, z0: OPPOSITE.z0, z1: 60 };
const PAVEMENT_TILE = 1.8;
// 구름다리: 공학관 왼쪽 동 서쪽 벽(x = -30)에서 건너편 동까지, 3층 높이의 철골 통로
const BRIDGE = {
  x0: OPPOSITE.x1,
  x1: -30,
  z: -2,
  floor: 3,
  width: 2.4,
  height: 2.6,
  rail: 1.1, // 난간 높이
  post: 2, // 기둥 간격(m)
};
const STEEL = '#5E6A80';
// #endregion

// #region 창 무늬 (월드 좌표로 칸을 나눈다. 층 높이는 공학관과 같다)
// 블루아워라 불은 거의 꺼졌다 (봉쇄된 건 공학관만이지만 새벽이라 이 동도 거의 비었다)
const UPPER_WINDOWS: WindowPattern = {
  cell: [2.3, FLOOR_HEIGHT],
  window: [0.94, 0.48],
  base: 0,
  glass: '#22324F',
  lit: ['#BFD8FF', '#FFC987'],
  litChance: 0.05,
  glow: 0.9, // 1보다 조금 낮게: 하얗게 타지 않고 창 색이 남는다
};
const BRICK_WINDOWS: WindowPattern = {
  ...UPPER_WINDOWS,
  cell: [2.8, FLOOR_HEIGHT],
  window: [0.62, 0.72],
};
// #endregion

/**
 * 안뜰 건너편 동과 구름다리, 두 동 사이 안뜰 바닥.
 * 실제 학교 안뜰처럼 공학관과 마주 보며 길게 서서, 선큰 광장이 두 동 사이 안뜰 끝에 놓인다.
 * 학교 이름·간판은 넣지 않는다.
 */
export function CourtyardBuilding() {
  const concrete = useConcrete();
  const brick = useBrick();
  const pavement = usePavement();
  const upperWindows = useWindowPattern(UPPER_WINDOWS);
  const brickWindows = useWindowPattern(BRICK_WINDOWS);

  const parts = useMemo(() => {
    const width = OPPOSITE.x1 - OPPOSITE.x0;
    const depth = OPPOSITE.z1 - OPPOSITE.z0;
    const midX = (OPPOSITE.x0 + OPPOSITE.x1) / 2;
    const midZ = (OPPOSITE.z0 + OPPOSITE.z1) / 2;
    const brickTop = BRICK_FLOORS * FLOOR_HEIGHT;
    const top = OPPOSITE.floors * FLOOR_HEIGHT;

    // 층마다 차양 띠 (크림색 층 바닥 높이마다)와 옥상 난간
    const ledges: Box[] = [];
    for (let f = BRICK_FLOORS; f <= OPPOSITE.floors; f++) {
      ledges.push({
        position: [midX, f * FLOOR_HEIGHT, midZ],
        scale: [width + LEDGE.depth * 2, LEDGE.height, depth + LEDGE.depth * 2],
      });
    }
    ledges.push({
      position: [midX, top + PARAPET / 2, midZ],
      scale: [width + 0.1, PARAPET, depth + 0.1],
    });

    // 구름다리: 바닥판, 지붕, 양옆 난간 띠와 기둥
    const length = BRIDGE.x1 - BRIDGE.x0;
    const bridgeX = (BRIDGE.x0 + BRIDGE.x1) / 2;
    const deckY = (BRIDGE.floor - 1) * FLOOR_HEIGHT;
    const bridge: Box[] = [
      {
        position: [bridgeX, deckY, BRIDGE.z],
        scale: [length, 0.3, BRIDGE.width],
      },
      {
        position: [bridgeX, deckY + BRIDGE.height, BRIDGE.z],
        scale: [length + 0.6, 0.2, BRIDGE.width + 0.4],
      },
    ];
    const diagonals: { position: Vec; rotation: Vec; scale: Vec }[] = [];
    for (const side of [-1, 1]) {
      const z = BRIDGE.z + (side * BRIDGE.width) / 2;
      // 난간 위 띠와 지붕 아래 띠
      for (const y of [deckY + BRIDGE.rail, deckY + BRIDGE.height - 0.15]) {
        bridge.push({ position: [bridgeX, y, z], scale: [length, 0.08, 0.08] });
      }
      const posts = Math.round(length / BRIDGE.post);
      for (let k = 0; k <= posts; k++) {
        const x = BRIDGE.x0 + (k / posts) * length;
        bridge.push({
          position: [x, deckY + BRIDGE.height / 2, z],
          scale: [0.1, BRIDGE.height, 0.1],
        });
        if (k === posts) continue;
        // 기둥 사이 난간에 X자 버팀대
        const span = length / posts;
        const rise = BRIDGE.rail - 0.15;
        const angle = Math.atan2(rise, span);
        const bar = Math.hypot(rise, span);
        for (const flip of [1, -1]) {
          diagonals.push({
            position: [x + span / 2, deckY + 0.15 + rise / 2, z],
            rotation: [0, 0, flip * angle],
            scale: [bar, 0.04, 0.04],
          });
        }
      }
    }

    return {
      upper: {
        position: [midX, (brickTop + top) / 2, midZ] as Vec,
        geometry: makeTiledBox(width, top - brickTop, depth, CONCRETE_TILE),
      },
      lower: {
        position: [midX, brickTop / 2, midZ] as Vec,
        geometry: makeTiledBox(width + 0.2, brickTop, depth + 0.2, 1),
      },
      ledges,
      bridge,
      diagonals,
      courtyard: makeTiledPlane(
        COURTYARD.x1 - COURTYARD.x0,
        COURTYARD.z1 - COURTYARD.z0,
        PAVEMENT_TILE,
      ),
    };
  }, []);

  return (
    <group>
      <mesh
        position={parts.upper.position}
        geometry={parts.upper.geometry}
        castShadow
        receiveShadow
      >
        <meshStandardMaterial
          {...concrete}
          color={CREAM_TINT}
          roughness={0.95}
          {...upperWindows}
        />
      </mesh>
      <mesh
        position={parts.lower.position}
        geometry={parts.lower.geometry}
        castShadow
        receiveShadow
      >
        <meshStandardMaterial
          {...brick}
          color={BRICK_TINT}
          roughness={0.95}
          {...brickWindows}
        />
      </mesh>
      <Boxes boxes={parts.ledges} castShadow receiveShadow>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.85} />
      </Boxes>

      <Boxes boxes={parts.bridge} castShadow>
        <meshStandardMaterial color={STEEL} roughness={0.5} metalness={0.5} />
      </Boxes>
      <Instances limit={parts.diagonals.length}>
        <boxGeometry args={[1, 1, 1]} />
        <meshStandardMaterial color={STEEL} roughness={0.5} metalness={0.5} />
        {parts.diagonals.map((d) => (
          <Instance
            key={`${d.position.join()}|${d.rotation[2]}`}
            position={d.position}
            rotation={d.rotation}
            scale={d.scale}
          />
        ))}
      </Instances>

      {/* 두 동 사이 안뜰 바닥 */}
      <mesh
        position={[
          (COURTYARD.x0 + COURTYARD.x1) / 2,
          0.02,
          (COURTYARD.z0 + COURTYARD.z1) / 2,
        ]}
        rotation={[-Math.PI / 2, 0, 0]}
        geometry={parts.courtyard}
        receiveShadow
      >
        <meshStandardMaterial
          {...pavement}
          color={PLAZA_COLOR}
          roughness={0.85}
        />
      </mesh>
    </group>
  );
}

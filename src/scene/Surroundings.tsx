import { useMemo } from 'react';
import { Instance, Instances } from '@react-three/drei';
import {
  DoubleSide,
  Euler,
  Path,
  Quaternion,
  Shape,
  ShapeGeometry,
  Vector3,
} from 'three';
import {
  BRICK_TINT,
  CITY_COLOR,
  GROUND_COLOR,
  LEAF_TINT,
  LEDGE_COLOR,
  MOUNTAIN_COLOR,
  PLAZA_COLOR,
  SHRUB_COLOR,
  TREE_COLOR,
  WOOD_COLOR,
} from '@/constants';
import { Boxes } from './Boxes';
import { StreetLamps } from './StreetLamps';
import { COURT_AREA } from './SunkenCourt';
import type { Box } from './Boxes';
import { useWindowPattern } from './windowPattern';
import type { WindowPattern } from './windowPattern';
import {
  makeTiledBox,
  useBrick,
  useLeafTexture,
  usePavement,
} from './textures';

type Vec = [number, number, number];

// #region 배치 (엔딩 그림처럼 정문, 가로등, 나무, 뒤의 도시)
const PLAZA = { width: 60, from: 3.5, to: 60 }; // 건물 앞에서 정문 밖까지 깔린 앞마당
const LAMPS: [number, number][] = [
  [-7.5, 14],
  [7.5, 14],
  [-7.5, 20],
  [7.5, 20],
];
const TREES: [number, number, number][] = [
  // x, z, 크기
  [-24, 21, 1.05],
  [15, 21, 0.95],
  [-28, 19, 1.3],
  [-14, 27, 1],
  [-22, 31, 1.4],
  [-27, 46, 1.2],
  [21, 22, 1.4],
  [15, 29, 1],
  [24, 35, 1.3],
  [18, 44, 1.1],
  [-33, 14, 1.5], // 서버실로 수직으로 내려가는 길(-28, 7.5)을 비켜 선다
  [32, 9, 1.4],
  [13, 27, 1.35], // 첫 화면 오른쪽 가장자리에 잎이 걸치는 가까운 나무
];
// 나무 한 그루의 잎 덩어리: 줄기 기준 위치와 반지름
const TRUNK_TOP = 2.4; // 줄기에서 가지가 갈라지는 높이 (나무 크기 1 기준)
const CARDS_PER_CLUSTER = 16; // 잎 뭉치 하나에 겹치는 잎사귀 판 수
const CARD_SIZE = 1.15; // 잎사귀 판 크기 (뭉치 반지름 기준)
const CANOPY: [number, number, number, number][] = [
  [0, 3.4, 0, 1.6],
  [0.9, 2.9, 0.4, 1.2],
  [-0.8, 3, -0.3, 1.3],
  [0.2, 4.4, -0.2, 1.1],
  [-0.4, 3.9, 0.8, 0.9],
  [0.8, 3.8, -0.7, 0.95],
  [-1.1, 2.6, 0.6, 0.8],
  [0.1, 5.1, 0.3, 0.7],
];
const GROUND_SIZE = 450; // 땅 판의 절반 크기
const PLAZA_TILE = 1.8; // 헤링본 사진 한 장이 덮는 길이(m)
const PLAZA_ROUGHNESS = 0.85; // 거칠기 사진에 곱한다
// 벽돌 화단: 가운데 x, z, 가로, 세로, 높이, 앞에 벤치를 붙이는지
// 공학관 앞마당처럼 크기와 높이를 조금씩 다르게 하고, 벤치는 벽돌 받침 위에 나무 살을 얹는다
type Planter = [number, number, number, number, number, boolean];
const PLANTERS: Planter[] = [
  // 실제 안뜰처럼 공학관 밑동 쪽에 늘어선다. 왼쪽(안뜰 끝)은 선큰 광장 자리라 비운다
  [16.5, 9.5, 9, 3, 0.9, true],
  [21, 14.5, 5, 2.6, 0.7, true],
  [12, 16.5, 6.5, 2.4, 0.8, true],
];
const COPING = 0.08; // 화단 윗면 콘크리트 마감 두께
const BENCH_DEPTH = 0.5;
const BENCH_PLINTH = 0.38; // 벤치 받침(벽돌) 높이
const BENCH_SLATS = 5; // 나무 살 수
const BENCH_INSET = 0.3; // 벤치 양 끝이 화단보다 안쪽으로 들어간 길이
const SHRUB_SPACING = 1.5; // 화단 위 둥근 관목 사이 거리
const SHRUB_CARDS = 40; // 관목 하나를 덮는 잎사귀 판 수
const SHRUB_CARD_SIZE = 0.6;
// 둥근 나무 벤치를 두른 가로수 (TREES의 첫 두 그루)
const TREE_BENCH_SIZE = 2.6;
// 주변 주택가: 낮은 집이 빽빽하고, 아파트가 드문드문 (뒤로 갈수록 비탈이라 높아진다)
const HOUSE_COUNT = 220;
const HOUSE_NEAR = 45;
const HOUSE_FAR = 190;
const APARTMENT_CHANCE = 0.08;
const SLOPE = 0.12; // 건물 뒤쪽으로 1m 갈 때 땅이 오르는 높이
const SLOPE_START = 40; // 건물 뒤 이 거리부터 비탈
// 안뜰 건너편 동 자리 (CourtyardBuilding.tsx). 주택가를 여기엔 세우지 않는다
const OPPOSITE_CLEAR = { x0: -75, x1: -35, z0: -25, z1: 50 };
// 주택가 창: 새벽이라 드문드문만 켜져 있다 (집집마다 아침 준비)
const CITY_WINDOWS: WindowPattern = {
  cell: [3.4, 3],
  window: [0.5, 0.45],
  base: 0.4,
  glass: '#141E33',
  // 멀리서 벽은 안개에 녹는데 밝은 창만 남으면 흰 쪽지가 허공에 뜬 것처럼 보인다.
  // 그래서 드물게, 어둡고 따뜻하게 켠다
  lit: ['#8FAAD6', '#E2AE70'],
  litChance: 0.07,
  glow: 0.7,
};
// 뒷산 능선: 낮고 길게 이어지는 산줄기를 겹겹이 세운다 (뾰족한 봉우리는 판자처럼 보인다).
// 가운데 자리, 돌린 각도(라디안, 장면 가운데를 보게), 폭, 높이, 굴곡 난수
type Ridge = {
  position: Vec;
  turn: number;
  width: number;
  height: number;
  seed: number;
};
const RIDGES: Ridge[] = [
  { position: [0, -2, -150], turn: 0, width: 520, height: 45, seed: 1 },
  { position: [30, -2, -230], turn: 0, width: 760, height: 85, seed: 2 },
  {
    position: [-210, -2, 0],
    turn: Math.PI / 2,
    width: 700,
    height: 60,
    seed: 3,
  },
  {
    position: [220, -2, -20],
    turn: -Math.PI / 2,
    width: 700,
    height: 50,
    seed: 4,
  },
];
const RIDGE_STEP = 8; // 능선 윗선을 이 간격(m)마다 짚는다
// #endregion

/** 매번 같은 값이 나오는 난수 (새로고침해도 도시 모양이 그대로) */
function seeded(seed: number) {
  let s = seed;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

/**
 * 선큰 광장 자리를 뚫은 직사각형 바닥 (x0~x1, z0~z1).
 * 모양은 세워서 만들고 눕혀 깔기 때문에, 모양의 y가 땅의 -z가 된다.
 * tile을 주면 질감이 실제 크기만큼 반복된다 (질감 한 장이 덮는 길이, m).
 */
function groundWithCourtHole(
  x0: number,
  x1: number,
  z0: number,
  z1: number,
  tile = 1,
) {
  const rect = (path: Path, a: number, b: number, c: number, d: number) => {
    path.moveTo(a, -c);
    path.lineTo(b, -c);
    path.lineTo(b, -d);
    path.lineTo(a, -d);
    path.closePath();
  };
  const shape = new Shape();
  rect(shape, x0, x1, z0, z1);
  const hole = new Path();
  rect(hole, COURT_AREA.x0, COURT_AREA.x1, COURT_AREA.z0, COURT_AREA.z1);
  shape.holes.push(hole);
  const geometry = new ShapeGeometry(shape);
  const uv = geometry.attributes.uv;
  for (let i = 0; i < uv.count; i++) {
    uv.setXY(i, uv.getX(i) / tile, uv.getY(i) / tile);
  }
  return geometry;
}

/** 앞마당 헤링본 벽돌 바닥 (선큰 광장 자리는 뚫려 있다) */
function Plaza() {
  const pavement = usePavement();
  const geometry = useMemo(
    () =>
      groundWithCourtHole(
        -PLAZA.width / 2,
        PLAZA.width / 2,
        PLAZA.from,
        PLAZA.to,
        PLAZA_TILE,
      ),
    [],
  );
  return (
    <mesh
      rotation={[-Math.PI / 2, 0, 0]}
      position={[0, 0.02, 0]}
      geometry={geometry}
      castShadow
      receiveShadow
    >
      <meshStandardMaterial
        {...pavement}
        color={PLAZA_COLOR}
        roughness={PLAZA_ROUGHNESS}
      />
    </mesh>
  );
}

/** 벤치 받침 위치와 크기 (화단 앞면에 붙는다) */
function plinthOf([x, z, w, d]: Planter): Box {
  return {
    position: [x, BENCH_PLINTH / 2, z + d / 2 + BENCH_DEPTH / 2],
    scale: [w - BENCH_INSET * 2, BENCH_PLINTH, BENCH_DEPTH],
  };
}

/** 벽돌 화단과 벤치 받침 (벽돌 질감은 실제 크기만큼 반복) */
function Planters() {
  const brick = useBrick();
  const bricks = useMemo(
    () => [
      ...PLANTERS.map(([x, z, w, d, h]) => ({
        position: [x, h / 2, z] as Vec,
        scale: [w, h, d] as Vec,
      })),
      ...PLANTERS.filter((p) => p[5]).map(plinthOf),
    ],
    [],
  );
  const geometries = useMemo(
    () => bricks.map((b) => makeTiledBox(...b.scale, 1)),
    [bricks],
  );
  return (
    <group>
      {bricks.map((b, i) => (
        <mesh
          key={b.position.join()}
          position={b.position}
          geometry={geometries[i]}
          castShadow
          receiveShadow
        >
          <meshStandardMaterial
            {...brick}
            color={BRICK_TINT}
            roughness={0.95}
          />
        </mesh>
      ))}
    </group>
  );
}

/** 벤치 받침 위에 얹은 나무 살 (사이사이 틈이 있다) */
function benchSlats(planter: Planter): Box[] {
  const [x, z, w, d] = planter;
  const pitch = BENCH_DEPTH / BENCH_SLATS;
  return Array.from({ length: BENCH_SLATS }, (_, i) => ({
    position: [x, BENCH_PLINTH + 0.03, z + d / 2 + pitch * (i + 0.5)] as Vec,
    scale: [w - BENCH_INSET * 2 + 0.1, 0.05, pitch - 0.025] as Vec,
  }));
}

/** 화단 윗면 가장자리의 콘크리트 마감 */
function copingOf([x, z, w, d, h]: Planter): Box {
  return {
    position: [x, h + COPING / 2, z],
    scale: [w + 0.12, COPING, d + 0.12],
  };
}

/** 나무를 네모나게 두른 벤치: 판 네 장과 다리 */
function treeBench(x: number, z: number): Box[] {
  const half = TREE_BENCH_SIZE / 2;
  const boards: Box[] = [
    { position: [x, 0.45, z - half], scale: [TREE_BENCH_SIZE, 0.1, 0.5] },
    { position: [x, 0.45, z + half], scale: [TREE_BENCH_SIZE, 0.1, 0.5] },
    { position: [x - half, 0.45, z], scale: [0.5, 0.1, TREE_BENCH_SIZE] },
    { position: [x + half, 0.45, z], scale: [0.5, 0.1, TREE_BENCH_SIZE] },
  ];
  const legs: Box[] = [-1, 1].flatMap((sx) =>
    [-1, 1].map((sz) => ({
      position: [x + sx * half, 0.2, z + sz * half] as Vec,
      scale: [0.3, 0.4, 0.3] as Vec,
    })),
  );
  return [...boards, ...legs];
}

/** 능선 하나: 윗선이 굽이치는 판 (아랫선은 땅 밑) */
function makeRidge({ width, height, seed }: Ridge) {
  const shape = new Shape();
  shape.moveTo(-width / 2, 0);
  for (let x = -width / 2; x <= width / 2; x += RIDGE_STEP) {
    const y =
      height *
      (0.55 +
        0.25 * Math.sin(x * 0.011 + seed) +
        0.15 * Math.sin(x * 0.027 + seed * 2.3) +
        0.05 * Math.sin(x * 0.07 + seed * 4.1));
    shape.lineTo(x, y);
  }
  shape.lineTo(width / 2, 0);
  shape.closePath();
  return new ShapeGeometry(shape);
}

/** 안뜰, 가로등, 나무, 주변 주택가와 뒷산. 같은 모양은 묶어서 한 번에 그린다. */
export function Surroundings() {
  const parts = useMemo(() => {
    // 주변 주택가. 공학관 앞(카메라 쪽)은 비워 둔다
    const random = seeded(85);
    const houses: Box[] = [];
    while (houses.length < HOUSE_COUNT) {
      const angle = random() * Math.PI * 2;
      const distance = HOUSE_NEAR + random() * (HOUSE_FAR - HOUSE_NEAR);
      const x = Math.cos(angle) * distance;
      const z = Math.sin(angle) * distance;
      if (z > -10 && Math.abs(x) < 55) continue; // 안뜰과 카메라 앞
      const o = OPPOSITE_CLEAR;
      if (x > o.x0 && x < o.x1 && z > o.z0 && z < o.z1) continue;
      const apartment = random() < APARTMENT_CHANCE;
      const height = apartment ? 25 + random() * 25 : 4 + random() * 9;
      const ground = Math.max(0, (-z - SLOPE_START) * SLOPE);
      houses.push({
        position: [x, ground + height / 2, z],
        scale: apartment
          ? [12 + random() * 6, height, 10]
          : [6 + random() * 8, height, 6 + random() * 8],
      });
    }

    // 나무: 줄기, 잎 뭉치마다 뻗은 가지, 잎사귀 그림을 붙인 판들
    const trunks: { position: Vec; scale: number }[] = [];
    const branches: { position: Vec; rotation: Vec; scale: Vec }[] = [];
    const leaves: { position: Vec; rotation: Vec; scale: number }[] = [];
    const leafRandom = seeded(31);
    const up = new Vector3(0, 1, 0);
    const turn = new Quaternion();
    const angles = new Euler();
    for (const [x, z, size] of TREES) {
      trunks.push({ position: [x, 1.3 * size, z], scale: size });
      const fork = new Vector3(x, TRUNK_TOP * size, z);
      for (const [cx, cy, cz, r] of CANOPY) {
        const center = new Vector3(x + cx * size, cy * size, z + cz * size);
        // 줄기 끝에서 잎 뭉치 가운데로 가지 하나
        const reach = center.clone().sub(fork);
        turn.setFromUnitVectors(up, reach.clone().normalize());
        angles.setFromQuaternion(turn);
        branches.push({
          position: fork
            .clone()
            .add(reach.clone().multiplyScalar(0.5))
            .toArray(),
          rotation: [angles.x, angles.y, angles.z],
          scale: [size, reach.length(), size],
        });
        // 잎 뭉치 안에 판을 아무 방향으로 흩뿌린다
        for (let k = 0; k < CARDS_PER_CLUSTER; k++) {
          const a = leafRandom() * Math.PI * 2;
          const b = Math.acos(2 * leafRandom() - 1);
          const d = Math.cbrt(leafRandom()) * r * size * 0.85;
          leaves.push({
            position: [
              center.x + Math.sin(b) * Math.cos(a) * d,
              center.y + Math.cos(b) * d * 0.8,
              center.z + Math.sin(b) * Math.sin(a) * d,
            ],
            rotation: [
              leafRandom() * Math.PI,
              leafRandom() * Math.PI,
              leafRandom() * Math.PI,
            ],
            scale: r * size * CARD_SIZE,
          });
        }
      }
    }

    return {
      houses,
      trunks,
      leaves,
      branches,
      furniture: [
        ...PLANTERS.filter((p) => p[5]).flatMap(benchSlats),
        ...TREES.slice(0, 2).flatMap(([x, z]) => treeBench(x, z)),
      ],
      copings: PLANTERS.map(copingOf),
      // 관목: 화단마다 크기와 간격, 위치가 조금씩 다르다
      shrubs: PLANTERS.flatMap(([x, z, w, d, h]) => {
        const random = seeded(Math.round(x * 13 + z * 7 + 101));
        const list: { position: Vec; scale: Vec }[] = [];
        let at = x - w / 2 + 0.6;
        while (at < x + w / 2 - 0.5) {
          const size = 0.7 + random() * 0.5;
          list.push({
            position: [at, h + 0.3 * size, z + (random() - 0.5) * d * 0.3],
            scale: [
              size,
              0.55 * size + random() * 0.2,
              d * (0.3 + random() * 0.12),
            ],
          });
          at += SHRUB_SPACING * (0.75 + random() * 0.5);
        }
        return list;
      }),
    };
  }, []);

  // 관목 겉을 덮는 잎사귀 판: 둥근 덤불 겉면 근처에 흩뿌린다
  const shrubLeaves = useMemo(() => {
    const random = seeded(53);
    return parts.shrubs.flatMap(
      ({ position: [x, y, z], scale: [sx, sy, sz] }) =>
        Array.from({ length: SHRUB_CARDS }, () => {
          const a = random() * Math.PI * 2;
          const b = Math.acos(2 * random() - 1);
          const d = 0.75 + random() * 0.35; // 겉면 근처
          return {
            position: [
              x + Math.sin(b) * Math.cos(a) * sx * d,
              y + Math.abs(Math.cos(b)) * sy * d * 0.9, // 아래쪽은 화단에 묻힌다
              z + Math.sin(b) * Math.sin(a) * sz * d,
            ] as Vec,
            rotation: [
              random() * Math.PI,
              random() * Math.PI,
              random() * Math.PI,
            ] as Vec,
            scale: SHRUB_CARD_SIZE,
          };
        }),
    );
  }, [parts.shrubs]);

  const leafTexture = useLeafTexture();
  const cityWindows = useWindowPattern(CITY_WINDOWS);
  const ridges = useMemo(() => RIDGES.map(makeRidge), []);
  const ground = useMemo(
    () =>
      groundWithCourtHole(-GROUND_SIZE, GROUND_SIZE, -GROUND_SIZE, GROUND_SIZE),
    [],
  );

  return (
    <group>
      {/* 땅: 선큰 광장 자리만 뚫려 있다. 그림자도 드리워서 지하에 하늘빛이 새어 들지 않게 한다 */}
      <mesh
        rotation={[-Math.PI / 2, 0, 0]}
        geometry={ground}
        castShadow
        receiveShadow
      >
        <meshStandardMaterial color={GROUND_COLOR} roughness={0.95} />
      </mesh>

      <Plaza />
      <Planters />
      <Boxes boxes={parts.copings} castShadow receiveShadow>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.85} />
      </Boxes>
      <Boxes boxes={parts.furniture} castShadow>
        <meshStandardMaterial color={WOOD_COLOR} roughness={0.8} />
      </Boxes>
      {/* 관목: 어두운 속 덩어리(빈틈 메움) 위에 잎사귀 판을 촘촘히 덮는다 */}
      <Instances limit={parts.shrubs.length} castShadow>
        <icosahedronGeometry args={[0.8, 1]} />
        <meshStandardMaterial color={SHRUB_COLOR} roughness={1} />
        {parts.shrubs.map((b) => (
          <Instance
            key={b.position.join()}
            position={b.position}
            scale={b.scale}
          />
        ))}
      </Instances>
      <Instances limit={shrubLeaves.length}>
        <planeGeometry args={[1, 1]} />
        <meshStandardMaterial
          map={leafTexture}
          color={LEAF_TINT}
          alphaTest={0.5}
          side={DoubleSide}
          roughness={1}
        />
        {shrubLeaves.map((l) => (
          <Instance
            key={l.position.join()}
            position={l.position}
            rotation={l.rotation}
            scale={l.scale}
          />
        ))}
      </Instances>

      <StreetLamps lamps={LAMPS} />

      {/* 나무 */}
      <Instances limit={parts.trunks.length} castShadow>
        <cylinderGeometry args={[0.14, 0.22, 2.6, 6]} />
        <meshStandardMaterial color={TREE_COLOR} roughness={1} />
        {parts.trunks.map((t) => (
          <Instance
            key={t.position.join()}
            position={t.position}
            scale={t.scale}
          />
        ))}
      </Instances>
      <Instances limit={parts.branches.length}>
        <cylinderGeometry args={[0.04, 0.09, 1, 5]} />
        <meshStandardMaterial color={TREE_COLOR} roughness={1} />
        {parts.branches.map((b) => (
          <Instance
            key={b.position.join()}
            position={b.position}
            rotation={b.rotation}
            scale={b.scale}
          />
        ))}
      </Instances>
      {/* 잎: 투명 바탕 그림이라 판 모양은 안 보이고 잎사귀만 보인다 */}
      <Instances limit={parts.leaves.length}>
        <planeGeometry args={[1, 1]} />
        <meshStandardMaterial
          map={leafTexture}
          color={LEAF_TINT}
          alphaTest={0.5}
          side={DoubleSide}
          roughness={1}
        />
        {parts.leaves.map((l) => (
          <Instance
            key={l.position.join()}
            position={l.position}
            rotation={l.rotation}
            scale={l.scale}
          />
        ))}
      </Instances>

      {/* 안개 속에 묻히는 주택가와 뒷산 */}
      <Boxes boxes={parts.houses}>
        <meshStandardMaterial
          color={CITY_COLOR}
          roughness={1}
          {...cityWindows}
        />
      </Boxes>
      {RIDGES.map((ridge, i) => (
        <mesh
          key={ridge.seed}
          position={ridge.position}
          rotation={[0, ridge.turn, 0]}
          geometry={ridges[i]}
        >
          <meshStandardMaterial
            color={MOUNTAIN_COLOR}
            roughness={1}
            side={DoubleSide}
          />
        </mesh>
      ))}
    </group>
  );
}

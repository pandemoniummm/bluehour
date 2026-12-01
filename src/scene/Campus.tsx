import { useEffect, useMemo, useRef } from 'react';
import { useFrame, useThree } from '@react-three/fiber';
import { Instance, Instances, useCursor } from '@react-three/drei';
import {
  CanvasTexture,
  Color,
  DoubleSide,
  SRGBColorSpace,
  Vector3,
} from 'three';
import type { Mesh, MeshBasicMaterial, Object3D } from 'three';
import {
  BEACON,
  BRICK_TINT,
  CREAM_TINT,
  EXIT_SIGN,
  FLOOR_HEIGHT,
  LEDGE_COLOR,
  LIT_FLOORS,
  LOBBY_COLOR,
  MULLION_COLOR,
  REVEAL_COLOR,
  NIGHT_LIGHT,
  PILLAR_COLOR,
  PREFERS_REDUCED_MOTION,
  ROOF_COLOR,
  STAIR_GLASS,
  TRIM_COLOR,
  WINDOW_SPACING,
} from '@/constants';
import type { FloorId } from '@/constants';
import { Boxes } from './Boxes';
import { makeInteriorMaterial } from './interior';
import { ScreenAnchor } from './ScreenAnchor';
import type { MoveLabel } from './ScreenAnchor';
import { COURT_OFFSET, COURT_TURN, DOOR } from './SunkenCourt';
import type { Box } from './Boxes';
import {
  makeTiledBox,
  useBrick,
  useConcrete,
  ROOM_VARIANTS,
  BLIND_KINDS,
  useBlindTextures,
  useGlassTexture,
  useRoomTextures,
} from './textures';

// #region 건물 배치 (공학관 생김새를 참고: 가운데 붉은 벽돌 본관 + 양옆 크림색 동)
interface Block {
  x: number;
  z: number;
  width: number;
  depth: number;
  floors: number;
  skin: 'brick' | 'cream';
  ribbonFloors: number; // 아래에서 몇 층까지 가로로 긴 띠 창인지 (나머지는 따로 뚫린 창)
}

const MAIN: Block = {
  x: 0,
  z: 0,
  width: 26,
  depth: 12,
  floors: 9,
  skin: 'brick',
  ribbonFloors: 3,
};
const LEFT_WING: Block = {
  x: -21.5,
  z: -2.5,
  width: 17,
  depth: 11,
  floors: 8,
  skin: 'cream',
  ribbonFloors: 8,
};
const RIGHT_WING: Block = {
  x: 21.5,
  z: -2.5,
  width: 17,
  depth: 11,
  floors: 8,
  skin: 'cream',
  ribbonFloors: 8,
};
const BLOCKS = [MAIN, LEFT_WING, RIGHT_WING];

const MAIN_FRONT = MAIN.z + MAIN.depth / 2;
// 현관 왼쪽, 1~3층 높이의 초록빛 유리 계단실
const STAIR = { x: -9, width: 4, depth: 1, floors: 3 };
const ENTRANCE = { x: 1.5, width: 6 }; // 유리문 가운데와 폭
const CANOPY = { x: 0, width: 11, depth: 3.6, y: 3.05 };
// 차양을 받치는 흰 파이프: [x 어긋남, z 어긋남, 기운 각도(라디안)]
const PIPES: [number, number, number][] = [
  [-0.3, 0, 0.18],
  [0, 0.25, 0.08],
  [0.3, -0.1, -0.05],
  [0.1, -0.35, 0.22],
];

const PARAPET_HEIGHT = 0.9; // 옥상 난간
const FACE_OFFSET = 0.08; // 창문을 벽보다 살짝 앞에 붙인다 (맨 위층 크림색 띠보다 앞)
const LEDGE_THICKNESS = 0.2; // 띠 창 위로 튀어나온 차양
const MAIN_LEDGE_DEPTH = 1.1;
const WING_LEDGE_DEPTH = 0.6;
const BRICK_TILE = 1; // 벽돌 사진 한 장이 덮는 길이(m)
const CREAM_TILE = 4; // 콘크리트 사진 한 장이 덮는 길이(m)
const WALL_NORMAL_SCALE = 0.9; // 요철 세기
// #endregion

// #region 창 크기
const PUNCH_W = 1.6; // 따로 뚫린 창 (흰 창틀로 나뉜 묶음 창)
const PUNCH_H = 2.15;
// 본관 벽돌 몸체: 창 두 개를 바짝 붙여 한 묶음, 묶음 사이엔 넓은 벽돌 기둥
const PAIR_GAP = 0.16; // 묶음 안 두 창 사이
const BAY_PIER = 1.25; // 묶음과 묶음 사이 벽돌 기둥 폭
const SILL_DEPTH = 0.3; // 창 아래로 튀어나온 창턱
const REVEAL_DEPTH = 0.24; // 창 둘레 테두리가 벽에서 튀어나온 깊이 (창이 벽에 파묻혀 보인다)
const REVEAL_WIDTH = 0.12; // 테두리 굵기
const SILL_HEIGHT = 0.07;
const PUNCH_CENTER = 0.55; // 창 가운데를 층 높이의 이 비율에 둔다
const RIBBON_GAP = 0.22; // 띠 창 사이 창틀 폭
const RIBBON_H = 1.55;
const RIBBON_CENTER = 0.5;
// #endregion

// #region 창틀과 지붕
const MULLION = 0.07; // 흰 창틀 굵기
const MULLION_DEPTH = 0.06;
const MULLION_SPLIT = 0.62; // 띠 창의 가로 창틀 높이 (창 아래에서 이 비율)
const TRANSOM = 0.74; // 따로 뚫린 창의 위쪽 채광창 선 높이
const OPEN_EVERY = 23; // 따로 뚫린 창 몇 개 중 하나꼴로 채광창이 열려 있다
const OPEN_ANGLE = 0.38; // 열린 채광창이 밖으로 기운 각도(라디안)
const ROOF_EAVE = 1.4; // 금속 지붕 처마가 벽 밖으로 나온 길이
const ROOF_THICKNESS = 0.4;
// #endregion

// #region 빛 세기
// 창 안쪽 방 그림에 곱하는 밝기. 방은 어둡고 형광등만 1을 넘어서 살짝 번진다
const LIT_GLOW = 1.25;
// 불 켜진 방마다 곱하는 빛 색 (순서대로 돌려 쓴다)
const LIT_TINTS = [
  '#A9DCEC', // 차가운 형광등 (게임 속 교수님 창 색 쪽)
  '#E4EEFA', // 하얀 형광등
  '#FFC283', // 따뜻한 스탠드
  '#B7DCEB',
  '#AFC0F2', // 모니터만 켜진 푸른 방
  '#DDEAF5',
  '#FFD09A',
];
const LIT_GLOW_HOVER = 1.9;
// 창마다 곱하는 밝기 (순서대로 돌려 쓴다)
const WINDOW_DIM = [
  1, 0.72, 0.9, 0.45, 0.82, 0.97, 0.6, 0.88, 0.3, 0.76, 0.93, 0.55,
];
const EXIT_GLOW = 2.5;
const LOBBY_GLOW = 0.22; // 로비 유리문 밝기 (빛 번짐 없이 은은하게)
const LOBBY_LIGHT = 10; // 현관 앞 계단을 비추는 로비 불빛
const NIGHT_LIGHT_EVERY = 19; // 꺼진 창 중 몇 개마다 하나씩 복도 비상등이 켜져 있다
const NIGHT_LIGHT_GLOW = 0.5;
// 꺼진 창 유리에 곱하는 밝기 (창마다 하늘이 비치는 정도가 다르다)
const DARK_SHADES = [1, 0.7, 1.35, 0.85, 1.6, 0.6, 1.15];
const BLIND_EVERY = 5; // 꺼진 창 몇 개 중 하나꼴로 블라인드가 내려져 있다
const BLIND_DROPS = [0.3, 0.55, 1, 0.75, 0.4]; // 블라인드가 위에서 내려온 비율 (창마다 다르다)
const DARK_BLIND_TINT = '#5C6678'; // 불 꺼진 방 블라인드 (밤이라 어둡게)
const LIT_BLIND_CYCLE = 5; // 불 켜진 창 5개 중 2개꼴로 블라인드
const LIT_BLIND_GLOW = 0.55; // 불 켜진 방 블라인드 밝기 (방 빛에 곱한다)
// 꺼진 창 중 불 꺼진 방이 비치는 비율 (주기 안에서 앞쪽 몇 개)
const DIM_ROOM_CYCLE = 10;
const DIM_ROOM_SHARE = 5;
const DIM_ROOM_LEVELS = [0.04, 0.06, 0.03, 0.05, 0.07, 0.045]; // 방 그림에 곱하는 밝기
const DIM_ROOM_OPACITY = 0.55; // 불 꺼진 방을 얼마나 비치게 할지
const BEACON_GLOW = 6;
const BEACON_PERIOD = 2.4; // 항공 장애등이 한 번 깜빡이는 데 걸리는 시간(초)
const BEACON_ON = 0.15; // 그중 켜져 있는 비율
// #endregion

const CLICK_SLOP = 6; // 누르고 뗄 때 이만큼(px) 넘게 움직였으면 클릭으로 치지 않는다

const LIT_FLOOR_NUMBER: Record<Exclude<FloorId, 'b1'>, number> = {
  '8f': 8,
  '3f': 3,
};

/** 창 하나: 위치, 방향, 가로·세로 */
type Vec3 = [number, number, number];

interface Pane {
  position: [number, number, number];
  rotation: [number, number, number];
  scale: [number, number, number];
}

/** 한 변에 창 칸이 몇 개, 어디에 들어가는지 (가운데 기준) */
function columnsAlong(length: number) {
  const count = Math.floor((length - 1.5) / WINDOW_SPACING);
  return Array.from(
    { length: count },
    (_, i) => (i - (count - 1) / 2) * WINDOW_SPACING,
  );
}

/** 본관 앞면에서 창을 내지 않는 곳: 유리 계단실과 현관 */
function blockedOnMainFront(x: number, floor: number) {
  const inStair =
    floor <= STAIR.floors && Math.abs(x - STAIR.x) < STAIR.width / 2 + 0.6;
  const inEntrance =
    floor === 1 && Math.abs(x - ENTRANCE.x) < ENTRANCE.width / 2 + 0.6;
  return inStair || inEntrance;
}

/** 창 두 개씩 묶인 칸들의 창 가운데 위치 (가운데 기준) */
function pairedColumns(length: number) {
  const bay = PUNCH_W * 2 + PAIR_GAP + BAY_PIER;
  const count = Math.floor((length - 1) / bay);
  const offset = PUNCH_W / 2 + PAIR_GAP / 2;
  return Array.from(
    { length: count },
    (_, i) => (i - (count - 1) / 2) * bay,
  ).flatMap((center) => [center - offset, center + offset]);
}

/** 한 동의 한 층에 붙는 창 (앞면, 왼쪽 면, 오른쪽 면) */
function windowsOf(b: Block, floor: number): Pane[] {
  const ribbon = floor <= b.ribbonFloors;
  const w = ribbon ? WINDOW_SPACING - RIBBON_GAP : PUNCH_W;
  const h = ribbon ? RIBBON_H : PUNCH_H;
  const y =
    (floor - 1) * FLOOR_HEIGHT +
    FLOOR_HEIGHT * (ribbon ? RIBBON_CENTER : PUNCH_CENTER);
  const panes: Pane[] = [];
  const front =
    b === MAIN && !ribbon ? pairedColumns(b.width) : columnsAlong(b.width);
  for (const dx of front) {
    if (b === MAIN && blockedOnMainFront(b.x + dx, floor)) continue;
    panes.push({
      position: [b.x + dx, y, b.z + b.depth / 2 + FACE_OFFSET],
      rotation: [0, 0, 0],
      scale: [w, h, 1],
    });
  }
  for (const dz of columnsAlong(b.depth)) {
    for (const side of [-1, 1]) {
      panes.push({
        position: [b.x + side * (b.width / 2 + FACE_OFFSET), y, b.z + dz],
        rotation: [0, (side * Math.PI) / 2, 0],
        scale: [w, h, 1],
      });
    }
  }
  return panes;
}

/** 창마다 아래에 튀어나온 콘크리트 창턱 (그림자 선이 생겨 창이 벽에 파묻혀 보인다) */
function sillsOf(panes: Pane[]): Box[] {
  return panes.map((p) => {
    const [w, h] = p.scale;
    const [x, y, z] = p.position;
    const side = Math.round(Math.sin(p.rotation[1]));
    const out = SILL_DEPTH / 2;
    const sy = y - h / 2 - SILL_HEIGHT / 2;
    return side === 0
      ? {
          position: [x, sy, z + out],
          scale: [w + 0.2, SILL_HEIGHT, SILL_DEPTH],
        }
      : {
          position: [x + side * out, sy, z],
          scale: [SILL_DEPTH, SILL_HEIGHT, w + 0.2],
        };
  });
}

/** 따로 뚫린 창(앞면)의 위·양옆 테두리. 창턱과 함께 창을 상자처럼 감싼다 */
function revealsOf(panes: Pane[]): Box[] {
  const parts: Box[] = [];
  for (const p of panes) {
    if (Math.round(Math.sin(p.rotation[1])) !== 0) continue; // 앞면만
    const [w, h] = p.scale;
    const [x, y, z] = p.position;
    const zc = z + REVEAL_DEPTH / 2 - FACE_OFFSET;
    parts.push({
      position: [x, y + h / 2 + REVEAL_WIDTH / 2, zc],
      scale: [w + REVEAL_WIDTH * 2, REVEAL_WIDTH, REVEAL_DEPTH],
    });
    for (const side of [-1, 1]) {
      parts.push({
        position: [x + side * (w / 2 + REVEAL_WIDTH / 2), y, zc],
        scale: [REVEAL_WIDTH, h, REVEAL_DEPTH],
      });
    }
  }
  return parts;
}

/** 창 위쪽부터 drop 비율만큼 내려온 블라인드 판. out만큼 유리 앞으로 띄운다 */
function blindPane(w: Pane, drop: number, out: number): Pane {
  const [x, y, z] = w.position;
  const [width, h] = w.scale;
  const side = Math.sin(w.rotation[1]);
  const front = Math.cos(w.rotation[1]);
  return {
    position: [x + side * out, y + h / 2 - (h * drop) / 2, z + front * out],
    rotation: w.rotation,
    scale: [width, h * drop, 1],
  };
}

/** 창마다 정해지는 창살 모양 번호 (0 십자, 1 아래 2칸, 2 아래 3칸) */
function patternOf(p: Pane, index: number) {
  return (index * 7 + Math.round(p.position[0] * 3 + p.position[1])) % 3;
}

/**
 * 창마다 흰 창틀을 얹는다. 위쪽 가로 창틀(채광창 선)은 공통이고,
 * 아래는 창마다 1칸·2칸·3칸으로 나뉜다. 띠 창은 십자로 둔다.
 */
function mullionsOf(panes: Pane[]): Box[] {
  const bars: Box[] = [];
  panes.forEach((p, index) => {
    const [w, h] = p.scale;
    const [x, y, z] = p.position;
    const side = Math.round(Math.sin(p.rotation[1])); // 0 앞면, -1 왼쪽, 1 오른쪽
    const out = MULLION_DEPTH / 2 + 0.01; // 유리보다 살짝 앞으로
    const at = (dx: number, dy: number): [number, number, number] =>
      side === 0 ? [x + dx, y + dy, z + out] : [x + side * out, y + dy, z + dx];
    const vertical = (dx: number, dy: number, len: number): Box => ({
      position: at(dx, dy),
      scale:
        side === 0
          ? [MULLION, len, MULLION_DEPTH]
          : [MULLION_DEPTH, len, MULLION],
    });
    const punched = p.scale[0] === PUNCH_W;
    const split = punched ? TRANSOM : MULLION_SPLIT;
    bars.push({
      position: at(0, h * (split - 0.5)),
      scale:
        side === 0 ? [w, MULLION, MULLION_DEPTH] : [MULLION_DEPTH, MULLION, w],
    });
    const lower = h * split; // 가로 창틀 아래 높이
    const lowerMid = -h / 2 + lower / 2;
    const pattern = punched ? patternOf(p, index) : 0;
    if (pattern === 0) bars.push(vertical(0, 0, h));
    if (pattern === 1) bars.push(vertical(0, lowerMid, lower));
    if (pattern === 2) {
      bars.push(vertical(-w / 6, lowerMid, lower));
      bars.push(vertical(w / 6, lowerMid, lower));
    }
  });
  return bars;
}

/** 위쪽 채광창이 밖으로 살짝 열린 창 (앞면의 따로 뚫린 창 중 몇 개) */
function openTransomsOf(panes: Pane[]): Pane[] {
  return panes
    .filter(
      (p, i) =>
        p.scale[0] === PUNCH_W &&
        Math.round(Math.sin(p.rotation[1])) === 0 &&
        (i * 13) % OPEN_EVERY === 5,
    )
    .map((p) => {
      const [w, h] = p.scale;
      const [x, y, z] = p.position;
      const tall = h * (1 - TRANSOM);
      const hingeY = y + h * (TRANSOM - 0.5);
      return {
        position: [
          x,
          hingeY + (tall / 2) * Math.cos(OPEN_ANGLE),
          z + 0.03 + (tall / 2) * Math.sin(OPEN_ANGLE),
        ],
        rotation: [-OPEN_ANGLE, 0, 0],
        scale: [w - 0.1, tall, 1],
      };
    });
}

/** 옥상 난간 네 변 */
function parapetOf(b: Block): Box[] {
  const top = b.floors * FLOOR_HEIGHT + PARAPET_HEIGHT / 2;
  return [
    {
      position: [b.x, top, b.z + b.depth / 2],
      scale: [b.width, PARAPET_HEIGHT, 0.25],
    },
    {
      position: [b.x, top, b.z - b.depth / 2],
      scale: [b.width, PARAPET_HEIGHT, 0.25],
    },
    {
      position: [b.x + b.width / 2, top, b.z],
      scale: [0.25, PARAPET_HEIGHT, b.depth],
    },
    {
      position: [b.x - b.width / 2, top, b.z],
      scale: [0.25, PARAPET_HEIGHT, b.depth],
    },
  ];
}

/** 띠 창 위로 길게 튀어나온 콘크리트 차양 */
function ledgesOf(b: Block): Box[] {
  const ledges: Box[] = [];
  const front = b.z + b.depth / 2;
  for (let f = 1; f <= b.ribbonFloors; f++) {
    const y = (f - 1) * FLOOR_HEIGHT + FLOOR_HEIGHT * 0.86;
    if (b === MAIN) {
      if (f === 1) continue; // 1층은 현관 차양이 대신한다
      // 유리 계단실 오른쪽부터 시작하고, 층마다 길이를 조금씩 엇갈린다
      const from = STAIR.x + STAIR.width / 2 + 0.2;
      const to = b.x + b.width / 2 + (f === 2 ? 0.6 : -2.5);
      ledges.push({
        position: [(from + to) / 2, y, front + MAIN_LEDGE_DEPTH / 2],
        scale: [to - from, LEDGE_THICKNESS, MAIN_LEDGE_DEPTH],
      });
    } else {
      ledges.push({
        position: [b.x, y, front + WING_LEDGE_DEPTH / 2],
        scale: [b.width + 0.4, LEDGE_THICKNESS, WING_LEDGE_DEPTH],
      });
    }
  }
  return ledges;
}

const LEDGES: Box[] = [
  ...BLOCKS.flatMap(ledgesOf),
  ...[LEFT_WING, RIGHT_WING].flatMap(parapetOf), // 본관은 처마 지붕이 덮는다
];

// 유리 계단실의 가로·세로 창살
const STAIR_FRAME: Box[] = (() => {
  const frame: Box[] = [];
  const height = STAIR.floors * FLOOR_HEIGHT;
  const z = MAIN_FRONT + STAIR.depth + 0.02;
  for (let i = 0; i <= 4; i++) {
    frame.push({
      position: [
        STAIR.x - STAIR.width / 2 + (i * STAIR.width) / 4,
        height / 2,
        z,
      ],
      scale: [0.08, height, 0.08],
    });
  }
  for (let i = 0; i <= STAIR.floors * 2; i++) {
    frame.push({
      position: [STAIR.x, (i * FLOOR_HEIGHT) / 2, z],
      scale: [STAIR.width, 0.08, 0.08],
    });
  }
  return frame;
})();

// 양옆 동 앞벽의 실외기: [동, 몇 번째 창 칸, 몇 층]
const AC_SPOTS: [Block, number, number][] = [
  [LEFT_WING, 1, 2],
  [LEFT_WING, 4, 4],
  [LEFT_WING, 2, 6],
  [RIGHT_WING, 0, 3],
  [RIGHT_WING, 3, 5],
  [RIGHT_WING, 5, 2],
];
const AC_SIZE: [number, number, number] = [0.9, 0.5, 0.45];
/** 창 아래, 층 바닥 바로 위에 붙은 실외기 상자 */
const AC_UNITS: Box[] = AC_SPOTS.map(([b, column, floor]) => ({
  position: [
    b.x + columnsAlong(b.width)[column],
    (floor - 1) * FLOOR_HEIGHT + 0.2 + AC_SIZE[1] / 2,
    b.z + b.depth / 2 + AC_SIZE[2] / 2,
  ],
  scale: AC_SIZE,
}));

/** 벽 상자: 본관은 붉은 벽돌, 양옆 동은 크림색 콘크리트 */
function Walls() {
  const brick = useBrick();
  const concrete = useConcrete();
  const geometries = useMemo(
    () =>
      BLOCKS.map((b) =>
        makeTiledBox(
          b.width,
          b.floors * FLOOR_HEIGHT,
          b.depth,
          b.skin === 'brick' ? BRICK_TILE : CREAM_TILE,
        ),
      ),
    [],
  );
  return (
    <group>
      {BLOCKS.map((b, i) => (
        <mesh
          key={b.x}
          position={[b.x, (b.floors * FLOOR_HEIGHT) / 2, b.z]}
          geometry={geometries[i]}
          castShadow
          receiveShadow
        >
          <meshStandardMaterial
            {...(b.skin === 'brick' ? brick : concrete)}
            color={b.skin === 'brick' ? BRICK_TINT : CREAM_TINT}
            roughness={0.95}
            normalScale={[WALL_NORMAL_SCALE, WALL_NORMAL_SCALE]}
          />
        </mesh>
      ))}
    </group>
  );
}

/** 본관 맨 위층의 크림색 띠와 처마가 튀어나온 금속 지붕 */
function TopFloor() {
  const concrete = useConcrete();
  const top = MAIN.floors * FLOOR_HEIGHT;
  const band = useMemo(
    () => makeTiledBox(MAIN.width + 0.1, FLOOR_HEIGHT, MAIN.depth + 0.1, 4),
    [],
  );
  return (
    <group>
      <mesh
        position={[MAIN.x, top - FLOOR_HEIGHT / 2, MAIN.z]}
        geometry={band}
        castShadow
        receiveShadow
      >
        <meshStandardMaterial
          {...concrete}
          color={CREAM_TINT}
          roughness={0.95}
        />
      </mesh>
      <mesh
        position={[MAIN.x, top + ROOF_THICKNESS / 2 + 0.3, MAIN.z]}
        castShadow
        receiveShadow
      >
        <boxGeometry
          args={[
            MAIN.width + ROOF_EAVE * 2,
            ROOF_THICKNESS,
            MAIN.depth + ROOF_EAVE * 2,
          ]}
        />
        <meshStandardMaterial
          color={ROOF_COLOR}
          metalness={0.6}
          roughness={0.45}
        />
      </mesh>
    </group>
  );
}

/** 현관 왼쪽의 초록빛 유리 계단실 */
function GlassStair() {
  const height = STAIR.floors * FLOOR_HEIGHT;
  return (
    <group>
      <mesh
        position={[STAIR.x, height / 2, MAIN_FRONT + STAIR.depth / 2]}
        castShadow
      >
        <boxGeometry args={[STAIR.width, height, STAIR.depth]} />
        <meshStandardMaterial
          color={STAIR_GLASS}
          metalness={0.7}
          roughness={0.12}
        />
      </mesh>
      <Boxes boxes={STAIR_FRAME}>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.5} />
      </Boxes>
    </group>
  );
}

/** 잠긴 현관: 가는 흰 기둥이 받치는 얇은 차양, 유리문, 낮은 계단, 비상구 표시등 */
function Entrance() {
  const exit = useMemo(
    () => new Color(EXIT_SIGN).multiplyScalar(EXIT_GLOW),
    [],
  );
  const lobby = useMemo(
    () => new Color(LOBBY_COLOR).multiplyScalar(LOBBY_GLOW),
    [],
  );
  return (
    <group>
      <mesh
        position={[CANOPY.x, CANOPY.y, MAIN_FRONT + CANOPY.depth / 2]}
        castShadow
        receiveShadow
      >
        <boxGeometry args={[CANOPY.width, 0.22, CANOPY.depth]} />
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.7} />
      </mesh>
      {/* 차양 왼쪽 끝을 받치는, 비스듬히 기운 흰 파이프 다발 */}
      {PIPES.map(([dx, dz, tilt]) => (
        <mesh
          key={`${dx}-${dz}`}
          position={[
            CANOPY.x - CANOPY.width / 2 + 1.2 + dx,
            CANOPY.y / 2 + 0.3,
            MAIN_FRONT + CANOPY.depth - 0.5 + dz,
          ]}
          rotation={[0, 0, tilt]}
          castShadow
        >
          <cylinderGeometry args={[0.07, 0.07, CANOPY.y + 1.2, 8]} />
          <meshStandardMaterial color={PILLAR_COLOR} roughness={0.4} />
        </mesh>
      ))}
      {/* 유리문 너머 로비: 희미하게 불이 남아 있다 */}
      <mesh position={[ENTRANCE.x, 1.35, MAIN_FRONT + 0.04]}>
        <planeGeometry args={[ENTRANCE.width, 2.7]} />
        <meshBasicMaterial color={lobby} toneMapped={false} />
      </mesh>
      <pointLight
        position={[ENTRANCE.x, 2.2, MAIN_FRONT + 1.5]}
        color={LOBBY_COLOR}
        intensity={LOBBY_LIGHT}
        distance={9}
        decay={2}
      />
      {/* 낮은 계단 두 단 */}
      {[0, 1].map((step) => (
        <mesh
          key={step}
          position={[
            CANOPY.x,
            0.08 + step * 0.15,
            MAIN_FRONT + 1.6 - step * 0.6,
          ]}
          receiveShadow
        >
          <boxGeometry args={[CANOPY.width - 1, 0.16, 3.2 - step * 1.2]} />
          <meshStandardMaterial color={LEDGE_COLOR} roughness={0.85} />
        </mesh>
      ))}
      <mesh position={[ENTRANCE.x, 2.85, MAIN_FRONT + 0.08]}>
        <boxGeometry args={[0.9, 0.3, 0.08]} />
        <meshBasicMaterial color={exit} toneMapped={false} />
      </mesh>
    </group>
  );
}

/** 본관 옥상: 설비 상자, 물탱크, 깜빡이는 항공 장애등 */
function Rooftop() {
  const top = MAIN.floors * FLOOR_HEIGHT;
  const beacon = useRef<MeshBasicMaterial>(null);
  const on = useMemo(() => new Color(BEACON).multiplyScalar(BEACON_GLOW), []);
  const off = useMemo(() => new Color(BEACON).multiplyScalar(0.15), []);
  const invalidate = useThree((state) => state.invalidate);
  // 깜빡일 때만 다시 그린다: 켜질 때 한 장, 꺼질 때 한 장
  useEffect(() => {
    const set = (lit: boolean) => {
      beacon.current?.color.copy(lit ? on : off);
      invalidate();
    };
    let offTimer = 0;
    const blink = window.setInterval(() => {
      set(true);
      offTimer = window.setTimeout(
        () => set(false),
        BEACON_PERIOD * BEACON_ON * 1000,
      );
    }, BEACON_PERIOD * 1000);
    return () => {
      window.clearInterval(blink);
      window.clearTimeout(offTimer);
    };
  }, [invalidate, on, off]);
  return (
    <group>
      <Boxes
        boxes={[
          { position: [-6, top + 1.4, -1], scale: [6, 2.8, 4] },
          { position: [4, top + 0.8, 1.5], scale: [3, 1.6, 2.2] },
        ]}
        castShadow
      >
        <meshStandardMaterial color={TRIM_COLOR} roughness={0.7} />
      </Boxes>
      <mesh position={[8.5, top + 1.6, -2.5]} castShadow>
        <cylinderGeometry args={[1.2, 1.2, 3.2, 16]} />
        <meshStandardMaterial
          color={TRIM_COLOR}
          roughness={0.6}
          metalness={0.3}
        />
      </mesh>
      <mesh position={[-6, top + 2.8 + 3, -1]}>
        <cylinderGeometry args={[0.05, 0.08, 6, 6]} />
        <meshStandardMaterial
          color={TRIM_COLOR}
          metalness={0.7}
          roughness={0.4}
        />
      </mesh>
      <mesh position={[-6, top + 2.8 + 6.1, -1]}>
        <sphereGeometry args={[0.18, 12, 8]} />
        <meshBasicMaterial ref={beacon} color={off} toneMapped={false} />
      </mesh>
    </group>
  );
}

// #region 창 너머 기척 (가끔 한 번씩만 일어나서, 일어나는 동안만 다시 그린다)
// 불 켜진 창 하나가 형광등 나가듯 지직 깜빡인다. 다음까지 [최소, 최대] 초
const FLICKER_EVERY: [number, number] = [8, 16];
// 꺼짐과 켜짐을 번갈아 유지하는 시간(ms). 꺼짐부터 시작해서 끝나면 다시 켜진 채로 남는다
const FLICKER_STEPS = [80, 60, 150, 40, 380, 90, 120];
const FLICKER_DARK = '#06090E'; // 불이 나간 창 (꺼진 방처럼 어둡게 덮는다)
const FLICKER_OPACITY = 0.9;
// 3F 창 너머로 청소 로봇 그림자가 지나간다 (3F는 소리를 내면 청소 로봇이 몰려오는 층)
const ROBOT_EVERY: [number, number] = [10, 20];
const ROBOT = {
  speed: 1.3, // 지나가는 빠르기(m/s)
  width: 1.4, // 그림자 그림 한 장이 덮는 폭(m)
  height: 1.5, // 창 아래에서부터 그림자 높이(m). 바닥 불빛에 벽으로 크게 드리운 그림자 (멀리서도 읽히게)
  windows: 4, // 이어서 지나가는 창 수
  fps: 30, // 지나가는 동안 1초에 다시 그리는 장 수
};
const ROBOT_EYE = '#FF3B4E'; // 그림자 속 센서 불빛
const OVERLAY_OUT = 0.007; // 창 그림·블라인드보다 조금 더 바깥에 겹친다
// #endregion

/** 창 면이 바라보는 쪽으로 조금 띄운 자리 */
function inFrontOf(w: Pane, out: number): Vec3 {
  return [
    w.position[0] + Math.sin(w.rotation[1]) * out,
    w.position[1],
    w.position[2] + Math.cos(w.rotation[1]) * out,
  ];
}

/** [최소, 최대] 초 사이 아무 때 (ms) */
const someTime = ([min, max]: [number, number]) =>
  (min + Math.random() * (max - min)) * 1000;

/** 청소 로봇 그림자 그림: 흐릿한 낮은 몸통과 짧은 기둥, 또렷한 붉은 센서 점 하나 */
function useRobotShadowTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 128;
    canvas.height = 166;
    const g = canvas.getContext('2d');
    if (g) {
      // 가장자리는 투명하게 남긴다 (그림 밖은 가장자리 색이 늘어나서 보이므로)
      g.filter = 'blur(5px)';
      g.fillStyle = 'rgba(4, 6, 10, 0.88)';
      g.beginPath();
      g.ellipse(64, 166, 50, 62, 0, Math.PI, 0); // 둥근 몸통 (창 아래쪽 절반 가까이)
      g.fill();
      g.fillRect(57, 44, 14, 64); // 센서 기둥
      g.fillRect(44, 32, 40, 16); // 센서 머리
      g.filter = 'none';
      g.fillStyle = ROBOT_EYE;
      g.beginPath();
      g.arc(70, 40, 3, 0, Math.PI * 2);
      g.fill();
    }
    const texture = new CanvasTexture(canvas);
    texture.colorSpace = SRGBColorSpace;
    return texture;
  }, []);
}

/**
 * 불 켜진 층 창 너머의 기척. 가끔 창 하나가 깜빡이고, 3F 창 너머로 청소 로봇 그림자가 지나간다.
 * 화면에 안 보이는 창이면 건너뛴다. 일어나는 동안만 다시 그려서 나머지 시간엔 GPU가 쉰다.
 * 동작 줄이기 설정이면 아무것도 하지 않는다.
 */
function WindowEvents() {
  const camera = useThree((state) => state.camera);
  const invalidate = useThree((state) => state.invalidate);
  const flicker = useRef<Mesh>(null);
  const robots = useRef<(Mesh | null)[]>([]);
  const shadow = useRobotShadowTexture();
  // 창마다 그림 위치를 따로 옮겨야 해서 질감을 창 수만큼 복사한다 (그림 자체는 같이 쓴다)
  const shadows = useMemo(
    () =>
      Array.from({ length: ROBOT.windows }, () => {
        const texture = shadow.clone();
        texture.needsUpdate = true;
        return texture;
      }),
    [shadow],
  );
  const litWindows = useMemo(
    () => [
      ...windowsOf(MAIN, LIT_FLOOR_NUMBER['8f']),
      ...windowsOf(MAIN, LIT_FLOOR_NUMBER['3f']),
    ],
    [],
  );
  // 3F 정면 창을 왼쪽부터 (로봇이 이 줄을 따라 지나간다)
  const row = useMemo(
    () =>
      windowsOf(MAIN, LIT_FLOOR_NUMBER['3f'])
        .filter((w) => w.rotation[1] === 0)
        .sort((a, b) => a.position[0] - b.position[0]),
    [],
  );

  useEffect(() => {
    if (PREFERS_REDUCED_MOTION) return;
    const timers = new Set<number>();
    const later = (ms: number, run: () => void) => {
      const id = window.setTimeout(() => {
        timers.delete(id);
        run();
      }, ms);
      timers.add(id);
    };
    const point = new Vector3();
    const onScreen = (p: Vec3) => {
      point.set(...p).project(camera);
      return Math.abs(point.x) < 1 && Math.abs(point.y) < 1 && point.z < 1;
    };

    // 창 하나 깜빡이기
    const flickerOnce = () => {
      const seen = litWindows.filter((w) => onScreen(w.position));
      const mesh = flicker.current;
      if (mesh && seen.length > 0) {
        const w = seen[Math.floor(Math.random() * seen.length)];
        mesh.position.set(...inFrontOf(w, OVERLAY_OUT));
        mesh.rotation.set(...w.rotation);
        mesh.scale.set(...w.scale);
        let at = 0;
        FLICKER_STEPS.forEach((ms, step) => {
          later(at, () => {
            mesh.visible = step % 2 === 0; // 짝수 단계는 꺼짐 (어둡게 덮는다)
            invalidate();
          });
          at += ms;
        });
        later(at, () => {
          mesh.visible = false;
          invalidate();
        });
      }
      later(someTime(FLICKER_EVERY), flickerOnce);
    };

    // 3F 창 너머로 로봇 그림자 지나가기
    const robotOnce = () => {
      const start = Math.floor(
        Math.random() * (row.length - ROBOT.windows + 1),
      );
      const run = row.slice(start, start + ROBOT.windows);
      const middle = run[Math.floor(run.length / 2)];
      if (run.length === ROBOT.windows && onScreen(middle.position)) {
        const first = run[0];
        const last = run[run.length - 1];
        const from = first.position[0] - first.scale[0] / 2 - ROBOT.width;
        const to = last.position[0] + last.scale[0] / 2 + ROBOT.width;
        run.forEach((w, k) => {
          const mesh = robots.current[k];
          if (!mesh) return;
          mesh.position.set(...inFrontOf(w, OVERLAY_OUT));
          mesh.scale.set(...w.scale);
          mesh.visible = true;
          // 그림 한 장이 창 안에서 ROBOT.width × ROBOT.height만 덮게 늘려 깐다 (창 아래에 붙인다)
          shadows[k].repeat.set(
            w.scale[0] / ROBOT.width,
            w.scale[1] / ROBOT.height,
          );
        });
        const began = performance.now();
        const step = () => {
          const x = from + ((performance.now() - began) / 1000) * ROBOT.speed;
          run.forEach((w, k) => {
            // 창 왼쪽 끝에서 로봇까지를 창 폭에 대한 비율로 (질감 좌표)
            const u = (x - (w.position[0] - w.scale[0] / 2)) / w.scale[0];
            shadows[k].offset.set(0.5 - u * shadows[k].repeat.x, 0);
          });
          invalidate();
          if (x < to) {
            later(1000 / ROBOT.fps, step);
          } else {
            robots.current.forEach((mesh) => {
              if (mesh) mesh.visible = false;
            });
            invalidate();
          }
        };
        step();
      }
      later(someTime(ROBOT_EVERY), robotOnce);
    };

    later(someTime(FLICKER_EVERY), flickerOnce);
    later(someTime(ROBOT_EVERY), robotOnce);
    return () => timers.forEach((id) => window.clearTimeout(id));
  }, [camera, invalidate, litWindows, row, shadows]);

  return (
    <group>
      <mesh ref={flicker} visible={false}>
        <planeGeometry args={[1, 1]} />
        <meshBasicMaterial
          color={FLICKER_DARK}
          transparent
          opacity={FLICKER_OPACITY}
          depthWrite={false}
        />
      </mesh>
      {shadows.map((texture, k) => (
        <mesh
          key={texture.uuid}
          ref={(m) => {
            robots.current[k] = m;
          }}
          visible={false}
        >
          <planeGeometry args={[1, 1]} />
          <meshBasicMaterial
            map={texture}
            transparent
            depthWrite={false}
            toneMapped={false}
          />
        </mesh>
      ))}
    </group>
  );
}

export type { MoveLabel };

// 층 주석(App의 층 설명)이 가리키는 점: 불 켜진 정면 창 줄의 한쪽 끝.
// 둘 다 왼쪽 끝. 글은 화면 왼쪽(하늘과 옆 동 쪽)에 놓이고, 선이 창 줄 왼쪽 끝까지 이어진다
const CALLOUT_GAP = 0.3; // 창 끝에서 벽 쪽으로 띄운 거리(m)
function calloutPoint(floor: number, side: -1 | 1): Vec3 {
  const front = windowsOf(MAIN, floor).filter((w) => w.rotation[1] === 0);
  const ends = front.map((w) => w.position[0] + (side * w.scale[0]) / 2);
  const edge = side < 0 ? Math.min(...ends) : Math.max(...ends);
  return [
    edge + side * CALLOUT_GAP,
    front[0].position[1],
    front[0].position[2],
  ];
}
const CALLOUT_POINTS = {
  '8f': calloutPoint(LIT_FLOOR_NUMBER['8f'], -1),
  '3f': calloutPoint(LIT_FLOOR_NUMBER['3f'], -1),
};

interface CampusProps {
  selected: FloorId | null;
  hovered: FloorId | null;
  onHover: (id: FloorId | null) => void;
  onSelect: (id: FloorId) => void;
  onMoveLabel: MoveLabel;
  /** 층 주석의 점 자리를 화면 좌표로 알려 준다 (지하는 Basement.tsx) */
  onMoveCallout: MoveLabel;
}

/** 학교 건물. 8층, 3층, 지하 채광창만 불이 켜져 있고 누를 수 있다. */
export function Campus({
  selected,
  hovered,
  onHover,
  onSelect,
  onMoveLabel,
  onMoveCallout,
}: CampusProps) {
  const setHovered = onHover;
  useCursor(hovered !== null);

  // 매 프레임 이름표 자리를 화면 좌표로 바꿔서 알려 준다
  const anchors = useRef<Partial<Record<FloorId, Object3D | null>>>({});
  const point = useMemo(() => new Vector3(), []);
  useFrame(({ camera, size }) => {
    for (const f of LIT_FLOORS) {
      const anchor = anchors.current[f.id];
      if (!anchor) continue;
      anchor.getWorldPosition(point).project(camera);
      onMoveLabel(
        f.id,
        ((point.x + 1) / 2) * size.width,
        ((1 - point.y) / 2) * size.height,
        point.z < 1,
      );
    }
  });

  // 꺼진 창: 불 켜진 두 층을 뺀 모든 창
  const darkWindows = useMemo(() => {
    const list: Pane[] = [];
    for (const b of BLOCKS) {
      for (let f = 1; f <= b.floors; f++) {
        const lit = b === MAIN && Object.values(LIT_FLOOR_NUMBER).includes(f);
        if (!lit) list.push(...windowsOf(b, f));
      }
    }
    return list;
  }, []);

  // 꺼진 창마다 유리 밝기를 조금씩 다르게 (하늘이 비치는 정도가 창마다 다르다)
  const darkShades = useMemo(
    () =>
      darkWindows.map((_, i) => {
        const v = DARK_SHADES[(i * 7) % DARK_SHADES.length];
        return new Color(v, v, v);
      }),
    [darkWindows],
  );
  // 꺼진 창 일부에는 블라인드·커튼이 창마다 다른 높이로 내려져 있다
  const darkBlinds = useMemo(
    () =>
      darkWindows
        .map((w, i) => ({ w, i }))
        .filter(({ i }) => (i * 11) % BLIND_EVERY === 3)
        .map(({ w, i }) => ({
          pane: blindPane(w, BLIND_DROPS[(i * 5) % BLIND_DROPS.length], 0.004),
          kind: (i * 7) % BLIND_KINDS,
        })),
    [darkWindows],
  );

  // 꺼진 창 중 띄엄띄엄 복도 비상등만 켜진 창 (불 켜진 층보다 훨씬 어둡다)
  const nightLit = useMemo(
    () => darkWindows.filter((_, i) => i % NIGHT_LIGHT_EVERY === 7),
    [darkWindows],
  );
  const nightColor = useMemo(
    () => new Color(NIGHT_LIGHT).multiplyScalar(NIGHT_LIGHT_GLOW),
    [],
  );

  // 모든 창(꺼진 창 + 불 켜진 두 층)에 흰 창틀과 창턱
  const allPanes = useMemo(
    () => [
      ...darkWindows,
      ...windowsOf(MAIN, LIT_FLOOR_NUMBER['8f']),
      ...windowsOf(MAIN, LIT_FLOOR_NUMBER['3f']),
    ],
    [darkWindows],
  );
  const mullions = useMemo(() => mullionsOf(allPanes), [allPanes]);
  const openTransoms = useMemo(
    () => openTransomsOf(darkWindows),
    [darkWindows],
  );
  const reveals = useMemo(
    () => revealsOf(allPanes.filter((p) => p.scale[0] === PUNCH_W)),
    [allPanes],
  );
  const sills = useMemo(
    () => sillsOf(allPanes.filter((p) => p.scale[0] < WINDOW_SPACING - 0.1)),
    [allPanes],
  );

  // 꺼진 창 대부분은 불 꺼진 방이 아주 어둡게 비친다 (하늘빛에 희미하게 보이는 천장, 가구)
  const dimRooms = useMemo(
    () =>
      darkWindows
        .map((w, i) => ({ w, i }))
        .filter(({ i }) => i % DIM_ROOM_CYCLE < DIM_ROOM_SHARE),
    [darkWindows],
  );
  const dimShade = (i: number) => {
    const v = DIM_ROOM_LEVELS[(i * 3) % DIM_ROOM_LEVELS.length];
    return new Color(v * 0.7, v * 0.85, v);
  };

  // 창마다 밝기를 조금씩 다르게 (안쪽 형광등이 다 똑같이 켜져 있지는 않다)
  const rooms = useRoomTextures();
  // 방 그림마다 인테리어 매핑 재질 (창 뒤에 상자 모양 방이 있는 것처럼)
  const interiors = useMemo(
    () => rooms.map((room) => makeInteriorMaterial(room)),
    [rooms],
  );
  // 불 꺼진 방: 반투명으로 겹쳐서 유리에 비친 어두운 하늘이 위에 남는다
  const darkInteriors = useMemo(
    () => rooms.map((room) => makeInteriorMaterial(room, DIM_ROOM_OPACITY)),
    [rooms],
  );
  const blindTextures = useBlindTextures();
  const glassTexture = useGlassTexture();
  // 방마다 빛 색이 다르다: 차가운 형광등, 하얀 형광등, 따뜻한 스탠드, 푸른 모니터 불빛
  const glow = (id: FloorId, i = 0) =>
    new Color(LIT_TINTS[(i * 3 + 1) % LIT_TINTS.length]).multiplyScalar(
      (hovered === id || selected === id ? LIT_GLOW_HOVER : LIT_GLOW) *
        WINDOW_DIM[i % WINDOW_DIM.length],
    );

  const pointer = (id: FloorId) => ({
    onPointerOver: (e: { stopPropagation: () => void }) => {
      e.stopPropagation();
      setHovered(id);
    },
    onPointerOut: () => setHovered(null),
    onClick: (e: { stopPropagation: () => void; delta: number }) => {
      e.stopPropagation();
      // 끌어서 둘러본 뒤 손을 뗀 건 클릭이 아니다
      if (e.delta > CLICK_SLOP) return;
      onSelect(id);
    },
  });

  // B1을 누르는 자리: 선큰 광장 철문 앞 (바닥에서 앞마당 위 조금까지, 철문 자체는 SunkenCourt.tsx)
  const DOOR_TARGET = { width: 3.2, top: 1.2, depth: 3 };
  const doorTarget: [number, number, number] = [
    DOOR.x,
    (DOOR.bottom + DOOR_TARGET.top) / 2,
    DOOR.z + DOOR_TARGET.depth / 2,
  ];

  return (
    <group>
      <Walls />
      <Boxes boxes={LEDGES} castShadow receiveShadow>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.8} />
      </Boxes>
      <Boxes boxes={AC_UNITS} castShadow>
        <meshStandardMaterial
          color={TRIM_COLOR}
          roughness={0.5}
          metalness={0.4}
        />
      </Boxes>
      <TopFloor />
      <GlassStair />
      <Entrance />
      <Rooftop />
      <Boxes boxes={mullions}>
        <meshStandardMaterial color={MULLION_COLOR} roughness={0.6} />
      </Boxes>
      <Boxes boxes={sills} castShadow receiveShadow>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.8} />
      </Boxes>
      <Boxes boxes={reveals} castShadow receiveShadow>
        <meshStandardMaterial color={REVEAL_COLOR} roughness={0.9} />
      </Boxes>

      {/* 꺼진 창: 하늘을 비추는 어두운 유리 */}
      <Instances limit={darkWindows.length}>
        <planeGeometry args={[1, 1]} />
        <meshStandardMaterial
          map={glassTexture}
          metalness={0.55}
          roughness={0.15}
        />
        {darkWindows.map((w, i) => (
          <Instance
            key={w.position.join()}
            position={w.position}
            rotation={w.rotation}
            scale={w.scale}
            color={darkShades[i]}
          />
        ))}
      </Instances>

      {/* 불 꺼진 방이 어둡게 비치는 창: 방 그림을 아주 어둡게 곱해서 겹친다 */}
      {rooms.map((room, variant) => {
        const mine = dimRooms.filter(({ i }) => i % ROOM_VARIANTS === variant);
        return (
          <Instances
            key={room.uuid}
            limit={Math.max(mine.length, 1)}
            material={darkInteriors[variant]}
          >
            <planeGeometry args={[1, 1]} />
            {mine.map(({ w, i }) => (
              <Instance
                key={w.position.join()}
                position={[
                  w.position[0] + Math.sin(w.rotation[1]) * 0.003,
                  w.position[1],
                  w.position[2] + Math.cos(w.rotation[1]) * 0.003,
                ]}
                rotation={w.rotation}
                scale={w.scale}
                color={dimShade(i)}
              />
            ))}
          </Instances>
        );
      })}

      {/* 블라인드·커튼이 내려진 꺼진 창 (종류마다 한 묶음) */}
      {blindTextures.map((texture, kind) => {
        const mine = darkBlinds.filter((b) => b.kind === kind);
        return (
          <Instances key={texture.uuid} limit={Math.max(mine.length, 1)}>
            <planeGeometry args={[1, 1]} />
            <meshStandardMaterial
              map={texture}
              color={DARK_BLIND_TINT}
              roughness={0.9}
            />
            {mine.map(({ pane }) => (
              <Instance key={pane.position.join()} {...pane} />
            ))}
          </Instances>
        );
      })}

      {/* 위쪽 채광창이 살짝 열린 창 */}
      <Instances limit={Math.max(openTransoms.length, 1)}>
        <planeGeometry args={[1, 1]} />
        <meshStandardMaterial
          map={glassTexture}
          metalness={0.6}
          roughness={0.15}
          side={DoubleSide}
        />
        {openTransoms.map((p) => (
          <Instance key={p.position.join()} {...p} />
        ))}
      </Instances>

      {/* 복도 비상등만 켜진 창: 꺼진 창 위에 겹쳐 그린다 */}
      <Instances limit={nightLit.length}>
        <planeGeometry args={[1, 1]} />
        <meshBasicMaterial color={nightColor} toneMapped={false} />
        {nightLit.map((w) => (
          <Instance
            key={w.position.join()}
            position={[
              w.position[0] + Math.sin(w.rotation[1]) * 0.005,
              w.position[1],
              w.position[2] + Math.cos(w.rotation[1]) * 0.005,
            ]}
            rotation={w.rotation}
            scale={w.scale}
          />
        ))}
      </Instances>

      {/* 불 켜진 층 (8F, 3F) */}
      {(['8f', '3f'] as const).map((id) => {
        const floor = LIT_FLOOR_NUMBER[id];
        const windows = windowsOf(MAIN, floor);
        // 이웃한 창끼리 같은 방 그림이 오지 않게 돌려 쓴다
        const roomOf = (i: number) => (i * 5 + floor * 3) % ROOM_VARIANTS;
        return (
          <group key={id} {...pointer(id)}>
            {rooms.map((room, variant) => {
              const mine = windows
                .map((w, i) => ({ w, i }))
                .filter(({ i }) => roomOf(i) === variant);
              return (
                <Instances
                  key={room.uuid}
                  limit={Math.max(mine.length, 1)}
                  material={interiors[variant]}
                >
                  <planeGeometry args={[1, 1]} />
                  {mine.map(({ w, i }) => (
                    <Instance
                      key={w.position.join()}
                      position={w.position}
                      rotation={w.rotation}
                      scale={w.scale}
                      color={glow(id, i + floor)}
                    />
                  ))}
                </Instances>
              );
            })}
            {/* 불 켜진 방의 블라인드: 뒤에서 빛을 받아 은은하게 밝다 */}
            {blindTextures.map((texture, kind) => {
              const mine = windows
                .map((w, i) => ({ w, i }))
                .filter(({ i }) => (i * 3 + floor) % LIT_BLIND_CYCLE < 2)
                .filter(({ i }) => (i + floor) % BLIND_KINDS === kind);
              return (
                <Instances key={texture.uuid} limit={Math.max(mine.length, 1)}>
                  <planeGeometry args={[1, 1]} />
                  <meshBasicMaterial map={texture} toneMapped={false} />
                  {mine.map(({ w, i }) => (
                    <Instance
                      key={w.position.join()}
                      {...blindPane(
                        w,
                        BLIND_DROPS[(i * 3 + floor) % BLIND_DROPS.length],
                        0.004,
                      )}
                      color={glow(id, i + floor).multiplyScalar(LIT_BLIND_GLOW)}
                    />
                  ))}
                </Instances>
              );
            })}
          </group>
        );
      })}

      <WindowEvents />

      {/* 지하 서버실 철문 앞을 감싼 보이지 않는 상자 (누르기만 받는다).
          철문처럼 광장 기준 좌표로 놓고, 광장과 같이 돌려서 옮긴다 */}
      <group position={COURT_OFFSET} rotation={[0, COURT_TURN, 0]}>
        <mesh position={doorTarget} {...pointer('b1')}>
          <boxGeometry
            args={[
              DOOR_TARGET.width,
              DOOR_TARGET.top - DOOR.bottom,
              DOOR_TARGET.depth,
            ]}
          />
          <meshBasicMaterial transparent opacity={0} depthWrite={false} />
        </mesh>
        <object3D
          ref={(o) => {
            anchors.current.b1 = o;
          }}
          position={[doorTarget[0], DOOR_TARGET.top + 0.3, doorTarget[2]]}
        />
      </group>

      {/* 층 주석이 가리키는 점 (글 자체는 화면 위 DOM에 있다) */}
      {(['8f', '3f'] as const).map((id) => (
        <ScreenAnchor
          key={id}
          id={id}
          position={CALLOUT_POINTS[id]}
          onMove={onMoveCallout}
        />
      ))}

      {/* 층 이름표가 따라갈 자리 (이름표 자체는 화면 위 DOM에 있다) */}
      {(['8f', '3f'] as const).map((id) => (
        <object3D
          key={id}
          ref={(o) => {
            anchors.current[id] = o;
          }}
          position={[
            MAIN.x + MAIN.width / 2 + 1,
            (LIT_FLOOR_NUMBER[id] - 1) * FLOOR_HEIGHT +
              FLOOR_HEIGHT * PUNCH_CENTER,
            MAIN_FRONT,
          ]}
        />
      ))}
    </group>
  );
}

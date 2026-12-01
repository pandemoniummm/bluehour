import { useCallback, useMemo, useRef } from 'react';
import { useFrame } from '@react-three/fiber';
import { Instance, Instances } from '@react-three/drei';
import {
  AdditiveBlending,
  BoxGeometry,
  BufferAttribute,
  BufferGeometry,
  CanvasTexture,
  CatmullRomCurve3,
  Color,
  Euler,
  Matrix4,
  Quaternion,
  TubeGeometry,
  Vector3,
} from 'three';
import { mergeGeometries } from 'three/examples/jsm/utils/BufferGeometryUtils.js';
import { EMERGENCY, GLASS_LIT, PREFERS_REDUCED_MOTION } from '@/constants';
import {
  RACK_PLAIN_UV,
  RACK_VARIANTS,
  useRackTextures,
} from './basementTextures';
import type { Box } from './Boxes';
import { Boxes } from './Boxes';
import { ScreenAnchor } from './ScreenAnchor';
import type { MoveLabel } from './ScreenAnchor';
import { COURT, DOOR } from './SunkenCourt';
import { makeTiledBox, makeTiledPlane, useConcrete } from './textures';

type Vec = [number, number, number];

// #region 게임 B1 맵 (app/src/main/resources/maps/b1.txt를 그대로 옮겼다)
// '#' 벽, '.' 빈 칸, 'S' 시작(입구 복도), 'L' 잠긴 문(교수님 칸 쪽), 'X' 교수님 칸 유리창,
// '1'~'3' 단서, 'K' 카드키. 게임에서 막히는 칸은 모두 벽으로 세운다 (잠긴 문만 문으로)
const B1_MAP = [
  '########################################',
  '#############.............##############',
  '############X.............3#############',
  '############X.............##############',
  '#############.............##############',
  '###################L####################',
  '#......................................#',
  '#...............#######............#...#',
  '#..................................#...#',
  '#...#...#...#...#...#...#...#...#..##..#',
  '#........................####..........#',
  '#.....1##...................#..........#',
  '#...........................2..........#',
  '#...#...#...#...#...#...#...#...#...#..#',
  '#.............#........................#',
  '#.............#......###...............#',
  '#........#....#........................#',
  '#...#...##..#.#.#...#...#...#...#...#..#',
  '#........#.............................#',
  '#........###...................####....#',
  'K......................................#',
  '#......................................#',
  '##################....##################',
  '##################....##################',
  '##################....##################',
  '##################.S..##################',
  '########################################',
];
const isOpen = (ch: string) => ch === '.' || ch === 'S';
const LOCKED_DOOR = 'L';

const WALL = 0.3; // 앞벽(선큰 광장 뒷벽) 두께
// 맵 한 칸(m). 기둥(한 칸)이 4칸마다 서서 기둥 간격이 4.8m, 홀은 45m × 19m.
// 기둥이 가늘고 촘촘하면 숲이나 복도처럼 좁아 보인다. 게임처럼 뭉툭하고 듬성듬성하게
const CELL = 1.2;
const ENTRY_COL = 20; // 입구 복도(18~21열)의 가운데 칸 경계. 철문 줄(DOOR.x)에 맞춘다
const FRONT_ROW = 26; // 맵 맨 아래 벽 줄. 이 줄 대신 선큰 광장 뒷벽(철문이 있는 벽)이 선다
const FRONT_FACE = COURT.z0 - WALL / 2; // 그 벽의 안쪽 면
/** 맵 칸 경계(열 c) → 광장 기준 x. 맵의 왼쪽이 철문으로 들어가는 카메라의 왼쪽 */
const colX = (c: number) => DOOR.x + (c - ENTRY_COL) * CELL;
/** 맵 칸 경계(행 r) → 광장 기준 z. 아래 행(입구)일수록 철문 쪽(+z) */
const rowZ = (r: number) => FRONT_FACE + (r - FRONT_ROW) * CELL;

export const ROOM = {
  x0: colX(0),
  x1: colX(B1_MAP[0].length),
  z0: rowZ(0),
  z1: COURT.z0,
  floor: COURT.floor,
  ceiling: -0.9, // 낮은 천장 (서 있으면 머리 위가 답답하다)
};

/** 지하의 트인 공간 (광장 기준 좌표의 상자) */
export interface Space {
  x0: number;
  x1: number;
  y0: number;
  y1: number;
  z0: number;
  z1: number;
}
const open = (x0: number, x1: number, z0: number, z1: number): Space => ({
  x0,
  x1,
  y0: ROOM.floor,
  y1: ROOM.ceiling,
  z0,
  z1,
});
/**
 * 카메라가 지나가는 트인 공간 (underground.ts에서 어둠을 계산할 때 쓴다). 홀 안 기둥은 빼고 친다
 * (카메라는 입구 복도 끝에 서서 기둥 근처에 가지 않는다).
 * 입구 복도는 홀과 두 줄 겹쳐 둬서, 복도 끝(홀 입구)을 벽으로 치지 않게 한다
 */
export const OPEN_SPACES: Space[] = [
  open(colX(1), colX(39), rowZ(6), rowZ(22)), // 홀
  open(colX(18), colX(22), rowZ(20), FRONT_FACE), // 입구 복도
  open(DOOR.x - 0.75, DOOR.x + 0.75, FRONT_FACE - 1, DOOR.z), // 철문 문틀
];
// #endregion

// #region 서버 랙 (게임에는 없다. ㄴ자·ㄱ자 코너와 벽을 따라 버려진 랙을 세운다)
const RACK = { w: 0.7, h: 2.3, d: 1.1 };
const RACK_STEP = 0.72; // 랙 사이 간격 (나란히 붙여 세운다)
const RACK_GAP = 0.03; // 벽과 랙 등 사이
// 랙 앞면(철망 문)이 보는 쪽 → 돌릴 각도. 랙 상자의 +x 면이 앞면이다
const FACE_YAW = { E: 0, W: Math.PI, S: -Math.PI / 2, N: Math.PI / 2 };
type Face = keyof typeof FACE_YAW;
interface RackRun {
  cells: [number, number, number, number]; // 등을 댈 벽 칸 [열0, 열1, 행0, 행1]
  face: Face; // 그 벽의 어느 면에 붙일지 (랙도 그쪽을 본다)
  trim?: number; // 시작 쪽에서 비울 길이(m). 코너에서 다른 줄과 겹치지 않게
  skip?: number[]; // 빠진 랙
  turn?: Record<number, number>; // 틀어져 삐져나온 랙: 번호 → 각도
}
const RACK_RUNS: RackRun[] = [
  // 맨 안쪽 긴 벽 앞 줄 (멀리 정면). 두 대가 빠졌고 한 대는 틀어졌다
  { cells: [16, 22, 7, 7], face: 'S', skip: [3, 8], turn: { 5: 0.25 } },
  // 오른쪽 ㄱ자 벽: 가로 벽 앞 줄과, 그 끝에서 꺾여 내려가는 세로 벽 앞 줄
  { cells: [25, 27, 10, 10], face: 'S', turn: { 0: -0.12 } },
  { cells: [28, 28, 11, 12], face: 'W', trim: RACK.d + 0.05 },
  // 왼쪽 ㄴ자 벽: 세로 벽 안쪽 줄과, 아래 가로 벽 앞 줄
  { cells: [9, 9, 16, 18], face: 'E', skip: [1] },
  { cells: [9, 11, 19, 19], face: 'S', turn: { 4: 0.18 } },
  // 오른쪽 앞 가로 벽 (입구에서 오른쪽에 보인다)
  { cells: [31, 34, 19, 19], face: 'S', skip: [2] },
  // 오른쪽 안 세로 벽
  { cells: [35, 35, 7, 8], face: 'W' },
  // 홀 가운데 짧은 벽 앞
  { cells: [21, 23, 15, 15], face: 'S', skip: [1], turn: { 3: -0.2 } },
];
interface Rack {
  x: number;
  z: number;
  yaw: number;
  lean?: number; // 옆으로 기운 각도 (π/2면 드러누웠다)
}
const LOOSE_RACKS: Rack[] = [
  // 오른쪽 ㄱ자 벽 아래에 쓰러진 랙
  { x: colX(30.5), z: rowZ(16.5), yaw: 0.9, lean: Math.PI / 2 },
  // 왼쪽 세로 벽(14열)에 기댄 랙
  { x: colX(15) + 0.75, z: rowZ(14.6), yaw: FACE_YAW.E, lean: 0.3 },
];
const LED_SIZE: Vec = [0.006, 0.012, 0.03];
const LED_DEAD = 0.4; // 불이 다 꺼진 랙 비율
// 남은 불빛: 대부분 대기 중 붉은 점, 가끔 호박색, 아주 드물게 하늘색 (누적 확률)
const LED_COLORS: [string, number][] = [
  [EMERGENCY, 0.8],
  ['#FFB347', 0.95],
  ['#5CF2FF', 1],
];
const LED_GLOW = 1.4;
// #endregion

// #region 천장, 케이블, 김
const PANEL_ROWS = [7.5, 11, 15, 19]; // 꺼진 형광등 판 줄 (기둥 줄 사이)
const LIT_PANEL = { col: 6, row: 15 }; // 아직 희미하게 켜진 형광등 판 하나 (왼쪽 ㄴ자 벽 옆)
const HANGING_CABLES = 16; // 천장에서 바닥까지 늘어진 케이블
const DRAPED_CABLES = 10; // 천장에서 천장으로 처진 케이블
// 카메라 바로 앞(입구 쪽 가운데)은 케이블을 비운다: 이 열 범위에서 이 행보다 입구 쪽
const ENTRY_CLEAR = { cols: [15, 25], row: 17 };
// 케이블이 랙 가운데에서 이만큼(m) 안으로 들어오면 랙을 뚫는다 (랙 반대각선 0.65m + 케이블 굵기).
// 드러누운 랙은 길게 뻗어 있어서 더 넓게 피한다
const RACK_CLEAR = { standing: 0.85, lying: 1.35 };
const CABLE_CHECKS = 8; // 케이블 길을 마디마다 몇 번 짚어 보는지
const MISTS = 14; // 바닥에 깔린 붉은 김
const HAZE = { count: 40, color: '#6E6878', opacity: 0.12 }; // 홀 전체에 깔린 회색 먼지 안개
// 공기 중에 떠 있는 먼지 알갱이 (빛을 받지 않고 늘 같은 밝기. 멀리 것은 안개에 묻힌다)
const DUST = { count: 4000, size: 0.012, color: '#B9B2C4', opacity: 0.45 };
// 먼지가 제자리 근처를 천천히 떠다니는 폭(m)과 빠르기(1초에 도는 각도, 라디안).
// 알갱이마다 자리로 정한 엇박자로 흔들려서 다 같이 움직이지 않는다
const DUST_DRIFT = { side: 0.25, up: 0.18, speed: 0.2 };
// GPU에서 먼지 자리를 옮기는 코드 (점 재질의 정점 셰이더에 끼워 넣는다).
// 알갱이 하나하나를 CPU에서 옮기지 않아서 개수가 많아도 가볍다
const DUST_SHADER = `#include <begin_vertex>
float phase = dot(position, vec3(12.9898, 78.233, 37.719));
float t = uTime * ${DUST_DRIFT.speed.toFixed(3)};
transformed.x += sin(t * 1.1 + phase) * ${DUST_DRIFT.side.toFixed(3)};
transformed.y += sin(t * 0.8 + phase * 1.3) * ${DUST_DRIFT.up.toFixed(3)};
transformed.z += cos(t * 0.9 + phase * 0.7) * ${DUST_DRIFT.side.toFixed(3)};`;
// #endregion

// #region 색과 빛 (분위기는 붉은 비상등, 생김새는 게임처럼 고르고 흐린 회보라)
// 콘크리트 사진에 곱하는 색. 사진이 크림색이라 푸른 회색을 곱해서 게임 맵의 회보라 벽에 맞춘다
const WALL_TINT = '#7A7A88';
const FLOOR_TINT = '#3C3A44';
const CEILING_TINT = '#3A3842';
const FACADE_TINT = '#8C95A8'; // 선큰 광장에서 보이는 앞벽 바깥 콘크리트
const CONCRETE_TILE = 3; // 콘크리트 사진 한 장이 덮는 길이(m)
// 게임 레이캐스터처럼 동서(±x) 면을 남북 면보다 어둡게 칠해서 기둥 모서리가 읽히게 한다
const SIDE_SHADE = 0.62;
// 조명 없이도 벽이 흐릿하게 보이는 밝기 (게임처럼 어디나 고르게). 멀리는 안개(Exterior.tsx)로 어두워진다
const BASE_GLOW = 0.5;
const RACK_GLOW = 0.25;
const PANEL_COLOR = '#4A4850'; // 꺼진 형광등 판
const FLUORESCENT = '#B8D4CC'; // 아직 켜진 형광등 (병든 듯 푸르스름한 흰빛)
const CABLE_COLOR = '#0B0C10';
const DOOR_COLOR = '#2A2E36'; // 잠긴 철문
const MIST_COLOR = '#FF3A55';
const LAMP_GLOW = 2.2; // 비상등 전구 밝기 (1을 넘는 만큼 번진다)
const HALO_OPACITY = 0.55; // 비상등 뒤 벽에 번진 붉은 빛무리
const HALO_SIZE = [5, 3.4]; // 먼지 낀 공기에 빛이 퍼져서 넓게 번진다
const DOOR_WINDOW_GLOW = 0.45; // 잠긴 문 철망 창 너머 교수님 칸 하늘색 (번지지 않게)
const PANEL_GLOW = 0.7; // 켜진 형광등 판 (번지지 않게 1보다 작게)
const RED_LIGHT = 14; // 잠긴 문 위 비상등 빛 세기
const TEAL_LIGHT = 2.5; // 입구에서 가까운 기둥과 랙을 어둡게 비추는 청록 그늘
const TEAL = '#2A6878';
const PANEL_LIGHT = 3; // 켜진 형광등 아래 고인 빛
const CYAN_LIGHT = 1.5; // 잠긴 문 창에서 새는 빛
// 땅속이라 바깥 하늘빛(Environment)이 비치면 안 된다. 실내 재질은 하늘 반사를 끈다
const NO_SKY = 0;
// #endregion

/** 매번 같은 값이 나오는 난수 */
function seeded(seed: number) {
  let s = seed;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

/** 김(안개)과 빛무리 그림: 가운데가 진하고 가장자리로 갈수록 투명 */
function useMistTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 128;
    canvas.height = 128;
    const g = canvas.getContext('2d');
    if (g) {
      const grad = g.createRadialGradient(64, 64, 4, 64, 64, 64);
      grad.addColorStop(0, 'rgba(255,255,255,0.9)');
      grad.addColorStop(0.5, 'rgba(255,255,255,0.35)');
      grad.addColorStop(1, 'rgba(255,255,255,0)');
      g.fillStyle = grad;
      g.fillRect(0, 0, 128, 128);
    }
    return new CanvasTexture(canvas);
  }, []);
}

/** 면마다 밝기를 정점 색으로 칠한다: 동서(±x) 면은 어둡게 (게임 레이캐스터처럼) */
function shadeFaces(geometry: BufferGeometry) {
  const normal = geometry.attributes.normal;
  const colors = new Float32Array(normal.count * 3);
  for (let i = 0; i < normal.count; i++) {
    const shade = Math.abs(normal.getX(i)) > 0.5 ? SIDE_SHADE : 1;
    colors.set([shade, shade, shade], i * 3);
  }
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  return geometry;
}

/** 벽 상자 하나 (x0~x1, z0~z1, 바닥~천장). 질감이 실제 크기만큼 반복된다 */
function wallBox(
  x0: number,
  x1: number,
  z0: number,
  z1: number,
  y0 = ROOM.floor,
  y1 = ROOM.ceiling,
) {
  const geometry = makeTiledBox(x1 - x0, y1 - y0, z1 - z0, CONCRETE_TILE);
  shadeFaces(geometry);
  geometry.translate((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
  return geometry;
}

/** 맵의 벽 칸을 줄마다 이어진 만큼 상자 하나로 묶어 세우고, 전부 한 덩어리로 합친다 (한 번에 그린다) */
function makeMapWalls() {
  const boxes: BufferGeometry[] = [];
  B1_MAP.slice(0, FRONT_ROW).forEach((line, r) => {
    const solid = (c: number) =>
      c < line.length && !isOpen(line[c]) && line[c] !== LOCKED_DOOR;
    for (let c = 0; c < line.length; c++) {
      if (!solid(c)) continue;
      let end = c;
      while (solid(end + 1)) end++;
      boxes.push(wallBox(colX(c), colX(end + 1), rowZ(r), rowZ(r + 1)));
      c = end;
    }
  });
  return mergeGeometries(boxes);
}

/** 잠긴 문 칸: 문 양옆 문설주와 문 위 벽, 그리고 문 자리 */
const DOOR_PANEL = { width: 1, height: 2.05, depth: 0.08, inset: 0.3 };
function lockedDoor() {
  const r = B1_MAP.findIndex((line) => line.includes(LOCKED_DOOR));
  const c = B1_MAP[r].indexOf(LOCKED_DOOR);
  const x = (colX(c) + colX(c + 1)) / 2;
  const half = DOOR_PANEL.width / 2;
  const top = ROOM.floor + DOOR_PANEL.height;
  const frame = [
    wallBox(colX(c), x - half, rowZ(r), rowZ(r + 1)),
    wallBox(x + half, colX(c + 1), rowZ(r), rowZ(r + 1)),
    wallBox(x - half, x + half, rowZ(r), rowZ(r + 1), top),
  ];
  // 홀 쪽 면에서 조금 들어간 자리에 철문
  const face = rowZ(r + 1);
  return {
    frame,
    x,
    face,
    panel: [
      x,
      ROOM.floor + DOOR_PANEL.height / 2,
      face - DOOR_PANEL.inset,
    ] as Vec,
  };
}

/** 앞벽(선큰 광장 뒷벽): 입구 복도 끝을 막고 지상까지 올라온다. 철문 자리만 비운다 */
function makeFrontWall() {
  const x0 = colX(18) - WALL;
  const x1 = COURT.x1;
  const doorLeft = DOOR.x - DOOR.width / 2;
  const doorRight = DOOR.x + DOOR.width / 2;
  const doorTop = DOOR.bottom + DOOR.height;
  const z0 = COURT.z0 - WALL / 2;
  const z1 = COURT.z0 + WALL / 2;
  return mergeGeometries([
    wallBox(x0, doorLeft, z0, z1, ROOM.floor, 0),
    wallBox(doorRight, x1, z0, z1, ROOM.floor, 0),
    wallBox(doorLeft, doorRight, z0, z1, doorTop, 0),
  ]);
}

/** 벽을 따라 늘어선 랙 자리들 */
function placeRuns() {
  const racks: Rack[] = [];
  for (const run of RACK_RUNS) {
    const [c0, c1, r0, r1] = run.cells;
    const alongX = run.face === 'S' || run.face === 'N';
    const from = (alongX ? colX(c0) : rowZ(r0)) + (run.trim ?? 0);
    const to = alongX ? colX(c1 + 1) : rowZ(r1 + 1);
    const offset = RACK.d / 2 + RACK_GAP;
    // 벽 면에서 랙 가운데까지
    const across = {
      S: rowZ(r1 + 1) + offset,
      N: rowZ(r0) - offset,
      E: colX(c1 + 1) + offset,
      W: colX(c0) - offset,
    }[run.face];
    const count = Math.floor((to - from) / RACK_STEP);
    const margin = (to - from - count * RACK_STEP) / 2;
    for (let k = 0; k < count; k++) {
      if (run.skip?.includes(k)) continue;
      const along = from + margin + (k + 0.5) * RACK_STEP;
      const turn = run.turn?.[k] ?? 0;
      // 틀어진 랙은 벽에서 조금 떨어져 나와 있다
      const pull = Math.abs(turn) * 0.8;
      const outward = { S: 1, N: -1, E: 1, W: -1 }[run.face] * pull;
      racks.push({
        x: alongX ? along : across + outward,
        z: alongX ? across + outward : along,
        yaw: FACE_YAW[run.face] + turn,
      });
    }
  }
  return [...racks, ...LOOSE_RACKS];
}

/** 점 여러 개를 지나는 케이블 한 가닥 */
function cable(points: Vec[], radius: number) {
  const curve = new CatmullRomCurve3(points.map((p) => new Vector3(...p)));
  return new TubeGeometry(curve, 20, radius, 5);
}

/** 랙 상자: 앞면(±x)에만 랙 그림 전체를 입히고, 나머지 면은 그림 속 테두리 철판 한 점을 가리킨다 */
function makeRackGeometry() {
  const geometry = new BoxGeometry(RACK.d, RACK.h, RACK.w);
  const uv = geometry.attributes.uv;
  // BoxGeometry 면 순서: +x, -x, +y, -y, +z, -z (면마다 꼭짓점 4개)
  for (let i = 2 * 4; i < uv.count; i++) uv.setXY(i, ...RACK_PLAIN_UV);
  return geometry;
}

/** 랙 놓는 자리: 기울어도 가장 낮은 모서리가 바닥에 닿게 가운데 높이를 맞춘다 */
function rackPlacement(r: Rack) {
  const lean = r.lean ?? 0;
  const y =
    ROOM.floor +
    (RACK.h / 2) * Math.abs(Math.cos(lean)) +
    (RACK.d / 2) * Math.abs(Math.sin(lean));
  return {
    position: [r.x, y, r.z] as Vec,
    rotation: [0, r.yaw, lean] as Vec,
  };
}

/** 홀 안의 빈 칸 하나를 고른다 (카메라 바로 앞은 피한다) */
function openCell(random: () => number) {
  for (;;) {
    const c = 1 + Math.floor(random() * (B1_MAP[0].length - 2));
    const r = 6 + Math.floor(random() * 16);
    const nearEntry =
      c >= ENTRY_CLEAR.cols[0] &&
      c <= ENTRY_CLEAR.cols[1] &&
      r >= ENTRY_CLEAR.row;
    if (isOpen(B1_MAP[r][c]) && !nearEntry) return { c, r };
  }
}

/**
 * 선큰 광장 뒤 지하 봉인 구역 (실제로는 도서관 아래층 자리). 게임 B1 맵을 그대로 세웠다.
 * 철문 너머 짧은 입구 복도 끝에서, 천장 낮은 넓은 회색 홀에 뭉툭한 기둥이 듬성듬성 서 있다.
 * 게임에는 없는 버려진 서버 랙이 ㄴ자·ㄱ자 벽 코너와 벽을 따라 서 있고, 몇 대는 기대거나 쓰러졌다.
 * 맨 안쪽 잠긴 문(교수님 칸) 위 비상등만 붉게 켜져 있다.
 */
export function Basement({
  onMoveCallout,
}: {
  /** B1 층 주석이 가리키는 점(잠긴 문)을 화면 좌표로 알려 준다 */
  onMoveCallout: MoveLabel;
}) {
  const mist = useMistTexture();
  const concrete = useConcrete();
  const rackTextures = useRackTextures();

  // 떠다니는 먼지: 그릴 때마다 시간을 넘겨준다. 계속 그리는 건 지하에 있을 때만 (Exterior.tsx).
  // 동작 줄이기 설정이면 시간을 0에 묶어 멈춘다
  const dustTime = useRef({ value: 0 });
  useFrame(({ clock }) => {
    if (!PREFERS_REDUCED_MOTION) dustTime.current.value = clock.elapsedTime;
  });
  const driftDust = useCallback(
    (shader: { uniforms: Record<string, unknown>; vertexShader: string }) => {
      shader.uniforms.uTime = dustTime.current;
      shader.vertexShader = `uniform float uTime;
${shader.vertexShader.replace('#include <begin_vertex>', DUST_SHADER)}`;
    },
    [],
  );

  const parts = useMemo(() => {
    const midY = (ROOM.ceiling + ROOM.floor) / 2;
    const width = ROOM.x1 - ROOM.x0;
    const length = rowZ(FRONT_ROW) - ROOM.z0;
    const door = lockedDoor();
    const walls = mergeGeometries([makeMapWalls(), ...door.frame]);
    const plane = makeTiledPlane(width, length, CONCRETE_TILE);

    // 서버 랙 (그림 종류별로 나눠 담는다)과 드문드문 남은 앞면 불빛
    const all = placeRuns();
    const random = seeded(17);
    const racks: { position: Vec; rotation: Vec }[][] = Array.from(
      { length: RACK_VARIANTS },
      () => [],
    );
    const leds: { position: Vec; rotation: Vec; color: Color }[] = [];
    const matrix = new Matrix4();
    const unit = new Vector3(1, 1, 1);
    all.forEach((r, i) => {
      const placed = rackPlacement(r);
      racks[i % RACK_VARIANTS].push(placed);
      if (r.lean || random() < LED_DEAD) return; // 쓰러지거나 기댄 랙은 불이 꺼졌다
      matrix.compose(
        new Vector3(...placed.position),
        new Quaternion().setFromEuler(new Euler(...placed.rotation)),
        unit,
      );
      const count = 1 + Math.floor(random() * 3);
      for (let k = 0; k < count; k++) {
        const roll = random();
        const [hex] = LED_COLORS.find(([, upTo]) => roll < upTo) ?? [EMERGENCY];
        const position = new Vector3(
          RACK.d / 2 + 0.004,
          (random() - 0.3) * (RACK.h - 0.6),
          (random() - 0.5) * (RACK.w - 0.2),
        ).applyMatrix4(matrix);
        leds.push({
          position: position.toArray(),
          rotation: placed.rotation,
          color: new Color(hex).multiplyScalar(LED_GLOW * (0.5 + random())),
        });
      }
    });

    // 천장 형광등 판 (거의 다 꺼졌다): 기둥 줄 사이, 기둥 열 사이 빈 칸 위
    const panels: Box[] = [];
    for (const row of PANEL_ROWS) {
      for (let col = 2; col < B1_MAP[0].length - 1; col += 4) {
        const lit = col === LIT_PANEL.col && row === LIT_PANEL.row;
        if (lit || !isOpen(B1_MAP[Math.floor(row)][col])) continue;
        panels.push({
          position: [colX(col + 0.5), ROOM.ceiling - 0.02, rowZ(row + 0.5)],
          scale: [0.6, 0.04, 1.2],
        });
      }
    }

    // 케이블 (한 덩어리로 합쳐서 한 번에 그린다).
    // 빈 칸만 보고 자리를 고르면 랙이나 벽을 뚫고 지나간다. 지나가는 길 전체가 비었는지 확인하고,
    // 막혔으면 자리를 다시 고른다
    const cableRandom = seeded(5);
    const blocked = (x: number, z: number) => {
      const c = Math.floor(ENTRY_COL + (x - DOOR.x) / CELL);
      const r = Math.floor(FRONT_ROW + (z - FRONT_FACE) / CELL);
      if (!isOpen(B1_MAP[r]?.[c] ?? '#')) return true;
      return all.some(
        (rack) =>
          Math.hypot(rack.x - x, rack.z - z) <
          (rack.lean ? RACK_CLEAR.lying : RACK_CLEAR.standing),
      );
    };
    /** 점들을 이은 길 위를 촘촘히 짚어 보며 랙·벽에 걸리는 곳이 없는지 */
    const pathClear = (points: Vec[]) =>
      points.slice(1).every((to, i) => {
        const from = points[i];
        for (let k = 0; k <= CABLE_CHECKS; k++) {
          const f = k / CABLE_CHECKS;
          const x = from[0] + (to[0] - from[0]) * f;
          const z = from[2] + (to[2] - from[2]) * f;
          if (blocked(x, z)) return false;
        }
        return true;
      });
    /** make가 만든 점들이 비어 있는 길일 때까지 다시 뽑는다 */
    const placeCable = (make: () => Vec[], radius: number) => {
      let points = make();
      while (!pathClear(points)) points = make();
      return cable(points, radius);
    };
    // 천장에서 바닥까지 늘어져 끌린 것
    const hanging = Array.from({ length: HANGING_CABLES }, () =>
      placeCable(
        () => {
          const { c, r } = openCell(cableRandom);
          const x = colX(c + cableRandom());
          const z = rowZ(r + cableRandom());
          const swing = (cableRandom() - 0.5) * 0.6;
          const pool = 0.4 + cableRandom() * 0.8; // 바닥에 끌린 길이
          return [
            [x, ROOM.ceiling, z],
            [x + swing, midY, z + swing * 0.5],
            [x + swing * 0.4, ROOM.floor + 0.05, z + 0.2],
            [x + swing * 0.4 + pool * 0.5, ROOM.floor + 0.03, z + 0.2 + pool],
          ];
        },
        0.02 + cableRandom() * 0.025,
      ),
    );
    // 천장에서 천장으로 처진 것: 안쪽(-z)으로 걸친다 (가로로 걸면 화면을 가로지른다)
    const draped = Array.from({ length: DRAPED_CABLES }, () =>
      placeCable(
        () => {
          const { c, r } = openCell(cableRandom);
          const x0 = colX(c + 0.5);
          const x1 = x0 + (cableRandom() - 0.5) * 0.8;
          const z0 = rowZ(r + 0.5);
          const z1 = z0 - 1.5 - cableRandom() * 2;
          const sag = 0.2 + cableRandom() * 0.6;
          return [
            [x0, ROOM.ceiling, z0],
            [(x0 + x1) / 2, ROOM.ceiling - sag, (z0 + z1) / 2],
            [x1, ROOM.ceiling, z1],
          ];
        },
        0.018 + cableRandom() * 0.02,
      ),
    );
    // 서 있는 랙 꼭대기에서 천장으로 엉켜 올라가는 것
    const rackTop = ROOM.floor + RACK.h;
    const feeds = all
      .filter((r) => !r.lean)
      .flatMap((r) =>
        Array.from({ length: Math.floor(cableRandom() * 3) }, () => {
          const dx = (cableRandom() - 0.5) * 1.6;
          const dz = (cableRandom() - 0.5) * 1.6;
          return cable(
            [
              [r.x + (cableRandom() - 0.5) * 0.3, rackTop, r.z],
              // 가운데 점도 랙 꼭대기보다 위에 둔다 (아래로 내리면 랙 속으로 파고든다)
              [r.x + dx * 0.5, rackTop + 0.06, r.z + dz * 0.5],
              [r.x + dx, ROOM.ceiling, r.z + dz],
            ],
            0.015 + cableRandom() * 0.015,
          );
        }),
      );
    const cables = mergeGeometries([...hanging, ...draped, ...feeds]);

    // 바닥에 깔린 김: 홀 곳곳의 빈 칸
    const mistRandom = seeded(9);
    const mists = Array.from({ length: MISTS }, () => {
      const { c, r } = openCell(mistRandom);
      return {
        position: [
          colX(c + 0.5),
          ROOM.floor + 0.3 + mistRandom() * 0.8,
          rowZ(r + 0.5),
        ] as Vec,
        scale: 4 + mistRandom() * 3,
      };
    });

    // 홀 전체에 깔린 회색 먼지 안개: 바닥에서 허리 높이까지
    const haze = Array.from({ length: HAZE.count }, () => {
      const { c, r } = openCell(mistRandom);
      return {
        position: [
          colX(c + 0.5),
          ROOM.floor + 0.2 + mistRandom() * 1.2,
          rowZ(r + 0.5),
        ] as Vec,
        scale: 6 + mistRandom() * 5,
      };
    });

    // 떠 있는 먼지 알갱이: 홀과 입구 복도 공기 속에 고루 흩뿌린다
    const dustRandom = seeded(23);
    const dustPositions = new Float32Array(DUST.count * 3);
    for (let i = 0; i < DUST.count; i++) {
      dustPositions.set(
        [
          colX(1) + dustRandom() * (colX(39) - colX(1)),
          ROOM.floor + dustRandom() * (ROOM.ceiling - ROOM.floor),
          rowZ(6) + dustRandom() * (FRONT_FACE - rowZ(6)),
        ],
        i * 3,
      );
    }
    const dust = new BufferGeometry();
    dust.setAttribute('position', new BufferAttribute(dustPositions, 3));

    return {
      walls,
      front: makeFrontWall(),
      plane,
      door,
      rackGeometry: makeRackGeometry(),
      racks,
      leds,
      panels,
      cables,
      mists,
      haze,
      dust,
    };
  }, []);

  const lampGlow = useMemo(
    () => new Color(EMERGENCY).multiplyScalar(LAMP_GLOW),
    [],
  );
  const doorWindow = useMemo(
    () => new Color(GLASS_LIT).multiplyScalar(DOOR_WINDOW_GLOW),
    [],
  );
  const panelGlow = useMemo(
    () => new Color(FLUORESCENT).multiplyScalar(PANEL_GLOW),
    [],
  );
  const mistColor = useMemo(() => new Color(MIST_COLOR), []);
  const midX = (ROOM.x0 + ROOM.x1) / 2;
  const midZ = (ROOM.z0 + rowZ(FRONT_ROW)) / 2;
  const { door } = parts;
  // 비상등: 잠긴 문 위 (교수님 칸 쪽). 맨 안쪽에서 홀 전체로 붉게 번진다
  const lamp: Vec = [door.x, ROOM.ceiling - 0.2, door.face + 0.06];
  const litPanel: Vec = [
    colX(LIT_PANEL.col + 0.5),
    ROOM.ceiling - 0.045,
    rowZ(LIT_PANEL.row + 0.5),
  ];

  return (
    <group>
      {/* 맵의 벽과 기둥 (한 덩어리) */}
      <mesh geometry={parts.walls} castShadow receiveShadow>
        <meshStandardMaterial
          {...concrete}
          color={WALL_TINT}
          vertexColors
          roughness={0.95}
          emissive={WALL_TINT}
          emissiveMap={concrete.map}
          emissiveIntensity={BASE_GLOW}
          envMapIntensity={NO_SKY}
        />
      </mesh>
      {/* 앞벽은 바깥(선큰 광장)에서도 보여서 하늘빛을 그대로 받는다 */}
      <mesh geometry={parts.front} castShadow receiveShadow>
        <meshStandardMaterial
          {...concrete}
          color={FACADE_TINT}
          roughness={0.95}
        />
      </mesh>
      {/* 바닥: 살짝 젖은 듯 번들거려 비상등 빛이 비친다 */}
      <mesh
        position={[midX, ROOM.floor, midZ]}
        rotation={[-Math.PI / 2, 0, 0]}
        geometry={parts.plane}
        receiveShadow
      >
        <meshStandardMaterial
          {...concrete}
          color={FLOOR_TINT}
          roughness={0.5}
          emissive={FLOOR_TINT}
          emissiveMap={concrete.map}
          emissiveIntensity={BASE_GLOW}
          envMapIntensity={NO_SKY}
        />
      </mesh>
      {/* 천장: 아래를 보는 면 */}
      <mesh
        position={[midX, ROOM.ceiling, midZ]}
        rotation={[Math.PI / 2, 0, 0]}
        geometry={parts.plane}
      >
        <meshStandardMaterial
          {...concrete}
          color={CEILING_TINT}
          roughness={0.95}
          emissive={CEILING_TINT}
          emissiveMap={concrete.map}
          emissiveIntensity={BASE_GLOW}
          envMapIntensity={NO_SKY}
        />
      </mesh>
      <Boxes boxes={parts.panels}>
        <meshStandardMaterial
          color={PANEL_COLOR}
          roughness={0.6}
          envMapIntensity={NO_SKY}
        />
      </Boxes>
      {/* 아직 희미하게 켜진 형광등 판 하나 */}
      <mesh position={litPanel}>
        <boxGeometry args={[0.56, 0.01, 1.16]} />
        <meshBasicMaterial color={panelGlow} toneMapped={false} />
      </mesh>

      {/* B1 층 주석이 가리키는 점: 잠긴 문 철망 창 */}
      <ScreenAnchor
        id="b1"
        position={[door.panel[0], ROOM.floor + 1.55, door.panel[2]]}
        onMove={onMoveCallout}
      />
      {/* 잠긴 철문과 손바닥만 한 철망 창 (너머가 교수님 칸) */}
      <mesh position={door.panel}>
        <boxGeometry
          args={[DOOR_PANEL.width, DOOR_PANEL.height, DOOR_PANEL.depth]}
        />
        <meshStandardMaterial
          color={DOOR_COLOR}
          metalness={0.6}
          roughness={0.5}
          envMapIntensity={NO_SKY}
        />
      </mesh>
      <mesh
        position={[
          door.panel[0],
          ROOM.floor + 1.55,
          door.panel[2] + DOOR_PANEL.depth / 2 + 0.005,
        ]}
      >
        <planeGeometry args={[0.3, 0.3]} />
        <meshBasicMaterial color={doorWindow} toneMapped={false} />
      </mesh>

      {parts.racks.map((list, variant) => (
        <Instances
          key={list[0].position.join()}
          limit={list.length}
          castShadow
          receiveShadow
        >
          <primitive object={parts.rackGeometry} attach="geometry" />
          <meshStandardMaterial
            {...rackTextures[variant]}
            roughness={0.55}
            metalness={0.3}
            emissive="#ffffff"
            emissiveMap={rackTextures[variant].map}
            emissiveIntensity={RACK_GLOW}
            envMapIntensity={NO_SKY}
          />
          {list.map((r) => (
            <Instance
              key={r.position.join()}
              position={r.position}
              rotation={r.rotation}
            />
          ))}
        </Instances>
      ))}
      <Instances limit={parts.leds.length}>
        <boxGeometry args={LED_SIZE} />
        <meshBasicMaterial toneMapped={false} />
        {parts.leds.map((l) => (
          <Instance
            key={l.position.join()}
            position={l.position}
            rotation={l.rotation}
            color={l.color}
          />
        ))}
      </Instances>
      <mesh geometry={parts.cables} castShadow>
        <meshStandardMaterial
          color={CABLE_COLOR}
          roughness={0.5}
          envMapIntensity={NO_SKY}
        />
      </mesh>

      {/* 비상등: 작은 전구와 벽에 번진 빛무리. 안개 속에서도 보이게 안개를 받지 않는다 */}
      <mesh position={lamp}>
        <boxGeometry args={[0.28, 0.1, 0.1]} />
        <meshBasicMaterial color={lampGlow} toneMapped={false} fog={false} />
      </mesh>
      <mesh position={[lamp[0], lamp[1] - 0.4, door.face + 0.1]}>
        <planeGeometry args={[HALO_SIZE[0], HALO_SIZE[1]]} />
        <meshBasicMaterial
          map={mist}
          color={EMERGENCY}
          transparent
          opacity={HALO_OPACITY}
          depthWrite={false}
          blending={AdditiveBlending}
          toneMapped={false}
          fog={false}
        />
      </mesh>

      {/* 빛: 잠긴 문 위 붉은 비상등, 입구 쪽 청록 그늘, 켜진 형광등 하나, 문 창의 하늘색 */}
      <pointLight
        position={[lamp[0], lamp[1] - 0.4, door.face + 1.5]}
        color={EMERGENCY}
        intensity={RED_LIGHT}
        distance={12}
        decay={1.6}
      />
      <pointLight
        position={[DOOR.x, ROOM.floor + 1.4, rowZ(21)]}
        color={TEAL}
        intensity={TEAL_LIGHT}
        distance={14}
        decay={1.5}
      />
      <pointLight
        position={[litPanel[0], ROOM.ceiling - 0.3, litPanel[2]]}
        color={FLUORESCENT}
        intensity={PANEL_LIGHT}
        distance={6}
        decay={2}
      />
      <pointLight
        position={[door.panel[0], ROOM.floor + 1.5, door.panel[2] + 0.6]}
        color={GLASS_LIT}
        intensity={CYAN_LIGHT}
        distance={2.5}
        decay={2}
      />
      {/* 회색 먼지 안개와 떠 있는 먼지 알갱이 */}
      <Instances limit={parts.haze.length}>
        <planeGeometry args={[1, 0.5]} />
        <meshBasicMaterial
          map={mist}
          color={HAZE.color}
          transparent
          opacity={HAZE.opacity}
          depthWrite={false}
          blending={AdditiveBlending}
        />
        {parts.haze.map((m) => (
          <Instance
            key={m.position.join()}
            position={m.position}
            scale={m.scale}
          />
        ))}
      </Instances>
      <points geometry={parts.dust}>
        <pointsMaterial
          map={mist}
          color={DUST.color}
          size={DUST.size}
          transparent
          opacity={DUST.opacity}
          depthWrite={false}
          blending={AdditiveBlending}
          onBeforeCompile={driftDust}
        />
      </points>
      {/* 바닥에 깔린 김: 더하기 섞기라 겹칠수록 붉게 빛난다 */}
      <Instances limit={parts.mists.length}>
        <planeGeometry args={[1, 0.5]} />
        <meshBasicMaterial
          map={mist}
          color={mistColor}
          transparent
          opacity={0.09}
          depthWrite={false}
          blending={AdditiveBlending}
          toneMapped={false}
        />
        {parts.mists.map((m) => (
          <Instance
            key={m.position.join()}
            position={m.position}
            scale={m.scale}
          />
        ))}
      </Instances>
    </group>
  );
}

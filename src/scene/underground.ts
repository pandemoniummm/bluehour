import { Vector3 } from 'three';
import { OPEN_SPACES } from './Basement';
import type { Space } from './Basement';
import { COURT, COURT_OFFSET, COURT_TURN, DOOR } from './SunkenCourt';

// #region 땅속에서 화면을 덮는 어둠
/**
 * 카메라가 그리는 가장 가까운 거리(m). 벽이 이보다 가까우면 잘려서 벽 너머가 비친다.
 * 그래서 벽에서 이 거리 안이면 완전히 어둡게 한다 (Exterior.tsx의 카메라 near와 같은 값)
 */
export const CAMERA_NEAR = 0.3;
const UP = new Vector3(0, 1, 0);
const OFFSET = new Vector3(...COURT_OFFSET);
const WALL = 0.3; // 옹벽 두께
// 땅 위에서 CAMERA_NEAR보다 이만큼(m) 더 높은 곳부터 땅에 가까울수록 어두워진다
const ABOVE_BAND = 0.6;
// 땅 밑 트인 곳에서 벽(철문 포함)에 CAMERA_NEAR보다 이만큼(m) 더 가까우면 어두워지기 시작한다
const INSIDE_BAND = 0.2;
// #endregion

// 선큰 광장 (위는 하늘로 트여 있다). 뒤(z0)는 지하 앞벽과 철문
const COURT_SPACE: Space = {
  x0: COURT.x0 + WALL,
  x1: COURT.x1 - WALL,
  y0: COURT.floor,
  y1: 0,
  z0: DOOR.z,
  z1: COURT.z1 - WALL,
};

const inside = (p: Vector3, s: Space) =>
  p.x >= s.x0 &&
  p.x <= s.x1 &&
  p.y >= s.y0 &&
  p.y <= s.y1 &&
  p.z >= s.z0 &&
  p.z <= s.z1;

/** 막힌 공간 안에서 가장 가까운 벽(바닥, 천장 포함)까지 거리. 공간 밖이면 -1 */
function distanceInRoom(p: Vector3, s: Space) {
  if (!inside(p, s)) return -1;
  return Math.min(
    p.x - s.x0,
    s.x1 - p.x,
    p.y - s.y0,
    s.y1 - p.y,
    p.z - s.z0,
    s.z1 - p.z,
  );
}

/** 선큰 광장 안(땅 밑)에서 가장 가까운 옹벽·바닥·뒷벽(철문)까지 거리. 광장 밖이면 -1 */
function distanceInCourt(p: Vector3) {
  if (!inside(p, COURT_SPACE)) return -1;
  const s = COURT_SPACE;
  return Math.min(p.x - s.x0, s.x1 - p.x, p.y - s.y0, p.z - s.z0, s.z1 - p.z);
}

const local = new Vector3();

/** 장면 좌표를 광장 기준 좌표로 되돌린다 (놓을 때 한 것의 반대: 옮긴 만큼 빼고 반대로 돌린다) */
const toCourt = (world: Vector3) =>
  local.copy(world).sub(OFFSET).applyAxisAngle(UP, -COURT_TURN);

/** 벽(땅)까지 거리 d로 어둠 진하기를 구한다: CAMERA_NEAR 안이면 1, band만큼 더 멀어지면 0 */
const fade = (d: number, band = ABOVE_BAND) =>
  Math.min(1, Math.max(0, 1 - (d - CAMERA_NEAR) / band));

/**
 * 카메라가 땅이나 벽 속에 얼마나 묻혔는지 (0~1). 화면을 덮는 어둠의 진하기로 쓴다.
 * - 땅 위: 선큰 광장 위는 트여 있어서 0, 그 밖은 땅에 가까울수록 진하다.
 * - 땅 밑: 지하 홀·입구 복도나 선큰 광장 밖(흙, 벽, 철문 속)이면 1이다. 안이면 벽에 가까울수록 진하다.
 * 땅 높이만 보면 지하 천장 위 흙 속이나 벽을 지날 때 덜 어두워서 벽 단면이 비친다.
 */
export function buriedAt(world: Vector3) {
  toCourt(world);
  if (world.y >= 0) {
    const overCourt =
      local.x >= COURT_SPACE.x0 &&
      local.x <= COURT_SPACE.x1 &&
      local.z >= COURT_SPACE.z0 &&
      local.z <= COURT_SPACE.z1;
    return overCourt ? 0 : fade(world.y);
  }
  const room = Math.max(
    ...OPEN_SPACES.map((s) => distanceInRoom(local, s)),
    distanceInCourt(local),
  );
  if (room < 0) return 1;
  return fade(room, INSIDE_BAND);
}

/** 카메라가 철문 안(지하)에 들어왔는지. 지하에서는 안개를 짙게 바꿔 멀리를 어둠에 묻는다 */
export function indoorsAt(world: Vector3) {
  toCourt(world);
  return world.y < 0 && local.z < DOOR.z;
}

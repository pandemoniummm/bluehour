import { Suspense, useEffect, useMemo, useRef } from 'react';
import type { ComponentProps } from 'react';
import { Canvas, useFrame, useThree } from '@react-three/fiber';
import { CatmullRomCurve3, Color, Vector3 } from 'three';
import type { Fog, HemisphereLight, PerspectiveCamera } from 'three';
import { Environment, Lightformer } from '@react-three/drei';
import { Bloom, EffectComposer } from '@react-three/postprocessing';
import {
  AMBIENT_GROUND,
  AMBIENT_SKY,
  DAWN_LIGHT,
  FOG_COLOR,
  PREFERS_REDUCED_MOTION,
  SKY_HORIZON,
  SKY_MID,
} from '@/constants';
import { Basement } from './Basement';
import { Campus } from './Campus';
import { CourtyardBuilding } from './CourtyardBuilding';
import { installHeightFog } from './heightFog';
import { Sky } from './Sky';
import { COURT_OFFSET, COURT_TURN, SunkenCourt } from './SunkenCourt';
import { useDragLook } from './useDragLook';
import { Surroundings } from './Surroundings';
import { buriedAt, CAMERA_NEAR, indoorsAt } from './underground';

type Vec = [number, number, number];

// 새벽 높이 안개: 재질이 처음 준비되기 전에 안개 계산을 바꿔 둔다 (heightFog.ts)
installHeightFog();

// #region 카메라: 스크롤 구간마다 서는 자리 (정문 → 8F → 3F → B1 → 멀리서)
/** 스크롤 한 화면 높이마다 한 구간씩 넘어간다. 순서는 App의 구간 순서와 같다. */
// fov: 세로 시야각(도)
// shift: 렌즈 시프트. 카메라는 수평으로 둔 채 화면만 위로 밀어 올린다 (건축 사진 기법).
//        고개를 들어 올려다보면 세로선이 위로 모여 가로등과 벽이 기울어 보이는데, 이렇게 하면 곧게 선다.
// sway: 마우스 시차 배율. 좁은 서버실 통로에서는 작게 해서 랙 속으로 파고들지 않게 한다
// approach / retreat: 이 자리로 들어오기 전 / 이 자리에서 나간 뒤 지나가는 점.
//       자리와 지나가는 점을 처음부터 끝까지 곡선 하나로 잇는다 (아래 RAIL)
// pace: 앞 자리에서 이 자리로 오는 동안 스크롤을 따라가는 빠르기 배수 (작을수록 천천히, 없으면 길이로 정한다)
export const CAMERA_STOPS: {
  position: Vec;
  target: Vec;
  fov: number;
  shift: number;
  sway: number;
  approach?: Vec[];
  retreat?: Vec[];
  pace?: number;
  fixed?: boolean; // 세로 화면에서도 물러나지 않는다 (좁은 지하처럼 뒤에 벽이 있는 자리)
}[] = [
  { position: [-3, 1.3, 37], target: [0, 3, 0], fov: 64, shift: 0.64, sway: 1 }, // 안뜰 끝에서 공학관을 올려다보기
  {
    position: [-18, 25, 30],
    target: [-1, 23.5, 4],
    fov: 50,
    shift: 0,
    sway: 1,
  }, // 8F 창 높이 (왼쪽에서. 8F와 3F를 좌우로 번갈아 둬서 그 사이를 건물 앞을 가로지르며 내려간다)
  { position: [18, 9.5, 30], target: [1, 8, 4], fov: 50, shift: 0, sway: 1 }, // 3F 창 높이 (오른쪽에서. 여기서 왼쪽 선큰 광장으로 한 방향으로 미끄러져 간다)
  {
    position: [-30, -1.8, 12.7],
    fixed: true,
    target: [-48, -2, 13.6],
    fov: 60,
    shift: 0,
    sway: 0.15,
    // 선큰 광장 계단 꼭대기로 내려앉은 다음, 사람이 걷듯 계단을 따라 내려가 그대로 철문을 지나
    // 게임처럼 짧은 입구 복도 끝에 선다. 계단, 철문, 입구 복도가 한 줄(z = 12.7)에 놓여 있어서 꺾이는 곳이 없다.
    // 홀 맨 안쪽 잠긴 문(비상등)이 보이게 살짝 왼쪽을 본다
    // 3F(오른쪽)에서 계단 꼭대기까지는 앞마당 위를 거의 일직선으로 비스듬히 내려간다.
    // 왼쪽 가로등 등갓 위로 1.9m쯤 떨어져 지나간다.
    // 계단 앞 하늘에서 미리 계단 줄에 들어선다: 곡선은 점을 지날 때 앞뒤 점을 잇는 방향으로 가서,
    // 줄 위 점이 계단 꼭대기 하나뿐이면 3F에서 비스듬히 오던 기세로 계단 위에서 오른쪽으로 휘청한다
    approach: [
      [-9, 6.4, 12.7], // 앞마당 위, 계단 줄 (가로등보다 높게)
      [-12.5, 4.2, 12.7], // 계단 앞, 계단 줄
      [-17.3, 1.6, 12.7], // 계단 꼭대기, 눈높이
      [-23, -1.8, 12.7], // 계단 바닥
    ],
    // 나갈 때는 같은 길로 뒷걸음질해 계단을 올라간 다음 멀어진다
    retreat: [
      [-23, -1.8, 12.7],
      [-17.3, 1.6, 12.7],
      [-12.5, 4.5, 13.5],
    ],
    pace: 0.5, // 3F에서 여기까지는 길고 휘어서 천천히 (약 2.5초)
  }, // 선큰 광장 철문 너머 지하 홀 입구
  { position: [-8, 30, 80], target: [3, 12, 0], fov: 50, shift: 0, sway: 1 }, // 멀리 물러나기
];
const FOLLOW_SPEED = 3.5; // 클수록 스크롤(과 마우스)을 빨리 따라간다
// 마우스를 움직이면 카메라가 살짝 따라 움직이는 폭(m). 크면 오래 볼 때 멀미가 나서 작게 둔다
const PARALLAX_X = 1;
const PARALLAX_Y = 0.5;
const UP = new Vector3(0, 1, 0);
const READY_FRAMES = 3; // 이만큼 그린 뒤 로딩 화면을 걷는다
const ANTIALIAS_SAMPLES = 4; // 계단 방지 표본 수 (0이면 가장자리가 톱니처럼 보인다)
// 손가락으로 쓰는 기기(폰·태블릿). 화면이 촘촘해서 계단 방지가 거의 티가 안 나고 무겁기만 해서 끈다.
// 빛 번짐도 절반 크기로 계산한다
const TOUCH =
  typeof window !== 'undefined' &&
  window.matchMedia('(pointer: coarse)').matches;
const BLOOM_SCALE = TOUCH ? 0.5 : 1;
const SETTLED = 0.01; // 카메라가 목표에 이만큼 가까워지면 다시 그리기를 멈춘다
const PROJECTION_SHIFT_Y = 9; // 원근 투영 행렬에서 화면 세로 치우침이 들어가는 칸 번호
const FIRST_UNDERGROUND_STOP = 3; // CAMERA_STOPS에서 처음으로 땅 밑에 있는 구간 (B1)
// 자리까지 남은 진행률이 이보다 작으면 도착 (구간 하나 = 1). B1은 구간이 길어서
// 0.08이면 아직 철문 밖(선큰 광장)일 때 도착으로 쳐서, 철문 안 1m쯤 들어온 뒤가 되게 작게 둔다
const ARRIVED = 0.03;
const RAIL_SETTLED = 0.0005; // 진행률이 스크롤에 이만큼 가까워지고 거의 멈추면 다 온 것으로 친다
// 진행률은 무게 있는 스프링처럼 따라간다: 천천히 가속해서 가다가 부드럽게 선다 (튀어 나가지 않는다).
// 클수록 빨리 따라간다 (1초에 도는 각도, 라디안). 넘치지 않고 딱 멈추는 값(임계 감쇠)으로 묶어 둔다
const SPRING = 3.2;
const SPRING_STEP = 1 / 60; // 스프링을 계산하는 시간 조각(초). 프레임이 길어도 튀지 않게 잘게 나눈다
const MAX_FRAME = 0.25; // 화면이 오래 멈췄다가 다시 그릴 때 한 번에 계산하는 시간 상한(초)
// 이보다 긴 구간(m)은 천천히 따라가서, 긴 구간을 너무 빨리 지나가지 않게 한다 (길이 비의 제곱근만큼)
const PACE_LENGTH = 22;
const RAIL_SAMPLES = 2000; // 길 길이를 잴 때 나누는 수
// 세로 화면 구도: 카메라는 세로 시야각을 기준으로 잡혀서, 폰 세로 화면에서는 좌우가 확 좁아진다
// (같은 설정으로 PC 가로 화면은 좌우 79°, 폰 세로는 24°). 화면이 세로로 길수록 바라보는 곳에서
// 뒤로 물러나고 시야각을 넓혀 건물 전체가 들어오게 한다
const WIDE_ASPECT = 1; // 이보다 넓은 화면은 그대로
const TALL_ASPECT = 0.46; // 폰 세로 화면 (이때 가장 많이 물러난다)
const TALL_PULL = 0.75; // 가장 세로일 때 바라보는 곳까지 거리를 이만큼 더 늘린다 (1.75배)
const TALL_WIDEN = 14; // 가장 세로일 때 시야각을 이만큼(도) 넓힌다
// 가장 세로일 때 렌즈 시프트를 이만큼 덜 쓴다. 세로 화면은 위아래가 넉넉해서 그대로 두면 하늘만 커지고 건물이 바닥에 깔린다
const TALL_SHIFT_CUT = 0.6;
// 화면 픽셀 배율 상한. 고해상도 화면(2~3배)에서도 1.5배까지만 그려서 폰 부담을 줄인다
const MAX_PIXEL_RATIO: [number, number] = [1, 1.5];
// #endregion

// #region 빛
const AMBIENT_INTENSITY = 1.8; // 하늘빛. 블루아워는 하늘이 밝아서 그늘도 짙은 파랑이다
// 지하(철문 안)에서는 하늘빛을 예전 밤 세기로 되돌린다 (지하 분위기는 바깥과 따로 맞춰 두었다)
const SKY_LIGHT = 'sky-light'; // 하늘빛 조명 이름 (지하에 들어서면 찾아서 바꾼다)
const UNDER_AMBIENT = { sky: '#5A7FC0', ground: '#0A1224', intensity: 1.1 };
const DAWN_POSITION: Vec = [70, 35, -90]; // 건물 뒤 오른쪽 지평선
const DAWN_INTENSITY = 0.9;
const FILL_POSITION: Vec = [-40, 25, 80]; // 카메라 쪽 왼편 위
const FILL_INTENSITY = 0.55;
const SHADOW_RANGE = 70;
const SHADOW_SIZE = 1024; // 그림자 지도 해상도
const FOG_NEAR = 35;
const FOG_FAR = 200; // 새벽 공기: 먼 도시와 뒷산이 밝은 파랑으로 흐려진다
// 지하(철문 안)에서는 안개를 짙게 바꾼다. 멀어질수록 먼지 낀 회색 공기에 묻혀서 홀이 끝없어 보인다.
// 검정이 아니라 어두운 회보라라서, 먼 기둥이 까맣게 끊기지 않고 뿌옇게 흐려진다
const DUST_FPS = 30; // 지하에서 먼지가 떠다니는 동안 1초에 그리는 장 수 (폰 발열을 줄이려고 60의 반)
const UNDER_FOG = { color: '#26232C', near: 1, far: 18 };
// #endregion

/**
 * 처음부터 끝까지 이어진 카메라 길 하나(path)와 바라보는 곳의 길 하나(look).
 * 자리(정문, 8F, ...)와 지나가는 점을 모두 한 곡선으로 이어서, 자리 사이 이음매에서도 꺾이지 않는다.
 * - stopAt: 각 자리가 길 전체 길이의 몇 % 지점인지 (0~1)
 * - segment: 자리와 다음 자리 사이 길 길이(m)
 */
/** 자리 하나를 화면 비율에 맞춘다 (tall: 0 = 가로 화면, 1 = 폰 세로 화면) */
function framed(i: number, tall: number) {
  const stop = CAMERA_STOPS[i];
  if (stop.fixed || tall === 0) return stop;
  const [tx, ty, tz] = stop.target;
  const pull = 1 + TALL_PULL * tall;
  return {
    ...stop,
    position: stop.position.map(
      (p, k) => [tx, ty, tz][k] + (p - [tx, ty, tz][k]) * pull,
    ) as Vec,
    fov: stop.fov + TALL_WIDEN * tall,
    shift: stop.shift * (1 - TALL_SHIFT_CUT * tall),
  };
}

/** 화면 비율(tall)에 맞춘 카메라 길 */
function buildRail(tall: number) {
  const points: Vector3[] = [];
  const looks: Vector3[] = [];
  const stopIndex: number[] = [];
  CAMERA_STOPS.forEach((original, i) => {
    const stop = framed(i, tall);
    // 지나가는 점에서는 그 자리가 바라보는 곳을 미리(나중까지) 본다
    const add = (p: Vec) => {
      points.push(new Vector3(...p));
      looks.push(new Vector3(...stop.target));
    };
    original.approach?.forEach(add);
    stopIndex.push(points.length);
    add(stop.position);
    original.retreat?.forEach(add);
  });
  // centripetal: 점 사이가 들쭉날쭉해도 곡선이 고리를 만들거나 크게 튀어 나가지 않는다
  const path = new CatmullRomCurve3(points, false, 'centripetal');
  const look = new CatmullRomCurve3(looks, false, 'centripetal');
  path.arcLengthDivisions = RAIL_SAMPLES; // 길 위 자리를 찾을 때도 같은 잣대로 잰다
  const lengths = path.getLengths();
  const total = lengths[RAIL_SAMPLES];
  const stopAt = stopIndex.map(
    (k) =>
      lengths[Math.round((k / (points.length - 1)) * RAIL_SAMPLES)] / total,
  );
  const segment = stopAt.slice(1).map((u, i) => (u - stopAt[i]) * total);
  return { tall, path, look, stopAt, segment, total };
}
type Rail = ReturnType<typeof buildRail>;

interface ScrollCameraProps {
  onStop: (stop: number) => void;
  /** 카메라가 어느 자리에 다 와서 섰는지 (이동 중이면 null). 층 주석은 도착한 뒤에만 띄운다 */
  onArrive: (stop: number | null) => void;
  onReady: () => void;
  /** 카메라가 땅과 벽을 지나갈 때 화면을 덮을 어둠의 진하기 (0~1) */
  onCurtain: (opacity: number) => void;
}

/** 스크롤 위치에 맞춰 카메라를 구간 사이로 부드럽게 옮긴다 */
function ScrollCamera({
  onStop,
  onArrive,
  onReady,
  onCurtain,
}: ScrollCameraProps) {
  // 매 프레임 다시 쓰는 벡터들 (프레임마다 새로 만들지 않는다)
  const v = useMemo(
    () => ({
      base: new Vector3(), // 길 위 자리
      look: new Vector3(), // 바라보는 곳
      side: new Vector3(),
      outdoorFog: new Color(FOG_COLOR),
      outdoorSky: new Color(AMBIENT_SKY),
      outdoorGround: new Color(AMBIENT_GROUND),
      indoorSky: new Color(UNDER_AMBIENT.sky),
      indoorGround: new Color(UNDER_AMBIENT.ground),
      indoorFog: new Color(UNDER_FOG.color),
      sway: new Vector3(), // 마우스 시차로 옮겨 갈 만큼
      swayNow: new Vector3(), // 지금 옮겨 간 만큼
    }),
    [],
  );
  // 길 위 진행률(at, 0 = 정문, 1 = 8F, ...)과 그 빠르기(speed). 스크롤 위치를 스프링처럼 따라간다
  const rail = useRef<{ at: number; speed: number } | null>(null);
  const lastStop = useRef(-1);
  const track = useRef<Rail | null>(null);
  const lastArrive = useRef<number | null>(-1);
  const lastIndoors = useRef<boolean | null>(null);
  const lastCurtain = useRef(0);
  const frames = useRef(0);
  const dustTimer = useRef<number | null>(null);
  const invalidate = useThree((state) => state.invalidate);
  // 끌어서 둘러보기: 목표 각도(dragTarget)를 지금 각도(turn)가 부드럽게 따라간다
  const dragTarget = useDragLook(invalidate);
  const turn = useRef({ yaw: 0, pitch: 0 });

  // 화면을 떠나면 먼지용 다시 그리기 예약을 지운다
  useEffect(
    () => () => {
      if (dustTimer.current !== null) window.clearTimeout(dustTimer.current);
    },
    [],
  );

  // 화면이 바뀔 일이 생길 때만 다시 그리게 한다 (가만히 있으면 GPU를 쓰지 않는다)
  useEffect(() => {
    const redraw = () => invalidate();
    window.addEventListener('scroll', redraw, { passive: true });
    window.addEventListener('pointermove', redraw, { passive: true });
    return () => {
      window.removeEventListener('scroll', redraw);
      window.removeEventListener('pointermove', redraw);
    };
  }, [invalidate]);

  useFrame(({ camera, pointer, gl, scene, size }, dt) => {
    const last = CAMERA_STOPS.length - 1;
    const t = Math.min(Math.max(window.scrollY / window.innerHeight, 0), last);

    // 화면 비율에 맞춘 카메라 길 (비율이 0.1 단위로 바뀔 때만 다시 만든다)
    const aspect = size.width / size.height;
    const tall =
      Math.round(
        Math.min(
          Math.max((WIDE_ASPECT - aspect) / (WIDE_ASPECT - TALL_ASPECT), 0),
          1,
        ) * 10,
      ) / 10;
    if (track.current?.tall !== tall) track.current = buildRail(tall);
    const RAIL = track.current;

    // 달리 트랙처럼: 카메라는 늘 정해진 길 위에 있고, 길 위 진행률(rail)만 스크롤(t)을 천천히 따라간다.
    // 카메라 위치를 늦게 따라가게 하면 곡선이나 꺾인 길에서 지름길로 질러가 벽을 뚫는다
    if (rail.current === null) rail.current = { at: t, speed: 0 };
    const s = rail.current;
    const seg = Math.min(Math.floor(s.at), last - 1);
    const pace =
      CAMERA_STOPS[seg + 1].pace ??
      Math.min(1, Math.sqrt(PACE_LENGTH / RAIL.segment[seg]));
    const w = SPRING * pace;
    // 스프링: 남은 거리만큼 당기고(w²) 빠르기만큼 붙잡는다(2w). 시간을 잘게 나눠 계산한다
    for (let left = Math.min(dt, MAX_FRAME); left > 0; left -= SPRING_STEP) {
      const h = Math.min(left, SPRING_STEP);
      s.speed += (w * w * (t - s.at) - 2 * w * s.speed) * h;
      s.at = Math.min(Math.max(s.at + s.speed * h, 0), last);
    }
    if (Math.abs(t - s.at) < RAIL_SETTLED && Math.abs(s.speed) < RAIL_SETTLED) {
      s.at = t;
      s.speed = 0;
    }
    const follow = 1 - Math.exp(-dt * FOLLOW_SPEED);
    const r = s.at;
    const i = Math.min(Math.floor(r), last - 1);
    const k = r - i; // 지금 구간에서 간 만큼 (0~1)
    const a = framed(i, tall);
    const b = framed(i + 1, tall);

    // 길 전체에서 몇 % 지점인지로 바꿔서 곡선 위 자리와 바라보는 곳을 구한다
    const u = RAIL.stopAt[i] + (RAIL.stopAt[i + 1] - RAIL.stopAt[i]) * k;
    RAIL.path.getPointAt(u, v.base); // 곡선 길이를 따라 고르게
    RAIL.look.getPoint(RAIL.path.getUtoTmapping(u, u * RAIL.total), v.look);

    // 마우스 시차: 카메라가 바라보는 방향의 옆과 위로 살짝 움직인다.
    // 장면 x축으로 움직이면 옆을 보는 구간(B1)에서는 앞뒤로 움직여서 뒤의 옹벽을 뚫고 나간다
    const sway = a.sway + (b.sway - a.sway) * k;
    v.side.subVectors(v.look, v.base).cross(UP).normalize();
    v.sway
      .copy(v.side)
      .multiplyScalar(pointer.x * PARALLAX_X * sway)
      .addScaledVector(UP, pointer.y * PARALLAX_Y * sway);
    v.swayNow.lerp(v.sway, follow);
    camera.position.copy(v.base).add(v.swayNow);
    camera.lookAt(v.look);

    // 끌어서 둘러본 만큼 그 자리에서 고개를 돌린다 (손을 떼면 0으로 돌아온다)
    turn.current.yaw +=
      (dragTarget.current.yaw - turn.current.yaw) * follow * 2;
    turn.current.pitch +=
      (dragTarget.current.pitch - turn.current.pitch) * follow * 2;
    camera.rotateY(turn.current.yaw);
    camera.rotateX(turn.current.pitch);
    const turning =
      Math.abs(dragTarget.current.yaw - turn.current.yaw) > SETTLED / 10 ||
      Math.abs(dragTarget.current.pitch - turn.current.pitch) > SETTLED / 10;

    // 시야각과 렌즈 시프트도 길 위 진행률에 맞춰 바뀐다
    const lens = camera as PerspectiveCamera;
    lens.fov = a.fov + (b.fov - a.fov) * k;
    lens.updateProjectionMatrix();
    // 투영 행렬의 세로 치우침 칸에 시프트를 넣는다 (창 크기가 바뀌어도 매번 다시 넣는다)
    lens.projectionMatrix.elements[PROJECTION_SHIFT_Y] =
      a.shift + (b.shift - a.shift) * k;
    lens.projectionMatrixInverse.copy(lens.projectionMatrix).invert();

    // 땅과 벽을 지나가는 동안은 화면을 어둡게 덮어서, 땅속 단면이 보이지 않게 한다.
    // 지하로 들어가고 나오는 구간(3F 다음부터)에서만 켠다. 첫 화면 카메라는 땅에 가까워서
    // 마우스를 아래로 내리면 시차 효과로 땅 높이 근처까지 내려가기 때문이다.
    const crossing = r > FIRST_UNDERGROUND_STOP - 1;
    const curtain = crossing ? buriedAt(camera.position) : 0;
    // 철문 안에 들어서면 안개를 지하용으로 바꾼다 (철문을 지나는 순간은 어둠이 덮고 있어서 바뀌는 게 안 보인다)
    const indoors = crossing && indoorsAt(camera.position);
    const fog = scene.fog as Fog | null;
    if (fog) {
      fog.color.copy(indoors ? v.indoorFog : v.outdoorFog);
      fog.near = indoors ? UNDER_FOG.near : FOG_NEAR;
      fog.far = indoors ? UNDER_FOG.far : FOG_FAR;
    }
    // 하늘빛은 지하에 들어서거나 나올 때만 바꾼다 (이름으로 찾는 데 장면 전체를 훑어서)
    if (indoors !== lastIndoors.current) {
      lastIndoors.current = indoors;
      const sky = scene.getObjectByName(SKY_LIGHT) as
        HemisphereLight | undefined;
      if (sky) {
        sky.color.copy(indoors ? v.indoorSky : v.outdoorSky);
        sky.groundColor.copy(indoors ? v.indoorGround : v.outdoorGround);
        sky.intensity = indoors ? UNDER_AMBIENT.intensity : AMBIENT_INTENSITY;
      }
    }
    // 조금씩 바뀔 때는 건너뛰되, 다 걷힐 때(0)는 꼭 알린다 (안 그러면 옅은 어둠이 남는다)
    const changed = Math.abs(curtain - lastCurtain.current) > 0.01;
    const cleared = curtain === 0 && lastCurtain.current !== 0;
    if (changed || cleared) {
      lastCurtain.current = curtain;
      onCurtain(curtain);
    }

    // 지하에서는 떠다니는 먼지 때문에 가만히 있어도 초당 DUST_FPS장씩 계속 그린다.
    // 먼지는 지하에서만 보이니 밖에서는 지금처럼 움직일 때만 그린다 (GPU를 쉬게 한다)
    if (indoors && !PREFERS_REDUCED_MOTION && dustTimer.current === null) {
      dustTimer.current = window.setTimeout(() => {
        dustTimer.current = null;
        invalidate();
      }, 1000 / DUST_FPS);
    }

    // 아직 움직이는 중이면 다음 장도 그린다
    if (
      turning ||
      r !== t ||
      s.speed !== 0 ||
      v.swayNow.distanceTo(v.sway) > SETTLED / 10
    ) {
      invalidate();
    }

    // 길 위 진행률이 자리에 이만큼 가까워져야 도착한 것으로 친다 (지나가는 중엔 주석을 띄우지 않는다)
    const near = Math.round(r);
    const arrived = Math.abs(r - near) < ARRIVED ? near : null;
    if (arrived !== lastArrive.current) {
      lastArrive.current = arrived;
      onArrive(arrived);
    }

    const stop = Math.round(t);
    if (stop !== lastStop.current) {
      lastStop.current = stop;
      onStop(stop);
    }
    if (frames.current === 0) {
      // 장면의 모든 재질 셰이더를 로딩 화면 동안 미리 준비한다. 안 하면 지하처럼 처음 보는 장면에
      // 들어가는 순간 폰이 그 자리에서 셰이더를 만드느라 멈칫한다
      gl.compile(scene, camera);
    }
    if (frames.current < READY_FRAMES) {
      // 묶어 그리는 물체들이 자리를 잡는 처음 몇 장 동안만 그림자를 다시 계산한다
      gl.shadowMap.needsUpdate = true;
      frames.current += 1;
      invalidate();
      if (frames.current === READY_FRAMES) onReady();
    }
  });
  return null;
}

type ExteriorProps = ComponentProps<typeof Campus> & ScrollCameraProps;

/** 배경 3D: 해 뜨기 전 푸른 블루아워, 봉쇄된 학교 건물 */
export function Exterior({
  onStop,
  onArrive,
  onReady,
  onCurtain,
  ...campus
}: ExteriorProps) {
  return (
    <Canvas
      frameloop="demand"
      shadows
      dpr={MAX_PIXEL_RATIO}
      camera={{
        position: CAMERA_STOPS[0].position,
        fov: CAMERA_STOPS[0].fov,
        near: CAMERA_NEAR,
        far: 1200,
      }}
      onCreated={({ gl, camera, scene }) => {
        // 그림자를 만드는 물체가 움직이지 않으니 그림자는 처음에만 계산한다
        gl.shadowMap.autoUpdate = false;
        gl.shadowMap.needsUpdate = true;
        // 개발 중에만: 브라우저 콘솔에서 그리기 횟수(__gl.info)를 재고 장면을 직접 찍어 본다
        if (import.meta.env.DEV) {
          Object.assign(window, { __gl: gl, __camera: camera, __scene: scene });
        }
      }}
    >
      <fog attach="fog" args={[FOG_COLOR, FOG_NEAR, FOG_FAR]} />
      <Sky />

      <hemisphereLight
        name={SKY_LIGHT}
        args={[AMBIENT_SKY, AMBIENT_GROUND, AMBIENT_INTENSITY]}
      />
      <directionalLight
        position={DAWN_POSITION}
        color={DAWN_LIGHT}
        intensity={DAWN_INTENSITY}
        castShadow
        shadow-mapSize={[SHADOW_SIZE, SHADOW_SIZE]}
        shadow-bias={-0.0004}
        shadow-camera-left={-SHADOW_RANGE}
        shadow-camera-right={SHADOW_RANGE}
        shadow-camera-top={SHADOW_RANGE}
        shadow-camera-bottom={-SHADOW_RANGE}
        shadow-camera-far={300}
      />

      {/* 정면 보조광: 하늘빛이 건물 앞면을 살짝 밝혀 벽돌색과 크림색이 보이게 한다 */}
      <directionalLight
        position={FILL_POSITION}
        color={DAWN_LIGHT}
        intensity={FILL_INTENSITY}
        castShadow
        shadow-mapSize={[SHADOW_SIZE, SHADOW_SIZE]}
        shadow-bias={-0.0004}
        shadow-camera-left={-SHADOW_RANGE}
        shadow-camera-right={SHADOW_RANGE}
        shadow-camera-top={SHADOW_RANGE}
        shadow-camera-bottom={-SHADOW_RANGE}
        shadow-camera-far={300}
      />

      {/* 유리에 비칠 하늘빛 (인터넷에서 그림을 받지 않고 직접 만든 조명판) */}
      <Environment resolution={256}>
        <Lightformer
          form="rect"
          color={SKY_MID}
          intensity={1.2}
          position={[0, 60, -60]}
          rotation={[Math.PI / 3, 0, 0]}
          scale={[260, 80, 1]}
        />
        <Lightformer
          form="rect"
          color={SKY_HORIZON}
          intensity={1.8}
          position={[0, 6, -90]}
          scale={[300, 14, 1]}
        />
        <Lightformer
          form="rect"
          color={SKY_MID}
          intensity={0.7}
          position={[-90, 20, 40]}
          rotation={[0, Math.PI / 2, 0]}
          scale={[200, 40, 1]}
        />
      </Environment>

      {/* 질감 이미지를 다 불러온 뒤에 장면과 카메라를 함께 시작한다 (그 전엔 로딩 화면) */}
      <Suspense fallback={null}>
        <Surroundings />
        <CourtyardBuilding />
        <Campus {...campus} />
        <group position={COURT_OFFSET} rotation={[0, COURT_TURN, 0]}>
          <SunkenCourt
            lit={campus.hovered === 'b1' || campus.selected === 'b1'}
          />
          <Basement onMoveCallout={campus.onMoveCallout} />
        </group>
        <ScrollCamera
          onStop={onStop}
          onArrive={onArrive}
          onReady={onReady}
          onCurtain={onCurtain}
        />
      </Suspense>

      {/* 빛 번짐만 남긴다. 화면 가장자리 어둡게는 CSS(App)로 한다.
          계단 방지(MSAA)는 화면이 바뀔 때만 그리므로 켜 둬도 부담이 작다 */}
      <EffectComposer multisampling={TOUCH ? 0 : ANTIALIAS_SAMPLES}>
        <Bloom
          mipmapBlur
          resolutionScale={BLOOM_SCALE}
          intensity={1.1}
          luminanceThreshold={0.9}
          luminanceSmoothing={0.2}
        />
      </EffectComposer>
    </Canvas>
  );
}

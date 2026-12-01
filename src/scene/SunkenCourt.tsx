import { useMemo } from 'react';
import { CanvasTexture, Color, DoubleSide } from 'three';
import { BRICK_TINT, EMERGENCY, LEDGE_COLOR } from '@/constants';
import { Boxes } from './Boxes';
import type { Box } from './Boxes';
import { GlowPool } from './GlowPool';
import { makeTiledBox, useBrick, useConcrete } from './textures';

type Vec = [number, number, number];

// #region 선큰 광장 (안뜰 끝, 앞마당보다 한 층 낮게 파인 마당)
// 광장과 서버실은 '광장 기준 좌표'로 만들고, 장면에는 COURT_TURN만큼 돌려 COURT_OFFSET에 놓는다.
// 광장 기준 좌표: 뒤(z0)가 서버실(도서관 아래층) 바깥벽, 앞(z1)이 계단 꼭대기 쪽
/** 앞마당에서 파낸 자리 (광장 기준 x, z 범위와 바닥 높이) */
export const COURT = { x0: 8.5, x1: 20, z0: 6, z1: 15, floor: -3.4 };
/**
 * 장면에 놓는 방향과 자리. 실제 공학관처럼 정면을 볼 때 왼쪽(안뜰 끝, 본관과 사이)에 두고,
 * 서버실(실제로는 도서관 자리)이 안뜰 바깥쪽으로 들어가게 돌린다.
 * y축으로 90도 돌리면 광장 기준 (x, z)가 장면의 (z, -x)가 된다.
 */
export const COURT_TURN = Math.PI / 2;
export const COURT_OFFSET: Vec = [-32, 0, 23];
/** 장면 좌표로 본 선큰 광장 자리 (바닥에 구멍을 뚫을 때 쓴다) */
export const COURT_AREA = {
  x0: COURT.z0 + COURT_OFFSET[0],
  x1: COURT.z1 + COURT_OFFSET[0],
  z0: COURT_OFFSET[2] - COURT.x1,
  z1: COURT_OFFSET[2] - COURT.x0,
};
const WALL = 0.3; // 벽돌 옹벽과 뒷벽 두께
const COPING = 0.08; // 옹벽 윗면 콘크리트 마감
const STEP_COUNT = 20; // 앞마당에서 아래 바닥까지 단 수
const STEP_RISE = -COURT.floor / STEP_COUNT; // 한 단 높이
const STEP_RUN = 0.3; // 한 단 깊이
const STAIR_X0 = COURT.x0 + WALL;
const STAIR_X1 = STAIR_X0 + 3; // 계단 폭 3m
const STAIR_TOP_Z = COURT.z1 - WALL;
const STAIR_BOTTOM_Z = STAIR_TOP_Z - (STEP_COUNT - 1) * STEP_RUN;
const RAIL_HEIGHT = 1;
const RAIL = 0.05; // 난간 기둥·손잡이 굵기
const POST_GAP = 1.4; // 난간 기둥 사이
const STONE_TILE = 3; // 바닥 콘크리트 사진 한 장이 덮는 길이(m)
// #endregion

// #region 도서관 아래층 바깥벽 (광장 뒷벽): 셔터로 막은 창과 철문
/**
 * 서버실로 들어가는 철문. 계단 한가운데 줄(x)에 있어서, 계단을 내려온 그대로 곧게 들어간다.
 * z는 뒷벽 바깥면, bottom은 바닥 높이
 */
export const DOOR = {
  x: (STAIR_X0 + STAIR_X1) / 2,
  z: COURT.z0 + WALL / 2,
  width: 1,
  height: 2.05,
  bottom: COURT.floor,
};
// 문에 난 손바닥만 한 철망 유리창 (문 아래 끝에서 창 아래 끝까지 높이)
const PEEK = { width: 0.3, height: 0.42, bottom: 1.35 };
// 셔터를 끝까지 내린 가로로 긴 창 (x 범위). 계단 아래 문 오른쪽에 늘어선다
const SHUTTERED_WINDOWS: [number, number][] = [
  [12.6, 15.8],
  [16.4, 19.4],
];
const WINDOW_Y: [number, number] = [-2.7, -1]; // 창 아래·위 높이
const SHUTTER_SLATS = 18; // 셔터 가로 줄 수
const LEAK = 0.05; // 셔터와 문 아래 틈 (붉은빛이 새어 나온다)
const TAPE = 0.07; // 출입금지 테이프 폭
// #endregion

// #region 색과 빛
const STONE_COLOR = '#8C94A6'; // 화강석 계단과 바닥 (밤이라 푸르게)
const RAIL_COLOR = '#4C5568';
const FRAME_COLOR = '#3A4458'; // 창틀과 셔터 통
const SHUTTER_TINT = '#7A808C';
const DOOR_COLOR = '#2A2F38';
const TAPE_COLOR = '#A88A2C'; // 노란 출입금지 테이프 (밤이라 어둡게)
const LEAK_GLOW = 0.9; // 틈으로 새는 붉은빛 (1 아래라 번지지 않는다)
// 틈으로 새어 나와 마당 바닥을 조금 물들인 붉은빛 (진짜 조명 대신 바닥에 빛 그림)
const LEAK_POOL = { size: 5, opacity: 0.3 };
const LIT_BOOST = 1.6; // B1에 마우스를 올리거나 B1을 고르면 이만큼 밝게
// #endregion

/** 땅 높이 y에 수평으로 놓인 난간 (a에서 b까지): 기둥, 손잡이, 가운데 살 */
function levelRail(a: [number, number], b: [number, number], y: number) {
  const [ax, az] = a;
  const [bx, bz] = b;
  const length = Math.hypot(bx - ax, bz - az);
  const alongX = Math.abs(bx - ax) > Math.abs(bz - az);
  const count = Math.max(1, Math.round(length / POST_GAP));
  const boxes: Box[] = [];
  for (let i = 0; i <= count; i++) {
    const k = i / count;
    boxes.push({
      position: [ax + (bx - ax) * k, y + RAIL_HEIGHT / 2, az + (bz - az) * k],
      scale: [RAIL, RAIL_HEIGHT, RAIL],
    });
  }
  for (const h of [RAIL_HEIGHT, RAIL_HEIGHT * 0.5]) {
    boxes.push({
      position: [(ax + bx) / 2, y + h, (az + bz) / 2],
      scale: alongX ? [length, RAIL, RAIL] : [RAIL, RAIL, length],
    });
  }
  return boxes;
}

/** 계단 단: 위에서부터 한 단씩 내려간다. 단마다 아래 바닥까지 꽉 찬 돌덩이 */
function stairSteps(): Box[] {
  return Array.from({ length: STEP_COUNT - 1 }, (_, i) => {
    const top = -(i + 1) * STEP_RISE;
    return {
      position: [
        (STAIR_X0 + STAIR_X1) / 2,
        (top + COURT.floor) / 2,
        STAIR_TOP_Z - (i + 0.5) * STEP_RUN,
      ],
      scale: [STAIR_X1 - STAIR_X0, top - COURT.floor, STEP_RUN],
    };
  });
}

/** 계단 바깥쪽(아래 마당 쪽) 난간 기둥: 단 높이를 따라 내려간다 */
function stairPosts(): Box[] {
  const x = STAIR_X1 - 0.08;
  const steps = STEP_COUNT - 1;
  const every = Math.round(POST_GAP / STEP_RUN);
  const posts: Box[] = [];
  for (let i = 0; i < steps; i += every) {
    const top = -(i + 1) * STEP_RISE;
    posts.push({
      position: [x, top + RAIL_HEIGHT / 2, STAIR_TOP_Z - (i + 0.5) * STEP_RUN],
      scale: [RAIL, RAIL_HEIGHT, RAIL],
    });
  }
  return posts;
}

/** 철제 셔터 그림: 가로 줄무늬와 아래쪽에 낀 때 */
function useShutterTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 64;
    canvas.height = 256;
    const g = canvas.getContext('2d');
    if (g) {
      const slat = canvas.height / SHUTTER_SLATS;
      for (let i = 0; i < SHUTTER_SLATS; i++) {
        const y = i * slat;
        g.fillStyle = '#9aa0aa';
        g.fillRect(0, y, 64, slat);
        g.fillStyle = '#c4c9d1'; // 줄 위쪽 볼록한 부분
        g.fillRect(0, y + slat * 0.15, 64, slat * 0.2);
        g.fillStyle = '#4a4f58'; // 줄 사이 홈
        g.fillRect(0, y + slat - 2, 64, 2);
      }
      const grime = g.createLinearGradient(0, 0, 0, canvas.height);
      grime.addColorStop(0, 'rgba(20,20,24,0.15)');
      grime.addColorStop(1, 'rgba(20,16,16,0.6)');
      g.fillStyle = grime;
      g.fillRect(0, 0, 64, canvas.height);
    }
    return new CanvasTexture(canvas);
  }, []);
}

/** 철망 유리 그림: 어두운 유리에 마름모 철망 */
function useWireGlassTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 64;
    canvas.height = 64;
    const g = canvas.getContext('2d');
    if (g) {
      g.fillStyle = 'rgba(20,24,30,0.12)';
      g.fillRect(0, 0, 64, 64);
      g.strokeStyle = 'rgba(70,74,82,0.85)';
      g.lineWidth = 1.5;
      for (let k = -64; k < 128; k += 16) {
        g.beginPath();
        g.moveTo(k, 0);
        g.lineTo(k + 64, 64);
        g.moveTo(k + 64, 0);
        g.lineTo(k, 64);
        g.stroke();
      }
    }
    return new CanvasTexture(canvas);
  }, []);
}

interface SunkenCourtProps {
  /** B1에 마우스를 올렸거나 B1 구간에 있으면 틈으로 새는 붉은빛이 밝아진다 */
  lit: boolean;
}

/**
 * 안뜰 끝 선큰 광장: 넓은 화강석 계단으로 내려가는 낮은 마당. 광장 기준 좌표로 그린다.
 * 둘레는 벽돌 옹벽과 난간이고, 뒷벽은 도서관 아래층 바깥벽이다.
 * 창은 셔터로 다 내려 막았고, 계단 정면의 철문에는 출입금지 테이프가 붙어 있다.
 * 셔터와 문 아래 틈, 철문의 작은 창으로만 붉은 서버실이 보인다.
 */
export function SunkenCourt({ lit }: SunkenCourtProps) {
  const brick = useBrick();
  const concrete = useConcrete();
  const shutterTexture = useShutterTexture();
  const wireGlass = useWireGlassTexture();

  const walls = useMemo(() => {
    const height = -COURT.floor;
    const midY = COURT.floor / 2;
    const midZ = (COURT.z0 + COURT.z1) / 2;
    const depth = COURT.z1 - COURT.z0;
    const list: { position: Vec; size: Vec }[] = [
      // 왼쪽(계단 쪽), 오른쪽, 앞 옹벽 (뒤는 서버실 앞벽, Basement.tsx)
      {
        position: [COURT.x0 + WALL / 2, midY, midZ],
        size: [WALL, height, depth],
      },
      {
        position: [COURT.x1 - WALL / 2, midY, midZ],
        size: [WALL, height, depth],
      },
      {
        position: [(COURT.x0 + COURT.x1) / 2, midY, COURT.z1 - WALL / 2],
        size: [COURT.x1 - COURT.x0, height, WALL],
      },
    ];
    return list.map((w) => ({
      ...w,
      geometry: makeTiledBox(...w.size, 1),
    }));
  }, []);

  const floor = useMemo(
    () =>
      makeTiledBox(COURT.x1 - COURT.x0, 0.2, COURT.z1 - COURT.z0, STONE_TILE),
    [],
  );

  const parts = useMemo(() => {
    const copings: Box[] = [
      {
        position: [COURT.x0 + WALL / 2, COPING / 2, (COURT.z0 + COURT.z1) / 2],
        scale: [WALL + 0.1, COPING, COURT.z1 - COURT.z0],
      },
      {
        position: [COURT.x1 - WALL / 2, COPING / 2, (COURT.z0 + COURT.z1) / 2],
        scale: [WALL + 0.1, COPING, COURT.z1 - COURT.z0],
      },
      {
        position: [(COURT.x0 + COURT.x1) / 2, COPING / 2, COURT.z1 - WALL / 2],
        scale: [COURT.x1 - COURT.x0 + 0.1, COPING, WALL + 0.1],
      },
      {
        position: [(COURT.x0 + COURT.x1) / 2, COPING / 2, COURT.z0],
        scale: [COURT.x1 - COURT.x0 + 0.1, COPING, WALL + 0.1],
      },
    ];

    // 둘레 난간: 계단 쪽, 계단 입구 옆, 뒤 (오른쪽 옹벽은 왼쪽 동 앞벽에 붙어서 뺀다)
    const rails: Box[] = [
      ...levelRail(
        [COURT.x0 + WALL / 2, COURT.z0 + 0.2],
        [COURT.x0 + WALL / 2, COURT.z1 - WALL / 2],
        COPING,
      ),
      ...levelRail(
        [STAIR_X1, COURT.z1 - WALL / 2],
        [COURT.x1 - WALL / 2, COURT.z1 - WALL / 2],
        COPING,
      ),
      ...levelRail(
        [COURT.x0 + WALL / 2, COURT.z0],
        [COURT.x1 - WALL / 2, COURT.z0],
        COPING,
      ),
      ...stairPosts(),
    ];

    // 뒷벽 바깥면 바로 앞에 붙는 것들
    const face = DOOR.z + 0.02;
    const windowMid = (WINDOW_Y[0] + WINDOW_Y[1]) / 2;
    const windowHeight = WINDOW_Y[1] - WINDOW_Y[0];

    // 셔터로 막은 창: 셔터, 창틀, 위의 셔터 통, 아래 틈의 붉은빛
    const shutters = SHUTTERED_WINDOWS.map(([a, b]) => ({
      position: [(a + b) / 2, windowMid + LEAK / 2, face] as Vec,
      size: [b - a, windowHeight - LEAK] as [number, number],
    }));
    const frames: Box[] = SHUTTERED_WINDOWS.flatMap(([a, b]) => [
      {
        position: [a, windowMid, face],
        scale: [0.08, windowHeight + 0.08, 0.08],
      },
      {
        position: [b, windowMid, face],
        scale: [0.08, windowHeight + 0.08, 0.08],
      },
      {
        position: [(a + b) / 2, WINDOW_Y[1] + 0.12, face + 0.06],
        scale: [b - a + 0.1, 0.26, 0.2], // 셔터 통
      },
      {
        position: [(a + b) / 2, WINDOW_Y[0] - 0.04, face + 0.03],
        scale: [b - a + 0.1, 0.08, 0.12], // 창턱
      },
    ]);
    const leaks = [
      ...SHUTTERED_WINDOWS.map(([a, b]) => ({
        position: [(a + b) / 2, WINDOW_Y[0] + LEAK / 2, face - 0.01] as Vec,
        size: [b - a, LEAK] as [number, number],
      })),
      {
        position: [DOOR.x, DOOR.bottom + LEAK / 2, face - 0.01] as Vec,
        size: [DOOR.width, LEAK] as [number, number],
      },
    ];

    // 철문: 가운데 작은 창만 뚫고 네 조각으로 둘러싼다. 문틀도 두른다
    const doorTop = DOOR.bottom + DOOR.height;
    const doorLeft = DOOR.x - DOOR.width / 2;
    const doorRight = DOOR.x + DOOR.width / 2;
    const peekLeft = DOOR.x - PEEK.width / 2;
    const peekRight = DOOR.x + PEEK.width / 2;
    const peekBottom = DOOR.bottom + PEEK.bottom;
    const peekTop = peekBottom + PEEK.height;
    const slab = (x0: number, x1: number, y0: number, y1: number): Box => ({
      position: [(x0 + x1) / 2, (y0 + y1) / 2, DOOR.z],
      scale: [x1 - x0, y1 - y0, 0.06],
    });
    const door: Box[] = [
      slab(doorLeft, peekLeft, DOOR.bottom + LEAK, doorTop),
      slab(peekRight, doorRight, DOOR.bottom + LEAK, doorTop),
      slab(peekLeft, peekRight, DOOR.bottom + LEAK, peekBottom),
      slab(peekLeft, peekRight, peekTop, doorTop),
    ];
    const doorFrame: Box[] = [
      {
        position: [doorLeft - 0.05, DOOR.bottom + DOOR.height / 2, face],
        scale: [0.1, DOOR.height, 0.12],
      },
      {
        position: [doorRight + 0.05, DOOR.bottom + DOOR.height / 2, face],
        scale: [0.1, DOOR.height, 0.12],
      },
      {
        position: [DOOR.x, doorTop + 0.05, face],
        scale: [DOOR.width + 0.2, 0.1, 0.12],
      },
    ];
    const peek = {
      position: [DOOR.x, (peekBottom + peekTop) / 2, DOOR.z + 0.04] as Vec,
      size: [PEEK.width, PEEK.height] as [number, number],
    };

    // 출입금지 테이프: 철문에 X자, 셔터 창 위로 가로 한 줄
    const tapeZ = face + 0.08;
    const diagonal = Math.atan2(DOOR.height, DOOR.width);
    const tapes = [
      {
        position: [DOOR.x, DOOR.bottom + DOOR.height / 2, tapeZ] as Vec,
        rotation: [0, 0, diagonal] as Vec,
        length: Math.hypot(DOOR.width, DOOR.height),
      },
      {
        position: [DOOR.x, DOOR.bottom + DOOR.height / 2, tapeZ + 0.01] as Vec,
        rotation: [0, 0, -diagonal] as Vec,
        length: Math.hypot(DOOR.width, DOOR.height),
      },
      {
        position: [
          (SHUTTERED_WINDOWS[0][0] + SHUTTERED_WINDOWS[1][1]) / 2,
          windowMid,
          tapeZ,
        ] as Vec,
        rotation: [0, 0, 0.02] as Vec, // 살짝 처지게
        length: SHUTTERED_WINDOWS[1][1] - SHUTTERED_WINDOWS[0][0] + 0.4,
      },
    ];

    return {
      copings,
      rails,
      steps: stairSteps(),
      shutters,
      frames: [...frames, ...doorFrame],
      leaks,
      door,
      peek,
      tapes,
    };
  }, []);

  // 계단 바깥 난간 손잡이: 계단 기울기를 따라 비스듬히
  const handrail = useMemo(() => {
    const run = STAIR_TOP_Z - STAIR_BOTTOM_Z;
    const drop = -COURT.floor - STEP_RISE;
    return {
      position: [
        STAIR_X1 - 0.08,
        -STEP_RISE - drop / 2 + RAIL_HEIGHT,
        (STAIR_TOP_Z + STAIR_BOTTOM_Z) / 2,
      ] as Vec,
      rotation: [-Math.atan2(drop, run), 0, 0] as Vec,
      length: Math.hypot(run, drop),
    };
  }, []);

  const boost = lit ? LIT_BOOST : 1;
  const leakGlow = useMemo(
    () => new Color(EMERGENCY).multiplyScalar(LEAK_GLOW * boost),
    [boost],
  );

  return (
    <group>
      {/* 벽돌 옹벽 */}
      {walls.map((w) => (
        <mesh
          key={w.position.join()}
          position={w.position}
          geometry={w.geometry}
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
      <Boxes boxes={parts.copings} receiveShadow>
        <meshStandardMaterial color={LEDGE_COLOR} roughness={0.85} />
      </Boxes>

      {/* 아래 마당 바닥과 화강석 계단 */}
      <mesh
        position={[
          (COURT.x0 + COURT.x1) / 2,
          COURT.floor - 0.1,
          (COURT.z0 + COURT.z1) / 2,
        ]}
        geometry={floor}
        receiveShadow
      >
        <meshStandardMaterial
          {...concrete}
          color={STONE_COLOR}
          roughness={0.8}
        />
      </mesh>
      <Boxes boxes={parts.steps} castShadow receiveShadow>
        <meshStandardMaterial color={STONE_COLOR} roughness={0.75} />
      </Boxes>

      {/* 금속 난간 */}
      <Boxes boxes={parts.rails}>
        <meshStandardMaterial
          color={RAIL_COLOR}
          roughness={0.4}
          metalness={0.7}
        />
      </Boxes>
      <mesh position={handrail.position} rotation={handrail.rotation}>
        <boxGeometry args={[RAIL, RAIL, handrail.length]} />
        <meshStandardMaterial
          color={RAIL_COLOR}
          roughness={0.4}
          metalness={0.7}
        />
      </mesh>

      {/* 뒷벽: 끝까지 내린 셔터, 창틀과 셔터 통, 문틀 */}
      {parts.shutters.map((sh) => (
        <mesh key={sh.position.join()} position={sh.position}>
          <planeGeometry args={sh.size} />
          <meshStandardMaterial
            map={shutterTexture}
            color={SHUTTER_TINT}
            roughness={0.55}
            metalness={0.5}
          />
        </mesh>
      ))}
      <Boxes boxes={parts.frames} castShadow>
        <meshStandardMaterial
          color={FRAME_COLOR}
          roughness={0.5}
          metalness={0.6}
        />
      </Boxes>

      {/* 철문과 손바닥만 한 철망 유리창 */}
      <Boxes boxes={parts.door} castShadow>
        <meshStandardMaterial
          color={DOOR_COLOR}
          roughness={0.6}
          metalness={0.55}
        />
      </Boxes>
      <mesh position={parts.peek.position}>
        <planeGeometry args={parts.peek.size} />
        <meshBasicMaterial
          map={wireGlass}
          transparent
          depthWrite={false}
          side={DoubleSide}
        />
      </mesh>

      {/* 출입금지 테이프 */}
      {parts.tapes.map((t) => (
        <mesh
          key={t.position.join()}
          position={t.position}
          rotation={t.rotation}
        >
          <boxGeometry args={[t.length, TAPE, 0.005]} />
          <meshStandardMaterial color={TAPE_COLOR} roughness={0.7} />
        </mesh>
      ))}

      {/* 셔터와 문 아래 틈으로 새는 붉은빛, 그 빛이 마당 바닥을 조금 물들인다 */}
      {parts.leaks.map((l) => (
        <mesh key={l.position.join()} position={l.position}>
          <planeGeometry args={l.size} />
          <meshBasicMaterial color={leakGlow} toneMapped={false} />
        </mesh>
      ))}
      <GlowPool
        position={[
          (SHUTTERED_WINDOWS[0][0] + DOOR.x) / 2,
          COURT.floor + 0.03,
          DOOR.z + 1.2,
        ]}
        size={LEAK_POOL.size}
        color={EMERGENCY}
        opacity={Math.min(1, LEAK_POOL.opacity * boost)}
      />
    </group>
  );
}

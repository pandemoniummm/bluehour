import { useMemo } from 'react';
import { CanvasTexture, SRGBColorSpace } from 'three';

// 서버 랙 앞면 질감은 사진을 받지 않고 코드로 그린다.
// 같은 모양을 두 번 그린다: 한 번은 색(map), 한 번은 높낮이(흰색 = 높다).
// 높낮이 그림에서 요철 지도(normalMap)를 계산해서, 붉은빛이 철망 구멍 가장자리에 걸리게 한다

type Paint = CanvasRenderingContext2D;
type Mode = 'color' | 'height';

/** 매번 같은 값이 나오는 난수 (질감이 새로고침마다 바뀌지 않게) */
function seeded(seed: number) {
  let s = seed;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

/** 높이 0~1을 회색으로 */
const gray = (h: number) => {
  const v = Math.round(h * 255);
  return `rgb(${v},${v},${v})`;
};

/** 크기만 정해서 캔버스 두 장(색, 높낮이)에 같은 그림을 그린다 */
function paintBoth(
  width: number,
  height: number,
  draw: (g: Paint, mode: Mode) => void,
) {
  const make = (mode: Mode) => {
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const g = canvas.getContext('2d');
    if (g) draw(g, mode);
    return canvas;
  };
  return { color: make('color'), height: make('height') };
}

/**
 * 높낮이 그림에서 요철 지도를 만든다. 이웃 픽셀과 높이 차이(기울기)를 보고 면이 어느 쪽을 보는지 정한다.
 * strength: 클수록 요철이 깊어 보인다
 */
function normalFromHeight(source: HTMLCanvasElement, strength: number) {
  const { width, height } = source;
  const input = source.getContext('2d')?.getImageData(0, 0, width, height);
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const g = canvas.getContext('2d');
  if (!input || !g) return new CanvasTexture(canvas);
  const out = g.createImageData(width, height);
  const h = (x: number, y: number) => {
    const cx = Math.min(Math.max(x, 0), width - 1);
    const cy = Math.min(Math.max(y, 0), height - 1);
    return input.data[(cy * width + cx) * 4] / 255;
  };
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      // 캔버스는 y가 아래로 늘고 질감은 위로 늘어서 y 기울기는 부호를 바꾼다
      const nx = -(h(x + 1, y) - h(x - 1, y)) * strength;
      const ny = (h(x, y + 1) - h(x, y - 1)) * strength;
      const len = Math.hypot(nx, ny, 1);
      const i = (y * width + x) * 4;
      out.data[i] = ((nx / len) * 0.5 + 0.5) * 255;
      out.data[i + 1] = ((ny / len) * 0.5 + 0.5) * 255;
      out.data[i + 2] = ((1 / len) * 0.5 + 0.5) * 255;
      out.data[i + 3] = 255;
    }
  }
  g.putImageData(out, 0, 0);
  return new CanvasTexture(canvas);
}

// #region 서버 랙 앞면 (랙 한 대 앞면 0.7m × 2.3m를 그림 한 장에)
const RACK_PX_W = 256;
const RACK_PX_H = 832;
const FRAME = 14; // 바깥 철판 테두리 굵기(px)
const DOOR_GAP = 3; // 테두리와 철망 문 사이 홈
const U_PX = 16; // 서버 한 칸(1U, 4.45cm) 높이(px)
const HOLE_R = 2.6; // 철망 구멍 반지름(px)
const HOLE_STEP = 8; // 철망 구멍 간격(px). 줄마다 반 칸씩 엇갈린다
const NORMAL_STRENGTH = 2.5;
/** 랙 그림 종류 수. 랙마다 번갈아 써서 똑같은 랙이 줄지어 보이지 않게 한다 */
export const RACK_VARIANTS = 3;
/** 랙 상자 옆·위·뒷면이 가리키는 그림 속 자리 (테두리 철판 한 점) */
export const RACK_PLAIN_UV: [number, number] = [
  4 / RACK_PX_W,
  1 - 4 / RACK_PX_H,
];

const RACK_COLORS = {
  frame: '#2A2F38',
  groove: '#07080A',
  mesh: '#323844',
  blank: '#14171D', // 빈 칸 가림판
  servers: ['#262C38', '#1E2330', '#2C3240', '#232733'],
  slot: '#0B0D11',
  handle: '#6A7282',
  rust: 'rgba(70, 40, 30, 0.35)', // 녹과 물때 (오래 버려진 랙)
};

/** 랙 한 대 앞면: 철판 테두리, 엇갈린 구멍 철망 문, 그 뒤로 비치는 서버 칸, 문 손잡이, 녹 */
function drawRack(g: Paint, mode: Mode, variant: number) {
  const pick = (color: string, height: number) =>
    mode === 'color' ? color : gray(height);
  const random = seeded(31 + variant * 7);
  const x0 = FRAME + DOOR_GAP;
  const x1 = RACK_PX_W - FRAME - DOOR_GAP;
  const y0 = FRAME + DOOR_GAP;
  const y1 = RACK_PX_H - FRAME - DOOR_GAP;

  // 테두리 철판과 문 둘레 홈
  g.fillStyle = pick(RACK_COLORS.frame, 0.85);
  g.fillRect(0, 0, RACK_PX_W, RACK_PX_H);
  g.fillStyle = pick(RACK_COLORS.groove, 0);
  g.fillRect(FRAME, FRAME, RACK_PX_W - FRAME * 2, RACK_PX_H - FRAME * 2);

  // 문 뒤 서버 칸 (1U, 2U, 4U 장비와 빈 가림판. 빠진 칸은 시커멓게 뚫려 있다)
  for (let y = y0; y < y1;) {
    const units = [1, 1, 2, 2, 4, 1][Math.floor(random() * 6)];
    const h = Math.min(units * U_PX, y1 - y);
    const empty = random() < 0.18;
    const blank = !empty && random() < 0.22;
    let face = RACK_COLORS.servers[Math.floor(random() * 4)];
    if (blank) face = RACK_COLORS.blank;
    if (empty) face = RACK_COLORS.groove;
    g.fillStyle = pick(face, empty ? 0 : 0.25);
    g.fillRect(x0, y, x1 - x0, h);
    if (!blank && !empty) {
      // 앞면 바람구멍 줄과 디스크 칸
      g.fillStyle = pick(RACK_COLORS.slot, 0.1);
      for (let x = x0 + 8; x < x0 + 70; x += 5) g.fillRect(x, y + 3, 2, h - 6);
      if (units >= 2) {
        for (let x = x0 + 90; x < x1 - 20; x += 14) {
          g.fillRect(x, y + 3, 11, h - 6);
        }
      }
    }
    // 칸과 칸 사이 틈
    g.fillStyle = pick(RACK_COLORS.slot, 0.05);
    g.fillRect(x0, y + h - 1, x1 - x0, 1);
    y += h;
  }

  // 철망 문: 구멍만 남기고 철판을 덮는다 (구멍으로 서버 칸이 비친다)
  g.beginPath();
  g.rect(x0, y0, x1 - x0, y1 - y0);
  for (let row = 0, y = y0 + HOLE_STEP / 2; y < y1; row++, y += HOLE_STEP) {
    const shift = row % 2 ? HOLE_STEP / 2 : 0;
    for (let x = x0 + HOLE_STEP / 2 + shift; x < x1; x += HOLE_STEP) {
      g.moveTo(x + HOLE_R, y);
      g.arc(x, y, HOLE_R, 0, Math.PI * 2);
    }
  }
  g.fillStyle = pick(RACK_COLORS.mesh, 0.6);
  g.globalAlpha = mode === 'color' ? 0.85 : 1;
  g.fill('evenodd');
  g.globalAlpha = 1;

  // 문 손잡이 (오른쪽 세로 막대와 받침판)
  const hx = x1 - 22;
  const hy = RACK_PX_H * 0.42;
  g.fillStyle = pick(RACK_COLORS.frame, 0.75);
  g.fillRect(hx - 4, hy - 6, 18, 132);
  g.fillStyle = pick(RACK_COLORS.handle, 1);
  g.fillRect(hx, hy, 10, 120);

  // 아래에서 번진 녹과 물때 (색에만)
  if (mode === 'color') {
    const grad = g.createLinearGradient(0, RACK_PX_H, 0, RACK_PX_H * 0.55);
    grad.addColorStop(0, RACK_COLORS.rust);
    grad.addColorStop(1, 'rgba(0,0,0,0)');
    g.fillStyle = grad;
    g.fillRect(0, 0, RACK_PX_W, RACK_PX_H);
  }
}

/** 서버 랙 앞면 질감 RACK_VARIANTS 종류 (색, 요철) */
export function useRackTextures() {
  return useMemo(
    () =>
      Array.from({ length: RACK_VARIANTS }, (_, variant) => {
        const pair = paintBoth(RACK_PX_W, RACK_PX_H, (g, mode) =>
          drawRack(g, mode, variant),
        );
        const map = new CanvasTexture(pair.color);
        map.colorSpace = SRGBColorSpace;
        const normalMap = normalFromHeight(pair.height, NORMAL_STRENGTH);
        map.anisotropy = 4;
        normalMap.anisotropy = 4;
        return { map, normalMap };
      }),
    [],
  );
}
// #endregion

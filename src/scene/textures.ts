import { useMemo } from 'react';
import { useTexture } from '@react-three/drei';
import {
  BoxGeometry,
  CanvasTexture,
  PlaneGeometry,
  RepeatWrapping,
  SRGBColorSpace,
} from 'three';
import type { Texture } from 'three';

const TEXTURES = `${import.meta.env.BASE_URL}textures/`;

/** 색 지도는 sRGB로, 나머지(요철·거칠기)는 그대로 읽고 반복해서 깐다 */
function prepare(textures: Texture[]) {
  textures.forEach((t, i) => {
    t.wrapS = RepeatWrapping;
    t.wrapT = RepeatWrapping;
    t.anisotropy = 4; // 비스듬히 볼 때 흐려지지 않게
    if (i === 0) t.colorSpace = SRGBColorSpace;
  });
}

/** 이름이 같은 질감 세 장(색, 요철, 거칠기)을 읽는다. public/textures/CREDITS.txt 참고 */
function useSurface(name: string) {
  const [map, normalMap, roughnessMap] = useTexture(
    [
      `${TEXTURES}${name}_diff.webp`,
      `${TEXTURES}${name}_nor_gl.webp`,
      `${TEXTURES}${name}_rough.webp`,
    ],
    prepare,
  );
  return { map, normalMap, roughnessMap };
}

/** 콘크리트 (크림색 동, 시계탑, 차양). 사진 한 장 = 약 4m */
export const useConcrete = () => useSurface('concrete_wall_008');
/** 붉은 벽돌 벽 (본관 가운데, 화단). 사진 한 장 = 1m */
export const useBrick = () => useSurface('red_brick_03');
/** 헤링본 벽돌 바닥 (앞마당). 사진 한 장 = 1.8m */
export const usePavement = () => useSurface('herringbone_brick');

/**
 * 면마다 실제 크기만큼 질감이 반복되는 상자.
 * 그냥 크게 늘린 상자에 질감을 입히면 사진 한 장이 벽 전체로 늘어나서 뭉개진다.
 * tile: 질감 한 장이 덮는 길이(m)
 */
export function makeTiledBox(
  width: number,
  height: number,
  depth: number,
  tile: number,
) {
  const geometry = new BoxGeometry(width, height, depth);
  const uv = geometry.attributes.uv;
  // BoxGeometry 면 순서: +x, -x, +y, -y, +z, -z (면마다 꼭짓점 4개)
  const faceSize: [number, number][] = [
    [depth, height],
    [depth, height],
    [width, depth],
    [width, depth],
    [width, height],
    [width, height],
  ];
  faceSize.forEach(([u, v], face) => {
    for (let k = 0; k < 4; k++) {
      const i = face * 4 + k;
      uv.setXY(i, (uv.getX(i) * u) / tile, (uv.getY(i) * v) / tile);
    }
  });
  return geometry;
}

/** 바닥용 평면. 질감이 실제 크기만큼 반복된다 (tile: 질감 한 장이 덮는 길이, m) */
export function makeTiledPlane(width: number, length: number, tile: number) {
  const geometry = new PlaneGeometry(width, length);
  const uv = geometry.attributes.uv;
  for (let i = 0; i < uv.count; i++) {
    uv.setXY(i, (uv.getX(i) * width) / tile, (uv.getY(i) * length) / tile);
  }
  return geometry;
}

// #region 불 켜진 창 안쪽 방 (코드로 그리는 그림)
const ROOM_W = 128;
const ROOM_H = 160;
/** 방 그림 종류 수. 창마다 이 중 하나를 골라서 똑같은 창이 줄지어 보이지 않게 한다 */
export const ROOM_VARIANTS = 6;

type Paint = CanvasRenderingContext2D;

/** 뒷벽: 위가 조금 더 밝다 */
function wall(g: Paint, top: string, bottom: string) {
  const grad = g.createLinearGradient(0, 0, 0, ROOM_H);
  grad.addColorStop(0, top);
  grad.addColorStop(1, bottom);
  g.fillStyle = grad;
  g.fillRect(0, 0, ROOM_W, ROOM_H);
}

/** 천장과 형광등 (가장 밝은 부분이라 빛 번짐이 생긴다) */
function ceiling(g: Paint, lamps: [number, number][]) {
  g.fillStyle = '#b9c9d6';
  g.fillRect(0, 0, ROOM_W, 26);
  g.fillStyle = '#ffffff';
  for (const [x, w] of lamps) g.fillRect(x, 10, w, 6);
}

/** 창 위에서 내려온 블라인드 (until: 내려온 높이) */
function blinds(g: Paint, until: number, alpha: number) {
  g.fillStyle = `rgba(20, 30, 42, ${alpha})`;
  for (let y = 0; y < until; y += 5) g.fillRect(0, y, ROOM_W, 3);
}

/** 책상줄과 의자 그림자 */
function desks(g: Paint, y: number) {
  g.fillStyle = '#16202b';
  g.fillRect(0, y + 14, ROOM_W, ROOM_H - y - 14);
  g.fillStyle = '#0c131b';
  g.fillRect(10, y, 46, 16);
  g.fillRect(70, y + 4, 48, 12);
}

/** 방 그림 하나 그리기. variant마다 가구와 불빛이 다르다 */
function drawRoom(g: Paint, variant: number) {
  switch (variant) {
    case 0: // 강의실: 형광등 두 줄, 게시판, 문, 책상
      wall(g, '#8fa6ba', '#3c4d5e');
      ceiling(g, [
        [14, 40],
        [74, 40],
      ]);
      g.fillStyle = '#5d7083';
      g.fillRect(18, 52, 44, 30);
      g.fillStyle = '#2f3d4b';
      g.fillRect(88, 46, 22, 70);
      desks(g, 104);
      blinds(g, 34, 0.55);
      break;
    case 1: // 형광등이 하나만 켜진 어두운 방
      wall(g, '#5f7286', '#1f2a36');
      ceiling(g, [[70, 44]]);
      g.fillStyle = 'rgba(10, 16, 24, 0.55)';
      g.fillRect(0, 0, 60, ROOM_H);
      desks(g, 110);
      break;
    case 2: // 블라인드를 끝까지 내린 방: 빛이 틈으로 새어 나온다
      wall(g, '#9db2c4', '#6a7f92');
      ceiling(g, [[20, 88]]);
      blinds(g, ROOM_H, 0.62);
      break;
    case 3: // 연구실: 책장 벽, 스탠드 하나
      wall(g, '#7d93a8', '#2d3b49');
      ceiling(g, [[40, 48]]);
      g.fillStyle = '#26323f';
      g.fillRect(6, 34, 52, 96);
      g.fillStyle = '#3a4a5a';
      for (let y = 46; y < 130; y += 16) g.fillRect(8, y, 48, 3);
      g.fillStyle = '#ffffff';
      g.fillRect(92, 92, 10, 6);
      desks(g, 112);
      blinds(g, 20, 0.5);
      break;
    case 4: // 실습실: 모니터 불빛이 줄지어 있다
      wall(g, '#6f849a', '#26313d');
      ceiling(g, [
        [10, 30],
        [88, 30],
      ]);
      desks(g, 108);
      g.fillStyle = '#d7f0ff';
      for (let x = 12; x < ROOM_W - 12; x += 26) g.fillRect(x, 92, 16, 11);
      blinds(g, 26, 0.5);
      break;
    default: // 빈 방: 의자를 책상 위에 올려 두었다
      wall(g, '#a2b6c8', '#56697c');
      ceiling(g, [
        [16, 36],
        [76, 36],
      ]);
      g.fillStyle = '#16202b';
      g.fillRect(0, 128, ROOM_W, 32);
      g.fillStyle = '#0c131b';
      for (let x = 8; x < ROOM_W; x += 30) {
        g.fillRect(x, 112, 22, 6);
        g.fillRect(x + 4, 100, 3, 12);
        g.fillRect(x + 15, 100, 3, 12);
      }
      blinds(g, 44, 0.45);
  }
}

/** 불 켜진 창 너머로 보이는 방 그림들 (ROOM_VARIANTS 종류) */
export function useRoomTextures() {
  return useMemo(
    () =>
      Array.from({ length: ROOM_VARIANTS }, (_, variant) => {
        const canvas = document.createElement('canvas');
        canvas.width = ROOM_W;
        canvas.height = ROOM_H;
        const g = canvas.getContext('2d');
        if (g) drawRoom(g, variant);
        const texture = new CanvasTexture(canvas);
        texture.colorSpace = SRGBColorSpace;
        return texture;
      }),
    [],
  );
}

/** 블라인드·커튼 종류 수 */
export const BLIND_KINDS = 4;

/** 블라인드 한 장 그리기: 0 가로 살, 1 기울인 가로 살(틈으로 빛), 2 세로 블라인드, 3 커튼 */
function drawBlind(g: CanvasRenderingContext2D, kind: number) {
  const W = 64;
  const H = 64;
  switch (kind) {
    case 0:
      g.fillStyle = '#c9d2de';
      g.fillRect(0, 0, W, H);
      g.fillStyle = '#7f8b9c';
      for (let y = 0; y < H; y += 4) g.fillRect(0, y, W, 1);
      break;
    case 1:
      g.fillStyle = '#6f7d90';
      g.fillRect(0, 0, W, H);
      g.fillStyle = '#d6dee8';
      for (let y = 0; y < H; y += 6) g.fillRect(0, y, W, 3);
      break;
    case 2:
      g.fillStyle = '#b8c2d0';
      g.fillRect(0, 0, W, H);
      g.fillStyle = '#8692a3';
      for (let x = 0; x < W; x += 8) g.fillRect(x, 0, 2, H);
      break;
    default: {
      // 커튼: 부드러운 주름
      const grad = g.createLinearGradient(0, 0, W, 0);
      for (let i = 0; i <= 8; i++) {
        grad.addColorStop(i / 8, i % 2 === 0 ? '#a79c94' : '#7d746e');
      }
      g.fillStyle = grad;
      g.fillRect(0, 0, W, H);
    }
  }
}

/** 블라인드·커튼 그림들 (BLIND_KINDS 종류) */
export function useBlindTextures() {
  return useMemo(
    () =>
      Array.from({ length: BLIND_KINDS }, (_, kind) => {
        const canvas = document.createElement('canvas');
        canvas.width = 64;
        canvas.height = 64;
        const g = canvas.getContext('2d');
        if (g) drawBlind(g, kind);
        const texture = new CanvasTexture(canvas);
        texture.colorSpace = SRGBColorSpace;
        return texture;
      }),
    [],
  );
}

/** 꺼진 창 유리: 위쪽이 하늘빛을 조금 더 비춘다 */
export function useGlassTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 8;
    canvas.height = 64;
    const g = canvas.getContext('2d');
    if (g) {
      const grad = g.createLinearGradient(0, 0, 0, 64);
      grad.addColorStop(0, '#3e5378');
      grad.addColorStop(0.45, '#1a2740');
      grad.addColorStop(1, '#0a111d');
      g.fillStyle = grad;
      g.fillRect(0, 0, 8, 64);
    }
    const texture = new CanvasTexture(canvas);
    texture.colorSpace = SRGBColorSpace;
    return texture;
  }, []);
}
// #endregion

// #region 나뭇잎 뭉치 (코드로 그리는 그림, 투명 바탕)
const LEAF_SIZE = 128;
const LEAVES_PER_CARD = 70;

/**
 * 작은 잎사귀 수십 장을 흩뿌린 그림. 이 그림을 붙인 판을 여러 장 겹쳐서 나무 잎을 만든다.
 * 바탕은 투명이라 판 모양이 드러나지 않는다.
 */
export function useLeafTexture() {
  return useMemo(() => {
    const canvas = document.createElement('canvas');
    canvas.width = LEAF_SIZE;
    canvas.height = LEAF_SIZE;
    const g = canvas.getContext('2d');
    if (g) {
      let seed = 7;
      const random = () => {
        seed = (seed * 16807) % 2147483647;
        return (seed - 1) / 2147483646;
      };
      const shades = ['#2f4a40', '#3a5a4c', '#26403a', '#45685a', '#1f3530'];
      for (let i = 0; i < LEAVES_PER_CARD; i++) {
        // 가운데에 몰리고 가장자리로 갈수록 듬성듬성
        const angle = random() * Math.PI * 2;
        const r = Math.sqrt(random()) * LEAF_SIZE * 0.45;
        const x = LEAF_SIZE / 2 + Math.cos(angle) * r;
        const y = LEAF_SIZE / 2 + Math.sin(angle) * r;
        g.save();
        g.translate(x, y);
        g.rotate(random() * Math.PI * 2);
        g.fillStyle = shades[Math.floor(random() * shades.length)];
        g.beginPath();
        g.ellipse(0, 0, 3 + random() * 3, 7 + random() * 5, 0, 0, Math.PI * 2);
        g.fill();
        g.restore();
      }
    }
    const texture = new CanvasTexture(canvas);
    texture.colorSpace = SRGBColorSpace;
    return texture;
  }, []);
}
// #endregion

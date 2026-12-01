import { useMemo, useRef } from 'react';
import { useFrame } from '@react-three/fiber';
import { Vector3 } from 'three';
import type { Object3D } from 'three';
import type { FloorId } from '@/constants';

/** 층 자리를 화면의 (x, y) 픽셀 위치로 알려 준다. 카메라 뒤나 화면 밖이면 visible이 false */
export type MoveLabel = (
  id: FloorId,
  x: number,
  y: number,
  visible: boolean,
) => void;

// 화면 가장자리에서 이만큼(화면 반 폭 비율) 밖까지는 보이는 것으로 친다 (주석 선이 화면 밖으로 이어져도 된다)
const MARGIN = 1.1;

interface ScreenAnchorProps {
  id: FloorId;
  position: [number, number, number];
  onMove: MoveLabel;
}

/**
 * 장면 속 한 점. 그릴 때마다 화면 좌표로 바꿔서 onMove로 알려 준다.
 * 화면 위 글(층 주석)이 이 점을 따라가서, 글이 장면에 붙어 있는 것처럼 보인다.
 */
export function ScreenAnchor({ id, position, onMove }: ScreenAnchorProps) {
  const anchor = useRef<Object3D>(null);
  const point = useMemo(() => new Vector3(), []);
  useFrame(({ camera, size }) => {
    if (!anchor.current) return;
    anchor.current.getWorldPosition(point).project(camera);
    onMove(
      id,
      ((point.x + 1) / 2) * size.width,
      ((1 - point.y) / 2) * size.height,
      point.z < 1 && Math.abs(point.x) < MARGIN && Math.abs(point.y) < MARGIN,
    );
  });
  return <object3D ref={anchor} position={position} />;
}

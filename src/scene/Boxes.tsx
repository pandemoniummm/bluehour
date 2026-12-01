import type { ReactNode } from 'react';
import { Instance, Instances } from '@react-three/drei';

/** 상자 하나: 가운데 위치와 가로·세로·깊이 */
export interface Box {
  position: [number, number, number];
  scale: [number, number, number];
}

interface BoxesProps {
  boxes: Box[];
  children: ReactNode; // 재질 하나
  castShadow?: boolean;
  receiveShadow?: boolean;
}

/**
 * 같은 재질의 상자 여러 개를 한 번에 그린다 (인스턴싱).
 * 상자마다 따로 그리면 그리기 횟수가 상자 수만큼 늘어나서 폰에서 느려진다.
 */
export function Boxes({
  boxes,
  children,
  castShadow,
  receiveShadow,
}: BoxesProps) {
  return (
    <Instances
      limit={boxes.length}
      castShadow={castShadow}
      receiveShadow={receiveShadow}
    >
      <boxGeometry args={[1, 1, 1]} />
      {children}
      {boxes.map((b) => (
        <Instance
          key={`${b.position.join()}|${b.scale.join()}`}
          position={b.position}
          scale={b.scale}
        />
      ))}
    </Instances>
  );
}

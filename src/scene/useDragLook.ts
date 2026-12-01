import { useEffect, useRef } from 'react';

// #region 끌어서 둘러보기
const YAW_LIMIT = (25 * Math.PI) / 180; // 좌우로 돌릴 수 있는 최대 각도
const PITCH_LIMIT = (10 * Math.PI) / 180; // 위아래
const SENSITIVITY = 0.004; // 1px 끌 때 도는 각도(라디안)
const START_DISTANCE = 6; // 이만큼 움직여야 "끌기"로 본다 (그 전엔 클릭일 수 있다)
// #endregion

const clamp = (v: number, limit: number) =>
  Math.max(-limit, Math.min(limit, v));

/**
 * 화면을 끌면 그 자리에서 고개를 살짝 돌려 볼 수 있다. 손을 떼면 목표가 0으로 돌아간다.
 * 반환값의 yaw(좌우)·pitch(위아래)는 "가고 싶은 각도"이고, 카메라가 부드럽게 따라간다.
 * - 마우스: 왼쪽 버튼으로 끌기
 * - 손가락: 가로로 밀 때만 (폰은 스크롤이 막혀 있어서 세로로 밀면 아무 일도 없다)
 * - 버튼·링크 위에서 시작한 끌기는 무시 (층 이름표를 눌러야 하므로)
 */
export function useDragLook(onChange: () => void) {
  const target = useRef({ yaw: 0, pitch: 0 });

  useEffect(() => {
    let mode: 'idle' | 'pending' | 'look' | 'scroll' = 'idle';
    let touch = false;
    let startX = 0;
    let startY = 0;

    const down = (e: PointerEvent) => {
      if (e.button !== 0) return;
      if (e.target instanceof Element && e.target.closest('button, a')) return;
      mode = 'pending';
      touch = e.pointerType === 'touch';
      startX = e.clientX;
      startY = e.clientY;
    };

    const move = (e: PointerEvent) => {
      if (mode === 'idle' || mode === 'scroll') return;
      const dx = e.clientX - startX;
      const dy = e.clientY - startY;
      if (mode === 'pending') {
        if (Math.hypot(dx, dy) < START_DISTANCE) return;
        // 손가락을 세로로 밀었으면 스크롤에 양보한다
        mode = touch && Math.abs(dy) > Math.abs(dx) ? 'scroll' : 'look';
        if (mode === 'scroll') return;
        document.documentElement.classList.add('looking');
      }
      // 로드뷰처럼 화면을 잡고 끈다: 왼쪽으로 끌면 풍경이 왼쪽으로 따라온다
      target.current.yaw = clamp(dx * SENSITIVITY, YAW_LIMIT);
      target.current.pitch = touch ? 0 : clamp(dy * SENSITIVITY, PITCH_LIMIT);
      onChange();
    };

    const up = () => {
      if (mode === 'look') {
        target.current.yaw = 0;
        target.current.pitch = 0;
        document.documentElement.classList.remove('looking');
        onChange();
      }
      mode = 'idle';
    };

    window.addEventListener('pointerdown', down);
    window.addEventListener('pointermove', move);
    window.addEventListener('pointerup', up);
    window.addEventListener('pointercancel', up);
    return () => {
      window.removeEventListener('pointerdown', down);
      window.removeEventListener('pointermove', move);
      window.removeEventListener('pointerup', up);
      window.removeEventListener('pointercancel', up);
    };
  }, [onChange]);

  return target;
}

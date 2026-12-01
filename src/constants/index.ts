// #region 색 (해 뜨기 전 푸른 블루아워)
// 블루아워는 하늘이 건물보다 밝다. 하늘 전체가 짙지만 맑은 파랑이고, 건물은 그 앞에 푸른 실루엣으로 선다
export const SKY_ZENITH = '#22448A'; // 머리 위도 검정이 아니라 짙은 파랑
export const SKY_MID = '#4A75B8';
export const SKY_HORIZON = '#A9C3E8'; // 지평선 근처가 가장 밝다
export const SKY_DAWN = '#E9B8A6'; // 해 뜰 쪽 지평선의 옅은 살구빛 (곧 밝아진다는 기운)
export const SKY_BELOW = '#1A2A4C';
export const STAR_COLOR = '#F4F8FF'; // 지평선 위 저녁별 Hesper
export const FOG_COLOR = '#4D6AA2'; // 멀수록 파랑으로 흐려진다 (너무 밝으면 화면 전체가 허옇게 뜬다)
export const AMBIENT_SKY = '#86A3D8';
export const AMBIENT_GROUND = '#2E4470'; // 땅에서 되비치는 빛. 검정이면 그늘이 한밤중처럼 꺼진다
export const DAWN_LIGHT = '#8DB0F0'; // 지평선에서 오는 차가운 빛
export const GROUND_COLOR = '#1B2A48';
export const PLAZA_COLOR = '#9A8E9E'; // 헤링본 벽돌 사진에 곱하는 색 (밤의 푸른빛)
export const BRICK_TINT = '#C4B0B6'; // 붉은 벽돌 사진에 곱하는 색 (밤의 푸른빛)
export const CREAM_TINT = '#C3CADB'; // 크림색 동: 콘크리트 사진을 밝고 푸르게
export const LEDGE_COLOR = '#7F889E'; // 창 위로 튀어나온 콘크리트 차양
export const STAIR_GLASS = '#1E3A36'; // 현관 옆 초록빛 유리 계단실
export const PILLAR_COLOR = '#C9D1E0'; // 현관 차양을 받치는 가는 흰 기둥
export const MULLION_COLOR = '#8E99AE'; // 흰 창틀 (밤이라 살짝 어둡게)
export const REVEAL_COLOR = '#4A3C42'; // 벽돌 몸체 창 둘레 테두리 (그늘진 벽돌색)
export const ROOF_COLOR = '#3A4458'; // 처마가 튀어나온 금속 지붕
export const WOOD_COLOR = '#4E3B30'; // 화단 벤치
export const SHRUB_COLOR = '#0E2622'; // 둥글게 다듬은 관목
export const TRIM_COLOR = '#2B3852';
export const GLASS_LIT = '#9FD4E8'; // 게임 속 교수님 창 색
export const LAMP_COLOR = '#D8E6FF'; // 가로등 (차가운 흰빛)
export const TREE_COLOR = '#0C182C'; // 줄기와 가지
export const LEAF_TINT = '#9AAEC6'; // 잎 그림에 곱하는 색 (밤의 푸른빛)
export const CITY_COLOR = '#2A4478'; // 주변 주택가 (새벽 공기에 흐려진 푸른 실루엣)
export const MOUNTAIN_COLOR = '#22386A'; // 뒷산 실루엣
export const EXIT_SIGN = '#3DFF9A'; // 비상구 표시등
export const LOBBY_COLOR = '#BFD6F2'; // 로비에 남은 희미한 불빛
export const NIGHT_LIGHT = '#5E9AA6'; // 복도 비상등만 켜진 창
export const BEACON = '#FF3B3B'; // 옥상 항공 장애등
export const EMERGENCY = '#FF2A44'; // 지하의 붉은 비상등 (stage.md: 지하는 붉은 빛)
// #endregion

// #region 건물 크기 (1 = 1m 느낌)
export const FLOOR_HEIGHT = 3.2;
export const WINDOW_SPACING = 2.3; // 창문 가운데에서 다음 창문 가운데까지
// #endregion

/** 들어갈 수 있는 층. 이 세 층만 불이 켜져 있다 (23:14 봉쇄 뒤). */
export type FloorId = '8f' | '3f' | 'b1';

export interface LitFloor {
  id: FloorId;
  short: string; // 큰 글씨 층 번호
  name: string; // 첫 화면 건물 위 이름표 (층 번호 포함)
  title: string; // 층 카드 제목 (바로 위에 큰 층 번호가 있어서 번호를 뺀다)
  note: string;
  story: string; // 스크롤 구간에 나오는 두세 줄 (docs/game/stage.md 기준, 지금 게임에 있는 것만)
}

export const LIT_FLOORS: LitFloor[] = [
  {
    id: '8f',
    short: '8F',
    name: '8F 연구실 층',
    title: '연구실 층',
    note: '강의실, 과사무실, 교수님 연구실',
    story:
      '엘리베이터는 처음엔 8층에만 선다. 흩어진 단서를 모으고, 카드키를 찾아 잠긴 연구실 문을 연다.',
  },
  {
    id: '3f',
    short: '3F',
    name: '3F 좁은 복도',
    title: '좁은 복도',
    note: '강의실, 실습실',
    story:
      '좁은 복도가 꺾이고 또 꺾인다. 불 켜진 창 너머로 무언가 지나갔다. 지하로 내려갈 단서가 이 층 어딘가에 남아 있다.',
  },
  {
    id: 'b1',
    short: 'B1',
    name: 'B1 지하 봉인 구역',
    title: '지하 봉인 구역',
    note: '서버실, 교수님이 있는 곳',
    story:
      '도면에 없는 지하. 버려진 서버 사이, 잠긴 문 너머 하늘색 불빛 속에 교수님이 갇혀 있다. 해가 뜨기 전에 함께 빠져나가야 한다.',
  },
];

/** 동작 줄이기 설정을 켠 사용자인지. 켰으면 저절로 움직이는 효과(지하 먼지)를 멈춘다 */
export const PREFERS_REDUCED_MOTION =
  typeof window !== 'undefined' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches;

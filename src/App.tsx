import { useEffect, useRef, useState } from 'react';
import { useProgress } from '@react-three/drei';
import { LIT_FLOORS } from '@/constants';
import type { FloorId } from '@/constants';
import type { MoveLabel } from '@/scene/Campus';
import { Exterior } from '@/scene/Exterior';
import { cn } from '@/utils';

const VIDEO_URL = 'https://youtu.be/7ReHFfc3dc0';
const REPO_URL = 'https://github.com/pandemoniummm/bluehour';
const RAYCAST_URL = `${import.meta.env.BASE_URL}raycast.html`;

// #region 게임 내려받기 (GitHub 릴리스)
// 파일 이름에 버전이 들어 있어서(BLUEHOUR-v1.0.0-windows.zip) 기본 주소는 이 버전으로 둔다.
// 페이지를 열면 최신 릴리스를 물어봐서, 새 버전이 나왔으면 그 파일로 바꾼다 (물어보기에 실패해도 기본 주소로 받는다)
const GAME_VERSION = 'v1.0.0';
const RELEASES = 'https://github.com/pandemoniummm/bluehour/releases';
const LATEST_API =
  'https://api.github.com/repos/pandemoniummm/bluehour/releases/latest';
const GAME_FILES = {
  windows: `${RELEASES}/download/${GAME_VERSION}/BLUEHOUR-${GAME_VERSION}-windows.zip`,
  mac: `${RELEASES}/download/${GAME_VERSION}/BLUEHOUR-${GAME_VERSION}-mac-arm64.zip`,
};
type GameOs = keyof typeof GAME_FILES;
// 지금 보고 있는 컴퓨터. 그 버튼만 채워서 강조하고 실행 안내도 그것만 보여 준다. 폰·태블릿은 둘 다 그대로
const VISITOR_OS: GameOs | null = (() => {
  if (typeof window === 'undefined') return null;
  if (window.matchMedia('(hover: none) and (pointer: coarse)').matches) {
    return null;
  }
  const platform = navigator.platform.toLowerCase();
  if (platform.includes('win')) return 'windows';
  if (platform.includes('mac')) return 'mac';
  return null;
})();
// #endregion

// 스크롤 구간 순서: 0 정문, 1~3 층(LIT_FLOORS 순서), 4 안내
const FIRST_FLOOR_STOP = 1;
const floorOfStop = (stop: number): FloorId | null =>
  LIT_FLOORS[stop - FIRST_FLOOR_STOP]?.id ?? null;

function scrollToFloor(id: FloorId) {
  document
    .getElementById(`floor-${id}`)
    ?.scrollIntoView({ behavior: 'smooth' });
}

// 아래 이동 막대에 쓰는 구간 이름 (스크롤 구간 순서와 같다)
const STOP_NAMES = ['정문', ...LIT_FLOORS.map((f) => f.short), '안내'];

/** i번째 스크롤 구간으로 부드럽게 넘어간다 */
function scrollToStop(i: number) {
  document
    .querySelectorAll<HTMLElement>('[data-stop]')
    [i]?.scrollIntoView({ behavior: 'smooth' });
}

// 이동 막대 겉모양 (이전·다음 동그라미 버튼과 가운데 막대가 같이 쓴다).
// 폰에서는 엄지로 누르기 쉽게 48px, PC에서는 44px
const HUD_SURFACE =
  'rounded-full border border-white/15 bg-[#08101e]/70 backdrop-blur-xl';
const HUD_FOCUS =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#9FD4E8]';
const HUD_STEP = cn(
  HUD_SURFACE,
  HUD_FOCUS,
  'grid size-12 shrink-0 place-items-center text-2xl transition-colors hover:bg-white/10 disabled:opacity-30 md:size-11',
);

/**
 * 화면 아래에 늘 떠 있는 이동 막대. 이전·다음은 양옆에 따로 떨어진 동그라미 버튼이고,
 * 가운데 막대에 구간 바로 가기와 레이캐스팅 시뮬레이터가 있다.
 * 폰에서는 가운데에 지금 구간 이름과 그 아래 점들만 보여 준다 (구간 이동은 양옆 버튼으로).
 */
function Hud({ stop }: { stop: number }) {
  const last = STOP_NAMES.length - 1;
  const here = Math.min(Math.max(stop, 0), last);
  return (
    <nav
      aria-label="구간 이동"
      className="fixed inset-x-0 bottom-4 z-40 flex items-center justify-between gap-2 px-4 md:bottom-6 md:justify-center md:gap-3"
    >
      <button
        type="button"
        aria-label="이전 구간"
        disabled={here === 0}
        onClick={() => scrollToStop(here - 1)}
        className={HUD_STEP}
      >
        ‹
      </button>

      <div
        className={cn(
          HUD_SURFACE,
          'flex h-12 items-center gap-1 px-1.5 md:h-11 md:text-sm',
        )}
      >
        {/* 폰: 지금 구간 이름과 몇 번째인지 보여 주는 점 */}
        <div className="flex min-w-16 flex-col items-center px-2 md:hidden">
          <span className="text-base leading-tight font-semibold text-[#9FD4E8]">
            {STOP_NAMES[here]}
          </span>
          <span aria-hidden className="mt-1 flex gap-1.5">
            {STOP_NAMES.map((name, i) => (
              <span
                key={name}
                className={cn(
                  'size-1.5 rounded-full',
                  i === here ? 'bg-[#9FD4E8]' : 'bg-white/35',
                )}
              />
            ))}
          </span>
        </div>
        {/* PC: 구간 이름을 눌러 바로 간다 */}
        <ol className="hidden items-center md:flex">
          {STOP_NAMES.map((name, i) => {
            const now = i === here;
            return (
              <li key={name}>
                <button
                  type="button"
                  aria-current={now ? 'step' : undefined}
                  onClick={() => scrollToStop(i)}
                  className={cn(
                    HUD_FOCUS,
                    'h-9 rounded-full px-3 transition-colors',
                    now
                      ? 'bg-[#9FD4E8] font-semibold text-[#06223A]'
                      : 'text-white/60 hover:text-white',
                  )}
                >
                  {name}
                </button>
              </li>
            );
          })}
        </ol>
        <span aria-hidden className="mx-1 h-6 w-px bg-white/15" />
        <a
          href={RAYCAST_URL}
          className={cn(
            HUD_FOCUS,
            'grid h-10 place-items-center rounded-full px-3 text-base font-semibold whitespace-nowrap text-[#9FD4E8] transition-colors hover:bg-white/10 md:h-9 md:text-sm',
          )}
        >
          시뮬레이터
        </a>
      </div>

      <button
        type="button"
        aria-label="다음 구간"
        disabled={here === last}
        onClick={() => scrollToStop(here + 1)}
        className={HUD_STEP}
      >
        ›
      </button>
    </nav>
  );
}

// #region 층 주석 (층 설명을 상자 없이 그 층에 선으로 이어 붙인다)
// 글이 놓이는 쪽. 3F를 오른쪽에 두면 건물 벽 위에 글이 얹혀서 읽기 어렵다.
// 세 층 모두 왼쪽(하늘·옆 동 쪽)에 두고 선을 길게 뻗는다
const CALLOUT_SIDE: Record<FloorId, 'left' | 'right'> = {
  '8f': 'left',
  '3f': 'left',
  b1: 'left',
};
const CALLOUT_TOP_MIN = 96; // 화면 위에서 글까지 최소 여백(px)
const CALLOUT_BOTTOM_GAP = 112; // 아래 이동 막대 위로 띄우는 여백(px)
const CALLOUT_LEAD = 16; // 층 번호와 선 사이(px)
const CALLOUT_KNEE = 36; // 선이 점 바로 앞에서 꺾이는 길이(px)
const WIDE_PX = 768; // 이보다 좁은 폰에서는 점과 선 없이 화면 아래에 글만 (md와 같은 폭)
// #endregion

const LABEL_MARGIN = 8; // 첫 화면 층 이름표가 화면 가장자리에서 떨어지는 거리(px)
// #region 로딩 화면 (기록처럼 쌓이는 다섯 단계 + 진행률 막대)
// 질감 사진을 불러오는 동안 0~90%, 사진을 다 받고 셰이더를 준비하는 동안 90~100%.
// 단계는 진행률 구간마다 하나. 끝난 단계는 체크 표시와 함께 위에 남고, 지금 단계만 깜빡인다
const LOAD_SHARE = 0.9; // 사진 불러오기가 차지하는 몫
const LOAD_STEPS = [
  { from: 0, doing: '봉쇄된 건물에 접근하는 중', done: '봉쇄된 건물 접근' },
  { from: 20, doing: '정문 셔터 틈을 살피는 중', done: '정문 셔터 틈 확인' },
  { from: 45, doing: 'CCTV 사각지대를 찾는 중', done: 'CCTV 사각지대 확인' },
  {
    from: 70,
    doing: '경비 로봇의 순찰을 피하는 중',
    done: '경비 로봇 순찰 회피',
  },
  { from: 90, doing: '잠긴 문을 여는 중', done: '잠긴 문 해제' },
];

/** 로딩 화면: 진행률 막대와 기록처럼 쌓이는 단계 */
function Loading({ ready }: { ready: boolean }) {
  const { progress } = useProgress();
  const percent = ready
    ? 100
    : Math.floor(Math.min(progress, 100) * LOAD_SHARE);
  const current = LOAD_STEPS.findLastIndex((s) => percent >= s.from);
  return (
    <div
      className={cn(
        'fixed inset-0 z-50 flex flex-col items-center justify-center gap-6 bg-[#0A1426] px-8 transition-opacity duration-1000',
        ready ? 'pointer-events-none opacity-0' : 'opacity-100',
      )}
    >
      <p className="font-serif text-lg tracking-[0.3em] text-white/80">
        BLUE HOUR
      </p>
      <div className="w-full max-w-72">
        {/* 다섯 줄 높이를 미리 잡아 둬서, 줄이 늘어도 제목과 막대가 움직이지 않는다 */}
        <ol className="min-h-32 space-y-1.5 text-sm" aria-live="polite">
          {LOAD_STEPS.slice(0, current + 1).map((step, i) => {
            const done = ready || i < current;
            return (
              <li
                key={step.done}
                className={cn(
                  'flex items-center gap-2.5',
                  done ? 'text-white/45' : 'text-white/90',
                )}
              >
                <span
                  aria-hidden
                  className={cn(
                    'w-3 text-center',
                    done ? 'text-[#9FD4E8]' : 'log-blink text-white',
                  )}
                >
                  {done ? '✓' : '·'}
                </span>
                {done ? step.done : step.doing}
              </li>
            );
          })}
        </ol>
        <div
          className="mt-4 h-0.5 overflow-hidden rounded-full bg-white/10"
          role="progressbar"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={percent}
        >
          <div
            className="h-full bg-[#9FD4E8] transition-[width] duration-300"
            style={{ width: `${percent}%` }}
          />
        </div>
        <p className="mt-2 text-right font-mono text-xs text-white/50 tabular-nums">
          {percent}%
        </p>
      </div>
    </div>
  );
}
// #endregion

/** 윈도우·맥 로고 (버튼 안 작은 아이콘) */
function OsIcon({ os }: { os: GameOs }) {
  return (
    <svg
      aria-hidden
      viewBox="0 0 24 24"
      className="size-4 shrink-0 md:size-5"
      fill="currentColor"
    >
      {os === 'windows' ? (
        <path d="M0 3.4 9.8 2v9.5H0zM11 1.8 24 0v11.4H11zM0 12.5h9.8V22L0 20.6zM11 12.6h13V24l-13-1.8z" />
      ) : (
        <path d="M12.152 6.896c-.948 0-2.415-1.078-3.96-1.04-2.04.027-3.91 1.183-4.961 3.014-2.117 3.675-.546 9.103 1.519 12.09 1.013 1.454 2.208 3.09 3.792 3.039 1.52-.065 2.09-.987 3.935-.987 1.831 0 2.35.987 3.96.948 1.637-.026 2.676-1.48 3.676-2.948 1.156-1.688 1.636-3.325 1.662-3.415-.039-.013-3.182-1.221-3.22-4.857-.026-3.04 2.48-4.494 2.597-4.559-1.429-2.09-3.623-2.324-4.39-2.376-2-.156-3.675 1.09-4.61 1.09zM15.53 3.83c.843-1.012 1.4-2.427 1.245-3.83-1.207.052-2.662.805-3.532 1.818-.78.896-1.454 2.338-1.273 3.714 1.338.104 2.715-.688 3.559-1.701" />
      )}
    </svg>
  );
}

const DOWNLOAD_BUTTON =
  'inline-flex min-h-11 items-center justify-center gap-2 rounded-full border px-5 text-sm font-semibold [text-shadow:none] transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#9FD4E8] md:min-h-12 md:px-6 md:text-base';

/**
 * 게임 내려받기: 윈도우·맥 버튼 두 개와 처음 실행 안내.
 * 보고 있는 컴퓨터의 버튼은 채우고, 다른 쪽은 테두리만 둔다
 */
function GameDownloads() {
  const [release, setRelease] = useState({
    version: GAME_VERSION,
    files: GAME_FILES,
    notes: `${RELEASES}/tag/${GAME_VERSION}`, // 릴리스 노트 (설치·실행 자세한 안내)
  });
  useEffect(() => {
    // 최신 릴리스의 파일 주소로 바꾼다 (윈도우·맥 zip을 이름으로 찾는다)
    fetch(LATEST_API)
      .then((r) => (r.ok ? r.json() : null))
      .then(
        (
          latest: {
            tag_name?: string;
            html_url?: string;
            assets?: { name: string; browser_download_url: string }[];
          } | null,
        ) => {
          const assets = latest?.assets ?? [];
          const find = (part: string) =>
            assets.find((a) => a.name.includes(part))?.browser_download_url;
          const windows = find('windows');
          const mac = find('mac');
          if (latest?.tag_name && latest.html_url && windows && mac) {
            setRelease({
              version: latest.tag_name,
              files: { windows, mac },
              notes: latest.html_url,
            });
          }
        },
      )
      .catch(() => {});
  }, []);

  const buttons: { os: GameOs; label: string }[] = [
    { os: 'windows', label: 'Windows' },
    { os: 'mac', label: 'macOS' },
  ];
  const tips: Record<GameOs, string> = {
    windows:
      'Windows: zip을 풀고 BLUEHOUR 폴더 안 BLUEHOUR.exe를 실행해요. "Windows의 PC 보호" 창이 뜨면 추가 정보 → 실행.',
    mac: 'macOS: zip을 풀고 BLUEHOUR.app을 우클릭 → 열기. 애플 칩(M1 이후) 맥에서만 돼요.',
  };
  return (
    <div className="mt-4">
      <div className="flex flex-wrap gap-3">
        {buttons.map(({ os, label }) => {
          // 보고 있는 컴퓨터 버튼만 채운다 (폰·알 수 없는 컴퓨터는 둘 다 채운다)
          const main = VISITOR_OS === null || VISITOR_OS === os;
          return (
            <a
              key={os}
              href={release.files[os]}
              className={cn(
                DOWNLOAD_BUTTON,
                main
                  ? 'border-transparent bg-white text-[#06223A] hover:bg-white/85'
                  : 'border-white/30 text-white hover:border-white/60',
              )}
            >
              <OsIcon os={os} />
              {label}
            </a>
          );
        })}
      </div>
      <p className="mt-2 text-xs text-white/55 md:text-sm">
        {release.version} · zip 약 35MB · Java 설치 필요 없음
        {VISITOR_OS === null && ' · PC용 게임이라 PC에서 받으세요'}
      </p>
      {/* 처음 실행하는 법은 받는 컴퓨터 것만 (폰에서는 숨긴다. PC에서 받을 때 보면 된다) */}
      {VISITOR_OS && (
        <p className="mt-2 text-xs leading-relaxed text-white/65 md:text-sm">
          {tips[VISITOR_OS]}
        </p>
      )}
      <p className="mt-1 text-xs text-white/55 md:text-sm">
        자세한 건{' '}
        <a
          href={release.notes}
          className="text-[#9FD4E8] underline-offset-4 hover:underline"
        >
          릴리스 노트
        </a>
        에서 보세요.
      </p>
    </div>
  );
}

const WHEEL_MIN = 4; // 이보다 작은 휠 움직임은 무시 (트랙패드 잔떨림)
const STEP_LOCK_MS = 900; // 한 구간 넘어가는 동안 다음 휠을 받지 않는다

/** 휠을 한 번 굴리면 다음(이전) 구간으로 딱 넘어간다. 폰은 CSS 스냅이 처리한다. */
function useWheelStep() {
  useEffect(() => {
    let locked = false;
    const onWheel = (e: WheelEvent) => {
      if (Math.abs(e.deltaY) < WHEEL_MIN) return;
      const sections = [
        ...document.querySelectorAll<HTMLElement>('[data-stop]'),
      ];
      const current = Math.round(window.scrollY / window.innerHeight);
      const last = sections.length - 1;
      // 마지막 구간이 화면보다 길면 그 안에서는 평소처럼 스크롤
      if (current >= last && e.deltaY > 0) return;
      e.preventDefault();
      if (locked) return;
      const next = Math.min(Math.max(current + Math.sign(e.deltaY), 0), last);
      if (next === current) return;
      locked = true;
      sections[next].scrollIntoView({ behavior: 'smooth' });
      window.setTimeout(() => {
        locked = false;
      }, STEP_LOCK_MS);
    };
    window.addEventListener('wheel', onWheel, { passive: false });
    return () => window.removeEventListener('wheel', onWheel);
  }, []);
}

// 안내 화면의 큰 버튼 (시연 영상, 시뮬레이터가 같은 모양). 폰에서는 화면 폭만큼, PC에서는 같은 폭으로
const GUIDE_BUTTON =
  'inline-flex min-h-12 shrink-0 items-center justify-center gap-2.5 rounded-full bg-[#9FD4E8] px-7 font-semibold text-[#06223A] [text-shadow:none] transition-colors hover:bg-[#C2E5F2] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#9FD4E8] md:min-h-16 md:w-80 md:text-xl';

function Keys({ keys }: { keys: string[] }) {
  return (
    <span className="flex gap-1">
      {keys.map((k) => (
        <kbd
          key={k}
          className="inline-grid h-7 min-w-7 place-items-center rounded-md border border-b-[3px] border-white/15 bg-white/5 px-1.5 font-sans text-xs font-bold md:h-10 md:min-w-10 md:px-2 md:text-base"
        >
          {k}
        </kbd>
      ))}
    </span>
  );
}

function App() {
  const [ready, setReady] = useState(false);
  const [stop, setStop] = useState(0);
  // 카메라가 다 와서 선 자리 (이동 중이면 null). 층 주석은 이때만 보인다
  const [arrived, setArrived] = useState<number | null>(0);
  const [hovered, setHovered] = useState<FloorId | null>(null);
  // 3D 장면이 매 프레임 이 이름표들의 위치를 옮긴다
  const labels = useRef<Partial<Record<FloorId, HTMLElement | null>>>({});
  const curtain = useRef<HTMLDivElement>(null);
  // 층 주석: 글 상자, 층 번호, 점, 선. 3D 장면이 그릴 때마다 점 자리를 알려 준다
  const calloutBoxes = useRef<Partial<Record<FloorId, HTMLDivElement | null>>>(
    {},
  );
  const calloutNumbers = useRef<Partial<Record<FloorId, HTMLElement | null>>>(
    {},
  );
  const calloutDots = useRef<Partial<Record<FloorId, HTMLDivElement | null>>>(
    {},
  );
  const calloutLines = useRef<
    Partial<Record<FloorId, SVGPolylineElement | null>>
  >({});
  const current = floorOfStop(stop);
  useWheelStep();

  const moveLabel: MoveLabel = (id, x, y, visible) => {
    const el = labels.current[id];
    if (!el) return;
    // 화면 밖으로 삐져나가지 않게 가장자리 안쪽에 묶는다 (폰 세로 화면은 건물이 화면 폭을 거의 채운다)
    const width = el.offsetWidth;
    const left = Math.min(
      Math.max(x, LABEL_MARGIN),
      window.innerWidth - width - LABEL_MARGIN,
    );
    el.style.transform = `translate3d(${left}px, ${y}px, 0) translateY(-50%)`;
    el.style.visibility = visible ? 'visible' : 'hidden';
  };

  // 층 번호 옆에서 선을 그어 장면 속 점(그 층 창 끝)까지 잇고, 글 높이를 점에 맞춘다
  // 지금 보이는 층 주석 (8F·3F는 스크롤 구간, B1은 카메라 도착으로 정한다)
  const calloutActive = (id: FloorId) => {
    const here = FIRST_FLOOR_STOP + LIT_FLOORS.findIndex((f) => f.id === id);
    return id === 'b1' ? arrived === here : stop === here;
  };

  // 층 번호 옆에서 선을 그어 장면 속 점(그 층 창 끝)까지 잇고, 글 높이를 점에 맞춘다.
  // 그릴 때마다 불리니 가볍게: 안 보이는 주석은 건너뛰고, 크기를 다 읽은 다음에 한꺼번에 쓴다
  // (쓰고 나서 읽으면 브라우저가 그 자리에서 배치를 다시 계산해 스크롤이 끊긴다)
  const moveCallout: MoveLabel = (id, x, y, visible) => {
    if (!calloutActive(id)) return;
    const c = {
      box: calloutBoxes.current[id],
      number: calloutNumbers.current[id],
      dot: calloutDots.current[id],
      line: calloutLines.current[id],
    };
    if (!c.box || !c.number || !c.dot || !c.line) return;
    const wide = window.innerWidth >= WIDE_PX;
    if (!wide) {
      c.dot.style.visibility = 'hidden';
      c.box.style.top = '';
      c.line.style.visibility = 'hidden';
      return;
    }
    // 읽기
    const numberMid = c.number.offsetTop + c.number.offsetHeight / 2;
    const lowest = window.innerHeight - c.box.offsetHeight - CALLOUT_BOTTOM_GAP;
    const left = CALLOUT_SIDE[id] === 'left';
    const startX = left
      ? c.box.offsetLeft +
        c.number.offsetLeft +
        c.number.offsetWidth +
        CALLOUT_LEAD
      : c.box.offsetLeft - CALLOUT_LEAD;
    // 계산
    const top = Math.min(Math.max(y - numberMid, CALLOUT_TOP_MIN), lowest);
    const startY = top + numberMid;
    const toward = left ? 1 : -1;
    // 점이 글 반대편에 있을 때만 잇는다 (글 뒤로 넘어가면 선이 글을 가로지른다).
    // 점이 글에 가까우면 꺾지 않고 곧게 잇는다
    const reaches = visible && (x - startX) * toward > CALLOUT_LEAD;
    const knee =
      (x - toward * CALLOUT_KNEE - startX) * toward > 0
        ? x - toward * CALLOUT_KNEE
        : startX;
    // 쓰기
    c.dot.style.visibility = visible ? 'visible' : 'hidden';
    c.box.style.top = `${top}px`;
    c.dot.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    c.line.style.visibility = reaches ? 'visible' : 'hidden';
    if (reaches) {
      c.line.setAttribute(
        'points',
        `${startX},${startY} ${knee},${startY} ${x},${y}`,
      );
    }
  };

  return (
    <main className="relative bg-[#0A1426] text-[#F3F6FA]">
      {/* 배경 3D와 층 이름표는 화면에 고정, 글은 그 위로 스크롤된다 */}
      <div className="fixed inset-0">
        <Exterior
          selected={current}
          hovered={hovered}
          onHover={setHovered}
          onSelect={scrollToFloor}
          onMoveLabel={moveLabel}
          onMoveCallout={moveCallout}
          onStop={setStop}
          onArrive={setArrived}
          onReady={() => setReady(true)}
          onCurtain={(opacity) => {
            if (curtain.current) curtain.current.style.opacity = `${opacity}`;
          }}
        />
        <div
          className={cn(
            'transition-opacity duration-700',
            stop === 0 ? 'opacity-100' : 'pointer-events-none opacity-0',
          )}
        >
          {LIT_FLOORS.map((f) => {
            const active = hovered === f.id;
            return (
              <button
                key={f.id}
                type="button"
                ref={(el) => {
                  labels.current[f.id] = el;
                }}
                onClick={() => scrollToFloor(f.id)}
                onPointerEnter={() => setHovered(f.id)}
                onPointerLeave={() => setHovered(null)}
                className={cn(
                  'invisible absolute top-0 left-0 rounded-full border px-3.5 py-1.5 text-left whitespace-nowrap backdrop-blur-md transition-colors',
                  active
                    ? 'border-transparent bg-[#9FD4E8] text-[#06223A]'
                    : 'border-white/20 bg-[#08101e]/55 text-white',
                )}
              >
                <span className="block font-serif text-sm">{f.name}</span>
                <span
                  className={cn(
                    'block text-[11px]',
                    active ? 'text-[#1D4A66]' : 'text-white/60',
                  )}
                >
                  {f.note}
                </span>
              </button>
            );
          })}
        </div>
        {/* 마지막 안내 구간에서는 배경을 조금 어둡게 (안내 글 뒤는 따로 더 어둡게 한다) */}
        <div
          className={cn(
            'pointer-events-none absolute inset-0 bg-[#0A1426]/45 transition-opacity duration-700',
            stop >= FIRST_FLOOR_STOP + LIT_FLOORS.length
              ? 'opacity-100'
              : 'opacity-0',
          )}
        />
        {/* 카메라가 땅과 벽을 뚫고 지하 서버실로 들어갈 때 잠깐 덮는 어둠 */}
        <div
          ref={curtain}
          className="pointer-events-none absolute inset-0 bg-black opacity-0"
        />
        <div className="vignette pointer-events-none absolute inset-0" />
        <div className="grain pointer-events-none absolute inset-0" />

        {/* 층 주석: 지금 구간의 층만 보인다. 상자 없이 글이 장면 위에 놓이고 선으로 층에 이어진다 */}
        {LIT_FLOORS.map((f, i) => {
          // 8F·3F는 스크롤이 그 구간에 들어서면 바로 띄운다 (점이 늘 땅 위 창 끝이라 이동 중에도 맞는 곳을 가리킨다).
          // B1만 카메라가 철문 안에 다 들어온 뒤에 띄운다. 일찍 띄우면 땅 위에서 땅속 문을 가리킨다
          const here = FIRST_FLOOR_STOP + i;
          const active = f.id === 'b1' ? arrived === here : stop === here;
          const left = CALLOUT_SIDE[f.id] === 'left';
          return (
            <div
              key={f.id}
              aria-hidden={!active}
              className={cn(
                'pointer-events-none absolute inset-0 transition-opacity duration-700',
                active ? 'opacity-100' : 'opacity-0',
              )}
            >
              {/* 폰: 글이 놓이는 화면 아래쪽만 옅게 어둡게 */}
              <div className="absolute inset-x-0 bottom-0 h-3/5 bg-linear-to-t from-[#050912]/90 via-[#050912]/55 to-transparent md:hidden" />
              <svg className="absolute inset-0 size-full overflow-visible">
                <polyline
                  ref={(el) => {
                    calloutLines.current[f.id] = el;
                  }}
                  fill="none"
                  stroke="#9FD4E8"
                  strokeOpacity={0.7}
                  strokeWidth={1}
                  style={{ visibility: 'hidden' }}
                />
              </svg>
              <div
                ref={(el) => {
                  calloutDots.current[f.id] = el;
                }}
                className="invisible absolute top-0 left-0 -mt-1.5 -ml-1.5 size-3 rounded-full bg-[#9FD4E8] shadow-[0_0_0_5px_rgba(159,212,232,0.22),0_0_16px_rgba(159,212,232,0.9)]"
              />
              <div
                ref={(el) => {
                  calloutBoxes.current[f.id] = el;
                }}
                className={cn(
                  'absolute inset-x-5 bottom-24 isolate [text-shadow:0_1px_14px_rgba(4,8,16,0.9)] md:inset-x-auto md:top-1/3 md:bottom-auto md:w-[26rem]',
                  left ? 'md:left-12' : 'md:right-12',
                )}
              >
                {/* PC: 글 뒤에만 아주 옅은 어둠 (건물 위에서도 읽히게) */}
                <div className="absolute -inset-12 -z-10 hidden bg-[radial-gradient(closest-side,rgba(5,9,18,0.62),transparent)] md:block" />
                <p
                  ref={(el) => {
                    calloutNumbers.current[f.id] = el;
                  }}
                  className="inline-block font-serif text-6xl leading-none font-bold text-[#9FD4E8] md:text-7xl"
                >
                  {f.short}
                </p>
                <h2 className="mt-3 font-serif text-2xl font-bold">
                  {f.title}
                </h2>
                <p className="mt-1 text-sm text-white/60">{f.note}</p>
                <p className="mt-4 font-serif leading-relaxed text-white/90">
                  {f.story}
                </p>
              </div>
            </div>
          );
        })}
      </div>

      {/* 0. 정문 */}
      <section
        data-stop
        className="pointer-events-none relative h-svh snap-start snap-always"
      >
        <header className="p-6 md:p-12">
          <h1 className="font-serif text-5xl font-bold tracking-[0.08em] drop-shadow-[0_2px_24px_rgba(20,40,90,0.45)] md:text-7xl">
            BLUE HOUR
          </h1>
          <p className="mt-3 font-serif text-base text-white/85 md:text-lg">
            해가 뜨기 전에, 교수님과 함께 탈출하라
          </p>
        </header>
        <p className="absolute bottom-24 left-1/2 w-[calc(100%-2rem)] max-w-max -translate-x-1/2 rounded-3xl border border-white/15 bg-white/8 px-5 py-2.5 text-center text-sm font-semibold backdrop-blur-md md:bottom-24 md:rounded-full md:whitespace-nowrap">
          {/* 폰은 스크롤이 막혀 있어서 버튼 안내, PC는 스크롤 안내 */}
          <span className="pointer-coarse:hidden">
            스크롤해서 8층부터 내려가 보세요. 화면을 끌면 둘러볼 수 있어요
          </span>
          <span className="hidden pointer-coarse:inline">
            아래 › 버튼으로 8층부터 내려가 보세요. 화면을 끌면 둘러볼 수 있어요
          </span>
        </p>
      </section>

      {/* 1~3. 층마다 한 화면 (스크롤 자리만 잡는다. 층 설명은 위의 층 주석) */}
      {LIT_FLOORS.map((f) => (
        <section
          key={f.id}
          id={`floor-${f.id}`}
          data-stop
          aria-label={f.name}
          className="pointer-events-none relative h-svh snap-start snap-always"
        />
      ))}

      {/* 4. 안내: 층 주석처럼 상자 없이 왼쪽에 글을 세운다. 오른쪽에는 멀리서 본 학교가 보인다 */}
      <section
        data-stop
        className="relative flex min-h-svh snap-start snap-always items-end p-6 pb-28 md:items-center md:p-16 md:pb-28"
      >
        {/* 글 뒤만 옅게 어둡게: 폰은 아래에서 위로, PC는 왼쪽에서 오른쪽으로 걷힌다 */}
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0 bg-linear-to-t from-[#050912]/90 via-[#050912]/55 to-transparent md:bg-linear-to-r md:from-[#050912]/85 md:via-[#050912]/45"
        />
        {/* 폰은 페이지 스크롤을 막아 두었으니, 글이 화면보다 길면 이 상자 안에서만 손가락으로 스크롤한다.
            아래 끝을 흐리게 해 더 있다는 걸 보이고, 마지막 줄은 아래 여백만큼 올라와 흐림을 벗어난다 */}
        <div className="relative w-full max-w-xl [text-shadow:0_1px_14px_rgba(4,8,16,0.9)] md:max-w-3xl pointer-coarse:max-h-[calc(100svh-8.5rem)] pointer-coarse:touch-pan-y pointer-coarse:overflow-y-auto pointer-coarse:overscroll-contain pointer-coarse:[mask-image:linear-gradient(to_bottom,black_calc(100%-2.5rem),transparent)] pointer-coarse:pb-8">
          <h2 className="font-serif text-4xl font-bold tracking-[0.06em] md:text-6xl">
            BLUE HOUR
          </h2>
          <p className="mt-2 font-serif text-white/80 md:mt-3 md:text-2xl">
            해가 뜨기 전에, 교수님과 함께 탈출하라
          </p>

          {/* 시연 영상과 시뮬레이터: 같은 모양의 큰 버튼 두 개, 옆에 한 줄 설명 */}
          <ul className="mt-8 flex flex-col gap-5 md:mt-7 md:gap-4">
            <li className="flex flex-col gap-2 md:flex-row md:items-center md:gap-6">
              <a href={VIDEO_URL} className={GUIDE_BUTTON}>
                <svg
                  aria-hidden
                  viewBox="0 0 24 24"
                  className="size-5 md:size-6"
                  fill="currentColor"
                >
                  <path d="M7 4.5v15l13-7.5z" />
                </svg>
                시연 영상 보기
              </a>
              <p className="text-sm text-white/75 md:text-lg">
                메뉴부터 엔딩까지 한 판, 약 6분
              </p>
            </li>
            <li className="flex flex-col gap-2 md:flex-row md:items-center md:gap-6">
              <a href={RAYCAST_URL} className={GUIDE_BUTTON}>
                {/* 한 점에서 부채꼴로 뻗는 광선 (레이캐스팅) */}
                <svg
                  aria-hidden
                  viewBox="0 0 24 24"
                  className="size-5 md:size-6"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth={2}
                  strokeLinecap="round"
                >
                  <circle cx="4" cy="12" r="2" fill="currentColor" />
                  <path d="M6 12h15M6 11l13-6M6 13l13 6" />
                </svg>
                레이캐스팅 시뮬레이터
              </a>
              <p className="text-sm leading-relaxed text-white/75 md:text-lg">
                게임 화면을 그리는 원리를 한 걸음씩 직접 움직여 볼 수 있어요.{' '}
                <span className="text-white/50">
                  설명용 시뮬레이터 (AI 제작)
                </span>
              </p>
            </li>
          </ul>

          <div className="mt-8 border-t border-white/15 pt-5 md:mt-6 md:pt-5">
            <h3 className="font-serif text-lg font-bold md:text-2xl">
              PC에서 해 보기
            </h3>
            <GameDownloads />
            <dl className="mt-3 flex flex-wrap gap-x-6 gap-y-2 text-sm text-white/80 [text-shadow:none] md:mt-3 md:gap-x-8 md:text-lg">
              <div className="flex items-center gap-2">
                <dt>
                  <Keys keys={['W', 'A', 'S', 'D']} />
                </dt>
                <dd>걷기</dd>
              </div>
              <div className="flex items-center gap-2">
                <dt>
                  <Keys keys={['←', '→']} />
                </dt>
                <dd>돌아보기</dd>
              </div>
              <div className="flex items-center gap-2">
                <dt>
                  <Keys keys={['E']} />
                </dt>
                <dd>줍기, 문 열기, 단서 보기</dd>
              </div>
              <div className="flex items-center gap-2">
                <dt>
                  <Keys keys={['ESC']} />
                </dt>
                <dd>일시정지</dd>
              </div>
            </dl>
          </div>

          {/* 만든 사람은 맨 아래 작게 */}
          <p className="mt-8 text-sm leading-relaxed text-white/60 md:mt-5 md:text-base">
            <span className="font-semibold text-white/85">8조 수도(sudo)</span>{' '}
            변지환, 권량현, 김민지. Java Swing과 레이캐스팅으로 만든 자바 팀
            프로젝트예요.{' '}
            <a
              href={REPO_URL}
              className="text-[#9FD4E8] underline-offset-4 hover:underline"
            >
              GitHub 저장소
            </a>
          </p>
        </div>
      </section>

      <Hud stop={stop} />

      {/* 로딩 화면: 3D가 처음 그려질 때까지 */}
      <Loading ready={ready} />
    </main>
  );
}

export default App;

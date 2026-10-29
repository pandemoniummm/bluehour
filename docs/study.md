# 개념과 구현 기법

엔진 담당(지환)이 따로 공부할 때 보는 목차다. 개념마다 **무엇인지, 어떻게 구현하는지, 샘플 코드 어디인지, 검색할 키워드**를 적었다. 설명은 짧게 두고 자세한 건 검색해서 직접 채운다.

- 샘플 코드는 [claude-samples/](../claude-samples/README.md)에 있다. 프로젝트 코드가 아니라 참고용이다.
- `자습(+@)`은 [scope.md](scope.md)의 자습 3개 항목이다. 나머지가 실제 수업 범위에 들어가는지는 진도를 보며 확인한다.
- 검색할 때는 아래 키워드를 영어 그대로 쓰는 게 자료가 많다. 가장 유명한 입문 자료는 Lode Vandevenne의 "Raycasting" 튜토리얼 (lodev.org)이다.

## 전체 흐름

한 프레임에 일어나는 일이다. 모든 개념이 이 순서 안 어딘가에 들어간다.

1. **입력:** 키와 마우스 상태를 기록만 한다
2. **update(dt):** 기록된 입력으로 위치, 방향, 충돌, 문, 아이템을 갱신한다
3. **render:** 갱신된 상태를 읽어서 그린다. 상태는 바꾸지 않는다
4. **repaint:** 내부 화면을 창 크기로 늘려서 표시한다

로직(2)과 렌더링(3)을 나누는 게 이 구조의 핵심이다. 같은 `Floor`를 2D 디버그 화면과 1인칭 화면이 둘 다 쓰는 이유다.

## 1. 게임 루프와 입력

| 개념 | 한 줄 | 구현 기법 | 코드 | 검색어 |
| --- | --- | --- | --- | --- |
| 게임 루프 | 일정 간격으로 update와 그리기를 반복 | `javax.swing.Timer` 16ms 간격 (약 60프레임). Timer는 이벤트 스레드에서 돌아서 상태 변경과 그리기가 동시에 일어나지 않음 | `RaycastView.start` | game loop, Swing Timer, event dispatch thread |
| dt (델타 타임) | 이전 프레임 이후 지난 시간(초) | `이동량 = 속도 × dt`. 프레임이 떨어져도 같은 속도로 움직임 | `update` | delta time, frame independent movement |
| 키 상태 배열 | 눌렀는지를 기록해두고 update에서 처리 | `keyPressed`에서 true, `keyReleased`에서 false. 이동은 이벤트가 아니라 update에서 | `keys`, `setKey` | key state array, key repeat delay |
| 대각선 속도 | 앞+옆을 동시에 누르면 빨라지는 문제 | 이동 벡터 길이를 1로 맞춤 (`mx / len`) | `update` | normalize vector |

## 2. 맵과 로직

| 개념 | 한 줄 | 구현 기법 | 코드 | 검색어 |
| --- | --- | --- | --- | --- |
| 맵 파일 | 텍스트 한 줄이 y, 한 글자가 x | 글자를 `Tile` 열거형으로 바꿔 2차원 배열에 저장 | `MapLoader.parse` | tile map, 2D array |
| 위치 목록 | `S`, `M`, `?`는 칸 종류가 아니라 "시작할 때 뭐가 있나" | 칸은 빈 칸으로 두고 위치만 따로 리스트에 보관 | `parse`의 `switch` | |
| 리소스 읽기 | exe로 묶어도 동작하는 파일 읽기 | `getResourceAsStream` (`new File`은 쓰지 않음) | `MapLoader.load` | getResourceAsStream, classpath resource |
| 맵 밖 처리 | 범위 검사를 한 곳에만 | 범위 밖 좌표는 벽으로 돌려줌 | `Floor.tileAt` | bounds check |
| 충돌 판정 | 어디로 걸을 수 있나 | `isWalkable`. 렌더러가 아니라 `Floor`가 판정 | `Floor.isWalkable` | collision detection grid |
| 벽 미끄러짐 | 벽에 비스듬히 부딪혀도 멈추지 않음 | x와 y를 따로 검사. 막힌 축만 멈춤. `RADIUS`로 벽에서 떨어짐 | `moveWithCollision` | axis separated collision, wall sliding |
| 상태 유지 | 층을 오가도 열어둔 문, 주운 아이템이 그대로 | `Floor`가 `Set<Cell>`로 상태를 들고 있음 | `openDoors`, `items` | |
| `record Cell` | 좌표 한 쌍. 같은 좌표면 같은 값 | `equals`, `hashCode`가 자동이라 `Set`에 바로 넣을 수 있음 | `Cell` | Java record |
| 시드 랜덤 | 같은 시드면 같은 결과 | 후보 목록을 `Collections.shuffle(list, new Random(seed))`로 섞고 앞에서 n개 | `placeItems` | seeded random, shuffle |
| 진행 잠금 | 엘리베이터는 열린 층에만 섬 | `Building`이 열린 층 번호의 `Set`을 가짐 | `Building.canGoTo` | |

## 3. 레이캐스팅 렌더링 (자습 1)

| 개념 | 한 줄 | 구현 기법 | 코드 | 검색어 |
| --- | --- | --- | --- | --- |
| 카메라 | 위치 + 바라보는 방향 + 카메라 평면 | 위치 `(px, py)`는 실수. 방향 `dir`은 길이 1. 평면 `plane`은 방향에 수직인 벡터 | 필드 | camera plane, direction vector |
| 시야각 (FOV) | 한 번에 보이는 각도 | `plane` 길이 ÷ `dir` 길이 = tan(FOV÷2). 0.66이면 약 66도 | `planeY = 0.66` | field of view, tan |
| 광선 방향 | 화면 세로줄마다 방향이 다름 | `cameraX`는 왼쪽 끝 -1, 가운데 0, 오른쪽 끝 +1. 광선 = `dir + plane × cameraX` | `renderWorld` | ray direction per column |
| DDA | 광선을 따라 격자를 한 칸씩 건너감 | `sideX`는 다음 세로선까지 거리, `deltaX`는 세로선 간격. 더 가까운 쪽을 먼저 넘고, 걸을 수 없는 칸에서 멈춤 | `castRay` | DDA algorithm, digital differential analyzer |
| 수직 거리 | 벽까지의 거리를 광선 길이가 아니라 평면 기준으로 | `dist = sideX - deltaX` (또는 Y). 광선 길이를 쓰면 화면 가장자리 벽이 휘는 어안 왜곡이 생김 | `castRay` 끝 | fisheye correction, perpendicular wall distance |
| 벽 높이 | 가까우면 크고 멀면 작게 | `높이 = H / dist` | `renderWorld` | wall height projection |
| 면 방향 구분 | 가로 벽과 세로 벽을 다른 밝기로 | `ySide` 값으로 밝기 0.7 | `shade` | side shading |
| 거리 음영과 안개 | 멀수록 안개색에 섞임 | 검은색으로 어둡히지 않고 안개색(`FOG`)과 섞어서 지평선과 이어 붙임 | `shade`, `mix` | distance fog, linear interpolation |
| 회전 | 방향과 평면을 같은 각도로 돌림 | 회전 행렬 (cos, sin) | `rotate` | rotation matrix 2D |
| 내부 해상도 | 작게 그리고 늘려서 표시 | 640×360 `BufferedImage`에 그린 뒤 2배로 `drawImage`. 광선 수가 가로 픽셀 수라 성능 문제를 줄임 | `frame`, `SCALE` | render at low resolution, BufferedImage |

## 4. 마우스 시점

| 개념 | 한 줄 | 구현 기법 | 코드 | 검색어 |
| --- | --- | --- | --- | --- |
| 중앙 되돌리기 | 화면 끝에 닿아도 계속 돌 수 있게 | `java.awt.Robot.mouseMove`로 매번 커서를 화면 중앙으로. 중앙에서 움직인 만큼만 회전량으로 씀 | `onMouseMoved` | Robot mouseMove, mouse look Java |
| 이벤트는 모으기만 | 회전은 update에서 한 번만 | 이벤트에서는 `pendingMouseDx`에 누적하고, update에서 사용 후 0으로 | `update` | |
| 마우스는 dt를 안 곱함 | 움직인 거리 자체가 회전량 | 키는 "누른 시간 × 속도", 마우스는 "움직인 거리 × 감도" | `update` | |
| 커서 숨기기 | 투명 커서 | `createCustomCursor`로 1×1 투명 이미지 | `blankCursor` | custom cursor transparent |
| 풀기 | 안 풀면 커서가 창에 갇힘 | ESC와 포커스 상실(`focusLost`)에서 해제 | `releaseMouse` | focus listener |
| 화면 배율 | 125%, 150%에서 좌표가 어긋남 | 중앙 좌표를 매번 `getLocationOnScreen`으로 구함 | `screenCenter` | HiDPI scaling Java |
| 감도 | 마우스 1픽셀당 회전량 | 상수 `MOUSE_SENSITIVITY`. 설정 화면의 값으로 대체할 곳. `Preferences`로 저장 | 상수 | java.util.prefs.Preferences |

Java에는 마우스 원시 입력(Raw Input)이 없어서 중앙 되돌리기가 사실상 유일한 방법이다.

## 5. 연출 기법

| 개념 | 한 줄 | 구현 기법 | 코드 | 검색어 |
| --- | --- | --- | --- | --- |
| 위아래 보기 | 위를 보는 게 아니라 그림을 밀기 | 지평선 `horizon = H/2 + pitch`. 벽의 가운데를 지평선에 맞춤. 많이 밀면 벽이 떠 보여서 `MAX_PITCH`로 제한 | `renderWorld` | y-shearing, fake pitch raycasting |
| 헤드밥 | 걸을 때 화면이 살짝 출렁임 | `|sin(위상)|` × 높이 × `bobAmount`. `bobAmount`는 걷기 시작과 멈춤에서 부드럽게 변함 | `update`, `renderWorld` | head bob, lerp |
| 바닥·천장 그라데이션 | 텍스처 없이 깊이감 | `GradientPaint`로 지평선은 안개색, 가장자리는 밝게 | `renderWorld` | GradientPaint |
| 조준점 | 화면 중앙 표시 | 중앙 광선이 나중에 문 열기·조사 판정이 됨 | `drawMinimap` | crosshair |

한계도 알아둔다: **바닥 텍스처 없음, 모든 벽이 같은 높이, 점프와 계단 없음.** 이건 레이캐스팅의 구조적 한계라, 우리 게임에서는 설계로 피한다 ([stage.md](stage.md)).

## 6. 앞으로 만들 것

| 개념 | 한 줄 | 구현 기법 | 검색어 |
| --- | --- | --- | --- |
| 빌보드 스프라이트 (자습 2) | 항상 플레이어를 향해 서 있는 평면 그림. 로봇, 아이템 | 상대 위치를 카메라 좌표(`dir`, `plane`)로 바꾸고, 깊이로 크기를 정하고, 화면 x를 구해 그림 | sprite casting, billboard sprite, camera transform inverse matrix |
| z-buffer | 벽 뒤에 가려진 스프라이트를 숨김 | 세로줄마다 벽 거리를 배열에 저장. 스프라이트가 그 줄의 벽보다 멀면 그리지 않음 | z-buffer, depth buffer per column |
| 스프라이트 정렬 | 멀리 있는 것부터 그려야 함 | 거리 내림차순 정렬 후 그림 | painter's algorithm |
| 효과음 (자습 3) | WAV 재생 | `javax.sound.sampled.Clip`. 연속 재생은 `setFramePosition(0)`이나 새 Clip. 볼륨은 `FloatControl` | Java Clip, FloatControl MASTER_GAIN |
| 거리별 볼륨 | 빨간 로봇이 가까울수록 큼 | 거리로 볼륨 계산해 `FloatControl`에 적용 | distance attenuation |
| 이펙트 | 피격 번쩍임, 페이드 등 | `Effect` 인터페이스 (`update`, `isDone`, `draw`) 목록 관리 | |
| 장면 트리거 | 특정 칸에 들어가면 연출이 한 번 실행됨 | 칸 좌표로 트리거 목록을 두고 한 번 실행 후 표시 | trigger system, event zone |

## 7. 샘플 코드 읽는 순서

1. `MapSample.java`: `Cell`, `Tile`, `MapLoader.parse`, `Floor`
2. `RaycastSample.java`: `update`와 `moveWithCollision` (이동)
3. `castRay` (DDA)
4. `renderWorld`와 `shade` (벽 그리기)
5. `onMouseMoved`, `captureMouse`, `releaseMouse` (마우스)

## 8. 직접 바꿔보며 확인하기

읽기만 하면 설명이 안 나온다. 값 하나를 바꾸고 화면이 어떻게 달라지는지 보고, 왜 그런지 말로 해본다.

| 바꿀 곳 | 확인할 것 |
| --- | --- |
| `planeY` 0.66 → 1.5 / 0.3 | 시야각이 넓어지고 좁아짐. 벽이 왜 늘어나는지 |
| `castRay` 끝의 수직 거리를 광선 길이로 바꿈 | 어안 왜곡이 어떻게 생기는지 |
| `MAX_PITCH` 0.1 / 0.5 | 위아래 제한이 왜 필요한지 |
| `W`를 160으로 줄임 | 광선 수와 화면 거칠기의 관계 |
| `update`의 `dt`를 빼고 상수로 | 컴퓨터마다 속도가 달라지는 이유 |
| `shade`의 `9.0` | 안개 시작 거리와 분위기 |

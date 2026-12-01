# 개념과 구현 기법

엔진 담당(지환)이 따로 공부할 때 보는 목차다. 개념마다 **무엇인지, 어떻게 구현하는지, 샘플 코드 어디인지, 검색할 키워드**를 적었다. 설명은 짧게 두고 자세한 건 검색해서 직접 채운다.

- 샘플 코드는 [claude-samples/](../../claude-samples/README.md)에 있다. 프로젝트 코드가 아니라 참고용이다.
- 수업 범위인지는 아래 "수업 범위 점검" 표를 기준으로 한다. 자습(+@)의 큰 기술은 [scope.md](scope.md)에 있다.
- 검색할 때는 아래 키워드를 영어 그대로 쓰는 게 자료가 많다. 가장 유명한 입문 자료는 Lode Vandevenne의 "Raycasting" 튜토리얼이다 (아래 3번에 주소).

## 수업 범위 점검

새 기능을 넣기 전에 먼저 보는 표다 ([scope.md](scope.md)의 "새 기능을 넣기 전 검토 순서"). 근거는 두 가지다.

- **교재** 《명품 자바 에센셜》 (1~14장). 목차, 찾아보기(570~574쪽), 필요한 본문 쪽을 직접 확인했다. 표의 쪽수는 책 쪽수다. 1학기 객체지향언어에서 앞 장(대략 1~6장)을, 2학기 실습에서 뒷 장을 다룬 것으로 본다. 어느 장을 어느 학기에 배웠는지는 지환이 확정한다.
  - 찾아보기에 없으면 "교재 밖"으로 본다. 다만 찾아보기에 없어도 본문에 나오는 경우가 있다 (예: `setFocusable`은 찾아보기에 없지만 370쪽 본문에 있다)
- **2학기 수업 예제 코드** (7~10장, 12장 폴더)에서 해당 기능을 찾았는지.

교재에 없다고 안 배운 것은 아니고, 있다고 수업에서 다룬 것도 아니다. 마지막 판정은 지환이 한다. 새로 쓰려는 기능이 표에 없으면 교재 찾아보기부터 보고 "수업", "허용"(한두 줄짜리 작은 문법·API), "자습", "쓰지 않음" 중 하나로 넣는다. 자습 중 큰 기술(레이캐스팅, 스프라이트, 사운드처럼 한 부분을 통째로 맡는 것)만 [scope.md](scope.md)와 [CLAUDE.md](../../CLAUDE.md)의 자습 항목에 반영한다.

### 교재 범위 안 (수업으로 본다)

| 기능 | 교재 | 예제 | 우리 쓰임 |
| --- | --- | --- | --- |
| 2차원 배열 | 3.4 | | 맵 `Tile[][]` |
| 예외 처리 | 3.6 | | 맵 파일 읽기 오류 |
| 클래스, 생성자, 객체 배열 | 4장 | | 전체 |
| 접근 지정자, `static`, `final` | 4.7~4.9 | | 상수, 캡슐화 |
| 상속, 오버라이딩 | 5.1~5.6 | | `Character`, `Robot` 하위 클래스 |
| **추상 클래스** | **5.7** | | `Character`, `Robot` (1학기에 다뤘을 가능성이 높음) |
| 인터페이스 | 5.8 | 있음 | `Renderer`, `Effect`, `Persona` |
| `instanceof` (고전 형태) | 5.5 | | 이벤트 종류 구분. 형변환을 따로 쓴다 |
| 패키지 | 6.1~6.2 | | `bluehour.engine` 등 |
| `Object` 클래스 (`equals`, `hashCode`) | 6.5 | | `Cell`을 `Set`에 넣을 때 직접 구현 |
| `Math` 클래스 | 6.9 | | `sin`, `cos`, `sqrt`, `toRadians` (렌더러 회전, `ui/Clue` 종이 가장자리 일렁임·기울기) |
| 컬렉션 (`ArrayList`, `HashMap`, `HashSet`, `Set`)과 제네릭 | 7장 (287, 298, 306쪽) | 있음 | 이벤트 목록, 로봇 목록, 대본 ID → 문장 표(`Script`의 `HashMap`) |
| `Math.random()`, `java.util.Random` | 6.9 (272쪽. `Random`은 "잠깐!"에 소개) | | 아이템 배치 |
| 스윙 기본, 배치 관리자 | 8장 | | 창, 패널 구성 |
| `CardLayout` (개념) | 8.4 (335쪽. 4가지 대표 배치관리자로 개념과 그림만, 따로 절·예제 없음) | | 메뉴 → 게임 → 엔딩 화면 전환. `add`, `show` 같은 쓰는 법은 교재에 없어서 쓸 때 설명을 붙인다 |
| 배치관리자 없는 컨테이너 (`setLayout(null)`, `setBounds`) | 8.8 (343~344쪽) | | `ui` 화면들 (`Menu`, `Pause`, `Settings`) |
| 이벤트, 어댑터, 키·마우스 리스너, 익명 클래스 | 9장 (익명 클래스 364쪽, 어댑터 367쪽) | 있음 | 키 상태 배열, 마우스 시점. 찾아보기에는 `MouseAdapter`만 있고 `KeyAdapter`는 없지만 같은 원리 |
| 포커스 (`setFocusable(true)`, `requestFocus()`) | 9.5 (370쪽. 키 입력을 받으려면 두 줄 다 필요하다는 설명) | | `GamePanel` (`requestFocusInWindow`는 같은 일을 하는 변형). 화면 전환 뒤 키가 안 먹을 때 |
| 스윙 컴포넌트, 메뉴, 팝업 다이얼로그 (`JOptionPane`) | 10장 (`JOptionPane` 421~423쪽) | | 설정 화면, 메뉴바. 단서 팝업은 `JOptionPane` 대신 게임 화면 위에 겹쳐 그렸다 (열려 있는 동안 이동을 막고, 단서마다 모양을 바꾸려고) |
| `Graphics`, 도형, 이미지 그리기(`drawImage`), `repaint()` | 11장 (이미지 451~453쪽) | 있음 (`paintComponent`) | 렌더링, 미니맵, 메뉴 배경 그림 |
| `Thread` | 12장 | 있음 | 게임 루프는 `javax.swing.Timer`로 했다 (아래 자습 표). `Runnable`(12장의 스레드 작업 인터페이스)은 `GameWindow`가 `GamePanel`에 "엔딩 때 할 일"을 넘기는 데 쓴다 |
| 입출력 스트림, `File` | 13장 | | 맵 파일 읽기의 기본 개념 |

### 교재 밖, 쓰지 않는다

교재에 없고, 교재 방식으로 충분해서 프로젝트 코드에는 쓰지 않는 것이다.

| 기능 | 교재 | 대신 쓰는 것 |
| --- | --- | --- |
| `enum` | 찾아보기에 없음 | 문자·정수 상수 (`Floor`의 `WALL = '#'`처럼) |
| `JDialog` | 325쪽에 스윙 컨테이너 이름으로만 나옴 | `JOptionPane` (10.11), 또는 화면 위에 `JPanel`을 겹쳐 그리기 |
| 값을 돌려주는 `switch` 식, 텍스트 블록, **`instanceof` 패턴** (`e instanceof ClueFound c`) | 없음 (샘플 코드가 쓴 최신 문법). `switch`는 `case 값:` + `break`만 나옴 (81쪽) | `if`-`else`, 문자열 `+`, 고전 `instanceof` + 형변환. **프로젝트 코드에서는 이걸로 다시 짠다** |

아직 교재에서 확인하지 않은 것: `Collections.shuffle` (쓰게 되면 7장 본문에서 확인)

### 허용 (교재 밖이지만 작아서 그대로 쓴다)

교재에 없지만 한두 줄짜리이고, 쓰는 이유를 설명할 수 있어서 대안으로 바꾸지 않기로 한 것이다. 새로 넣을 때도 이 정도 크기만 여기에 둔다.

| 기능 | 쓰는 곳 | 쓰는 이유 | 교재 방식 대안 |
| --- | --- | --- | --- |
| 람다식 (`e -> tick()`, `() -> ...`) | `GamePanel`의 `Timer`, `GameWindow`의 버튼 연결과 엔딩 일거리(`Runnable`) | 메서드 하나짜리 인터페이스를 짧게 쓴다. 받는 쪽 타입(`ActionListener`, `Runnable`)을 보고 컴파일러가 람다의 정체를 정한다. 메서드가 여러 개인 리스너는 익명 클래스로 쓴다 | 익명 클래스 (9장) |
| 화살표 `switch` (`case 값 ->`) | `InputState.setKey` | `break`를 빠뜨려 아래 case까지 실행되는 실수가 없다. 값을 돌려주는 `switch` 식은 쓰지 않는다 | `case 값:` + `break` |
| try-with-resources (`try (...)`) | `Floor.load`, `Script.load` | 읽는 도중 예외가 나도 파일이 반드시 닫힌다 | `finally`에서 `close()` (3.6) |
| `System.nanoTime()` | `GamePanel` 게임 루프 | 경과 시간을 재는 스톱워치. 컴퓨터 시계를 바꿔도 튀지 않고, 밀리초보다 정밀하다 | `System.currentTimeMillis()` |
| 숫자 사이 `_` (`1_000_000_000`) | `GamePanel` | 자릿수를 읽기 쉽게 표시만 한다. 값은 같다 | `1000000000` |
| `enableInputMethods(false)` | `GamePanel` | 한글 입력기가 켜져 있어도 원래 키 코드가 오게 한다 | 없음 (빼면 한글 모드에서 키가 안 먹을 수 있음) |
| `StandardCharsets.UTF_8` | `Floor.load`, `Script.load` | 인코딩 이름 오타를 컴파일러가 잡는다. 한글 리소스 파일이 깨지지 않게 한다 | 문자열 `"UTF-8"` (13장) |
| `FocusAdapter` | `GamePanel` | 다른 창으로 가면 모든 키를 뗀 것으로 처리한다 (계속 걷는 버그 방지). 어댑터 원리는 9.4와 같다 | `FocusListener`를 직접 구현 |
| `Graphics2D`, `GradientPaint`, `RenderingHints`, `rotate`·`getTransform`·`setTransform` | `ui/Menu` 배경, `ui/Clue` 단서 팝업 | `Graphics`를 확장판으로 바꿔 그라데이션, 안티앨리어싱, 기울여 그리기만 쓴다. `Menu`에서 쓰는 줄은 네 줄이고 PR #25 설명에 한 줄씩 적었다. `Clue`는 종이를 살짝 기울였다가(`rotate`) 원래대로 되돌린다(`setTransform`) | 기본 `Graphics`의 `fillRect` (그라데이션 포기), 글자는 가장자리가 각진 채로 |
| `FontMetrics` (`stringWidth`, `getHeight`, `getAscent`) (교재 쪽수 확인 전) | `ui/Clue` 단서 팝업·화면 아래 안내, `ui/Exit` 제목 | 지금 글꼴로 글자가 몇 픽셀인지 잰다. 단서 문장을 상자 폭에 맞게 줄바꿈하고, 글자를 가운데·오른쪽에 맞춘다 | 글자 수로 어림잡기 (한글·영어 폭이 달라서 어긋남) |
| `Dimension`, `setPreferredSize`, `pack()` (교재 쪽수 확인 전) | `GameWindow`, `UiPreview` | 창 **안쪽**을 정확히 1280×720으로 만든다. `setSize`는 제목 표시줄·테두리까지 포함한 크기라 안쪽이 작아져 화면이 찌그러졌다 | `setSize(1280, 720)` (안쪽이 약 1264×681) |
| `String`의 `indexOf`, `substring`, `startsWith`, `isEmpty` (교재 쪽수 확인 전) | `Script` | `ID=문장`을 첫 `=` 기준으로 자른다. `split("=")`은 문장 안의 `=`까지 잘라서 쓰지 않는다 | 없음 |
| `Font.createFont`, `deriveFont` (교재 쪽수 확인 전) | `ui/Clue` | 리소스의 글꼴 파일(`.ttf`, `.otf`)을 읽어 크기만 바꿔 쓴다. 자바 기본 이름 `SansSerif`는 PC 글꼴로 대신 그려서 한글이 깨질 수 있다 ([위키](../wiki/java-code.md)) | `new Font("SansSerif", ...)` (한글 깨질 수 있음) |
| `Polygon`, `fillPolygon` (교재 쪽수 확인 전) | `ui/Clue` 찢어진 종이 | 점 여러 개를 이어 삐뚤빼뚤한 가장자리를 그린다 | `fillRect` (반듯한 종이) |
| `JSlider`, `ChangeListener` | `ui/Settings` | 음량·감도를 끌어서 고른다. 쓰는 법이 `JButton` + 리스너(10장)와 같다 | `JComboBox`로 단계 고르기 (10.9) |
| `record` (Java 16+) | `ui/EndingArt`의 `Palette` | 값만 담는 클래스를 한 줄로 만든다. 괄호 안 값이 전부 `final` 필드가 되고, 그 값을 다 받는 생성자와 `p.skyTop()` 같은 꺼내는 메서드가 자동으로 생긴다. 만든 뒤에는 값을 못 바꿔서 정해 둔 색 묶음에 맞다. 값이 25개라 손으로 쓰면 길고 틀리기 쉽다 | 일반 클래스 (`final` 필드 + 생성자 + 꺼내는 메서드) |

### 자습 (수업 밖)

| 기능 | 이유 |
| --- | --- |
| 레이캐스팅, 빌보드 스프라이트 | 교재에 없음 |
| `javax.sound.sampled.Clip` | 교재에 없음 |
| `javax.swing.Timer` | 교재에 없음 (12장은 `Thread`, `sleep`, 동기화뿐). 게임 루프에 쓴다. `Thread`(12장)로 루프를 돌리면 로직 갱신과 화면 그리기가 다른 스레드에서 같은 데이터를 동시에 건드린다. `Timer`는 화면 그리는 스레드에서 실행돼서 이 문제가 없다 |
| `BufferedImage` | 찾아보기에 없음. 11.4는 이미지 그리기만. 내부 해상도로 그린 뒤 늘리는 방식은 레이캐스팅 자습에 포함해서 센다 |
| `getResourceAsStream` | 찾아보기에 없음. 13장은 `File`, `FileReader` 방식. 우리는 exe 배포 때문에 리소스 방식이 필요하다 ([README.md](../../README.md)). 스트림 읽기 개념은 13장 |
| `java.awt.Robot`, `java.util.prefs` | 마우스 시점과 감도 저장 (레이캐스팅 자습의 일부로 센다) |
| JUnit (`@Test`, `assertTrue`) | 교재에 없음. 맵 파일이 깨지지 않았는지 `./gradlew test`로 확인하는 데만 쓴다 (`FloorTest`). 게임 코드에는 들어가지 않는다 |

네트워크(14장)는 멀티플레이를 하지 않아서 쓰지 않는다.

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

참고: Lode Vandevenne의 레이캐스팅 튜토리얼 <https://lodev.org/cgtutor/raycasting.html>. `RaycastRenderer`의 DDA 방법과 변수 이름(`deltaDist`, `sideDist`, `perpWallDist`, 튜토리얼의 `side` = 우리 `hitVerticalLine`)을 여기서 따왔다. 코드는 그대로 복사하지 않고 직접 다시 썼다.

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
| 내부 해상도 | 작게 그리고 늘려서 표시 | 처음에는 640×360에 그려 2배로 `drawImage`했다. 늘리면 비스듬한 벽 윗선의 계단이 커 보여서 지금은 창과 같은 1280×720으로 그린다. 광선 수가 가로 픽셀 수라 느리면 다시 줄인다 | `frame`, `SCALE` | render at low resolution, BufferedImage |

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

한계도 알아둔다: **바닥 텍스처 없음, 모든 벽이 같은 높이, 점프와 계단 없음.** 이건 레이캐스팅의 구조적 한계라, 우리 게임에서는 설계로 피한다 ([stage.md](../game/stage.md)).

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

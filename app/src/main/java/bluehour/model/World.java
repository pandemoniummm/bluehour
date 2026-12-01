package bluehour.model;

import bluehour.engine.InputState;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 게임 상태를 한 곳에 모음. 지금은 층 목록과 지금 층, 플레이어, 이벤트 목록.
 * 렌더러와 화면은 getter로 읽기만 하고, 상태는 World(로직)만 바꾼다 (docs/dev/design.md 2번).
 * 팀원 코드가 붙는 자리: 퍼즐·로봇 같은 로직은 여기서 상태를 바꾸고, 화면에 알릴 일은 addEvent로 남긴다.
 */
public class World {
    // #region 상수
    private static final double CELL_CENTER = 0.5; // 칸 번호 -> 칸 한가운데 좌표

    private static final double TURN_SPEED = 2.0; // 키보드 회전 속도, 초당 라디안(약 115도)

    // 층 맵 파일 경로. 배열 순서가 곧 진행 순서다 (엘리베이터를 탈 때마다 다음 칸으로).
    // 층을 추가하면 가는 순서대로 여기에 넣는다
    private static final String[] FLOOR_PATHS = {
        "/maps/1f.txt", "/maps/8f.txt", "/maps/3f.txt", "/maps/b1.txt"
    };
    // 층별 단서 ID 표. CLUE_IDS[층 번호][칸 숫자 - 1]로 꺼낸다 (칸 숫자는 1부터, 배열은 0부터).
    // 줄 순서는 FLOOR_PATHS와 같다. 줄마다 길이가 달라도 된다(3층은 단서 두 개).
    // 코드에는 ID만 쓰고 문장은 대본 리소스에 있다 (design.md 2번 원칙 4)
    private static final String[][] CLUE_IDS = {
        {"N_PROLOGUE_REQUEST"}, // 1층
        {"N_8F_NOTE", "N_8F_GUARD_LOG", "N_8F_TERMINAL"}, // 8층
        {"N_3F_BOARD", "N_3F_MANUAL"}, // 3층 (단서 두 개)
        {"N_B1_ORDER", "N_B1_INCIDENT", "N_B1_DRIVE"}, // 지하
    };

    // 디버그용 시작 층 (0 = 1층, 1 = 8층, 2 = 3층, 3 = 지하). 녹화 전에 꼭 0으로 돌린다
    private static final int DEBUG_START_FLOOR = 0;

    // 카드키를 대고 나서 잠긴 문이 실제로 열리기까지 걸리는 시간(초). 그동안 화면은 카드키 삑삑 소리를 낸다
    private static final double UNLOCK_DELAY = 0.65;

    private static final double DEFAULT_TURN_SENSITIVITY = 1.0; // 감도 보통 = 배율 1
    // #endregion

    // #region 게임 상태
    // 층 전부(0 = 1층, 1 = 8층, 2 = 3층, 3 = 지하). 처음에 다 읽어 두고, 배열 자체는 바뀌지 않아서 final
    private final Floor[] floors;
    // 지금 있는 층이 floors의 몇 번째인지 (처음 0 = 1층). 엘리베이터를 타면 1씩 늘어난다
    private int floorIndex;
    // final이 아닌 이유: 층을 옮길 때 새 층의 시작 칸에 플레이어를 새로 세운다
    private Player player;
    // 변수 타입은 List(약속), 실제 객체는 ArrayList(구현). 받는 쪽은 어떤 목록인지 몰라도 된다
    private final List<GameEvent> events = new ArrayList<>();
    // 지난 프레임에 E가 눌려 있었는지. "누른 순간 한 번"을 판정할 때 쓴다 (처음엔 false)
    private boolean wasInteract;
    // 지금 보고 있는 단서 ID. 없으면 null(처음엔 자동으로 null).
    // null이 아니면 update가 이동을 막는다. 화면은 이걸 읽어 단서 상자를 그린다
    private String openClueId;
    private int keycards; // 갖고 있는 카드키 수, 초기값 0, 잠긴 문을 열 때 하나씩 쓴다.
    // 지금까지 연 문 수 (일반 문 + 잠긴 문), 그중 카드키로 연 잠긴 문 수.
    // 화면이 지난 프레임 값과 비교해서 "방금 열렸다"를 알고 소리를 낸다 (로직은 소리를 모른다)
    private int doorsOpened;
    private int doorsUnlocked;
    // 열리기를 기다리는 잠긴 문. unlockFloor가 null이면 기다리는 문이 없다.
    // Thread.sleep으로 기다리면 게임 전체(그리기, 키 입력)가 멈춰서, 남은 시간을 update마다 dt만큼 줄인다
    private Floor unlockFloor;
    private int unlockX;
    private int unlockY;
    private double unlockTimeLeft;

    // #endregion

    // 회전 감도 배율. 게임 상태가 아니라 설정 값이라 reset()에서 되돌리지 않는다 (엔딩 뒤에도 유지)
    private double turnSensitivity = DEFAULT_TURN_SENSITIVITY;

    /**
     * 층 맵 파일을 전부 읽어 두고, 첫 층(1층) 시작 칸 한가운데에 플레이어를 세운다.
     * 처음에 다 읽는 이유: 게임 중에는 파일을 안 읽어서 엘리베이터를 탈 때 끊기지 않는다.
     * throws IOException: 맵 파일이 없으면 여기서 잡지 않고 main까지 올려 시작할 때 바로 멈춘다
     */
    public World() throws IOException {
        floors = new Floor[FLOOR_PATHS.length];
        reset(); // 처음 시작과 다시 시작이 같은 일이라 reset 하나로 한다
    }

    /**
     * 게임을 처음 상태로 되돌린다. 엔딩을 본 뒤 메뉴로 돌아갈 때 GameWindow가 부른다.
     * 맵을 다시 읽는 이유: 열린 문과 주운 카드키는 각 층의 Floor 안에 기록돼 있어서, 위치만 되돌리면 문이 열린 채로 시작한다.
     * floors는 final이라 배열은 그대로 두고 칸 안의 Floor만 새로 넣는다.
     * throws IOException: 맵 파일을 못 읽으면 부른 쪽이 알 수 있게 그대로 올린다
     */
    public void reset() throws IOException {
        for (int i = 0; i < FLOOR_PATHS.length; i++) {
            floors[i] = Floor.load(FLOOR_PATHS[i]);
        }
        // 특정 층에서 바로 시작하려면 위 DEBUG_START_FLOOR만 바꾼다
        floorIndex = DEBUG_START_FLOOR;
        keycards = 0;
        doorsOpened = 0;
        doorsUnlocked = 0;
        unlockFloor = null; // 열리기를 기다리던 문도 없던 일로
        openClueId = null;
        wasInteract = false;
        events.clear();
        // floorIndex 층(보통 0 = 1층)의 시작 칸에 선다
        placePlayerAtStart();
    }

    /** 지금 있는 층 하나. 렌더러는 이 층만 그리면 되므로 floors 배열째가 아니라 하나만 꺼내 준다 */
    public Floor getFloor() {
        return floors[floorIndex];
    }

    /** 렌더러가 플레이어 위치·방향을 읽을 때 쓴다 */
    public Player getPlayer() {
        return player;
    }

    /** 지금 층 번호 (0 = 1층, 1 = 8층, 2 = 3층, 3 = 지하). 렌더러가 층별 분위기를 고를 때 쓴다 */
    public int getFloorIndex() {
        return floorIndex;
    }

    /** 지금 열린 단서 ID (없으면 null). GamePanel이 읽어서 단서 상자를 그린다 */
    public String getOpenClueId() {
        return openClueId;
    }

    /** 지금까지 연 문 수 (일반 문 + 잠긴 문). GamePanel이 늘어난 순간 문 소리를 낸다 */
    public int getDoorsOpened() {
        return doorsOpened;
    }

    /** 지금까지 카드키로 연 잠긴 문 수. GamePanel이 늘어난 순간 카드키 삑 소리를 낸다 */
    public int getDoorsUnlocked() {
        return doorsUnlocked;
    }

    // --- 이벤트 목록 (docs/dev/design.md 4번) ---
    // 로직은 addEvent로 남기기만 하고 화면을 직접 부르지 않는다. 그래서 로직이 Swing을 몰라도 된다.
    // 화면은 매 프레임 로직 갱신이 끝난 뒤 getEvents()로 가져가 아는 이벤트만 처리하고 clearEvents()로 비운다.

    /** 로직이 화면에 알릴 일을 남긴다. 예: 퍼즐을 열었을 때, 단서를 찾았을 때 */
    public void addEvent(GameEvent event) {
        events.add(event);
    }

    /** 화면이 매 프레임 로직 갱신이 끝난 뒤 가져가서 처리한다 */
    public List<GameEvent> getEvents() {
        return events;
    }

    /** 화면이 처리를 끝내면 비운다. 안 비우면 같은 팝업이 매 프레임 다시 뜬다 */
    public void clearEvents() {
        events.clear();
    }

    /**
     * 한 프레임 진행. 게임 루프(GamePanel)가 매 프레임 부른다.<br>
     * 눌린 키를 방향 숫자(-1, 0, 1)로 바꿔 플레이어를 움직이고 돌린다.<br>
     * E를 막 누른 프레임이면 interact()로 바로 앞 칸과 상호작용한다.
     */
    public void update(double dt, InputState input) {
        Floor floor = getFloor(); // 지금 있는 층

        // E는 누르고 있는 동안 매 프레임 true라서, 지난 프레임과 비교해 "막 누른 순간"만 잡는다.
        // 안 그러면 꾹 누를 때 팝업 같은 일이 매 프레임 반복된다.
        // 순서 주의: 비교를 먼저 하고 wasInteract를 갱신한다 (거꾸로 하면 항상 false)
        boolean interactPressed = input.isInteract() && !wasInteract;
        wasInteract = input.isInteract();

        // 카드키를 댄 문: 남은 시간을 줄이다가 다 되면 그때 연다 (단서를 보는 중에도 시간은 흐른다)
        if (unlockFloor != null) {
            unlockTimeLeft -= dt;
            if (unlockTimeLeft <= 0) {
                unlockFloor.unlockDoor(unlockX, unlockY);
                doorsOpened++; // 화면이 이걸 보고 이때 문 소리를 낸다
                unlockFloor = null;
            }
        }

        if (openClueId != null) {
            if (interactPressed) {
                openClueId = null; // E로 닫기
            }
            return; // 이동/회전은 건너뛴다.
        }

        // 눌림(true/false) -> 방향 숫자. 조건 ? 1 : 0 은 "눌렸으면 1, 아니면 0" (삼항 연산자)
        // 먼저 쓰는 쪽이 + 방향이다 (Player에서 앞, 오른쪽이 +). 둘 다 누르면 0으로 상쇄
        double forward = (input.isForward() ? 1 : 0) - (input.isBackward() ? 1 : 0);
        double strafe = (input.isStrafeRight() ? 1 : 0) - (input.isStrafeLeft() ? 1 : 0);
        double turn = (input.isTurnRight() ? 1 : 0) - (input.isTurnLeft() ? 1 : 0);

        // 이동은 방향만 넘긴다 (속도 × dt는 Player.move 안에서 곱함)
        player.move(forward, strafe, dt, floor);
        // 회전은 각도를 넘긴다: 방향 × 초당 회전 속도 × 흐른 시간
        // 여기서 곱하는 이유: 나중에 붙일 마우스 회전은 dt를 안 곱해서(움직인 거리 × 감도) 계산이 다르다
        player.rotate(turn * TURN_SPEED * dt * turnSensitivity);

        if (interactPressed) {
            interact();
        }
    }

    // E를 누른 순간 한 번 부른다. E로 하는 일(문 열기, 엘리베이터 타기, 교수님 찾기(엔딩),
    // 단서 보기, 카드키 줍기, 잠긴 문 열기(카드키 한 장 씀))을 여기 모은다
    private void interact() {
        Floor floor = getFloor(); // 지금 있는 층
        // 앞 칸을 한 번 계산해 받아 둔다 (아래 줄마다 frontX()를 다시 부르지 않게)
        int frontX = frontX();
        int frontY = frontY();

        // openDoor는 package-private라 같은 model 패키지인 World에서만 부를 수 있다
        if (floor.isDoor(frontX, frontY)) {
            floor.openDoor(frontX, frontY);
            doorsOpened++;
        } else if (floor.isElevator(frontX, frontY)) {
            goToNextFloor();
        } else if (floor.isProfessor(frontX, frontY)) {
            // 엔딩은 쪽지(이벤트)만 남긴다. 루프를 멈추고 화면을 바꾸는 건 GamePanel이 한다
            // (로직은 Swing을 모른다, docs/dev/design.md 4번)
            addEvent(new Ending());
        } else if (floor.isClue(frontX, frontY)) {
            openClue(floor.getClueNumber(frontX, frontY));
        } else if (floor.isKeycard(frontX, frontY)) {
            floor.removeKeycard(frontX, frontY);
            keycards++;
        } else if (floor.isLockedDoor(frontX, frontY) && keycards > 0 && unlockFloor == null) {
            // 바로 열지 않고 UNLOCK_DELAY 뒤에 열리게 예약만 한다 (update가 시간을 센다).
            // unlockFloor == null: 기다리는 동안 E를 또 눌러도 카드키를 한 장 더 쓰지 않게
            keycards--;
            doorsUnlocked++; // 화면이 이걸 보고 카드키 삑삑 소리를 낸다
            unlockFloor = floor;
            unlockX = frontX;
            unlockY = frontY;
            unlockTimeLeft = UNLOCK_DELAY;
        }
    }

    /**
     * 앞 칸이 E로 상호작용할 수 있는 칸인지. 화면이 "E 키로 상호작용" 안내를 띄울지 정할 때 읽기만 한다.
     * <p>어떤 칸이 해당하는지는 Floor.isInteractable이 정한다
     */
    public boolean canInteract() {
        return getFloor().isInteractable(frontX(), frontY());
    }

    /** 앞이 잠긴 문인데 카드키가 없는지. 화면이 '카드키가 필요합니다'를 띄울지 정할 때 읽기만 한다. */
    public boolean needsKeycard() {
        // unlockFloor == null: 카드키를 대고 열리기를 기다리는 동안은 "카드키가 필요합니다"를 띄우지 않는다
        return getFloor().isLockedDoor(frontX(), frontY()) && keycards == 0 && unlockFloor == null;
    }

    // 바라보는 방향으로 한 칸 앞의 칸 번호. interact, canInteract, needsKeycard가 같이 쓴다.
    // dir은 길이가 1인 바라보는 방향이라 내 위치에 더하면 한 칸 앞이 된다.
    // (int)로 소수점을 버려 칸 번호로 바꾼다 (15.7 -> 15번 칸).
    // 필드가 아니라 메서드인 이유: 필드는 World를 만들 때 한 번만 계산해서(그때 player는 아직 null)
    // 걷고 돌아도 처음 값에 멈춘다. 메서드는 부를 때마다 지금 위치로 다시 계산한다
    private int frontX() {
        return (int) (player.getPosX() + player.getDirX());
    }

    private int frontY() {
        return (int) (player.getPosY() + player.getDirY());
    }

    // 엘리베이터를 타면 다음 층으로 바꾼다. 마지막 층(지하)이면 아무것도 안 한다
    private void goToNextFloor() {
        // 지금 있는 층이 마지막이면 끝낸다.
        // 이 확인이 없으면 floorIndex가 floors 길이를 넘어 getFloor()에서 배열 범위 밖 예외가 난다
        if (floorIndex + 1 >= floors.length) {
            return;
        }
        // 층 번호를 먼저 올려야 아래 placePlayerAtStart()의 getFloor()가 새 층을 준다
        floorIndex++;
        // 플레이어를 새 층의 시작 칸으로
        placePlayerAtStart();
    }

    // 지금 층 시작 칸 한가운데에 플레이어를 새로 세운다. 생성자와 층 이동(goToNextFloor)에서 같이 쓴다.
    // 새 Player라서 방향은 처음처럼 위쪽(북)을 본다.
    // 칸 번호(정수 15)에 0.5를 더해 칸 한가운데 좌표(15.5)로 바꾼다
    private void placePlayerAtStart() {
        Floor floor = getFloor();
        player = new Player(floor.getStartX() + CELL_CENTER, floor.getStartY() + CELL_CENTER);
    }

    // 지금 층 표에서 단서 번호(1~3)에 맞는 ID를 꺼내 연다.
    // 열려 있는 동안 update가 이동을 막고, E를 다시 누르면 닫는다
    private void openClue(int number) {
        String[] ids = CLUE_IDS[floorIndex]; // 지금 층의 단서 목록

        // 표에 없는 번호(3층의 '3' 등)면 무시한다. 이 확인이 없으면 배열 범위 밖 예외로 게임이 멈춘다.
        // 번호가 0 이하일 일은 없다: getClueNumber는 isClue를 통과한 칸에서만 불려서 1~3만 나온다
        if (number > ids.length) {
            return;
        }
        openClueId = ids[number - 1];
    }

    /** 회전 감도 배율. 1.0이 보통, 2.0이면 두 배 빠르게. 설정 BACK에서 GameWindow가 부른다 */
    public void setTurnSensitivity(double multiplier) {
        turnSensitivity = multiplier;
    }
}

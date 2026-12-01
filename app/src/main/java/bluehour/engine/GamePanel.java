package bluehour.engine;

import bluehour.model.Ending;
import bluehour.model.GameEvent;
import bluehour.model.Script;
import bluehour.model.World;
import bluehour.ui.Clue;
import bluehour.ui.Pause;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 게임 화면 패널. 키 입력을 받고, 게임 루프(Timer)를 돌리고, 화면을 그린다.
 * 한 프레임: 키 -> InputState 기록
 * Timer -> tick() -> world.update -> handleEvents -> repaint() -> paintComponent
 */
public class GamePanel extends JPanel {
    // #region 상수
    // 화면 왼쪽 위에 플레이어 위치·방향 글자를 띄울지. 개발할 땐 true, 시연·녹화할 땐 false
    private static final boolean SHOW_DEBUG = false;

    private static final int FRAME_MS = 16; // 타이머 간격: 목표 약 60fps
    private static final double MAX_DT = 0.05; // 한 프레임 최대 0.05초(벽 뚫기 방지)
    // 카드키로 잠긴 문을 열 때: 삑삑(0.4초쯤) 다음 잠깐 쉬고 문 소리. 동시에 나면 겹쳐서 뭉개진다
    private static final int UNLOCK_DOOR_DELAY_MS = 650;
    // System.nanoTime()의 나노초를 초로 바꾸는 값. .0이 있어야 정수 나눗셈(소수점 버림)이 안 된다
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    // 화면 안내 문장의 대본 ID. 안내 문구도 코드에 쓰지 않고 대본에서 읽는다
    private static final String CLOSE_HINT_ID = "U_CLOSE_HINT"; // 단서 팝업 닫기
    private static final String INTERACT_HINT_ID = "U_INTERACT_HINT"; // 상호작용할 칸 앞
    private static final String KEYCARD_HINT_ID = "U_KEYCARD_HINT"; // 잠긴 문 앞, 카드키 없음

    // 비네트: 화면 가장자리를 어둡게 해서 시야가 좁은 느낌을 준다. 있는 듯 없는 듯하게
    // (약하게, 넓게 퍼지게). 세게 하면 옆쪽의 문·카드키까지 묻힌다
    private static final int VIGNETTE_WIDTH = 1280; // 창 안쪽 크기와 같게 만든다
    private static final int VIGNETTE_HEIGHT = 720;
    private static final double VIGNETTE_START = 0.4; // 가운데~모서리 거리의 이 비율부터 어두워진다
    private static final int VIGNETTE_MAX_ALPHA = 80; // 모서리 진하기 (0 투명 ~ 255 완전 검정)
    // 노이즈: 투명도를 점마다 ±8 안에서 흔든다. 덮은 결과를 정수로 자를 때 생기는 띠를 가린다
    private static final double VIGNETTE_NOISE = 16;
    // #endregion

    // #region 생성자로 받는 것
    private final World world;
    // 대본. 단서 팝업에 띄울 문장을 World가 알려 준 ID로 꺼낸다
    private final Script script;
    // 엔딩 이벤트가 오면 실행할 일. GamePanel은 엔딩 화면을 몰라서
    // GameWindow가 생성자로 넘겨준다. Runnable은 run() 하나짜리 인터페이스
    private final Runnable onEnding;
    // ESC로 띄우는 일시정지 화면(민지). 창 크기를 알아야 만들 수 있어서 GameWindow가 만들어 넘긴다
    private final Pause pause;
    // #endregion

    // #region 여기서 만드는 부품
    private final InputState input = new InputState();
    private final RaycastRenderer renderer = new RaycastRenderer();
    private final Clue clue = new Clue(); // 단서 그리기. 모양과 글꼴은 Clue에서 ID를 보고 정함
    // 비네트 그림. 처음 한 번만 만들고 매 프레임 덮기만 한다 (연출은 미리 만든 것을 보여 준다).
    // 맵이 아니라 화면(렌즈) 효과라 렌더러가 아니라 여기서 덮는다. 쌓는 순서도 여기서 정한다
    private final BufferedImage vignette = makeVignette(VIGNETTE_WIDTH, VIGNETTE_HEIGHT);
    // #endregion

    // #region 소리
    // 처음에 다 읽어 둔다. 배경음은 루프가 도는 동안 반복, 효과음은 World 상태가 바뀐 순간 한 번
    private final Sound ambient = new Sound("/sounds/ambient_building.wav");
    private final Sound doorSound = new Sound("/sounds/door_open.wav");
    private final Sound keycardSound = new Sound("/sounds/keycard_beep.wav");
    private final Sound elevatorSound = new Sound("/sounds/elevator_ding.wav");
    private final Sound paperSound = new Sound("/sounds/paper_rustle.wav");
    // 지난 프레임의 World 상태. 이번 프레임과 달라졌으면 "방금 일어났다"로 보고 소리를 낸다.
    // 이벤트 클래스를 새로 만들지 않고 화면 쪽에서만 비교해서, 로직은 소리를 몰라도 된다
    private int lastFloorIndex;
    private int lastDoorsOpened;
    private int lastDoorsUnlocked;
    private String lastClueId;
    // 카드키 삑 뒤에 문 소리를 한 번만 늦게 내는 타이머 (setRepeats(false)라 한 번 울리고 끝)
    private final Timer unlockDoorTimer;
    // #endregion

    // #region 게임 루프
    // javax.swing.Timer: tick()을 화면 그리는 스레드에서 실행한다.
    // 그래서 로직 갱신과 그리기가 동시에 일어나지 않는다 (별도 Thread를 쓰면 같은 데이터를 동시에 건드림)
    private final Timer timer;
    private long lastTime; // 지난 프레임 시각 (나노초). nanoTime 값이 커서 int가 아니라 long

    // #endregion

    /**
     * 키 입력, 포커스, 타이머를 연결한다. 루프는 start()에서 시작한다.
     * 일시정지 화면(pause)과 엔딩 때 할 일(onEnding)은 창이 넘겨준다
     */
    public GamePanel(World world, Script script, Pause pause, Runnable onEnding) {
        this.world = world;
        this.script = script;
        this.onEnding = onEnding;
        this.pause = pause;

        // 일시정지 화면을 카드가 아니라 이 패널의 자식으로 얹는다. 카드로 넣으면 게임 화면이 가려지지만,
        // 자식이면 멈춘 게임 그림 위에 반투명 막이 깔린다. Pause가 setBounds로 자리를 잡아서 레이아웃은 끈다
        setLayout(null);
        add(pause);
        pause.setVisible(false); // 처음엔 숨김. ESC로 보인다

        setFocusable(true); // 키를 받으려면 포커스를 가질 수 있어야 한다
        enableInputMethods(false); // 한글 입력기를 꺼서 한/영 상태와 상관없이 원래 키 코드가 오게 한다

        // 눌림·뗌을 InputState에 기록만 한다. 실제 이동은 tick()에서 매 프레임 일정하게
        // 익명 클래스 + 어댑터: KeyListener는 메서드가 3개라 람다를 못 쓰고, 필요한 두 개만 덮어쓴다
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        // ESC는 이동 키가 아니라 루프를 멈추는 키라 InputState에 기록하지 않는다
                        // (일시정지는 게임 로직이 아니라 화면·루프 일이라 World는 모른다)
                        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                            togglePause();
                            return; // 여기서 끝. 아래 기록은 하지 않는다
                        }
                        input.setKey(e.getKeyCode(), true);
                    }

                    @Override
                    public void keyReleased(KeyEvent e) {
                        input.setKey(e.getKeyCode(), false);
                    }
                });

        // 다른 창으로 가면 모든 키를 뗀 것으로 처리(계속 걷는 버그 방지)
        addFocusListener(
                new FocusAdapter() {
                    @Override
                    public void focusLost(FocusEvent e) {
                        input.clear();
                    }
                });

        // FRAME_MS마다 tick()을 부른다. ActionListener는 메서드가 하나라 람다로 짧게 쓴다
        timer = new Timer(FRAME_MS, e -> tick());
        unlockDoorTimer = new Timer(UNLOCK_DOOR_DELAY_MS, e -> doorSound.play());
        unlockDoorTimer.setRepeats(false);
    }

    /** 루프 시작. 창이 화면에 뜬 다음에 부른다 (포커스 요청은 창이 보여야 먹힌다) */
    public void start() {
        lastTime = System.nanoTime(); // 첫 프레임 dt의 기준점
        rememberSoundState(); // 다시 시작(reset) 뒤에 층 번호가 바뀐 걸 "엘리베이터 탔다"로 착각하지 않게
        ambient.loop();
        timer.start();
        requestFocusInWindow();
    }

    /** 루프를 멈추고 일시정지 화면을 띄운다. ESC를 누르면 부른다 */
    public void pauseGame() {
        timer.stop(); // 엔딩 때와 같이 루프만 멈춘다. World 상태는 그대로 남는다
        ambient.stop();
        input.clear(); // 누르던 키를 다 뗀 것으로. 안 하면 이어 할 때 혼자 걸어간다
        pause.setVisible(true);
    }

    /**
     * 일시정지 화면을 숨기고 루프를 다시 켠다. ESC를 한 번 더 누르거나 RESUME 버튼(창이 연결)이 부른다.
     * start()가 시간 기준(lastTime)을 다시 재서, 멈춰 있던 시간만큼 한 번에 움직이지 않는다
     */
    public void resumeGame() {
        pause.setVisible(false);
        start();
    }

    // ESC 하나로 멈추기와 이어 하기를 오간다. 따로 boolean을 두지 않고
    // 일시정지 화면이 보이는지로 판단해서 화면과 상태가 어긋날 일이 없다
    private void togglePause() {
        if (pause.isVisible()) {
            resumeGame();
        } else {
            pauseGame();
        }
    }

    // 한 프레임: 흐른 시간 계산 -> 로직 갱신 -> 이벤트 처리 -> 다시 그리기 요청
    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastTime) / NANOS_PER_SECOND; // 지난 프레임부터 흐른 초
        lastTime = now; // 빼먹으면 기준점이 그대로라 dt가 점점 커진다
        dt = Math.min(dt, MAX_DT); // 창 드래그 등으로 dt가 튀면 한 번에 멀리 가서 벽을 뚫으므로 자른다
        world.update(dt, input);
        playSounds(); // 이번 프레임에 바뀐 상태가 있으면 효과음
        handleEvents(); // 로직이 이번 프레임에 남긴 이벤트를 바로 처리
        repaint(); // 그리기 요청만 한다. Swing이 곧 paintComponent를 부른다
    }

    // 지난 프레임과 비교해서 바뀐 것이 있으면 효과음을 한 번 낸다. 로직은 읽기만 한다
    private void playSounds() {
        if (world.getFloorIndex() != lastFloorIndex) {
            elevatorSound.play(); // 층이 바뀜 = 엘리베이터를 탔다
        }
        if (world.getDoorsUnlocked() > lastDoorsUnlocked) {
            // 카드키로 잠긴 문을 열었다: 삑삑 먼저, 문 소리는 UNLOCK_DOOR_DELAY_MS 뒤에
            keycardSound.play();
            unlockDoorTimer.restart();
        } else if (world.getDoorsOpened() > lastDoorsOpened) {
            doorSound.play(); // 일반 문은 바로 (잠긴 문도 열린 문 수가 늘어서 else로 나눈다)
        }
        // 단서가 없다가 생긴 순간만. 열려 있는 동안 매 프레임 울리지 않게 이전 값이 null인지 본다
        if (lastClueId == null && world.getOpenClueId() != null) {
            paperSound.play();
        }
        rememberSoundState();
    }

    // 지금 World 상태를 "지난 프레임 값"으로 저장한다
    private void rememberSoundState() {
        lastFloorIndex = world.getFloorIndex();
        lastDoorsOpened = world.getDoorsOpened();
        lastDoorsUnlocked = world.getDoorsUnlocked();
        lastClueId = world.getOpenClueId();
    }

    // World가 이번 프레임에 남긴 이벤트를 처리한다.
    // update() 다음에 불러야 직전에 남긴 이벤트를 바로 읽는다.
    private void handleEvents() {
        // World에 쌓인 이벤트 목록을 하나씩 본다.
        for (GameEvent event : world.getEvents()) {
            // 이 이벤트가 엔딩이면 처리. 모르는 종류는 무시한다.
            if (event instanceof Ending) {
                timer.stop(); // 게임 루프를 멈춘다 (엔딩 화면 뒤에서 게임이 계속 돌지 않게)
                ambient.stop(); // 엔딩 연출은 배경음 없이 (마지막 방송 전 정적)
                onEnding.run(); // 창이 넘겨준 일 실행 -> 엔딩 화면으로 바뀐다
            }
        }
        // 처리한 이벤트를 비운다. for 안에서 비우면 반복 중에 목록이 바뀌어 예외가 나서 밖에서 비운다.
        // 비우지 않으면 다음 프레임에 같은 이벤트를 또 처리한다
        world.clearEvents();
    }

    /**
     * Swing이 다시 그려야 할 때 부른다 (repaint 요청, 창이 처음 뜨거나 가려졌다 보일 때).
     * 상태는 읽기만 한다. 여기서 바꾸면 창을 흔들기만 해도 게임이 진행된다
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g); // 지난 그림 지우기 등 JPanel 원래 동작

        // 렌더러가 그린 그림을 패널 크기에 맞춰 붙인다. 지금은 렌더러 해상도와 패널이 둘 다 1280×720이라
        // 늘리지 않고 그대로 붙는다 (렌더러 해상도를 줄이면 여기서 늘어난다).
        // 마지막 null은 이미지 로딩 알림용인데, 이미 다 그린 그림이라 필요 없다
        BufferedImage frame = renderer.render(world);
        g.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
        // 비네트를 렌더러 그림 위에 덮는다. 단서 팝업·안내 글자보다 먼저 그려야 글자는 안 어두워진다
        g.drawImage(vignette, 0, 0, getWidth(), getHeight(), null);

        // 디버그용: 플레이어 위치와 방향을 글자로 띄워 이동을 확인한다. SHOW_DEBUG가 true일 때만
        // TODO: 나중에 설정의 '디버그 표시'로 켜고 끄게 한다
        if (SHOW_DEBUG) {
            // 렌더러 그림 다음에 그려야 그 위에 보인다. y는 글자 바닥선 위치
            g.setColor(Color.WHITE);
            g.drawString(
                    "pos = " + world.getPlayer().getPosX() + ", " + world.getPlayer().getPosY(),
                    20,
                    30);
            g.drawString(
                    "dir = " + world.getPlayer().getDirX() + ", " + world.getPlayer().getDirY(),
                    20,
                    50);
        }

        // 단서가 열려 있으면 렌더러 그림 위에 단서 상자를 덮어 그린다 (맨 마지막에 그려야 맨 위에 보인다).
        // World는 ID만 알고, 문장은 여기서 Script로 꺼낸다. 상태는 읽기만 한다.
        // 그리기는 Clue에 맡기고, 여기서는 ID, 문장, 이름표(ID + "_TITLE"), 닫기 안내를 넘긴다
        String clueId = world.getOpenClueId();
        if (clueId != null) {
            // Clue는 종이를 기울이려고 Graphics2D를 받는다. g는 실제로 Graphics2D라 형변환이 안전하다
            clue.paint(
                    (Graphics2D) g,
                    getWidth(),
                    getHeight(),
                    clueId,
                    script.get(clueId),
                    script.get(clueId + "_TITLE"),
                    script.get(clueId + "_HEADER"),
                    script.get(clueId + "_SMALL"),
                    script.get(CLOSE_HINT_ID));
        } else if (world.needsKeycard()) {
            // 잠긴 문 앞인데 카드키가 없으면 "카드키가 필요합니다"를 띄운다.
            // 잠긴 문은 canInteract()도 true라서 이 검사를 먼저 해야 한다 (순서가 바뀌면 늘 상호작용 안내만 뜬다)
            clue.paintPrompt((Graphics2D) g, getWidth(), getHeight(), script.get(KEYCARD_HINT_ID));
        } else if (world.canInteract()) {
            // 단서가 안 열렸고 앞에 E로 쓸 칸이 있으면 안내를 띄운다. World는 판정만, 그리기는 Clue.
            // else if인 이유: 단서를 보는 동안에도 단서 칸을 바라보고 있어서, 따로 if면 팝업 위에 겹친다
            clue.paintPrompt((Graphics2D) g, getWidth(), getHeight(), script.get(INTERACT_HINT_ID));
        }
    }

    // 가장자리로 갈수록 검정이 진해지는 반투명 그림을 만든다
    private static BufferedImage makeVignette(int width, int height) {
        // ARGB: 점마다 투명도(A)까지 저장한다. 렌더러의 RGB 그림과 달리 뒤가 비쳐 보여야 해서
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        double centerX = width / 2.0;
        double centerY = height / 2.0;
        double maxDistance = Math.hypot(centerX, centerY); // 가운데에서 모서리까지 거리
        // 시드 고정: 켤 때마다 같은 무늬. 한 번만 만들고 점마다 다음 난수를 꺼내 쓴다
        // (반복문 안에서 새로 만들면 매번 첫 난수만 나와서 모든 점이 똑같이 흔들린다)
        Random random = new Random(1);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // 가운데 0 ~ 모서리 1
                double t = Math.hypot(x - centerX, y - centerY) / maxDistance;
                // START 안쪽은 0, START부터 모서리까지 0~1로 늘어난다
                double amount = Math.max(0.0, (t - VIGNETTE_START) / (1.0 - VIGNETTE_START));
                // 제곱: 처음엔 살짝, 모서리로 갈수록 빠르게 어두워진다 (경계선이 안 보이게)
                double alpha = amount * amount * VIGNETTE_MAX_ALPHA; // 소수 그대로 둔다 (노이즈를 더하려고)
                // 노이즈: 비네트가 걸리는 곳만 투명도를 점마다 조금씩 흔든다.
                // 덮은 결과를 정수로 자를 때 생기는 띠가 고운 입자로 흩어진다 (그레인)
                if (amount > 0) {
                    alpha += (random.nextDouble() - 0.5) * VIGNETTE_NOISE; // -8 ~ +8
                }
                int a = (int) Math.max(0, Math.min(255, alpha)); // 0~255 밖으로 안 나가게
                image.setRGB(x, y, new Color(0, 0, 0, a).getRGB()); // 검정 + 투명도
            }
        }
        return image;
    }
}

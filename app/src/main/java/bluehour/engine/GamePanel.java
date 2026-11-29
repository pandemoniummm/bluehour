package bluehour.engine;

import bluehour.model.Ending;
import bluehour.model.GameEvent;
import bluehour.model.Script;
import bluehour.model.World;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

// 게임 화면 패널. 키 입력을 받고, 게임 루프(Timer)를 돌리고, 화면을 그린다.
// 한 프레임: 키 -> InputState 기록
//          / Timer -> tick() -> world.update -> handleEvents -> repaint() -> paintComponent
public class GamePanel extends JPanel {
    // 화면 왼쪽 위에 플레이어 위치·방향 글자를 띄울지. 개발할 땐 true, 시연·녹화할 땐 false
    private static final boolean SHOW_DEBUG = false;

    private static final int FRAME_MS = 16; // 타이머 간격: 목표 약 60fps
    private static final double MAX_DT = 0.05; // 한 프레임 최대 0.05초(벽 뚫기 방지)
    // System.nanoTime()의 나노초를 초로 바꾸는 값. .0이 있어야 정수 나눗셈(소수점 버림)이 안 된다
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    // --- 단서 상자 모양 (숫자는 실행해 보고 바꿔도 된다) ---
    // 뒤 화면을 가리는 막. 네 번째 숫자는 투명도(0 투명 ~ 255 불투명)라 뒤 게임 화면이 흐리게 비친다
    private static final Color DIM_COLOR = new Color(0, 0, 0, 170);
    private static final Color PAPER_COLOR = new Color(0xE6DFCC); // 상자: 바랜 종이
    private static final Color INK_COLOR = new Color(0x2A2A2A); // 본문 글자
    private static final Color HINT_COLOR = new Color(0x7A7466); // 닫기 안내 (흐리게)
    private static final Font CLUE_FONT = new Font("SansSerif", Font.PLAIN, 22); // 본문
    private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 15); // 닫기 안내
    // 상자 폭은 늘 같고, 높이만 줄 수에 맞춰 바뀐다 (짧은 단서는 작은 상자)
    private static final int CLUE_BOX_WIDTH = 760;
    private static final int CLUE_PADDING = 32; // 상자 안쪽 여백
    private static final int HINT_GAP = 28; // 본문 아래 ~ 안내 글자 사이
    // 닫기 안내 문장의 대본 ID. 안내 문구도 코드에 쓰지 않고 대본에서 읽는다
    private static final String CLOSE_HINT_ID = "U_CLOSE_HINT";

    private final World world;
    // 대본. 단서 팝업에 띄울 문장을 World가 알려 준 ID로 꺼낸다
    private final Script script;
    private final InputState input = new InputState();
    private final RaycastRenderer renderer = new RaycastRenderer();
    // javax.swing.Timer: tick()을 화면 그리는 스레드에서 실행한다.
    // 그래서 로직 갱신과 그리기가 동시에 일어나지 않는다 (별도 Thread를 쓰면 같은 데이터를 동시에 건드림)
    private final Timer timer;
    private long lastTime; // 지난 프레임 시각 (나노초). nanoTime 값이 커서 int가 아니라 long

    // 엔딩 이벤트가 오면 실행할 일. GamePanel은 엔딩 화면을 몰라서
    // GameWindow가 생성자로 넘겨준다. Runnable은 run() 하나짜리 인터페이스
    private final Runnable onEnding;

    // 키 입력, 포커스, 타이머를 연결한다. 루프는 start()에서 시작한다.
    // 엔딩 때 할 일(onEnding)은 창이 넘겨준다
    public GamePanel(World world, Script script, Runnable onEnding) {
        this.world = world;
        this.script = script;
        this.onEnding = onEnding;
        setFocusable(true); // 키를 받으려면 포커스를 가질 수 있어야 한다
        enableInputMethods(false); // 한글 입력기를 꺼서 한/영 상태와 상관없이 원래 키 코드가 오게 한다

        // 눌림·뗌을 InputState에 기록만 한다. 실제 이동은 tick()에서 매 프레임 일정하게
        // 익명 클래스 + 어댑터: KeyListener는 메서드가 3개라 람다를 못 쓰고, 필요한 두 개만 덮어쓴다
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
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
    }

    // 루프 시작. 창이 화면에 뜬 다음에 부른다 (포커스 요청은 창이 보여야 먹힌다)
    public void start() {
        lastTime = System.nanoTime(); // 첫 프레임 dt의 기준점
        timer.start();
        requestFocusInWindow();
    }

    // 한 프레임: 흐른 시간 계산 -> 로직 갱신 -> 이벤트 처리 -> 다시 그리기 요청
    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastTime) / NANOS_PER_SECOND; // 지난 프레임부터 흐른 초
        lastTime = now; // 빼먹으면 기준점이 그대로라 dt가 점점 커진다
        dt = Math.min(dt, MAX_DT); // 창 드래그 등으로 dt가 튀면 한 번에 멀리 가서 벽을 뚫으므로 자른다
        world.update(dt, input);
        handleEvents(); // 로직이 이번 프레임에 남긴 이벤트를 바로 처리
        repaint(); // 그리기 요청만 한다. Swing이 곧 paintComponent를 부른다
    }

    // World가 이번 프레임에 남긴 이벤트를 처리한다.
    // update() 다음에 불러야 직전에 남긴 이벤트를 바로 읽는다.
    private void handleEvents() {
        // World에 쌓인 이벤트 목록을 하나씩 본다.
        for (GameEvent event : world.getEvents()) {
            // 이 이벤트가 엔딩이면 처리. 모르는 종류는 무시한다.
            if (event instanceof Ending) {
                timer.stop(); // 게임 루프를 멈춘다 (엔딩 화면 뒤에서 게임이 계속 돌지 않게)
                onEnding.run(); // 창이 넘겨준 일 실행 -> 엔딩 화면으로 바뀐다
            }
        }
        // 처리한 이벤트를 비운다. for 안에서 비우면 반복 중에 목록이 바뀌어 예외가 나서 밖에서 비운다.
        // 비우지 않으면 다음 프레임에 같은 이벤트를 또 처리한다
        world.clearEvents();
    }

    // Swing이 다시 그려야 할 때 부른다 (repaint 요청, 창이 처음 뜨거나 가려졌다 보일 때).
    // 상태는 읽기만 한다. 여기서 바꾸면 창을 흔들기만 해도 게임이 진행된다
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g); // 지난 그림 지우기 등 JPanel 원래 동작

        // 렌더러가 그린 640×360 그림을 패널 크기(1280×720)로 늘려서 붙인다.
        // 마지막 null은 이미지 로딩 알림용인데, 이미 다 그린 그림이라 필요 없다
        BufferedImage frame = renderer.render(world);
        g.drawImage(frame, 0, 0, getWidth(), getHeight(), null);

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
        // World는 ID만 알고, 문장은 여기서 Script로 꺼낸다. 상태는 읽기만 한다
        String clueId = world.getOpenClueId();
        if (clueId != null) {
            drawClue(g, script.get(clueId));
        }
    }

    // 문장을 maxWidth(픽셀) 안에 들어가게 잘라 줄 목록으로 돌려준다 (자동 줄바꿈 = wrap).
    // drawString은 줄바꿈을 안 하고 한 줄로 끝까지 그려서, 상자 폭에 맞게 직접 자른다.
    // 글자 수가 아니라 픽셀로 재는 이유: 한글, 영어, 숫자, 마침표의 폭이 다 달라서.
    // 띄어쓰기 단위로 끊어서 단어 중간에서 줄이 안 잘린다. 자막을 만들 때도 다시 쓴다
    private List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String line = ""; // 지금 채우는 줄
        for (String word : text.split(" ")) { // 띄어쓰기 단위로 하나씩
            // 이 단어를 지금 줄에 붙여 본 모양 (줄이 비어 있으면 앞에 띄어쓰기 없이)
            String next = line.isEmpty() ? word : line + " " + word;
            // stringWidth: 지금 글꼴로 썼을 때 가로 몇 픽셀인지 (FontMetrics = 글자 크기를 재는 자).
            // !line.isEmpty(): 단어 하나가 폭보다 길 때 빈 줄을 넣지 않고 그냥 붙인다
            if (fm.stringWidth(next) > maxWidth && !line.isEmpty()) {
                lines.add(line); // 넘치면 지금 줄을 확정하고
                line = word; // 이 단어부터 새 줄
            } else {
                line = next; // 안 넘치면 붙인다
            }
        }
        lines.add(line); // 마지막 줄
        return lines;
    }

    // 단서 상자를 그린다: 0. 글자 부드럽게 -> 1. 화면 어둡게 -> 2. 줄 나누기 -> 3. 상자
    // -> 4. 본문 -> 5. 닫기 안내. 폭은 고정이고 높이는 줄 수에 맞춘다.
    // 임시 모양이다. 민지의 단서 문서 양식(머리글, 로고)이 오면 이 메서드만 바꾼다
    private void drawClue(Graphics g, String text) {
        // 0. 글자 가장자리를 부드럽게 (안티앨리어싱). Graphics2D는 Graphics의 확장판.
        // paintComponent가 받는 g는 실제로 Graphics2D라 형변환이 안전하다.
        // g2와 g는 같은 붓이라 여기서 켠 설정이 아래 g.drawString에도 그대로 적용된다
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. 화면 전체를 어둡게 덮기
        g.setColor(DIM_COLOR);
        g.fillRect(0, 0, getWidth(), getHeight());

        // 2. 본문 글꼴로 바꾸고, 그 글꼴의 자(fm)를 받아 줄 나누기.
        // 글꼴을 먼저 정해야 그 글꼴 기준으로 잰다 (순서를 바꾸면 이전 글꼴 크기로 재서 줄바꿈이 어긋남)
        g.setFont(CLUE_FONT);
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = wrapText(text, fm, CLUE_BOX_WIDTH - CLUE_PADDING * 2);

        // 3. 상자 크기와 위치 (폭 고정, 높이는 줄 수만큼, 화면 가운데)
        // getHeight: 한 줄 높이(줄 사이 간격 포함). 가운데 = (화면 - 상자) / 2
        int lineHeight = fm.getHeight();
        int boxHeight = CLUE_PADDING * 2 + lines.size() * lineHeight + HINT_GAP;
        int boxX = (getWidth() - CLUE_BOX_WIDTH) / 2;
        int boxY = (getHeight() - boxHeight) / 2;
        g.setColor(PAPER_COLOR);
        g.fillRect(boxX, boxY, CLUE_BOX_WIDTH, boxHeight);

        // 4. 본문을 한 줄씩.
        // drawString의 y는 글자 바닥선이라 ascent(바닥선~꼭대기)만큼 내려야 위쪽 여백 안에 들어온다.
        // 다음 줄은 한 줄 높이씩 아래로
        g.setColor(INK_COLOR);
        for (int i = 0; i < lines.size(); i++) {
            int y = boxY + CLUE_PADDING + fm.getAscent() + i * lineHeight;
            g.drawString(lines.get(i), boxX + CLUE_PADDING, y);
        }

        // 5. 닫기 안내를 오른쪽 아래에.
        // 안내는 작은 글꼴이라 HINT_FONT로 바꾼 뒤에 다시 재야 폭이 맞는다 (위의 fm은 본문 글꼴 기준).
        // 오른쪽 맞추기: 상자 오른쪽 끝 - 여백 - 글자 폭에서 쓰기 시작한다
        String hint = script.get(CLOSE_HINT_ID);
        g.setFont(HINT_FONT);
        g.setColor(HINT_COLOR);
        int hintWidth = g.getFontMetrics().stringWidth(hint);
        g.drawString(
                hint,
                boxX + CLUE_BOX_WIDTH - CLUE_PADDING - hintWidth,
                boxY + boxHeight - CLUE_PADDING / 2);
    }
}

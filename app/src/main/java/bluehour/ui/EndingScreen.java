package bluehour.ui;

import bluehour.model.Script;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 엔딩 화면. 무엇을 언제 보여 줄지(장면, 시간, 키 입력)와 글자를 맡고, 배경 그림은 EndingArt가 그린다.
 * 흐름: 공통 장면(방송과 소등) -> 저장장치 선택 -> 회수 엔딩 또는 폭로 엔딩 -> THE END -> 메뉴.
 * 화면이 보이기 시작하면 스스로 처음부터 연출한다. 창(GameWindow)은 엔딩 카드만 보여 주면 된다.
 * 문장은 이 클래스 안에 쓰지 않고 Script에서 ID로 읽는다
 */
public class EndingScreen extends JPanel {
    // #region 대본 ID
    private static final String BROADCAST_ID = "B_FINAL"; // 건물의 마지막 방송
    private static final String CHOICE_ID = "E_CHOICE"; // 저장장치를 어떻게 하시겠습니까?
    private static final String CHOICE_COMPANY_ID = "E_CHOICE_COMPANY";
    private static final String CHOICE_EXPOSE_ID = "E_CHOICE_EXPOSE";
    private static final String NEWS_ID = "E_NEWS"; // 회수 엔딩 뉴스
    private static final String NEXTDAY_ID = "B_NEXTDAY"; // 회수 엔딩 아르고스 방송
    private static final String EXPOSE_NEWS_ID = "E_EXPOSE_NEWS"; // 폭로 엔딩 뉴스
    private static final String EXPOSE_ID = "E_EXPOSE"; // 폭로 엔딩 마지막 문구
    // #endregion

    // #region 장면
    // 숫자 자체에는 뜻이 없고 서로 다르기만 하면 된다
    private static final int SCENE_COMMON = 0; // 공통: 방송과 소등
    private static final int SCENE_CHOICE = 1; // 저장장치 선택
    private static final int SCENE_RECOVERY = 2; // 회수 엔딩 (회사에 넘긴다)
    private static final int SCENE_EXPOSE = 3; // 폭로 엔딩 (공개한다)
    private static final int SCENE_THE_END = 4; // 검은 화면에 THE END, 끝나면 메뉴로
    private static final int OPTION_COMPANY = 0; // 선택지 순서
    private static final int OPTION_EXPOSE = 1;
    // #endregion

    // #region 연출 시간
    // Timer는 TICK_MILLIS마다 한 번 울린다. 아래 _TICK은 장면이 바뀐 뒤 몇 번째에 일이 생기는지
    private static final int TICK_MILLIS = 500;
    private static final int BROADCAST_TICK = 2; // 공통: 방송 자막이 뜨는 때
    private static final int LIGHTS_OFF_START_TICK = 4; // 공통: 첫 층이 꺼지는 때
    private static final int HOLD_TICKS = 4; // 공통: 불이 다 꺼진 뒤 정적 속에서 머무는 횟수
    private static final int HEADLINE_TICK = 2; // 회수·폭로: 뉴스가 뜨는 때
    private static final int CHIME_TICK = 8; // 회수: 아르고스 방송이 붙는 때
    private static final int FINAL_TICK = 12; // 폭로: 검은 화면과 마지막 문구로 바뀌는 때
    private static final int RECOVERY_END_TICK = CHIME_TICK + 6; // 회수: 방송 뒤 3초 머물고 THE END로
    private static final int EXPOSE_END_TICK = FINAL_TICK + 6; // 폭로: 마지막 문구 뒤 3초 머물고 THE END로
    private static final int THE_END_TICKS = 6; // THE END를 보여 주는 횟수 (3초). 끝나면 메뉴로
    // #endregion

    // #region 글꼴
    private static final String FONT_PATH = "/font/Pretendard-Regular.ttf";
    private static final int CAPTION_SIZE = 20; // 방송 자막, 뉴스 아래 한 줄
    private static final int QUESTION_SIZE = 22; // 선택 질문
    private static final int OPTION_SIZE = 26; // 선택지
    private static final int HEADLINE_SIZE = 28; // 뉴스 헤드라인, 마지막 문구
    private static final int THE_END_SIZE = 40;
    private static final String THE_END = "THE END"; // 대사가 아닌 화면 표시라 상수로 둔다
    private static final Font CAPTION_FONT = loadFont(CAPTION_SIZE);
    private static final Font THE_END_FONT = loadFont(THE_END_SIZE);
    private static final Font QUESTION_FONT = loadFont(QUESTION_SIZE);
    private static final Font OPTION_FONT = loadFont(OPTION_SIZE);
    private static final Font HEADLINE_FONT = loadFont(HEADLINE_SIZE);
    // #endregion

    // #region 글자 색
    private static final Color TERMINAL_GREEN = new Color(120, 255, 160); // Clue 단말기 글자와 같은 초록
    private static final Color TEXT_WHITE = new Color(255, 255, 255, 220); // Clue 흰 글자와 같은 색
    private static final Color TEXT_DIM = new Color(255, 255, 255, 140); // Clue 흐린 안내와 같은 색
    private static final Color CAPTION_BAND = new Color(0, 0, 0, 150); // 자막 뒤 반투명 검정 띠
    private static final Color FINAL_BACKGROUND = new Color(0x07090F);
    // #endregion

    // #region 글자 배치
    private static final int TEXT_LEFT = 96; // 모든 엔딩 글자의 왼쪽 여백
    // 자막 띠: 모든 장면이 같은 위치, 같은 크기의 띠 하나를 쓴다. 글자는 띠 안의 첫째·둘째 줄 자리에 놓는다
    private static final int BAND_TOP = 532;
    private static final int BAND_HEIGHT = 136;
    private static final int FIRST_LINE = BAND_TOP + 48; // 첫째 줄 기준선 (방송, 질문, 헤드라인)
    private static final int SECOND_LINE = BAND_TOP + 104; // 둘째 줄 기준선 (선택지, 아르고스 방송)
    // 선택지
    private static final int OPTION_INDENT = 20; // 선택지는 질문보다 조금 안쪽 (▶ 표시 자리)
    private static final int OPTION_GAP = 80; // 선택지 두 개 사이
    private static final int[] MARKER_X = {-20, -8, -20}; // ▶ 세 꼭짓점 (선택지 x 기준)
    private static final int[] MARKER_Y = {-18, -10, -2}; // (기준선 기준)
    // 뉴스
    private static final int HEADLINE_LINE_HEIGHT = 40; // 헤드라인이 두 줄이 될 때 줄 간격
    private static final int BAR_TOP_GAP = 4; // 세로 막대를 글자 윗부분보다 조금 내려서 시작
    private static final int BAR_GAP = 24; // 세로 막대와 글자 사이
    private static final int BAR_WIDTH = 4; // 헤드라인 왼쪽 세로 막대 두께
    private static final int BAR_TRIM = 8; // 막대를 글자 높이보다 조금 짧게
    // 폭로 마지막 문구
    private static final int FINAL_BOTTOM = 200; // 화면 아래에서 마지막 문구 기준선까지
    // #endregion

    // 대본에서 읽어 둔 문장
    private final String broadcast;
    private final String question;
    private final String[] options;
    private final String news;
    private final String nextDay;
    private final String exposeNews;
    private final String exposeLine;

    private final Timer timer;

    // 화면 상태. 바꾸는 곳은 onTick과 키 입력뿐이고, paintComponent는 읽기만 한다
    private int scene;
    private int tick; // 지금 장면이 시작된 뒤 Timer가 울린 횟수
    private int darkUntilY; // 창문 아래 끝이 이 높이 이하(더 위)면 꺼진 색 (위층부터 꺼진다)
    private int selected; // 고른 선택지

    /** 대본에서 엔딩 문장을 읽어 두고, Timer와 키 입력을 준비한다. 연출은 화면이 보일 때 시작한다. */
    public EndingScreen(Script script) {
        broadcast = script.get(BROADCAST_ID);
        question = script.get(CHOICE_ID);
        options = new String[] {script.get(CHOICE_COMPANY_ID), script.get(CHOICE_EXPOSE_ID)};
        news = script.get(NEWS_ID);
        nextDay = script.get(NEXTDAY_ID);
        exposeNews = script.get(EXPOSE_NEWS_ID);
        exposeLine = script.get(EXPOSE_ID);

        // TICK_MILLIS마다 onTick을 부른다
        timer = new Timer(TICK_MILLIS, e -> onTick());

        setFocusable(true); // 키를 받으려면 포커스를 가질 수 있어야 한다
        enableInputMethods(false); // GamePanel과 같은 이유: 한/영 상태와 상관없이 원래 키 코드가 오게

        // 화면이 보이게 됐는지 알려 주는 리스너. 엔딩 카드로 바뀌면 SHOWING_CHANGED가 온다
        addHierarchyListener(
                e -> {
                    boolean showingChanged =
                            (e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0;
                    if (showingChanged && isShowing()) {
                        start();
                    }
                });

        // KeyListener는 메서드가 3개라 어댑터로 필요한 keyPressed만 덮어쓴다
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        onKey(e.getKeyCode());
                    }
                });
    }

    // 처음 상태로 되돌리고 Timer를 켠다. 키를 받도록 포커스도 가져온다
    private void start() {
        changeScene(SCENE_COMMON);
        darkUntilY = EndingArt.TOP_WINDOW_Y; // 아직 아무 층도 안 꺼짐 (전부 켜짐)
        selected = OPTION_COMPANY;
        timer.restart();
        requestFocusInWindow();
    }

    // 장면을 바꾸고 그 장면의 시간을 0부터 다시 센다
    private void changeScene(int next) {
        scene = next;
        tick = 0;
        repaint();
    }

    // Timer가 울릴 때마다: 시간을 한 칸 올리고, 지금 장면에서 할 일을 한다
    private void onTick() {
        tick++;
        if (scene == SCENE_COMMON) {
            if (tick >= LIGHTS_OFF_START_TICK && darkUntilY < EndingArt.ROAD_Y) {
                darkUntilY += EndingArt.WINDOW_GAP_Y; // 한 층 아래까지 끈다
            }
            // 불이 다 꺼지고 HOLD_TICKS만큼 지나면 선택으로
            if (tick >= lightsOutTick() + HOLD_TICKS) {
                changeScene(SCENE_CHOICE);
            }
        } else if (scene == SCENE_RECOVERY && tick >= RECOVERY_END_TICK) {
            changeScene(SCENE_THE_END);
        } else if (scene == SCENE_EXPOSE && tick >= EXPOSE_END_TICK) {
            changeScene(SCENE_THE_END);
        } else if (scene == SCENE_THE_END && tick >= THE_END_TICKS) {
            timer.stop();
            returnToMenu();
        }
        repaint();
    }

    // 메뉴 화면으로 돌아간다. 엔딩 화면을 담은 부모(GameWindow의 root)는 CardLayout이고
    // 메뉴가 처음 넣은 카드라서 first()로 메뉴를 보여 준다 (GameWindow를 고치지 않고 돌아가는 방법).
    // UiPreview처럼 부모가 CardLayout이 아니면 아무것도 하지 않고 THE END에 머문다
    // TODO(미결): 메뉴에서 START를 다시 누르면 World가 처음부터 시작하는지 지환·량현과 확인하기
    private void returnToMenu() {
        Container parent = getParent();
        if (parent != null && parent.getLayout() instanceof CardLayout cards) {
            cards.first(parent);
        }
    }

    // 공통 장면에서 마지막 층이 꺼지는 때: 시작 + 가장 높은 창문부터 도로까지 내려가는 횟수
    private static int lightsOutTick() {
        int floors = (EndingArt.ROAD_Y - EndingArt.TOP_WINDOW_Y) / EndingArt.WINDOW_GAP_Y + 1;
        return LIGHTS_OFF_START_TICK + floors;
    }

    // 키는 선택 장면에서만 받는다. ← → 로 고르고 E(또는 Enter)로 정한다
    // TODO(미결): 고른 결과를 로직 이벤트(Ending 종류)로 옮길지 량현과 정하기. 지금은 화면 안에서만 이어 준다
    private void onKey(int key) {
        if (scene != SCENE_CHOICE) {
            return;
        }
        if (key == KeyEvent.VK_LEFT) {
            selected = OPTION_COMPANY;
            repaint();
        } else if (key == KeyEvent.VK_RIGHT) {
            selected = OPTION_EXPOSE;
            repaint();
        } else if (key == KeyEvent.VK_E || key == KeyEvent.VK_ENTER) {
            changeScene(selected == OPTION_COMPANY ? SCENE_RECOVERY : SCENE_EXPOSE);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 배경은 EndingArt가, 글자는 여기서 그린다
        if (scene == SCENE_COMMON) {
            EndingArt.drawCampus(g2, EndingArt.DAWN, darkUntilY, false);
            if (tick >= BROADCAST_TICK) {
                drawBroadcast(g2);
            }
        } else if (scene == SCENE_CHOICE) {
            EndingArt.drawDesk(g2);
            drawChoice(g2);
        } else if (scene == SCENE_RECOVERY) {
            // 다음 날: 불은 전부 꺼진 채 (darkUntilY를 화면 높이로 두면 모든 창문이 꺼진 색)
            EndingArt.drawCampus(g2, EndingArt.MORNING, EndingArt.SCREEN_HEIGHT, false);
            if (tick >= HEADLINE_TICK) {
                drawNews(g2, news, tick >= CHIME_TICK ? nextDay : null);
            }
        } else if (scene == SCENE_THE_END) {
            drawTheEnd(g2);
        } else if (tick >= FINAL_TICK) {
            drawFinalLine(g2);
        } else {
            EndingArt.drawCampus(g2, EndingArt.CLOSED, EndingArt.SCREEN_HEIGHT, true);
            if (tick >= HEADLINE_TICK) {
                drawNews(g2, exposeNews, null);
            }
        }
    }

    // 모든 장면이 같이 쓰는 자막 띠 (반투명 검정). 위치와 크기가 하나라 장면이 바뀌어도 띠는 그대로다
    private static void drawBand(Graphics2D g2) {
        g2.setColor(CAPTION_BAND);
        g2.fillRect(0, BAND_TOP, EndingArt.SCREEN_WIDTH, BAND_HEIGHT);
    }

    // 공통: 띠 첫째 줄에 방송 한 줄 (단말기 초록)
    private void drawBroadcast(Graphics2D g2) {
        drawBand(g2);
        g2.setFont(CAPTION_FONT);
        g2.setColor(TERMINAL_GREEN);
        g2.drawString(broadcast, TEXT_LEFT, FIRST_LINE);
    }

    // 선택: 첫째 줄에 질문, 둘째 줄에 선택지 두 개를 가로로. 고른 쪽은 초록 + ▶, 나머지는 흐리게
    private void drawChoice(Graphics2D g2) {
        drawBand(g2);
        g2.setFont(QUESTION_FONT);
        g2.setColor(TEXT_WHITE);
        g2.drawString(question, TEXT_LEFT, FIRST_LINE);

        g2.setFont(OPTION_FONT);
        int x = TEXT_LEFT + OPTION_INDENT;
        int baseline = SECOND_LINE;
        for (int i = 0; i < options.length; i++) {
            boolean on = i == selected;
            if (on) {
                g2.setColor(TERMINAL_GREEN);
                int[] xs = {x + MARKER_X[0], x + MARKER_X[1], x + MARKER_X[2]};
                int[] ys = {baseline + MARKER_Y[0], baseline + MARKER_Y[1], baseline + MARKER_Y[2]};
                g2.fillPolygon(xs, ys, xs.length);
            }
            g2.setColor(on ? TERMINAL_GREEN : TEXT_DIM);
            g2.drawString(options[i], x, baseline);
            x += g2.getFontMetrics().stringWidth(options[i]) + OPTION_GAP;
        }
    }

    // 뉴스: 첫째 줄부터 헤드라인 (왼쪽에 세로 막대), sub가 null이 아니면 그 아래 줄에 흐린 한 줄을 더 붙인다.
    // 헤드라인이 길어 두 줄이 되면 아래 한 줄도 그만큼 내려간다
    private void drawNews(Graphics2D g2, String headline, String sub) {
        drawBand(g2);
        g2.setFont(HEADLINE_FONT);
        int maxWidth = EndingArt.SCREEN_WIDTH - TEXT_LEFT * 2;
        List<String> lines = wrap(headline, g2.getFontMetrics(), maxWidth);
        int extraLines = lines.size() - 1;

        // 세로 막대: 첫 줄 글자 윗부분부터 헤드라인 줄 수만큼
        int barTop = FIRST_LINE - HEADLINE_SIZE + BAR_TOP_GAP;
        int barHeight = lines.size() * HEADLINE_LINE_HEIGHT - BAR_TRIM;
        g2.setColor(TEXT_WHITE);
        g2.fillRect(TEXT_LEFT - BAR_GAP, barTop, BAR_WIDTH, barHeight);

        int baseline = FIRST_LINE;
        for (String line : lines) {
            g2.drawString(line, TEXT_LEFT, baseline);
            baseline += HEADLINE_LINE_HEIGHT;
        }
        if (sub != null) {
            g2.setFont(CAPTION_FONT);
            g2.setColor(TEXT_DIM);
            g2.drawString(sub, TEXT_LEFT, SECOND_LINE + extraLines * HEADLINE_LINE_HEIGHT);
        }
    }

    // 검은 화면 가운데에 THE END 하나. 가로 가운데는 (화면 폭 - 글자 폭) / 2
    private void drawTheEnd(Graphics2D g2) {
        g2.setColor(FINAL_BACKGROUND);
        g2.fillRect(0, 0, EndingArt.SCREEN_WIDTH, EndingArt.SCREEN_HEIGHT);
        g2.setFont(THE_END_FONT);
        g2.setColor(TEXT_WHITE);
        int x = (EndingArt.SCREEN_WIDTH - g2.getFontMetrics().stringWidth(THE_END)) / 2;
        int y = (EndingArt.SCREEN_HEIGHT + THE_END_SIZE) / 2; // 기준선을 글자 크기 절반만큼 내려 세로 가운데
        g2.drawString(THE_END, x, y);
    }

    // 폭로: 검은 화면에 마지막 문구 한 줄
    private void drawFinalLine(Graphics2D g2) {
        g2.setColor(FINAL_BACKGROUND);
        g2.fillRect(0, 0, EndingArt.SCREEN_WIDTH, EndingArt.SCREEN_HEIGHT);
        g2.setFont(HEADLINE_FONT);
        g2.setColor(TEXT_WHITE);
        g2.drawString(exposeLine, TEXT_LEFT, EndingArt.SCREEN_HEIGHT - FINAL_BOTTOM);
    }

    // 폭 maxWidth를 넘지 않게 띄어쓰기 단위로 줄을 나눈다 (긴 뉴스 문장용).
    // FontMetrics.stringWidth: 지금 글꼴로 그렸을 때 글자의 가로 길이(픽셀)
    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (metrics.stringWidth(next) > maxWidth && !line.isEmpty()) {
                lines.add(line); // 넘치면 지금까지를 한 줄로 끊고
                line = word; // 이 단어부터 새 줄
            } else {
                line = next;
            }
        }
        lines.add(line);
        return lines;
    }

    // Clue.loadFont와 같은 방식. 글꼴 파일을 못 읽으면 기본 글꼴을 써서 게임이 멈추지 않게 한다
    private static Font loadFont(int size) {
        try (InputStream in = EndingScreen.class.getResourceAsStream(FONT_PATH)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) size);
            }
        } catch (Exception e) {
            // 글꼴을 못 읽으면 아래 기본 글꼴을 쓴다
        }
        return new Font("SansSerif", Font.PLAIN, size);
    }
}

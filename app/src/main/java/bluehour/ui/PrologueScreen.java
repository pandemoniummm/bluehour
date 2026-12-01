package bluehour.ui;

import bluehour.model.Script;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.io.InputStream;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 프롤로그 화면. 어두운 방, 스탠드 불빛 아래 책상 위에 의뢰서 묶음과 무전기가 놓여 있다.
 * 3초 뒤 안 팀장 무전이 자막으로 뜨고, E나 스페이스를 누르면 끝나서 onFinished(게임 시작)를 부른다.
 * 그림은 이미지 파일 없이 도형으로만 그린다. 문장은 Script에서 ID로 읽는다.
 * 좌표는 1280×720 기준. 사각형 배열은 {x, y, 너비, 높이}
 */
public class PrologueScreen extends JPanel {
    // #region 대본 ID
    private static final String NAME_ID = "R_NAME"; // 안 팀장 (자막 이름표)
    private static final String RADIO_ID = "R_PROLOGUE"; // 안 팀장 무전
    private static final String HEADER_ID = "N_PROLOGUE_REQUEST_HEADER"; // 의뢰서 머리글 (Salvex)
    private static final String REQUEST_ID = "N_PROLOGUE_REQUEST"; // 의뢰서 본문
    private static final String SMALL_ID = "N_PROLOGUE_REQUEST_SMALL"; // 의뢰서 맨 아래 작은 글씨
    // #endregion

    // #region 시간
    private static final int WAIT_MILLIS = 3000; // 화면이 뜨고 무전 자막이 나올 때까지 (3초)
    // #endregion

    // #region 방
    private static final int SCREEN_WIDTH = 1280;
    private static final int SCREEN_HEIGHT = 720;
    private static final int DESK_Y = 300; // 벽과 책상이 만나는 선
    private static final Color WALL = new Color(0x050609); // 거의 검정
    private static final Color DESK_FAR = new Color(0x0B0C10);
    private static final Color DESK_NEAR = new Color(0x121218);
    private static final Color DESK_EDGE = new Color(255, 255, 255, 8);
    private static final int DESK_EDGE_HEIGHT = 2;
    // 스탠드 불빛: 반투명 타원을 크기만 줄이며 여러 겹 얹는다. 가운데로 갈수록 겹이 많아 밝다
    private static final Color LAMP_LIGHT = new Color(255, 214, 150, 6);
    private static final int LAMP_LAYERS = 16;
    private static final int LAMP_CENTER_X = 600;
    private static final int LAMP_CENTER_Y = 430;
    private static final int LAMP_RADIUS_X = 520; // 가장 바깥 타원 가로 반지름
    private static final int LAMP_RADIUS_Y = 300;
    private static final int LAMP_STEP_X = 27; // 한 겹마다 줄이는 양
    private static final int LAMP_STEP_Y = 15;
    // #endregion

    // #region 뒤에 깔린 서류
    private static final int[] SHEET_SIZE = {380, 250}; // {너비, 높이}
    // 뒤에서 앞 순서. {x, y, 기울기(도), 밝은 쪽 회색, 어두운 쪽 회색}. 뒤로 갈수록 어둡다
    private static final int[][] SHEETS = {
        {360, 270, 4, 170, 140}, {300, 300, -12, 190, 160}, {350, 285, 1, 212, 184}
    };
    private static final int SHEET_TINT = 8; // 회색에서 파랑을 이만큼 빼서 종이처럼 살짝 누렇게
    private static final Color SHEET_SHADOW = new Color(0, 0, 0, 90);
    private static final int[] SHEET_SHADOW_OFFSET = {4, 6};
    private static final Color SHEET_LINE = new Color(0, 0, 0, 30); // 읽히지 않는 본문 줄
    private static final int SHEET_LINE_LEFT = 26;
    private static final int SHEET_LINE_TOP = 40;
    private static final int SHEET_LINE_GAP = 20;
    private static final int SHEET_LINE_COUNT = 6;
    private static final int SHEET_LINE_THICK = 4;
    private static final int SHEET_LINE_RIGHT = 70; // 줄 오른쪽 여백 (줄마다 SHEET_LINE_JAG씩 더 짧게)
    private static final int SHEET_LINE_JAG = 30;
    // #endregion

    // #region 의뢰서
    private static final int[] PAPER = {330, 290, 380, 250};
    private static final double PAPER_TILT = Math.toRadians(-6);
    private static final int[] PAPER_PIVOT = {520, 420};
    private static final Color PAPER_LIGHT = new Color(246, 245, 238);
    private static final Color PAPER_DARK = new Color(222, 221, 212);
    private static final Color PAPER_SHADOW = new Color(0, 0, 0, 110);
    private static final int[] PAPER_SHADOW_OFFSET = {6, 8};
    private static final int PAPER_MARGIN = 28; // 종이 왼쪽 끝 ~ 글자
    // 머리글 (Clue의 Salvex 머리글을 작게): 세로 막대 + 대문자 + 넓은 자간 + 굵은 줄
    private static final Color HEADER_INK = new Color(0x2B2F36);
    private static final int[] HEADER_BAR = {0, 24, 5, 22}; // 종이 글자 시작 기준 {x, y, 너비, 높이}
    private static final int HEADER_SIZE = 19;
    private static final int HEADER_TEXT_X = 12; // 막대 ~ 글자
    private static final int HEADER_BASELINE = 42;
    private static final int HEADER_SPACING = 4; // 글자 사이에 더 띄우는 픽셀
    private static final int HEADER_RULE_Y = 54;
    private static final int HEADER_RULE_THICK = 2;
    // 본문
    private static final Color PAPER_INK = new Color(30, 30, 30);
    private static final int REQUEST_SIZE = 16;
    private static final int REQUEST_BASELINE = 96;
    private static final Color FILLER_LINE = new Color(0, 0, 0, 40); // 읽히지 않는 본문 줄
    private static final int FILLER_TOP = 118;
    private static final int FILLER_GAP = 18;
    private static final int FILLER_COUNT = 4;
    private static final int FILLER_THICK = 5;
    private static final int FILLER_LAST_WIDTH = 180; // 마지막 줄은 짧게
    // 맨 아래 작은 글씨
    private static final Color SMALL_INK = new Color(60, 60, 60);
    private static final int SMALL_SIZE = 10;
    private static final int SMALL_BOTTOM = 22; // 종이 아래 끝 ~ 작은 글씨 기준선
    // 창명 로고 (Clue와 같은 모양을 작게)
    private static final String LOGO_HANJA = "蒼明";
    private static final String LOGO_HANGUL = "창명";
    private static final Color LOGO_COLOR = new Color(110, 110, 105, 150);
    private static final int LOGO_HANJA_SIZE = 12;
    private static final int LOGO_HANGUL_SIZE = 8;
    private static final int LOGO_RIGHT = 20; // 종이 오른쪽 끝 ~ 로고 오른쪽 끝
    private static final int LOGO_HANJA_BOTTOM = 26; // 종이 아래 끝 ~ 蒼明 기준선
    private static final int LOGO_LINE_GAP = 11; // 蒼明 기준선 ~ 창명 기준선
    // 클립
    private static final Color CLIP_OUTER = new Color(0x8A8F99);
    private static final Color CLIP_INNER = new Color(0x5A5F69);
    private static final int[] CLIP_OUTER_RECT = {14, -10, 14, 40}; // 종이 왼쪽 위 기준
    private static final int[] CLIP_INNER_RECT = {17, -4, 8, 26};
    private static final int CLIP_ARC = 8;
    // #endregion

    // #region 무전기
    private static final double RADIO_TILT = Math.toRadians(12);
    private static final int[] RADIO_PIVOT = {860, 420};
    private static final int[] RADIO = {800, 330, 110, 210};
    private static final int RADIO_ARC = 20; // 몸체 모서리 둥글기
    private static final Color RADIO_BODY = new Color(0x26292F);
    private static final Color RADIO_TOP = new Color(0x343843); // 윗면 (빛 받는 쪽)
    private static final Color RADIO_SIDE = new Color(0x1C1E23); // 오른쪽 옆면
    private static final Color RADIO_DARK = new Color(0x15171B); // 구멍, 홈
    private static final Color RADIO_PART = new Color(0x3C404B); // 손잡이
    private static final Color RADIO_BUTTON = new Color(0x30343D);
    private static final Color RADIO_SHADOW = new Color(0, 0, 0, 130);
    private static final int[] RADIO_SHADOW_OFFSET = {8, 10};
    private static final int RADIO_TOP_HEIGHT = 18;
    private static final int[] RADIO_SIDE_RECT = {98, 10, 12, 190}; // 무전기 왼쪽 위 기준
    // 안테나: 고무 밑동 + 몸 + 마디 + 둥근 끝
    private static final int[] ANTENNA_BASE = {16, -26, 22, 30};
    private static final int[] ANTENNA_ROD = {21, -96, 12, 74};
    private static final Color ANTENNA_ROD_COLOR = new Color(0x1E2025);
    private static final Color ANTENNA_RING = new Color(0x2E3138);
    private static final int ANTENNA_RINGS = 5;
    private static final int ANTENNA_RING_TOP = -86;
    private static final int ANTENNA_RING_GAP = 14;
    private static final int ANTENNA_RING_THICK = 2;
    private static final int[] ANTENNA_TIP = {19, -102, 16, 14};
    // 위쪽 손잡이: 음량(톱니 홈 4개), 채널
    private static final int[] VOLUME_KNOB = {52, -22, 20, 24};
    private static final int VOLUME_GROOVES = 4;
    private static final int[] VOLUME_GROOVE = {55, -20, 2, 20}; // 첫 홈 {x, y, 너비, 높이}
    private static final int VOLUME_GROOVE_GAP = 4;
    private static final int[] CHANNEL_KNOB = {80, -16, 16, 18};
    private static final int KNOB_ARC = 6;
    // 옆 송신(PTT) 버튼
    private static final int[] PTT_BUTTON = {-6, 56, 8, 44};
    private static final Color PTT_COLOR = new Color(0x3A3E48);
    // 스피커 구멍 격자
    private static final int SPEAKER_ROWS = 5;
    private static final int SPEAKER_COLS = 6;
    private static final int[] SPEAKER_START = {18, 30};
    private static final int SPEAKER_GAP_X = 12;
    private static final int SPEAKER_GAP_Y = 11;
    private static final int SPEAKER_HOLE = 6;
    // 액정
    private static final int[] DISPLAY = {16, 94, 70, 30};
    private static final Color DISPLAY_COLOR = new Color(0x0C0E10);
    private static final Color DISPLAY_TEXT = new Color(120, 255, 160, 170); // 단말기 초록
    private static final int[][] DISPLAY_BARS = {{24, 104, 18, 10}, {46, 104, 10, 10}};
    // 버튼 3×3
    private static final int BUTTON_ROWS = 3;
    private static final int BUTTON_COLS = 3;
    private static final int[] BUTTON_START = {16, 136};
    private static final int BUTTON_GAP_X = 24;
    private static final int BUTTON_GAP_Y = 20;
    private static final int[] BUTTON_SIZE = {18, 13};
    private static final int BUTTON_ARC = 5;
    // 빨간 표시등 + 주변 옅은 빛
    private static final Color LED_GLOW = new Color(255, 70, 70, 60);
    private static final Color LED_COLOR = new Color(255, 80, 80);
    private static final int[] LED_GLOW_RECT = {76, 22, 14, 14};
    private static final int[] LED_RECT = {79, 25, 8, 8};
    // 마이크 구멍 두 개
    private static final int[][] MIC_HOLES = {{47, 196}, {55, 196}};
    private static final int MIC_HOLE = 4;
    // #endregion

    // #region 글꼴
    private static final String SANS_PATH = "/font/Pretendard-Regular.ttf";
    private static final String SERIF_PATH = "/font/NotoSerifKR-Regular.otf"; // 蒼明은 명조로만 나온다
    private static final Font HEADER_FONT = loadFont(SANS_PATH, HEADER_SIZE);
    private static final Font REQUEST_FONT = loadFont(SERIF_PATH, REQUEST_SIZE);
    private static final Font SMALL_FONT = loadFont(SERIF_PATH, SMALL_SIZE);
    private static final Font LOGO_HANJA_FONT = loadFont(SERIF_PATH, LOGO_HANJA_SIZE);
    private static final Font LOGO_HANGUL_FONT = loadFont(SERIF_PATH, LOGO_HANGUL_SIZE);
    // #endregion

    // 대본에서 읽어 둔 문장
    private final String name;
    private final String radio;
    private final String header;
    private final String request;
    private final String small;

    private final Timer waitTimer;
    private boolean captionVisible; // 무전 자막이 떠 있는지. paintComponent는 이 값만 읽는다

    /**
     * 대본에서 문장을 읽어 두고 키 입력을 준비한다. 끝나면(E나 스페이스) onFinished를 부른다.
     * onCaption은 무전 자막이 뜨는 순간 한 번 부른다 (창이 무전 잡음 소리를 넘긴다. 이 화면은 소리를 모른다)
     */
    public PrologueScreen(Script script, Runnable onCaption, Runnable onFinished) {
        name = script.get(NAME_ID);
        radio = script.get(RADIO_ID);
        header = script.get(HEADER_ID);
        request = script.get(REQUEST_ID);
        small = script.get(SMALL_ID);

        // WAIT_MILLIS 뒤에 한 번만 울려서 자막을 켠다 (setRepeats(false): 반복하지 않음)
        waitTimer =
                new Timer(
                        WAIT_MILLIS,
                        e -> {
                            captionVisible = true;
                            onCaption.run(); // 자막과 같이 무전 "치직"
                            repaint();
                        });
        waitTimer.setRepeats(false);

        setFocusable(true); // 키를 받으려면 포커스를 가질 수 있어야 한다
        enableInputMethods(false); // GamePanel과 같은 이유: 한/영 상태와 상관없이 원래 키 코드가 오게

        // KeyListener는 메서드가 3개라 어댑터로 필요한 keyPressed만 덮어쓴다
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        int key = e.getKeyCode();
                        // 자막이 뜬 뒤에만 넘긴다 (3초 기다리는 동안 눌러도 무시)
                        if (captionVisible && (key == KeyEvent.VK_E || key == KeyEvent.VK_SPACE)) {
                            captionVisible = false;
                            onFinished.run();
                        }
                    }
                });
    }

    /** 처음 상태로 되돌리고 3초 기다리기를 시작한다. 이 화면을 보여 줄 때(창이 카드를 바꿀 때) 부른다 */
    public void start() {
        captionVisible = false;
        waitTimer.restart();
        requestFocusInWindow(); // 카드를 바꾸면 포커스가 버튼에 남아 있어서 키가 안 온다
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 뒤에서 앞으로: 방 -> 뒤 서류 -> 의뢰서 -> 무전기 -> 자막
        drawRoom(g2);
        for (int[] sheet : SHEETS) {
            drawSheet(g2, sheet);
        }
        drawRequest(g2);
        drawRadio(g2);
        if (captionVisible) {
            Caption.paint(g2, SCREEN_WIDTH, SCREEN_HEIGHT, name, radio);
        }
    }

    private void drawRoom(Graphics2D g2) {
        g2.setColor(WALL);
        g2.fillRect(0, 0, SCREEN_WIDTH, DESK_Y);
        g2.setPaint(new GradientPaint(0, DESK_Y, DESK_FAR, 0, SCREEN_HEIGHT, DESK_NEAR));
        g2.fillRect(0, DESK_Y, SCREEN_WIDTH, SCREEN_HEIGHT - DESK_Y);
        g2.setColor(DESK_EDGE);
        g2.fillRect(0, DESK_Y, SCREEN_WIDTH, DESK_EDGE_HEIGHT);

        g2.setColor(LAMP_LIGHT);
        for (int i = 0; i < LAMP_LAYERS; i++) {
            int rx = LAMP_RADIUS_X - i * LAMP_STEP_X;
            int ry = LAMP_RADIUS_Y - i * LAMP_STEP_Y;
            g2.fillOval(LAMP_CENTER_X - rx, LAMP_CENTER_Y - ry, rx * 2, ry * 2);
        }
    }

    // 의뢰서 뒤에 깔린 서류 한 장. 기울인 채로 그림자, 종이, 읽히지 않는 줄
    private void drawSheet(Graphics2D g2, int[] s) {
        int x = s[0];
        int y = s[1];
        int w = SHEET_SIZE[0];
        int h = SHEET_SIZE[1];
        AffineTransform saved = g2.getTransform();
        g2.rotate(Math.toRadians(s[2]), x + w / 2.0, y + h / 2.0);

        g2.setColor(SHEET_SHADOW);
        g2.fillRect(x + SHEET_SHADOW_OFFSET[0], y + SHEET_SHADOW_OFFSET[1], w, h);
        Color light = new Color(s[3], s[3], s[3] - SHEET_TINT);
        Color dark = new Color(s[4], s[4], s[4] - SHEET_TINT);
        g2.setPaint(new GradientPaint(x, y, light, x + w, y + h, dark));
        g2.fillRect(x, y, w, h);

        g2.setColor(SHEET_LINE);
        for (int i = 0; i < SHEET_LINE_COUNT; i++) {
            int lineWidth = w - SHEET_LINE_RIGHT - (i % 3) * SHEET_LINE_JAG;
            g2.fillRect(
                    x + SHEET_LINE_LEFT,
                    y + SHEET_LINE_TOP + i * SHEET_LINE_GAP,
                    lineWidth,
                    SHEET_LINE_THICK);
        }
        g2.setTransform(saved);
    }

    // 맨 위 의뢰서: 머리글, 본문 한 줄, 읽히지 않는 줄, 맨 아래 작은 글씨, 창명 로고, 클립
    private void drawRequest(Graphics2D g2) {
        int x = PAPER[0];
        int y = PAPER[1];
        int w = PAPER[2];
        int h = PAPER[3];
        int left = x + PAPER_MARGIN;
        AffineTransform saved = g2.getTransform();
        g2.rotate(PAPER_TILT, PAPER_PIVOT[0], PAPER_PIVOT[1]);

        g2.setColor(PAPER_SHADOW);
        g2.fillRect(x + PAPER_SHADOW_OFFSET[0], y + PAPER_SHADOW_OFFSET[1], w, h);
        g2.setPaint(new GradientPaint(x, y, PAPER_LIGHT, x + w, y + h, PAPER_DARK));
        g2.fillRect(x, y, w, h);

        // 머리글: 글자를 하나씩 그리며 글자 폭 + 간격만큼 옮겨 자간을 넓힌다
        g2.setColor(HEADER_INK);
        g2.fillRect(left + HEADER_BAR[0], y + HEADER_BAR[1], HEADER_BAR[2], HEADER_BAR[3]);
        g2.setFont(HEADER_FONT);
        int cx = left + HEADER_TEXT_X;
        for (char c : header.toUpperCase().toCharArray()) {
            g2.drawString(String.valueOf(c), cx, y + HEADER_BASELINE);
            cx += g2.getFontMetrics().charWidth(c) + HEADER_SPACING;
        }
        g2.fillRect(left, y + HEADER_RULE_Y, w - PAPER_MARGIN * 2, HEADER_RULE_THICK);

        g2.setFont(REQUEST_FONT);
        g2.setColor(PAPER_INK);
        g2.drawString(request, left, y + REQUEST_BASELINE);

        g2.setColor(FILLER_LINE);
        for (int i = 0; i < FILLER_COUNT; i++) {
            boolean last = i == FILLER_COUNT - 1;
            int lineWidth = last ? FILLER_LAST_WIDTH : w - PAPER_MARGIN * 2;
            g2.fillRect(left, y + FILLER_TOP + i * FILLER_GAP, lineWidth, FILLER_THICK);
        }

        g2.setFont(SMALL_FONT);
        g2.setColor(SMALL_INK);
        g2.drawString(small, left, y + h - SMALL_BOTTOM);

        // 창명 로고: 오른쪽 맞춘 蒼明 아래에 창명을 가운데 맞춤
        g2.setColor(LOGO_COLOR);
        g2.setFont(LOGO_HANJA_FONT);
        int hanjaWidth = g2.getFontMetrics().stringWidth(LOGO_HANJA);
        int hanjaX = x + w - LOGO_RIGHT - hanjaWidth;
        int hanjaBaseline = y + h - LOGO_HANJA_BOTTOM;
        g2.drawString(LOGO_HANJA, hanjaX, hanjaBaseline);
        g2.setFont(LOGO_HANGUL_FONT);
        int hangulWidth = g2.getFontMetrics().stringWidth(LOGO_HANGUL);
        g2.drawString(
                LOGO_HANGUL,
                hanjaX + (hanjaWidth - hangulWidth) / 2,
                hanjaBaseline + LOGO_LINE_GAP);

        // 클립: 종이 왼쪽 위에 꽂힌 바깥 고리 + 안쪽 고리
        g2.setColor(CLIP_OUTER);
        fillRoundRect(g2, x, y, CLIP_OUTER_RECT, CLIP_ARC);
        g2.setColor(CLIP_INNER);
        fillRoundRect(g2, x, y, CLIP_INNER_RECT, CLIP_ARC);

        g2.setTransform(saved);
    }

    // 무전기. 위치는 모두 무전기 왼쪽 위(x, y) 기준이고, 통째로 기울여 놓는다
    private void drawRadio(Graphics2D g2) {
        int x = RADIO[0];
        int y = RADIO[1];
        int w = RADIO[2];
        int h = RADIO[3];
        AffineTransform saved = g2.getTransform();
        g2.rotate(RADIO_TILT, RADIO_PIVOT[0], RADIO_PIVOT[1]);

        g2.setColor(RADIO_SHADOW);
        g2.fillRoundRect(
                x + RADIO_SHADOW_OFFSET[0], y + RADIO_SHADOW_OFFSET[1], w, h, RADIO_ARC, RADIO_ARC);

        // 안테나
        g2.setColor(RADIO_DARK);
        fillRoundRect(g2, x, y, ANTENNA_BASE, KNOB_ARC);
        g2.setColor(ANTENNA_ROD_COLOR);
        fillRoundRect(g2, x, y, ANTENNA_ROD, ANTENNA_ROD[2]);
        g2.setColor(ANTENNA_RING);
        for (int i = 0; i < ANTENNA_RINGS; i++) {
            g2.fillRect(
                    x + ANTENNA_ROD[0],
                    y + ANTENNA_RING_TOP + i * ANTENNA_RING_GAP,
                    ANTENNA_ROD[2],
                    ANTENNA_RING_THICK);
        }
        g2.fillOval(x + ANTENNA_TIP[0], y + ANTENNA_TIP[1], ANTENNA_TIP[2], ANTENNA_TIP[3]);

        // 위쪽 손잡이
        g2.setColor(RADIO_PART);
        fillRoundRect(g2, x, y, VOLUME_KNOB, KNOB_ARC);
        fillRoundRect(g2, x, y, CHANNEL_KNOB, KNOB_ARC);
        g2.setColor(RADIO_DARK);
        for (int i = 0; i < VOLUME_GROOVES; i++) {
            g2.fillRect(
                    x + VOLUME_GROOVE[0] + i * VOLUME_GROOVE_GAP,
                    y + VOLUME_GROOVE[1],
                    VOLUME_GROOVE[2],
                    VOLUME_GROOVE[3]);
        }

        // 몸체, 윗면, 옆면, 송신 버튼
        g2.setColor(RADIO_BODY);
        g2.fillRoundRect(x, y, w, h, RADIO_ARC, RADIO_ARC);
        g2.setColor(RADIO_TOP);
        g2.fillRoundRect(x, y, w, RADIO_TOP_HEIGHT, RADIO_TOP_HEIGHT, RADIO_TOP_HEIGHT);
        g2.setColor(RADIO_SIDE);
        fillRoundRect(g2, x, y, RADIO_SIDE_RECT, KNOB_ARC * 2);
        g2.setColor(PTT_COLOR);
        fillRoundRect(g2, x, y, PTT_BUTTON, KNOB_ARC);

        // 스피커 구멍 격자
        g2.setColor(RADIO_DARK);
        for (int r = 0; r < SPEAKER_ROWS; r++) {
            for (int c = 0; c < SPEAKER_COLS; c++) {
                g2.fillOval(
                        x + SPEAKER_START[0] + c * SPEAKER_GAP_X,
                        y + SPEAKER_START[1] + r * SPEAKER_GAP_Y,
                        SPEAKER_HOLE,
                        SPEAKER_HOLE);
            }
        }

        // 액정 (글자 대신 초록 막대)
        g2.setColor(DISPLAY_COLOR);
        fillRoundRect(g2, x, y, DISPLAY, KNOB_ARC);
        g2.setColor(DISPLAY_TEXT);
        for (int[] bar : DISPLAY_BARS) {
            g2.fillRect(x + bar[0], y + bar[1], bar[2], bar[3]);
        }

        // 버튼 3×3
        g2.setColor(RADIO_BUTTON);
        for (int r = 0; r < BUTTON_ROWS; r++) {
            for (int c = 0; c < BUTTON_COLS; c++) {
                g2.fillRoundRect(
                        x + BUTTON_START[0] + c * BUTTON_GAP_X,
                        y + BUTTON_START[1] + r * BUTTON_GAP_Y,
                        BUTTON_SIZE[0],
                        BUTTON_SIZE[1],
                        BUTTON_ARC,
                        BUTTON_ARC);
            }
        }

        // 빨간 표시등: 옅은 빛을 먼저 크게, 그 위에 진한 점
        g2.setColor(LED_GLOW);
        g2.fillOval(x + LED_GLOW_RECT[0], y + LED_GLOW_RECT[1], LED_GLOW_RECT[2], LED_GLOW_RECT[3]);
        g2.setColor(LED_COLOR);
        g2.fillOval(x + LED_RECT[0], y + LED_RECT[1], LED_RECT[2], LED_RECT[3]);

        // 마이크 구멍
        g2.setColor(RADIO_DARK);
        for (int[] hole : MIC_HOLES) {
            g2.fillOval(x + hole[0], y + hole[1], MIC_HOLE, MIC_HOLE);
        }

        g2.setTransform(saved);
    }

    // 기준점(ox, oy)에서 {x, y, 너비, 높이}만큼 떨어진 둥근 사각형
    private static void fillRoundRect(Graphics2D g2, int ox, int oy, int[] rect, int arc) {
        g2.fillRoundRect(ox + rect[0], oy + rect[1], rect[2], rect[3], arc, arc);
    }

    // Clue.loadFont와 같은 방식. 글꼴 파일을 못 읽으면 기본 글꼴을 써서 게임이 멈추지 않게 한다
    private static Font loadFont(String path, int size) {
        try (InputStream in = PrologueScreen.class.getResourceAsStream(path)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) size);
            }
        } catch (Exception e) {
            // 글꼴을 못 읽으면 아래 기본 글꼴을 쓴다
        }
        return new Font("Serif", Font.PLAIN, size);
    }
}

package bluehour.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class Menu extends JPanel {

    // #region 크기와 위치
    // 버튼
    private static final int BUTTON_WIDTH = 220;
    private static final int BUTTON_HEIGHT = 50;
    private static final int BUTTON_GAP = 70; // 버튼 사이 세로 간격
    private static final int BUTTON_FONT_SIZE = 18;

    // 제목, 부제목
    private static final int TITLE_HEIGHT = 80;
    private static final int TITLE_FONT_SIZE = 60;
    private static final int TITLE_SUBTITLE_GAP = 75; // 제목 위쪽에서 부제목 위쪽까지 거리
    private static final int SUBTITLE_HEIGHT = 30;
    private static final int SUBTITLE_FONT_SIZE = 16;

    // 화면 높이에 대한 비율 (0.0 = 맨 위, 1.0 = 맨 아래)
    private static final double HORIZON_START_RATIO = 0.45; // 지평선 그라데이션 시작
    private static final double HORIZON_END_RATIO = 0.85; // 지평선 그라데이션 끝
    private static final double SUN_Y_RATIO = 0.68; // 태양 위쪽 끝
    private static final double GROUND_Y_RATIO = 0.82; // 지면

    // 태양
    private static final int SUN_SIZE_DIVISOR = 4; // 태양 지름 = 화면 짧은 변 / 4
    private static final int HALO_STEP = 18; // 빛 번짐 한 겹이 바로 안쪽 원보다 바깥으로 나온 거리
    private static final int SUN_CORE_INSET = 8; // 안쪽 밝은 원이 태양 안으로 들어간 거리

    // 건물 (높이는 지면에서 위로 잰 값)
    private static final int LEFT_BUILDING_HEIGHT = 100;
    private static final int RIGHT_BUILDING_HEIGHT = 140;

    // 창문 (행 위치는 지면에서 위로 잰 값)
    private static final int WINDOW_WIDTH = 12;
    private static final int WINDOW_HEIGHT = 18;
    private static final int WINDOW_GAP = 35; // 창문 사이 가로 간격
    private static final int WINDOW_START_PADDING = 20; // 건물 왼쪽 벽에서 첫 창문까지
    private static final int LEFT_WINDOW_END_PADDING = 10; // 왼쪽 건물 오른쪽 벽 여백
    private static final int RIGHT_WINDOW_END_PADDING = 20; // 오른쪽 건물 오른쪽 벽 여백
    private static final int LEFT_WINDOW_TOP_ROW = 80;
    private static final int LEFT_WINDOW_BOTTOM_ROW = 45;
    private static final int RIGHT_WINDOW_TOP_ROW = 120;
    private static final int RIGHT_WINDOW_BOTTOM_ROW = 85;
    // #endregion

    // #region 색
    // 색 (r, g, b) 또는 (r, g, b, 투명도). 투명도는 0 = 완전 투명, 255 = 불투명
    private static final Color SUBTITLE_COLOR = new Color(180, 190, 205);
    private static final Color SKY_TOP_COLOR = new Color(70, 140, 230);
    private static final Color SKY_BOTTOM_COLOR = new Color(255, 140, 0);
    private static final Color HORIZON_START_COLOR = new Color(60, 120, 210, 0);
    private static final Color HORIZON_END_COLOR = new Color(60, 120, 210, 140);
    private static final Color OUTER_HALO_COLOR = new Color(255, 195, 120, 60);
    private static final Color INNER_HALO_COLOR = new Color(255, 210, 140, 120);
    private static final Color SUN_COLOR = new Color(255, 210, 140);
    private static final Color SUN_CORE_COLOR = new Color(255, 240, 170, 220);
    private static final Color GROUND_COLOR = new Color(8, 15, 28);
    private static final Color WINDOW_COLOR = new Color(190, 125, 95, 90);
    private static final Color BUTTON_COLOR = new Color(128, 128, 128, 110);
    private static final Color BUTTON_HOVER_COLOR = new Color(160, 160, 160, 150);
    private static final Color BUTTON_PRESSED_COLOR = new Color(90, 90, 90, 170);
    // #endregion

    // #region 버튼
    private final JButton startButton;
    private final JButton settingsButton;
    private final JButton exitButton;

    // #endregion

    public Menu(int width, int height) {
        setLayout(null); // 자동배치를 끄고 좌표로 직접 배치
        setOpaque(false); // 패널 배경 투명 처리
        setBounds(0, 0, width, height); // 패널 위치와 크기를 창 전체로 설정

        JLabel title = new JLabel("BLUE HOUR");
        title.setBounds(0, height / 4, width, TITLE_HEIGHT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, TITLE_FONT_SIZE));
        title.setForeground(Color.WHITE);
        add(title);

        JLabel subTitle = new JLabel("ESCAPE BEFORE SUNRISE");
        subTitle.setBounds(0, height / 4 + TITLE_SUBTITLE_GAP, width, SUBTITLE_HEIGHT);
        subTitle.setHorizontalAlignment(SwingConstants.CENTER);
        subTitle.setForeground(SUBTITLE_COLOR);
        subTitle.setFont(new Font("SansSerif", Font.PLAIN, SUBTITLE_FONT_SIZE));
        add(subTitle);

        // 버튼 생성 (실제로 새 버튼을 만들어 반환)
        startButton = createButton("START");
        settingsButton = createButton("SETTINGS");
        exitButton = createButton("EXIT");

        int buttonX = (width - BUTTON_WIDTH) / 2;
        int buttonY = height / 2;

        startButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        settingsButton.setBounds(buttonX, buttonY + BUTTON_GAP, BUTTON_WIDTH, BUTTON_HEIGHT);
        exitButton.setBounds(buttonX, buttonY + BUTTON_GAP * 2, BUTTON_WIDTH, BUTTON_HEIGHT);

        add(startButton);
        add(settingsButton);
        add(exitButton);
    }

    /** 패널이 화면에 그려질때마다 호출된다. */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create(); // 고급 그리기 도구로 복사본 생성 (원본 설정 보호)
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON); // 원,곡선 가장자리 계단현상 처리

        int width = getWidth();
        int height = getHeight();

        // 배경 그라데이션 (위 파랑 -> 아래 주황)
        g2.setPaint(new GradientPaint(0, 0, SKY_TOP_COLOR, 0, height, SKY_BOTTOM_COLOR));
        g2.fillRect(0, 0, width, height); // 패널 전체를 채운다.

        // 지평선 부근 파란 그라데이션 (투명 -> 반투명 파랑)
        int horizonStartY = (int) (height * HORIZON_START_RATIO);
        int horizonEndY = (int) (height * HORIZON_END_RATIO);
        g2.setPaint(
                new GradientPaint(
                        0, horizonStartY, HORIZON_START_COLOR, 0, horizonEndY, HORIZON_END_COLOR));
        g2.fillRect(0, horizonStartY, width, horizonEndY - horizonStartY);

        // 태양 위치
        int sunSize = Math.min(width, height) / SUN_SIZE_DIVISOR;
        int sunX = (width - sunSize) / 2;
        int sunY = (int) (height * SUN_Y_RATIO);

        // 태양 주변의 빛 번짐 효과를 위해 여러 겹의 반투명 원을 그린다.
        // 한 겹마다 HALO_STEP만큼 바깥으로 나온다. 위·아래·왼쪽·오른쪽 모두 나오므로 지름은 2배만큼 커진다.
        int outerHalo = HALO_STEP * 2; // 바깥 번짐은 두 겹째
        g2.setColor(OUTER_HALO_COLOR);
        g2.fillOval(
                sunX - outerHalo,
                sunY - outerHalo,
                sunSize + outerHalo * 2,
                sunSize + outerHalo * 2);

        int innerHalo = HALO_STEP; // 안쪽 번짐은 한 겹째
        g2.setColor(INNER_HALO_COLOR);
        g2.fillOval(
                sunX - innerHalo,
                sunY - innerHalo,
                sunSize + innerHalo * 2,
                sunSize + innerHalo * 2);

        // 태양 본체
        g2.setColor(SUN_COLOR);
        g2.fillOval(sunX, sunY, sunSize, sunSize);

        // 태양 안쪽의 밝은 원 (양쪽에서 SUN_CORE_INSET만큼 들어가므로 지름은 2배만큼 작아진다)
        g2.setColor(SUN_CORE_COLOR);
        g2.fillOval(
                sunX + SUN_CORE_INSET,
                sunY + SUN_CORE_INSET,
                sunSize - SUN_CORE_INSET * 2,
                sunSize - SUN_CORE_INSET * 2);

        // 대학 건물
        int groundY = (int) (height * GROUND_Y_RATIO); // 지면 높이

        g2.setColor(GROUND_COLOR);
        g2.fillRect(0, groundY, width, height - groundY); // 지면
        g2.fillRect(0, groundY - LEFT_BUILDING_HEIGHT, width / 4, LEFT_BUILDING_HEIGHT); // 왼쪽 건물
        g2.fillRect(
                width * 3 / 4,
                groundY - RIGHT_BUILDING_HEIGHT,
                width / 4,
                RIGHT_BUILDING_HEIGHT); // 오른쪽 건물

        // 창문 (건물 안에서 WINDOW_GAP 간격으로 가로 반복, 건물마다 두 줄)
        g2.setColor(WINDOW_COLOR);
        for (int x = WINDOW_START_PADDING;
                x < width / 4 - LEFT_WINDOW_END_PADDING;
                x += WINDOW_GAP) {
            g2.fillRect(x, groundY - LEFT_WINDOW_TOP_ROW, WINDOW_WIDTH, WINDOW_HEIGHT);
            g2.fillRect(x, groundY - LEFT_WINDOW_BOTTOM_ROW, WINDOW_WIDTH, WINDOW_HEIGHT);
        }
        for (int x = width * 3 / 4 + WINDOW_START_PADDING;
                x < width - RIGHT_WINDOW_END_PADDING;
                x += WINDOW_GAP) {
            g2.fillRect(x, groundY - RIGHT_WINDOW_TOP_ROW, WINDOW_WIDTH, WINDOW_HEIGHT);
            g2.fillRect(x, groundY - RIGHT_WINDOW_BOTTOM_ROW, WINDOW_WIDTH, WINDOW_HEIGHT);
        }

        g2.dispose();
    }

    /** 반투명 배경을 직접 그리는 버튼 */
    public static JButton createButton(String text) {
        JButton button =
                new JButton(text) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                        Color bg;
                        if (getModel().isPressed()) { // 커서로 클릭한 상태
                            bg = BUTTON_PRESSED_COLOR;
                        } else if (getModel().isRollover()) { // 커서가 버튼위에 있는 상태
                            bg = BUTTON_HOVER_COLOR;
                        } else {
                            bg = BUTTON_COLOR;
                        }
                        g2.setColor(bg);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        g2.dispose();

                        super.paintComponent(g); // 글자는 부모가 그림
                    }
                };
        decorateButton(button);
        return button;
    }

    /** 버튼 글자, 폰트, 테두리, 포커스 등 공통 스타일을 적용한다. */
    public static void decorateButton(JButton button) {
        if (button == null) {
            return;
        }
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, BUTTON_FONT_SIZE));

        // 배경은 paintComponent에서 직접 그리므로 모두 꺼둔다
        button.setOpaque(false); // 버튼을 투명 취급 (잔상/겹침 방지)
        button.setContentAreaFilled(false); // 배경
        button.setBorder(BorderFactory.createEmptyBorder()); // 테두리 빈값
        button.setBorderPainted(false); // 테두리
        button.setFocusPainted(false); // 클릭 후 생기는 점선 포커스 표시

        button.setRolloverEnabled(true); // 커서 올린 상태 감지
        button.setCursor(new Cursor(Cursor.HAND_CURSOR)); // 커서 모양
    }

    // Getter
    public JButton getStartButton() {
        return startButton;
    }

    public JButton getSettingsButton() {
        return settingsButton;
    }

    public JButton getExitButton() {
        return exitButton;
    }
}

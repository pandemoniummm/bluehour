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

    private final JButton startButton;
    private final JButton settingsButton;
    private final JButton exitButton;

    public Menu(int width, int height) {
        setLayout(null); // 자동배치를 끄고 좌표로 직접 배치
        setOpaque(false); // 패널 배경 투명 처리
        setBounds(0, 0, width, height); // 패널 위치와 크기를 창 전체로 설정

        JLabel title = new JLabel("BLUE HOUR");
        title.setBounds(0, height / 4, width, 80);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 60));
        title.setForeground(Color.WHITE);
        add(title);

        JLabel subTitle = new JLabel("ESCAPE BEFORE SUNRISE");
        subTitle.setBounds(0, height / 4 + 75, width, 30);
        subTitle.setHorizontalAlignment(SwingConstants.CENTER);
        subTitle.setForeground(new Color(180, 190, 205));
        subTitle.setFont(new Font("SansSerif", Font.PLAIN, 16));
        add(subTitle);

        // 버튼 생성 (실제로 새 버튼을 만들어 반환)
        startButton = createButton("START");
        settingsButton = createButton("SETTINGS");
        exitButton = createButton("EXIT");

        int buttonX = (width - 220) / 2;
        int buttonY = height / 2;

        startButton.setBounds(buttonX, buttonY, 220, 50);
        settingsButton.setBounds(buttonX, buttonY + 70, 220, 50);
        exitButton.setBounds(buttonX, buttonY + 140, 220, 50);

        add(startButton);
        add(settingsButton);
        add(exitButton);
    }

    // 패널이 화면에 그려질때마다 호출된다.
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
        g2.setPaint(
                new GradientPaint( // 그라데이션 생성
                        0,
                        0,
                        new Color(70, 140, 230), // 시작점
                        0,
                        height,
                        new Color(255, 140, 0))); // 끝점
        g2.fillRect(0, 0, width, height); // 패널 전체를 채운다.

        // 지평선 부근 파란 그라데이션
        g2.setPaint(
                new GradientPaint(
                        0, // 시작 X좌표
                        (int) (height * 0.45), // 시작 Y좌표
                        new Color(60, 120, 210, 0), // 시작 색
                        0, // 끝 X좌표
                        (int) (height * 0.85), // 끝 Y좌표
                        new Color(60, 120, 210, 140))); // 끝 색
        g2.fillRect(0, (int) (height * 0.45), width, (int) (height * 0.4)); // 45% ~ 85% 높이 영역을 채운다.

        // 태양 위치
        int sunSize = Math.min(width, height) / 4;
        int sunX = (width - sunSize) / 2;
        int sunY = (int) (height * 0.68);

        // 태양 주변의 빛 번짐 효과를 위해 여러 겹의 반투명 원을 그린다.
        g2.setColor(new Color(255, 195, 120, 60));
        g2.fillOval(sunX - 35, sunY - 35, sunSize + 70, sunSize + 70);

        g2.setColor(new Color(255, 210, 140, 120));
        g2.fillOval(sunX - 15, sunY - 15, sunSize + 40, sunSize + 40);

        // 태양 본체
        g2.setColor(new Color(255, 210, 140));
        g2.fillOval(sunX, sunY, sunSize, sunSize);

        g2.setColor(new Color(255, 240, 170, 220));
        g2.fillOval(sunX + 8, sunY + 8, sunSize - 16, sunSize - 16);

        // 대학 건물
        int groundY = (int) (height * 0.82); // 지면 높이

        g2.setColor(new Color(8, 15, 28));
        g2.fillRect(0, groundY, width, height - groundY); // 지면
        g2.fillRect(0, groundY - 100, width / 4, 100); // 왼쪽 건물
        g2.fillRect(width * 3 / 4, groundY - 140, width / 4, 140); // 오른쪽 건물

        // 창문
        g2.setColor(new Color(190, 125, 95, 90));
        for (int x = 20; x < width / 4 - 10; x += 35) { // 왼쪽 건물 안에서 35px 간격으로 가로 반복
            g2.fillRect(x, groundY - 80, 12, 18);
            g2.fillRect(x, groundY - 45, 12, 18);
        }
        for (int x = width * 3 / 4 + 20; x < width - 20; x += 35) {
            g2.fillRect(x, groundY - 120, 12, 18);
            g2.fillRect(x, groundY - 85, 12, 18);
        }

        g2.dispose();
    }

    // 반투명 배경을 직접 그리는 버튼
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
                            bg = new Color(90, 90, 90, 170);
                        } else if (getModel().isRollover()) { // 커서가 버튼위에 있는 상태
                            bg = new Color(160, 160, 160, 150);
                        } else {
                            bg = new Color(128, 128, 128, 110);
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

    // 버튼 글자, 폰트, 테두리, 포커스 등 공통 스타일을 적용한다.
    public static void decorateButton(JButton button) {
        if (button == null) {
            return;
        }
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 18));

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

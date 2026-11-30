package bluehour.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** ESC를 눌렀을 때 게임 화면 위에 덮어 보여 주는 일시정지 화면. 로직은 GamePanel이 연결한다. */
public class Pause extends JPanel {

    // #region 상수
    // 게임 화면이 비쳐 보이도록 알파가 있는 어두운 막
    private static final Color SHADE = new Color(0, 0, 0, 160);
    private static final int BUTTON_WIDTH = 220;
    private static final int BUTTON_HEIGHT = 50;
    private static final int BUTTON_GAP = 70;
    private static final int TITLE_HEIGHT = 70;
    private static final int TITLE_FONT_SIZE = 50;
    private static final int TITLE_BUTTON_GAP = 30;
    // #endregion

    // #region 버튼
    private final JButton resumeButton;
    private final JButton settingsButton;
    private final JButton exitButton;

    // #endregion

    public Pause(int width, int height) {
        setLayout(null); // 자동배치를 끄고 좌표로 직접 배치
        setOpaque(false); // 배경(막)은 paintComponent에서 직접 그리므로 투명 처리
        setBounds(0, 0, width, height); // 패널 위치와 크기를 창 전체로 설정

        // 제목 + 버튼 3개를 한 묶음으로 보고 화면 세로 중앙에 맞춘다
        int blockHeight = TITLE_HEIGHT + TITLE_BUTTON_GAP + BUTTON_GAP * 2 + BUTTON_HEIGHT;
        int top = (height - blockHeight) / 2;

        JLabel title = new JLabel("PAUSED", SwingConstants.CENTER);
        title.setBounds(0, top, width, TITLE_HEIGHT);
        title.setFont(new Font("Serif", Font.BOLD, TITLE_FONT_SIZE));
        title.setForeground(Color.WHITE);
        add(title);

        resumeButton = createPauseButton("RESUME");
        settingsButton = createPauseButton("SETTINGS");
        exitButton = createPauseButton("EXIT");

        int buttonX = (width - BUTTON_WIDTH) / 2;
        int buttonY = top + TITLE_HEIGHT + TITLE_BUTTON_GAP;

        resumeButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        settingsButton.setBounds(buttonX, buttonY + BUTTON_GAP, BUTTON_WIDTH, BUTTON_HEIGHT);
        exitButton.setBounds(buttonX, buttonY + BUTTON_GAP * 2, BUTTON_WIDTH, BUTTON_HEIGHT);

        add(resumeButton);
        add(settingsButton);
        add(exitButton);
    }

    // pause 화면 전용 버튼
    private static JButton createPauseButton(String text) {
        JButton button = Menu.createButton(text); // 메뉴와 같은 버튼 스타일
        button.setFocusable(false); // 클릭해도 키보드 포커스를 가져가지 않게 함 (ESC로 계속 닫을 수 있도록)
        return button;
    }

    /** 패널이 그려질 때마다 호출 (뒤 어두운 막 담당) */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(SHADE); // 반투명 검정
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    public JButton getResumeButton() {
        return resumeButton;
    }

    public JButton getSettingsButton() {
        return settingsButton;
    }

    public JButton getExitButton() {
        return exitButton;
    }
}

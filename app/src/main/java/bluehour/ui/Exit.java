package bluehour.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * 종료 확인 화면. 게임 화면 위에 덮어서 보여 주는 판이다(Pause와 같은 방식).
 * 메뉴의 EXIT와 일시정지의 EXIT가 같이 쓰고, 생성할 때 넘기는 문구만 다르다.
 * Yes/No를 눌렀을 때 할 일은 부르는 쪽(GameWindow, GamePanel)이 getter로 버튼을 꺼내 붙인다.
 */
public class Exit extends JPanel {

    // #region 상수
    // 부르는 쪽이 생성자에 넘기는 문구
    public static final String QUIT_GAME_MESSAGE = "게임을 종료하시겠습니까?";
    public static final String TO_MAIN_MENU_MESSAGE = "메인메뉴 화면으로 나가시겠습니까?";

    private static final String TITLE = "exit";

    private static final Color DIM = new Color(0, 0, 0, 225); // 뒤의 화면을 가리는 막
    private static final Color BACKGROUND = new Color(8, 15, 28); // 가운데 상자 색
    private static final Color TITLE_BAR = new Color(60, 70, 90); // 상자 위쪽 제목 줄 색

    private static final int TITLE_LEFT_PADDING = 10; // 상자 위쪽 제목 줄에서 "exit" 글자 왼쪽 여백
    private static final int BOX_WIDTH = 420;
    private static final int BOX_HEIGHT = 190;
    private static final int TITLE_BAR_HEIGHT = 28;
    private static final int TITLE_FONT_SIZE = 14;
    private static final int MESSAGE_FONT_SIZE = 20;
    private static final int MESSAGE_HEIGHT = 80;
    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 44;
    private static final int BUTTON_GAP = 30;
    private static final int BUTTON_TOP_GAP = 12; // 문구 아래 ~ 버튼 위 여백

    private static final Font TITLE_FONT = new Font("SansSerif", Font.PLAIN, TITLE_FONT_SIZE);
    // #endregion

    // #region 부품
    private final int boxX; // 가운데 상자의 왼쪽 위 좌표 (paintComponent에서도 씀)
    private final int boxY;
    private final JButton yesButton;
    private final JButton noButton;

    // #endregion

    public Exit(int width, int height, String message) {
        setLayout(null);
        setOpaque(false);
        setBounds(0, 0, width, height);

        // 뒤 화면으로 클릭이 새지 않게 막는다.
        addMouseListener(new MouseAdapter() {});

        // 가운데 상자 위치
        boxX = (width - BOX_WIDTH) / 2;
        boxY = (height - BOX_HEIGHT) / 2;

        JLabel messageLabel = new JLabel(message, SwingConstants.CENTER);
        messageLabel.setBounds(boxX, boxY + TITLE_BAR_HEIGHT, BOX_WIDTH, MESSAGE_HEIGHT);
        messageLabel.setFont(new Font("SansSerif", Font.BOLD, MESSAGE_FONT_SIZE));
        messageLabel.setForeground(Color.WHITE);
        add(messageLabel);

        yesButton = createExitButton("Yes");
        noButton = createExitButton("No");

        int buttonsWidth = BUTTON_WIDTH * 2 + BUTTON_GAP;
        int buttonX = boxX + (BOX_WIDTH - buttonsWidth) / 2;
        int buttonY = boxY + TITLE_BAR_HEIGHT + MESSAGE_HEIGHT + BUTTON_TOP_GAP;

        yesButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        noButton.setBounds(
                buttonX + BUTTON_WIDTH + BUTTON_GAP, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        add(yesButton);
        add(noButton);
    }

    // exit 화면의 Yes/No 버튼을 생성하는 메서드
    private static JButton createExitButton(String text) {
        JButton button = Menu.createButton(text); // 메뉴와 같은 버튼 스타일
        button.setFocusable(false);

        return button;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // 화면 전체를 어둡게 덮는다
        g.setColor(DIM);
        g.fillRect(0, 0, getWidth(), getHeight());

        // 가운데 상자
        g.setColor(BACKGROUND);
        g.fillRect(boxX, boxY, BOX_WIDTH, BOX_HEIGHT);

        // 상자 위쪽 제목 줄과 "exit" 글자
        g.setColor(TITLE_BAR);
        g.fillRect(boxX, boxY, BOX_WIDTH, TITLE_BAR_HEIGHT);
        g.setColor(Color.WHITE);
        g.setFont(TITLE_FONT);
        FontMetrics fm = g.getFontMetrics(); // 현재 폰트의 크기 정보를 얻는다. 교재 범위 확인 필요
        int textY =
                boxY
                        + (TITLE_BAR_HEIGHT + fm.getAscent() - fm.getDescent())
                                / 2; // 제목 줄 세로 가운데에 오도록 기준선 y 좌표를 구한다.
        g.drawString(TITLE, boxX + TITLE_LEFT_PADDING, textY);
    }

    public JButton getYesButton() {
        return yesButton;
    }

    public JButton getNoButton() {
        return noButton;
    }
}

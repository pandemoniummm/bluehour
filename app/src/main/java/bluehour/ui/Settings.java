package bluehour.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;

/**
 * 설정 화면. 전체 음량, 배경음, 효과음, 감도를 슬라이더로 조절한다.
 * 이 클래스는 값을 들고 있기만 한다. 켤 때와 BACK 때 GameWindow가 getter로 읽어 게임(소리 크기, 회전 속도)에 넘긴다.
 */
public class Settings extends JPanel {

    // #region 슬라이더 범위
    // 슬라이더 범위와 기본값 (0~100)
    private static final int VOLUME_MIN = 0;
    private static final int VOLUME_MAX = 100;
    private static final int MASTER_DEFAULT = 80;
    private static final int BGM_DEFAULT = 70;
    private static final int SFX_DEFAULT = 80;
    // 감도는 0이면 회전이 멈추므로 1부터. 기본값 50이 "보통"(배율 1.0)이다.
    private static final int SENSITIVITY_MIN = 1;
    private static final int SENSITIVITY_MAX = 100;
    public static final int SENSITIVITY_DEFAULT = 50;
    // #endregion

    // #region 화면 배치
    // 화면 배치
    private static final Color BACKGROUND = new Color(8, 15, 28);
    private static final int TITLE_HEIGHT = 70;
    private static final int TITLE_FONT_SIZE = 40;
    private static final int TITLE_ROWS_GAP = 30;
    private static final int ROW_HEIGHT = 55;
    private static final int ROWS_BUTTON_GAP = 30;
    private static final int LABEL_WIDTH = 130;
    private static final int SLIDER_WIDTH = 280;
    private static final int VALUE_WIDTH = 50;
    private static final int COLUMN_GAP = 10;
    private static final int BUTTON_WIDTH = 220;
    private static final int BUTTON_HEIGHT = 50;
    private static final Font ROW_FONT = new Font("SansSerif", Font.BOLD, 18);
    // #endregion

    // #region 부품
    private final JSlider masterSlider;
    private final JSlider bgmSlider;
    private final JSlider sfxSlider;
    private final JSlider sensitivitySlider;
    private final JButton backButton;

    // #endregion

    public Settings(int width, int height) {
        setLayout(null);
        setOpaque(false);
        setBounds(0, 0, width, height);

        masterSlider = createSlider(VOLUME_MIN, VOLUME_MAX, MASTER_DEFAULT);
        bgmSlider = createSlider(VOLUME_MIN, VOLUME_MAX, BGM_DEFAULT);
        sfxSlider = createSlider(VOLUME_MIN, VOLUME_MAX, SFX_DEFAULT);
        sensitivitySlider = createSlider(SENSITIVITY_MIN, SENSITIVITY_MAX, SENSITIVITY_DEFAULT);

        // 제목 + 슬라이더 4줄 + 버튼을 한 묶음으로 보고 화면 세로 중앙에 맞춘다
        int blockHeight =
                TITLE_HEIGHT + TITLE_ROWS_GAP + ROW_HEIGHT * 4 + ROWS_BUTTON_GAP + BUTTON_HEIGHT;
        int top = (height - blockHeight) / 2;

        JLabel title = new JLabel("SETTINGS", SwingConstants.CENTER);
        title.setBounds(0, top, width, TITLE_HEIGHT);
        title.setFont(new Font("Serif", Font.BOLD, TITLE_FONT_SIZE));
        title.setForeground(Color.WHITE);
        add(title);

        int rowY = top + TITLE_HEIGHT + TITLE_ROWS_GAP;
        addRow("전체 음량", masterSlider, width, rowY);
        addRow("배경음", bgmSlider, width, rowY + ROW_HEIGHT);
        addRow("효과음", sfxSlider, width, rowY + ROW_HEIGHT * 2);
        addRow("감도", sensitivitySlider, width, rowY + ROW_HEIGHT * 3);

        backButton = Menu.createButton("BACK"); // 메뉴와 같은 버튼 스타일
        backButton.setBounds(
                (width - BUTTON_WIDTH) / 2,
                rowY + ROW_HEIGHT * 4 + ROWS_BUTTON_GAP,
                BUTTON_WIDTH,
                BUTTON_HEIGHT);
        add(backButton);
    }

    private static JSlider createSlider(int min, int max, int value) {
        JSlider slider = new JSlider(min, max, value);
        slider.setOpaque(false);
        return slider;
    }

    /** 한 줄: [이름] [슬라이더] [현재 값]. 슬라이더를 움직이면 값 글자도 같이 바뀐다. */
    private void addRow(String name, JSlider slider, int width, int y) {
        int left = (width - (LABEL_WIDTH + SLIDER_WIDTH + VALUE_WIDTH + COLUMN_GAP * 2)) / 2;

        JLabel label = new JLabel(name);
        label.setBounds(left, y, LABEL_WIDTH, ROW_HEIGHT);
        label.setFont(ROW_FONT);
        label.setForeground(Color.WHITE);
        add(label);

        slider.setBounds(left + LABEL_WIDTH + COLUMN_GAP, y, SLIDER_WIDTH, ROW_HEIGHT);
        add(slider);

        JLabel value = new JLabel(String.valueOf(slider.getValue()), SwingConstants.RIGHT);
        value.setBounds(
                left + LABEL_WIDTH + COLUMN_GAP + SLIDER_WIDTH + COLUMN_GAP,
                y,
                VALUE_WIDTH,
                ROW_HEIGHT);
        value.setFont(ROW_FONT);
        value.setForeground(Color.WHITE);
        add(value);

        slider.addChangeListener(e -> value.setText(String.valueOf(slider.getValue())));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    // 슬라이더 값 그대로 (0~100)
    public int getMasterVolume() {
        return masterSlider.getValue();
    }

    public int getBgmVolume() {
        return bgmSlider.getValue();
    }

    public int getSfxVolume() {
        return sfxSlider.getValue();
    }

    public int getSensitivity() {
        return sensitivitySlider.getValue();
    }

    /** 배경음이 실제로 나갈 크기(0.0~1.0). 전체 음량 x 배경음. */
    public double getBgmGain() {
        return gain(getMasterVolume(), getBgmVolume());
    }

    /** 효과음이 실제로 나갈 크기(0.0~1.0). 전체 음량 x 효과음. */
    public double getSfxGain() {
        return gain(getMasterVolume(), getSfxVolume());
    }

    private static double gain(int master, int part) {
        return (double) master / VOLUME_MAX * part / VOLUME_MAX;
    }

    public JButton getBackButton() {
        return backButton;
    }
}

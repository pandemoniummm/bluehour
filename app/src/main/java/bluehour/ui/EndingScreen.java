package bluehour.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

// TODO: 민지 엔딩 화면이 오면 바꾼다
/** 임시 엔딩 화면: 검은 바탕 가운데에 글자 하나. */
public class EndingScreen extends JPanel {
    // #region 상수
    private static final String TITLE = "THE END";
    private static final int TITLE_FONT_SIZE = 50;

    private static final Color BACKGROUND_COLOR = new Color(0x000000);
    private static final Color TEXT_COLOR = new Color(0xFFFFFF);

    // #endregion

    public EndingScreen() {
        setLayout(new BorderLayout());
        setBackground(BACKGROUND_COLOR);
        JLabel titleLabel = new JLabel(TITLE, SwingConstants.CENTER);
        titleLabel.setForeground(TEXT_COLOR);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, TITLE_FONT_SIZE));
        add(titleLabel, BorderLayout.CENTER);
    }
}

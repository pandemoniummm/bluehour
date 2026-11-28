package bluehour.ui;

import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;

// 개발용 미리보기: 화면(JPanel) 하나만 창에 띄워 본다. 게임 실행은 App.
// 보고 싶은 화면으로 아래 한 줄만 바꿔서 Ctrl+F5
public class UiPreview {
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;

    public static void main(String[] args) {
        // Pause, Settings로 바꿔 가며 보기
        JPanel screen = new Menu(WIDTH, HEIGHT);

        JFrame frame = new JFrame("UI 미리보기");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        screen.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        frame.add(screen);
        frame.pack(); // 안쪽이 정확히 1280×720이 되게 (setSize는 제목 표시줄 포함)
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}

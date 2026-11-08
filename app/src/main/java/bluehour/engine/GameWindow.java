package bluehour.engine;

import javax.swing.JFrame;

// 메인 게임 창. GameWindow는 JFrame 창 정의만, 안의 내용물은 GamePanel이 그린다.
public class GameWindow extends JFrame {
    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 720;

    public GameWindow() {
        super("BLUE HOUR");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setResizable(false); // 창 크기 조절 금지
        setLocationRelativeTo(null); // 화면 정가운데에 뜨도록

        add(new GamePanel());
    }
}

package bluehour.engine;

import bluehour.model.World;
import javax.swing.JFrame;

// 메인 게임 창. GameWindow는 JFrame 창 정의만, 안의 내용물은 GamePanel이 그린다.
// World를 받아 GamePanel에 넘겨주고, 창이 뜬 뒤 start()로 게임 루프를 켠다.
public class GameWindow extends JFrame {
    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 720;

    // start()에서 루프를 켜기 위해 저장 (예전처럼 add(new GamePanel())로 바로 넘기면 다시 꺼낼 수 없다)
    private final GamePanel panel;

    // World는 App이 만들어 넘긴다. 창은 그걸 패널에 전달만 한다
    public GameWindow(World world) {
        super("BLUE HOUR");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setResizable(false); // 창 크기 조절 금지
        setLocationRelativeTo(null); // 화면 정가운데에 뜨도록

        panel = new GamePanel(world);
        add(panel);
    }

    // 창을 띄운 뒤(setVisible(true) 다음에) 부른다. 포커스 요청은 창이 보여야 먹히기 때문
    public void start() {
        panel.start();
    }
}

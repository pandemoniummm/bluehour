package bluehour.ui;

import bluehour.model.Script;
import java.awt.Dimension;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JPanel;

// 개발용 미리보기: 화면(JPanel) 하나만 창에 띄워 본다. 게임 실행은 App.
// 보고 싶은 화면의 줄만 주석을 풀고(나머지는 주석으로) Ctrl+F5
public class UiPreview {
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;

    // Script.load가 파일을 못 읽으면 IOException을 던지므로 main에 throws를 붙인다
    public static void main(String[] args) throws IOException {
        Script script = Script.load("/script/script.txt"); // 엔딩처럼 대본이 필요한 화면용

        // 화면 목록. 새 화면을 만들면 여기에 한 줄 추가한다
        // JPanel screen = new Menu(WIDTH, HEIGHT);
        // JPanel screen = new Settings(WIDTH, HEIGHT);
        // JPanel screen = new Pause(WIDTH, HEIGHT);
        // JPanel screen = new Exit(WIDTH, HEIGHT, Exit.QUIT_GAME_MESSAGE);
        // JPanel screen = new Exit(WIDTH, HEIGHT, Exit.TO_MAIN_MENU_MESSAGE);
        JPanel screen = new EndingScreen(script, () -> System.out.println("엔딩 끝"));

        JFrame frame = new JFrame("UI 미리보기");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        screen.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        frame.add(screen);
        frame.pack(); // 안쪽이 정확히 1280×720이 되게 (setSize는 제목 표시줄 포함)
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}

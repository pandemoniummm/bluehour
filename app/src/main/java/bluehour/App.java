package bluehour;

import bluehour.engine.GameWindow;
import bluehour.model.Script;
import bluehour.model.World;
import java.io.IOException;

public class App {
    private static final String SCRIPT_PATH = "/script/script.txt"; // 대본 리소스 파일

    /**
     * throws IOException: World가 맵 파일을, Script가 대본 파일을 못 읽으면
     * 여기까지 올라와 시작할 때 멈춘다
     */
    public static void main(String[] args) throws IOException {
        // 게임 상태 만들기 (층 맵 파일은 World가 전부 읽는다)
        World world = new World();
        // 대본 읽기. 화면이 단서·방송 문장을 ID로 꺼낼 때 쓴다 (World는 ID만 알고 문장은 모른다)
        Script script = Script.load(SCRIPT_PATH);

        // 창 만들기
        GameWindow window = new GameWindow(world, script);

        // 화면에 띄우기: 메뉴가 먼저 보이고, 게임 루프는 START 버튼이 켠다
        window.setVisible(true);
    }
}

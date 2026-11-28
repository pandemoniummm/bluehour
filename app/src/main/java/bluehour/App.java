package bluehour;

import bluehour.engine.GameWindow;
import bluehour.model.Floor;
import bluehour.model.World;
import java.io.IOException;

public class App {
    public static void main(String[] args) throws IOException {
        // 맵 읽기
        Floor floor = Floor.load("/maps/8f.txt");

        // 게임 상태 만들기
        World world = new World(floor);

        // 창 만들기
        GameWindow window = new GameWindow(world);

        // 화면에 띄우기
        window.setVisible(true);

        // 루프 시작 (창이 뜬 다음에)
        window.start();
    }
}

package bluehour.engine;

import bluehour.model.World;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

// 1인칭 화면을 그린다. World를 읽기만 하고, 그린 그림(BufferedImage)을 GamePanel에 넘긴다.
public class RaycastRenderer {
    // 내부 해상도. 연산량을 줄이기 위해 작게 그리고 GamePanel이 2배로 늘려 붙인다.
    private static final int RENDER_WIDTH = 640;
    private static final int RENDER_HEIGHT = 360;

    // 화면 색 (헥스코드: 디자인 툴에서 그대로 복사해 #만 0x로 바꾼다)
    private static final Color CEILING_COLOR = new Color(0x1A1E2A); // 어두운 남색
    private static final Color FLOOR_COLOR = new Color(0x282828); // 어두운 회색

    // 화면을 그릴 도화지 한 장 (640×360). render()가 매 프레임 이 위에 덮어 그린다.
    // 프레임마다 new로 새로 만들지 않는 이유: 1초에 60장씩 생기고 버려져서
    // 자바가 치우는 동안(GC) 화면이 끊길 수 있다.
    // TYPE_INT_RGB: 점마다 빨강·초록·파랑만 저장 (투명도 없음. 투명도가 필요하면 ARGB)
    private final BufferedImage frame =
            new BufferedImage(RENDER_WIDTH, RENDER_HEIGHT, BufferedImage.TYPE_INT_RGB);

    // world를 읽어서 한 프레임을 그린 다음 돌려준다. 상태는 읽기만 한다
    public BufferedImage render(World world) {
        // 도화지(frame)에 그릴 그래픽 컨텍스트를 빌려온다
        Graphics g = frame.getGraphics();

        // 위쪽 절반(천장)
        g.setColor(CEILING_COLOR);
        g.fillRect(0, 0, RENDER_WIDTH, RENDER_HEIGHT / 2);

        // 아래쪽 절반(바닥)
        g.setColor(FLOOR_COLOR);
        g.fillRect(0, RENDER_HEIGHT / 2, RENDER_WIDTH, RENDER_HEIGHT / 2);

        // TODO: 2~4단계. 세로줄마다 광선을 쏴서 벽을 그린다

        // 직접 빌린 그래픽 컨텍스트라 직접 반납한다
        // 안 하면 매 프레임 자원이 샌다 (paintComponent의 g는 Swing이 빌려준 거라 Swing이 반납)
        g.dispose();
        return frame;
    }
}

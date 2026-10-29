import java.awt.AWTException;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * 1인칭 레이캐스팅 예시. 맵은 ../map/MapSample.java의 Floor를 그대로 쓴다.
 *
 * <p>프로젝트 코드가 아니라 참고용 샘플이다. 그대로 복사하지 말고, 읽고 이해한 뒤 직접 다시 짠다.
 *
 * <p>실행 (이 폴더에서). Floor가 다른 파일에 있어서 두 파일을 같이 컴파일한다:
 *
 * <pre>
 * javac -encoding UTF-8 -d build ../map/MapSample.java RaycastSample.java
 * java -cp build RaycastSample
 * </pre>
 *
 * <p>조작: W/S 앞뒤, A/D 옆걸음, 마우스 또는 ←/→ 회전, 마우스 또는 ↑/↓ 위아래 보기, E 앞의 문 열기/닫기. 화면을 클릭하면
 * 마우스를 잡고, ESC로 푼다.
 */
public class RaycastSample {
    public static void main(String[] args) {
        Floor floor = MapLoader.parse(8, MapSample.MAP_8F.lines().toList());

        SwingUtilities.invokeLater(
                () -> {
                    JFrame frame = new JFrame("Raycast sample - 8F");
                    RaycastView view = new RaycastView(floor);
                    frame.add(view);
                    frame.pack();
                    frame.setResizable(false);
                    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    view.requestFocusInWindow();
                    view.start();
                });
    }
}

class RaycastView extends JPanel {
    // 내부 해상도. 이 크기로 그린 뒤 창 크기로 늘려서 그린다. 광선 수 = 가로 픽셀 수
    private static final int W = 640;
    private static final int H = 360;
    private static final int SCALE = 2;

    private static final double MOVE_SPEED = 2.5; // 초당 칸
    private static final double TURN_SPEED = 2.2; // 초당 라디안
    private static final double RADIUS = 0.2; // 벽에 너무 붙지 않게 하는 여유
    private static final double MOUSE_SENSITIVITY = 0.0025; // 마우스 1픽셀당 라디안. 설정 화면에서 바꿀 값
    private static final double PITCH_SENSITIVITY = 0.5; // 마우스 1픽셀당 지평선이 움직이는 내부 픽셀
    private static final double MAX_PITCH = H * 0.8; // 위아래로 많이 보면 어색해서 제한한다
    private static final boolean INVERT_Y = false; // 상하 반전. 설정 화면에서 바꿀 값
    private static final double BOB_SPEED = 10.0; // 초당 위상(라디안). 클수록 발걸음이 빠름
    private static final double BOB_HEIGHT = 3.0; // 내부 픽셀. 너무 크면 멀미가 난다
    private static final double BOB_FADE = 8.0; // 걷기 시작/멈출 때 흔들림이 변하는 속도

    // 안개색. 멀리 있는 벽도 이 색으로 사라지게 해서 지평선과 이어 붙인다
    private static final Color FOG = new Color(10, 12, 20);
    private static final Color CEILING_NEAR = new Color(26, 30, 48);
    private static final Color FLOOR_NEAR = new Color(52, 54, 62);

    private final Floor floor;
    private final BufferedImage frame = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private final boolean[] keys = new boolean[256];
    private long lastTime;

    // 마우스 시야. Robot으로 커서를 매번 화면 중앙으로 되돌리고, 중앙에서 움직인 만큼만 회전한다
    private Robot robot; // 만들 수 없는 환경이면 null. 그때는 방향키로만 돈다
    private boolean mouseCaptured;
    private int pendingMouseDx; // 이벤트에서 모아뒀다가 update에서 한 번에 회전
    private int pendingMouseDy;

    // 위아래 시선. 진짜로 기울이는 게 아니라 지평선(화면 중앙선)을 밀어서 흉내 낸다.
    // 양수면 위를 보는 중이라 지평선이 아래로 내려간다. 벽은 여전히 똑바로 서 있다
    private double pitch;

    // 헤드밥. 진짜로 카메라 높이를 바꾸는 게 아니라 지평선을 사인파로 살짝 흔든다
    private double bobPhase;
    private double bobAmount; // 0이면 정지, 1이면 걷는 중 (부드럽게 오간다)
    private final Cursor blankCursor =
            Toolkit.getDefaultToolkit()
                    .createCustomCursor(
                            new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB),
                            new Point(0, 0),
                            "blank");

    // 플레이어. 위치는 칸 단위 실수 (3.5면 3번 칸 한가운데)
    private double px;
    private double py;
    // 바라보는 방향 (길이 1)
    private double dirX = 1;
    private double dirY = 0;
    // 카메라 평면: 방향에 수직인 오른쪽 벡터. 길이 0.66이면 시야각 약 66도
    private double planeX = 0;
    private double planeY = 0.66;

    RaycastView(Floor floor) {
        this.floor = floor;
        this.px = floor.start.x() + 0.5;
        this.py = floor.start.y() + 0.5;
        setPreferredSize(new Dimension(W * SCALE, H * SCALE));
        setFocusable(true);
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        setKey(e.getKeyCode(), true);
                        // 문은 누르는 순간 한 번만. 누르고 있는 동안 계속 바뀌면 안 되니까 keys 배열을 쓰지 않는다
                        if (e.getKeyCode() == KeyEvent.VK_E) {
                            toggleDoorAhead();
                        }
                        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                            releaseMouse();
                        }
                    }

                    @Override
                    public void keyReleased(KeyEvent e) {
                        setKey(e.getKeyCode(), false);
                    }
                });

        MouseAdapter mouse =
                new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        captureMouse();
                    }

                    @Override
                    public void mouseMoved(MouseEvent e) {
                        onMouseMoved(e);
                    }

                    @Override
                    public void mouseDragged(MouseEvent e) {
                        onMouseMoved(e); // 버튼을 누른 채 움직여도 돌아야 한다
                    }
                };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        // 다른 창으로 넘어가면 반드시 풀어준다. 안 그러면 커서가 이 창에 갇힌다
        addFocusListener(
                new FocusAdapter() {
                    @Override
                    public void focusLost(FocusEvent e) {
                        releaseMouse();
                    }
                });

        try {
            robot = new Robot();
        } catch (AWTException | SecurityException e) {
            robot = null;
        }
    }

    // ---------- 마우스 ----------

    /** 화면 중앙의 모니터 기준 좌표. 창이 움직일 수 있으니 매번 구한다. */
    private Point screenCenter() {
        Point p = getLocationOnScreen();
        return new Point(p.x + getWidth() / 2, p.y + getHeight() / 2);
    }

    private void captureMouse() {
        if (robot == null || mouseCaptured) {
            return;
        }
        mouseCaptured = true;
        pendingMouseDx = 0;
        pendingMouseDy = 0;
        setCursor(blankCursor);
        Point c = screenCenter();
        robot.mouseMove(c.x, c.y);
    }

    private void releaseMouse() {
        mouseCaptured = false;
        pendingMouseDx = 0;
        pendingMouseDy = 0;
        setCursor(Cursor.getDefaultCursor());
    }

    /**
     * 중앙에서 얼마나 움직였는지만 보고 커서를 다시 중앙으로 보낸다. 커서가 화면 끝에 닿지 않으니 계속 돌 수 있다.
     *
     * <p>robot.mouseMove도 mouseMoved 이벤트를 한 번 더 만드는데, 그때는 위치가 중앙이라 dx가 0이 되어 문제없다.
     */
    private void onMouseMoved(MouseEvent e) {
        if (!mouseCaptured) {
            return;
        }
        Point c = screenCenter();
        pendingMouseDx += e.getXOnScreen() - c.x;
        pendingMouseDy += e.getYOnScreen() - c.y;
        robot.mouseMove(c.x, c.y);
    }

    private void setKey(int code, boolean down) {
        if (code >= 0 && code < keys.length) {
            keys[code] = down;
        }
    }

    /** 게임 루프. Swing Timer는 이벤트 스레드에서 돌아서, 그리기와 상태 변경이 서로 꼬이지 않는다. */
    void start() {
        lastTime = System.nanoTime();
        new Timer(
                        16,
                        e -> {
                            long now = System.nanoTime();
                            double dt = (now - lastTime) / 1_000_000_000.0;
                            lastTime = now;
                            update(dt);
                            repaint();
                        })
                .start();
    }

    // ---------- 이동 ----------

    private void update(double dt) {
        double turn = 0;
        if (keys[KeyEvent.VK_LEFT]) {
            turn -= TURN_SPEED * dt;
        }
        if (keys[KeyEvent.VK_RIGHT]) {
            turn += TURN_SPEED * dt;
        }
        // 마우스는 dt를 곱하지 않는다. 움직인 거리 자체가 회전량이라 프레임 속도와 상관없다
        turn += pendingMouseDx * MOUSE_SENSITIVITY;
        pendingMouseDx = 0;

        // 마우스를 위로 올리면(dy가 음수) 위를 본다. INVERT_Y면 반대
        double look = -pendingMouseDy * PITCH_SENSITIVITY * (INVERT_Y ? -1 : 1);
        pendingMouseDy = 0;
        if (keys[KeyEvent.VK_UP]) {
            look += 120 * dt;
        }
        if (keys[KeyEvent.VK_DOWN]) {
            look -= 120 * dt;
        }
        pitch = Math.max(-MAX_PITCH, Math.min(MAX_PITCH, pitch + look));
        if (turn != 0) {
            rotate(turn);
        }

        // 오른쪽 벡터 = (-dirY, dirX). 맵은 y가 아래로 커지므로 이게 오른쪽이다
        double mx = 0;
        double my = 0;
        if (keys[KeyEvent.VK_W]) {
            mx += dirX;
            my += dirY;
        }
        if (keys[KeyEvent.VK_S]) {
            mx -= dirX;
            my -= dirY;
        }
        if (keys[KeyEvent.VK_D]) {
            mx -= dirY;
            my += dirX;
        }
        if (keys[KeyEvent.VK_A]) {
            mx += dirY;
            my -= dirX;
        }
        double len = Math.hypot(mx, my);

        // 헤드밥: 걷는 동안 위상이 흐르고, 멈추면 흔들림이 부드럽게 0으로 돌아간다
        double target = len > 0 ? 1 : 0;
        bobAmount += (target - bobAmount) * Math.min(1, BOB_FADE * dt);
        bobPhase += BOB_SPEED * dt * bobAmount;

        if (len > 0) {
            // 대각선으로 갈 때 더 빨라지지 않게 길이를 1로 맞춘다
            mx = mx / len * MOVE_SPEED * dt;
            my = my / len * MOVE_SPEED * dt;
            moveWithCollision(mx, my);
        }
    }

    /** 방향과 카메라 평면을 같은 각도만큼 돌린다 (회전 행렬). */
    private void rotate(double a) {
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        double oldDirX = dirX;
        dirX = dirX * cos - dirY * sin;
        dirY = oldDirX * sin + dirY * cos;
        double oldPlaneX = planeX;
        planeX = planeX * cos - planeY * sin;
        planeY = oldPlaneX * sin + planeY * cos;
    }

    /**
     * x와 y를 따로 검사한다. 벽에 비스듬히 부딪혀도 막힌 축만 멈추고 다른 축으로는 미끄러진다.
     *
     * <p>충돌 판정은 2D 디버그 화면과 똑같이 floor.isWalkable이다.
     */
    private void moveWithCollision(double mx, double my) {
        double nx = px + mx;
        if (floor.isWalkable((int) (nx + Math.signum(mx) * RADIUS), (int) py)) {
            px = nx;
        }
        double ny = py + my;
        if (floor.isWalkable((int) px, (int) (ny + Math.signum(my) * RADIUS))) {
            py = ny;
        }
    }

    /** 바라보는 방향으로 한 칸 앞이 문이면 열고 닫는다. 내가 서 있는 칸의 문은 닫지 않는다. */
    private void toggleDoorAhead() {
        Cell here = new Cell((int) px, (int) py);
        Cell ahead = new Cell((int) (px + dirX), (int) (py + dirY));
        if (!ahead.equals(here)) {
            floor.toggleDoor(ahead);
        }
    }

    // ---------- 그리기 ----------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        renderWorld();
        g.drawImage(frame, 0, 0, W * SCALE, H * SCALE, null);
        drawMinimap((Graphics2D) g);
    }

    private void renderWorld() {
        Graphics2D g = frame.createGraphics();

        // 지평선: 위아래를 안 보면 화면 한가운데
        // 헤드밥은 |sin|으로 만들어 걸음마다 한 번씩 출렁이게 한다 (왼발, 오른발 각각 한 번)
        double bob = Math.abs(Math.sin(bobPhase)) * BOB_HEIGHT * bobAmount;
        int horizon = H / 2 + (int) (pitch + bob);

        // 천장과 바닥: 지평선(멀리)은 안개색, 화면 가장자리(가까이)는 조금 밝게. 텍스처 없이 깊이감을 내는 방법이다.
        // 칸마다 바닥색을 다르게 하려면 바닥 캐스팅이 따로 필요하다
        if (horizon > 0) {
            g.setPaint(new GradientPaint(0, 0, CEILING_NEAR, 0, horizon, FOG));
            g.fillRect(0, 0, W, Math.min(horizon, H));
        }
        if (horizon < H) {
            g.setPaint(new GradientPaint(0, horizon, FOG, 0, H, FLOOR_NEAR));
            g.fillRect(0, Math.max(horizon, 0), W, H - Math.max(horizon, 0));
        }

        for (int col = 0; col < W; col++) {
            // 이 세로줄이 화면에서 어디쯤인지: 왼쪽 끝 -1, 가운데 0, 오른쪽 끝 +1
            double cameraX = 2.0 * col / W - 1;
            double rayX = dirX + planeX * cameraX;
            double rayY = dirY + planeY * cameraX;

            Hit hit = castRay(rayX, rayY);

            int h = (int) (H / hit.dist);
            // 벽의 가운데를 화면 중앙이 아니라 지평선에 맞춘다. 위아래 보기는 이것 하나만 바뀐다
            int top = Math.max(0, horizon - h / 2);
            int bottom = Math.min(H, horizon + h / 2);
            g.setColor(shade(hit));
            g.fillRect(col, top, 1, bottom - top);
        }
        g.dispose();
    }

    /** 광선이 맞힌 결과. dist는 카메라 평면까지의 수직 거리 (어안 왜곡 없음). */
    private record Hit(double dist, Tile tile, boolean ySide) {}

    /**
     * DDA. 광선을 따라 격자를 한 칸씩 건너가다가 걸을 수 없는 칸에서 멈춘다.
     *
     * <p>sideX: 지금 위치에서 다음 세로 격자선까지 광선 길이. deltaX: 세로 격자선 하나에서 다음 것까지 광선 길이. 둘 중
     * 가까운 쪽 격자선을 먼저 넘는다. y도 같다.
     */
    private Hit castRay(double rayX, double rayY) {
        int mapX = (int) px;
        int mapY = (int) py;

        double deltaX = rayX == 0 ? Double.MAX_VALUE : Math.abs(1 / rayX);
        double deltaY = rayY == 0 ? Double.MAX_VALUE : Math.abs(1 / rayY);

        int stepX;
        int stepY;
        double sideX;
        double sideY;
        if (rayX < 0) {
            stepX = -1;
            sideX = (px - mapX) * deltaX;
        } else {
            stepX = 1;
            sideX = (mapX + 1.0 - px) * deltaX;
        }
        if (rayY < 0) {
            stepY = -1;
            sideY = (py - mapY) * deltaY;
        } else {
            stepY = 1;
            sideY = (mapY + 1.0 - py) * deltaY;
        }

        boolean ySide;
        while (true) {
            if (sideX < sideY) {
                sideX += deltaX;
                mapX += stepX;
                ySide = false;
            } else {
                sideY += deltaY;
                mapY += stepY;
                ySide = true;
            }
            // 벽, 닫힌 문, 맵 밖(tileAt이 WALL로 돌려줌)에서 멈춘다. 열린 문은 그냥 통과한다
            if (!floor.isWalkable(mapX, mapY)) {
                break;
            }
        }

        // 마지막에 더한 delta를 빼면 격자선까지의 거리. 이게 수직 거리라서 화면 가장자리 벽이 휘지 않는다
        double dist = ySide ? sideY - deltaY : sideX - deltaX;
        return new Hit(Math.max(dist, 0.0001), floor.tileAt(mapX, mapY), ySide);
    }

    /** 벽 색. 칸 종류로 기본색, 면 방향으로 명암, 거리로 안개색에 섞는다. */
    private Color shade(Hit hit) {
        Color base = hit.tile() == Tile.DOOR ? new Color(150, 104, 58) : new Color(120, 128, 150);
        double light = hit.ySide() ? 0.7 : 1.0; // 가로 벽과 세로 벽 밝기를 달리하면 모서리가 보인다
        double near = Math.max(0.0, 1.0 - hit.dist() / 9.0); // 1이면 가깝고 0이면 안개 속
        return new Color(
                mix(base.getRed() * light, FOG.getRed(), near),
                mix(base.getGreen() * light, FOG.getGreen(), near),
                mix(base.getBlue() * light, FOG.getBlue(), near));
    }

    /** 가까우면(near=1) 벽 색 그대로, 멀면(near=0) 안개색. 검은색으로 어두워지지 않고 지평선 색과 이어진다. */
    private static int mix(double wall, int fog, double near) {
        return (int) (wall * near + fog * (1 - near));
    }

    /** 위에서 본 작은 지도. 2D 디버그 화면을 줄인 것과 같다. */
    private void drawMinimap(Graphics2D g) {
        int s = 8;
        int ox = 12;
        int oy = 12;
        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                Color c =
                        switch (floor.tileAt(x, y)) {
                            case WALL -> new Color(90, 94, 108);
                            case EMPTY -> new Color(20, 22, 28);
                            case BLIND -> new Color(30, 38, 70);
                            case DOOR ->
                                    floor.isDoorOpen(new Cell(x, y))
                                            ? new Color(20, 22, 28)
                                            : new Color(150, 104, 58);
                        };
                g.setColor(c);
                g.fillRect(ox + x * s, oy + y * s, s, s);
            }
        }
        int cx = (int) (ox + px * s);
        int cy = (int) (oy + py * s);
        g.setColor(new Color(80, 210, 120));
        g.fillOval(cx - 3, cy - 3, 6, 6);
        g.drawLine(cx, cy, (int) (cx + dirX * 12), (int) (cy + dirY * 12));

        g.setColor(Color.LIGHT_GRAY);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.drawString("W/S 앞뒤  A/D 옆걸음  마우스·방향키 회전/위아래  E 문", ox, oy + floor.height() * s + 18);
        String mouseHelp =
                robot == null
                        ? "마우스 시야를 쓸 수 없는 환경 (방향키로 회전)"
                        : mouseCaptured ? "ESC: 마우스 풀기" : "화면 클릭: 마우스 잡기";
        g.drawString(mouseHelp, ox, oy + floor.height() * s + 36);
        if (mouseCaptured) {
            // 조준점. 나중에 문 열기·조사 판정이 이 방향(화면 중앙 광선)이다
            int mx = getWidth() / 2;
            int my = getHeight() / 2;
            g.drawLine(mx - 6, my, mx + 6, my);
            g.drawLine(mx, my - 6, mx, my + 6);
        }
    }
}

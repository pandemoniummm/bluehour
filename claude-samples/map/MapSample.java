import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * 맵 구현 예시. 맵 텍스트 → Floor 객체 → 2D 디버그 화면.
 *
 * <p>프로젝트 코드가 아니라 참고용 샘플이다. 그대로 복사하지 말고, 읽고 이해한 뒤 직접 다시 짠다.
 *
 * <p>실행 (이 폴더에서):
 *
 * <pre>
 * java MapSample.java            2D 디버그 화면
 * java MapSample.java --print    콘솔에 맵만 출력
 * </pre>
 *
 * <p>조작: WASD 이동, E 옆 칸 문 열기/닫기, R 아이템 다시 배치(시드 +1)
 */
public class MapSample {

    // 실제 프로젝트에서는 app/src/main/resources/maps/8f.txt 파일로 두고
    // MapLoader.load(8, "/maps/8f.txt")로 읽는다. 샘플은 파일 하나로 실행되게 문자열로 넣었다.
    static final String MAP_8F =
            """
            ################
            #S....#.......?#
            #.....D....M...#
            #.....#........#
            ###D#####CCCC###
            #?..#...CCCCCC.#
            #...D...C....C.#
            #...#...CCCCCC?#
            #?..#..........#
            ################
            """;

    public static void main(String[] args) {
        Floor floor = MapLoader.parse(8, MAP_8F.lines().toList());
        long seed = 42;
        floor.placeItems(new Random(seed), 3);

        if (args.length > 0 && args[0].equals("--print")) {
            System.out.println(floor.toText());
            return;
        }

        Building building = new Building();
        building.add(floor);
        building.unlock(8);

        SwingUtilities.invokeLater(
                () -> {
                    JFrame frame = new JFrame("Map sample - 8F");
                    DebugView view = new DebugView(building.get(8), seed);
                    frame.add(view);
                    frame.pack();
                    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    view.requestFocusInWindow();
                });
    }
}

/** 칸 하나의 위치. 값이 같으면 같은 칸으로 취급된다 (record라 equals, hashCode가 자동). */
record Cell(int x, int y) {}

/** 맵에 남는 칸 종류. S, M, ?는 "시작할 때 무엇이 있는지"라서 칸 종류가 아니라 위치 목록으로 따로 뺀다. */
enum Tile {
    WALL,
    EMPTY,
    DOOR,
    BLIND // C: CCTV 사각지대. 걸을 수 있는 바닥이지만 색이 다르다
}

/** 맵 텍스트를 Floor로 바꾼다. */
class MapLoader {

    /** 리소스 폴더에서 읽는다. exe로 묶어도 동작하는 방식 (README의 "리소스 파일"). */
    static Floor load(int number, String resourcePath) throws IOException {
        InputStream in = MapLoader.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IOException("맵 파일 없음: " + resourcePath);
        }
        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return parse(number, reader.lines().toList());
        }
    }

    /** 한 줄이 y, 한 글자가 x. 글자마다 칸 종류를 정하고, S·M·?는 위치를 기록한다. */
    static Floor parse(int number, List<String> lines) {
        int height = lines.size();
        int width = lines.get(0).length();
        Tile[][] tiles = new Tile[height][width];
        Cell start = null;
        List<Cell> robotSpawns = new ArrayList<>();
        List<Cell> itemCandidates = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            String line = lines.get(y);
            if (line.length() != width) {
                throw new IllegalArgumentException((y + 1) + "번째 줄 길이가 다름: " + line);
            }
            for (int x = 0; x < width; x++) {
                char c = line.charAt(x);
                Cell cell = new Cell(x, y);
                switch (c) {
                    case '#' -> tiles[y][x] = Tile.WALL;
                    case '.' -> tiles[y][x] = Tile.EMPTY;
                    case 'D' -> tiles[y][x] = Tile.DOOR;
                    case 'C' -> tiles[y][x] = Tile.BLIND;
                    case 'S' -> {
                        if (start != null) {
                            throw new IllegalArgumentException("시작 위치 S가 두 개 이상");
                        }
                        start = cell;
                        tiles[y][x] = Tile.EMPTY;
                    }
                    case 'M' -> {
                        robotSpawns.add(cell);
                        tiles[y][x] = Tile.EMPTY;
                    }
                    case '?' -> {
                        itemCandidates.add(cell);
                        tiles[y][x] = Tile.EMPTY;
                    }
                    default ->
                            throw new IllegalArgumentException(
                                    "모르는 글자 '" + c + "' (" + x + ", " + y + ")");
                }
            }
        }
        if (start == null) {
            throw new IllegalArgumentException("시작 위치 S가 없음");
        }
        return new Floor(number, tiles, start, robotSpawns, itemCandidates);
    }
}

/** 층 하나. 맵 구조는 고정이고, 열린 문과 남은 아이템은 플레이하면서 바뀐다. */
class Floor {
    final int number;
    private final Tile[][] tiles;
    final Cell start;
    final List<Cell> robotSpawns;
    private final List<Cell> itemCandidates;

    // 층을 오가도 유지되는 상태. Floor 객체를 버리지 않는 한 그대로 남는다.
    private final Set<Cell> openDoors = new HashSet<>();
    private final Set<Cell> items = new HashSet<>();

    Floor(
            int number,
            Tile[][] tiles,
            Cell start,
            List<Cell> robotSpawns,
            List<Cell> itemCandidates) {
        this.number = number;
        this.tiles = tiles;
        this.start = start;
        this.robotSpawns = robotSpawns;
        this.itemCandidates = itemCandidates;
    }

    int width() {
        return tiles[0].length;
    }

    int height() {
        return tiles.length;
    }

    Tile tileAt(int x, int y) {
        if (x < 0 || y < 0 || x >= width() || y >= height()) {
            return Tile.WALL; // 맵 밖은 벽으로 친다. 범위 검사를 여기 한 곳에서만 한다
        }
        return tiles[y][x];
    }

    boolean isWalkable(int x, int y) {
        return switch (tileAt(x, y)) {
            case WALL -> false;
            case DOOR -> openDoors.contains(new Cell(x, y));
            case EMPTY, BLIND -> true;
        };
    }

    boolean isDoorOpen(Cell cell) {
        return openDoors.contains(cell);
    }

    /** 문이면 열고 닫는다. 문이 아니면 아무것도 안 하고 false. */
    boolean toggleDoor(Cell cell) {
        if (tileAt(cell.x(), cell.y()) != Tile.DOOR) {
            return false;
        }
        if (!openDoors.remove(cell)) {
            openDoors.add(cell);
        }
        return true;
    }

    /**
     * 후보 위치(?) 중 count개를 골라 아이템을 놓는다. 같은 시드면 항상 같은 위치가 나온다.
     *
     * <p>후보 목록을 시드로 섞고 앞에서부터 count개를 쓴다. 중복 없이 고르는 가장 간단한 방법이다.
     */
    void placeItems(Random random, int count) {
        List<Cell> shuffled = new ArrayList<>(itemCandidates);
        Collections.shuffle(shuffled, random);
        items.clear();
        items.addAll(shuffled.subList(0, Math.min(count, shuffled.size())));
    }

    boolean hasItem(Cell cell) {
        return items.contains(cell);
    }

    /** 아이템이 있으면 줍고 true. */
    boolean pickUp(Cell cell) {
        return items.remove(cell);
    }

    int itemCount() {
        return items.size();
    }

    /** 디버그용. 현재 상태를 다시 글자로 바꾼다 (열린 문은 '/', 아이템은 '*'). */
    String toText() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height(); y++) {
            for (int x = 0; x < width(); x++) {
                Cell cell = new Cell(x, y);
                char c =
                        switch (tiles[y][x]) {
                            case WALL -> '#';
                            case EMPTY -> '.';
                            case BLIND -> 'C';
                            case DOOR -> isDoorOpen(cell) ? '/' : 'D';
                        };
                if (cell.equals(start)) {
                    c = 'S';
                } else if (robotSpawns.contains(cell)) {
                    c = 'M';
                } else if (items.contains(cell)) {
                    c = '*';
                }
                sb.append(c);
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}

/** 층 목록과 진행 잠금. 엘리베이터는 unlock된 층에만 선다. */
class Building {
    private final Map<Integer, Floor> floors = new HashMap<>();
    private final Set<Integer> unlocked = new HashSet<>();

    void add(Floor floor) {
        floors.put(floor.number, floor);
    }

    Floor get(int number) {
        return floors.get(number);
    }

    void unlock(int number) {
        unlocked.add(number);
    }

    boolean canGoTo(int number) {
        return unlocked.contains(number) && floors.containsKey(number);
    }
}

/**
 * 2D 디버그 화면. 1인칭 렌더러가 없어도 맵과 로직을 확인할 수 있다.
 *
 * <p>칸 단위로 한 칸씩 움직인다. 실제 게임은 keys 배열 + dt로 부드럽게 움직이지만, 디버그 화면은 이 정도면 충분하다.
 */
class DebugView extends JPanel {
    private static final int TILE = 36;
    private static final int STATUS_HEIGHT = 28;

    private final Floor floor;
    private long seed;
    private Cell player;
    private String message = "";

    DebugView(Floor floor, long seed) {
        this.floor = floor;
        this.seed = seed;
        this.player = floor.start;
        setPreferredSize(
                new Dimension(floor.width() * TILE, floor.height() * TILE + STATUS_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        switch (e.getKeyCode()) {
                            case KeyEvent.VK_W -> movePlayer(0, -1);
                            case KeyEvent.VK_S -> movePlayer(0, 1);
                            case KeyEvent.VK_A -> movePlayer(-1, 0);
                            case KeyEvent.VK_D -> movePlayer(1, 0);
                            case KeyEvent.VK_E -> toggleNearbyDoor();
                            case KeyEvent.VK_R -> reseed();
                            default -> {}
                        }
                        repaint();
                    }
                });
    }

    private void movePlayer(int dx, int dy) {
        int nx = player.x() + dx;
        int ny = player.y() + dy;
        // 충돌 판정은 화면이 아니라 Floor가 한다. 1인칭으로 바꿔도 이 판정은 그대로 쓴다.
        if (!floor.isWalkable(nx, ny)) {
            message = floor.tileAt(nx, ny) == Tile.DOOR ? "닫힌 문 (E로 열기)" : "벽";
            return;
        }
        player = new Cell(nx, ny);
        message = floor.pickUp(player) ? "아이템 획득" : "";
    }

    private void toggleNearbyDoor() {
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] d : dirs) {
            Cell next = new Cell(player.x() + d[0], player.y() + d[1]);
            if (floor.toggleDoor(next)) {
                message = floor.isDoorOpen(next) ? "문 열림" : "문 닫힘";
                return;
            }
        }
        message = "옆에 문이 없음";
    }

    private void reseed() {
        seed++;
        floor.placeItems(new Random(seed), 3);
        message = "아이템 다시 배치";
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                drawTile(g2, x, y);
            }
        }

        // 로봇 시작 위치 (빨간 원). 실제 로봇은 Robot 객체가 따로 갖고, 맵은 시작 위치만 알려준다
        g2.setColor(new Color(220, 60, 60));
        for (Cell c : floor.robotSpawns) {
            g2.fillOval(c.x() * TILE + 8, c.y() * TILE + 8, TILE - 16, TILE - 16);
        }

        // 플레이어 (초록 네모)
        g2.setColor(new Color(80, 210, 120));
        g2.fillRect(player.x() * TILE + 9, player.y() * TILE + 9, TILE - 18, TILE - 18);

        // 상태 줄
        int top = floor.height() * TILE;
        g2.setColor(new Color(20, 20, 24));
        g2.fillRect(0, top, getWidth(), STATUS_HEIGHT);
        g2.setColor(Color.LIGHT_GRAY);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        String status =
                String.format(
                        "%dF  seed %d  남은 아이템 %d  (%d, %d)  %s",
                        floor.number,
                        seed,
                        floor.itemCount(),
                        player.x(),
                        player.y(),
                        message);
        g2.drawString(status, 8, top + 19);
    }

    private void drawTile(Graphics2D g2, int x, int y) {
        int px = x * TILE;
        int py = y * TILE;
        Cell cell = new Cell(x, y);

        Color fill =
                switch (floor.tileAt(x, y)) {
                    case WALL -> new Color(70, 74, 86);
                    case EMPTY -> new Color(24, 26, 34);
                    case BLIND -> new Color(30, 38, 62); // 사각지대는 바닥색을 다르게
                    case DOOR -> floor.isDoorOpen(cell) ? new Color(24, 26, 34) : new Color(140, 96, 52);
                };
        g2.setColor(fill);
        g2.fillRect(px, py, TILE, TILE);

        // 칸 경계선
        g2.setColor(new Color(0, 0, 0, 90));
        g2.setStroke(new BasicStroke(1));
        g2.drawRect(px, py, TILE, TILE);

        // 열린 문은 테두리만
        if (floor.tileAt(x, y) == Tile.DOOR && floor.isDoorOpen(cell)) {
            g2.setColor(new Color(140, 96, 52));
            g2.setStroke(new BasicStroke(2));
            g2.drawRect(px + 3, py + 3, TILE - 6, TILE - 6);
        }

        // 아이템 (노란 원)
        if (floor.hasItem(cell)) {
            g2.setColor(new Color(240, 200, 70));
            g2.fillOval(px + 12, py + 12, TILE - 24, TILE - 24);
        }
    }
}

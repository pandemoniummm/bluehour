package bluehour.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// 층 하나의 맵. 맵 파일을 읽어 2차원 배열로 저장하고, 벽인지 알려준다.
// '#'은 벽, 'S'는 시작 위치, 나머지는 걸을 수 있는 칸.
public class Floor {
    // 맵 파일 글자 (문 'D', 아이템 '?' 등을 추가할 때 여기에)
    private static final char WALL = '#';
    private static final char START = 'S';

    // 맵 글자를 그대로 저장한다. cells[y][x]: y(줄 번호)가 먼저, x(그 줄의 글자 위치)가 다음
    private final char[][] cells;
    // 'S'가 있던 칸의 좌표
    private int startX, startY;

    // 리소스 폴더의 맵 파일을 줄 단위로 읽어 Floor를 만든다. 파일이 없으면 IOException.
    public static Floor load(String resourcePath) throws IOException {
        InputStream in = Floor.class.getResourceAsStream(resourcePath);
        // 파일이 없으면 null이 오므로 직접 예외를 던진다
        if (in == null) {
            throw new IOException("맵 파일 없음: " + resourcePath);
        }

        List<String> rows = new ArrayList<>();
        // 바이트 -> UTF-8 글자 -> 한 줄씩 읽는다.
        // try-with-resources: 정상이든 예외든 블록이 끝나면 파일이 자동으로 닫힌다.
        // (직접 close()를 부르면 읽는 도중 예외가 났을 때 그 줄까지 못 가서 파일이 열린 채 남는다)
        // Scanner 대신 BufferedReader: 줄 단위로만 읽으면 되고, readLine()은 파일 끝에서
        // 예외 대신 null을 돌려줘서 반복 조건이 간단하다.
        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                rows.add(line);
            }
        }
        return new Floor(rows);
    }

    // 읽어 온 줄 목록을 칸 배열로 바꾸고 시작 위치를 찾는다.
    // 파일 읽기는 load가 맡으므로 private로 둔다.
    private Floor(List<String> rows) {
        // 줄 수(세로)와 첫 줄의 글자 수(가로)로 배열 크기를 정한다
        int width = rows.get(0).length();
        int height = rows.size();
        cells = new char[height][width];

        // y번째 줄의 x번째 글자를 칸에 넣고, 시작 위치를 기록한다
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = rows.get(y).charAt(x);
                cells[y][x] = c;
                if (c == START) {
                    startX = x;
                    startY = y;
                }
            }
        }
    }

    // 필드를 public으로 열지 않고 public getter로 값만 돌려주는 이유:
    // 바깥(Player, 렌더러)은 읽기만 하고 맵을 바꿀 수 없게 막는다 (상태는 로직만 바꾼다는 설계 원칙).
    // 너비·높이는 따로 저장하지 않고 배열에서 계산하므로, 안쪽 구현을 바꿔도 부르는 쪽 코드는 그대로다.

    // 가로 칸 수 (한 줄의 글자 수)
    public int width() {
        return cells[0].length;
    }

    // 세로 칸 수 (줄 수)
    public int height() {
        return cells.length;
    }

    // 시작 칸 좌표. Player를 놓을 때 쓴다
    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    // (x, y) 칸이 벽인지. 맵 밖은 벽으로 친다.
    // 광선이나 이동이 맵 밖으로 나가도 벽에 막히게 해서, 범위 검사를 이 메서드 한 곳에서만 한다.
    // 범위를 먼저 확인해야 cells[y][x]를 읽다가 배열 범위 밖 예외가 나지 않는다.
    public boolean isWall(int x, int y) {
        int height = height();
        int width = width();
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return true;
        } else {
            return cells[y][x] == WALL;
        }
    }
}

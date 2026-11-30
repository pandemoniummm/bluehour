package bluehour.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 층 하나의 맵. 맵 파일을 읽어 2차원 배열로 저장하고, 칸이 무엇인지(벽, 문, 엘리베이터) 알려준다.
 * <p>'#'은 벽, 'D'는 닫힌 문, '>'는 엘리베이터, 'X'는 교수님, '1'~'3'은 단서, 'K'는 카드키,
 * 'L'은 잠긴 문, 'S'는 시작 위치, 나머지는 걸을 수 있는 칸.
 */
public class Floor {
    // #region 맵 글자
    // 맵 파일 글자 (아이템 '?' 등을 추가할 때 여기에)
    private static final char WALL = '#';
    private static final char START = 'S';
    private static final char DOOR = 'D';
    // 엘리베이터. 렌더러는 바닥을 한 가지 색으로만 그려서 바닥에 둔 칸은 안 보인다.
    // 그래서 문처럼 막힌 칸으로 두고 다른 색으로 그린다. 앞에서 E로 탄다
    private static final char ELEVATOR = '>';
    private static final char EMPTY = '.'; // 걸을 수 있는 빈 칸. 문을 열면 이 글자로 바꾼다
    // 교수님. 엘리베이터처럼 막힌 칸으로 두고 다른 색으로 그린다. 앞에서 E를 누르면 엔딩
    private static final char PROFESSOR = 'X';
    // 단서(쪽지, 게시판, 단말기). 층마다 '1'~'3' 숫자로 두고, 숫자가 몇 번째 단서인지 뜻한다.
    // 어떤 대본 ID인지는 World가 층별 표로 정한다. 엘리베이터처럼 막힌 칸이고 앞에서 E로 본다
    private static final char FIRST_CLUE = '1';
    private static final char LAST_CLUE = '3';
    // 카드키. 엘리베이터처럼 막힌 칸으로 두고 다른 색으로 그린다. 앞에서 E로 주우면 빈 칸이 된다
    private static final char KEYCARD = 'K';
    // 잠긴 문. 카드키가 있어야 E로 열린다. 열면 빈 칸이 된다
    private static final char LOCKED_DOOR = 'L';
    // #endregion

    // #region 맵 상태
    // 맵 글자를 그대로 저장한다. cells[y][x]: y(줄 번호)가 먼저, x(그 줄의 글자 위치)가 다음
    private final char[][] cells;
    // 'S'가 있던 칸의 좌표
    private int startX, startY;

    // #endregion

    /** 리소스 폴더의 맵 파일을 줄 단위로 읽어 Floor를 만든다. 파일이 없으면 IOException. */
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

    /** 가로 칸 수 (한 줄의 글자 수) */
    public int width() {
        return cells[0].length;
    }

    /** 세로 칸 수 (줄 수) */
    public int height() {
        return cells.length;
    }

    /** 시작 칸 좌표. Player를 놓을 때 쓴다 */
    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    // (x, y)가 맵 안인지. cells[y][x]를 읽기 전에 꼭 이걸로 확인한다
    // (범위를 먼저 확인해야 배열 범위 밖 예외가 나지 않는다). 범위 검사는 이 메서드 한 곳에서만 한다.
    // 조건식 자체가 true/false라서 if 없이 바로 돌려준다
    private boolean isInside(int x, int y) {
        return x >= 0 && y >= 0 && x < width() && y < height();
    }

    // (x, y) 칸이 type 글자인지. 맵 밖이면 false.
    // &&는 앞이 false면 뒤를 안 보므로, 맵 밖이면 cells를 읽지 않아 배열 범위 밖 예외가 안 난다.
    // 칸 종류마다 같은 검사를 다시 쓰지 않도록 모은 도우미 메서드.
    // private인 이유: 맵 파일 글자('D', '>')는 Floor 안에서만 알고, 밖은 isDoor 같은 메서드로만 묻게 한다
    private boolean isCell(int x, int y, char type) {
        return isInside(x, y) && cells[y][x] == type;
    }

    /**
     * (x, y) 칸이 막혀 있는지. 벽, 닫힌 문, 엘리베이터, 교수님, 단서를 막고, 맵 밖도 벽으로 친다.
     * 광선이나 이동이 맵 밖으로 나가도 벽에 막힌다.
     * Player.move와 렌더러가 이것만 보므로, 막히는 칸을 여기에 더하면 둘 다 고칠 필요가 없다.
     */
    public boolean isWall(int x, int y) {
        if (!isInside(x, y)) {
            return true;
        } else {
            return cells[y][x] == WALL
                    || isDoor(x, y)
                    || isElevator(x, y)
                    || isProfessor(x, y)
                    || isClue(x, y)
                    || isKeycard(x, y)
                    || isLockedDoor(x, y);
        }
    }

    /**
     * (x, y) 칸이 앞에서 E로 상호작용할 수 있는 칸인지 (문, 엘리베이터, 교수님, 단서).
     * World가 "E 키로 상호작용" 안내를 띄울지 정할 때 쓴다.
     * E로 쓰는 칸 종류를 추가하면(카드키, 잠긴 문) 여기에도 더한다. 그러면 안내도 따라온다
     */
    public boolean isInteractable(int x, int y) {
        return isDoor(x, y)
                || isElevator(x, y)
                || isProfessor(x, y)
                || isClue(x, y)
                || isKeycard(x, y)
                || isLockedDoor(x, y);
    }

    /**
     * (x, y) 칸이 닫힌 문인지. 렌더러가 문 색을 고르고, World가 E로 열 문을 찾을 때 쓴다.
     * 맵 밖은 문이 아니다
     */
    public boolean isDoor(int x, int y) {
        return isCell(x, y, DOOR);
    }

    /** (x, y) 칸이 엘리베이터인지. 렌더러가 엘리베이터 색을 고르고, World가 E로 탈 칸을 찾을 때 쓴다 */
    public boolean isElevator(int x, int y) {
        return isCell(x, y, ELEVATOR);
    }

    /** (x, y) 칸이 교수님인지. 렌더러가 교수님 색을 고르고, World가 E로 엔딩을 낼 칸을 찾을 때 쓴다 */
    public boolean isProfessor(int x, int y) {
        return isCell(x, y, PROFESSOR);
    }

    /**
     * (x, y) 칸이 단서('1'~'3')인지. 렌더러가 단서 색을 고르고, World가 E로 볼 단서를 찾을 때 쓴다.
     * char는 글자 번호(유니코드)라서 '1' <= c <= '3'처럼 크기 비교로 범위를 볼 수 있다
     */
    public boolean isClue(int x, int y) {
        return isInside(x, y) && cells[y][x] >= FIRST_CLUE && cells[y][x] <= LAST_CLUE;
    }

    /**
     * (x, y) 단서 칸이 몇 번째 단서인지 (1~3). 부르기 전에 isClue로 확인한다.
     * 글자끼리 빼면 번호 차이가 나온다: '1' - '1' = 0이라 1을 더해 '1' -> 1, '3' -> 3
     */
    public int getClueNumber(int x, int y) {
        return cells[y][x] - FIRST_CLUE + 1;
    }

    /** (x, y) 칸이 카드키인지. 렌더러가 카드키 색을 고르고, World가 E로 주울 칸을 찾을 때 쓴다 */
    public boolean isKeycard(int x, int y) {
        return isCell(x, y, KEYCARD);
    }

    /** (x, y) 칸이 잠긴 문인지. 렌더러가 잠긴 문 색을 고르고, World가 카드키로 열 칸을 찾을 때 쓴다 */
    public boolean isLockedDoor(int x, int y) {
        return isCell(x, y, LOCKED_DOOR);
    }

    // 문을 열면 그 칸을 빈 칸으로 바꾼다. 부르기 전에 isDoor로 확인한다.
    // 접근 지정자를 안 붙여서(package-private) 같은 model 패키지의 World만 부를 수 있다.
    // engine의 렌더러는 못 부르므로 "렌더러는 읽기만" 원칙을 컴파일러가 지켜 준다
    void openDoor(int x, int y) {
        cells[y][x] = EMPTY;
    }

    // 카드키를 주우면 그 칸을 벽으로 바꾼다. 카드키는 벽에 붙은 거치대라, 빈 칸으로 바꾸면 벽에 홈이 생긴다.
    // 부르기 전에 isKeycard로 확인한다 (openDoor와 같은 이유로 package-private)
    void removeKeycard(int x, int y) {
        cells[y][x] = WALL;
    }

    // 잠긴 문을 열면 그 칸을 빈 칸으로 바꾼다. 부르기 전에 isLockedDoor로 확인한다 (package-private)
    void unlockDoor(int x, int y) {
        cells[y][x] = EMPTY;
    }
}

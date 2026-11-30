package bluehour.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.Test;

// 맵 파일 검증. 맵 파일이 깨지면 게임은 켜자마자 꺼지는데, 맵은 코드가 아니라서
// 컴파일이나 checkstyle로는 못 잡는다. 그래서 테스트로 맵을 직접 읽어 확인한다.
// ./gradlew test (또는 check)로 돌리고, CI도 PR마다 돌린다.
class FloorTest {
    // 게임이 읽는 맵 전부. World의 FLOOR_PATHS와 같은 목록이다
    private static final String[] ALL_MAPS = {
        "/maps/1f.txt", "/maps/8f.txt", "/maps/3f.txt", "/maps/b1.txt"
    };
    // 엘리베이터가 있어야 하는 층 (마지막 층인 지하는 엘리베이터 대신 교수님이 있다)
    private static final String[] ELEVATOR_MAPS = {"/maps/1f.txt", "/maps/8f.txt", "/maps/3f.txt"};
    private static final String LAST_MAP = "/maps/b1.txt";

    // 1. 맵 모두 예외 없이 읽힌다.
    // 파일이 없으면 IOException, 어떤 줄이 첫 줄보다 짧으면 글자 위치 예외가 나서 테스트가 실패한다.
    // throws IOException: 예외를 잡지 않고 그대로 두면 JUnit이 실패로 표시한다
    @Test
    void allMapsLoad() throws IOException {
        for (String path : ALL_MAPS) {
            Floor.load(path);
        }
    }

    // 2. 테두리 칸이 전부 막혀 있다. 하나라도 뚫려 있으면 플레이어가 맵 밖으로 걸어 나간다.
    // 어떤 줄이 첫 줄보다 길어도 오른쪽 끝 칸이 벽이 아니게 되어 여기서 걸린다
    @Test
    void bordersAreWalls() throws IOException {
        for (String path : ALL_MAPS) {
            Floor floor = Floor.load(path);
            int right = floor.width() - 1;
            int bottom = floor.height() - 1;

            // 위·아래 줄
            for (int x = 0; x <= right; x++) {
                assertTrue(floor.isWall(x, 0), path + " 위쪽 테두리 (" + x + ", 0)");
                assertTrue(floor.isWall(x, bottom), path + " 아래쪽 테두리 (" + x + ", " + bottom + ")");
            }
            // 왼쪽·오른쪽 끝
            for (int y = 0; y <= bottom; y++) {
                assertTrue(floor.isWall(0, y), path + " 왼쪽 테두리 (0, " + y + ")");
                assertTrue(floor.isWall(right, y), path + " 오른쪽 테두리 (" + right + ", " + y + ")");
            }
        }
    }

    // 3. 시작 칸이 벽이 아니다.
    // 'S'가 아예 없으면 시작 좌표가 기본값 (0, 0) 테두리 벽으로 남아서 이것도 여기서 걸린다
    @Test
    void startIsNotWall() throws IOException {
        for (String path : ALL_MAPS) {
            Floor floor = Floor.load(path);
            assertFalse(floor.isWall(floor.getStartX(), floor.getStartY()), path + " 시작 칸이 막혀 있음");
        }
    }

    // 4-1. 8층·3층에는 엘리베이터가 있다. 없으면 다음 층으로 못 간다
    @Test
    void elevatorFloorsHaveElevator() throws IOException {
        for (String path : ELEVATOR_MAPS) {
            assertTrue(hasElevator(Floor.load(path)), path + "에 엘리베이터('>')가 없음");
        }
    }

    // 4-2. 지하에는 교수님이 있다. 없으면 엔딩을 못 본다
    @Test
    void lastFloorHasProfessor() throws IOException {
        assertTrue(hasProfessor(Floor.load(LAST_MAP)), LAST_MAP + "에 교수님('X')이 없음");
    }

    // 맵 전체를 훑어 엘리베이터 칸이 하나라도 있는지
    private boolean hasElevator(Floor floor) {
        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                if (floor.isElevator(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    // 맵 전체를 훑어 교수님 칸이 하나라도 있는지
    private boolean hasProfessor(Floor floor) {
        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                if (floor.isProfessor(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }
}

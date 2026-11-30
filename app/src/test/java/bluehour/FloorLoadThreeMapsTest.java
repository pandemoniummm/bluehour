package bluehour;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * 3개 맵 파일(b1.txt, 3f.txt, 8f.txt)을 각각 로드하고,
 * 2D 맵의 테두리/시작 좌표를 검증하는 테스트.
 * 맵 파일 위치 예시: src/test/resources/maps/b1.txt, maps/3f.txt, maps/8f.txt
 * Floor.load("/maps/b1.txt") 형식으로 동작하도록 로드 시도합니다.
 */
public class FloorLoadThreeMapsTest {

    // Floor.load를 여러 후보 패키지에서 시도해 로딩하는 헬퍼
    private Object loadFloorFromResource(String resourcePath) throws Exception {
        String[] classCandidates =
                new String[] {
                    "bluehour.Floor",
                    "bluehour.model.Floor",
                    "bluehour.model.floor.Floor",
                    "bluehour.puzzles.Floor" // 필요 시 확장
                };
        for (String clsName : classCandidates) {
            try {
                Class<?> cls = Class.forName(clsName);
                Method m = cls.getMethod("load", String.class);
                Object floor = m.invoke(null, resourcePath);
                if (floor != null) return floor;
            } catch (ClassNotFoundException | NoSuchMethodException e) {
                // 다음 후보로 넘어감
            } catch (Exception e) {
                // 로딩 실패 시 다음 후보로 넘어감
            }
        }
        throw new AssertionError("Floor.load 메서드를 찾지 못했거나 로딩 실패: " + resourcePath);
    }

    // Floor 인스턴스에서 2D 맵 격자를 얻는 방법 (가정에 따라 다를 수 있음)
    private int[][] extractGrid(Object floor) {
        if (floor == null) return null;
        Class<?> cls = floor.getClass();

        // 1) private int[][] 배열 필드 탐색
        for (Field f : cls.getDeclaredFields()) {
            if (f.getType() == int[][].class) {
                f.setAccessible(true);
                try {
                    return (int[][]) f.get(floor);
                } catch (IllegalAccessException ignored) {
                }
            }
        }

        // 2) getGrid() 같은 Getter 탐색
        try {
            Method m = cls.getMethod("getGrid");
            Object v = m.invoke(floor);
            if (v instanceof int[][]) return (int[][]) v;
        } catch (Exception ignored) {
        }

        return null;
    }

    // 3D 맵(다층) 격자 탐색 (없으면 null)
    private int[][][] extractGrid3D(Object floor) {
        if (floor == null) return null;
        Class<?> cls = floor.getClass();

        for (Field f : cls.getDeclaredFields()) {
            if (f.getType() == int[][][].class) {
                f.setAccessible(true);
                try {
                    return (int[][][]) f.get(floor);
                } catch (IllegalAccessException ignored) {
                }
            }
        }

        // getFloors() 같은 다층 맵 Getter 탐색 시도
        try {
            Method m = cls.getMethod("getFloors");
            Object v = m.invoke(floor);
            if (v instanceof int[][][]) return (int[][][]) v;
        } catch (Exception ignored) {
        }

        return null;
    }

    // Start 좌표 얻기 (가능한 여러 이름을 시도)
    private Integer getStartX(Object floor) {
        return tryIntGetterOrField(
                floor, new String[] {"getStartX", "startX", "startXCoord", "startXPos"});
    }

    private Integer getStartY(Object floor) {
        return tryIntGetterOrField(
                floor, new String[] {"getStartY", "startY", "startYCoord", "startYPos"});
    }

    private Integer tryIntGetterOrField(Object obj, String[] names) {
        Class<?> cls = obj.getClass();
        for (String name : names) {
            try {
                // Getter 탐색
                try {
                    Method m = cls.getMethod(name);
                    Object r = m.invoke(obj);
                    if (r instanceof Integer) return (Integer) r;
                } catch (NoSuchMethodException ignored) {
                }

                // 필드 탐색
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                Object r = f.get(obj);
                if (r instanceof Integer) return (Integer) r;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @Test
    void load_b1_map_independently() throws Exception {
        String resourcePath = "/maps/b1.txt";
        Assumptions.assumeTrue(resourceExists(resourcePath), "리소스 없음: " + resourcePath);
        Object floor = loadFloorFromResource(resourcePath);
        assertNotNull(floor, "Floor 로딩 실패: " + resourcePath);

        int[][] grid = extractGrid(floor);
        Assumptions.assumeTrue(grid != null, "2D 맵 격자를 찾지 못해 스킵합니다: " + resourcePath);

        int h = grid.length;
        int w = grid[0].length;
        // 테두리 체크
        for (int x = 0; x < w; x++) {
            assertEquals(1, grid[0][x], "테두리 상단이 벽이어야 함: " + resourcePath);
            assertEquals(1, grid[h - 1][x], "테두리 하단이 벽이어야 함: " + resourcePath);
        }
        for (int y = 0; y < h; y++) {
            assertEquals(1, grid[y][0], "테두리 좌측이 벽이어야 함: " + resourcePath);
            assertEquals(1, grid[y][w - 1], "테두리 우측이 벽이어야 함: " + resourcePath);
        }

        // 시작 좌표 검사
        Integer sx = getStartX(floor);
        Integer sy = getStartY(floor);
        assertNotNull(sx, "시작 X를 찾을 수 있어야 함: " + resourcePath);
        assertNotNull(sy, "시작 Y를 찾을 수 있어야 함: " + resourcePath);
        assertTrue(
                sx >= 0 && sy >= 0 && sy < grid.length && sx < grid[0].length,
                "시작 좌표가 맵 범위를 벗어나지 않아야 함: " + resourcePath);
        assertNotEquals(1, grid[sy][sx], "시작 칸은 벽이어서는 안 된다: " + resourcePath);
    }

    @Test
    void load_3f_map_independently() throws Exception {
        String resourcePath = "/maps/3f.txt";
        Assumptions.assumeTrue(resourceExists(resourcePath), "리소스 없음: " + resourcePath);
        Object floor = loadFloorFromResource(resourcePath);
        assertNotNull(floor, "Floor 로딩 실패: " + resourcePath);

        int[][] grid = extractGrid(floor);
        Assumptions.assumeTrue(grid != null, "2D 맵 격자를 찾지 못해 스킵합니다: " + resourcePath);

        int h = grid.length;
        int w = grid[0].length;
        for (int x = 0; x < w; x++) {
            assertEquals(1, grid[0][x], "테두리 상단이 벽이어야 함: " + resourcePath);
            assertEquals(1, grid[h - 1][x], "테두리 하단이 벽이어야 함: " + resourcePath);
        }
        for (int y = 0; y < h; y++) {
            assertEquals(1, grid[y][0], "테두리 좌측이 벽이어야 함: " + resourcePath);
            assertEquals(1, grid[y][w - 1], "테두리 우측이 벽이어야 함: " + resourcePath);
        }

        Integer sx = getStartX(floor);
        Integer sy = getStartY(floor);
        assertNotNull(sx, "시작 X를 찾을 수 있어야 함: " + resourcePath);
        assertNotNull(sy, "시작 Y를 찾을 수 있어야 함: " + resourcePath);
        assertTrue(
                sx >= 0 && sy >= 0 && sy < grid.length && sx < grid[0].length,
                "시작 좌표가 맵 범위를 벗어나지 않아야 함: " + resourcePath);
        assertNotEquals(1, grid[sy][sx], "시작 칸은 벽이어서는 안 된다: " + resourcePath);
    }

    @Test
    void load_8f_map_independently() throws Exception {
        String resourcePath = "/maps/8f.txt";
        Assumptions.assumeTrue(resourceExists(resourcePath), "리소스 없음: " + resourcePath);
        Object floor = loadFloorFromResource(resourcePath);
        assertNotNull(floor, "Floor 로딩 실패: " + resourcePath);

        int[][] grid = extractGrid(floor);
        Assumptions.assumeTrue(grid != null, "2D 맵 격자를 찾지 못해 스킵합니다: " + resourcePath);

        int h = grid.length;
        int w = grid[0].length;
        for (int x = 0; x < w; x++) {
            assertEquals(1, grid[0][x], "상단 벽: " + resourcePath);
            assertEquals(1, grid[h - 1][x], "하단 벽: " + resourcePath);
        }
        for (int y = 0; y < h; y++) {
            assertEquals(1, grid[y][0], "좌측 벽: " + resourcePath);
            assertEquals(1, grid[y][w - 1], "우측 벽: " + resourcePath);
        }

        Integer sx = getStartX(floor);
        Integer sy = getStartY(floor);
        assertNotNull(sx, "시작 X를 찾을 수 있어야 함: " + resourcePath);
        assertNotNull(sy, "시작 Y를 찾을 수 있어야 함: " + resourcePath);
        assertTrue(
                sx >= 0 && sy >= 0 && sy < grid.length && sx < grid[0].length,
                "시작 좌표가 맵 범위를 벗어나지 않아야 함: " + resourcePath);
        assertNotEquals(1, grid[sy][sx], "시작 칸은 벽이어서는 안 된다: " + resourcePath);
    }

    // 리소스 존재 여부를 ClassLoader 상에서 체크
    private boolean resourceExists(String resourcePath) {
        String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        URL url = Thread.currentThread().getContextClassLoader().getResource(path);
        return url != null;
    }
}

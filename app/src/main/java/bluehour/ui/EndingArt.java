package bluehour.ui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.geom.AffineTransform;

// 엔딩 배경 그림만 담당한다 (이미지 파일 없이 도형으로). 상태는 갖지 않고, EndingScreen이 넘긴 값대로 그리기만 한다.
// 1) 학교 정문 풍경: 색 묶음(Palette)만 바꿔서 새벽(공통), 다음 날 아침(회수), 폭로 뒤(폭로)에 쓴다
// 2) 책상 위 저장장치: 마지막 선택 장면
// 좌표는 모두 1280×720 기준. 사각형 배열은 {x, y, 너비, 높이}
final class EndingArt {

    // 정문 풍경 한 장에 쓰는 색 묶음. record는 값만 담는 클래스를 짧게 만드는 문법 (Java 16+).
    // 괄호 안 값이 전부 final 필드가 되고, 그 값을 다 받는 생성자와 p.skyTop() 같은 꺼내는 메서드가 자동으로 생긴다.
    // 교재 밖 문법이지만 값 25개짜리 생성자와 메서드를 손으로 쓰면 길고 틀리기 쉬워서 허용했다 (study.md "허용")
    record Palette(
            Color skyTop,
            Color skyMid,
            Color skyLow,
            Color sideBuilding,
            Color mainBuilding,
            Color windowOn,
            Color windowOff,
            Color sideWindowOn,
            Color sideWindowOff,
            Color tree,
            Color stone,
            Color stoneDark,
            Color glass,
            Color courtyard,
            Color stairs,
            Color roadTop,
            Color roadBottom,
            Color lampLight,
            Color redLight,
            Color redReflection,
            Color lampReflection,
            double treeFade, // 나무색을 본관 색 쪽으로 섞는 비율 (0이면 원래 색, 클수록 건물과 비슷)
            boolean verticalSky) {} // true면 하늘이 아래(지평선)에서 위로 어두워지고, false면 비스듬히

    private static final Color NONE = new Color(0, 0, 0, 0); // 완전히 투명 (반사 없음)

    // #region 색 묶음
    // 공통 엔딩: 파랗게 밝아오는 새벽. 하늘은 지평선 쪽이 밝은 하늘색, 위로 갈수록 짙은 남색.
    // 창문은 처음에 전부 켜져 있다
    static final Palette DAWN =
            new Palette(
                    new Color(0x070D26),
                    new Color(0x1E3566),
                    new Color(0x7FA6D0),
                    new Color(0x171C2E),
                    new Color(0x262C42),
                    new Color(240, 200, 130),
                    new Color(0x111526),
                    new Color(240, 200, 130, 150), // 뒤 건물 불빛은 흐리게
                    new Color(0x0D101C),
                    new Color(0x060914),
                    new Color(0x2C3248),
                    new Color(0x1E2335),
                    new Color(110, 130, 175, 110),
                    new Color(0x161B2C),
                    new Color(0x323A55),
                    new Color(0x1C2338),
                    new Color(0x070912),
                    new Color(210, 225, 255),
                    new Color(255, 60, 70),
                    new Color(255, 60, 70, 70),
                    new Color(210, 225, 255, 45),
                    0.25, // 새벽은 나무를 건물보다 조금 더 진하게
                    true);

    // 회수 엔딩: 다음 날 흐린 아침. 아무 일 없었던 것처럼 회색이고 불은 꺼져 있다
    static final Palette MORNING =
            new Palette(
                    new Color(0x8C96A6),
                    new Color(0xAAB2BE),
                    new Color(0xC9CDD3),
                    new Color(0x6A7282),
                    new Color(0x7C8494),
                    new Color(0x5A6272),
                    new Color(0x5A6272),
                    new Color(0x545C6C),
                    new Color(0x545C6C),
                    new Color(0x2E343F),
                    new Color(0x8D93A0),
                    new Color(0x737A88),
                    new Color(170, 185, 205, 160),
                    new Color(0x6A7080),
                    new Color(0x7E8492),
                    new Color(0x5F6573),
                    new Color(0x3A3F4A),
                    new Color(0x8F96A3), // 낮이라 가로등은 꺼짐
                    new Color(200, 80, 85),
                    NONE,
                    NONE,
                    0.25, // 아침도 나무를 건물보다 조금 더 진하게
                    false);

    // 폭로 엔딩: 해 진 직후의 탁한 남회색. 정문은 닫히고 통제선이 쳐진다
    static final Palette CLOSED =
            new Palette(
                    new Color(0x1A1F2C),
                    new Color(0x2B3242),
                    new Color(0x4A5163),
                    new Color(0x1F2433),
                    new Color(0x2C3244),
                    new Color(0x1A1E2A),
                    new Color(0x1A1E2A),
                    new Color(0x171B26),
                    new Color(0x171B26),
                    new Color(0x0B0E15),
                    new Color(0x3A4052),
                    new Color(0x2A2F3E),
                    new Color(90, 105, 130, 110),
                    new Color(0x1E2332),
                    new Color(0x2A3040),
                    new Color(0x232938),
                    new Color(0x0C0F16),
                    new Color(170, 185, 215),
                    new Color(255, 60, 70),
                    new Color(255, 60, 70, 50),
                    new Color(170, 185, 215, 30),
                    0.25, // 폭로 뉴스 장면도 나무를 건물보다 조금 더 진하게
                    false);
    // #endregion

    // #region 화면
    static final int SCREEN_WIDTH = 1280;
    static final int SCREEN_HEIGHT = 720;
    static final int ROAD_Y = 545; // 하늘이 끝나고 도로가 시작되는 높이
    // #endregion

    // #region 하늘
    // 비스듬한 하늘: 시작점·끝점을 비스듬히 둬서 오른쪽 아래(지평선)가 더 밝다.
    // 세로 하늘: 시작점은 화면 위, 끝점은 지평선(ROAD_Y)이라 아래로 갈수록 밝다
    private static final float[] SKY_STOPS = {0f, 0.55f, 1f}; // 세 색이 놓이는 위치(0~1)
    // 세로 하늘이 가장 밝아지는 높이. 지평선(ROAD_Y)은 정문과 건물에 가려서, 보이는 높이에서 밝아지게 올린다.
    // 이보다 아래는 마지막 색(가장 밝은 하늘색) 그대로 칠해진다
    private static final int SKY_BRIGHT_Y = 400;
    private static final float SKY_START_X = SCREEN_WIDTH * 0.3f;
    private static final float SKY_END_X = SCREEN_WIDTH * 0.7f;
    // #endregion

    // #region 건물
    // 뒤 건물(양옆 동, 시계탑)을 먼저, 본관을 나중에 그려서 본관이 앞에 온다
    private static final int[] LEFT_WING = {250, 140, 300, 400};
    private static final int[] RIGHT_WING = {990, 220, 130, 320};
    private static final int[] TOWER = {1115, 95, 70, 445};
    private static final int[] SPIRE = {1148, 20, 3, 50}; // 탑 꼭대기 첨탑
    private static final int[] TOWER_ROOF_X = {1115, 1150, 1185}; // 지붕 삼각형 세 꼭짓점
    private static final int[] TOWER_ROOF_Y = {95, 70, 95};
    private static final int[] MAIN_HALL = {600, 185, 400, 355};
    // #endregion

    // #region 창문
    // 창문 범위는 {왼쪽 x, 위 y, 오른쪽 x, 아래 y}. 이 안에 창문을 격자로 찍는다
    static final int WINDOW_GAP_Y = 24; // 한 층 높이
    static final int TOP_WINDOW_Y = 140; // 가장 높은 창문(시계탑)의 y
    private static final int WINDOW_WIDTH = 16;
    private static final int WINDOW_HEIGHT = 12;
    private static final int WINDOW_GAP_X = 26; // 창문 왼쪽 끝에서 다음 창문 왼쪽 끝까지
    private static final int[] LEFT_WING_WINDOWS = {400, 190, 540, 320};
    private static final int[] RIGHT_WING_WINDOWS = {1010, 265, 1110, 380};
    private static final int[] TOWER_WINDOWS = {1140, TOP_WINDOW_Y, 1165, 250};
    private static final int[] MAIN_HALL_WINDOWS = {616, 240, 990, 440};
    // #endregion

    // #region 나무
    // 줄기는 사각형, 잎 덩어리는 {중심 x, 중심 y, 가로 반지름, 세로 반지름, 테두리 원 반지름}
    // 가운데 나무는 정문 철문(x 440~500) 뒤에 서 있어서, 줄기 아래쪽이 철창 사이로 보인다
    private static final int[][] TRUNKS = {
        {10, 200, 104, 350}, {450, 360, 40, 180}, {1212, 300, 48, 250}
    };
    private static final int[][] CROWNS = {
        {110, 110, 150, 120, 34},
        {250, 60, 90, 70, 26},
        {430, 330, 95, 70, 24},
        {550, 380, 70, 50, 20},
        {1235, 270, 80, 100, 26}
    };
    private static final int CROWN_BUMPS = 18; // 잎 덩어리 테두리에 두르는 원 개수
    // 빛: 하늘에서 왼쪽 위로 들어온다고 보고, 잎 덩어리 왼쪽 위에 조금 밝은 덩어리를 한 겹 더 얹는다.
    // 덮이지 않은 오른쪽 아래가 그대로 어두워서 그늘이 된다
    // 나무가 건물보다 튀지 않게 나무색을 본관 색 쪽으로 섞는다. 섞는 비율은 장면마다 Palette.treeFade
    private static final double LIGHT_MIX = 0.1; // 나무색에 하늘색을 섞는 비율 (밝은 면)
    private static final double LIGHT_SCALE = 0.7; // 밝은 덩어리 크기 (원래 덩어리 대비)
    private static final double LIGHT_SHIFT = 0.2; // 밝은 덩어리를 왼쪽 위로 옮기는 양 (반지름 대비)
    private static final double TRUNK_LIGHT_MIX = 0.12; // 줄기 왼쪽 밝은 면
    private static final int TRUNK_LIGHT_WIDTH = 12; // 줄기 왼쪽 밝은 면 너비
    private static final int TRUNK_TAPER = 8; // 줄기 위쪽을 양옆으로 줄이는 양 (위로 갈수록 가늘게)
    // #endregion

    // #region 도로
    private static final int[] COURTYARD = {330, 490, 660, ROAD_Y - 490}; // 정문 안쪽 마당
    private static final int STAIR_COUNT = 4;
    private static final int[] STAIR_TOP = {700, 500, 200, 4}; // 맨 위 계단 한 줄
    private static final int STAIR_STEP_Y = 10; // 계단이 한 줄씩 내려가는 거리
    private static final int STAIR_WIDEN = 8; // 아래 계단일수록 양옆으로 넓어지는 양
    private static final Color CROSSWALK = new Color(255, 255, 255, 35);
    private static final int CROSSWALK_TOP = 660;
    private static final int CROSSWALK_BOTTOM = 676;
    private static final int CROSSWALK_MARGIN = 80; // 화면 양끝 여백
    private static final int CROSSWALK_GAP = 105; // 줄무늬 사이 간격
    private static final int STRIPE_WIDTH = 70;
    private static final int STRIPE_SLANT = 8; // 아래 변을 왼쪽으로 미는 양 (원근감)
    private static final int REFLECTION_TOP = ROAD_Y + 10; // 젖은 바닥 반사가 시작하는 높이
    private static final int REFLECTION_LENGTH = 120;
    // #endregion

    // #region 정문
    private static final Color GATE_BAR = new Color(0x0C0F1A);
    private static final int[] BOOTH = {0, 330, 330, 230}; // 경비실
    private static final int[] BOOTH_EAVE = {0, 330, 345, 22}; // 경비실 처마
    private static final int[] BOOTH_GLASS = {60, 390, 220, 80};
    private static final int MULLION_GAP = 55; // 유리 창틀 간격
    private static final int MULLION_WIDTH = 3;
    private static final int[] RED_LIGHT = {300, 364, 12, 14}; // 경비실 경광등
    private static final int[][] PILLARS = {{380, 420, 60, 140}, {960, 440, 30, 120}};
    // 철문은 {왼쪽 x, 위 y, 오른쪽 x, 아래 y}
    private static final int[][] GATES = {
        {335, 440, 380, 560}, {440, 440, 500, 560}, {905, 450, 960, 560}
    };
    private static final int[] CLOSED_GATE = {500, 450, 905, 560}; // 닫힌 정문 (폭로 엔딩)
    private static final int GATE_TOP_RAIL = 6;
    private static final int GATE_BOTTOM_RAIL = 8;
    private static final int GATE_BAR_WIDTH = 4;
    private static final int GATE_BAR_GAP = 9;
    private static final int[] WALL = {990, 380, 290, 180}; // 오른쪽 담장
    private static final int[] NAME_PLATE = {1060, 430, 170, 46}; // 학교 이름판 (글자는 넣지 않음)
    // #endregion

    // #region 통제선
    private static final int[] TAPE = {330, 500, 660, 22};
    private static final Color TAPE_YELLOW = new Color(0xC9A227);
    private static final Color TAPE_BLACK = new Color(0x15171C);
    private static final int TAPE_STRIPE_GAP = 28;
    private static final int TAPE_STRIPE_WIDTH = 14;
    // #endregion

    // #region 가로등
    // {x, 기둥 꼭대기 y}
    private static final int[][] LAMPS = {{300, 250}, {640, 330}, {690, 375}, {1035, 390}};
    private static final int LAMP_POST_WIDTH = 4;
    private static final int LAMP_ARM = 22; // 기둥에서 옆으로 뻗은 팔 길이
    private static final int LAMP_BULB_X = 14; // 팔에서 전구가 시작하는 위치
    private static final int[] LAMP_BULB = {12, 4}; // 전구 {너비, 높이}
    private static final int[][] LAMP_REFLECTIONS = {{316, 4}, {1052, 4}}; // {x, 너비}
    private static final int[] RED_REFLECTION = {306, 6};
    // #endregion

    // #region 책상 방 (마지막 선택)
    private static final int DESK_Y = 330; // 책상 뒤쪽 끝(벽과 만나는 선)
    private static final Color ROOM_WALL = new Color(0x0E1224);
    private static final Color DESK_FAR = new Color(0x1C1D26);
    private static final Color DESK_NEAR = new Color(0x2C2B33);
    private static final Color DESK_EDGE = new Color(255, 255, 255, 18);
    private static final int DESK_EDGE_HEIGHT = 2;
    private static final int[] ROOM_WINDOW = {140, 50, 420, 240};
    private static final Color ROOM_SKY_TOP = new Color(0x1C2A55);
    private static final Color ROOM_SKY_BOTTOM = new Color(0x5A5C8C);
    private static final Color ROOM_FRAME = new Color(0x1A1F33);
    private static final int ROOM_FRAME_WIDTH = 10;
    private static final int ROOM_MULLION_WIDTH = 8; // 가운데 십자 창틀
    private static final Color FAR_BUILDING = new Color(0x0A0D1A); // 창밖 멀리 건물
    // {창 안 x, 창 안 y, 너비}
    private static final int[][] FAR_BUILDINGS = {{0, 150, 120}, {150, 120, 90}, {270, 170, 150}};
    private static final Color WINDOW_LIGHT = new Color(110, 130, 200, 28); // 책상에 떨어진 창문 빛
    private static final int[] LIGHT_X = {200, 600, 1000, 360}; // 위 두 점, 아래 두 점
    private static final Color FRAME_SHADOW = new Color(10, 12, 20, 70); // 빛 위에 진 창틀 그림자
    private static final int[] FRAME_SHADOW_X = {394, 406, 690, 670};
    // #endregion

    // #region 저장장치
    // 모서리 없는 네모. 가운데를 축으로 14도 돌려 놓는다. 단자는 왼쪽
    private static final double STORAGE_ANGLE = Math.toRadians(14);
    private static final int[] STORAGE_PIVOT = {660, 410};
    private static final int[] STORAGE_BODY = {580, 384, 170, 56};
    private static final int BODY_TOP_HEIGHT = 14; // 본체 윗면(밝은 띠) 높이
    private static final int[] CONNECTOR = {534, 394, 46, 36};
    private static final int CONNECTOR_TOP_HEIGHT = 10; // 단자 윗면(밝은 띠) 높이
    private static final int[][] CONNECTOR_HOLES = {{550, 402}, {550, 415}};
    private static final int[] HOLE_SIZE = {10, 7};
    private static final int[] LED = {726, 406, 8, 8}; // 작은 표시등
    private static final int[] SHADOW_OFFSET = {6, 8}; // 그림자를 오른쪽 아래로 비키는 양
    private static final Color STORAGE_SHADOW = new Color(0, 0, 0, 110);
    private static final Color BODY_COLOR = new Color(0x6E7789);
    private static final Color BODY_TOP = new Color(0x8C95A8);
    private static final Color CONNECTOR_COLOR = new Color(0xAEB5C2);
    private static final Color CONNECTOR_TOP = new Color(0xD2D7E0);
    private static final Color HOLE_COLOR = new Color(0x4E5566);
    private static final Color LED_COLOR = new Color(120, 255, 160); // 단말기 초록

    // #endregion

    private EndingArt() {} // 그리기 도우미라 객체를 만들지 않는다

    // ===================== 정문 풍경 =====================

    // 풍경 전체를 뒤에서 앞으로 그린다. 나중에 그린 것이 위에 덮인다.
    // darkUntilY: 창문 아래 끝이 이 높이 이하(더 위)면 꺼진 색 (커질수록 위층부터 꺼진다).
    // gateClosed: true면 정문을 닫고 통제선을 친다
    static void drawCampus(Graphics2D g2, Palette p, int darkUntilY, boolean gateClosed) {
        drawSky(g2, p);
        drawBuildings(g2, p, darkUntilY);
        g2.setColor(p.courtyard());
        fillRect(g2, COURTYARD);
        drawTrees(g2, p);
        drawRoad(g2, p);
        drawGate(g2, p, gateClosed);
        drawLamps(g2, p);
        if (gateClosed) {
            drawTape(g2); // 통제선은 가로등 기둥보다 앞이라 맨 마지막에
        }
    }

    private static void drawSky(Graphics2D g2, Palette p) {
        Color[] colors = {p.skyTop(), p.skyMid(), p.skyLow()};
        // 세로 하늘은 시작점과 끝점의 x를 같게 둬서 위아래로만 색이 바뀐다
        float startX = p.verticalSky() ? 0 : SKY_START_X;
        float endX = p.verticalSky() ? 0 : SKY_END_X;
        float endY = p.verticalSky() ? SKY_BRIGHT_Y : ROAD_Y;
        g2.setPaint(new LinearGradientPaint(startX, 0, endX, endY, SKY_STOPS, colors));
        g2.fillRect(0, 0, SCREEN_WIDTH, ROAD_Y);
    }

    private static void drawBuildings(Graphics2D g2, Palette p, int darkUntilY) {
        g2.setColor(p.sideBuilding());
        fillRect(g2, LEFT_WING);
        fillRect(g2, RIGHT_WING);
        fillRect(g2, TOWER);
        fillRect(g2, SPIRE);
        g2.fillPolygon(TOWER_ROOF_X, TOWER_ROOF_Y, TOWER_ROOF_X.length);
        drawWindows(g2, LEFT_WING_WINDOWS, p.sideWindowOn(), p.sideWindowOff(), darkUntilY);
        drawWindows(g2, RIGHT_WING_WINDOWS, p.sideWindowOn(), p.sideWindowOff(), darkUntilY);
        drawWindows(g2, TOWER_WINDOWS, p.sideWindowOn(), p.sideWindowOff(), darkUntilY);

        g2.setColor(p.mainBuilding());
        fillRect(g2, MAIN_HALL);
        drawWindows(g2, MAIN_HALL_WINDOWS, p.windowOn(), p.windowOff(), darkUntilY);
    }

    // area 안에 창문을 격자로 찍는다. 창문 아래 끝이 darkUntilY 이하(더 위)면 꺼진 색
    private static void drawWindows(
            Graphics2D g2, int[] area, Color on, Color off, int darkUntilY) {
        for (int y = area[1]; y + WINDOW_HEIGHT <= area[3]; y += WINDOW_GAP_Y) {
            boolean lit = y + WINDOW_HEIGHT > darkUntilY;
            g2.setColor(lit ? on : off);
            for (int x = area[0]; x + WINDOW_WIDTH <= area[2]; x += WINDOW_GAP_X) {
                g2.fillRect(x, y, WINDOW_WIDTH, WINDOW_HEIGHT);
            }
        }
    }

    private static void drawTrees(Graphics2D g2, Palette p) {
        Color dark = mix(p.tree(), p.mainBuilding(), p.treeFade());
        Color crownLight = mix(dark, p.skyMid(), LIGHT_MIX);
        Color trunkLight = mix(dark, p.skyMid(), TRUNK_LIGHT_MIX);

        // 줄기: 위가 조금 가는 사다리꼴 + 왼쪽에 밝은 면 한 줄
        for (int[] t : TRUNKS) {
            int x = t[0];
            int y = t[1];
            int w = t[2];
            int h = t[3];
            int[] xs = {x + TRUNK_TAPER, x + w - TRUNK_TAPER, x + w, x};
            int[] ys = {y, y, y + h, y + h};
            g2.setColor(dark);
            g2.fillPolygon(xs, ys, xs.length);
            g2.setColor(trunkLight);
            g2.fillRect(x + TRUNK_TAPER, y, TRUNK_LIGHT_WIDTH, h);
        }

        // 잎: 어두운 덩어리 전체를 먼저, 그 위에 왼쪽 위로 비킨 작은 밝은 덩어리
        for (int[] c : CROWNS) {
            g2.setColor(dark);
            drawCrown(g2, c[0], c[1], c[2], c[3], c[4]);
        }
        g2.setColor(crownLight);
        for (int[] c : CROWNS) {
            int cx = (int) (c[0] - c[2] * LIGHT_SHIFT);
            int cy = (int) (c[1] - c[3] * LIGHT_SHIFT);
            drawCrown(
                    g2,
                    cx,
                    cy,
                    (int) (c[2] * LIGHT_SCALE),
                    (int) (c[3] * LIGHT_SCALE),
                    (int) (c[4] * LIGHT_SCALE));
        }
    }

    // 두 색을 t 비율로 섞는다 (t=0이면 a, t=1이면 b). 빨강·초록·파랑을 각각 섞는다
    private static Color mix(Color a, Color b, double t) {
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, g, bl);
    }

    // 잎 덩어리: 가운데 큰 타원 + 테두리를 따라 작은 원을 둘러 울퉁불퉁하게.
    // 테두리 위 점은 원의 공식 (중심 + 반지름 × cos, sin)으로 구한다
    private static void drawCrown(Graphics2D g2, int cx, int cy, int rx, int ry, int bump) {
        g2.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
        for (int i = 0; i < CROWN_BUMPS; i++) {
            double angle = 2 * Math.PI * i / CROWN_BUMPS;
            // 원 크기를 70~110%로 조금씩 다르게. Random 대신 i로 계산해서 매번 같은 모양
            int r = bump * (7 + (i * 3) % 5) / 10;
            int x = (int) (cx + rx * Math.cos(angle));
            int y = (int) (cy + ry * Math.sin(angle));
            g2.fillOval(x - r, y - r, r * 2, r * 2);
        }
    }

    private static void drawRoad(Graphics2D g2, Palette p) {
        g2.setPaint(new GradientPaint(0, ROAD_Y, p.roadTop(), 0, SCREEN_HEIGHT, p.roadBottom()));
        g2.fillRect(0, ROAD_Y, SCREEN_WIDTH, SCREEN_HEIGHT - ROAD_Y);

        // 계단: 아래로 갈수록 양옆으로 넓어진다
        g2.setColor(p.stairs());
        for (int i = 0; i < STAIR_COUNT; i++) {
            g2.fillRect(
                    STAIR_TOP[0] - i * STAIR_WIDEN,
                    STAIR_TOP[1] + i * STAIR_STEP_Y,
                    STAIR_TOP[2] + i * STAIR_WIDEN * 2,
                    STAIR_TOP[3]);
        }

        // 횡단보도: 아래 변을 왼쪽으로 민 평행사변형을 반복
        g2.setColor(CROSSWALK);
        for (int x = CROSSWALK_MARGIN; x < SCREEN_WIDTH - CROSSWALK_MARGIN; x += CROSSWALK_GAP) {
            int[] xs = {x, x + STRIPE_WIDTH, x + STRIPE_WIDTH - STRIPE_SLANT, x - STRIPE_SLANT};
            int[] ys = {CROSSWALK_TOP, CROSSWALK_TOP, CROSSWALK_BOTTOM, CROSSWALK_BOTTOM};
            g2.fillPolygon(xs, ys, xs.length);
        }

        // 젖은 바닥 반사: 빛 아래로 길고 가는 반투명 띠
        g2.setColor(p.redReflection());
        g2.fillRect(RED_REFLECTION[0], REFLECTION_TOP, RED_REFLECTION[1], REFLECTION_LENGTH);
        g2.setColor(p.lampReflection());
        for (int[] r : LAMP_REFLECTIONS) {
            g2.fillRect(r[0], REFLECTION_TOP, r[1], REFLECTION_LENGTH);
        }
    }

    private static void drawGate(Graphics2D g2, Palette p, boolean gateClosed) {
        g2.setColor(p.stone());
        fillRect(g2, BOOTH);
        g2.setColor(p.stoneDark());
        fillRect(g2, BOOTH_EAVE);
        g2.setColor(p.glass());
        fillRect(g2, BOOTH_GLASS);
        g2.setColor(p.stoneDark());
        for (int x = BOOTH_GLASS[0]; x <= BOOTH_GLASS[0] + BOOTH_GLASS[2]; x += MULLION_GAP) {
            g2.fillRect(x, BOOTH_GLASS[1], MULLION_WIDTH, BOOTH_GLASS[3]);
        }
        g2.setColor(p.redLight());
        fillRect(g2, RED_LIGHT);

        g2.setColor(p.stone());
        for (int[] pillar : PILLARS) {
            fillRect(g2, pillar);
        }

        g2.setColor(GATE_BAR);
        for (int[] gate : GATES) {
            drawBars(g2, gate);
        }
        if (gateClosed) {
            drawBars(g2, CLOSED_GATE);
        }

        g2.setColor(p.stone());
        fillRect(g2, WALL);
        g2.setColor(p.stoneDark());
        fillRect(g2, NAME_PLATE);
    }

    // 철문: 위아래 가로대 + 일정 간격의 세로 막대. area는 {왼쪽 x, 위 y, 오른쪽 x, 아래 y}
    private static void drawBars(Graphics2D g2, int[] area) {
        int width = area[2] - area[0];
        int height = area[3] - area[1];
        g2.fillRect(area[0], area[1], width, GATE_TOP_RAIL);
        g2.fillRect(area[0], area[3] - GATE_BOTTOM_RAIL, width, GATE_BOTTOM_RAIL);
        for (int x = area[0]; x < area[2]; x += GATE_BAR_GAP) {
            g2.fillRect(x, area[1], GATE_BAR_WIDTH, height);
        }
    }

    // 통제선: 노란 띠 위에 검은 사선 줄무늬. setClip으로 띠 밖으로 삐져나간 줄무늬는 그리지 않는다
    private static void drawTape(Graphics2D g2) {
        int x0 = TAPE[0];
        int y0 = TAPE[1];
        int height = TAPE[3];
        g2.setClip(x0, y0, TAPE[2], height);
        g2.setColor(TAPE_YELLOW);
        fillRect(g2, TAPE);
        g2.setColor(TAPE_BLACK);
        for (int x = x0 - height; x < x0 + TAPE[2]; x += TAPE_STRIPE_GAP) {
            int[] xs = {x, x + TAPE_STRIPE_WIDTH, x + TAPE_STRIPE_WIDTH + height, x + height};
            int[] ys = {y0 + height, y0 + height, y0, y0};
            g2.fillPolygon(xs, ys, xs.length);
        }
        g2.setClip(null); // 잘라 그리기를 풀어서 다음 그림에 영향이 없게
    }

    private static void drawLamps(Graphics2D g2, Palette p) {
        for (int[] lamp : LAMPS) {
            int x = lamp[0];
            int top = lamp[1];
            g2.setColor(p.stoneDark());
            g2.fillRect(x, top, LAMP_POST_WIDTH, REFLECTION_TOP - top);
            g2.fillRect(x, top, LAMP_ARM, LAMP_POST_WIDTH);
            g2.setColor(p.lampLight());
            g2.fillRect(x + LAMP_BULB_X, top + LAMP_POST_WIDTH, LAMP_BULB[0], LAMP_BULB[1]);
        }
    }

    // ===================== 책상 위 저장장치 =====================

    // 어두운 방: 벽, 창문(창밖 새벽), 책상, 창문 빛, 저장장치
    static void drawDesk(Graphics2D g2) {
        g2.setColor(ROOM_WALL);
        g2.fillRect(0, 0, SCREEN_WIDTH, DESK_Y);
        g2.setPaint(new GradientPaint(0, DESK_Y, DESK_FAR, 0, SCREEN_HEIGHT, DESK_NEAR));
        g2.fillRect(0, DESK_Y, SCREEN_WIDTH, SCREEN_HEIGHT - DESK_Y);
        g2.setColor(DESK_EDGE);
        g2.fillRect(0, DESK_Y, SCREEN_WIDTH, DESK_EDGE_HEIGHT);

        // 창문 빛이 책상에 떨어진 자리와 그 위의 창틀 그림자 (위 두 점은 책상 끝, 아래 두 점은 화면 끝)
        int[] ys = {DESK_Y, DESK_Y, SCREEN_HEIGHT, SCREEN_HEIGHT};
        g2.setColor(WINDOW_LIGHT);
        g2.fillPolygon(LIGHT_X, ys, ys.length);
        g2.setColor(FRAME_SHADOW);
        g2.fillPolygon(FRAME_SHADOW_X, ys, ys.length);

        drawRoomWindow(g2);
        drawStorage(g2);
    }

    private static void drawRoomWindow(Graphics2D g2) {
        int x = ROOM_WINDOW[0];
        int y = ROOM_WINDOW[1];
        int w = ROOM_WINDOW[2];
        int h = ROOM_WINDOW[3];
        g2.setPaint(new GradientPaint(0, y, ROOM_SKY_TOP, 0, y + h, ROOM_SKY_BOTTOM));
        g2.fillRect(x, y, w, h);

        g2.setColor(FAR_BUILDING);
        for (int[] b : FAR_BUILDINGS) {
            g2.fillRect(x + b[0], y + b[1], b[2], h - b[1]);
        }

        // 창틀: 바깥 네 변 + 가운데 십자
        int f = ROOM_FRAME_WIDTH;
        g2.setColor(ROOM_FRAME);
        g2.fillRect(x - f, y - f, w + f * 2, f);
        g2.fillRect(x - f, y + h, w + f * 2, f);
        g2.fillRect(x - f, y, f, h);
        g2.fillRect(x + w, y, f, h);
        g2.fillRect(x + w / 2 - ROOM_MULLION_WIDTH / 2, y, ROOM_MULLION_WIDTH, h);
        g2.fillRect(x, y + h / 2 - ROOM_MULLION_WIDTH / 2, w, ROOM_MULLION_WIDTH);
    }

    // 저장장치. rotate로 좌표계를 돌린 뒤 평범한 사각형을 그리면 비스듬히 놓인 것처럼 보인다.
    // 다 그리면 돌리기 전 좌표계로 되돌린다 (안 그러면 뒤에 그리는 글자까지 기울어진다)
    private static void drawStorage(Graphics2D g2) {
        AffineTransform saved = g2.getTransform();
        g2.rotate(STORAGE_ANGLE, STORAGE_PIVOT[0], STORAGE_PIVOT[1]);

        g2.setColor(STORAGE_SHADOW);
        g2.fillRect(
                STORAGE_BODY[0] + SHADOW_OFFSET[0],
                STORAGE_BODY[1] + SHADOW_OFFSET[1],
                STORAGE_BODY[2],
                STORAGE_BODY[3]);

        // 본체와 단자: 기본색 위에 더 밝은 윗면 띠를 얹어 입체감
        g2.setColor(BODY_COLOR);
        fillRect(g2, STORAGE_BODY);
        g2.setColor(BODY_TOP);
        g2.fillRect(STORAGE_BODY[0], STORAGE_BODY[1], STORAGE_BODY[2], BODY_TOP_HEIGHT);
        g2.setColor(CONNECTOR_COLOR);
        fillRect(g2, CONNECTOR);
        g2.setColor(CONNECTOR_TOP);
        g2.fillRect(CONNECTOR[0], CONNECTOR[1], CONNECTOR[2], CONNECTOR_TOP_HEIGHT);
        g2.setColor(HOLE_COLOR);
        for (int[] hole : CONNECTOR_HOLES) {
            g2.fillRect(hole[0], hole[1], HOLE_SIZE[0], HOLE_SIZE[1]);
        }
        g2.setColor(LED_COLOR);
        fillRect(g2, LED);

        g2.setTransform(saved);
    }

    // {x, y, 너비, 높이} 배열 하나로 사각형을 칠한다
    private static void fillRect(Graphics2D g2, int[] rect) {
        g2.fillRect(rect[0], rect[1], rect[2], rect[3]);
    }
}

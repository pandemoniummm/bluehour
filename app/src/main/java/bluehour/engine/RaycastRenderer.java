package bluehour.engine;

import bluehour.model.Floor;
import bluehour.model.Player;
import bluehour.model.World;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

/**
 * 1인칭 화면을 그린다 (레이캐스팅). World를 읽기만 하고, 그린 그림(BufferedImage)을 GamePanel에 넘긴다.
 * <p>
 * 한 프레임에 하는 일 (render 안의 [1]~[5] 표시와 같다)<br>
 *   [1] 천장·바닥: 가운데(먼 곳)에서 위·아래 끝(가까운 곳)으로 한 줄씩, 거리와 층 분위기(안개·틴트)에 따라 칠한다<br>
 *   [2] 광선 방향: 화면 세로줄 x마다 부채꼴 안 위치(cameraX)를 구하고 광선 방향을 정한다<br>
 *   [3] DDA 준비: 출발 칸(mapX/Y), 경계선 사이 간격(deltaDist), 어느 쪽으로 가나(step),
 *       첫 경계선까지 남은 길이(sideDist)<br>
 *   [4] DDA: 더 가까운 경계선부터 한 칸씩 넘으며 벽 칸을 찾는다<br>
 *   [5] 벽 그리기: 벽까지 수직 거리 → 면 안 가로 위치(wallX) → 벽 높이(화면 높이 × 배율 / 거리)
 *       → 거리와 층 분위기에 따라 어둡게 → 세로선 한 줄 칠하기 → 걸레받이·몰딩·단서 게시물·카드키 거치대·문짝 덧칠하기
 * <p>
 * [2]~[5]는 세로줄(RENDER_WIDTH개)마다 반복한다. 플레이어는 움직이지 않고 계산만 한다.
 * <p>
 * 참고: Lode Vandevenne의 레이캐스팅 튜토리얼 https://lodev.org/cgtutor/raycasting.html
 *      (DDA 방법과 변수 이름 deltaDist, sideDist, perpWallDist, wallX를 여기서 따왔다)
 *      docs/dev/study.md 3번, DDA 광선 실험실 https://pandemoniummm.github.io/bluehour/raycast.html (브라우저로 열어 한 걸음씩 볼 수 있다)
 */
public class RaycastRenderer {
    // #region 해상도
    // 내부 해상도. 창 안쪽 크기(1280×720)와 같게 그려 GamePanel이 늘리지 않고 그대로 붙인다.
    // 작게 그려 늘리면 비스듬한 벽 윗선의 계단이 크게 보여서 창 크기에 맞췄다.
    // 움직일 때 끊기면 960×540처럼 줄인다 (GamePanel이 창 크기로 늘려 붙인다)
    private static final int RENDER_WIDTH = 1280;
    private static final int RENDER_HEIGHT = 720;
    // #endregion

    // #region 벽 높이와 거리 어둡게
    // 1.0 = 벽 높이가 화면 높이 ÷ 거리 그대로. 키울수록 층고가 높아 보인다 (넓은 방이 납작해 보이지 않게)
    private static final double WALL_HEIGHT_SCALE = 2.0;
    private static final double MIN_BRIGHTNESS = 0.2; // 아무리 멀어도 이만큼은 보인다 (0이면 완전 검정)
    // 걸레받이: 벽 아래쪽 띠. 벽이 바닥에 닿은 선이 생겨서 벽이 떠 보이지 않는다
    private static final double BASEBOARD_RATIO = 0.06; // 벽 높이의 6%
    // 천장 몰딩: 벽 위쪽 띠. 벽이 천장에 닿은 선이 생긴다. 걸레받이보다 얇게
    private static final double MOLDING_RATIO = 0.03; // 벽 높이의 3%
    // 디더링: 밝기를 정수로 자를 때 생기는 계단(밴딩)을 가린다.
    // 줄 번호에 따라 반올림 기준을 0, 0.5, 0.25, 0.75로 어긋나게 해서 이웃 줄끼리 섞이게 한다.
    // 벽은 세로줄(x), 천장·바닥은 가로줄(row) 단위로 칠해서 한 방향으로만 섞인다
    private static final double[] DITHER_OFFSETS = {0.0, 0.5, 0.25, 0.75};
    // #endregion

    // #region 층별 분위기 (안개·틴트)
    // stage.md "층별 분위기". 순서는 World.FLOOR_PATHS와 같다: 1층, 8층, 3층, 지하.
    // 층을 늘리면 여기도 한 줄씩 늘린다 (안 늘리면 그 층에서 배열 범위 밖 에러로 멈춘다)
    // 안개: 이 거리(칸)를 갈 때마다 밝기가 약 1/3로 준다.
    // 짧으면 코앞만 보여 답답하고(3층), 길면 넓이가 느껴진다(지하). 너무 길면 훤해서 무섭지 않다
    private static final double[] FOG_BY_FLOOR = {10.0, 6.0, 4.0, 8.0};
    // 틴트: 빨강·초록·파랑에 곱하는 배율 (영상 보정의 RGB 게인과 같다). 1이면 원래 색
    private static final double[][] TINT_BY_FLOOR = {
        {1.12, 1.14, 1.18}, // 1층: 로비라 밝고 차가운 흰색 (전체를 올리고 파랑을 조금 더)
        {0.97, 0.99, 1.04}, // 8층: 무난. 평범한 사무실의 어두운 남색을 조금 더
        {0.97, 1.04, 0.93}, // 3층: 답답. 낡은 형광등 아래 칙칙한 초록빛
        // 지하: 붉은 기 살짝. 팔레트가 푸른 회색이라 빨강만 올리면 보라가 돼서 파랑을 더 내린다.
        // 세게 하지 않는다 (빨강은 귀환 비상등과 위험 표시용으로 아낀다)
        {1.12, 0.92, 0.84},
    };
    // #endregion

    // #region 단서 게시물
    // 단서 칸 면 위에 붙은 게시물 위치. 면을 0~1로 본 비율이다
    // 가로: 면 왼쪽 0 ~ 오른쪽 1, 세로: 벽 위 끝 0 ~ 아래 끝 1
    private static final double POSTER_LEFT = 0.25;
    private static final double POSTER_RIGHT = 0.75;
    private static final double POSTER_TOP = 0.30;
    private static final double POSTER_BOTTOM = 0.60;
    // #endregion

    // #region 문짝 (문, 잠긴 문, 엘리베이터)
    // 문 칸 면 가운데에 바닥까지 닿는 문짝을 그린다. 비율 기준은 단서 게시물과 같다
    private static final double DOOR_LEFT = 0.15;
    private static final double DOOR_RIGHT = 0.85;
    private static final double DOOR_TOP = 0.35; // 눈높이(0.5)보다 조금 위
    private static final double DOOR_FRAME = 0.03; // 문틀 두께. 문짝 바깥에 이만큼 어두운 테를 두른다
    // 엘리베이터 가운데 틈: 면 가운데(0.5)에서 양옆으로 이만큼을 어둡게 칠해 문 두 짝으로 보이게 한다
    private static final double ELEVATOR_SEAM_X = 0.5;
    private static final double ELEVATOR_SEAM_HALF_WIDTH = 0.01;
    // #endregion

    // #region 카드키 거치대
    // 카드키 칸 면 위에 붙은 거치대(어두운 상자)와 그 안의 카드. 비율 기준은 단서 게시물과 같다
    // 눈높이(0.5) 바로 아래에 둬서 손 뻗으면 닿는 높이로 보이게 한다
    private static final double HOLDER_LEFT = 0.30;
    private static final double HOLDER_RIGHT = 0.70;
    private static final double HOLDER_TOP = 0.48;
    private static final double HOLDER_BOTTOM = 0.64;
    private static final double CARD_LEFT = 0.38;
    private static final double CARD_RIGHT = 0.62;
    private static final double CARD_TOP = 0.51;
    private static final double CARD_BOTTOM = 0.61;
    // #endregion

    // #region 색
    // 화면 색 (헥스코드: 디자인 툴에서 그대로 복사해 #만 0x로 바꾼다)
    private static final Color CEILING_COLOR = new Color(0x3A404D); // 푸른 회색 (벽보다 조금 어둡게, 바닥보다 밝게)
    private static final Color FLOOR_COLOR = new Color(0x23262D); // 푸른 기 도는 짙은 회색
    // 벽이 천장·바닥보다 너무 밝으면 벽만 떠 보여서, 천장을 올리지 않고 벽을 낮췄다 (분위기는 어둡게 유지)
    private static final Color WALL_COLOR = new Color(0x555B66); // 세로선 벽 (밝음)
    private static final Color WALL_DARK_COLOR = new Color(0x393E48); // 가로선 벽 (어두움)
    private static final Color BASEBOARD_COLOR = new Color(0x343842); // 세로선 걸레받이 (밝음)
    private static final Color BASEBOARD_DARK_COLOR = new Color(0x2A2D35); // 가로선 걸레받이 (어두움)
    // 몰딩은 벽보다 조금 밝게: 걸레받이(어두움)와 반대로 위쪽 끝을 밝은 선으로 마감한다
    private static final Color MOLDING_COLOR = new Color(0x5C626D); // 세로선 몰딩 (밝음)
    private static final Color MOLDING_DARK_COLOR = new Color(0x3F444E); // 가로선 몰딩 (어두움)
    private static final Color DOOR_COLOR = new Color(0x7A5C3E); // 세로선 문 (밝음)
    private static final Color DOOR_DARK_COLOR = new Color(0x523D29); // 가로선 문 (어두움)
    private static final Color ELEVATOR_COLOR = new Color(0x9C8A4E); // 세로선 엘리베이터 (밝음)
    private static final Color ELEVATOR_DARK_COLOR = new Color(0x685C34); // 가로선 엘리베이터 (어두움)
    private static final Color DOOR_FRAME_COLOR = new Color(0x26292F); // 문틀 (걸레받이보다 조금 어둡게)
    private static final Color ELEVATOR_SEAM_COLOR = new Color(0x2E2818); // 엘리베이터 문 사이 틈
    private static final Color HOLDER_COLOR = new Color(0x1E2025); // 카드키 거치대 (벽보다 훨씬 어둡게 해 카드가 튀게)
    // 교수님은 바랜 흰색: 사람 느낌을 내고, 파랑(배경 톤)·빨강(위험 표시)과 겹치지 않게
    // 교수님 칸: 봉인 구역 벽에 박힌 유리창처럼 하늘색 (색만 다른 벽이라 비쳐 보이지는 않는다)
    private static final Color PROFESSOR_COLOR = new Color(0x9FD4E8); // 세로선 교수님 (밝음)
    private static final Color PROFESSOR_DARK_COLOR = new Color(0x6A9AAE); // 가로선 교수님 (어두움)
    // 단서는 탁한 초록: 칠판·게시판 느낌. 문(갈색), 엘리베이터(금색), 교수님(흰색)과 구분된다
    private static final Color CLUE_COLOR = new Color(0x6E8B5E); // 세로선 단서 (밝음)
    private static final Color CLUE_DARK_COLOR = new Color(0x4A5D3F); // 가로선 단서 (어두움)
    // 카드키는 주황: 줍는 물건이라 눈에 띄게. 파랑·빨강과 겹치지 않고 엘리베이터(금색)보다 붉다
    private static final Color KEYCARD_COLOR = new Color(0xC8783C); // 세로선 카드키 (밝음)
    private static final Color KEYCARD_DARK_COLOR = new Color(0x86502A); // 가로선 카드키 (어두움)
    // 잠긴 문은 회보라: 일반 문(갈색)과 구분되고, 카드키가 필요하다는 걸 다른 색으로 보여 준다
    private static final Color LOCKED_DOOR_COLOR = new Color(0x6A5F7E); // 세로선 잠긴 문 (밝음)
    private static final Color LOCKED_DOOR_DARK_COLOR = new Color(0x463F54); // 가로선 잠긴 문 (어두움)
    // #endregion

    // 화면을 그릴 도화지 한 장 (RENDER_WIDTH × RENDER_HEIGHT). render()가 매 프레임 이 위에 덮어 그린다.
    // 프레임마다 new로 새로 만들지 않는 이유: 1초에 60장씩 생기고 버려져서
    // 자바가 치우는 동안(GC) 화면이 끊길 수 있다.
    // TYPE_INT_RGB: 점마다 빨강·초록·파랑만 저장 (투명도 없음. 투명도가 필요하면 ARGB)
    private final BufferedImage frame =
            new BufferedImage(RENDER_WIDTH, RENDER_HEIGHT, BufferedImage.TYPE_INT_RGB);

    // 이번 프레임의 층 분위기. render()가 시작할 때 층 번호로 골라 담고, brightness()와 darken()이 읽는다
    private double fog;
    private double[] tint;

    /** world를 읽어서 한 프레임을 그린 다음 돌려준다. 상태는 읽기만 한다 */
    public BufferedImage render(World world) {
        // 이번 층의 안개와 틴트를 고른다. 층이 바뀌면 다음 프레임부터 바로 바뀐다
        int floorIndex = world.getFloorIndex();
        fog = FOG_BY_FLOOR[floorIndex];
        tint = TINT_BY_FLOOR[floorIndex];

        // 도화지(frame)에 그릴 그래픽 컨텍스트를 빌려온다
        Graphics g = frame.getGraphics();

        // [1] 천장·바닥. 가운데(먼 곳)에서 위·아래 끝(가까운 곳)으로 한 줄씩 칠한다.
        // 줄마다 그 줄에 보이는 바닥까지 거리를 구해 벽과 같은 공식으로 어둡게 한다
        int half = RENDER_HEIGHT / 2;
        for (int row = 1; row <= half; row++) { // row: 가운데에서 몇 줄 떨어졌나 (0이면 거리가 무한대라 1부터)
            double rowDist = WALL_HEIGHT_SCALE * RENDER_HEIGHT / (2.0 * row);
            double light = brightness(rowDist);
            g.setColor(darken(FLOOR_COLOR, light, row));
            g.fillRect(0, half + row - 1, RENDER_WIDTH, 1); // 가운데 아래쪽 = 바닥
            g.setColor(darken(CEILING_COLOR, light, row));
            g.fillRect(0, half - row, RENDER_WIDTH, 1); // 가운데 위쪽 = 천장 (바닥과 대칭)
        }

        // 세로줄마다 광선을 쏴서 벽을 그린다 (레이캐스팅)
        // 세로줄 전부 같은 값이라 반복문 밖에서 한 번만 꺼낸다
        // pos: 플레이어 위치, dir: 바라보는 방향, plane: 시야를 양옆으로 펼치는 카메라 평면 (자세한 건 Player)
        Player player = world.getPlayer();
        double posX = player.getPosX();
        double posY = player.getPosY();
        double dirX = player.getDirX();
        double dirY = player.getDirY();
        double planeX = player.getPlaneX();
        double planeY = player.getPlaneY();

        // 벽인지 물어볼 맵
        Floor floor = world.getFloor();

        // 화면 세로줄 x마다 광선 하나 (매 프레임 RENDER_WIDTH개). 플레이어는 움직이지 않고 계산만 한다
        for (int x = 0; x < RENDER_WIDTH; x++) {
            // [2] 광선 방향
            // 이 픽셀 줄(x)이 부채꼴 시야 범위에서 어디쯤인지 -1~+1로 바꾼다
            // 좌측 끝 -1, 가운데 0, 우측 끝 약 +1 (가운데에서 떨어진 거리 / 화면 반폭)
            double cameraX = (x - RENDER_WIDTH / 2.0) / (RENDER_WIDTH / 2.0);

            // 이 줄의 광선 방향을 구한다
            // = 플레이어가 보는 방향(dir) + 시야를 양옆으로 펼치는 방향(plane) × cameraX
            // cameraX가 -1이면 왼쪽으로, 0이면 정면, +1이면 오른쪽으로 기운다
            double rayDirX = dirX + planeX * cameraX;
            double rayDirY = dirY + planeY * cameraX;

            // [3] DDA 준비
            // 광선이 출발하는 칸 번호 = 플레이어가 서 있는 칸 (DDA가 이 값을 한 칸씩 옮기며 벽을 찾는다)
            // (int)는 소수점을 버린다. 15.9도 15번 칸 안이므로 반올림이 아니라 버림이 맞다
            int mapX = (int) posX;
            int mapY = (int) posY;

            // 경계선 사이 간격(deltaDist): 세로선에서 다음 세로선까지(가로선도 마찬가지) 광선이 뻗어야 하는 길이.
            // 광선 하나 안에서는 항상 같다. 그 방향으로 많이 기울수록 짧다(1 / 기운 정도).
            // 길이라서 절댓값(abs = absolute). 그 방향으로 전혀 안 가면 0으로 나눠 무한대(Infinity)가 되는데,
            // double은 0으로 나눠도 에러가 아니고 "그 방향 경계선은 영원히 안 넘는다"는 뜻으로 쓰인다.
            double deltaDistX = Math.abs(1 / rayDirX);
            double deltaDistY = Math.abs(1 / rayDirY);

            // x로 어느 쪽에 가나(stepX)와, 지금 위치에서 첫 세로선까지 남은 광선 길이(sideDistX).
            // x로 남은 칸 수(0~1)에 deltaDistX를 곱해 광선 길이로 바꾼다
            int stepX;
            double sideDistX;
            if (rayDirX < 0) {
                // 서쪽으로: 첫 세로선은 이 칸의 왼쪽 선(mapX)
                stepX = -1;
                sideDistX = (posX - mapX) * deltaDistX;
            } else {
                // 동쪽으로: 첫 세로선은 이 칸의 오른쪽 선(mapX + 1)
                stepX = 1;
                sideDistX = (mapX + 1.0 - posX) * deltaDistX;
            }

            // y도 같은 방식 (가로선). 맵은 y가 아래로 커지므로 rayDirY < 0이 북쪽(위)
            int stepY;
            double sideDistY;
            if (rayDirY < 0) {
                // 북쪽으로: 첫 가로선은 이 칸의 위쪽 선(mapY)
                stepY = -1;
                sideDistY = (posY - mapY) * deltaDistY;
            } else {
                // 남쪽으로: 첫 가로선은 이 칸의 아래쪽 선(mapY + 1)
                stepY = 1;
                sideDistY = (mapY + 1.0 - posY) * deltaDistY;
            }

            // [4] DDA
            // 어느 쪽 경계선을 넘어서 벽에 닿았나: true = 세로선(x 경계), false = 가로선(y 경계)
            // [5]에서 벽까지 거리 계산과 벽 밝기에 쓴다.
            // Lode 튜토리얼과 DDA 설명 페이지의 side와 같다 (side 0 = true, side 1 = false)
            // 처음 값은 아무거나 괜찮다(while이 반드시 한 번은 덮어쓴다). 지역 변수는 값을 넣어야 쓸 수 있다
            boolean hitVerticalLine = true;
            boolean hit = false;

            // 더 가까운 경계선부터 한 칸씩 넘으며 벽을 찾는다.
            // mapX/Y는 플레이어가 아니라 "광선이 지금 어느 칸까지 왔나" 표시. 플레이어는 안 움직인다.
            // 맵 밖도 isWall이 true라 반드시 끝난다
            while (!hit) {
                if (sideDistX < sideDistY) {
                    // 세로선이 더 가깝다 → 넘어서 옆 칸(x)으로. 다음 세로선은 간격만큼 더 멀다
                    sideDistX += deltaDistX;
                    mapX += stepX;
                    hitVerticalLine = true;
                } else {
                    // 가로선이 더 가깝다(또는 같다) → 넘어서 위아래 칸(y)으로
                    sideDistY += deltaDistY;
                    mapY += stepY;
                    hitVerticalLine = false;
                }
                // 새로 들어간 칸이 벽이면 이 광선의 벽 찾기를 끝낸다
                if (floor.isWall(mapX, mapY)) {
                    hit = true;
                }
            }

            // [5] 벽 그리기
            // 벽까지 수직 거리. while에서 벽 칸으로 넘어갈 때 sideDist에 간격을 먼저 더했으므로
            // 간격(deltaDist) 하나를 빼야 방금 넘은 선 = 벽의 앞면까지 거리가 된다.
            // 광선 방향을 dir + plane × cameraX로 만들었기 때문에 이 값은 자동으로
            // 카메라 평면 기준 수직 거리다 (광선 길이를 그대로 쓰면 생기는 어안 효과가 없다)
            double perpWallDist;
            if (hitVerticalLine) {
                perpWallDist = sideDistX - deltaDistX;
            } else {
                perpWallDist = sideDistY - deltaDistY;
            }

            // 광선이 맞은 면 안의 가로 위치 (0~1). 텍스처를 입힐 때 쓰는 값이다 (Lode 튜토리얼의 wallX)
            // 맞은 점 = 플레이어 위치 + 광선 방향 × 거리. 세로선에 맞았으면 면이 y 방향으로 뻗어서 y를,
            // 가로선에 맞았으면 x를 본다
            double wallX;
            if (hitVerticalLine) {
                wallX = posY + perpWallDist * rayDirY;
            } else {
                wallX = posX + perpWallDist * rayDirX;
            }
            wallX -= Math.floor(wallX); // 12.37 → 0.37. 칸 번호는 버리고 칸 안의 위치만 남긴다

            // 벽 높이 = 화면 높이 × 배율 ÷ 거리 (가까우면 크게, 멀면 작게). 화면 가운데를 기준으로 위아래 반씩.
            // 벽이 아주 가까우면 화면보다 커지지만 fillRect가 도화지 밖은 알아서 잘라 낸다
            int lineHeight = (int) (WALL_HEIGHT_SCALE * RENDER_HEIGHT / perpWallDist);
            int drawStart = RENDER_HEIGHT / 2 - lineHeight / 2;

            // 광선이 멈춘 칸(mapX, mapY)의 종류에 맞는 색을 고른 뒤, 이 세로줄 x 하나만 가로 1픽셀로 칠한다.
            // setColor는 붓에 물감만 묻히고, 실제로 칠하는 건 fillRect다 (둘은 항상 붙어 다닌다)
            // 멀수록 어둡게. 바닥·천장([1])과 같은 brightness()를 써서 같은 거리면 같은 밝기다
            double light = brightness(perpWallDist);
            g.setColor(darken(wallColor(floor, mapX, mapY, hitVerticalLine), light, x));
            g.fillRect(x, drawStart, 1, lineHeight);

            // 걸레받이: 벽 아래 끝을 한 번 더 칠한다. 같은 거리라 벽과 같은 light를 쓴다
            int baseboardHeight = (int) (lineHeight * BASEBOARD_RATIO);
            int baseboardStart = drawStart + lineHeight - baseboardHeight; // 벽 아래 끝에서 띠 높이만큼 위
            g.setColor(darken(hitVerticalLine ? BASEBOARD_COLOR : BASEBOARD_DARK_COLOR, light, x));
            g.fillRect(x, baseboardStart, 1, baseboardHeight);

            // 천장 몰딩: 걸레받이를 위아래로 뒤집은 것. 벽 위 끝(drawStart)부터 아래로 칠한다
            int moldingHeight = (int) (lineHeight * MOLDING_RATIO);
            g.setColor(darken(hitVerticalLine ? MOLDING_COLOR : MOLDING_DARK_COLOR, light, x));
            g.fillRect(x, drawStart, 1, moldingHeight);

            // 단서 게시물: 단서 칸이고 이 세로줄이 게시물 가로 범위 안이면 가운데 부분만 초록으로 덮어 칠한다
            if (floor.isClue(mapX, mapY) && wallX >= POSTER_LEFT && wallX <= POSTER_RIGHT) {
                int posterTop = drawStart + (int) (lineHeight * POSTER_TOP);
                int posterHeight = (int) (lineHeight * (POSTER_BOTTOM - POSTER_TOP));
                g.setColor(darken(hitVerticalLine ? CLUE_COLOR : CLUE_DARK_COLOR, light, x));
                g.fillRect(x, posterTop, 1, posterHeight);
            }

            // 카드키 거치대: 게시물과 같은 방식으로 어두운 상자를 칠하고, 그 안에 주황 카드를 한 번 더 칠한다
            if (floor.isKeycard(mapX, mapY)) {
                if (wallX >= HOLDER_LEFT && wallX <= HOLDER_RIGHT) {
                    int holderTop = drawStart + (int) (lineHeight * HOLDER_TOP);
                    int holderHeight = (int) (lineHeight * (HOLDER_BOTTOM - HOLDER_TOP));
                    g.setColor(darken(HOLDER_COLOR, light, x));
                    g.fillRect(x, holderTop, 1, holderHeight);
                }
                if (wallX >= CARD_LEFT && wallX <= CARD_RIGHT) {
                    int cardTop = drawStart + (int) (lineHeight * CARD_TOP);
                    int cardHeight = (int) (lineHeight * (CARD_BOTTOM - CARD_TOP));
                    g.setColor(
                            darken(hitVerticalLine ? KEYCARD_COLOR : KEYCARD_DARK_COLOR, light, x));
                    g.fillRect(x, cardTop, 1, cardHeight);
                }
            }

            // 문짝 (문, 잠긴 문, 엘리베이터): 칸 면 가운데에 바닥까지 닿는 문을 덮어 칠한다.
            // 바깥 어두운 문틀을 먼저 칠하고 그 안에 문짝을 칠한다 (나중에 칠한 게 위에 보인다)
            Color doorColor = doorColor(floor, mapX, mapY, hitVerticalLine);
            if (doorColor != null) {
                int doorBottom = drawStart + lineHeight; // 바닥까지. 걸레받이도 덮는다
                if (wallX >= DOOR_LEFT - DOOR_FRAME && wallX <= DOOR_RIGHT + DOOR_FRAME) {
                    int frameTop = drawStart + (int) (lineHeight * (DOOR_TOP - DOOR_FRAME));
                    g.setColor(darken(DOOR_FRAME_COLOR, light, x));
                    g.fillRect(x, frameTop, 1, doorBottom - frameTop);
                }
                if (wallX >= DOOR_LEFT && wallX <= DOOR_RIGHT) {
                    int doorTop = drawStart + (int) (lineHeight * DOOR_TOP);
                    // 엘리베이터는 가운데 줄을 어둡게 칠해 문 두 짝 사이 틈을 낸다
                    boolean seam =
                            floor.isElevator(mapX, mapY)
                                    && Math.abs(wallX - ELEVATOR_SEAM_X) < ELEVATOR_SEAM_HALF_WIDTH;
                    g.setColor(darken(seam ? ELEVATOR_SEAM_COLOR : doorColor, light, x));
                    g.fillRect(x, doorTop, 1, doorBottom - doorTop);
                }
            }
        }

        // 직접 빌린 그래픽 컨텍스트라 직접 반납한다
        // 안 하면 매 프레임 자원이 샌다 (paintComponent의 g는 Swing이 빌려준 거라 Swing이 반납)
        g.dispose();
        return frame;
    }

    // 광선이 멈춘 칸(x, y)의 종류와 맞은 면에 따라 칠할 색을 고른다.
    // 교수님은 흰색, 나머지는 회색 벽으로 칠한다.
    // 문·엘리베이터·단서·카드키 칸도 여기서는 보통 벽 색이고, 문짝·게시물·거치대는 render()가 위에 덧칠한다.
    // 세로선 면은 밝게, 가로선 면은 어둡게 칠해 모서리가 보이게 한다 (입체감).
    // 색을 돌려주기만 하고 칠하기는 render()가 한다. 칸 종류가 늘면 여기에 else if만 더한다.
    // x, y는 맵 칸 좌표다 (render()의 화면 세로줄 x와는 다른 값)
    private Color wallColor(Floor floor, int x, int y, boolean hitVerticalLine) {
        if (floor.isProfessor(x, y)) {
            return hitVerticalLine ? PROFESSOR_COLOR : PROFESSOR_DARK_COLOR;
        } else {
            return hitVerticalLine ? WALL_COLOR : WALL_DARK_COLOR;
        }
    }

    // 문짝을 그릴 칸이면 문짝 색을, 아니면 null(없음)을 돌려준다. 고르는 방식은 wallColor()와 같다.
    // 닫힌 문은 갈색, 잠긴 문은 회보라, 엘리베이터는 놋쇠색
    private Color doorColor(Floor floor, int x, int y, boolean hitVerticalLine) {
        if (floor.isDoor(x, y)) {
            return hitVerticalLine ? DOOR_COLOR : DOOR_DARK_COLOR;
        } else if (floor.isLockedDoor(x, y)) {
            return hitVerticalLine ? LOCKED_DOOR_COLOR : LOCKED_DOOR_DARK_COLOR;
        } else if (floor.isElevator(x, y)) {
            return hitVerticalLine ? ELEVATOR_COLOR : ELEVATOR_DARK_COLOR;
        } else {
            return null;
        }
    }

    // 거리(칸)에 따른 밝기 0~1. 거리 0이면 1(원래 색), 멀수록 계속 조금씩 어두워지며
    // MIN_BRIGHTNESS에 가까워진다 (지수 안개). 예전 직선 공식 max(MIN, 1 - 거리/FOG)는
    // 일정 거리부터 밝기가 똑같아져서, 바닥 먼 쪽이 검은 띠가 되고 먼 기둥이 떠 보였다.
    // 벽과 바닥·천장이 이 메서드 하나를 같이 써서 안개 공식을 바꾸면 둘이 같이 바뀐다
    // (따로 쓰면 하나만 고쳤을 때 이음새가 생긴다).
    // static이 아닌 이유: 이번 프레임의 층 안개(fog 필드)를 읽어야 해서
    private double brightness(double distance) {
        // Math.exp(x)는 e^x. 거리가 fog만큼 늘 때마다 남은 밝기에 약 1/3(1/e)을 곱한다
        return MIN_BRIGHTNESS + (1.0 - MIN_BRIGHTNESS) * Math.exp(-distance / fog);
    }

    // 색에 이번 층 틴트(tint 필드)와 거리 밝기(0~1)를 곱해 칠할 색을 만든다.
    // line(칠하는 줄 번호)에 따라 반올림 기준을 바꿔 밴딩을 가린다 (디더링).
    // static이 아닌 이유는 brightness()와 같다 (tint 필드를 읽는다)
    private Color darken(Color c, double brightness, int line) {
        double offset = DITHER_OFFSETS[line % DITHER_OFFSETS.length]; // 0~3번째를 돌아가며 쓴다
        return new Color(
                channel(c.getRed() * tint[0] * brightness + offset),
                channel(c.getGreen() * tint[1] * brightness + offset),
                channel(c.getBlue() * tint[2] * brightness + offset));
    }

    // 색 하나를 0~255 정수로 자른다. 틴트가 1보다 크면 255를 넘을 수 있어서 막는다
    private static int channel(double value) {
        return (int) Math.min(255, value);
    }
}

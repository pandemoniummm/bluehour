package bluehour.model;

/**
 * 플레이어의 위치와 바라보는 방향. 이동(벽 충돌 포함)과 회전을 한다.
 * 키보드인지 마우스인지는 모른다. "앞으로 얼마나", "몇 라디안"만 받는다 (입력 해석은 World가 한다).
 */
public class Player {
    // #region 상수
    // 속도를 초 단위로 두고 이동량을 속도 × dt로 계산해서, 컴퓨터 속도(FPS)와 상관없이 같은 속도로 걷는다
    private static final double MOVE_SPEED = 4.3; // 초당 칸
    // 대각선 화살표 길이. 앞+옆 길이를 더하면 길이는 루트2가 되므로 이걸로 나눠 1로 맞춘다.
    // W+A처럼 대각선으로 갈 때 빨라지지 않게 move에서 쓴다
    private static final double DIAGONAL = Math.sqrt(2);
    // 벽과 몸 사이에 남길 여유 (칸). 벽에 딱 붙으면 화면이 벽 색으로 꽉 차서 조금 떨어져 멈춘다
    private static final double COLLISION_MARGIN = 0.2;

    // 방향 길이 1에 평면 반쪽 길이 0.66 -> 한쪽 약 33도, 합쳐서 시야각 약 66도
    private static final double FOV_PLANE = 0.66; // 카메라 평면 길이
    // #endregion

    // #region 위치와 방향
    // 위치. 칸 단위 실수라서 칸 사이를 부드럽게 움직인다 (15.5 = 15번 칸 한가운데)
    // 필드 이름이 x가 아니라 posX인 이유: checkstyle이 한 글자 필드 이름을 막는다 (지역 변수·매개변수는 허용)
    private double posX;
    private double posY;
    // 바라보는 방향 (길이 1). 맵은 y가 아래로 커지므로 위쪽은 (0, -1)
    private double dirX;
    private double dirY;
    // 카메라 평면. 방향과 수직(오른쪽)이고, 레이캐스터가 화면 가로 폭만큼 광선을 벌릴 때 쓴다.
    // 광선 방향 = dir + plane × cameraX (화면 왼쪽 끝 -1, 가운데 0, 오른쪽 끝 +1)
    private double planeX;
    private double planeY;

    // #endregion

    /** 위치만 받는다. 칸 번호를 칸 중앙 좌표로 바꾸는 일(+0.5)은 만드는 쪽(World)이 한다 */
    public Player(double x, double y) {
        posX = x;
        posY = y;

        // 처음에는 위쪽(북)을 본다
        dirX = 0;
        dirY = -1;

        // 평면은 방향의 오른쪽. 오른쪽을 가리켜야 화면 좌우가 뒤집히지 않는다
        planeX = FOV_PLANE;
        planeY = 0;
    }

    // 렌더러가 읽기만 하도록 getter만 둔다. 위치/방향은 move와 rotate로만 바뀐다 (setter 없음)
    public double getPosX() {
        return posX;
    }

    public double getPosY() {
        return posY;
    }

    public double getDirX() {
        return dirX;
    }

    public double getDirY() {
        return dirY;
    }

    public double getPlaneX() {
        return planeX;
    }

    public double getPlaneY() {
        return planeY;
    }

    /**
     * 앞뒤·좌우로 움직인다. 벽이면 그 방향으로는 움직이지 않는다.
     * forward: 앞 +1, 뒤 -1, 정지 0 / strafe: 오른쪽 +1, 왼쪽 -1, 정지 0
     * dt: 지난 프레임부터 흐른 시간(초)
     */
    public void move(double forward, double strafe, double dt, Floor floor) {
        // 앞뒤(W/S)와 좌우(A/D)가 동시에 눌린 경우 루트2로 나눈다. (이동속도 보정)
        if (forward != 0 && strafe != 0) {
            forward /= DIAGONAL;
            strafe /= DIAGONAL;
        }
        // step: 한 프레임에 갈 거리
        double step = MOVE_SPEED * dt;
        // 앞쪽 화살표 = (dirX, dirY), 오른쪽 화살표 = (-dirY, dirX)
        // 오른쪽 화살표는 방향을 오른쪽으로 90도 돌린 것 (x·y를 맞바꾸고 한쪽 부호를 뒤집음). 예: 위(0,-1) → 오른쪽(1,0)
        // 두 화살표에 입력을 곱해 더한다. 앞뒤/좌우를 같이 누른 경우는 위에서 길이를 1로 맞췄다
        double dx = (dirX * forward + (-dirY) * strafe) * step;
        double dy = (dirY * forward + dirX * strafe) * step;

        // x, y를 따로 검사한다. 비스듬히 벽에 닿으면 막힌 방향만 멈추고 나머지 방향으로 벽을 따라 미끄러진다.
        // (int)는 소수점을 버려 실수 위치를 칸 번호로 바꾼다. 더한 다음에 바꿔야 한다: (int) (posX + dx)
        // 검사는 가는 쪽으로 여유(COLLISION_MARGIN)만큼 더 앞에서 하고, 실제 이동은 dx만큼만 한다.
        // Math.signum: 양수면 1, 음수면 -1, 0이면 0. 오른쪽(+)으로 가면 더 오른쪽, 왼쪽(-)이면 더 왼쪽을 본다
        double checkX = posX + dx + Math.signum(dx) * COLLISION_MARGIN;
        if (!floor.isWall((int) checkX, (int) posY)) {
            posX += dx;
        }

        // y는 위에서 이미 바뀐 posX를 기준으로 검사한다
        double checkY = posY + dy + Math.signum(dy) * COLLISION_MARGIN;
        if (!floor.isWall((int) posX, (int) checkY)) {
            posY += dy;
        }
    }

    /**
     * angle만큼 시야를 돌린다. 방향과 평면을 같이 돌려야 화면이 찌그러지지 않음.
     * angle은 radian, +는 오른쪽, -는 왼쪽
     * 각도만 받는 이유: 키보드(누른 시간 × 속도)와 마우스(움직인 거리 × 감도)는 각도 계산이 달라서 입력 쪽(World)이 계산한다
     */
    public void rotate(double angle) {
        // 방향과 평면에 같은 값을 쓰므로 한 번만 구한다 (Math.sin/cos는 라디안을 받음)
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        // 회전 행렬: 새X = X·cos − Y·sin, 새Y = X·sin + Y·cos
        // X를 먼저 바꾸면 Y 계산에 바뀐 값이 들어가므로 원래 X를 저장해 둔다
        double oldDirX = dirX;
        double oldPlaneX = planeX;

        // 평면 회전. 방향과 같은 각도로 돌려야 계속 수직을 유지한다
        planeX = planeX * cos - planeY * sin;
        planeY = oldPlaneX * sin + planeY * cos;

        // 방향 회전. 예: 위(0,-1)에서 +90도 → 오른쪽(1,0)
        dirX = dirX * cos - dirY * sin;
        dirY = oldDirX * sin + dirY * cos;
    }
}

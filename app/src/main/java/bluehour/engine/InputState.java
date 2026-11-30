package bluehour.engine;

import java.awt.event.KeyEvent;

/**
 * "지금 어떤 키가 눌려 있는지"만 기록한다. 키 리스너는 GamePanel에 있고, 여기에 기록만 한다.
 * 이유: World(model)가 KeyEvent를 직접 보지 않게 한다. World는 isForward()처럼 "앞으로 가는 중인가"만 묻는다.
 * 키 이벤트 때 바로 움직이지 않고 상태만 기록하는 이유: 키 반복 지연, 동시 입력 문제 없이
 * 게임 루프가 매 프레임 일정하게 움직일 수 있다.
 */
public class InputState {
    // #region 키 상태
    // 처음에는 모두 false(안 눌림)라 생성자가 필요 없다
    private boolean forward;
    private boolean backward;
    private boolean strafeLeft;
    private boolean strafeRight;
    private boolean turnLeft;
    private boolean turnRight;
    private boolean interact;

    // #endregion

    /**
     * 키가 눌릴 때(pressed = true)와 뗄 때(false) GamePanel이 부른다.
     * 어떤 키가 무슨 뜻인지는 여기서만 정한다. 키 배치를 바꾸려면 이 메서드만 고치면 된다.
     * Java 14에서 추가된 화살표 switch를 써서 break를 빠뜨리는 실수를 막는다.
     */
    public void setKey(int keyCode, boolean pressed) {
        switch (keyCode) {
            case KeyEvent.VK_W -> forward = pressed;
            case KeyEvent.VK_S -> backward = pressed;
            case KeyEvent.VK_A -> strafeLeft = pressed;
            case KeyEvent.VK_D -> strafeRight = pressed;
            case KeyEvent.VK_LEFT -> turnLeft = pressed;
            case KeyEvent.VK_RIGHT -> turnRight = pressed;
            // E도 다른 키처럼 누르고 있는 동안 true로 기록만 한다.
            // "누른 순간 한 번" 판정은 World가 지난 프레임과 비교해서 한다 (World.wasInteract)
            case KeyEvent.VK_E -> interact = pressed;
            default -> {
                // 게임에 안 쓰는 키는 무시한다.
            }
        }
    }

    /**
     * 모든 키를 안 눌림으로. 창이 포커스를 잃으면 부른다.
     * 키를 누른 채 다른 창으로 가면 keyReleased가 안 와서 혼자 계속 걷는 버그를 막는다.
     */
    public void clear() {
        forward = false;
        backward = false;
        strafeLeft = false;
        strafeRight = false;
        turnLeft = false;
        turnRight = false;
        interact = false;
    }

    // World가 읽는 getter. boolean이라 get 대신 is로 시작한다. setter는 없다 (바꾸는 건 setKey와 clear로만)
    public boolean isForward() {
        return forward;
    }

    public boolean isBackward() {
        return backward;
    }

    public boolean isStrafeLeft() {
        return strafeLeft;
    }

    public boolean isStrafeRight() {
        return strafeRight;
    }

    public boolean isTurnLeft() {
        return turnLeft;
    }

    public boolean isTurnRight() {
        return turnRight;
    }

    public boolean isInteract() {
        return interact;
    }
}

package bluehour.model;

import java.util.ArrayList;
import java.util.List;

// 게임 상태를 한 곳에 모음. 지금은 맵, 플레이어, 이벤트 목록.
// 렌더러와 화면은 getter로 읽기만 하고, 상태는 World(로직)만 바꾼다 (docs/design.md 2번).
// 팀원 코드가 붙는 자리: 퍼즐·로봇 같은 로직은 여기서 상태를 바꾸고, 화면에 알릴 일은 addEvent로 남긴다.
public class World {
    private static final double CELL_CENTER = 0.5; // 칸 번호 -> 칸 한가운데 좌표

    // 셋 다 final: 다른 객체로 바뀌지는 않고 안의 상태(플레이어 위치, 목록 내용)만 바뀐다
    private final Floor floor;
    private final Player player;
    // 변수 타입은 List(약속), 실제 객체는 ArrayList(구현). 받는 쪽은 어떤 목록인지 몰라도 된다
    private final List<GameEvent> events = new ArrayList<>();

    // 맵을 받아 시작 칸 한가운데에 플레이어를 세운다
    public World(Floor floor) {
        // 매개변수와 필드 이름이 같아서 this.로 필드를 가리킨다
        this.floor = floor;
        // 칸 번호(정수 15)에 0.5를 더해 칸 한가운데 좌표(15.5)로 바꾼다
        player = new Player(floor.getStartX() + CELL_CENTER, floor.getStartY() + CELL_CENTER);
    }

    // 렌더러가 맵과 플레이어를 읽을 때 쓴다
    public Floor getFloor() {
        return floor;
    }

    public Player getPlayer() {
        return player;
    }

    // --- 이벤트 목록 (docs/design.md 4번) ---
    // 로직은 addEvent로 남기기만 하고 화면을 직접 부르지 않는다. 그래서 로직이 Swing을 몰라도 된다.
    // 화면은 매 프레임 로직 갱신이 끝난 뒤 getEvents()로 가져가 아는 이벤트만 처리하고 clearEvents()로 비운다.

    // 로직이 화면에 알릴 일을 남긴다. 예: 퍼즐을 열었을 때, 단서를 찾았을 때
    public void addEvent(GameEvent event) {
        events.add(event);
    }

    // 화면이 매 프레임 로직 갱신이 끝난 뒤 가져가서 처리한다
    public List<GameEvent> getEvents() {
        return events;
    }

    // 화면이 처리를 끝내면 비운다. 안 비우면 같은 팝업이 매 프레임 다시 뜬다
    public void clearEvents() {
        events.clear();
    }

    // TODO: update(double dt, InputState input)
    //  입력을 숫자로 바꿔 player.move/rotate를 부른다. InputState를 만든 뒤에 한다.
}

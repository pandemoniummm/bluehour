package bluehour.model;

/**
 * 로직이 화면에 "한 번" 알릴 일 (엔딩, 자막, 퍼즐 열림, 피격 등).
 * 단서 팝업처럼 열려 있는 동안 계속 보이는 것은 이벤트가 아니라 World의 상태로 둔다 (design.md 4번).
 * 종류마다 이 인터페이스를 구현하는 클래스를 만든다. 예: class Ending implements GameEvent
 *
 * 쓰는 방법 (docs/dev/design.md 4번):
 * <pre>
 *   로직: addEvent(new Ending());  ← 남기기만 하고 화면을 직접 부르지 않는다
 *   화면: 매 프레임 로직 갱신이 끝난 뒤 world.getEvents()를 보고 아는 이벤트만 처리, 끝나면 world.clearEvents()
 * </pre>
 *
 * 리스너 대신 이 방식을 고른 이유: 이벤트 종류가 늘어도 클래스만 추가하면 되고
 * 받는 쪽 코드는 그대로 돈다 (모르는 이벤트는 무시). 로직이 Swing을 몰라도 된다.
 *
 * 속이 비어 있는 이유: 지금은 "이벤트라는 종류"를 나타내는 이름표 역할만 한다.
 * 그래서 {@code ArrayList<GameEvent>}에 어떤 이벤트든 담을 수 있다.
 */
public interface GameEvent {}

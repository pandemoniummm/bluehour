package bluehour.model;

/**
 * 교수님을 찾았다(엔딩)는 알림. World가 addEvent로 남기고, GamePanel이 읽어 엔딩 화면으로 바꾼다.
 * GameEvent는 속이 빈 인터페이스라 implements만 하면 이벤트 목록에 넣을 수 있다.
 * 지금은 엔딩이 하나라 담을 값이 없다. 엔딩 종류가 늘면 어떤 엔딩인지 필드로 담는다
 * (docs/dev/design.md 4번 표의 Ending(type))
 */
public class Ending implements GameEvent {}

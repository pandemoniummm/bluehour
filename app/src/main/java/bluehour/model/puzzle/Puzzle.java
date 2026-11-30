package bluehour.model.puzzle;

/**
 * 퍼즐의 공통 틀. 퍼즐마다 정답 확인이 다르므로 추상 클래스로 두고 자식 클래스가 채운다
 * World는 isSolved()만 보고 문을 연다
 */
public abstract class Puzzle {

    /** 풀렸는지 */
    public abstract boolean isSolved();

    /** 화면에 보여줄 문제 설명 */
    public abstract String getHint();

    /**
     * 풀린 뒤 따로 할 일이 있는 퍼즐은 재정의
     * 기본은 아무것도 안함
     */
    public void onSolved() {}
}

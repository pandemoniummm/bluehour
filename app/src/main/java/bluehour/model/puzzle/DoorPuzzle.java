package bluehour.model.puzzle;

/** 문 앞 사칙연산 퍼즐. 두 수와 연산자로 문제를 내고 정답을 맞히면 풀린다. */
public class DoorPuzzle extends Puzzle {
    private final int left;
    private final int right;
    private final char op; // '+', '-', '*', '/'
    private boolean solved = false;

    public DoorPuzzle(int left, int right) {
        this(left, right, '+');
    }

    public DoorPuzzle(int left, int right, char op) {
        this.left = left;
        this.right = right;
        this.op = op;
    }

    @Override
    public boolean isSolved() {
        return solved;
    }

    @Override
    public String getHint() {
        return "계산 문제: " + left + " " + op + " " + right + " = ?";
    }

    private int compute() {
        switch (op) {
            case '+':
                return left + right;
            case '-':
                return left - right;
            case '*':
                return left * right;
            case '/':
                // 정수 나눗셈: 0으로 나누면 에러라 0 반환
                return (right != 0) ? (left / right) : 0;
            default:
                return 0;
        }
    }

    /**
     * 외부에서 정답 확인용
     * 맞으면 풀린 상태로 바꾸고 true 반환
     */
    public boolean checkAnswer(int answer) {
        boolean correct = compute() == answer;
        if (correct) {
            solved = true;
        }
        return correct;
    }
}

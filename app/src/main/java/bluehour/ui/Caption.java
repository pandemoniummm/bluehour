package bluehour.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 화면 아래 대사 자막 한 칸을 그린다. 반투명 검정 띠 위에 (있으면) 왼쪽 위 이름표와 대사를 놓는다.
 * 프롤로그의 안 팀장 무전과 게임 시작의 Hesper 방송이 같이 쓴다 (엔딩 자막 띠와 같은 위치·크기).
 * 문장은 여기에 쓰지 않는다. 부르는 쪽이 대본에서 꺼내 넘긴다
 */
public final class Caption {
    // #region 띠
    private static final Color BAND_COLOR = new Color(0, 0, 0, 150); // 반투명 검정
    private static final int BAND_HEIGHT = 136;
    private static final int BAND_BOTTOM_GAP = 52; // 화면 아래 끝 ~ 띠 아래 끝
    // #endregion

    // #region 글자
    private static final String FONT_PATH = "/font/Pretendard-Regular.ttf";
    private static final int NAME_SIZE = 18;
    private static final int TEXT_SIZE = 22;
    private static final Color NAME_COLOR = new Color(120, 255, 160); // 단말기 초록 (무전 느낌)
    private static final Color TEXT_COLOR = new Color(255, 255, 255, 220);
    private static final int TEXT_LEFT = 96; // 화면 왼쪽 끝 ~ 글자 시작
    private static final int NAME_BASELINE = 34; // 띠 위쪽 ~ 이름표 기준선
    private static final int TEXT_BASELINE_WITH_NAME = 76; // 이름표가 있을 때 띠 위쪽 ~ 첫 줄 기준선
    private static final int TEXT_BASELINE_NO_NAME = 48; // 이름표가 없을 때
    private static final int LINE_HEIGHT = 32; // 대사가 두 줄이 될 때 줄 간격
    private static final Font NAME_FONT = loadFont(NAME_SIZE);
    private static final Font TEXT_FONT = loadFont(TEXT_SIZE);
    // #endregion

    // #region 넘김 표시
    // 띠 오른쪽 아래 작은 ▼. E나 스페이스로 넘길 수 있다는 표시 (글자 없이 도형만)
    private static final Color MARK_COLOR = new Color(255, 255, 255, 140);
    private static final int MARK_RIGHT = 96; // 화면 오른쪽 끝 ~ 표시 오른쪽 끝
    private static final int MARK_BOTTOM = 24; // 띠 아래 끝 ~ 표시 아래 끝
    private static final int MARK_WIDTH = 12;
    private static final int MARK_HEIGHT = 8;

    // #endregion

    private Caption() {} // 그리기 도우미라 객체를 만들지 않는다

    /**
     * 자막을 그린다. width, height는 화면 크기, name은 이름표(Hesper처럼 없으면 null), text는 대사.
     * 대사가 화면 폭보다 길면 띄어쓰기 단위로 줄을 나눈다
     */
    public static void paint(Graphics2D g, int width, int height, String name, String text) {
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int top = height - BAND_BOTTOM_GAP - BAND_HEIGHT;
        g.setColor(BAND_COLOR);
        g.fillRect(0, top, width, BAND_HEIGHT);

        int baseline = top + TEXT_BASELINE_NO_NAME;
        if (name != null) {
            g.setFont(NAME_FONT);
            g.setColor(NAME_COLOR);
            g.drawString(name, TEXT_LEFT, top + NAME_BASELINE);
            baseline = top + TEXT_BASELINE_WITH_NAME;
        }

        g.setFont(TEXT_FONT);
        g.setColor(TEXT_COLOR);
        for (String line : wrap(text, g.getFontMetrics(), width - TEXT_LEFT * 2)) {
            g.drawString(line, TEXT_LEFT, baseline);
            baseline += LINE_HEIGHT;
        }

        // 넘김 표시 ▼: 세 꼭짓점 (왼쪽 위, 오른쪽 위, 아래 가운데)
        int right = width - MARK_RIGHT;
        int bottom = top + BAND_HEIGHT - MARK_BOTTOM;
        int[] xs = {right - MARK_WIDTH, right, right - MARK_WIDTH / 2};
        int[] ys = {bottom - MARK_HEIGHT, bottom - MARK_HEIGHT, bottom};
        g.setColor(MARK_COLOR);
        g.fillPolygon(xs, ys, xs.length);
    }

    // 폭 maxWidth를 넘지 않게 띄어쓰기 단위로 줄을 나눈다 (Clue.wrap과 같은 방식)
    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (metrics.stringWidth(next) > maxWidth && !line.isEmpty()) {
                lines.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        lines.add(line);
        return lines;
    }

    // Clue.loadFont와 같은 방식. 글꼴 파일을 못 읽으면 기본 글꼴을 써서 게임이 멈추지 않게 한다
    private static Font loadFont(int size) {
        try (InputStream in = Caption.class.getResourceAsStream(FONT_PATH)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) size);
            }
        } catch (Exception e) {
            // 글꼴을 못 읽으면 아래 기본 글꼴을 쓴다
        }
        return new Font("SansSerif", Font.PLAIN, size);
    }
}

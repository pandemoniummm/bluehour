package bluehour.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 단서 팝업 그리기 담당. 어두운 막 위에 단서 종류에 맞는 모양(찢어진 종이, 칠판, 인쇄된 종이, 단말기 화면)을 놓고 글을 그린다.
 * 문장은 이 클래스 안에 쓰지 않는다. 부르는 쪽(GamePanel)이 paint()에 단서 ID와 문장, 안내 문구를 넘긴다.
 * 모양(STYLE_ 상수)과 글꼴은 따로 정한다
 */
public class Clue {

    // #region 모양 종류
    // 단서가 놓이는 모양 네 가지. 숫자 자체에는 뜻이 없고, 서로 다르기만 하면 된다
    private static final int STYLE_TORN = 0; // 찢어진 종이
    private static final int STYLE_CHALKBOARD = 1; // 칠판
    private static final int STYLE_PRINTED = 2; // 인쇄된 종이
    private static final int STYLE_TERMINAL = 3; // 단말기 화면
    // #endregion

    // #region 머리글 종류
    // 회사 문서 세 장만 위쪽에 머리글(회사 이름)과 오른쪽 아래 창명 로고를 넣는다 (script.md "창명 로고").
    // 회사마다 문서 느낌을 다르게 한다. 숫자 자체에는 뜻이 없고 서로 다르기만 하면 된다
    private static final int HEADER_NONE = 0; // 머리글 없음 (나머지 단서)
    private static final int HEADER_SALVEX = 1; // 용역 회사: 세로 막대 + 넓은 자간 + 굵은 줄
    private static final int HEADER_BYEOND = 2; // 기술 회사: 작은 네모 표시 + 가는 청회색 줄
    private static final int HEADER_FOUNDATION = 3; // 재단(관공서 공문): 명조 가운데 + 두 겹 줄
    private static final String[] SALVEX_IDS = {"N_PROLOGUE_REQUEST"}; // 1층 의뢰서
    private static final String[] BYEOND_IDS = {"N_3F_MANUAL"}; // 3층 소독 매뉴얼
    private static final String[] FOUNDATION_IDS = {"N_B1_ORDER"}; // 지하 재단 공문
    // #endregion

    // #region 색
    private static final Color DIM = new Color(0, 0, 0, 170); // 뒤 화면을 가리는 막
    private static final Color PAPER_LIGHT = new Color(240, 231, 205); // 찢어진 종이 밝은 쪽
    private static final Color PAPER_DARK = new Color(205, 188, 150); // 찢어진 종이 어두운 쪽(바랜 색)
    private static final Color PRINT_LIGHT = new Color(252, 252, 249); // 인쇄 종이 밝은 쪽(새 복사지 색)
    private static final Color PRINT_DARK = new Color(232, 232, 226); // 인쇄 종이 어두운 쪽
    private static final Color BOARD_LIGHT = new Color(44, 64, 57); // 칠판 밝은 쪽(짙은 녹색)
    private static final Color BOARD_DARK = new Color(24, 38, 34); // 칠판 어두운 쪽
    private static final Color FRAME = new Color(110, 80, 50); // 칠판 나무 틀
    private static final Color BEZEL = new Color(58, 60, 66); // 단말기 테두리(회색 플라스틱)
    private static final Color SCREEN_LIGHT = new Color(8, 22, 14); // 단말기 화면 밝은 쪽
    private static final Color SCREEN_DARK = new Color(0, 4, 2); // 단말기 화면 어두운 쪽
    private static final Color INK = new Color(32, 38, 70); // 손글씨 색(펜 잉크)
    private static final Color PRINT_INK = new Color(30, 30, 30); // 인쇄 글씨 색
    private static final Color CHALK = new Color(236, 236, 226); // 분필 색
    private static final Color TERMINAL_TEXT = new Color(120, 255, 160); // 단말기 글자(초록빛)
    // 닫기 안내 색: 반투명 흰색. 모든 단서에 같은 색 (알파 140 = 조금 비쳐 보임)
    private static final Color HINT_COLOR = new Color(255, 255, 255, 140);
    // 이름표 색: 닫기 안내보다 밝은 흰색 (무엇을 읽는지가 더 중요해서)
    private static final Color TITLE_COLOR = new Color(255, 255, 255, 220);

    // 그림자, 윤곽, 효과 색. 네 번째 숫자는 알파(0 투명 ~ 255 불투명)
    private static final Color SHADOW = new Color(0, 0, 0, 90); // 종이·칠판 그림자
    private static final Color TERMINAL_SHADOW = new Color(0, 0, 0, 100); // 단말기 그림자(조금 진하게)
    private static final Color PAPER_FOLD = new Color(120, 100, 70, 45); // 찢어진 종이 접힌 자국
    private static final Color PAPER_EDGE = new Color(110, 90, 60, 140); // 찢어진 종이 윤곽
    private static final Color PRINT_BORDER = new Color(150, 150, 145); // 인쇄 종이 테두리
    private static final Color PRINT_RULE = new Color(60, 60, 60, 120); // 인쇄 종이 위쪽 가는 줄
    private static final Color BOARD_SMUDGE = new Color(255, 255, 255, 9); // 칠판 지운 자국
    private static final Color BOARD_EDGE = new Color(0, 0, 0, 120); // 칠판 판 안쪽 윤곽
    private static final Color SCANLINE = new Color(0, 0, 0, 70); // 단말기 주사선
    private static final Color TERMINAL_GLOW = new Color(120, 255, 160, 60); // 단말기 글자 빛번짐
    private static final Color SCREEN_EDGE_GLOW = new Color(120, 255, 160, 70); // 단말기 화면 윤곽
    // #endregion

    // #region 크기와 위치
    private static final int BOX_WIDTH = 640; // 종이/칠판/화면 폭 (높이는 줄 수에 맞춘다)
    private static final int PADDING = 48; // 안쪽 여백
    private static final int LINE_HEIGHT = 46; // 줄 간격
    // 단서 아래쪽 끝 ~ 닫기 안내 글자 바닥선 사이. 칠판 틀·그림자보다 아래에 오도록 넉넉히
    private static final int HINT_GAP = 44;
    // 화면 아래 끝 ~ "E 키로 상호작용" 안내 글자 바닥선 (paintPrompt)
    private static final int PROMPT_BOTTOM_GAP = 60;
    private static final int FONT_SIZE = 30;
    private static final int FRAME_SIZE = 14; // 칠판 나무 틀 / 단말기 테두리 두께
    private static final int EDGE_STEP = 8; // 찢어진 가장자리 점 간격
    private static final double TORN_TILT = Math.toRadians(-1.4); // 찢어진 종이를 살짝 비스듬히
    private static final double PRINT_TILT = Math.toRadians(-0.5); // 인쇄 종이는 거의 반듯하게

    // 그림자: 같은 모양을 오른쪽 아래로 이만큼 밀어서 그린다
    private static final int SHADOW_OFFSET_X = 6; // 찢어진 종이, 칠판, 단말기
    private static final int SHADOW_OFFSET_Y = 8;
    private static final int PRINT_SHADOW_OFFSET_X = 5; // 인쇄 종이는 조금 얇게
    private static final int PRINT_SHADOW_OFFSET_Y = 7;

    // 손글씨 흔들림: 글자마다 위아래로 -2 ~ +2 픽셀
    private static final int SHAKE_RANGE = 2;

    // 단말기 세부
    private static final int GLOW_OFFSET = 1; // 빛번짐 글자를 옆으로 미는 거리
    private static final int CURSOR_GAP = 6; // 마지막 글자 ~ 커서 사이
    private static final int CURSOR_TOP_OFFSET = 4; // 줄 위쪽 ~ 커서 위쪽
    private static final int BEZEL_ARC = 16; // 테두리 모서리 둥글기
    private static final int SCANLINE_STEP = 3; // 주사선 간격(픽셀)

    // 찢어진 종이 세부
    private static final int FOLD_INSET = 4; // 접힌 자국을 양쪽 끝에서 띄우는 거리
    private static final int TEAR_RIGHT_STOP = 50; // 오른쪽 가장자리가 아래 끝에서 이만큼 위에서 끝난다
    private static final int TEAR_MID_X = 40; // 찢긴 모서리 가운데 점 (오른쪽 끝에서 안쪽으로)
    private static final int TEAR_MID_Y = 28; // 찢긴 모서리 가운데 점 (아래 끝에서 위로)
    private static final int TEAR_BOTTOM_X = 90; // 찢긴 모서리가 아래 가장자리와 만나는 점

    // 가장자리 일렁임(wobble): 두 사인 곡선을 더한다. 높이 = BASE + AMP1·sin(FREQ1·위치) + AMP2·sin(...)
    private static final double WOBBLE_BASE = 2.5;
    private static final double WOBBLE_AMP1 = 1.8;
    private static final double WOBBLE_FREQ1 = 0.09;
    private static final double WOBBLE_AMP2 = 1.2;
    private static final double WOBBLE_FREQ2 = 0.43;
    private static final double WOBBLE_PHASE2 = 1;
    // 변마다 위치를 밀어서 네 변이 같은 모양으로 일렁이지 않게 한다
    private static final int WOBBLE_SHIFT_RIGHT = 100;
    private static final int WOBBLE_SHIFT_BOTTOM = 200;
    private static final int WOBBLE_SHIFT_LEFT = 300;

    // 칠판 지운 자국: 타원 여러 개를 비스듬히 계단처럼 놓는다
    private static final int SMUDGE_COUNT = 4;
    private static final int SMUDGE_LEFT = 20; // 첫 타원의 왼쪽 여백
    private static final int SMUDGE_TOP = 15; // 첫 타원의 위쪽 여백
    private static final int SMUDGE_STEP_X = 150; // 다음 타원은 이만큼 오른쪽
    private static final int SMUDGE_ROWS = 5; // 다음 타원은 칠판 높이의 1/5만큼 아래
    private static final int SMUDGE_WIDTH = 320;
    private static final int SMUDGE_HEIGHT = 46;
    // #endregion

    // #region 머리글
    // 머리글이 있는 문서는 종이를 위로 HEADER_HEIGHT, 아래로 LOGO_SPACE만큼 늘리고 본문을 HEADER_HEIGHT만큼 내린다
    private static final int HEADER_HEIGHT = 64;
    private static final int HEADER_TOP = PADDING / 2; // 종이 위쪽 끝 ~ 머리글 위쪽
    private static final int HEADER_RULE_WIDTH = BOX_WIDTH - PADDING * 2; // 머리글 아래 줄 길이
    // Salvex: 짙은 세로 막대 + 대문자 + 글자 사이를 넓게 + 굵은 가로줄
    private static final Color SALVEX_INK = new Color(0x2B2F36);
    private static final int SALVEX_FONT_SIZE = 30;
    private static final int SALVEX_BAR_WIDTH = 8;
    private static final int SALVEX_BAR_HEIGHT = 34;
    private static final int SALVEX_TEXT_GAP = 20; // 막대 왼쪽 끝 ~ 글자 시작
    private static final int SALVEX_BASELINE = 29; // 머리글 위쪽 ~ 글자 기준선
    private static final int SALVEX_LETTER_SPACING = 6; // 글자 사이에 더 띄우는 픽셀
    private static final int SALVEX_RULE_Y = 46; // 머리글 위쪽 ~ 가로줄
    private static final int SALVEX_RULE_THICK = 3;
    // Byeond: 작은 채운 네모 + 이름 + 가는 청회색 줄
    private static final Color BYEOND_INK = new Color(0x3C5A78);
    private static final Color BYEOND_RULE = new Color(60, 90, 120, 150);
    private static final int BYEOND_FONT_SIZE = 26;
    private static final int BYEOND_MARK_SIZE = 14; // 네모 표시 한 변
    private static final int BYEOND_MARK_TOP = 10; // 머리글 위쪽 ~ 네모 위쪽
    private static final int BYEOND_TEXT_GAP = 24; // 네모 왼쪽 끝 ~ 글자 시작
    private static final int BYEOND_BASELINE = 25;
    private static final int BYEOND_RULE_Y = 44;
    // 재단: 명조 가운데 정렬 + 굵은 줄과 가는 줄 두 겹 (공문서 머리)
    private static final Color FOUNDATION_INK = new Color(0x1E1E1E);
    private static final int FOUNDATION_FONT_SIZE = 26;
    private static final int FOUNDATION_BASELINE = 26;
    private static final int FOUNDATION_RULE_Y = 40; // 굵은 줄
    private static final int FOUNDATION_RULE_THICK = 3;
    private static final int FOUNDATION_RULE2_Y = 46; // 가는 줄
    // #endregion

    // #region 창명 로고
    // 세 문서 오른쪽 아래 구석에 똑같이. 대사가 아니라 디자인 요소라 상수로 둔다.
    // 蒼明은 한자라 명조(Noto Serif KR)로만 나온다
    private static final String LOGO_HANJA = "蒼明";
    private static final String LOGO_HANGUL = "창명";
    private static final Color LOGO_COLOR = new Color(110, 110, 105, 150); // 흐린 회색 (알아챈 사람만 보게)
    private static final int LOGO_SPACE = 44; // 본문 아래 로고 자리
    private static final int LOGO_HANJA_SIZE = 18;
    private static final int LOGO_HANGUL_SIZE = 11;
    private static final int LOGO_RIGHT = 26; // 종이 오른쪽 끝 ~ 로고 오른쪽 끝
    private static final int LOGO_HANJA_BOTTOM = 34; // 종이 아래 끝 ~ 蒼明 기준선
    private static final int LOGO_LINE_GAP = 16; // 蒼明 기준선 ~ 창명 기준선
    // #endregion

    // #region 작은 글씨
    private static final String[] SMALL_IDS = {"N_PROLOGUE_REQUEST"}; // 맨 아래 작은 글씨가 있는 문서
    private static final int SMALL_SIZE = 14; // 프롤로그(10)보다 종이가 커서 조금 크게
    private static final int SMALL_BOTTOM = 26; // 종이 아래 끝 ~ 작은 글씨 기준선 (로고 蒼明 줄과 비슷한 높이)
    private static final Color SMALL_INK = new Color(60, 60, 60); // 프롤로그 의뢰서와 같은 회색
    // #endregion

    // #region 글꼴과 단서별 모양
    // 글꼴 파일 세 개. 모두 SIL OFL 1.1이고, 라이선스는 같은 폴더의 *-OFL.txt
    private static final String HANDWRITTEN_FONT_PATH = "/font/EastSeaDokdo-Regular.ttf"; // 손글씨
    private static final String PRINTED_FONT_PATH = "/font/NotoSerifKR-Regular.otf"; // 인쇄물(명조)
    private static final String TERMINAL_FONT_PATH = "/font/Pretendard-Regular.ttf"; // 단말기 로그

    // 단서 ID별 모양. 여기에 없는 ID는 모두 인쇄된 종이(PRINTED)로 그린다.
    // ID는 script.txt의 단서 ID와 같아야 한다 (World의 CLUE_IDS 표에서 온다)
    private static final String[] TORN_IDS = {"N_8F_NOTE"}; // 연구 노트 (경비 기록은 인쇄된 종이)
    private static final String[] BOARD_IDS = {"N_3F_BOARD", "N_3F_BOARD_PROTO"}; // 강의실 칠판 낙서
    private static final String[] TERMINAL_IDS = {"N_8F_TERMINAL"}; // 보안 단말기 로그

    // 손글씨 글꼴로 쓰는 단서: 연구 노트, 칠판 낙서. (경비 기록은 인쇄체라서 여기에 넣지 않는다)
    private static final String[] HANDWRITTEN_IDS = {"N_8F_NOTE", "N_3F_BOARD", "N_3F_BOARD_PROTO"};

    private static final int TERMINAL_FONT_SIZE = 26; // 단말기 글자는 본문(FONT_SIZE)보다 조금 작게
    private static final int HINT_FONT_SIZE = 16;
    private static final int TITLE_FONT_SIZE = 18; // 이름표는 닫기 안내보다 조금 크게

    // 글꼴 네 가지. 프로그램이 시작할 때 한 번만 만든다.
    // 파일을 못 읽으면 괄호 안 마지막 글꼴(자바 기본 글꼴)을 대신 쓴다
    private static final Font PRINTED_FONT =
            loadFont(PRINTED_FONT_PATH, FONT_SIZE, new Font("Serif", Font.PLAIN, FONT_SIZE));
    private static final Font TERMINAL_FONT =
            loadFont(
                    TERMINAL_FONT_PATH,
                    TERMINAL_FONT_SIZE,
                    new Font("Monospaced", Font.PLAIN, TERMINAL_FONT_SIZE));
    private static final Font HANDWRITTEN_FONT =
            loadFont(HANDWRITTEN_FONT_PATH, FONT_SIZE, PRINTED_FONT);
    // 닫기 안내는 단서 문서가 아니라 게임 안내라서 단말기와 같은 Pretendard(고딕)를 작게 쓴다.
    // 자바 기본 글꼴 "SansSerif"는 PC에 있는 글꼴로 대신 그려서, 윈도우에서 "닫" 같은 한글이 깨졌다
    private static final Font HINT_FONT =
            loadFont(
                    TERMINAL_FONT_PATH,
                    HINT_FONT_SIZE,
                    new Font("SansSerif", Font.PLAIN, HINT_FONT_SIZE));
    // 이름표도 닫기 안내와 같은 Pretendard, 크기만 조금 크게
    private static final Font TITLE_FONT =
            loadFont(
                    TERMINAL_FONT_PATH,
                    TITLE_FONT_SIZE,
                    new Font("SansSerif", Font.PLAIN, TITLE_FONT_SIZE));
    // 머리글: Salvex·Byeond는 Pretendard(고딕), 재단은 공문서 느낌으로 명조
    private static final Font SALVEX_FONT =
            loadFont(TERMINAL_FONT_PATH, SALVEX_FONT_SIZE, TITLE_FONT);
    private static final Font BYEOND_FONT =
            loadFont(TERMINAL_FONT_PATH, BYEOND_FONT_SIZE, TITLE_FONT);
    private static final Font FOUNDATION_FONT =
            loadFont(PRINTED_FONT_PATH, FOUNDATION_FONT_SIZE, PRINTED_FONT);
    // 로고: 둘 다 명조 (한자 蒼明이 나오는 글꼴은 Noto Serif KR뿐)
    private static final Font LOGO_HANJA_FONT =
            loadFont(
                    PRINTED_FONT_PATH,
                    LOGO_HANJA_SIZE,
                    new Font("Serif", Font.PLAIN, LOGO_HANJA_SIZE));
    private static final Font LOGO_HANGUL_FONT =
            loadFont(
                    PRINTED_FONT_PATH,
                    LOGO_HANGUL_SIZE,
                    new Font("Serif", Font.PLAIN, LOGO_HANGUL_SIZE));
    private static final Font SMALL_FONT =
            loadFont(PRINTED_FONT_PATH, SMALL_SIZE, new Font("Serif", Font.PLAIN, SMALL_SIZE));

    // #endregion

    // 글꼴 파일을 읽어 size 크기로 만든다. 파일이 없거나 깨졌으면 fallback을 쓴다 (게임이 멈추지 않게).
    // createFont: 파일을 글꼴로 읽는다 (크기 1). deriveFont: 같은 글꼴로 크기만 바꾼다.
    // TRUETYPE_FONT는 .ttf와 .otf를 둘 다 읽는다
    private static Font loadFont(String path, int size, Font fallback) {
        try (InputStream in = Clue.class.getResourceAsStream(path)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) size);
            }
        } catch (Exception e) {
            // 글꼴을 못 읽으면 아래 fallback을 쓴다
        }
        return fallback;
    }

    private static int styleOf(String id) {
        if (contains(TORN_IDS, id)) {
            return STYLE_TORN;
        }
        if (contains(BOARD_IDS, id)) {
            return STYLE_CHALKBOARD;
        }
        if (contains(TERMINAL_IDS, id)) {
            return STYLE_TERMINAL;
        }
        return STYLE_PRINTED;
    }

    // 머리글 종류. 세 회사 문서가 아니면 HEADER_NONE
    private static int headerOf(String id) {
        if (contains(SALVEX_IDS, id)) {
            return HEADER_SALVEX;
        }
        if (contains(BYEOND_IDS, id)) {
            return HEADER_BYEOND;
        }
        if (contains(FOUNDATION_IDS, id)) {
            return HEADER_FOUNDATION;
        }
        return HEADER_NONE;
    }

    // 모양과 상관없이 글꼴은 따로 정한다 (모양 목록과 손글씨 목록을 따로 두는 이유)
    private static Font fontOf(String id, int style) {
        if (style == STYLE_TERMINAL) {
            return TERMINAL_FONT;
        }
        return contains(HANDWRITTEN_IDS, id) ? HANDWRITTEN_FONT : PRINTED_FONT;
    }

    private static boolean contains(String[] ids, String id) {
        for (String candidate : ids) {
            if (candidate.equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 단서를 그린다. 게임 화면 위에 맨 마지막으로 불러야 맨 위에 보인다.
     * id로 모양과 글꼴이 정해진다. text는 대본의 문장, title은 단서 이름표(없으면 null),
     * header는 문서 머리글(회사 이름, 대본의 ID_HEADER), hint는 닫기 안내 문구.
     * 머리글은 회사 문서 세 장(SALVEX_IDS 등)에만 그리고, 나머지 단서에서는 header를 쓰지 않는다.
     * small은 문서 맨 아래 작은 글씨(대본의 ID_SMALL). SMALL_IDS 문서에만 그리고, 나머지는 small을 쓰지 않는다.
     * 이름표는 상자 아래 왼쪽, 닫기 안내는 상자 아래 오른쪽에 그린다
     */
    public void paint(
            Graphics2D g,
            int width,
            int height,
            String id,
            String text,
            String title,
            String header,
            String small,
            String hint) {
        int style = styleOf(id);
        Font font = fontOf(id, style);
        int headerStyle = headerOf(id);
        boolean hasHeader = headerStyle != HEADER_NONE && header != null;
        boolean hasSmall = hasHeader && contains(SMALL_IDS, id);
        boolean steady = font == PRINTED_FONT || style == STYLE_TERMINAL; // 글자가 흔들리지 않는 글꼴
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. 화면 전체를 어둡게
        g.setColor(DIM);
        g.fillRect(0, 0, width, height);

        // 2. 글꼴로 줄 나누기 -> 크기와 위치 (폭 고정, 높이는 줄 수만큼, 화면 가운데)
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = wrap(text, fm, BOX_WIDTH - PADDING * 2);
        int boxHeight = PADDING * 2 + lines.size() * LINE_HEIGHT;
        int bodyTop = 0; // 본문을 아래로 내리는 양 (머리글 자리)
        if (hasHeader) { // 머리글 자리와 로고 자리만큼 종이를 늘린다
            boxHeight += HEADER_HEIGHT + LOGO_SPACE;
            bodyTop = HEADER_HEIGHT;
        }
        int boxX = (width - BOX_WIDTH) / 2;
        int boxY = (height - boxHeight) / 2;

        // 3. 모양 그리기. 종이는 글씨와 같이 살짝 비스듬히 놓고, 칠판과 단말기는 반듯하다
        java.awt.geom.AffineTransform saved = g.getTransform();
        if (style == STYLE_TORN) {
            g.rotate(TORN_TILT, width / 2.0, height / 2.0);
            drawTornPaper(g, boxX, boxY, BOX_WIDTH, boxHeight);
        } else if (style == STYLE_CHALKBOARD) {
            drawBoard(g, boxX, boxY, BOX_WIDTH, boxHeight);
        } else if (style == STYLE_TERMINAL) {
            drawTerminal(g, boxX, boxY, BOX_WIDTH, boxHeight);
        } else {
            g.rotate(PRINT_TILT, width / 2.0, height / 2.0);
            drawPrintedPaper(g, boxX, boxY, BOX_WIDTH, boxHeight, !hasHeader);
            if (hasHeader) { // 종이와 같이 기울어진 채로 머리글과 로고를 얹는다
                drawHeader(g, headerStyle, header, boxX, boxY);
                drawLogo(g, boxX, boxY, BOX_WIDTH, boxHeight);
            }
            if (hasSmall) {
                drawSmall(g, small, boxX, boxY, boxHeight);
            }
        }

        // 4. 본문. 손글씨는 글자마다 높이를 조금씩 다르게, 인쇄체와 단말기는 반듯하게
        // 머리글·로고가 글꼴을 바꿔 놓았을 수 있어서 본문 글꼴로 다시 정한다
        g.setFont(font);
        Color textColor = INK;
        if (style == STYLE_CHALKBOARD) {
            textColor = CHALK;
        } else if (style == STYLE_TERMINAL) {
            textColor = TERMINAL_TEXT;
        } else if (font == PRINTED_FONT) {
            textColor = PRINT_INK;
        }
        for (int i = 0; i < lines.size(); i++) {
            Random rnd = new Random(text.hashCode() + i); // 문장마다 고정이라 글씨가 떨리지 않는다
            int x = boxX + PADDING;
            int baseline = boxY + PADDING + bodyTop + fm.getAscent() + i * LINE_HEIGHT;
            for (char c : lines.get(i).toCharArray()) {
                // nextInt(5)는 0~4, 거기서 2를 빼면 -2~+2
                int shake = steady ? 0 : rnd.nextInt(SHAKE_RANGE * 2 + 1) - SHAKE_RANGE;
                if (style == STYLE_TERMINAL) { // 빛번짐: 흐린 글자를 한 칸 옆에 먼저 그린다
                    g.setColor(TERMINAL_GLOW);
                    g.drawString(String.valueOf(c), x + GLOW_OFFSET, baseline);
                }
                g.setColor(textColor);
                g.drawString(String.valueOf(c), x, baseline + shake);
                x += fm.charWidth(c);
            }
        }
        if (style == STYLE_TERMINAL) { // 마지막 줄 끝에 커서 칸
            String last = lines.get(lines.size() - 1);
            int cursorX = boxX + PADDING + fm.stringWidth(last) + CURSOR_GAP;
            int cursorY = boxY + PADDING + (lines.size() - 1) * LINE_HEIGHT + CURSOR_TOP_OFFSET;
            g.setColor(TERMINAL_TEXT);
            // 커서 폭은 글자 'M' 폭(가장 넓은 글자 중 하나)에 맞춘다
            g.fillRect(cursorX, cursorY, fm.charWidth('M'), fm.getAscent());
        }

        g.setTransform(saved); // 기울기를 되돌린다. 아래 이름표와 닫기 안내는 반듯하게 그린다

        // 5. 이름표: 단서 바깥 왼쪽 아래. 무엇을 읽고 있는지 알려 준다 ("최 교수의 메모")
        int belowBox = boxY + boxHeight + HINT_GAP; // 상자 아래 글자 바닥선 (이름표와 안내가 같은 줄)
        if (title != null) {
            g.setColor(TITLE_COLOR);
            g.setFont(TITLE_FONT);
            g.drawString(title, boxX, belowBox); // 상자 왼쪽 끝에 맞춘다
        }

        // 6. 닫기 안내: 단서 바깥 오른쪽 아래. 모든 단서에 같은 글꼴·색·위치
        // 오른쪽 맞추기: 상자 오른쪽 끝에서 글자 폭만큼 왼쪽에서 쓰기 시작한다 (글꼴을 먼저 정하고 잰다)
        if (hint != null) {
            g.setColor(HINT_COLOR);
            g.setFont(HINT_FONT);
            int hintX = boxX + BOX_WIDTH - g.getFontMetrics().stringWidth(hint);
            g.drawString(hint, hintX, belowBox);
        }
    }

    /**
     * 화면 아래 가운데에 짧은 조작 안내 한 줄을 그린다 ("E 키로 상호작용").
     * 닫기 안내와 같은 글꼴·색을 다시 쓴다. 문장은 부르는 쪽(GamePanel)이 대본에서 꺼내 넘긴다.
     * 단서와 상관없는 안내지만 글꼴이 여기 있어서 같이 둔다 (나중에 화면 덮개를 쪼갤 때 뗀다)
     */
    public void paintPrompt(Graphics2D g, int width, int height, String text) {
        // paint를 거치지 않고 따로 불리니 여기서도 글자를 부드럽게 켠다
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(HINT_FONT);
        g.setColor(HINT_COLOR);
        // 가운데 = (화면 폭 - 글자 폭) / 2. 글꼴을 먼저 정해야 그 글꼴 기준으로 잰다
        int x = (width - g.getFontMetrics().stringWidth(text)) / 2;
        int y = height - PROMPT_BOTTOM_GAP;
        g.drawString(text, x, y);
    }

    // 찢어진 종이: 그림자 -> 바랜 종이색 -> 접힌 자국 -> 윤곽
    private void drawTornPaper(Graphics2D g, int x, int y, int w, int h) {
        Polygon paper = tornEdge(x, y, w, h);

        g.translate(SHADOW_OFFSET_X, SHADOW_OFFSET_Y); // 그림자는 같은 모양을 조금 밀어서 어둡게
        g.setColor(SHADOW);
        g.fillPolygon(paper);
        g.translate(-SHADOW_OFFSET_X, -SHADOW_OFFSET_Y); // 민 만큼 되돌린다

        g.setPaint(new GradientPaint(x, y, PAPER_LIGHT, x + w, y + h, PAPER_DARK));
        g.fillPolygon(paper);

        g.setColor(PAPER_FOLD); // 가로로 접힌 자국 (세로 가운데)
        g.drawLine(x + FOLD_INSET, y + h / 2, x + w - FOLD_INSET, y + h / 2);

        g.setColor(PAPER_EDGE); // 윤곽
        g.drawPolygon(paper);
    }

    // 인쇄된 종이: 반듯한 직사각형. 그림자 -> 흰 종이 -> 얇은 테두리 -> 위쪽 줄(문서 머리 느낌).
    // withRule: 위쪽 가는 줄을 그릴지. 머리글이 있는 문서는 머리글이 자기 줄을 그려서 false
    private void drawPrintedPaper(Graphics2D g, int x, int y, int w, int h, boolean withRule) {
        g.setColor(SHADOW); // 그림자
        g.fillRect(x + PRINT_SHADOW_OFFSET_X, y + PRINT_SHADOW_OFFSET_Y, w, h);

        g.setPaint(new GradientPaint(x, y, PRINT_LIGHT, x + w, y + h, PRINT_DARK));
        g.fillRect(x, y, w, h);

        g.setColor(PRINT_BORDER); // 테두리
        g.drawRect(x, y, w, h);

        if (withRule) {
            g.setColor(PRINT_RULE); // 본문 위쪽 가는 줄
            g.drawLine(x + PADDING, y + PADDING / 2, x + w - PADDING, y + PADDING / 2);
        }
    }

    // 머리글: 회사마다 다른 모양. (x, y)는 종이 왼쪽 위
    private void drawHeader(Graphics2D g, int headerStyle, String header, int x, int y) {
        int left = x + PADDING;
        int top = y + HEADER_TOP;
        if (headerStyle == HEADER_SALVEX) {
            g.setColor(SALVEX_INK);
            g.fillRect(left, top, SALVEX_BAR_WIDTH, SALVEX_BAR_HEIGHT); // 세로 막대
            g.setFont(SALVEX_FONT);
            // 글자를 하나씩 그리면서 글자 폭 + 간격만큼 옮겨서 자간을 넓힌다
            int cx = left + SALVEX_TEXT_GAP;
            for (char c : header.toUpperCase().toCharArray()) {
                g.drawString(String.valueOf(c), cx, top + SALVEX_BASELINE);
                cx += g.getFontMetrics().charWidth(c) + SALVEX_LETTER_SPACING;
            }
            g.fillRect(left, top + SALVEX_RULE_Y, HEADER_RULE_WIDTH, SALVEX_RULE_THICK);
        } else if (headerStyle == HEADER_BYEOND) {
            g.setColor(BYEOND_INK);
            g.fillRect(left, top + BYEOND_MARK_TOP, BYEOND_MARK_SIZE, BYEOND_MARK_SIZE); // 네모 표시
            g.setFont(BYEOND_FONT);
            g.drawString(header, left + BYEOND_TEXT_GAP, top + BYEOND_BASELINE);
            g.setColor(BYEOND_RULE);
            g.fillRect(left, top + BYEOND_RULE_Y, HEADER_RULE_WIDTH, 1);
        } else {
            g.setColor(FOUNDATION_INK);
            g.setFont(FOUNDATION_FONT);
            // 가운데 = 종이 왼쪽 + (종이 폭 - 글자 폭) / 2
            int textX = x + (BOX_WIDTH - g.getFontMetrics().stringWidth(header)) / 2;
            g.drawString(header, textX, top + FOUNDATION_BASELINE);
            g.fillRect(left, top + FOUNDATION_RULE_Y, HEADER_RULE_WIDTH, FOUNDATION_RULE_THICK);
            g.fillRect(left, top + FOUNDATION_RULE2_Y, HEADER_RULE_WIDTH, 1);
        }
    }

    // 창명 로고: 종이 오른쪽 아래 구석에 흐린 회색으로. 위에 蒼明, 아래에 작은 창명을 蒼明 가운데에 맞춘다
    private void drawLogo(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(LOGO_COLOR);
        g.setFont(LOGO_HANJA_FONT);
        int hanjaWidth = g.getFontMetrics().stringWidth(LOGO_HANJA);
        int hanjaX = x + w - LOGO_RIGHT - hanjaWidth; // 오른쪽 맞추기
        int hanjaBaseline = y + h - LOGO_HANJA_BOTTOM;
        g.drawString(LOGO_HANJA, hanjaX, hanjaBaseline);

        g.setFont(LOGO_HANGUL_FONT);
        int hangulWidth = g.getFontMetrics().stringWidth(LOGO_HANGUL);
        g.drawString(
                LOGO_HANGUL,
                hanjaX + (hanjaWidth - hangulWidth) / 2,
                hanjaBaseline + LOGO_LINE_GAP);
    }

    // 맨 아래 작은 글씨: 종이 왼쪽 아래에 회색으로. 오른쪽 아래 로고와 같은 줄에 나란히 놓인다
    private void drawSmall(Graphics2D g, String small, int x, int y, int h) {
        g.setFont(SMALL_FONT);
        g.setColor(SMALL_INK);
        // 왼쪽은 본문 시작과 맞추고, 높이는 종이 아래 끝에서 SMALL_BOTTOM만큼 위 (drawString의 y는 글자 바닥선)
        g.drawString(small, x + PADDING, y + h - SMALL_BOTTOM);
    }

    // 칠판: 그림자 -> 나무 틀 -> 짙은 녹색 판 -> 분필로 지운 흐린 자국 -> 안쪽 윤곽
    private void drawBoard(Graphics2D g, int x, int y, int w, int h) {
        int f = FRAME_SIZE;
        g.setColor(SHADOW); // 그림자
        g.fillRect(x - f + SHADOW_OFFSET_X, y - f + SHADOW_OFFSET_Y, w + f * 2, h + f * 2);

        g.setColor(FRAME); // 나무 틀
        g.fillRect(x - f, y - f, w + f * 2, h + f * 2);

        g.setPaint(new GradientPaint(x, y, BOARD_LIGHT, x + w, y + h, BOARD_DARK));
        g.fillRect(x, y, w, h);

        g.setColor(BOARD_SMUDGE); // 지우개로 지운 흐린 자국
        for (int i = 0; i < SMUDGE_COUNT; i++) {
            g.fillOval(
                    x + SMUDGE_LEFT + i * SMUDGE_STEP_X,
                    y + SMUDGE_TOP + i * (h / SMUDGE_ROWS),
                    SMUDGE_WIDTH,
                    SMUDGE_HEIGHT);
        }

        g.setColor(BOARD_EDGE); // 판 안쪽 윤곽
        g.drawRect(x, y, w, h);
    }

    // 단말기: 그림자 -> 회색 테두리 -> 검은 화면 -> 가로 주사선(CRT 느낌) -> 화면 안쪽 윤곽
    private void drawTerminal(Graphics2D g, int x, int y, int w, int h) {
        int f = FRAME_SIZE;
        g.setColor(TERMINAL_SHADOW); // 그림자
        g.fillRect(x - f + SHADOW_OFFSET_X, y - f + SHADOW_OFFSET_Y, w + f * 2, h + f * 2);

        g.setColor(BEZEL); // 테두리
        g.fillRoundRect(x - f, y - f, w + f * 2, h + f * 2, BEZEL_ARC, BEZEL_ARC);

        g.setPaint(new GradientPaint(x, y, SCREEN_LIGHT, x + w, y + h, SCREEN_DARK));
        g.fillRect(x, y, w, h);

        g.setColor(SCANLINE); // 주사선: SCANLINE_STEP 픽셀마다 어두운 가로줄
        for (int line = y; line < y + h; line += SCANLINE_STEP) {
            g.drawLine(x, line, x + w, line);
        }

        g.setColor(SCREEN_EDGE_GLOW); // 화면 안쪽 윤곽(빛 번짐)
        g.drawRect(x, y, w, h);
    }

    // 찢어진 가장자리 윤곽. 사인(sin) 곡선으로 부드럽게 일렁이게 하고, 오른쪽 아래 모서리는 대각선으로 찢어낸다.
    private static Polygon tornEdge(int x, int y, int w, int h) {
        Polygon p = new Polygon();
        for (int i = 0; i <= w; i += EDGE_STEP) { // 위쪽
            p.addPoint(x + i, y + wobble(i));
        }
        for (int j = EDGE_STEP; j < h - TEAR_RIGHT_STOP; j += EDGE_STEP) { // 오른쪽
            p.addPoint(x + w - wobble(j + WOBBLE_SHIFT_RIGHT), y + j);
        }
        p.addPoint(x + w - TEAR_MID_X, y + h - TEAR_MID_Y); // 찢겨 나간 모서리
        p.addPoint(x + w - TEAR_BOTTOM_X, y + h);
        for (int i = w - TEAR_BOTTOM_X - EDGE_STEP; i >= 0; i -= EDGE_STEP) { // 아래쪽
            p.addPoint(x + i, y + h - wobble(i + WOBBLE_SHIFT_BOTTOM));
        }
        for (int j = h - EDGE_STEP; j > 0; j -= EDGE_STEP) { // 왼쪽
            p.addPoint(x + wobble(j + WOBBLE_SHIFT_LEFT), y + j);
        }
        return p;
    }

    // 0~5픽셀 사이로 일렁이는 값. 주기가 다른 사인 두 개를 더해서 규칙이 티 나지 않게 한다
    private static int wobble(int pos) {
        return (int)
                (WOBBLE_BASE
                        + WOBBLE_AMP1 * Math.sin(pos * WOBBLE_FREQ1)
                        + WOBBLE_AMP2 * Math.sin(pos * WOBBLE_FREQ2 + WOBBLE_PHASE2));
    }

    // 문장을 maxWidth(픽셀) 안에 들어가게 줄 목록으로 자른다. 띄어쓰기 단위로 끊고 \n은 강제 줄바꿈
    private static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        // split의 -1: 문장 끝의 빈 줄(\n\n)도 버리지 않고 남긴다 (자바 split의 약속된 값)
        for (String paragraph : text.split("\n", -1)) {
            String line = "";
            for (String word : paragraph.split(" ")) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (fm.stringWidth(next) > maxWidth && !line.isEmpty()) {
                    lines.add(line);
                    line = word;
                } else {
                    line = next;
                }
            }
            lines.add(line);
        }
        return lines;
    }
}

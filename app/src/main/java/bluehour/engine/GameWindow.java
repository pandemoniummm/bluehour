package bluehour.engine;

import bluehour.model.Script;
import bluehour.model.World;
import bluehour.ui.EndingScreen;
import bluehour.ui.Exit;
import bluehour.ui.Menu;
import bluehour.ui.Pause;
import bluehour.ui.PrologueScreen;
import bluehour.ui.Settings;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * 메인 게임 창. GameWindow는 JFrame 창 정의와 화면 전환만, 안의 내용물은 각 화면 패널이 그린다.
 * 메뉴를 먼저 보여 주고, START를 누르면 게임 화면으로 바꿔 게임 루프를 켠다.
 */
public class GameWindow extends JFrame {
    // #region 상수
    // 창 안쪽(그림이 그려지는 곳) 크기. 제목 표시줄과 테두리는 pack()이 더한다.
    // 렌더러 해상도(1280×720)와 같은 16:9 크기라 화면이 찌그러지지 않는다
    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 720;

    // 카드(화면) 이름. add와 show에 같은 글자를 써야 해서 상수로 둔다 (오타가 나도 에러 없이 화면만 안 바뀜)
    private static final String MENU_CARD = "menu";
    private static final String GAME_CARD = "game";
    private static final String SETTINGS_CARD = "settings";
    private static final String EXIT_CARD = "exit";
    private static final String ENDING_CARD = "ending";
    private static final String EXIT_TO_MENU_CARD = "exitToMenu";
    private static final String PROLOGUE_CARD = "prologue";
    // #endregion

    // #region 화면 전환
    // CardLayout: 화면 여러 장을 겹쳐 두고 이름으로 한 장만 보여 주는 배치관리자 (교재 8.4, 335쪽)
    // show()로 카드를 바꿀 때 다시 써야 해서 필드로 저장한다
    private final CardLayout cards;
    private final JPanel root; // 카드들이 들어가는 부모 패널

    // startGame()에서 루프를 켜기 위해 저장 (add(new GamePanel())로 바로 넘기면 다시 꺼낼 수 없다)
    private final GamePanel panel;
    // 설정의 BACK이 돌아갈 카드 이름. 설정을 열 때 openSettings가 정한다 (처음엔 메뉴).
    // CardLayout이 화면을 글자 이름으로 부르니 이름을 그대로 저장한다. 값은 카드 이름 상수만 넣는다
    private String settingsBackCard = MENU_CARD;
    // 다음 START가 새 게임인지. 처음 켰을 때와 엔딩을 본 뒤에 true라 프롤로그부터 보여 준다.
    // 프롤로그를 보고 나면 false라, 게임 도중 메뉴로 나갔다 와도 바로 이어서 한다
    private boolean newGame = true;

    // #endregion

    /** World와 Script는 App이 만들어 넘긴다. 창은 그걸 패널에 전달만 한다 */
    public GameWindow(World world, Script script) {
        super("BLUE HOUR");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // 창 크기 조절 금지. pack()보다 먼저 불러야 한다 (윈도우는 이 설정에 따라 테두리 두께가 달라짐)
        setResizable(false);

        // 아래 화면들은 카드로 넣고 버튼을 연결하는 데만 쓰고 생성자 밖에서는 안 쓰니 지역 변수로 둔다
        // (설정 값은 아래 applySettings 람다가 게임에 넘겨서 settings도 지역 변수로 충분하다)
        Menu menu = new Menu(WINDOW_WIDTH, WINDOW_HEIGHT);
        Settings settings = new Settings(WINDOW_WIDTH, WINDOW_HEIGHT);
        // 종료 확인 화면(민지). 세 번째 인자는 띄울 문구
        Exit exit = new Exit(WINDOW_WIDTH, WINDOW_HEIGHT, Exit.QUIT_GAME_MESSAGE);
        // 일시정지 EXIT에서 여는 확인 화면. 종료 확인과 같은 화면에 문구만 다르다
        // (따로 만들어서 No를 누르면 메뉴가 아니라 게임(일시정지)으로 돌아갈 수 있다)
        Exit exitToMenu = new Exit(WINDOW_WIDTH, WINDOW_HEIGHT, Exit.TO_MAIN_MENU_MESSAGE);
        Pause pause = new Pause(WINDOW_WIDTH, WINDOW_HEIGHT); // 일시정지 화면(민지). GamePanel 위에 얹는다

        // 람다 안에서 cards, root를 사용하므로 둘을 먼저 만든 다음 panel을 만든다
        // panel을 먼저 만들면 컴파일 에러 발생.
        // 컴파일러는 람다를 만드는 줄에서 final 필드 값 유무를 확인한다.
        cards = new CardLayout();
        root = new JPanel(cards);
        // 엔딩 화면(민지). 대본에서 엔딩 문장을 읽는다
        // 엔딩이 끝나면(THE END 뒤) 게임을 처음 상태로 되돌리고 메뉴 카드로. 다음 START는 새 게임(프롤로그부터)
        // world는 생성자 매개변수인데, 람다가 그대로 붙잡아 쓴다 (필드로 따로 저장하지 않아도 된다)
        // 게임 도중 메뉴로 나갔다 오는 길은 되돌리지 않는다 (이어하기)
        EndingScreen ending =
                new EndingScreen(
                        script,
                        () -> {
                            // run()은 예외를 밖으로 못 던져서 맵 읽기 실패(IOException)를 여기서 잡는다
                            try {
                                world.reset();
                            } catch (IOException e) {
                                System.err.println("게임을 처음 상태로 못 돌렸다: " + e.getMessage());
                            }
                            newGame = true; // 필드라서 람다 안에서도 바꿀 수 있다 (지역 변수는 못 바꾼다)
                            cards.show(root, MENU_CARD);
                        });
        // 프롤로그(민지). 새 게임일 때만 START 뒤에 보여 주고, E나 스페이스로 끝나면 게임을 켠다
        // 두 번째 인자: 안 팀장 무전 자막이 뜰 때 무전 잡음. 화면(ui)이 소리(engine)를 몰라도 되게 창이 넘긴다
        Sound radio = new Sound("/sounds/radio_static.wav");
        PrologueScreen prologue =
                new PrologueScreen(
                        script,
                        () -> radio.play(),
                        () -> {
                            newGame = false; // 한 번 본 뒤에는 메뉴로 나갔다 와도 바로 이어서
                            startGame();
                        });

        // 엔딩 때 할 일을 넘긴다.
        // GamePanel 생성자의 마지막 인자가 Runnable이므로 람다가 Runnable이 되고
        // cards.show()는 엔딩 이벤트가 왔을 때 onEnding.run()에서 실행된다
        panel = new GamePanel(world, script, pause, () -> cards.show(root, ENDING_CARD));

        // 처음 넣은 카드가 처음에 보인다. 그래서 메뉴를 먼저
        root.add(menu, MENU_CARD);
        root.add(panel, GAME_CARD);
        root.add(settings, SETTINGS_CARD);
        root.add(exit, EXIT_CARD);
        root.add(exitToMenu, EXIT_TO_MENU_CARD);
        root.add(ending, ENDING_CARD);
        root.add(prologue, PROLOGUE_CARD);

        // 설정 값(음량, 감도)을 게임에 넘기는 일. 켤 때 한 번, 설정 BACK마다 한 번
        Runnable applySettings =
                () -> {
                    panel.setVolumes(settings.getBgmGain(), settings.getSfxGain());
                    radio.setVolume(settings.getSfxGain()); // 프롤로그 무전도 효과음
                    world.setTurnSensitivity(
                            (double) settings.getSensitivity() / Settings.SENSITIVITY_DEFAULT);
                };
        applySettings.run(); // 켤 때 기본값(전체 80 × 배경 70 등)을 바로 적용

        // 창 안쪽을 정확히 1280×720으로 만든다. setSize(1280, 720)은 제목 표시줄과 테두리까지
        // 포함한 크기라 안쪽이 약 1264×681로 작아져서, 화면이 찌그러지고 메뉴 버튼이 치우쳤다.
        // Dimension은 가로·세로 두 숫자를 묶은 크기 값이다
        root.setPreferredSize(new Dimension(WINDOW_WIDTH, WINDOW_HEIGHT));
        add(root);
        pack(); // 안쪽 희망 크기(root)에 제목 표시줄·테두리 두께를 더해 창 크기를 정한다
        // 화면 정가운데에 뜨도록. 창 크기를 보고 가운데를 계산하므로 pack() 다음에 부른다
        // (pack() 전에는 창 크기가 0이라 가운데에서 어긋난다)
        setLocationRelativeTo(null);

        // 버튼 연결. ActionListener는 메서드가 하나라 람다로 짧게 쓴다
        // START: 새 게임이면 프롤로그부터, 이어하기면 바로 게임
        menu.getStartButton()
                .addActionListener(
                        e -> {
                            if (newGame) {
                                // show를 먼저: start()의 포커스 요청은 보이는 화면만 받는다 (startGame과 같은 이유)
                                cards.show(root, PROLOGUE_CARD);
                                prologue.start();
                            } else {
                                startGame();
                            }
                        });
        menu.getSettingsButton().addActionListener(e -> openSettings(MENU_CARD));
        menu.getExitButton().addActionListener(e -> cards.show(root, EXIT_CARD));

        // 종료 확인 화면의 Yes: 바로 끈다. 실수로 눌러도 한 번 더 묻는 단계가 이 화면이다
        exit.getYesButton().addActionListener(e -> System.exit(0)); // 0 = 정상 종료

        // 돌아가는 버튼들
        exit.getNoButton().addActionListener(e -> cards.show(root, MENU_CARD));
        // 설정의 BACK: 설정을 연 곳(메뉴 또는 일시정지)으로 돌아간다. 설정은 하나만 둔다
        // (둘로 나누면 메뉴와 일시정지에서 바꾼 음량·감도 값이 따로 논다)
        settings.getBackButton()
                .addActionListener(
                        e -> {
                            applySettings.run();
                            cards.show(root, settingsBackCard);
                            // 게임으로 돌아갈 때 ESC가 먹게 포커스를 가져온다. 메뉴로 갈 때는 아무 일 없음
                            panel.requestFocusInWindow();
                        });

        // 일시정지 화면 버튼. 멈추고 다시 켜는 일은 GamePanel이 하고, 창은 버튼만 이어 준다
        pause.getResumeButton().addActionListener(e -> panel.resumeGame());
        // 게임 카드로 돌아오면 일시정지 화면이 그대로 보여서, BACK이 일시정지로 돌아온 것처럼 보인다
        pause.getSettingsButton().addActionListener(e -> openSettings(GAME_CARD));
        // EXIT: 메인메뉴로 나갈지 묻는다. 게임은 일시정지 때 이미 멈춰 있어서 따로 멈추지 않는다
        pause.getExitButton().addActionListener(e -> cards.show(root, EXIT_TO_MENU_CARD));
        // 할 일이 둘 이상이면 람다 몸통을 중괄호로 감싼다
        exitToMenu
                .getYesButton()
                .addActionListener(
                        e -> {
                            // 다음에 START로 돌아왔을 때 일시정지 막이 남지 않게
                            pause.setVisible(false);
                            cards.show(root, MENU_CARD);
                        });
        exitToMenu
                .getNoButton()
                .addActionListener(
                        e -> {
                            // 게임(일시정지 화면)으로 돌아간다. 카드를 바꾸면 포커스가 방금 누른 버튼에 남아서
                            // ESC가 게임에 안 가니 다시 가져온다
                            cards.show(root, GAME_CARD);
                            panel.requestFocusInWindow();
                        });
    }

    // START(이어하기)와 프롤로그 끝이 부른다. 게임 카드로 바꾸고 루프를 켠다.
    // show를 먼저 해야 한다: panel.start()의 포커스 요청은 화면에 보이는 컴포넌트만 받는다.
    // 거꾸로 하면 방금 누른 START 버튼이 포커스를 쥐고 있어서 WASD가 안 먹는다
    private void startGame() {
        cards.show(root, GAME_CARD);
        panel.start();
    }

    // 설정을 열고, BACK이 돌아갈 카드(backCard)를 기억한다. 메뉴와 일시정지의 SETTINGS가 같이 쓴다
    private void openSettings(String backCard) {
        settingsBackCard = backCard; // 어디서 열었는지 기억
        cards.show(root, SETTINGS_CARD);
    }
}

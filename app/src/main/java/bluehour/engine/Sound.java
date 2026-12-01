package bluehour.engine;

import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/**
 * 소리 파일 하나. 만들 때 한 번 읽어 두고 play(한 번), loop(계속 반복), stop, setVolume(크기)만 한다.
 * 재생할 때마다 파일을 읽으면 소리가 늦게 나서 처음에 다 읽어 둔다.
 * 파일을 못 읽으면 에러만 한 줄 찍고 조용히 넘어간다 (소리 때문에 게임이 멈추면 안 된다).
 * Clip은 study.md의 자습 3 (WAV 16비트 44.1kHz)
 */
public class Sound {

    // 크기 배율 -> 데시벨: 20 × log10(배율)
    private static final double DB_PER_DECADE = 20.0;

    // 못 읽었으면 null. 아래 메서드들은 null이면 아무것도 안 한다
    private final Clip clip;

    /** path는 리소스 경로 (예: "/sounds/door_open.wav") */
    public Sound(String path) {
        clip = load(path);
    }

    // getResourceAsStream -> BufferedInputStream으로 감싸기 -> AudioInputStream -> Clip.
    // 감싸는 이유: 자바가 소리 형식을 알아내려고 앞부분을 읽었다가 되돌아가는데(mark/reset),
    // 리소스 스트림은 되돌아가기를 못 해서 그대로 넘기면 "mark/reset not supported" 에러가 난다
    private static Clip load(String path) {
        try (InputStream in = Sound.class.getResourceAsStream(path)) {
            if (in == null) {
                System.err.println("소리 파일이 없다: " + path);
                return null;
            }
            AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            Clip c = AudioSystem.getClip();
            c.open(audio); // 소리 전체를 메모리에 올린다. 그래서 스트림은 닫아도 된다
            return c;
        } catch (Exception e) {
            System.err.println("소리를 못 읽었다: " + path + " (" + e.getMessage() + ")");
            return null;
        }
    }

    /** 처음부터 한 번 재생한다. 이미 재생 중이면 처음으로 되감아 다시 */
    public void play() {
        if (clip == null) {
            return;
        }
        clip.stop();
        clip.setFramePosition(0); // 되감기. 안 하면 지난번 끝난 자리(맨 끝)에서 시작해서 소리가 안 난다
        clip.start();
    }

    /** 처음부터 끝없이 반복한다. 배경음에 쓴다 */
    public void loop() {
        if (clip == null) {
            return;
        }
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** 멈춘다 */
    public void stop() {
        if (clip == null) {
            return;
        }
        clip.stop();
    }

    /** 크기 0.0(무음) ~ 1.0(원래 크기). 설정의 음량 값을 받는다 */
    public void setVolume(double gain) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return; // 못 읽었거나 이 장치가 음량 조절을 못 하면 그냥 둔다
        }
        FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        double db = gain > 0 ? DB_PER_DECADE * Math.log10(gain) : control.getMinimum();
        control.setValue((float) Math.max(control.getMinimum(), db));
    }
}

package bluehour.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 대본 파일(script.txt)의 ID=문장을 읽어 두고, ID로 문장을 꺼내 준다.
 * 문장은 코드에 쓰지 않는다는 원칙(design.md 2번)을 위한 클래스
 */
public class Script {
    // #region 상수
    private static final String COMMENT = "#";
    private static final char SEPARATOR = '=';
    private static final int NOT_FOUND = -1; // indexOf가 글자를 못 찾았을 때 돌려주는 값
    // #endregion

    // ID -> 문장 표. 생성자에서 한 번 채우고 get()으로 꺼내기만 한다
    private final Map<String, String> lines = new HashMap<>();

    /** 리소스 파일을 줄 목록으로 읽어 Script를 만든다. 파일이 없으면 IOException */
    public static Script load(String resourcePath) throws IOException {
        InputStream in = Script.class.getResourceAsStream(resourcePath);
        // 파일이 없으면 null이 오므로 직접 예외를 던진다
        if (in == null) {
            throw new IOException("스크립트 파일 없음: " + resourcePath);
        }

        List<String> rows = new ArrayList<>();
        // 바이트 -> UTF-8 글자 -> 한 줄씩 읽는다.
        // try-with-resources: 정상이든 예외든 블록이 끝나면 파일이 자동으로 닫힌다.
        // (직접 close()를 부르면 읽는 도중 예외가 났을 때 그 줄까지 못 가서 파일이 열린 채 남는다)
        // Scanner 대신 BufferedReader: 줄 단위로만 읽으면 되고, readLine()은 파일 끝에서
        // 예외 대신 null을 돌려줘서 반복 조건이 간단하다.
        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                rows.add(line);
            }
        }
        return new Script(rows);
    }

    // 읽어 온 줄을 ID -> 문장 표(HashMap)로 정리한다.
    // split 대신 indexOf: 첫 =만 기준으로 잘라 문장 안의 =가 잘리지 않게
    private Script(List<String> rows) {
        for (String line : rows) {
            // 이 줄의 첫 '=' 위치(번호). 없으면 NOT_FOUND
            int separator = line.indexOf(SEPARATOR);

            // 빈 줄, #로 시작하는 줄(주석), =가 없는 줄은 건너뛴다
            if (line.isEmpty() || line.startsWith(COMMENT) || separator == NOT_FOUND) {
                continue;
            }
            String id = line.substring(0, separator); // '=' 바로 앞까지
            // '=' 다음부터 끝까지. 대본에 적힌 \n 두 글자(역슬래시 + n)는 진짜 줄바꿈으로 바꾼다.
            // "\\n"은 자바에서 역슬래시 + n 두 글자, "\n"은 줄바꿈 한 글자다
            String text = line.substring(separator + 1).replace("\\n", "\n");
            lines.put(id, text);
        }
    }

    /**
     * id에 해당하는 문장을 돌려준다.
     * 없는 ID면 null 대신 눈에 띄는 글자를 돌려준다: null은 화면에 그릴 때 게임을 멈추게 하고,
     * 이렇게 하면 게임은 계속 돌면서 화면에서 어떤 ID가 틀렸는지 바로 보인다
     */
    public String get(String id) {
        if (lines.containsKey(id)) {
            return lines.get(id);
        }
        return "없는 ID: " + "[" + id + "]";
    }
}

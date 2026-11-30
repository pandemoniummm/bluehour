# CLAUDE.md — BLUE HOUR (Java Swing 팀 프로젝트, 3인)

## 대전제

**모든 코드는 쓴 사람이 이해하고 설명할 수 있어야 한다.** 이 프로젝트는 AI 사용이 허용되지만 이 조건이 붙는다 ([README.md](README.md)). AI는 아래를 지킨다.

- 코드를 줄 때 **무엇을 하는지, 왜 그렇게 쓰는지** 설명을 붙인다. 한 번에 많은 코드를 쓰지 않고 작은 단위로 나눠서 준다.
- 사용자가 이해하지 못했다고 하면 더 쉽게 다시 설명한다. 이해하지 못한 코드를 저장소에 넣지 않는다.
- 새 기능은 **먼저 수업에서 배운 내용으로 가능한지** 검토하고, 더 작게 줄여서 되는지도 본다 ([docs/dev/scope.md](docs/dev/scope.md)의 "새 기능을 넣기 전 검토 순서"). 그래도 수업 범위 밖이 필요하면 쓰기 전에 알리고 이유와 대안을 설명한다. 큰 자습(+@) 기술은 최소한으로 둔다 (레이캐스팅 완료. 빌보드 스프라이트는 보류, `Clip` 사운드는 한 판 완성 뒤. 지금 목표는 [docs/dev/scope.md](docs/dev/scope.md)의 "지금 목표").
- 코드는 AI가 직접 만들거나 고치지 않는다. 코드는 사용자가 직접 친다. AI는 설명, 방향 제시, 사용할 API 이름과 사용법, 작은 예시 조각, 사용자가 쓴 코드의 리뷰, 에러 원인 설명까지만 한다. 파일 생성·수정 도구로 코드를 넣어 주는 것은 사용자가 그 부분을 직접 써 달라고 **명시적으로 요청했을 때만** 한다. (문서, 설정, 빌드 파일은 이 규칙의 대상이 아니다.)
- `claude-samples/`는 읽는 용도다. 그대로 복사해서 `app/`에 넣지 않는다.

## 프로젝트 한 줄 요약

2085년 폐쇄된 대학 건물에 들어가 갇힌 교수를 구해 나오는 1인칭 탐색 호러 게임. Java Swing + 레이캐스팅.
먼저 읽을 문서: [docs/README.md](docs/README.md) → [docs/dev/scope.md](docs/dev/scope.md) → [docs/dev/design.md](docs/dev/design.md) → [TODO.md](TODO.md).

## 확정 사항

- Java 21, Gradle 9.6.1, Swing, 기본 패키지 `bluehour`
- 로직이 화면에 알리는 방법은 **이벤트 목록**(`ArrayList<GameEvent>`). 리스너는 쓰지 않는다 ([docs/dev/design.md](docs/dev/design.md) 4번)
- 담당: 지환 엔진, 량현 게임 로직, 민지 콘텐츠와 화면. 하위 패키지는 `engine`(지환), `model`(로직), `ui`(화면)

## 미결 사항 — 임의로 확정하지 말 것

아래가 필요한 코드는 설정값이나 인터페이스로 분리하고 `// TODO(미결): ...` 주석을 남긴다.

- `Character`의 메서드와 능력치 (량현 담당, [docs/dev/design.md](docs/dev/design.md) 9번)
- 캐릭터 색, 초상화 방식(이미지 / 코드 실루엣), 자막 위치, TTS 약관, 수업에서 실제로 다루는 범위 ([TODO.md](TODO.md))
- 기획 문서(`docs/`)의 설정과 대사는 요청 없이 바꾸지 않는다. 의견을 물으면 답만 하고, 수정은 명확히 요청받은 뒤에 한다.

## 반드시 지킬 원칙 ([docs/dev/design.md](docs/dev/design.md) 2번)

- 렌더러는 상태를 읽기만 하고, 상태는 로직만 바꾼다.
- **로직(`model/`)은 Swing을 모른다.** `KeyEvent`, `Graphics`, `JPanel`을 쓰지 않는다. 입력은 `InputState`로만 받는다.
- 대사와 단서 문장은 코드에 쓰지 않는다. ID로 부르고 문장은 리소스에서 읽는다 ([docs/game/script.md](docs/game/script.md)).
- 파일은 `getResourceAsStream`으로 읽는다. `new File(...)`을 쓰지 않는다 (exe 배포).
- 연출은 미리 만든 것을 바꿔 보여준다. 실시간으로 깨뜨리지 않는다.
- 숫자는 이름을 붙인다 (`0.66` 대신 `FOV_PLANE`).
- 새 라이브러리를 임의로 추가하지 않는다.

## 보안과 저작권

- 비밀값(키, 토큰, 비밀번호)을 커밋하지 않는다. 저장소가 나중에 공개될 수 있고, 커밋 기록은 지워도 남는다.
- 실존 인물, 실존 학교·재단의 이름을 쓰지 않는다. 참고 작품의 고유 용어와 대사를 가져오지 않는다 ([docs/game/naming.md](docs/game/naming.md)).

## 작업 방식

- 큰 변경은 구현 전에 계획을 보여 주고 확인을 받는다.
- 한 PR에는 한 가지 기능만. **공용 클래스**(`World`, `Floor`, `Character`, `Robot`, `Threat`, `Persona`, `InputState`, 이벤트)를 바꾸면 미리 알린다.
- 브랜치: `feat/<범위>`, `fix/<범위>`, `docs/<범위>`, `chore/<범위>`. `main`에 직접 push하지 않는다.
- 커밋: `feat: 맵 파일 로더 추가`처럼 **종류는 영어, 설명은 한국어.** `Co-Authored-By` 줄은 넣지 않는다. 주제별로 나눠서 커밋한다.
- 코드 주석과 문서는 한국어, 식별자(변수·메서드·클래스)는 영어.
- 주석 모양: `public` 클래스·메서드 설명은 `/** */`(Javadoc, 다른 파일에서 부를 때 VS Code 말풍선에 뜬다), 나머지는 `//`. 상수·필드 덩어리는 `// #region 이름` / `// #endregion`으로 묶는다(VS Code에서 접힌다. `//` 뒤 한 칸 띄우기).
- 작업 후 `./gradlew check`가 통과해야 한다.
- 기획 문서를 바꾸면 이를 가리키는 다른 문서의 링크와 표를 같이 고친다.
- 에러를 해결하거나 시행착오를 겪으면 [docs/wiki/](docs/wiki/README.md)에 교훈을 한 건 남긴다.

## 명령어

```bash
./gradlew run             # 실행
./gradlew test            # 테스트
./gradlew spotlessApply   # 코드 자동 정렬
./gradlew check           # 전체 검사 (CI와 같은 범위)
```

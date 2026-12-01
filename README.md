# BLUE HOUR

> **대전제: 모든 코드는 쓴 사람이 이해하고 설명할 수 있어야 한다.**
>
> 이 프로젝트는 AI 도구를 사용한다 (문서 초안, 예시 코드, 코드 설명). 대신 저장소에 들어가는 모든 코드는 쓴 사람이 직접 설명하고 수정할 수 있어야 한다.
>
> - 설명할 수 없는 코드는 PR에 올리지 않는다.
> - PR 설명에 "이 코드가 하는 일"을 본인 말로 적는다.
> - AI가 쓴 코드는 읽고 이해한 뒤 직접 다시 짠다 (`claude-samples/`는 참고용).

Java Swing로 만드는 1인칭 탐색 호러 게임 팀 프로젝트. 2085년 폐쇄된 대학 건물에 들어가, 갇힌 교수를 구해 나오는 이야기다.

Java 21 / Gradle 9.6.1 / 패키지 `bluehour`

## 팀

| 담당 | 맡은 일 |
| --- | --- |
| 지환 (팀장) | 엔진: 게임 루프, 1인칭 렌더링, 스프라이트, 사운드, 통합 |
| 량현 | 게임 로직: 맵, 층, 캐릭터, 로봇, 트리거, 진행 상태 |
| 민지 | 콘텐츠와 화면: 타이틀, 설정, 단서 팝업, 자막, 엔딩, 대본, 맵 스케치 |

자세한 범위는 [docs/dev/scope.md](docs/dev/scope.md)에 있다.

## 처음 읽을 것

이 순서로 읽으면 된다. 전부 합쳐도 20분이면 된다.

| 순서 | 문서 | 알 수 있는 것 |
| --- | --- | --- |
| 1 | [docs/README.md](docs/README.md) | 게임이 어떤 이야기인지, 문서 목차 |
| 2 | [docs/dev/scope.md](docs/dev/scope.md) | 무엇을 만들고 무엇을 안 만드는지, 역할 분담, 일정 점검 기준 |
| 3 | [docs/dev/design.md](docs/dev/design.md) | **코드 구조와 지킬 원칙.** 코드를 쓰기 전에 꼭 읽는다 |
| 4 | [TODO.md](TODO.md) | 이번 주에 내가 할 일 (담당 이름으로 찾는다) |

스토리, 대사, 이름은 필요할 때 [docs/](docs/README.md)에서 찾는다. 대사는 코드에 직접 쓰지 않고 ID로 부른다 ([docs/game/script.md](docs/game/script.md)).

## 처음 한 번

```bash
git clone https://github.com/pandemoniummm/bluehour.git
cd bluehour
./gradlew build
```

`./gradlew build` 를 꼭 실행하세요. 이때 커밋 검사가 설치됩니다.
JDK는 따로 설치하지 않아도 됩니다. 처음 빌드는 필요한 것을 내려받느라 오래 걸릴 수 있습니다.

실행해서 `Hello World!`가 나오면 준비 끝입니다.

```bash
./gradlew run
```

### VS Code

폴더를 열면 뜨는 추천 확장을 설치하세요. [.vscode/extensions.json](.vscode/extensions.json)에 필수, 권장, 선택으로 나눠 적어두었습니다. **필수 2개**(Java 묶음, Gradle)만 있으면 개발할 수 있습니다.

확장이 어떻게 보이든 **최종 검사는 커밋 훅과 CI**가 합니다. 에디터의 밑줄은 미리 알려주는 용도입니다.

## 폴더 구조

```
bluehour/
├── app/src/main/java/bluehour/   소스 코드
├── app/src/main/resources/       맵, 효과음, 이미지 (아래 "리소스 파일")
├── app/src/test/java/bluehour/   테스트
├── docs/                         기획과 설계 문서. 먼저 읽을 곳
│   ├── game/                     게임 기획 (세계관, 인물, 층, 대사)
│   ├── dev/                      개발 (범위, 설계, 공부, 용어)
│   └── wiki/                     개발 교훈
├── claude-samples/               참고용 예시 코드. 빌드에 포함되지 않음
├── config/checkstyle/            코드 규칙
├── TODO.md                       할 일과 담당
└── .github/, .githooks/          CI와 커밋 검사
```

소스 코드는 담당별 하위 패키지(`engine`, `model`, `ui`)로 나눈다 ([docs/dev/design.md](docs/dev/design.md)의 8번).

[claude-samples/](claude-samples/README.md)는 맵 읽기와 1인칭 화면 예시다. **읽고 이해하는 용도이고, 그대로 복사해서 쓰지 않는다.** 실행 방법은 그 폴더의 README에 있다.

## 작업 순서

**1. 최신 main에서 브랜치 만들기**

```bash
git switch main
git pull
git switch -c feat/floor-loader
```

브랜치 이름은 `feat/기능`, `fix/버그`, `docs/문서`처럼 짓는다.

**2. 작업하고 커밋**

```bash
git add .
git commit -m "feat: 맵 파일 로더 추가"
```

**3. 올리기 전에 main 한 번 가져오기**

```bash
git fetch origin
git merge origin/main
```

다른 사람이 먼저 병합한 내용을 여기서 합칩니다. 충돌이 있다면 **내 브랜치에서** 해결되므로
main은 깨끗하게 유지됩니다.

**4. push하고 PR 만들기**

```bash
git push -u origin feat/floor-loader
```

GitHub에서 PR을 만들고, **설명에 "이 코드가 하는 일"을 본인 말로 두세 줄 적습니다.** 설명이 안 써지면 아직 이해하지 못한 것이니 코드를 다시 봅니다. CI가 통과하면 병합합니다. `main`에 직접 push하지 않습니다.

> 터미널이 불편하면 VS Code 왼쪽 **Source Control** 탭에서 브랜치 생성·커밋·push를
> 클릭으로 할 수 있습니다. 검사는 똑같이 동작합니다.

## 팀 약속

- **공용 클래스를 바꿀 때는 단톡방에 미리 알립니다.** 대상은 `World`, `Floor`, `Character`, `Robot`, `Threat`, `Persona`, `InputState`, 이벤트 클래스입니다 ([docs/dev/design.md](docs/dev/design.md)의 7번). 메서드 이름이나 인자를 바꾸면 다른 사람 코드가 깨집니다.
- **로직은 Swing을 몰라야 합니다.** `KeyEvent`, `Graphics`, `JPanel`을 로직 코드(`model/`)에 쓰지 않습니다.
- **대사와 단서 문장은 코드에 쓰지 않습니다.** ID로 부르고 문장은 리소스에서 읽습니다.
- **자기 담당 파일을 주로 만집니다.** 남의 파일을 고쳐야 하면 먼저 말합니다.
- **브랜치를 오래 들고 있지 마세요.** 2~3일 안에 병합하세요. 오래 끌수록 합칠 때 충돌이 커집니다.
- **TODO.md는 자기 담당 줄만 고칩니다.** 끝낸 일은 `[x]`로 바꿉니다.

## 커밋 메시지

앞의 종류는 영어 그대로 쓰고, **설명은 한국어로** 씁니다. 예: `feat: 맵 파일 로더 추가`

```
feat:     기능 추가
fix:      버그 수정
refactor: 구조 개선
test:     테스트
docs:     문서
chore:    설정, 의존성
```

## 명령어

| 명령 | 용도 |
| --- | --- |
| `./gradlew run` | 실행 |
| `./gradlew test` | 테스트 |
| `./gradlew spotlessApply` | 코드 자동 정렬 (커밋하면 훅이 자동으로도 함) |
| `./gradlew checkstyleMain` | 규칙 위반 확인 |
| `./gradlew check` | 전체 검사 (CI와 같은 범위) |
| `./gradlew packageApp` | 실행 파일 만들기. 윈도우는 `app/build/package/BLUEHOUR/BLUEHOUR.exe`, 맥은 `app/build/package/BLUEHOUR.app` |

## 리소스 파일 (맵, 효과음, 이미지)

`app/src/main/resources/` 아래에 넣고, 파일 경로가 아니라 클래스패스로 읽으세요.

```
app/src/main/resources/
├── maps/      # 층별 맵 텍스트 (8f.txt, 3f.txt ...)
├── sounds/    # WAV, 16비트 44.1kHz
└── images/    # 초상화 등
```

```java
// O: exe로 묶어도 동작
InputStream in = getClass().getResourceAsStream("/maps/8f.txt");

// X: 개발할 때만 되고, exe로 묶으면 못 찾음
new File("maps/8f.txt");
```

`./gradlew packageApp`이 jar와 자바 실행 환경을 한 폴더로 묶어서, 친구들이 Java 없이 실행할 수 있게 합니다 (JDK의 `jpackage` 사용). 그래서 처음부터 이렇게 읽어야 합니다.

- **나눠 줄 때:** `BLUEHOUR` 폴더를 통째로 zip으로 묶습니다. exe만 떼면 옆의 `app`, `runtime`이 없어서 안 켜집니다
- **운영체제:** 윈도우에서 돌리면 exe, 맥에서 돌리면 .app이 나옵니다. 다른 운영체제용은 그 운영체제에서 만들어야 합니다
- **처음 켤 때 경고:** 서명이 없어서 윈도우는 "PC 보호" 창(추가 정보 → 실행), 맥은 "확인되지 않은 개발자"(우클릭 → 열기)가 뜹니다
- **exe가 조용히 안 켜질 때:** 묶인 자바에는 `java.exe`가 빠져 있어서, 같은 조건으로 오류를 보려면 JDK 21로 `java --limit-modules java.desktop -jar app/build/package/BLUEHOUR/app/app.jar`를 실행합니다

### 효과음 넣을 때

- **형식:** WAV, 16비트, 44.1kHz. mp3는 자바 `Clip`이 못 읽습니다
- **라이선스:** CC0(누구나 자유롭게 쓰는 공개 소리)만 쓰거나 직접 녹음합니다. Freesound 같은 사이트에서는 라이선스 필터를 CC0로 걸고 찾습니다
- **출처:** `sounds/CREDITS.txt`에 파일마다 한 줄 (파일명 / 링크 / 라이선스 / 만든 사람). 이 파일은 글꼴 라이선스 파일처럼 exe에 같이 들어갑니다
- **길이:** 효과음은 1~2초, 배경음은 끊김 없이 반복되는 10~30초
- **파일 이름:** 영어 소문자와 `_` (`door_open.wav`). 방송 음성은 대본 ID를 소문자로 ([script.md](docs/game/script.md))

## 커밋이 막혔을 때

코드 정렬은 커밋할 때 자동으로 됩니다. 신경 쓰지 않아도 됩니다.

막혔다면 아래 중 하나입니다.

**검사에 걸림** — 터미널에 이유가 나옵니다. 주로 이런 것들입니다.

```java
if (name == "admin")        // 문자열은 .equals() 로 비교
if (x > 0) doSomething();   // 중괄호를 넣으세요
String User_Name;           // userName
catch (Exception e) { }     // 비워두지 마세요
```

`./gradlew check` 로 다시 확인할 수 있습니다.

VS Code로 커밋했는데 이유가 안 보이면 **View → Output → Git** 을 여세요.

**한 파일을 일부만 `git add` 함** — 파일 전체를 `git add .` 하고 다시 커밋하세요.

**훅이 안 돎** — `./gradlew build` 를 한 번 실행하세요.

## 충돌이 났을 때

당황하지 마세요. 흔한 일이고 보통 몇 분이면 끝납니다.

VS Code가 충돌 파일을 표시해 줍니다. 파일을 열면 양쪽 코드가 나오고,
**Accept Current / Incoming / Both** 중에 고르면 됩니다. 고른 뒤:

```bash
git add .
git commit
```

**절대 하지 말 것** — 폴더를 통째로 복사하기, `git push --force`.
남의 작업이 사라집니다. 애매하면 팀에 먼저 물어보세요.

## 라이선스

무단 사용 금지(All rights reserved). 코드·맵·그림은 팀 공동, 세계관·스토리·대사는 변지환. 공식 릴리스는 개인적으로 플레이할 수 있습니다. 자세한 내용과 글꼴·효과음·자바 실행 환경의 라이선스는 [LICENSE](LICENSE)를 보세요.

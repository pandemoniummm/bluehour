# java_teamproject

Java 21 / Gradle 9.6.1

## 처음 한 번

```bash
git clone https://github.com/pandemoniummm/java-teamproject.git
cd java-teamproject
./gradlew build
```

`./gradlew build` 를 꼭 실행하세요. 이때 커밋 검사가 설치됩니다.
JDK는 따로 설치하지 않아도 됩니다.

VS Code면 열었을 때 뜨는 추천 확장을 설치하세요. [.vscode/extensions.json](.vscode/extensions.json)에 필수, 권장, 선택으로 나눠 적어두었습니다. 필수 2개(Java 묶음, Gradle)만 있으면 개발할 수 있습니다.

확장이 어떻게 보이든 **최종 검사는 커밋 훅과 CI**가 합니다. 에디터의 밑줄은 미리 알려주는 용도입니다.

| 하고 싶은 일 | 방법 |
| --- | --- |
| 코드 정렬 | `./gradlew spotlessApply` (커밋하면 훅이 자동으로도 함) |
| 규칙 위반 확인 | `./gradlew checkstyleMain` |
| 전체 검사 (CI와 같은 범위) | `./gradlew check` |

## 작업 순서

**1. 최신 main에서 브랜치 만들기**

```bash
git switch main
git pull
git switch -c feat/장바구니
```

**2. 작업하고 커밋**

```bash
git add .
git commit -m "feat: 장바구니 담기 기능 추가"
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
git push -u origin feat/장바구니
```

GitHub에서 PR을 만들고, CI가 통과하면 병합합니다. `main`에 직접 push하지 않습니다.

> 터미널이 불편하면 VS Code 왼쪽 **Source Control** 탭에서 브랜치 생성·커밋·push를
> 클릭으로 할 수 있습니다. 검사는 똑같이 동작합니다.

## 커밋 메시지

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
|---|---|
| `./gradlew run` | 실행 |
| `./gradlew test` | 테스트 |
| `./gradlew check` | 전체 검사 (CI와 동일) |
| `./gradlew spotlessApply` | 코드 자동 정렬 |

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

나중에 친구들이 Java 없이 실행할 수 있는 exe로 묶을 예정이라 처음부터 이렇게 해야 합니다.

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

## 충돌을 줄이려면

- **담당 폴더를 나누세요.** 서로 다른 파일을 만지면 충돌이 아예 안 납니다.
  기능(로그인/장바구니)이 아니라 파일(`model/`, `service/`, `ui/`) 기준으로 나누는 편이 낫습니다.
- **브랜치를 오래 들고 있지 마세요.** 2~3일 안에 병합하세요.
  오래 끌수록 합칠 때 충돌이 커집니다.

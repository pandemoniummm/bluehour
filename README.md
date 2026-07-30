# java_teamproject

Java 21 / Gradle 9.6.1

## 처음 한 번

```bash
git clone https://github.com/pandemoniummm/java-teamproject.git
cd java-teamproject
./gradlew build
```

`./gradlew build` 를 꼭 실행하세요. 이때 커밋 훅이 설치됩니다.
JDK는 따로 설치하지 않아도 됩니다.

VS Code면 열었을 때 뜨는 추천 확장을 전부 설치하세요.

## 작업하기

```bash
git switch -c feat/기능이름
# 작업
git add .
git commit -m "feat: 로그인 기능 추가"
git push -u origin feat/기능이름
```

GitHub에서 PR을 만들고, CI가 통과하면 병합합니다. `main`에 직접 push하지 않습니다.

커밋 메시지 앞에 종류를 붙입니다.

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
| `./gradlew check` | 커밋/PR 전 전체 검사 |
| `./gradlew spotlessApply` | 코드 자동 정렬 |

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

`./gradlew check` 로 다시 확인할 수 있습니다. CI와 같은 검사입니다.

**한 파일을 일부만 `git add` 함** — 파일 전체를 `git add .` 하고 다시 커밋하세요.

**훅이 안 돎** — `./gradlew build` 를 한 번 실행하세요.

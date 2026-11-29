# 빌드와 도구

### main 보호 규칙이 403으로 거부됨 (2026-11-07, #PR번호)

- 상황: `gh api`로 main 브랜치 보호 규칙(ruleset)을 만들려고 함
- 원인: 비공개 저장소 + 무료 개인 계정에서는 branch protection과 ruleset이 유료 기능이다 (`Upgrade to GitHub Pro or make this repository public`)
- 해결: `.githooks/pre-push`로 main 직접 push를 각자 PC에서 막는다. `--no-verify`로 우회되므로 강제가 아니라 안전장치다
- 다음에는: 저장소를 공개로 바꾸거나 Pro를 쓰게 되면 ruleset으로 옮긴다

### VS Code에서 `UiPreview`가 새 화면을 못 띄움 (2026-11-30, #40)

- 상황: 새로 만든 `EndingScreen`(앞서는 `Exit`)을 `UiPreview`로 띄우려 했는데 안 뜸
- 원인 1: `main` 코드에 컴파일 에러(다른 파일)가 있으면 새 클래스가 `.class`로 안 만들어진다. `UiPreview`는 test 폴더지만 `main` 코드를 쓴다
- 원인 2: VS Code는 `app/bin/`의 결과물로 실행하는데, 이 폴더가 하루 전에서 멈춰 새 클래스가 하나도 없었다. Gradle은 `app/build/`를 따로 써서 `./gradlew run`은 정상이었다
- 다음에는: 먼저 `./gradlew check`로 컴파일 에러가 없는지 본다. 그래도 안 되면 VS Code에서 Java: Clean Java Language Server Workspace

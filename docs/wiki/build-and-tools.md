# 빌드와 도구

### main 보호 규칙이 403으로 거부됨 (2026-11-07, #PR번호)

- 상황: `gh api`로 main 브랜치 보호 규칙(ruleset)을 만들려고 함
- 원인: 비공개 저장소 + 무료 개인 계정에서는 branch protection과 ruleset이 유료 기능이다 (`Upgrade to GitHub Pro or make this repository public`)
- 해결: `.githooks/pre-push`로 main 직접 push를 각자 PC에서 막는다. `--no-verify`로 우회되므로 강제가 아니라 안전장치다
- 다음에는: 저장소를 공개로 바꾸거나 Pro를 쓰게 되면 ruleset으로 옮긴다

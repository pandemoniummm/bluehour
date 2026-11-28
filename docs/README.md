# BLUE HOUR 기획 문서

> 2085년, 관리 AI가 봉쇄한 대학 건물에 들어가 갇힌 교수를 해 뜨기 전에 데리고 나오는 1인칭 탈출 게임.

이 폴더가 기획과 설계의 원본이다. 설정을 바꾸면 여기를 고치고, 코드와 함께 PR로 올린다.

## 게임 기획 (`game/`)

이야기, 등장인물, 층 구성, 대사. 설정이 바뀔 때만 고친다.

| 파일 | 내용 |
| --- | --- |
| [world.md](game/world.md) | 세계관, 사건의 진실, 창명 그룹과 조직 관계 |
| [timeline.md](game/timeline.md) | 그날 밤 시간표, 소독 절차 |
| [characters.md](game/characters.md) | 주인공 3인, 최 교수, 팀장 |
| [ai.md](game/ai.md) | ARGOS / Hesper / PROTO, 로봇 |
| [stage.md](game/stage.md) | 층 구성 (1층 로비, 8층, 3층, 지하) |
| [story.md](game/story.md) | 진행, 단서, 보스, 엔딩과 에필로그, 복선 정리 |
| [script.md](game/script.md) | 모든 대사와 단서 문구 (ID, PROTO 버전, 음성 여부) |
| [naming.md](game/naming.md) | 이름 목록과 표기 규칙 |
| [references.md](game/references.md) | 참고 작품과 가져온 요소 |

## 개발 (`dev/`)

무엇을 어떻게 만드는지. 개발하면서 계속 고친다.

| 파일 | 내용 |
| --- | --- |
| [scope.md](dev/scope.md) | 기본 목표, 추가 목표, 자습(+@) 항목, 시스템 연결, 일정 점검 기준 |
| [design.md](dev/design.md) | 설계: 한 프레임의 흐름, 원칙, 클래스 책임, 담당별 접점 |
| [study.md](dev/study.md) | 공부할 개념과 구현 기법, 수업 범위 점검 (샘플 코드 위치, 검색어) |
| [glossary.md](dev/glossary.md) | 코드에 나온 용어 한 줄 정리 (자바 문법, 게임 수학, 레이캐스팅, 게임 루프) |
| [wiki/](wiki/README.md) | 개발 교훈 (에러와 해결 기록) |

## 한눈에

- **장르:** 1인칭 탐색 호러, 로봇과의 전투, 퍼즐
- **플레이 시간 목표:** 한 판 15~25분
- **기술:** Java Swing, 레이캐스팅 1인칭 렌더링
- **제목의 의미:** 블루아워는 해 뜨기 직전 하늘이 파랗게 물드는 시간이다. 관리 AI 인격 Hesper(저녁별), 그룹 이름 창명(蒼明), 파란 눈의 로봇, "해가 뜨면 소독 절차 실행"이라는 시간제한이 모두 이 제목에서 나온다.

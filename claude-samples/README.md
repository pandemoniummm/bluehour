# claude-samples

Claude가 만든 참고용 예시 코드. 프로젝트 빌드(`app/`)에 포함되지 않는다.

- 그대로 복사하지 않는다. 읽고 이해한 뒤 `app/`에 직접 다시 짠다.
- 각 폴더는 파일 하나로 실행된다: `java 파일이름.java`

| 폴더 | 내용 |
| --- | --- |
| [map/](map/) | 맵 텍스트 → `Floor` → 2D 디버그 화면. 문 열기, 시드 기반 아이템 배치, 층 잠금 |
| [raycast/](raycast/) | 같은 `Floor`로 1인칭 화면. DDA, 단색 벽, 거리 음영, 키 상태 배열 이동, 벽 미끄러짐 충돌, 미니맵. map/과 같이 컴파일한다 (파일 안 주석 참고) |

DDA를 한 걸음씩 보는 브라우저 설명 페이지(지도 위 광선·줄눈 교차점, 1인칭 화면, 변수 값 표)는 안내 사이트로 옮겼다: [DDA 광선 실험실](https://pandemoniummm.github.io/bluehour/raycast.html). 원본은 `gh-pages` 브랜치의 `public/raycast.html`이다. 변수 이름은 `RaycastRenderer`와 같다.

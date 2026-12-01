# BLUE HOUR 안내 페이지 (gh-pages)

`bluehour` 레포의 GitHub Pages 브랜치다. `main`(게임)과 기록을 공유하지 않는 고아 브랜치라 합치지 않는다.

- 주소: https://pandemoniummm.github.io/bluehour/
- 만든 틀: [react-vite-boilerplate](https://github.com/pandemoniummm/react-vite-boilerplate) (React, TypeScript, Tailwind)
- `public/raycast.html`: 레이캐스팅 설명 페이지 (`main`의 `claude-samples/explainer/raycast-dda.html` 복사본, AI로 만든 설명 자료)
- 이 브랜치에 push하면 `.github/workflows/deploy.yml`이 빌드해서 Pages에 올린다

```bash
npm install
npm run dev     # 로컬 미리보기
npm run build   # dist/ 생성
```

import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// https://vite.dev/config/
export default defineConfig({
  // GitHub Pages 주소가 /bluehour/ 아래라서 파일 경로 앞에 붙인다
  base: '/bluehour/',
  plugins: [react(), tailwindcss()],
  resolve: { tsconfigPaths: true },
});

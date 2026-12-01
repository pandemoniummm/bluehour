import { createRoot } from 'react-dom/client';
import App from '@/App';
import './index.css';

// 새로고침해도 브라우저가 이전 스크롤 위치를 되살리지 않고 늘 정문(맨 위)부터 시작한다
history.scrollRestoration = 'manual';
window.scrollTo(0, 0);

// StrictMode는 쓰지 않는다. 켜면 개발 서버에서 3D 캔버스가 시작되지 않고
// 로딩 화면에 멈추는 것을 확인했다 (배포 빌드에는 StrictMode 영향이 없다).
createRoot(document.getElementById('root')!).render(<App />);

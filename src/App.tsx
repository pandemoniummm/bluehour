// 톤 시안을 확정하기 전 임시 화면
function App() {
  return (
    <main className="grid min-h-svh place-content-center gap-4 bg-[#0A1426] p-6 text-center text-[#EEF3F8]">
      <h1 className="font-serif text-4xl tracking-widest">BLUE HOUR</h1>
      <a
        className="rounded-full bg-[#9FD4E8] px-5 py-3 font-bold text-[#06223A]"
        href={`${import.meta.env.BASE_URL}raycast.html`}
      >
        레이캐스팅 원리 체험
      </a>
    </main>
  );
}

export default App;

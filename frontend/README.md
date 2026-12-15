# OfficeMate Frontend

React 19 + TypeScript + Vite. 실행 방법은 루트 [README](../README.md)를 봅니다.

## 폴더 구조

```
src/
  api/          axios 인스턴스(http-client.ts)와 도메인별 API 함수
  components/   재사용 컴포넌트. 컴포넌트마다 .tsx와 .css를 같은 이름으로 둔다
  pages/        라우트 단위 화면
  store/        전역 상태(zustand). 로그인 토큰은 useAuthStore
  styles/       tokens.css(디자인 토큰), global.css(전역 스타일)
```

## 규칙

- 색·간격·모서리 값은 `styles/tokens.css`의 CSS 변수만 쓴다. 토큰 이름은 Figma 변수와 맞춘다.
- API는 `/api`로 시작하는 상대 경로로 부른다. 개발 서버가 `VITE_API_PROXY_TARGET`(기본 `http://localhost:8080`)으로 넘긴다.
- `http-client.ts`가 요청마다 `Authorization: Bearer <토큰>`을 붙이고, 401 응답이면 로그아웃시킨다.
- 로그인이 필요한 화면은 `App.tsx`에서 `<PrivateRoute>` 아래에 둔다.

## 스크립트

| 명령             | 내용                              |
| ---------------- | --------------------------------- |
| `npm run dev`    | 개발 서버 (http://localhost:5173) |
| `npm run build`  | 타입 검사 후 빌드                 |
| `npm run lint`   | oxlint                            |
| `npm run format` | Prettier로 정리                   |

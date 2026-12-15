// 사이드바 메뉴와 라우트 목록. 화면을 추가하면 여기와 App.tsx에 한 줄씩 넣는다.
export interface NavItem {
  path: string
  label: string
  description: string
}

export const NAV_ITEMS: NavItem[] = [
  { path: '/', label: '홈', description: '오늘 할 일과 바로가기' },
  { path: '/leaves', label: '휴가', description: '휴가 신청, 내 신청 내역, 잔여 연차, 승인' },
  { path: '/meeting-rooms', label: '회의실', description: '빈 회의실 찾기와 예약' },
  { path: '/employees', label: '직원 찾기', description: '이름·부서로 직원 검색' },
  { path: '/regulations', label: '규정 문서', description: '사내 규정 문서 목록과 업로드' },
  { path: '/chat', label: 'AI 챗봇', description: '규정과 내 정보를 물어보는 챗봇' },
]

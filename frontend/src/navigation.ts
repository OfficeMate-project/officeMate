// 사이드바 메뉴와 라우트 목록. 화면을 추가하면 여기와 App.tsx에 한 줄씩 넣는다.
export interface NavItem {
  path: string
  label: string
  description: string
  // true면 ADMIN에게만 메뉴를 보여 준다. 라우트는 App.tsx에서 AdminRoute로 따로 막는다.
  adminOnly?: boolean
}

export const NAV_ITEMS: NavItem[] = [
  { path: '/', label: '홈', description: '오늘 할 일과 바로가기' },
  { path: '/notices', label: '공지사항', description: '회사 공지 목록' },
  { path: '/leaves', label: '휴가', description: '휴가 신청, 내 신청 내역, 잔여 연차, 승인' },
  { path: '/meeting-rooms', label: '회의실', description: '빈 회의실 찾기와 예약' },
  { path: '/employees', label: '직원 찾기', description: '이름·부서로 직원 검색' },
  { path: '/regulations', label: '규정 문서', description: '사내 규정 문서 목록과 업로드' },
  { path: '/chat', label: 'AI 챗봇', description: '규정과 내 정보를 물어보는 챗봇' },
  {
    path: '/admin/departments',
    label: '부서 관리',
    description: '부서 등록·수정·삭제와 부서장 지정',
    adminOnly: true,
  },
  {
    path: '/admin/notices',
    label: '공지 관리',
    description: '날짜별 공지 등록',
    adminOnly: true,
  },
]

export function visibleNavItems(isAdmin: boolean) {
  return NAV_ITEMS.filter((item) => !item.adminOnly || isAdmin)
}

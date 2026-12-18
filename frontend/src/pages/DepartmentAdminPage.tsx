import ComingSoonPage from './ComingSoonPage'
import { NAV_ITEMS } from '../navigation'

// TODO: 부서 관리(#72) 화면. 담당 브랜치에서 이 파일을 실제 화면으로 바꾼다.
export default function DepartmentAdminPage() {
  return <ComingSoonPage item={NAV_ITEMS.find((item) => item.path === '/admin/departments')!} />
}

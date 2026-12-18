import { Link } from 'react-router'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import { visibleNavItems } from '../navigation'
import { useAuthStore, useIsAdmin } from '../store/useAuthStore'
import './HomePage.css'

const ROLE_LABEL = { USER: '직원', ADMIN: '관리자' } as const

export default function HomePage() {
  const myInfo = useAuthStore((state) => state.myInfo)
  const isAdmin = useIsAdmin()

  const summary = [
    { label: '올해 연차', value: myInfo ? `${myInfo.annualLeave}일` : '-' },
    { label: '소속 부서', value: myInfo?.departmentName ?? '-' },
    { label: '권한', value: myInfo ? ROLE_LABEL[myInfo.role] : '-' },
  ]

  return (
    <>
      <PageHeader
        title={myInfo ? `${myInfo.name} 님, 안녕하세요` : '홈'}
        description="오늘 필요한 업무로 바로 이동하세요."
      />

      <div className="home-page__summary">
        {summary.map((item) => (
          <Card key={item.label}>
            <p className="home-page__summary-label">{item.label}</p>
            <p className="home-page__summary-value">{item.value}</p>
          </Card>
        ))}
      </div>

      <h2 className="home-page__section-title">바로가기</h2>
      <div className="home-page__shortcuts">
        {visibleNavItems(isAdmin)
          .filter((item) => item.path !== '/')
          .map((item) => (
            <Link key={item.path} to={item.path} className="home-page__shortcut">
              <span className="home-page__shortcut-title">{item.label}</span>
              <span className="home-page__shortcut-description">{item.description}</span>
            </Link>
          ))}
      </div>
    </>
  )
}

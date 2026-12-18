import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import type { NavItem } from '../navigation'

// 담당자가 화면을 만들기 전까지 메뉴 자리를 채운다. 화면을 만들면 pages/<Name>Page.tsx 내용을 실제 화면으로 바꾼다.
export default function ComingSoonPage({ item }: { item: NavItem }) {
  return (
    <>
      <PageHeader title={item.label} description={item.description} />
      <Card>화면 준비 중입니다.</Card>
    </>
  )
}

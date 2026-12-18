import ComingSoonPage from './ComingSoonPage'
import { NAV_ITEMS } from '../navigation'

// TODO: AI 챗봇(#76) 화면. 담당 브랜치에서 이 파일을 실제 화면으로 바꾼다.
export default function ChatPage() {
  return <ComingSoonPage item={NAV_ITEMS.find((item) => item.path === '/chat')!} />
}

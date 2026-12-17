import ComingSoonPage from './ComingSoonPage'
import { NAV_ITEMS } from '../navigation'

// TODO: 회의실(#74) 화면. 담당 브랜치에서 이 파일을 실제 화면으로 바꾼다.
export default function MeetingRoomPage() {
  return <ComingSoonPage item={NAV_ITEMS.find((item) => item.path === '/meeting-rooms')!} />
}

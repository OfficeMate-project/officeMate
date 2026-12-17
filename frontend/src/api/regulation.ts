import { http } from './http-client'

// 백엔드 RegulationCategory 상수 이름과 화면에 보일 이름
export const REGULATION_CATEGORIES = [
  { code: 'HR', label: '인사' },
  { code: 'ORGANIZATION', label: '조직' },
  { code: 'LEAVE', label: '휴가' },
  { code: 'MEETING_ROOM', label: '회의실' },
  { code: 'SECURITY_IT', label: '보안·IT' },
  { code: 'WELFARE', label: '복리후생' },
] as const

export type RegulationCategory = (typeof REGULATION_CATEGORIES)[number]['code']

export interface RegulationDocument {
  id: number
  fileName: string
  category: RegulationCategory
  categoryLabel: string
  uploadedAt: string
}

export interface RegulationSearchResult {
  documentId: number
  fileName: string
  category: RegulationCategory
  categoryLabel: string
  content: string
  score: number
}

export async function fetchRegulations() {
  const { data } = await http.get<RegulationDocument[]>('/regulations')
  return data
}

export async function uploadRegulation(file: File, category: RegulationCategory) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('category', category)
  // 기본 Content-Type이 JSON이면 axios가 FormData를 JSON으로 바꿔 보낸다.
  // multipart로 지정하면 본문을 그대로 두고, 브라우저가 boundary를 붙여 보낸다.
  const { data } = await http.post<RegulationDocument>('/regulations', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function deleteRegulation(id: number) {
  await http.delete(`/regulations/${id}`)
}

export async function searchRegulations(question: string, category?: RegulationCategory) {
  const { data } = await http.get<RegulationSearchResult[]>('/regulations/search', {
    params: { question, category },
  })
  return data
}

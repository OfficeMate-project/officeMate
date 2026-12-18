import { http } from './http-client'

// 4번 회의실 API 요청·응답 형식. 백엔드 DTO(officemate.reservation.dto)가 바뀌면 여기만 맞춘다.
export type MeetingRoomCode = 'A' | 'B' | 'C'
export type ReservationStatus = 'RESERVED' | 'CANCELED'

export interface MeetingRoom {
  code: MeetingRoomCode
  name: string
  capacity: number
}

export interface TimeSlot {
  reservationId: number
  startTime: string
  endTime: string
  userName: string
}

export interface RoomSchedule extends MeetingRoom {
  reservations: TimeSlot[]
}

export interface RoomStatus {
  date: string
  blockedByNotice: boolean
  rooms: RoomSchedule[]
}

export interface ReservationRequest {
  meetingRoom: MeetingRoomCode
  date: string
  startTime: string
  endTime: string
  attendees: number
  reason: string
}

export interface Reservation {
  id: number
  meetingRoom: MeetingRoomCode
  meetingRoomName: string
  date: string
  startTime: string
  endTime: string
  attendees: number
  reason: string
  status: ReservationStatus
  userId: number
  userName: string
}

export interface AvailableQuery {
  date: string
  startTime: string
  endTime: string
  attendees: number
}

export async function fetchMeetingRooms() {
  const { data } = await http.get<MeetingRoom[]>('/meeting-rooms')
  return data
}

export async function fetchRoomStatus(date: string) {
  const { data } = await http.get<RoomStatus>('/meeting-rooms/status', { params: { date } })
  return data
}

export async function fetchAvailableRooms(params: AvailableQuery) {
  const { data } = await http.get<MeetingRoom[]>('/meeting-rooms/available', { params })
  return data
}

export async function createReservation(request: ReservationRequest) {
  const { data } = await http.post<Reservation>('/reservations', request)
  return data
}

export async function updateReservation(id: number, request: ReservationRequest) {
  const { data } = await http.put<Reservation>(`/reservations/${id}`, request)
  return data
}

export async function fetchMyReservations() {
  const { data } = await http.get<Reservation[]>('/reservations/me')
  return data
}

export async function cancelReservation(id: number) {
  await http.delete(`/reservations/${id}`)
}

// 관리자 전용. date를 비우면 모든 날짜.
export async function fetchAllReservations(date?: string) {
  const { data } = await http.get<Reservation[]>('/admin/reservations', {
    params: date ? { date } : undefined,
  })
  return data
}

export async function cancelReservationByAdmin(id: number) {
  await http.delete(`/admin/reservations/${id}`)
}

import http from './http'
import type { ApiResponse } from './types'
import type { PageData } from './student'

export interface DormBuilding {
  id?: number
  code: string
  name: string
  gender?: string | null
  floors?: number
  manager?: string | null
  phone?: string | null
  version?: number
}

export interface DormRoom {
  id?: number
  buildingId?: number | null
  roomNo: string
  capacity: number
  status?: number
  buildingName?: string
  gender?: string | null
  occupied?: number
  version?: number
}

export interface DormAssignment {
  id?: number
  studentId?: number | null
  roomId?: number | null
  bedNo?: string | null
  checkInDate?: string | null
  status?: number
  studentNo?: string
  studentName?: string
  buildingId?: number
  buildingName?: string
  roomNo?: string
  version?: number
}

export async function fetchBuildings(params: {
  page: number
  size: number
  keyword?: string
}): Promise<PageData<DormBuilding>> {
  const response = await http.get<ApiResponse<PageData<DormBuilding>>>('/dorm/buildings', { params })
  return response.data.data
}

export async function fetchBuildingAll(): Promise<DormBuilding[]> {
  const response = await http.get<ApiResponse<DormBuilding[]>>('/dorm/buildings/all')
  return response.data.data
}

export async function createBuilding(payload: DormBuilding): Promise<void> {
  await http.post<ApiResponse<void>>('/dorm/buildings', payload)
}

export async function updateBuilding(id: number, payload: DormBuilding): Promise<void> {
  await http.put<ApiResponse<void>>(`/dorm/buildings/${id}`, payload)
}

export async function deleteBuilding(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/dorm/buildings/${id}`)
}

export async function fetchRooms(params: {
  page: number
  size: number
  keyword?: string
  buildingId?: number
}): Promise<PageData<DormRoom>> {
  const response = await http.get<ApiResponse<PageData<DormRoom>>>('/dorm/rooms', { params })
  return response.data.data
}

export async function fetchRoomOptions(params?: {
  keyword?: string
  buildingId?: number
}): Promise<DormRoom[]> {
  const response = await http.get<ApiResponse<DormRoom[]>>('/dorm/rooms/options', { params })
  return response.data.data
}

export async function createRoom(payload: DormRoom): Promise<void> {
  await http.post<ApiResponse<void>>('/dorm/rooms', payload)
}

export async function updateRoom(id: number, payload: DormRoom): Promise<void> {
  await http.put<ApiResponse<void>>(`/dorm/rooms/${id}`, payload)
}

export async function deleteRoom(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/dorm/rooms/${id}`)
}

export async function fetchAssignments(params: {
  page: number
  size: number
  keyword?: string
  buildingId?: number
}): Promise<PageData<DormAssignment>> {
  const response = await http.get<ApiResponse<PageData<DormAssignment>>>('/dorm/assignments', {
    params
  })
  return response.data.data
}

export async function createAssignment(payload: DormAssignment): Promise<void> {
  await http.post<ApiResponse<void>>('/dorm/assignments', payload)
}

export async function updateAssignment(id: number, payload: DormAssignment): Promise<void> {
  await http.put<ApiResponse<void>>(`/dorm/assignments/${id}`, payload)
}

export async function checkoutAssignment(id: number): Promise<void> {
  await http.post<ApiResponse<void>>(`/dorm/assignments/${id}/checkout`)
}

export async function deleteAssignment(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/dorm/assignments/${id}`)
}

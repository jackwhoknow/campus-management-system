import http from './http'
import type { ApiResponse } from './types'
import type { PageData } from './student'

export interface Teacher {
  id?: number
  teacherNo: string
  name: string
  gender?: string | null
  phone?: string | null
  email?: string | null
  deptId?: number | null
  title?: string | null
  degree?: string | null
  hireDate?: string | null
  status?: number
  deptName?: string
  version?: number
}

export interface TeacherQuery {
  page: number
  size: number
  keyword?: string
  deptId?: number
  title?: string
}

export async function fetchTeachers(params: TeacherQuery): Promise<PageData<Teacher>> {
  const response = await http.get<ApiResponse<PageData<Teacher>>>('/teachers', { params })
  return response.data.data
}

export async function fetchTeacherDetail(id: number): Promise<Teacher> {
  const response = await http.get<ApiResponse<Teacher>>(`/teachers/${id}`)
  return response.data.data
}

export async function createTeacher(payload: Teacher): Promise<void> {
  await http.post<ApiResponse<void>>('/teachers', payload)
}

export async function updateTeacher(id: number, payload: Teacher): Promise<void> {
  await http.put<ApiResponse<void>>(`/teachers/${id}`, payload)
}

export async function deleteTeacher(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/teachers/${id}`)
}

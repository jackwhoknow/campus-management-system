import http from './http'
import type { ApiResponse } from './types'

export interface PageData<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface Student {
  id?: number
  studentNo: string
  name: string
  gender?: string | null
  birthday?: string | null
  phone?: string | null
  email?: string | null
  deptId?: number | null
  majorId?: number | null
  classId?: number | null
  enrollYear?: number | null
  status?: number
  address?: string | null
  deptName?: string
  majorName?: string
  className?: string
  version?: number
}

export interface StudentQuery {
  page: number
  size: number
  keyword?: string
  deptId?: number
  majorId?: number
  classId?: number
}

export interface OrgDept {
  id: number
  code: string
  name: string
  dean: string | null
  phone: string | null
  sort: number
}

export interface OrgMajor {
  id: number
  code: string
  name: string
  deptId: number
  duration: number
  degree: string | null
  deptName?: string
}

export interface OrgClass {
  id: number
  name: string
  majorId: number
  gradeYear: number | null
  counselor: string | null
  sort: number
  majorName?: string
  deptName?: string
}

export async function fetchStudents(params: StudentQuery): Promise<PageData<Student>> {
  const response = await http.get<ApiResponse<PageData<Student>>>('/students', { params })
  return response.data.data
}

export async function fetchStudentDetail(id: number): Promise<Student> {
  const response = await http.get<ApiResponse<Student>>(`/students/${id}`)
  return response.data.data
}

export async function createStudent(payload: Student): Promise<void> {
  await http.post<ApiResponse<void>>('/students', payload)
}

export async function updateStudent(id: number, payload: Student): Promise<void> {
  await http.put<ApiResponse<void>>(`/students/${id}`, payload)
}

export async function deleteStudent(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/students/${id}`)
}

export async function fetchDepts(): Promise<OrgDept[]> {
  const response = await http.get<ApiResponse<OrgDept[]>>('/org/depts/all')
  return response.data.data
}

export async function fetchMajors(deptId?: number): Promise<OrgMajor[]> {
  const response = await http.get<ApiResponse<OrgMajor[]>>('/org/majors/all', {
    params: deptId ? { deptId } : undefined
  })
  return response.data.data
}

export async function fetchClasses(majorId?: number): Promise<OrgClass[]> {
  const response = await http.get<ApiResponse<OrgClass[]>>('/org/classes/all', {
    params: majorId ? { majorId } : undefined
  })
  return response.data.data
}

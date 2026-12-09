import http from './http'
import type { ApiResponse } from './types'
import type { PageData } from './student'

export interface Course {
  id?: number
  code: string
  name: string
  credit: number
  hours: number
  courseType?: string | null
  deptId?: number | null
  remark?: string | null
  deptName?: string
  version?: number
}

export interface CourseQuery {
  page: number
  size: number
  keyword?: string
  deptId?: number
  courseType?: string
}

export interface Offering {
  id?: number
  courseId?: number | null
  teacherId?: number | null
  semester: string
  classTime?: string | null
  location?: string | null
  capacity: number
  status?: number
  courseCode?: string
  courseName?: string
  credit?: number
  teacherName?: string
  selectedCount?: number
  version?: number
}

export interface OfferingQuery {
  page: number
  size: number
  keyword?: string
  semester?: string
  courseId?: number
  teacherId?: number
}

export interface Enrollment {
  id: number
  studentId: number
  studentNo: string
  studentName: string
  offeringId: number
  courseCode: string
  courseName: string
  semester: string
  teacherName: string
  credit: number | null
  score: number | null
  status: number
  createTime: string
}

export interface EnrollmentQuery {
  page: number
  size: number
  keyword?: string
  offeringId?: number
  semester?: string
}

export interface TeacherOption {
  id: number
  teacherNo: string
  name: string
  deptName?: string
}

export interface StudentOption {
  id: number
  studentNo: string
  name: string
}

export interface ScoreItem {
  id: number
  score: number
}

export async function fetchCourses(params: CourseQuery): Promise<PageData<Course>> {
  const response = await http.get<ApiResponse<PageData<Course>>>('/courses', { params })
  return response.data.data
}

export async function fetchCourseOptions(keyword?: string): Promise<Course[]> {
  const response = await http.get<ApiResponse<Course[]>>('/courses/options', {
    params: keyword ? { keyword } : undefined
  })
  return response.data.data
}

export async function createCourse(payload: Course): Promise<void> {
  await http.post<ApiResponse<void>>('/courses', payload)
}

export async function updateCourse(id: number, payload: Course): Promise<void> {
  await http.put<ApiResponse<void>>(`/courses/${id}`, payload)
}

export async function deleteCourse(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/courses/${id}`)
}

export async function fetchOfferings(params: OfferingQuery): Promise<PageData<Offering>> {
  const response = await http.get<ApiResponse<PageData<Offering>>>('/offerings', { params })
  return response.data.data
}

export async function fetchOfferingOptions(
  keyword?: string,
  semester?: string
): Promise<Offering[]> {
  const response = await http.get<ApiResponse<Offering[]>>('/offerings/options', {
    params: {
      keyword: keyword || undefined,
      semester: semester || undefined
    }
  })
  return response.data.data
}

export async function createOffering(payload: Offering): Promise<void> {
  await http.post<ApiResponse<void>>('/offerings', payload)
}

export async function updateOffering(id: number, payload: Offering): Promise<void> {
  await http.put<ApiResponse<void>>(`/offerings/${id}`, payload)
}

export async function updateOfferingStatus(id: number, status: number): Promise<void> {
  await http.put<ApiResponse<void>>(`/offerings/${id}/status`, null, { params: { status } })
}

export async function deleteOffering(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/offerings/${id}`)
}

export async function fetchEnrollments(params: EnrollmentQuery): Promise<PageData<Enrollment>> {
  const response = await http.get<ApiResponse<PageData<Enrollment>>>('/enrollments', { params })
  return response.data.data
}

export async function createEnrollment(payload: {
  studentId: number
  offeringId: number
}): Promise<void> {
  await http.post<ApiResponse<void>>('/enrollments', payload)
}

export async function deleteEnrollment(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/enrollments/${id}`)
}

export async function updateScores(items: ScoreItem[]): Promise<void> {
  await http.put<ApiResponse<void>>('/enrollments/scores', { items })
}

export async function fetchTranscript(
  studentId: number,
  semester?: string
): Promise<Enrollment[]> {
  const response = await http.get<ApiResponse<Enrollment[]>>('/enrollments/transcript', {
    params: { studentId, semester: semester || undefined }
  })
  return response.data.data
}

export async function fetchTeacherOptions(keyword?: string): Promise<TeacherOption[]> {
  const response = await http.get<ApiResponse<TeacherOption[]>>('/teachers/options', {
    params: keyword ? { keyword } : undefined
  })
  return response.data.data
}

export async function fetchStudentOptions(keyword?: string): Promise<StudentOption[]> {
  const response = await http.get<ApiResponse<StudentOption[]>>('/students/options', {
    params: keyword ? { keyword } : undefined
  })
  return response.data.data
}

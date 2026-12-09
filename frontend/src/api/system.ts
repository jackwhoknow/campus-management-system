import http from './http'
import type { ApiResponse, MenuItem } from './types'

export interface PageData<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface SysUser {
  id: number
  username: string
  realName: string | null
  phone: string | null
  email: string | null
  status: number
  createTime: string
  roleIds: number[]
  roleNames: string[]
}

export interface SysUserPayload {
  username?: string
  password?: string
  realName?: string
  phone?: string
  email?: string
  status?: number
  roleIds?: number[]
}

export interface SysRole {
  id: number
  code: string
  name: string
  remark: string | null
  menuIds?: number[]
}

export interface UserQuery {
  page: number
  size: number
  keyword?: string
}

export interface RoleQuery {
  page: number
  size: number
  keyword?: string
}

export async function fetchUsers(params: UserQuery): Promise<PageData<SysUser>> {
  const response = await http.get<ApiResponse<PageData<SysUser>>>('/system/users', { params })
  return response.data.data
}

export async function createUser(payload: SysUserPayload): Promise<void> {
  await http.post<ApiResponse<void>>('/system/users', payload)
}

export async function updateUser(id: number, payload: SysUserPayload): Promise<void> {
  await http.put<ApiResponse<void>>(`/system/users/${id}`, payload)
}

export async function deleteUser(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/system/users/${id}`)
}

export async function resetUserPassword(id: number, password = '123456'): Promise<void> {
  await http.post<ApiResponse<void>>(`/system/users/${id}/reset-password`, null, {
    params: { password }
  })
}

export async function fetchRoles(params: RoleQuery): Promise<PageData<SysRole>> {
  const response = await http.get<ApiResponse<PageData<SysRole>>>('/system/roles', { params })
  return response.data.data
}

export async function fetchAllRoles(): Promise<SysRole[]> {
  const response = await http.get<ApiResponse<SysRole[]>>('/system/roles/all')
  return response.data.data
}

export async function fetchRoleDetail(id: number): Promise<SysRole> {
  const response = await http.get<ApiResponse<SysRole>>(`/system/roles/${id}`)
  return response.data.data
}

export async function updateRoleMenus(id: number, menuIds: number[]): Promise<void> {
  await http.put<ApiResponse<void>>(`/system/roles/${id}`, { menuIds })
}

export async function fetchMenuTree(): Promise<MenuItem[]> {
  const response = await http.get<ApiResponse<MenuItem[]>>('/system/menus')
  return response.data.data
}

export async function updateMenu(id: number, payload: Partial<MenuItem>): Promise<void> {
  await http.put<ApiResponse<void>>(`/system/menus/${id}`, payload)
}

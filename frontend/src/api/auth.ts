import http from './http'
import type { ApiResponse, LoginResult } from './types'

export async function login(username: string, password: string): Promise<LoginResult> {
  const response = await http.post<ApiResponse<LoginResult>>('/auth/login', { username, password })
  return response.data.data
}

export async function fetchMe(): Promise<LoginResult> {
  const response = await http.get<ApiResponse<LoginResult>>('/auth/me')
  return response.data.data
}

export async function logout(): Promise<void> {
  await http.post<ApiResponse<void>>('/auth/logout')
}

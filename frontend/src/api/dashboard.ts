import http from './http'
import type { ApiResponse, DashboardStats } from './types'

export async function fetchDashboardStats(): Promise<DashboardStats> {
  const response = await http.get<ApiResponse<DashboardStats>>('/dashboard/stats')
  return response.data.data
}

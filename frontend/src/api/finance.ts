import http from './http'
import type { ApiResponse } from './types'
import type { PageData } from './student'

export interface Bill {
  id?: number
  studentId?: number | null
  semester: string
  feeType: string
  amount: number
  paidAmount?: number
  status?: number
  dueDate?: string | null
  studentNo?: string
  studentName?: string
  className?: string
  version?: number
}

export interface BillQuery {
  page: number
  size: number
  keyword?: string
  studentId?: number
  feeType?: string
  status?: number
  semester?: string
}

export async function fetchBills(params: BillQuery): Promise<PageData<Bill>> {
  const response = await http.get<ApiResponse<PageData<Bill>>>('/finance/bills', { params })
  return response.data.data
}

export async function createBill(payload: Bill): Promise<void> {
  await http.post<ApiResponse<void>>('/finance/bills', payload)
}

export async function updateBill(id: number, payload: Bill): Promise<void> {
  await http.put<ApiResponse<void>>(`/finance/bills/${id}`, payload)
}

export async function deleteBill(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/finance/bills/${id}`)
}

export async function payBill(id: number, amount: number): Promise<void> {
  await http.post<ApiResponse<void>>(`/finance/bills/${id}/payment`, null, {
    params: { amount }
  })
}

import axios, {
  type AxiosError,
  type AxiosResponse,
  type InternalAxiosRequestConfig
} from 'axios'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import type { ApiResponse } from './types'

const TOKEN_KEY = 'campus_token'
const REFRESH_KEY = 'campus_refresh_token'

interface RetryConfig extends InternalAxiosRequestConfig {
  _retried?: boolean
}

export function getToken(): string {
  const token = localStorage.getItem(TOKEN_KEY) || ''
  if (!token || token === 'undefined' || token === 'null') {
    if (token) localStorage.removeItem(TOKEN_KEY)
    return ''
  }
  return token
}

export function setToken(token?: string | null): void {
  if (!token || token === 'undefined' || token === 'null') {
    localStorage.removeItem(TOKEN_KEY)
    return
  }
  localStorage.setItem(TOKEN_KEY, token)
}

export function getRefreshToken(): string {
  const token = localStorage.getItem(REFRESH_KEY) || ''
  if (!token || token === 'undefined' || token === 'null') {
    if (token) localStorage.removeItem(REFRESH_KEY)
    return ''
  }
  return token
}

export function setRefreshToken(token?: string | null): void {
  if (!token || token === 'undefined' || token === 'null') {
    localStorage.removeItem(REFRESH_KEY)
    return
  }
  localStorage.setItem(REFRESH_KEY, token)
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem('campus_user')
}

function redirectToLogin(): void {
  clearToken()
  if (window.location.pathname !== '/login') {
    const redirect = encodeURIComponent(window.location.pathname + window.location.search)
    window.location.replace(`/login?redirect=${redirect}`)
  }
}

function isAuthUrl(url?: string): boolean {
  return Boolean(url && (url.includes('/auth/login') || url.includes('/auth/refresh')))
}

let refreshPromise: Promise<string | null> | null = null

function refreshAccessToken(): Promise<string | null> {
  if (refreshPromise) return refreshPromise
  const refreshToken = getRefreshToken()
  if (!refreshToken) return Promise.resolve(null)
  refreshPromise = axios
    .post<ApiResponse<{ token: string; refreshToken?: string }>>('/api/v1/auth/refresh', {
      refreshToken
    })
    .then((response) => {
      const body = response.data
      if (body.code !== 0 || !body.data?.token) {
        throw new Error(body.message || '刷新登录失败')
      }
      setToken(body.data.token)
      setRefreshToken(body.data.refreshToken)
      return body.data.token
    })
    .catch(() => {
      clearToken()
      return null
    })
    .finally(() => {
      refreshPromise = null
    })
  return refreshPromise
}

async function retryWithRefresh(config: RetryConfig): Promise<AxiosResponse> {
  if (config._retried) {
    throw new Error('登录已失效，请重新登录')
  }
  config._retried = true
  const token = await refreshAccessToken()
  if (!token) {
    redirectToLogin()
    throw new Error('登录已失效，请重新登录')
  }
  config.headers.Authorization = `Bearer ${token}`
  return http.request(config)
}

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  async (response: AxiosResponse<ApiResponse<unknown>>) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      if (body.code === 401 && !isAuthUrl(response.config.url)) {
        return retryWithRefresh(response.config as RetryConfig)
      }
      if (body.code === 401) {
        redirectToLogin()
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response
  },
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status
    const config = error.config as RetryConfig | undefined
    if (status === 401 && config && !isAuthUrl(config.url)) {
      try {
        return await retryWithRefresh(config)
      } catch {
        // fall through to error message
      }
    }
    if (status === 401) {
      redirectToLogin()
    }
    const message = error.response?.data?.message || error.message || '网络异常，请稍后重试'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default http

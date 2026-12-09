import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchMe, login as loginApi, logout as logoutApi } from '@/api/auth'
import { clearToken, getRefreshToken, getToken, setRefreshToken, setToken } from '@/api/http'
import type { LoginResult, MenuItem, UserInfo } from '@/api/types'

const USER_KEY = 'campus_user'

function readUser(): UserInfo | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as UserInfo) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(getToken())
  const user = ref<UserInfo | null>(readUser())
  const roles = ref<string[]>([])
  const perms = ref<string[]>([])
  const menus = ref<MenuItem[]>([])
  const loaded = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value || getRefreshToken()))
  const displayName = computed(() => user.value?.realName || user.value?.username || '用户')
  const isSuperAdmin = computed(() => roles.value.includes('SUPER_ADMIN'))

  function applyLoginResult(result: LoginResult): void {
    if (result.token) {
      token.value = result.token
      setToken(result.token)
    }
    if (result.refreshToken) {
      setRefreshToken(result.refreshToken)
    }
    user.value = result.user
    roles.value = result.roles || []
    perms.value = result.perms || []
    menus.value = result.menus || []
    loaded.value = true
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }

  async function login(username: string, password: string): Promise<void> {
    applyLoginResult(await loginApi(username, password))
  }

  async function ensureLoaded(): Promise<void> {
    if (!token.value || loaded.value) return
    applyLoginResult(await fetchMe())
  }

  function hasPerm(required?: string | string[]): boolean {
    if (!required || (Array.isArray(required) && required.length === 0)) return true
    if (isSuperAdmin.value) return true
    const list = Array.isArray(required) ? required : [required]
    return list.some((item) => perms.value.includes(item))
  }

  async function logout(): Promise<void> {
    try {
      if (token.value) await logoutApi()
    } catch {
      // 无状态 JWT：退出接口失败也要清理本地状态
    } finally {
      token.value = ''
      user.value = null
      roles.value = []
      perms.value = []
      menus.value = []
      loaded.value = false
      clearToken()
    }
  }

  return {
    token,
    user,
    roles,
    perms,
    menus,
    loaded,
    isLoggedIn,
    displayName,
    isSuperAdmin,
    login,
    ensureLoaded,
    hasPerm,
    logout
  }
})

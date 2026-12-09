import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import type { MenuItem } from '@/api/types'

const viewModules = import.meta.glob('../views/**/*.vue')
let dynamicRoutesAdded = false

function resolveView(component: string | null): RouteRecordRaw['component'] {
  if (!component) return () => import('@/views/Placeholder.vue')
  const key = `../views/${component}.vue`
  const loader = viewModules[key]
  return (loader as RouteRecordRaw['component']) || (() => import('@/views/Placeholder.vue'))
}

function flattenMenus(menus: MenuItem[]): MenuItem[] {
  const result: MenuItem[] = []
  const walk = (items: MenuItem[]) => {
    for (const item of items) {
      if (item.visible === 0) continue
      if (item.type === 1 && item.path) result.push(item)
      if (item.children?.length) walk(item.children)
    }
  }
  walk(menus)
  return result
}

export function addDynamicRoutes(menus: MenuItem[]): void {
  if (dynamicRoutesAdded) return
  for (const menu of flattenMenus(menus)) {
    if (menu.path === '/dashboard') continue
    const route = {
      path: menu.path as string,
      name: `menu-${menu.id}`,
      component: resolveView(menu.component),
      meta: { title: menu.name, icon: menu.icon, perm: menu.perms }
    } as RouteRecordRaw
    router.addRoute('Layout', route)
  }
  dynamicRoutesAdded = true
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页仪表盘' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.path === '/login') {
    return auth.isLoggedIn ? '/dashboard' : true
  }
  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  try {
    await auth.ensureLoaded()
    if (!dynamicRoutesAdded) {
      addDynamicRoutes(auth.menus)
      return to.fullPath
    }
  } catch {
    await auth.logout()
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  const title = to.meta.title ? `${String(to.meta.title)} - 校园管理系统` : '校园管理系统'
  document.title = title
})

export default router

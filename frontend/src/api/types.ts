export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

export interface MenuItem {
  id: number
  parentId: number
  name: string
  path: string | null
  component: string | null
  icon: string | null
  type: number
  perms: string | null
  sort: number
  visible: number
  children: MenuItem[]
}

export interface UserInfo {
  id: number
  username: string
  realName: string
}

export interface LoginResult {
  token?: string
  refreshToken?: string
  user: UserInfo
  roles: string[]
  perms: string[]
  menus: MenuItem[]
}

export interface NameValue {
  name: string
  cnt: number
}

export interface DashboardCards {
  students: number
  teachers: number
  courses: number
  offerings: number
  rooms: number
  occupiedBeds: number
  unpaidAmount: number
}

export interface DashboardStats {
  cards: DashboardCards
  deptStudents: NameValue[]
  billStatus: NameValue[]
}

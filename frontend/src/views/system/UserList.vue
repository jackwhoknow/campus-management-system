<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createUser,
  deleteUser,
  fetchAllRoles,
  fetchUsers,
  resetUserPassword,
  updateUser
} from '@/api/system'
import type { SysRole, SysUser, SysUserPayload } from '@/api/system'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const loading = ref(false)
const submitting = ref(false)
const list = ref<SysUser[]>([])
const total = ref(0)
const roles = ref<SysRole[]>([])

const assignableRoles = computed(() =>
  auth.isSuperAdmin ? roles.value : roles.value.filter((role) => role.code !== 'SUPER_ADMIN')
)

function canManageRow(row: SysUser): boolean {
  if (auth.isSuperAdmin) return true
  return row.id !== 1 && !(row.roleIds || []).includes(1)
}

const query = reactive({
  page: 1,
  size: 10,
  keyword: ''
})

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive<SysUserPayload>({
  username: '',
  password: '',
  realName: '',
  phone: '',
  email: '',
  status: 1,
  roleIds: []
})

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchUsers({ ...query })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadRoles(): Promise<void> {
  roles.value = await fetchAllRoles()
}

function resetQuery(): void {
  query.keyword = ''
  query.page = 1
  load()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    username: '',
    password: '',
    realName: '',
    phone: '',
    email: '',
    status: 1,
    roleIds: []
  })
  dialogVisible.value = true
}

function openEdit(row: SysUser): void {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    password: '',
    realName: row.realName || '',
    phone: row.phone || '',
    email: row.email || '',
    status: row.status,
    roleIds: [...(row.roleIds || [])]
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    try {
      if (editingId.value) {
        await updateUser(editingId.value, { ...form, password: undefined })
        ElMessage.success('用户已更新')
      } else {
        await createUser({ ...form })
        ElMessage.success('用户已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

function onStatusChange(row: SysUser, value: string | number | boolean): void {
  changeStatus(row, value)
}

async function changeStatus(row: SysUser, value: string | number | boolean): Promise<void> {
  try {
    await updateUser(row.id, {
      realName: row.realName || '',
      phone: row.phone || '',
      email: row.email || '',
      status: Number(value),
      roleIds: row.roleIds || []
    })
    ElMessage.success(value === 1 ? '用户已启用' : '用户已停用')
    await load()
  } catch {
    await load()
  }
}

async function handleResetPassword(row: SysUser): Promise<void> {
  await ElMessageBox.confirm(
    `确认将用户「${row.username}」的密码重置为 123456 吗？`,
    '重置密码',
    { type: 'warning' }
  )
  await resetUserPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}

async function handleDelete(row: SysUser): Promise<void> {
  await ElMessageBox.confirm(`确认删除用户「${row.username}」吗？`, '删除用户', {
    type: 'warning'
  })
  await deleteUser(row.id)
  ElMessage.success('用户已删除')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  await load()
}

onMounted(async () => {
  await Promise.all([load(), loadRoles()])
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>用户管理</h2>
        <p>维护系统登录账号、角色分配与启停状态</p>
      </div>
      <el-button v-perm="'system:user:add'" type="primary" :icon="Plus" @click="openCreate">
        新增用户
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="账号 / 姓名"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="username" label="登录账号" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="角色" min-width="180">
          <template #default="{ row }">
            <el-tag v-for="name in row.roleNames" :key="name" size="small" class="role-tag">
              {{ name }}
            </el-tag>
            <span v-if="!row.roleNames?.length" class="muted">未分配</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!auth.hasPerm('system:user:edit') || !canManageRow(row as SysUser)"
              @change="onStatusChange(row as SysUser, $event)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="canManageRow(row as SysUser)"
              v-perm="'system:user:edit'"
              link
              type="primary"
              @click="openEdit(row as SysUser)"
            >
              编辑
            </el-button>
            <el-button
              v-if="canManageRow(row as SysUser)"
              v-perm="'system:user:edit'"
              link
              type="primary"
              @click="handleResetPassword(row as SysUser)"
            >
              重置密码
            </el-button>
            <el-button
              v-if="canManageRow(row as SysUser)"
              v-perm="'system:user:delete'"
              link
              type="danger"
              @click="handleDelete(row as SysUser)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="query.page = 1; load()"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑用户' : '新增用户'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" :disabled="Boolean(editingId)" placeholder="登录账号" />
        </el-form-item>
        <el-form-item v-if="!editingId" label="初始密码">
          <el-input v-model="form.password" placeholder="留空默认 123456" show-password />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="手机号" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="邮箱" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple placeholder="选择角色" class="full-width">
            <el-option v-for="role in assignableRoles" :key="role.id" :label="role.name" :value="role.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.table-page {
  max-width: 1280px;
  margin: 0 auto;
}

.table-card {
  border-radius: 14px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.filter-input {
  width: 240px;
}

.role-tag {
  margin-right: 6px;
  margin-bottom: 4px;
}

.muted {
  color: var(--campus-muted);
  font-size: 13px;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.full-width {
  width: 100%;
}
</style>

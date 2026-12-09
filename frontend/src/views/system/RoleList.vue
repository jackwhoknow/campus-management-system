<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import {
  fetchMenuTree,
  fetchRoleDetail,
  fetchRoles,
  updateRoleMenus
} from '@/api/system'
import type { SysRole } from '@/api/system'
import type { MenuItem } from '@/api/types'

const loading = ref(false)
const saving = ref(false)
const list = ref<SysRole[]>([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 10,
  keyword: ''
})

const authVisible = ref(false)
const authRole = ref<SysRole | null>(null)
const menuTree = ref<MenuItem[]>([])
const treeRef = ref()
const parentMap = new Map<number, number>()

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchRoles({ ...query })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  query.keyword = ''
  query.page = 1
  load()
}

function indexParents(items: MenuItem[], parentId = 0): void {
  for (const item of items) {
    parentMap.set(item.id, parentId)
    if (item.children?.length) indexParents(item.children, item.id)
  }
}

async function loadMenuTree(): Promise<void> {
  if (menuTree.value.length) return
  menuTree.value = await fetchMenuTree()
  parentMap.clear()
  indexParents(menuTree.value)
}

async function openAuth(row: SysRole): Promise<void> {
  authRole.value = row
  try {
    await loadMenuTree()
    const detail = await fetchRoleDetail(row.id)
    authVisible.value = true
    await nextTick()
    treeRef.value?.setCheckedKeys(detail.menuIds || [])
  } catch {
    ElMessage.error('加载角色菜单失败')
  }
}

function withAncestors(keys: number[]): number[] {
  const result = new Set<number>(keys)
  for (const key of keys) {
    let parent = parentMap.get(key) ?? 0
    while (parent && !result.has(parent)) {
      result.add(parent)
      parent = parentMap.get(parent) ?? 0
    }
  }
  return [...result]
}

async function saveAuth(): Promise<void> {
  if (!authRole.value) return
  const keys = (treeRef.value?.getCheckedKeys(false) || []) as number[]
  saving.value = true
  try {
    await updateRoleMenus(authRole.value.id, withAncestors(keys))
    ElMessage.success('角色菜单授权已保存')
    authVisible.value = false
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>角色管理</h2>
        <p>维护角色信息，并为角色分配可访问的菜单与操作权限</p>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="角色名称 / 编码"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="code" label="角色编码" min-width="150" />
        <el-table-column prop="name" label="角色名称" min-width="140" />
        <el-table-column prop="remark" label="备注" min-width="220" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'system:role:edit'" link type="primary" @click="openAuth(row as SysRole)">
              菜单授权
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

    <el-dialog v-model="authVisible" :title="`菜单授权 - ${authRole?.name || ''}`" width="560px">
      <div class="tree-wrap">
        <el-tree
          ref="treeRef"
          :data="menuTree"
          node-key="id"
          show-checkbox
          check-strictly
          default-expand-all
          :props="{ label: 'name', children: 'children' }"
        >
          <template #default="{ data }">
            <span class="tree-node">
              {{ data.name }}
              <el-tag v-if="data.type === 2" size="small" type="info">按钮</el-tag>
            </span>
          </template>
        </el-tree>
      </div>
      <template #footer>
        <el-button @click="authVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAuth">保存授权</el-button>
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

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.tree-wrap {
  max-height: 460px;
  overflow: auto;
  padding: 6px 2px;
  border: 1px solid var(--campus-border);
  border-radius: 10px;
}

.tree-node {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>

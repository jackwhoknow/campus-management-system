<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import { fetchMenuTree, updateMenu } from '@/api/system'
import type { MenuItem } from '@/api/types'

const loading = ref(false)
const saving = ref(false)
const menuTree = ref<MenuItem[]>([])

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive<Partial<MenuItem>>({
  parentId: 0,
  name: '',
  type: 1,
  path: '',
  component: '',
  icon: '',
  perms: '',
  sort: 0,
  visible: 1
})

const rules = {
  name: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

const typeOptions = [
  { label: '目录', value: 0 },
  { label: '菜单', value: 1 },
  { label: '按钮', value: 2 }
]

const parentOptions = computed(() => {
  if (!editingId.value) return menuTree.value
  return removeSubtree(menuTree.value, editingId.value)
})

function removeSubtree(items: MenuItem[], id: number): MenuItem[] {
  const result: MenuItem[] = []
  for (const item of items) {
    if (item.id === id) continue
    result.push({
      ...item,
      children: item.children?.length ? removeSubtree(item.children, id) : []
    })
  }
  return result
}

function typeLabel(type?: number): string {
  if (type === 0) return '目录'
  if (type === 2) return '按钮'
  return '菜单'
}

function typeTag(type?: number): 'primary' | 'success' | 'info' {
  if (type === 0) return 'primary'
  if (type === 2) return 'info'
  return 'success'
}

async function load(): Promise<void> {
  loading.value = true
  try {
    menuTree.value = await fetchMenuTree()
  } finally {
    loading.value = false
  }
}

function openEdit(row: MenuItem): void {
  editingId.value = row.id
  Object.assign(form, {
    parentId: row.parentId,
    name: row.name,
    type: row.type,
    path: row.path || '',
    component: row.component || '',
    icon: row.icon || '',
    perms: row.perms || '',
    sort: row.sort,
    visible: row.visible
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value || !editingId.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    saving.value = true
    try {
      await updateMenu(editingId.value as number, {
        parentId: form.parentId == null ? 0 : form.parentId,
        name: form.name,
        type: form.type,
        path: form.path || '',
        component: form.component || '',
        icon: form.icon || '',
        perms: form.perms || '',
        sort: form.sort ?? 0,
        visible: form.visible ?? 1
      })
      ElMessage.success('菜单已更新')
      dialogVisible.value = false
      await load()
    } finally {
      saving.value = false
    }
  })
}

onMounted(load)
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>菜单管理</h2>
        <p>查看系统菜单树，维护菜单名称、路由、权限标识与显示状态</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table
        v-loading="loading"
        :data="menuTree"
        row-key="id"
        border
        default-expand-all
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="name" label="菜单名称" min-width="200" />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="typeTag(row.type)">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由地址" min-width="160" />
        <el-table-column prop="component" label="组件路径" min-width="160" />
        <el-table-column prop="perms" label="权限标识" min-width="180" />
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="可见" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.visible === 1 ? 'success' : 'info'">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'system:menu:edit'" link type="primary" @click="openEdit(row as MenuItem)">
              编辑
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="编辑菜单" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="上级菜单">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            node-key="id"
            check-strictly
            clearable
            default-expand-all
            :props="{ label: 'name', children: 'children' }"
            placeholder="留空表示顶级菜单"
            class="full-width"
          />
        </el-form-item>
        <el-form-item label="菜单名称" prop="name">
          <el-input v-model="form.name" placeholder="菜单名称" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio v-for="item in typeOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="路由地址">
          <el-input v-model="form.path" placeholder="例如 /system/users，按钮可留空" />
        </el-form-item>
        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="例如 system/UserList" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="Element Plus 图标名" />
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input v-model="form.perms" placeholder="例如 system:user:list" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="显示状态">
          <el-radio-group v-model="form.visible">
            <el-radio :value="1">显示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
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

.full-width {
  width: 100%;
}
</style>

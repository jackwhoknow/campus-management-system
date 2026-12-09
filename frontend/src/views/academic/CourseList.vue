<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createCourse,
  deleteCourse,
  fetchCourses,
  updateCourse
} from '@/api/academic'
import type { Course } from '@/api/academic'
import { fetchDepts } from '@/api/student'
import type { OrgDept } from '@/api/student'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Course[]>([])
const total = ref(0)
const deptOptions = ref<OrgDept[]>([])

const courseTypes = ['必修', '选修', '通识', '实践']

const query = reactive<{
  page: number
  size: number
  keyword: string
  deptId?: number
  courseType?: string
}>({
  page: 1,
  size: 10,
  keyword: '',
  deptId: undefined,
  courseType: undefined
})

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive<Course>({
  code: '',
  name: '',
  credit: 0,
  hours: 32,
  courseType: '必修',
  deptId: undefined,
  remark: ''
})

const rules = {
  code: [{ required: true, message: '请输入课程代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }]
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchCourses({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      deptId: query.deptId || undefined,
      courseType: query.courseType || undefined
    })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  query.keyword = ''
  query.deptId = undefined
  query.courseType = undefined
  query.page = 1
  load()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    code: '',
    name: '',
    credit: 0,
    hours: 32,
    courseType: '必修',
    deptId: undefined,
    remark: ''
  })
  dialogVisible.value = true
}

function openEdit(row: Course): void {
  editingId.value = row.id || null
  Object.assign(form, {
    code: row.code,
    name: row.name,
    credit: row.credit,
    hours: row.hours,
    courseType: row.courseType || '必修',
    deptId: row.deptId ?? undefined,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    const payload: Course = {
      code: form.code,
      name: form.name,
      credit: form.credit,
      hours: form.hours,
      courseType: form.courseType || null,
      deptId: form.deptId ?? null,
      remark: form.remark || null
    }
    try {
      if (editingId.value) {
        await updateCourse(editingId.value, payload)
        ElMessage.success('课程已更新')
      } else {
        await createCourse(payload)
        ElMessage.success('课程已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

async function handleDelete(row: Course): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(`确认删除课程「${row.name}」吗？`, '删除课程', {
    type: 'warning'
  })
  await deleteCourse(row.id)
  ElMessage.success('课程已删除')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  await load()
}

onMounted(async () => {
  deptOptions.value = await fetchDepts()
  await load()
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>课程管理</h2>
        <p>维护课程基础信息，支持按课程类型与开课院系筛选</p>
      </div>
      <el-button v-perm="'academic:course:add'" type="primary" :icon="Plus" @click="openCreate">
        新增课程
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="课程代码 / 名称"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-select v-model="query.courseType" placeholder="课程类型" clearable class="filter-select" @change="query.page = 1; load()">
          <el-option v-for="item in courseTypes" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="query.deptId" placeholder="开课院系" clearable class="filter-select" @change="query.page = 1; load()">
          <el-option v-for="item in deptOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="code" label="课程代码" width="120" />
        <el-table-column prop="name" label="课程名称" min-width="180" />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.courseType" size="small" :type="row.courseType === '必修' ? 'danger' : 'info'">
              {{ row.courseType }}
            </el-tag>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="credit" label="学分" width="80" align="center" />
        <el-table-column prop="hours" label="学时" width="80" align="center" />
        <el-table-column prop="deptName" label="开课院系" min-width="140" />
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'academic:course:edit'" link type="primary" @click="openEdit(row as Course)">
              编辑
            </el-button>
            <el-button v-perm="'academic:course:delete'" link type="danger" @click="handleDelete(row as Course)">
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
      :title="editingId ? '编辑课程' : '新增课程'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="课程代码" prop="code">
              <el-input v-model="form.code" placeholder="如 CS101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="name">
              <el-input v-model="form.name" placeholder="课程名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程类型">
              <el-select v-model="form.courseType" class="full-width">
                <el-option v-for="item in courseTypes" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开课院系">
              <el-select v-model="form.deptId" clearable placeholder="选择院系" class="full-width">
                <el-option v-for="item in deptOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学分">
              <el-input-number v-model="form.credit" :min="0" :max="20" :step="0.5" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学时">
              <el-input-number v-model="form.hours" :min="0" :max="300" :step="8" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注" />
            </el-form-item>
          </el-col>
        </el-row>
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
  width: 220px;
}

.filter-select {
  width: 160px;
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

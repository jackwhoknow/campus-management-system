<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createOffering,
  deleteOffering,
  fetchCourseOptions,
  fetchOfferings,
  fetchTeacherOptions,
  updateOffering,
  updateOfferingStatus
} from '@/api/academic'
import type { Course, Offering, TeacherOption } from '@/api/academic'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Offering[]>([])
const total = ref(0)
const courseOptions = ref<Course[]>([])
const teacherOptions = ref<TeacherOption[]>([])

const semesterOptions = ['2025-2026-1', '2025-2026-2', '2026-2027-1', '2026-2027-2']

const query = reactive<{
  page: number
  size: number
  keyword: string
  semester?: string
  courseId?: number
  teacherId?: number
}>({
  page: 1,
  size: 10,
  keyword: '',
  semester: undefined,
  courseId: undefined,
  teacherId: undefined
})

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive<Offering>({
  courseId: undefined,
  teacherId: undefined,
  semester: semesterOptions[2],
  classTime: '',
  location: '',
  capacity: 50,
  status: 1
})

const rules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  semester: [{ required: true, message: '请选择或填写学期', trigger: 'change' }]
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchOfferings({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      semester: query.semester || undefined,
      courseId: query.courseId || undefined,
      teacherId: query.teacherId || undefined
    })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  query.keyword = ''
  query.semester = undefined
  query.courseId = undefined
  query.teacherId = undefined
  query.page = 1
  load()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    courseId: undefined,
    teacherId: undefined,
    semester: semesterOptions[2],
    classTime: '',
    location: '',
    capacity: 50,
    status: 1
  })
  dialogVisible.value = true
}

function openEdit(row: Offering): void {
  editingId.value = row.id || null
  Object.assign(form, {
    courseId: row.courseId ?? undefined,
    teacherId: row.teacherId ?? undefined,
    semester: row.semester,
    classTime: row.classTime || '',
    location: row.location || '',
    capacity: row.capacity,
    status: row.status ?? 1
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    const payload: Offering = {
      courseId: form.courseId ?? null,
      teacherId: form.teacherId ?? null,
      semester: form.semester,
      classTime: form.classTime || null,
      location: form.location || null,
      capacity: form.capacity,
      status: form.status ?? 1
    }
    try {
      if (editingId.value) {
        await updateOffering(editingId.value, payload)
        ElMessage.success('开课信息已更新')
      } else {
        await createOffering(payload)
        ElMessage.success('开课已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

async function toggleStatus(row: Offering): Promise<void> {
  if (!row.id) return
  const closing = row.status === 1
  await ElMessageBox.confirm(
    `确认${closing ? '关闭' : '重新开放'}「${row.courseName}」的教学班吗？`,
    closing ? '关闭开课' : '开放开课',
    { type: 'warning' }
  )
  await updateOfferingStatus(row.id, closing ? 0 : 1)
  ElMessage.success(closing ? '教学班已关闭' : '教学班已开放')
  await load()
}

async function handleDelete(row: Offering): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(`确认删除「${row.courseName}」的教学班吗？`, '删除开课', {
    type: 'warning'
  })
  await deleteOffering(row.id)
  ElMessage.success('教学班已删除')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  await load()
}

function countType(row: Offering): 'success' | 'warning' | 'danger' {
  const selected = row.selectedCount || 0
  if (selected >= row.capacity) return 'danger'
  if (selected / row.capacity >= 0.8) return 'warning'
  return 'success'
}

onMounted(async () => {
  const [courses, teachers] = await Promise.all([
    fetchCourseOptions(),
    fetchTeacherOptions()
  ])
  courseOptions.value = courses
  teacherOptions.value = teachers
  await load()
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>开课管理</h2>
        <p>按学期、课程、教师维护教学班，支持关闭与重新开放</p>
      </div>
      <el-button v-perm="'academic:offering:add'" type="primary" :icon="Plus" @click="openCreate">
        新增开课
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
        <el-select v-model="query.semester" placeholder="学期" clearable class="filter-select" @change="query.page = 1; load()">
          <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="query.courseId" placeholder="课程" clearable filterable class="filter-select-wide" @change="query.page = 1; load()">
          <el-option
            v-for="item in courseOptions"
            :key="item.id"
            :label="`${item.code} ${item.name}`"
            :value="item.id as number"
          />
        </el-select>
        <el-select v-model="query.teacherId" placeholder="教师" clearable filterable class="filter-select" @change="query.page = 1; load()">
          <el-option v-for="item in teacherOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="courseCode" label="课程代码" width="110" />
        <el-table-column prop="courseName" label="课程名称" min-width="160" />
        <el-table-column prop="semester" label="学期" width="130" />
        <el-table-column prop="teacherName" label="任课教师" width="110" />
        <el-table-column prop="classTime" label="上课时间" min-width="130" />
        <el-table-column prop="location" label="上课地点" min-width="120" />
        <el-table-column label="选课人数" width="120" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="countType(row as Offering)">
              {{ row.selectedCount || 0 }} / {{ row.capacity }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '开放' : '已关闭' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'academic:offering:edit'" link type="primary" @click="openEdit(row as Offering)">
              编辑
            </el-button>
            <el-button v-perm="'academic:offering:edit'" link type="warning" @click="toggleStatus(row as Offering)">
              {{ row.status === 1 ? '关闭' : '开放' }}
            </el-button>
            <el-button v-perm="'academic:offering:delete'" link type="danger" @click="handleDelete(row as Offering)">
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
      :title="editingId ? '编辑开课' : '新增开课'"
      width="680px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="课程" prop="courseId">
              <el-select v-model="form.courseId" filterable placeholder="选择课程" class="full-width">
                <el-option
                  v-for="item in courseOptions"
                  :key="item.id"
                  :label="`${item.code} ${item.name}`"
                  :value="item.id as number"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="任课教师">
              <el-select v-model="form.teacherId" filterable clearable placeholder="选择教师" class="full-width">
                <el-option v-for="item in teacherOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select v-model="form.semester" filterable allow-create placeholder="选择或填写学期" class="full-width">
                <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="容量">
              <el-input-number v-model="form.capacity" :min="1" :max="500" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上课时间">
              <el-input v-model="form.classTime" placeholder="如 周一 1-2 节" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上课地点">
              <el-input v-model="form.location" placeholder="如 教1-101" />
            </el-form-item>
          </el-col>
          <el-col v-if="editingId" :span="24">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">开放</el-radio>
                <el-radio :value="0">关闭</el-radio>
              </el-radio-group>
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
  max-width: 1360px;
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
  width: 200px;
}

.filter-select {
  width: 150px;
}

.filter-select-wide {
  width: 200px;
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

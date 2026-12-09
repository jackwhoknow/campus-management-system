<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createEnrollment,
  deleteEnrollment,
  fetchEnrollments,
  fetchOfferingOptions,
  fetchStudentOptions
} from '@/api/academic'
import type { Enrollment, Offering, StudentOption } from '@/api/academic'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Enrollment[]>([])
const total = ref(0)
const offeringOptions = ref<Offering[]>([])
const studentOptions = ref<StudentOption[]>([])

const semesterOptions = ['2025-2026-1', '2025-2026-2', '2026-2027-1', '2026-2027-2']

const query = reactive<{
  page: number
  size: number
  keyword: string
  semester?: string
  offeringId?: number
}>({
  page: 1,
  size: 10,
  keyword: '',
  semester: undefined,
  offeringId: undefined
})

const selectedOffering = computed(() =>
  offeringOptions.value.find((item) => item.id === query.offeringId)
)

const dialogVisible = ref(false)
const dialogFormRef = ref()
const form = reactive<{ studentId?: number; offeringId?: number }>({
  studentId: undefined,
  offeringId: undefined
})

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  offeringId: [{ required: true, message: '请选择开课', trigger: 'change' }]
}

async function loadOfferings(): Promise<void> {
  offeringOptions.value = await fetchOfferingOptions(undefined, query.semester)
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchEnrollments({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      semester: query.semester || undefined,
      offeringId: query.offeringId || undefined
    })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function onSemesterChange(): Promise<void> {
  query.offeringId = undefined
  query.page = 1
  await loadOfferings()
  await load()
}

function resetQuery(): void {
  query.keyword = ''
  query.semester = undefined
  query.offeringId = undefined
  query.page = 1
  loadOfferings()
  load()
}

async function openCreate(): Promise<void> {
  form.studentId = undefined
  form.offeringId = query.offeringId
  if (!studentOptions.value.length) studentOptions.value = await fetchStudentOptions()
  if (!offeringOptions.value.length) await loadOfferings()
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!dialogFormRef.value) return
  await dialogFormRef.value.validate(async (valid: boolean) => {
    if (!valid || !form.studentId || !form.offeringId) return
    submitting.value = true
    try {
      await createEnrollment({ studentId: form.studentId, offeringId: form.offeringId })
      ElMessage.success('选课成功')
      dialogVisible.value = false
      await Promise.all([load(), loadOfferings()])
    } finally {
      submitting.value = false
    }
  })
}

async function handleDelete(row: Enrollment): Promise<void> {
  await ElMessageBox.confirm(
    `确认将「${row.studentName}」从「${row.courseName}」退选吗？`,
    '退选',
    { type: 'warning' }
  )
  await deleteEnrollment(row.id)
  ElMessage.success('已退选')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  await Promise.all([load(), loadOfferings()])
}

onMounted(async () => {
  const [students] = await Promise.all([fetchStudentOptions(), loadOfferings()])
  studentOptions.value = students
  await load()
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>选课管理</h2>
        <p>按开课查看选课名单，支持手工加选与退选</p>
      </div>
      <el-button v-perm="'academic:enrollment:add'" type="primary" :icon="Plus" @click="openCreate">
        手工加选
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="学号 / 姓名 / 课程"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-select v-model="query.semester" placeholder="学期" clearable class="filter-select" @change="onSemesterChange">
          <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="query.offeringId" placeholder="开课" clearable filterable class="filter-select-wide" @change="query.page = 1; load()">
          <el-option
            v-for="item in offeringOptions"
            :key="item.id"
            :label="`${item.courseName}（${item.semester}）`"
            :value="item.id as number"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-alert
        v-if="selectedOffering"
        class="count-alert"
        type="info"
        :closable="false"
        show-icon
        :title="`当前教学班已选 ${selectedOffering.selectedCount || 0} / ${selectedOffering.capacity} 人，剩余 ${Math.max(0, selectedOffering.capacity - (selectedOffering.selectedCount || 0))} 个名额`"
      />

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="studentName" label="姓名" width="100" />
        <el-table-column prop="courseCode" label="课程代码" width="110" />
        <el-table-column prop="courseName" label="课程名称" min-width="160" />
        <el-table-column prop="semester" label="学期" width="130" />
        <el-table-column prop="teacherName" label="任课教师" width="110" />
        <el-table-column label="成绩" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.score !== null">{{ row.score }}</span>
            <span v-else class="muted">未录入</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="选课时间" width="170" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'academic:enrollment:delete'" link type="danger" @click="handleDelete(row as Enrollment)">
              退选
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

    <el-dialog v-model="dialogVisible" title="手工加选" width="520px" destroy-on-close>
      <el-form ref="dialogFormRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="学生" prop="studentId">
          <el-select v-model="form.studentId" filterable clearable placeholder="选择学生" class="full-width">
            <el-option
              v-for="item in studentOptions"
              :key="item.id"
              :label="`${item.studentNo} ${item.name}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开课" prop="offeringId">
          <el-select v-model="form.offeringId" filterable clearable placeholder="选择开课" class="full-width">
            <el-option
              v-for="item in offeringOptions"
              :key="item.id"
              :label="`${item.courseName}（${item.semester}，${item.selectedCount || 0}/${item.capacity}）`"
              :value="item.id as number"
              :disabled="(item.selectedCount || 0) >= item.capacity"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确认加选</el-button>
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
  width: 150px;
}

.filter-select-wide {
  width: 220px;
}

.count-alert {
  margin-bottom: 14px;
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

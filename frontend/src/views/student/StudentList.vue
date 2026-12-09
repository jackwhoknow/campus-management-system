<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createStudent,
  deleteStudent,
  fetchClasses,
  fetchDepts,
  fetchMajors,
  fetchStudentDetail,
  fetchStudents,
  updateStudent
} from '@/api/student'
import type { OrgClass, OrgDept, OrgMajor, Student } from '@/api/student'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Student[]>([])
const total = ref(0)

const query = reactive<{
  page: number
  size: number
  keyword: string
  deptId?: number
  majorId?: number
  classId?: number
}>({
  page: 1,
  size: 10,
  keyword: '',
  deptId: undefined,
  majorId: undefined,
  classId: undefined
})

const deptOptions = ref<OrgDept[]>([])
const filterMajorOptions = ref<OrgMajor[]>([])
const filterClassOptions = ref<OrgClass[]>([])

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const formMajorOptions = ref<OrgMajor[]>([])
const formClassOptions = ref<OrgClass[]>([])
const form = reactive<Student>({
  studentNo: '',
  name: '',
  gender: '男',
  birthday: '',
  phone: '',
  email: '',
  deptId: undefined,
  majorId: undefined,
  classId: undefined,
  enrollYear: new Date().getFullYear(),
  status: 1,
  address: ''
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<Student | null>(null)

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchStudents({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      deptId: query.deptId || undefined,
      majorId: query.majorId || undefined,
      classId: query.classId || undefined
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
  query.majorId = undefined
  query.classId = undefined
  filterMajorOptions.value = []
  filterClassOptions.value = []
  query.page = 1
  load()
}

async function onDeptChange(deptId?: number): Promise<void> {
  query.majorId = undefined
  query.classId = undefined
  filterMajorOptions.value = []
  filterClassOptions.value = []
  if (deptId) filterMajorOptions.value = await fetchMajors(deptId)
  query.page = 1
  load()
}

async function onMajorChange(majorId?: number): Promise<void> {
  query.classId = undefined
  filterClassOptions.value = []
  if (majorId) filterClassOptions.value = await fetchClasses(majorId)
  query.page = 1
  load()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    studentNo: '',
    name: '',
    gender: '男',
    birthday: '',
    phone: '',
    email: '',
    deptId: undefined,
    majorId: undefined,
    classId: undefined,
    enrollYear: new Date().getFullYear(),
    status: 1,
    address: ''
  })
  formMajorOptions.value = []
  formClassOptions.value = []
  dialogVisible.value = true
}

async function openEdit(row: Student): Promise<void> {
  editingId.value = row.id || null
  Object.assign(form, {
    studentNo: row.studentNo,
    name: row.name,
    gender: row.gender || '男',
    birthday: row.birthday || '',
    phone: row.phone || '',
    email: row.email || '',
    deptId: row.deptId ?? undefined,
    majorId: row.majorId ?? undefined,
    classId: row.classId ?? undefined,
    enrollYear: row.enrollYear ?? undefined,
    status: row.status ?? 1,
    address: row.address || ''
  })
  formMajorOptions.value = form.deptId ? await fetchMajors(form.deptId) : []
  formClassOptions.value = form.majorId ? await fetchClasses(form.majorId) : []
  dialogVisible.value = true
}

async function onFormDeptChange(deptId?: number): Promise<void> {
  form.majorId = undefined
  form.classId = undefined
  formMajorOptions.value = []
  formClassOptions.value = []
  if (deptId) formMajorOptions.value = await fetchMajors(deptId)
}

async function onFormMajorChange(majorId?: number): Promise<void> {
  form.classId = undefined
  formClassOptions.value = []
  if (majorId) formClassOptions.value = await fetchClasses(majorId)
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    const payload: Student = {
      studentNo: form.studentNo,
      name: form.name,
      gender: form.gender || null,
      birthday: form.birthday || null,
      phone: form.phone || null,
      email: form.email || null,
      deptId: form.deptId ?? null,
      majorId: form.majorId ?? null,
      classId: form.classId ?? null,
      enrollYear: form.enrollYear ?? null,
      status: form.status ?? 1,
      address: form.address || null
    }
    try {
      if (editingId.value) {
        await updateStudent(editingId.value, payload)
        ElMessage.success('学生信息已更新')
      } else {
        await createStudent(payload)
        ElMessage.success('学生已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

async function openDetail(row: Student): Promise<void> {
  if (!row.id) return
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchStudentDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(row: Student): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(`确认删除学生「${row.name}」的档案吗？`, '删除学生', {
    type: 'warning'
  })
  await deleteStudent(row.id)
  ElMessage.success('学生档案已删除')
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
        <h2>学生档案</h2>
        <p>按院系、专业、班级筛选学生，维护学生基本信息</p>
      </div>
      <el-button v-perm="'student:student:add'" type="primary" :icon="Plus" @click="openCreate">
        新增学生
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="学号 / 姓名"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-select
          v-model="query.deptId"
          placeholder="院系"
          clearable
          class="filter-select"
          @change="onDeptChange"
        >
          <el-option v-for="item in deptOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select
          v-model="query.majorId"
          placeholder="专业"
          clearable
          class="filter-select"
          @change="onMajorChange"
        >
          <el-option
            v-for="item in filterMajorOptions"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          />
        </el-select>
        <el-select v-model="query.classId" placeholder="班级" clearable class="filter-select" @change="query.page = 1; load()">
          <el-option
            v-for="item in filterClassOptions"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="80" align="center" />
        <el-table-column prop="deptName" label="院系" min-width="140" />
        <el-table-column prop="majorName" label="专业" min-width="150" />
        <el-table-column prop="className" label="班级" min-width="120" />
        <el-table-column prop="enrollYear" label="入学年份" width="100" align="center" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '在读' : '离校' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row as Student)">详情</el-button>
            <el-button v-perm="'student:student:edit'" link type="primary" @click="openEdit(row as Student)">
              编辑
            </el-button>
            <el-button v-perm="'student:student:delete'" link type="danger" @click="handleDelete(row as Student)">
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
      :title="editingId ? '编辑学生' : '新增学生'"
      width="720px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="学号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-select v-model="form.gender" class="full-width">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出生日期">
              <el-date-picker
                v-model="form.birthday"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="院系">
              <el-select
                v-model="form.deptId"
                clearable
                placeholder="选择院系"
                class="full-width"
                @change="onFormDeptChange"
              >
                <el-option
                  v-for="item in deptOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="专业">
              <el-select
                v-model="form.majorId"
                clearable
                placeholder="选择专业"
                class="full-width"
                @change="onFormMajorChange"
              >
                <el-option
                  v-for="item in formMajorOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班级">
              <el-select v-model="form.classId" clearable placeholder="选择班级" class="full-width">
                <el-option
                  v-for="item in formClassOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入学年份">
              <el-input-number v-model="form.enrollYear" :min="2000" :max="2100" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号">
              <el-input v-model="form.phone" placeholder="手机号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="邮箱">
              <el-input v-model="form.email" placeholder="邮箱" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">在读</el-radio>
                <el-radio :value="2">离校</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="地址">
              <el-input v-model="form.address" placeholder="家庭地址" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="学生详情" size="460px">
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail" :column="1" border>
          <el-descriptions-item label="学号">{{ detail.studentNo }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ detail.gender || '-' }}</el-descriptions-item>
          <el-descriptions-item label="出生日期">{{ detail.birthday || '-' }}</el-descriptions-item>
          <el-descriptions-item label="院系">{{ detail.deptName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="专业">{{ detail.majorName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="班级">{{ detail.className || '-' }}</el-descriptions-item>
          <el-descriptions-item label="入学年份">{{ detail.enrollYear ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detail.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="detail.status === 1 ? 'success' : 'info'">
              {{ detail.status === 1 ? '在读' : '离校' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="地址">{{ detail.address || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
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
  width: 200px;
}

.filter-select {
  width: 150px;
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

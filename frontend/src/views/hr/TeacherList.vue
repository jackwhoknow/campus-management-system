<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createTeacher,
  deleteTeacher,
  fetchTeacherDetail,
  fetchTeachers,
  updateTeacher
} from '@/api/hr'
import type { Teacher } from '@/api/hr'
import { fetchDepts } from '@/api/student'
import type { OrgDept } from '@/api/student'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Teacher[]>([])
const total = ref(0)
const deptOptions = ref<OrgDept[]>([])

const titleOptions = ['教授', '副教授', '讲师', '助教']
const degreeOptions = ['博士', '硕士', '学士']

const query = reactive<{
  page: number
  size: number
  keyword: string
  deptId?: number
  title?: string
}>({
  page: 1,
  size: 10,
  keyword: '',
  deptId: undefined,
  title: undefined
})

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive({
  teacherNo: '',
  name: '',
  gender: '男',
  phone: '',
  email: '',
  deptId: undefined as number | undefined,
  title: '讲师',
  degree: '硕士',
  hireDate: '',
  status: 1
})

const rules = {
  teacherNo: [{ required: true, message: '请输入教师工号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入教师姓名', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<Teacher | null>(null)

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchTeachers({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      deptId: query.deptId || undefined,
      title: query.title || undefined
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
  query.title = undefined
  query.page = 1
  load()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    teacherNo: '',
    name: '',
    gender: '男',
    phone: '',
    email: '',
    deptId: undefined,
    title: '讲师',
    degree: '硕士',
    hireDate: '',
    status: 1
  })
  dialogVisible.value = true
}

function openEdit(row: Teacher): void {
  editingId.value = row.id || null
  Object.assign(form, {
    teacherNo: row.teacherNo,
    name: row.name,
    gender: row.gender || '男',
    phone: row.phone || '',
    email: row.email || '',
    deptId: row.deptId ?? undefined,
    title: row.title || '讲师',
    degree: row.degree || '硕士',
    hireDate: row.hireDate || '',
    status: row.status ?? 1
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    const payload: Teacher = {
      teacherNo: form.teacherNo,
      name: form.name,
      gender: form.gender || null,
      phone: form.phone || null,
      email: form.email || null,
      deptId: form.deptId ?? null,
      title: form.title || null,
      degree: form.degree || null,
      hireDate: form.hireDate || null,
      status: form.status ?? 1
    }
    try {
      if (editingId.value) {
        await updateTeacher(editingId.value, payload)
        ElMessage.success('教师信息已更新')
      } else {
        await createTeacher(payload)
        ElMessage.success('教师已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

async function openDetail(row: Teacher): Promise<void> {
  if (!row.id) return
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchTeacherDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(row: Teacher): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(`确认删除教师「${row.name}」的档案吗？`, '删除教师', {
    type: 'warning'
  })
  await deleteTeacher(row.id)
  ElMessage.success('教师档案已删除')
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
        <h2>教师档案</h2>
        <p>按院系、职称筛选教师，维护教师基础信息</p>
      </div>
      <el-button v-perm="'hr:teacher:add'" type="primary" :icon="Plus" @click="openCreate">
        新增教师
      </el-button>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="工号 / 姓名"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-select
          v-model="query.deptId"
          placeholder="院系"
          clearable
          class="filter-select"
          @change="query.page = 1; load()"
        >
          <el-option v-for="item in deptOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select
          v-model="query.title"
          placeholder="职称"
          clearable
          class="filter-select"
          @change="query.page = 1; load()"
        >
          <el-option v-for="item in titleOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="teacherNo" label="工号" width="110" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="80" align="center" />
        <el-table-column prop="deptName" label="院系" min-width="140" />
        <el-table-column prop="title" label="职称" width="100" align="center" />
        <el-table-column prop="degree" label="学历" width="90" align="center" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="hireDate" label="入职日期" width="120" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '在职' : '离职' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row as Teacher)">详情</el-button>
            <el-button v-perm="'hr:teacher:edit'" link type="primary" @click="openEdit(row as Teacher)">
              编辑
            </el-button>
            <el-button v-perm="'hr:teacher:delete'" link type="danger" @click="handleDelete(row as Teacher)">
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
      :title="editingId ? '编辑教师' : '新增教师'"
      width="720px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="教师工号" prop="teacherNo">
              <el-input v-model="form.teacherNo" placeholder="如 T2007" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="教师姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio value="男">男</el-radio>
                <el-radio value="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属院系">
              <el-select v-model="form.deptId" clearable placeholder="选择院系" class="full-width">
                <el-option v-for="item in deptOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职称">
              <el-select v-model="form.title" clearable placeholder="选择职称" class="full-width">
                <el-option v-for="item in titleOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学历">
              <el-select v-model="form.degree" clearable placeholder="选择学历" class="full-width">
                <el-option v-for="item in degreeOptions" :key="item" :label="item" :value="item" />
              </el-select>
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
            <el-form-item label="入职日期">
              <el-date-picker
                v-model="form.hireDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="在职" inactive-text="离职" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="教师详情" size="420px">
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail" :column="1" border>
          <el-descriptions-item label="工号">{{ detail.teacherNo }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ detail.gender || '-' }}</el-descriptions-item>
          <el-descriptions-item label="院系">{{ detail.deptName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="职称">{{ detail.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="学历">{{ detail.degree || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detail.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="入职日期">{{ detail.hireDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            {{ detail.status === 1 ? '在职' : '离职' }}
          </el-descriptions-item>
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
  width: 220px;
}

.filter-select {
  width: 160px;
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

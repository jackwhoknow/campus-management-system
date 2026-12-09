<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  createBill,
  deleteBill,
  fetchBills,
  payBill,
  updateBill
} from '@/api/finance'
import type { Bill } from '@/api/finance'
import { fetchStudentOptions } from '@/api/academic'
import type { StudentOption } from '@/api/academic'

const loading = ref(false)
const submitting = ref(false)
const list = ref<Bill[]>([])
const total = ref(0)

const feeTypeOptions = ['学费', '住宿费', '教材费', '其他']
const semesterOptions = ['2025-2026-1', '2025-2026-2', '2026-2027-1', '2026-2027-2']
const statusOptions = [
  { label: '未缴', value: 1 },
  { label: '部分缴纳', value: 2 },
  { label: '已缴清', value: 3 }
]

const query = reactive<{
  page: number
  size: number
  keyword: string
  studentId?: number
  feeType?: string
  status?: number
  semester?: string
}>({
  page: 1,
  size: 10,
  keyword: '',
  studentId: undefined,
  feeType: undefined,
  status: undefined,
  semester: undefined
})

const studentOptions = ref<StudentOption[]>([])
const studentLoading = ref(false)

async function searchStudents(keyword: string): Promise<void> {
  studentLoading.value = true
  try {
    studentOptions.value = await fetchStudentOptions(keyword || undefined)
  } finally {
    studentLoading.value = false
  }
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchBills({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      studentId: query.studentId || undefined,
      feeType: query.feeType || undefined,
      status: query.status || undefined,
      semester: query.semester || undefined
    })
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  query.keyword = ''
  query.studentId = undefined
  query.feeType = undefined
  query.status = undefined
  query.semester = undefined
  query.page = 1
  load()
}

function formatMoney(value?: number | null): string {
  if (value === null || value === undefined) return '0.00'
  return Number(value).toFixed(2)
}

function statusLabel(status?: number): string {
  if (status === 2) return '部分缴纳'
  if (status === 3) return '已缴清'
  return '未缴'
}

function statusTagType(status?: number): 'danger' | 'warning' | 'success' {
  if (status === 2) return 'warning'
  if (status === 3) return 'success'
  return 'danger'
}

function remainingOf(row: Bill): number {
  return Number(row.amount || 0) - Number(row.paidAmount || 0)
}

/* ---------- 新增 / 编辑账单 ---------- */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive<Bill>({
  studentId: undefined,
  semester: semesterOptions[2],
  feeType: '学费',
  amount: 0,
  paidAmount: 0,
  dueDate: ''
})

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  semester: [{ required: true, message: '请输入学期', trigger: 'change' }],
  feeType: [{ required: true, message: '请选择费用类型', trigger: 'change' }]
}

const editingStudentLabel = computed(() => {
  const row = list.value.find((item) => item.id === editingId.value)
  if (!row) return ''
  return `${row.studentNo || ''} ${row.studentName || ''}`.trim()
})

function openCreate(): void {
  editingId.value = null
  Object.assign(form, {
    studentId: undefined,
    semester: semesterOptions[2],
    feeType: '学费',
    amount: 0,
    paidAmount: 0,
    dueDate: ''
  })
  dialogVisible.value = true
}

function openEdit(row: Bill): void {
  editingId.value = row.id || null
  Object.assign(form, {
    studentId: row.studentId ?? undefined,
    semester: row.semester,
    feeType: row.feeType,
    amount: Number(row.amount || 0),
    paidAmount: Number(row.paidAmount || 0),
    dueDate: row.dueDate || ''
  })
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    submitting.value = true
    const payload: Bill = {
      studentId: form.studentId ?? null,
      semester: form.semester,
      feeType: form.feeType,
      amount: form.amount,
      paidAmount: editingId.value ? form.paidAmount : 0,
      dueDate: form.dueDate || null
    }
    try {
      if (editingId.value) {
        await updateBill(editingId.value, payload)
        ElMessage.success('账单已更新')
      } else {
        await createBill(payload)
        ElMessage.success('账单已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
  })
}

async function handleDelete(row: Bill): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(
    `确认删除「${row.studentName || ''}」的${row.feeType}账单吗？`,
    '删除账单',
    { type: 'warning' }
  )
  await deleteBill(row.id)
  ElMessage.success('账单已删除')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  await load()
}

/* ---------- 登记缴费 ---------- */
const paymentVisible = ref(false)
const paymentSubmitting = ref(false)
const paymentBill = ref<Bill | null>(null)
const paymentAmount = ref<number | undefined>(undefined)

const paymentRemaining = computed(() => {
  if (!paymentBill.value) return 0
  return remainingOf(paymentBill.value)
})

function openPayment(row: Bill): void {
  paymentBill.value = row
  paymentAmount.value = Number(remainingOf(row).toFixed(2))
  paymentVisible.value = true
}

async function submitPayment(): Promise<void> {
  if (!paymentBill.value?.id) return
  if (!paymentAmount.value || paymentAmount.value <= 0) {
    ElMessage.warning('请输入大于 0 的缴费金额')
    return
  }
  paymentSubmitting.value = true
  try {
    await payBill(paymentBill.value.id, paymentAmount.value)
    ElMessage.success('缴费登记成功')
    paymentVisible.value = false
    await load()
  } finally {
    paymentSubmitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([searchStudents(''), load()])
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>学费账单</h2>
        <p>维护学生缴费账单，支持部分缴费与缴费登记</p>
      </div>
      <el-button v-perm="'finance:bill:add'" type="primary" :icon="Plus" @click="openCreate">
        新增账单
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
          v-model="query.studentId"
          placeholder="选择学生"
          clearable
          filterable
          remote
          :remote-method="searchStudents"
          :loading="studentLoading"
          class="filter-select-wide"
          @change="query.page = 1; load()"
        >
          <el-option
            v-for="item in studentOptions"
            :key="item.id"
            :label="`${item.studentNo} ${item.name}`"
            :value="item.id"
          />
        </el-select>
        <el-select
          v-model="query.feeType"
          placeholder="费用类型"
          clearable
          class="filter-select"
          @change="query.page = 1; load()"
        >
          <el-option v-for="item in feeTypeOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select
          v-model="query.status"
          placeholder="缴费状态"
          clearable
          class="filter-select"
          @change="query.page = 1; load()"
        >
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input
          v-model="query.semester"
          placeholder="学期，如 2026-2027-1"
          clearable
          class="filter-input"
          @keyup.enter="query.page = 1; load()"
        />
        <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="studentName" label="姓名" width="100" />
        <el-table-column prop="className" label="班级" min-width="120" />
        <el-table-column prop="semester" label="学期" width="120" align="center" />
        <el-table-column prop="feeType" label="费用类型" width="110" align="center" />
        <el-table-column label="应缴金额" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="已缴金额" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column label="未缴金额" width="120" align="right">
          <template #default="{ row }">
            <span :class="{ 'text-danger': remainingOf(row as Bill) > 0 }">
              {{ formatMoney(remainingOf(row as Bill)) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dueDate" label="截止日期" width="120" align="center" />
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 3"
              v-perm="'finance:bill:edit'"
              link
              type="success"
              @click="openPayment(row as Bill)"
            >
              缴费
            </el-button>
            <el-button v-perm="'finance:bill:edit'" link type="primary" @click="openEdit(row as Bill)">
              编辑
            </el-button>
            <el-button v-perm="'finance:bill:delete'" link type="danger" @click="handleDelete(row as Bill)">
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
      :title="editingId ? '编辑账单' : '新增账单'"
      width="600px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学生" prop="studentId">
              <el-input v-if="editingId" :model-value="editingStudentLabel" disabled />
              <el-select
                v-else
                v-model="form.studentId"
                filterable
                remote
                clearable
                :remote-method="searchStudents"
                :loading="studentLoading"
                placeholder="搜索学号 / 姓名"
                class="full-width"
              >
                <el-option
                  v-for="item in studentOptions"
                  :key="item.id"
                  :label="`${item.studentNo} ${item.name}`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select
                v-model="form.semester"
                filterable
                allow-create
                default-first-option
                placeholder="选择或输入学期"
                class="full-width"
              >
                <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="费用类型" prop="feeType">
              <el-select
                v-model="form.feeType"
                filterable
                allow-create
                default-first-option
                placeholder="选择或输入类型"
                class="full-width"
              >
                <el-option v-for="item in feeTypeOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="应缴金额">
              <el-input-number
                v-model="form.amount"
                :min="0"
                :precision="2"
                :step="100"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="截止日期">
              <el-date-picker
                v-model="form.dueDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                class="full-width"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          v-if="editingId"
          :title="`已缴金额 ${formatMoney(form.paidAmount)}，请勿将应缴金额调整至低于已缴金额`"
          type="info"
          :closable="false"
          show-icon
        />
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="paymentVisible" title="登记缴费" width="460px" destroy-on-close>
      <el-descriptions v-if="paymentBill" :column="1" border>
        <el-descriptions-item label="学生">
          {{ paymentBill.studentNo }} {{ paymentBill.studentName }}
        </el-descriptions-item>
        <el-descriptions-item label="费用类型">{{ paymentBill.feeType }}</el-descriptions-item>
        <el-descriptions-item label="应缴金额">{{ formatMoney(paymentBill.amount) }}</el-descriptions-item>
        <el-descriptions-item label="已缴金额">{{ formatMoney(paymentBill.paidAmount) }}</el-descriptions-item>
        <el-descriptions-item label="待缴金额">{{ formatMoney(paymentRemaining) }}</el-descriptions-item>
      </el-descriptions>
      <el-form label-width="90px" class="payment-form">
        <el-form-item label="本次缴费">
          <el-input-number
            v-model="paymentAmount"
            :min="0.01"
            :max="paymentRemaining"
            :precision="2"
            :step="100"
            class="full-width"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="paymentVisible = false">取消</el-button>
        <el-button type="primary" :loading="paymentSubmitting" @click="submitPayment">确认缴费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.table-page {
  max-width: 1400px;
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
  width: 140px;
}

.filter-select-wide {
  width: 190px;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.full-width {
  width: 100%;
}

.text-danger {
  color: var(--el-color-danger);
  font-weight: 600;
}

.payment-form {
  margin-top: 18px;
}
</style>

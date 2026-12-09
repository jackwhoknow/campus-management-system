<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import {
  checkoutAssignment,
  createAssignment,
  createBuilding,
  createRoom,
  deleteAssignment,
  deleteBuilding,
  deleteRoom,
  fetchAssignments,
  fetchBuildingAll,
  fetchBuildings,
  fetchRoomOptions,
  fetchRooms,
  updateAssignment,
  updateBuilding,
  updateRoom
} from '@/api/dorm'
import type { DormAssignment, DormBuilding, DormRoom } from '@/api/dorm'
import { fetchStudentOptions } from '@/api/academic'
import type { StudentOption } from '@/api/academic'

const activeTab = ref('building')

const buildingLoading = ref(false)
const buildingList = ref<DormBuilding[]>([])
const buildingTotal = ref(0)
const buildingAll = ref<DormBuilding[]>([])
const buildingOptionList = computed(() =>
  buildingAll.value.filter((item): item is DormBuilding & { id: number } => typeof item.id === 'number')
)
const buildingQuery = reactive({ page: 1, size: 10, keyword: '' })

const roomLoading = ref(false)
const roomList = ref<DormRoom[]>([])
const roomTotal = ref(0)
const roomQuery = reactive<{
  page: number
  size: number
  keyword: string
  buildingId?: number
}>({ page: 1, size: 10, keyword: '', buildingId: undefined })

const assignmentLoading = ref(false)
const assignmentList = ref<DormAssignment[]>([])
const assignmentTotal = ref(0)
const assignmentQuery = reactive<{
  page: number
  size: number
  keyword: string
  buildingId?: number
}>({ page: 1, size: 10, keyword: '', buildingId: undefined })

async function loadBuildings(): Promise<void> {
  buildingLoading.value = true
  try {
    const data = await fetchBuildings({
      page: buildingQuery.page,
      size: buildingQuery.size,
      keyword: buildingQuery.keyword || undefined
    })
    buildingList.value = data.records
    buildingTotal.value = data.total
  } finally {
    buildingLoading.value = false
  }
}

async function loadBuildingAll(): Promise<void> {
  buildingAll.value = await fetchBuildingAll()
}

async function loadRooms(): Promise<void> {
  roomLoading.value = true
  try {
    const data = await fetchRooms({
      page: roomQuery.page,
      size: roomQuery.size,
      keyword: roomQuery.keyword || undefined,
      buildingId: roomQuery.buildingId || undefined
    })
    roomList.value = data.records
    roomTotal.value = data.total
  } finally {
    roomLoading.value = false
  }
}

async function loadAssignments(): Promise<void> {
  assignmentLoading.value = true
  try {
    const data = await fetchAssignments({
      page: assignmentQuery.page,
      size: assignmentQuery.size,
      keyword: assignmentQuery.keyword || undefined,
      buildingId: assignmentQuery.buildingId || undefined
    })
    assignmentList.value = data.records
    assignmentTotal.value = data.total
  } finally {
    assignmentLoading.value = false
  }
}

/* ---------- 楼栋 ---------- */
const buildingDialogVisible = ref(false)
const buildingEditingId = ref<number | null>(null)
const buildingFormRef = ref()
const buildingForm = reactive<DormBuilding>({
  code: '',
  name: '',
  gender: '男',
  floors: 6,
  manager: '',
  phone: ''
})
const buildingRules = {
  code: [{ required: true, message: '请输入楼栋编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入楼栋名称', trigger: 'blur' }]
}

function openBuildingCreate(): void {
  buildingEditingId.value = null
  Object.assign(buildingForm, {
    code: '',
    name: '',
    gender: '男',
    floors: 6,
    manager: '',
    phone: ''
  })
  buildingDialogVisible.value = true
}

function openBuildingEdit(row: DormBuilding): void {
  buildingEditingId.value = row.id || null
  Object.assign(buildingForm, {
    code: row.code,
    name: row.name,
    gender: row.gender || '男',
    floors: row.floors ?? 6,
    manager: row.manager || '',
    phone: row.phone || ''
  })
  buildingDialogVisible.value = true
}

async function submitBuilding(): Promise<void> {
  if (!buildingFormRef.value) return
  await buildingFormRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    const payload: DormBuilding = {
      code: buildingForm.code,
      name: buildingForm.name,
      gender: buildingForm.gender || null,
      floors: buildingForm.floors ?? 1,
      manager: buildingForm.manager || null,
      phone: buildingForm.phone || null
    }
    if (buildingEditingId.value) {
      await updateBuilding(buildingEditingId.value, payload)
      ElMessage.success('楼栋已更新')
    } else {
      await createBuilding(payload)
      ElMessage.success('楼栋已创建')
    }
    buildingDialogVisible.value = false
    await Promise.all([loadBuildings(), loadBuildingAll()])
  })
}

async function handleBuildingDelete(row: DormBuilding): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(`确认删除楼栋「${row.name}」吗？`, '删除楼栋', { type: 'warning' })
  await deleteBuilding(row.id)
  ElMessage.success('楼栋已删除')
  if (buildingList.value.length === 1 && buildingQuery.page > 1) buildingQuery.page -= 1
  await Promise.all([loadBuildings(), loadBuildingAll()])
}

/* ---------- 房间 ---------- */
const roomDialogVisible = ref(false)
const roomEditingId = ref<number | null>(null)
const roomFormRef = ref()
const roomForm = reactive<DormRoom>({
  buildingId: undefined,
  roomNo: '',
  capacity: 4,
  status: 1
})
const roomRules = {
  buildingId: [{ required: true, message: '请选择楼栋', trigger: 'change' }],
  roomNo: [{ required: true, message: '请输入房间号', trigger: 'blur' }]
}

function openRoomCreate(): void {
  roomEditingId.value = null
  Object.assign(roomForm, {
    buildingId: roomQuery.buildingId ?? buildingAll.value[0]?.id,
    roomNo: '',
    capacity: 4,
    status: 1
  })
  roomDialogVisible.value = true
}

function openRoomEdit(row: DormRoom): void {
  roomEditingId.value = row.id || null
  Object.assign(roomForm, {
    buildingId: row.buildingId ?? undefined,
    roomNo: row.roomNo,
    capacity: row.capacity,
    status: row.status ?? 1
  })
  roomDialogVisible.value = true
}

async function submitRoom(): Promise<void> {
  if (!roomFormRef.value) return
  await roomFormRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    const payload: DormRoom = {
      buildingId: roomForm.buildingId ?? null,
      roomNo: roomForm.roomNo,
      capacity: roomForm.capacity,
      status: roomForm.status ?? 1
    }
    if (roomEditingId.value) {
      await updateRoom(roomEditingId.value, payload)
      ElMessage.success('房间已更新')
    } else {
      await createRoom(payload)
      ElMessage.success('房间已创建')
    }
    roomDialogVisible.value = false
    await loadRooms()
  })
}

async function handleRoomDelete(row: DormRoom): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(
    `确认删除「${row.buildingName || ''} ${row.roomNo}」房间吗？`,
    '删除房间',
    { type: 'warning' }
  )
  await deleteRoom(row.id)
  ElMessage.success('房间已删除')
  if (roomList.value.length === 1 && roomQuery.page > 1) roomQuery.page -= 1
  await loadRooms()
}

/* ---------- 住宿分配 ---------- */
const assignmentDialogVisible = ref(false)
const assignmentEditingId = ref<number | null>(null)
const assignmentFormRef = ref()
const assignmentForm = reactive<DormAssignment>({
  studentId: undefined,
  roomId: undefined,
  bedNo: '',
  checkInDate: new Date().toISOString().slice(0, 10),
  status: 1
})
const assignmentFormBuildingId = ref<number | undefined>(undefined)
const assignmentRoomOptions = ref<DormRoom[]>([])
const assignmentRoomOptionList = computed(() =>
  assignmentRoomOptions.value.filter(
    (item): item is DormRoom & { id: number } => typeof item.id === 'number'
  )
)
const studentOptions = ref<StudentOption[]>([])
const studentLoading = ref(false)
const editingStudentLabel = ref('')
const assignmentRules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  roomId: [{ required: true, message: '请选择房间', trigger: 'change' }]
}

const selectedRoomLabel = computed(() => {
  const room = assignmentRoomOptions.value.find((item) => item.id === assignmentForm.roomId)
  if (!room) return ''
  return `${room.buildingName || ''} ${room.roomNo}（${room.occupied ?? 0}/${room.capacity}）`
})

async function searchStudents(keyword: string): Promise<void> {
  studentLoading.value = true
  try {
    studentOptions.value = await fetchStudentOptions(keyword || undefined)
  } finally {
    studentLoading.value = false
  }
}

async function loadAssignmentRooms(buildingId?: number): Promise<void> {
  assignmentRoomOptions.value = buildingId
    ? await fetchRoomOptions({ buildingId })
    : await fetchRoomOptions()
}

async function onAssignmentBuildingChange(buildingId?: number): Promise<void> {
  assignmentForm.roomId = undefined
  await loadAssignmentRooms(buildingId)
}

async function openAssignmentCreate(): Promise<void> {
  assignmentEditingId.value = null
  editingStudentLabel.value = ''
  assignmentFormBuildingId.value = assignmentQuery.buildingId ?? buildingAll.value[0]?.id
  Object.assign(assignmentForm, {
    studentId: undefined,
    roomId: undefined,
    bedNo: '',
    checkInDate: new Date().toISOString().slice(0, 10),
    status: 1
  })
  await loadAssignmentRooms(assignmentFormBuildingId.value)
  if (studentOptions.value.length === 0) await searchStudents('')
  assignmentDialogVisible.value = true
}

async function openAssignmentEdit(row: DormAssignment): Promise<void> {
  assignmentEditingId.value = row.id || null
  editingStudentLabel.value = `${row.studentNo || ''} ${row.studentName || ''}`.trim()
  assignmentFormBuildingId.value = row.buildingId
  Object.assign(assignmentForm, {
    studentId: row.studentId ?? undefined,
    roomId: row.roomId ?? undefined,
    bedNo: row.bedNo || '',
    checkInDate: row.checkInDate || '',
    status: row.status ?? 1
  })
  await loadAssignmentRooms(row.buildingId)
  assignmentDialogVisible.value = true
}

async function submitAssignment(): Promise<void> {
  if (!assignmentFormRef.value) return
  await assignmentFormRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    const payload: DormAssignment = {
      studentId: assignmentForm.studentId ?? null,
      roomId: assignmentForm.roomId ?? null,
      bedNo: assignmentForm.bedNo || null,
      checkInDate: assignmentForm.checkInDate || null,
      status: assignmentForm.status ?? 1
    }
    if (assignmentEditingId.value) {
      await updateAssignment(assignmentEditingId.value, payload)
      ElMessage.success('住宿信息已更新')
    } else {
      await createAssignment(payload)
      ElMessage.success('住宿分配成功')
    }
    assignmentDialogVisible.value = false
    await Promise.all([loadAssignments(), loadRooms()])
  })
}

async function handleCheckout(row: DormAssignment): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(
    `确认为「${row.studentName || ''}」办理退宿吗？`,
    '退宿确认',
    { type: 'warning' }
  )
  await checkoutAssignment(row.id)
  ElMessage.success('已办理退宿')
  await Promise.all([loadAssignments(), loadRooms()])
}

async function handleAssignmentDelete(row: DormAssignment): Promise<void> {
  if (!row.id) return
  await ElMessageBox.confirm(
    `确认删除「${row.studentName || ''}」的住宿记录吗？`,
    '删除住宿记录',
    { type: 'warning' }
  )
  await deleteAssignment(row.id)
  ElMessage.success('住宿记录已删除')
  if (assignmentList.value.length === 1 && assignmentQuery.page > 1) assignmentQuery.page -= 1
  await Promise.all([loadAssignments(), loadRooms()])
}

onMounted(async () => {
  await Promise.all([loadBuildings(), loadBuildingAll(), loadRooms(), loadAssignments()])
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>宿舍管理</h2>
        <p>维护楼栋与房间，办理学生入住、调宿与退宿</p>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="楼栋管理" name="building">
          <div class="filter-bar">
            <el-input
              v-model="buildingQuery.keyword"
              placeholder="楼栋编号 / 名称"
              clearable
              class="filter-input"
              @keyup.enter="buildingQuery.page = 1; loadBuildings()"
            />
            <el-button type="primary" :icon="Search" @click="buildingQuery.page = 1; loadBuildings()">
              查询
            </el-button>
            <el-button :icon="Refresh" @click="buildingQuery.keyword = ''; buildingQuery.page = 1; loadBuildings()">
              重置
            </el-button>
            <el-button v-perm="'dorm:building:add'" type="primary" :icon="Plus" @click="openBuildingCreate">
              新增楼栋
            </el-button>
          </div>

          <el-table v-loading="buildingLoading" :data="buildingList" border stripe>
            <el-table-column prop="code" label="楼栋编号" width="120" />
            <el-table-column prop="name" label="楼栋名称" min-width="140" />
            <el-table-column prop="gender" label="入住性别" width="100" align="center" />
            <el-table-column prop="floors" label="楼层数" width="90" align="center" />
            <el-table-column prop="manager" label="宿管员" width="110" />
            <el-table-column prop="phone" label="联系电话" min-width="130" />
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button v-perm="'dorm:building:edit'" link type="primary" @click="openBuildingEdit(row as DormBuilding)">
                  编辑
                </el-button>
                <el-button v-perm="'dorm:building:delete'" link type="danger" @click="handleBuildingDelete(row as DormBuilding)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="buildingQuery.page"
              v-model:page-size="buildingQuery.size"
              :total="buildingTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadBuildings"
              @size-change="buildingQuery.page = 1; loadBuildings()"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="房间管理" name="room">
          <div class="filter-bar">
            <el-input
              v-model="roomQuery.keyword"
              placeholder="房间号 / 楼栋"
              clearable
              class="filter-input"
              @keyup.enter="roomQuery.page = 1; loadRooms()"
            />
            <el-select
              v-model="roomQuery.buildingId"
              placeholder="楼栋"
              clearable
              class="filter-select"
              @change="roomQuery.page = 1; loadRooms()"
            >
              <el-option v-for="item in buildingOptionList" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="roomQuery.page = 1; loadRooms()">查询</el-button>
            <el-button
              :icon="Refresh"
              @click="roomQuery.keyword = ''; roomQuery.buildingId = undefined; roomQuery.page = 1; loadRooms()"
            >
              重置
            </el-button>
            <el-button v-perm="'dorm:room:add'" type="primary" :icon="Plus" @click="openRoomCreate">
              新增房间
            </el-button>
          </div>

          <el-table v-loading="roomLoading" :data="roomList" border stripe>
            <el-table-column prop="buildingName" label="楼栋" min-width="130" />
            <el-table-column prop="roomNo" label="房间号" width="110" />
            <el-table-column prop="gender" label="入住性别" width="100" align="center" />
            <el-table-column prop="capacity" label="床位容量" width="100" align="center" />
            <el-table-column label="已住人数" width="100" align="center">
              <template #default="{ row }">
                <span :class="{ 'text-danger': (row.occupied ?? 0) >= row.capacity }">
                  {{ row.occupied ?? 0 }} / {{ row.capacity }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 1 ? '可用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button v-perm="'dorm:room:edit'" link type="primary" @click="openRoomEdit(row as DormRoom)">
                  编辑
                </el-button>
                <el-button v-perm="'dorm:room:delete'" link type="danger" @click="handleRoomDelete(row as DormRoom)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="roomQuery.page"
              v-model:page-size="roomQuery.size"
              :total="roomTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadRooms"
              @size-change="roomQuery.page = 1; loadRooms()"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="住宿分配" name="assignment">
          <div class="filter-bar">
            <el-input
              v-model="assignmentQuery.keyword"
              placeholder="学号 / 姓名 / 房间号"
              clearable
              class="filter-input"
              @keyup.enter="assignmentQuery.page = 1; loadAssignments()"
            />
            <el-select
              v-model="assignmentQuery.buildingId"
              placeholder="楼栋"
              clearable
              class="filter-select"
              @change="assignmentQuery.page = 1; loadAssignments()"
            >
              <el-option v-for="item in buildingOptionList" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="assignmentQuery.page = 1; loadAssignments()">
              查询
            </el-button>
            <el-button
              :icon="Refresh"
              @click="assignmentQuery.keyword = ''; assignmentQuery.buildingId = undefined; assignmentQuery.page = 1; loadAssignments()"
            >
              重置
            </el-button>
            <el-button v-perm="'dorm:assignment:add'" type="primary" :icon="Plus" @click="openAssignmentCreate">
              分配住宿
            </el-button>
          </div>

          <el-table v-loading="assignmentLoading" :data="assignmentList" border stripe>
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="studentName" label="姓名" width="100" />
            <el-table-column prop="buildingName" label="楼栋" min-width="120" />
            <el-table-column prop="roomNo" label="房间号" width="100" />
            <el-table-column prop="bedNo" label="床位号" width="90" align="center" />
            <el-table-column prop="checkInDate" label="入住日期" width="120" align="center" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 1 ? '在住' : '已退宿' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="220" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 1">
                  <el-button v-perm="'dorm:assignment:edit'" link type="primary" @click="openAssignmentEdit(row as DormAssignment)">
                    调宿
                  </el-button>
                  <el-button v-perm="'dorm:assignment:edit'" link type="warning" @click="handleCheckout(row as DormAssignment)">
                    退宿
                  </el-button>
                </template>
                <el-button v-perm="'dorm:assignment:delete'" link type="danger" @click="handleAssignmentDelete(row as DormAssignment)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="assignmentQuery.page"
              v-model:page-size="assignmentQuery.size"
              :total="assignmentTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadAssignments"
              @size-change="assignmentQuery.page = 1; loadAssignments()"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog
      v-model="buildingDialogVisible"
      :title="buildingEditingId ? '编辑楼栋' : '新增楼栋'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="buildingFormRef" :model="buildingForm" :rules="buildingRules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="楼栋编号" prop="code">
              <el-input v-model="buildingForm.code" placeholder="如 D3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼栋名称" prop="name">
              <el-input v-model="buildingForm.name" placeholder="如 3号楼" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入住性别">
              <el-select v-model="buildingForm.gender" class="full-width">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层数">
              <el-input-number v-model="buildingForm.floors" :min="1" :max="30" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="宿管员">
              <el-input v-model="buildingForm.manager" placeholder="宿管员姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话">
              <el-input v-model="buildingForm.phone" placeholder="联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="buildingDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitBuilding">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="roomDialogVisible"
      :title="roomEditingId ? '编辑房间' : '新增房间'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="roomFormRef" :model="roomForm" :rules="roomRules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="所属楼栋" prop="buildingId">
              <el-select v-model="roomForm.buildingId" placeholder="选择楼栋" class="full-width">
                <el-option v-for="item in buildingOptionList" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房间号" prop="roomNo">
              <el-input v-model="roomForm.roomNo" placeholder="如 301" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="床位容量">
              <el-input-number v-model="roomForm.capacity" :min="1" :max="10" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="roomForm.status" :active-value="1" :inactive-value="0" active-text="可用" inactive-text="停用" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="roomDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRoom">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="assignmentDialogVisible"
      :title="assignmentEditingId ? '调整住宿' : '分配住宿'"
      width="620px"
      destroy-on-close
    >
      <el-form ref="assignmentFormRef" :model="assignmentForm" :rules="assignmentRules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学生" prop="studentId">
              <el-input v-if="assignmentEditingId" :model-value="editingStudentLabel" disabled />
              <el-select
                v-else
                v-model="assignmentForm.studentId"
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
            <el-form-item label="楼栋">
              <el-select
                v-model="assignmentFormBuildingId"
                placeholder="选择楼栋"
                class="full-width"
                @change="onAssignmentBuildingChange"
              >
                <el-option v-for="item in buildingOptionList" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房间" prop="roomId">
              <el-select v-model="assignmentForm.roomId" placeholder="选择房间" filterable class="full-width">
                <el-option
                  v-for="item in assignmentRoomOptionList"
                  :key="item.id"
                  :label="`${item.roomNo}（${item.occupied ?? 0}/${item.capacity}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="床位号">
              <el-input v-model="assignmentForm.bedNo" placeholder="如 1（可留空）" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入住日期">
              <el-date-picker
                v-model="assignmentForm.checkInDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="assignmentForm.status" :active-value="1" :inactive-value="0" active-text="在住" inactive-text="退宿" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          v-if="selectedRoomLabel"
          :title="`当前房间：${selectedRoomLabel}`"
          type="info"
          :closable="false"
          show-icon
        />
      </el-form>
      <template #footer>
        <el-button @click="assignmentDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAssignment">保存</el-button>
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
</style>

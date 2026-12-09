<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import {
  fetchEnrollments,
  fetchOfferingOptions,
  fetchStudentOptions,
  fetchTranscript,
  updateScores
} from '@/api/academic'
import type { Enrollment, Offering, StudentOption } from '@/api/academic'

const semesterOptions = ['2025-2026-1', '2025-2026-2', '2026-2027-1', '2026-2027-2']

const activeTab = ref('entry')

const entrySemester = ref('2026-2027-1')
const entryOfferingId = ref<number | undefined>(undefined)
const offeringOptions = ref<Offering[]>([])
const roster = ref<Enrollment[]>([])
const rosterLoading = ref(false)
const saving = ref(false)
const scores = ref<Record<number, number | null | undefined>>({})

const selectedOffering = computed(() =>
  offeringOptions.value.find((item) => item.id === entryOfferingId.value)
)

const studentOptions = ref<StudentOption[]>([])
const transcriptStudentId = ref<number | undefined>(undefined)
const transcriptSemester = ref('')
const transcriptRows = ref<Enrollment[]>([])
const transcriptLoading = ref(false)
const transcriptLoaded = ref(false)

const transcriptSummary = computed(() => {
  const rows = transcriptRows.value
  const totalCredit = rows.reduce((sum, row) => sum + Number(row.credit || 0), 0)
  const scored = rows.filter((row) => row.score !== null)
  const average = scored.length
    ? scored.reduce((sum, row) => sum + Number(row.score), 0) / scored.length
    : 0
  const earnedCredit = rows
    .filter((row) => row.score !== null && Number(row.score) >= 60)
    .reduce((sum, row) => sum + Number(row.credit || 0), 0)
  return {
    courseCount: rows.length,
    totalCredit: totalCredit.toFixed(1),
    earnedCredit: earnedCredit.toFixed(1),
    average: average.toFixed(1)
  }
})

async function loadOfferingOptions(): Promise<void> {
  offeringOptions.value = await fetchOfferingOptions(undefined, entrySemester.value || undefined)
}

async function loadRoster(): Promise<void> {
  if (!entryOfferingId.value) {
    roster.value = []
    scores.value = {}
    return
  }
  rosterLoading.value = true
  try {
    const data = await fetchEnrollments({
      page: 1,
      size: 500,
      offeringId: entryOfferingId.value
    })
    roster.value = data.records
    const next: Record<number, number | null | undefined> = {}
    for (const row of data.records) {
      next[row.id] = row.score === null ? undefined : Number(row.score)
    }
    scores.value = next
  } finally {
    rosterLoading.value = false
  }
}

async function onEntrySemesterChange(): Promise<void> {
  entryOfferingId.value = undefined
  roster.value = []
  scores.value = {}
  await loadOfferingOptions()
}

async function saveScores(): Promise<void> {
  const items = roster.value
    .filter((row) => typeof scores.value[row.id] === 'number')
    .map((row) => ({ id: row.id, score: Number(scores.value[row.id]) }))
  if (!items.length) {
    ElMessage.warning('请先填写至少一名学生的成绩')
    return
  }
  saving.value = true
  try {
    await updateScores(items)
    ElMessage.success(`已保存 ${items.length} 条成绩`)
    await loadRoster()
  } finally {
    saving.value = false
  }
}

async function queryTranscript(): Promise<void> {
  if (!transcriptStudentId.value) {
    ElMessage.warning('请先选择学生')
    return
  }
  transcriptLoading.value = true
  try {
    transcriptRows.value = await fetchTranscript(
      transcriptStudentId.value,
      transcriptSemester.value || undefined
    )
    transcriptLoaded.value = true
  } finally {
    transcriptLoading.value = false
  }
}

function resultTag(row: Enrollment): { text: string; type: 'success' | 'danger' | 'info' } {
  if (row.score === null) return { text: '未录入', type: 'info' }
  return Number(row.score) >= 60
    ? { text: '通过', type: 'success' }
    : { text: '未通过', type: 'danger' }
}

onMounted(async () => {
  const [students] = await Promise.all([fetchStudentOptions(), loadOfferingOptions()])
  studentOptions.value = students
})
</script>

<template>
  <div class="table-page">
    <div class="page-heading">
      <div>
        <h2>成绩管理</h2>
        <p>按教学班批量录入成绩，或按学生查看跨学期成绩单</p>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="grade-tabs">
      <el-tab-pane label="成绩录入" name="entry">
        <el-card shadow="never" class="table-card">
          <div class="filter-bar">
            <el-select v-model="entrySemester" placeholder="学期" clearable class="filter-select" @change="onEntrySemesterChange">
              <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select
              v-model="entryOfferingId"
              placeholder="选择开课"
              clearable
              filterable
              class="filter-select-wide"
              @change="loadRoster"
            >
              <el-option
                v-for="item in offeringOptions"
                :key="item.id"
                :label="`${item.courseName}（${item.teacherName || '未安排教师'}，${item.selectedCount || 0}人）`"
                :value="item.id as number"
              />
            </el-select>
            <el-button :icon="Refresh" @click="loadRoster">刷新名单</el-button>
            <el-button
              v-perm="'academic:grade:edit'"
              type="primary"
              :loading="saving"
              :disabled="!roster.length"
              @click="saveScores"
            >
              保存成绩
            </el-button>
          </div>

          <el-alert
            v-if="selectedOffering"
            class="count-alert"
            type="info"
            :closable="false"
            show-icon
            :title="`${selectedOffering.courseName}｜${selectedOffering.semester}｜已选 ${selectedOffering.selectedCount || 0} / ${selectedOffering.capacity} 人｜成绩区间 0-100`"
          />

          <el-table v-loading="rosterLoading" :data="roster" border stripe>
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="studentName" label="姓名" width="110" />
            <el-table-column prop="courseName" label="课程" min-width="160" />
            <el-table-column prop="semester" label="学期" width="130" />
            <el-table-column label="成绩" width="160" align="center">
              <template #default="{ row }">
                <el-input-number
                  v-model="scores[row.id]"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  placeholder="0-100"
                  class="score-input"
                />
              </template>
            </el-table-column>
          </el-table>

          <el-empty v-if="!rosterLoading && !roster.length" description="请选择开课查看学生名单" :image-size="72" />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="学生成绩单" name="transcript">
        <el-card shadow="never" class="table-card">
          <div class="filter-bar">
            <el-select
              v-model="transcriptStudentId"
              placeholder="选择学生"
              clearable
              filterable
              class="filter-select-wide"
              @change="queryTranscript"
            >
              <el-option
                v-for="item in studentOptions"
                :key="item.id"
                :label="`${item.studentNo} ${item.name}`"
                :value="item.id"
              />
            </el-select>
            <el-select v-model="transcriptSemester" placeholder="全部学期" clearable class="filter-select" @change="queryTranscript">
              <el-option v-for="item in semesterOptions" :key="item" :label="item" :value="item" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="queryTranscript">查询成绩单</el-button>
          </div>

          <div v-if="transcriptLoaded" class="summary-grid">
            <div class="summary-card">
              <span>课程数</span>
              <strong>{{ transcriptSummary.courseCount }}</strong>
            </div>
            <div class="summary-card">
              <span>总学分</span>
              <strong>{{ transcriptSummary.totalCredit }}</strong>
            </div>
            <div class="summary-card">
              <span>已获学分</span>
              <strong>{{ transcriptSummary.earnedCredit }}</strong>
            </div>
            <div class="summary-card">
              <span>平均分</span>
              <strong>{{ transcriptSummary.average }}</strong>
            </div>
          </div>

          <el-table v-loading="transcriptLoading" :data="transcriptRows" border stripe>
            <el-table-column prop="semester" label="学期" width="130" />
            <el-table-column prop="courseCode" label="课程代码" width="110" />
            <el-table-column prop="courseName" label="课程名称" min-width="170" />
            <el-table-column prop="teacherName" label="任课教师" width="110" />
            <el-table-column prop="credit" label="学分" width="80" align="center" />
            <el-table-column label="成绩" width="90" align="center">
              <template #default="{ row }">
                <span v-if="row.score !== null">{{ row.score }}</span>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="resultTag(row as Enrollment).type">
                  {{ resultTag(row as Enrollment).text }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <el-empty
            v-if="transcriptLoaded && !transcriptRows.length"
            description="该学生暂无成绩记录"
            :image-size="72"
          />
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.table-page {
  max-width: 1280px;
  margin: 0 auto;
}

.grade-tabs {
  margin-top: 4px;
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

.filter-select {
  width: 150px;
}

.filter-select-wide {
  width: 240px;
}

.count-alert {
  margin-bottom: 14px;
}

.score-input {
  width: 110px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.summary-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 18px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  background: var(--el-fill-color-lighter);
}

.summary-card span {
  color: var(--campus-muted);
  font-size: 13px;
}

.summary-card strong {
  font-size: 22px;
  color: var(--el-text-color-primary);
}

.muted {
  color: var(--campus-muted);
  font-size: 13px;
}
</style>

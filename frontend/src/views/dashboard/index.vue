<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  Calendar,
  Collection,
  House,
  Money,
  Reading,
  Refresh,
  School,
  UserFilled
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import { fetchDashboardStats } from '@/api/dashboard'
import type { DashboardStats, NameValue } from '@/api/types'

const loading = ref(false)
const stats = ref<DashboardStats | null>(null)

const cards = computed(() => {
  const data = stats.value?.cards
  return [
    { label: '在读学生', value: data?.students ?? 0, icon: UserFilled, tone: 'blue' },
    { label: '在职教师', value: data?.teachers ?? 0, icon: School, tone: 'green' },
    { label: '课程总数', value: data?.courses ?? 0, icon: Collection, tone: 'purple' },
    { label: '本学期开课', value: data?.offerings ?? 0, icon: Calendar, tone: 'orange' }
  ]
})

const secondaryCards = computed(() => {
  const data = stats.value?.cards
  return [
    { label: '可用房间', value: data?.rooms ?? 0, icon: House },
    { label: '已住床位', value: data?.occupiedBeds ?? 0, icon: UserFilled },
    { label: '未缴金额', value: formatMoney(data?.unpaidAmount ?? 0), icon: Money }
  ]
})

function formatMoney(value: number): string {
  return `¥ ${Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })}`
}

function maxCount(list: NameValue[]): number {
  return Math.max(1, ...list.map((item) => item.cnt))
}

function widthOf(item: NameValue, list: NameValue[]): string {
  return `${Math.max(4, Math.round((item.cnt / maxCount(list)) * 100))}%`
}

async function load(): Promise<void> {
  loading.value = true
  try {
    stats.value = await fetchDashboardStats()
  } catch {
    ElMessage.error('仪表盘数据加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="dashboard-page">
    <div class="page-heading">
      <div>
        <h2>首页仪表盘</h2>
        <p>汇总学生、教学、宿舍与财务的实时数据</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新数据</el-button>
    </div>

    <div class="stat-grid">
      <div v-for="card in cards" :key="card.label" class="stat-card">
        <div class="stat-icon" :class="`tone-${card.tone}`">
          <el-icon :size="24"><component :is="card.icon" /></el-icon>
        </div>
        <div>
          <span class="stat-label">{{ card.label }}</span>
          <strong class="stat-value">{{ card.value }}</strong>
        </div>
      </div>
    </div>

    <div class="secondary-grid">
      <div v-for="card in secondaryCards" :key="card.label" class="secondary-card">
        <el-icon :size="20"><component :is="card.icon" /></el-icon>
        <span>{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
      </div>
    </div>

    <div class="chart-grid">
      <el-card shadow="never" class="chart-card">
        <template #header>
          <div class="card-title">
            <span>各院系在读学生</span>
            <el-icon><Reading /></el-icon>
          </div>
        </template>
        <div v-if="stats?.deptStudents?.length" class="bar-list">
          <div v-for="item in stats.deptStudents" :key="item.name" class="bar-row">
            <div class="bar-meta">
              <span>{{ item.name }}</span>
              <strong>{{ item.cnt }}</strong>
            </div>
            <div class="bar-track">
              <div class="bar-fill blue" :style="{ width: widthOf(item, stats.deptStudents) }" />
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无院系数据" :image-size="72" />
      </el-card>

      <el-card shadow="never" class="chart-card">
        <template #header>
          <div class="card-title">
            <span>账单缴纳状态</span>
            <el-icon><Money /></el-icon>
          </div>
        </template>
        <div v-if="stats?.billStatus?.length" class="bar-list">
          <div v-for="item in stats.billStatus" :key="item.name" class="bar-row">
            <div class="bar-meta">
              <span>{{ item.name }}</span>
              <strong>{{ item.cnt }}</strong>
            </div>
            <div class="bar-track">
              <div class="bar-fill green" :style="{ width: widthOf(item, stats.billStatus) }" />
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无账单数据" :image-size="72" />
      </el-card>
    </div>
  </div>
</template>

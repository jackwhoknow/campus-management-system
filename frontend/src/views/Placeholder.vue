<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => String(route.meta.title || '功能模块'))
</script>

<template>
  <el-card shadow="never" class="placeholder-card">
    <el-result icon="info" :title="title" sub-title="该模块页面将在后续批次交付，当前菜单与路由已接通。">
      <template #extra>
        <el-button type="primary" @click="$router.push('/dashboard')">返回仪表盘</el-button>
      </template>
    </el-result>
  </el-card>
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import * as ElementPlusIcons from '@element-plus/icons-vue'
import type { MenuItem } from '@/api/types'

const props = defineProps<{
  item: MenuItem
}>()

const iconMap = ElementPlusIcons as unknown as Record<string, Component>
const icon = computed(() => (props.item.icon ? iconMap[props.item.icon] : undefined))
const children = computed(() =>
  (props.item.children || []).filter((child) => child.visible !== 0 && child.type !== 2 && child.path)
)
const index = computed(() => props.item.path || `menu-${props.item.id}`)
</script>

<template>
  <el-sub-menu v-if="children.length" :index="index">
    <template #title>
      <el-icon v-if="icon"><component :is="icon" /></el-icon>
      <span>{{ item.name }}</span>
    </template>
    <SidebarItem v-for="child in children" :key="child.id" :item="child" />
  </el-sub-menu>
  <el-menu-item v-else-if="item.path" :index="item.path">
    <el-icon v-if="icon"><component :is="icon" /></el-icon>
    <template #title>{{ item.name }}</template>
  </el-menu-item>
</template>

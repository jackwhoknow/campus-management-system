<script setup lang="ts">
import { computed } from 'vue'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{
  perm?: string | string[]
}>()

const auth = useAuthStore()
const allowed = computed(() => auth.hasPerm(props.perm))
</script>

<template>
  <slot v-if="allowed" />
</template>

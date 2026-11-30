<script lang="ts" setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { IFrame } from '@/components/IFrame'

defineOptions({ name: 'IFrameView' })

const route = useRoute()
const src = computed(() => route.meta.iframeSrc || 'about:blank')
</script>

<template>
  <IFrame :src="src" />
</template>

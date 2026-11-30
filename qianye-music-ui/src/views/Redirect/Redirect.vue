<script lang="ts" setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

defineOptions({ name: 'Redirect' })

const route = useRoute()
const router = useRouter()

onMounted(() => {
  // 使用原始路由路径，保留目标地址里的编码字符。
  const target = route.path.slice('/redirect'.length)
  const path = /^\/(?!\/|redirect(?:\/|$))/.test(target) ? target : '/index'
  return router.replace({ path, query: route.query, hash: route.hash })
})
</script>

<template>
  <div />
</template>

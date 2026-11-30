<template>
  <ContentWrap v-loading="loading" :bodyStyle="{ padding: '0px' }" class="!mb-0">
    <IFrame v-if="src" :src="src" />
    <ElEmpty v-else-if="!loading" description="请在参数配置中设置 url.skywalking" />
  </ContentWrap>
</template>
<script lang="ts" setup>
import * as ConfigApi from '@/api/infra/config'

defineOptions({ name: 'InfraSkyWalking' })

const loading = ref(true) // 是否加载中
const src = ref('')

/** 初始化 */
onMounted(async () => {
  try {
    const data = await ConfigApi.getConfigKey('url.skywalking')
    src.value = typeof data === 'string' ? data.trim() : ''
  } finally {
    loading.value = false
  }
})
</script>

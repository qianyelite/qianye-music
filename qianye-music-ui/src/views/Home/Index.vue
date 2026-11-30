<script lang="ts" setup>
import { ContentWrap } from '@/components/ContentWrap'
import { useUserStore } from '@/store/modules/user'

defineOptions({ name: 'Index' })

const { t } = useI18n()
const userStore = useUserStore()
</script>

<template>
  <ContentWrap :title="t('router.home')">
    <div class="flex flex-wrap items-center justify-between gap-4 px-3 py-4">
      <p class="m-0 text-base">
        {{ t('workplace.welcome')
        }}<span v-if="userStore.getUser.nickname">，{{ userStore.getUser.nickname }}</span>
      </p>
      <RouterLink to="/user/profile" class="text-[var(--el-color-primary)]">
        {{ t('common.profile') }}
      </RouterLink>
    </div>
  </ContentWrap>
</template>

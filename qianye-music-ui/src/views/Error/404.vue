<script lang="ts" setup>
import { useRouter } from 'vue-router'
import { Error as ErrorPage } from '@/components/Error'

const router = useRouter()
</script>

<template>
  <main class="flex min-h-screen items-center justify-center p-6">
    <ErrorPage type="404" @error-click="router.replace({ name: 'Index' })" />
  </main>
</template>

<template>
  <section class="music-lyrics" aria-label="播放详情" @keydown.esc="emit('close')">
    <img v-if="cover" class="lyrics-backdrop" :src="cover" alt="" />
    <button ref="close" class="lyrics-close" aria-label="关闭歌词" @click="emit('close')"
      ><Icon icon="ep:arrow-down" :size="22"
    /></button>
    <div class="artwork"
      ><img v-if="cover" :src="cover" alt="" /><Icon v-else icon="ep:headset" :size="64"
    /></div>
    <div class="lyrics-content">
      <h2>{{ song.name }}</h2>
      <p>{{ song.singerName }}</p>
      <div ref="scroll" class="lyrics-scroll">
        <button
          v-for="(line, index) in lines"
          :key="index"
          :class="{ highlight: index === active }"
          @click="emit('seek', line.time)"
          >{{ line.text }}</button
        >
        <span v-if="!lines.length">暂无歌词</span>
      </div>
    </div>
  </section>
</template>
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import type { SongSearchItem } from '@/api/search/song'

const props = defineProps<{ song: SongSearchItem; cover?: string; time: number; lrc: string }>()
const emit = defineEmits<{ close: []; seek: [seconds: number] }>()
const scroll = ref<HTMLElement>()
const close = ref<HTMLButtonElement>()
const lines = computed(() => {
  const result: { time: number; text: string }[] = []
  const offset = Number(props.lrc.match(/\[offset:([+-]?\d+)\]/i)?.[1] ?? 0) / 1000
  for (const line of props.lrc.split('\n')) {
    const tag = /\[(\d+):(\d{1,2}(?:\.\d+)?)\]/g
    const text = line.replace(tag, '').trim()
    if (!text) continue
    for (const match of line.matchAll(tag)) {
      result.push({ time: Math.max(0, Number(match[1]) * 60 + Number(match[2]) - offset), text })
    }
  }
  return result.sort((a, b) => a.time - b.time)
})
const active = computed(() => {
  const next = lines.value.findIndex((line) => line.time > props.time)
  return (next < 0 ? lines.value.length : next) - 1
})

function follow() {
  const box = scroll.value
  if (!box) return
  const line = box.children[active.value] as HTMLElement | undefined
  box.scrollTo({
    top: line ? line.offsetTop - (box.clientHeight - line.offsetHeight) / 2 : 0,
    behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'
  })
}
onMounted(() => {
  close.value?.focus({ preventScroll: true })
  follow()
})
watch([active, lines], follow, { flush: 'post' })
</script>

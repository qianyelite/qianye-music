<template>
  <div v-if="!queue" class="track-heading" aria-hidden="true">
    <span>#</span>
    <span class="track-columns"><span>歌曲</span><span>歌手</span><span>专辑</span></span>
  </div>
  <ol
    ref="list"
    class="music-rows"
    tabindex="0"
    :aria-label="queue ? '播放队列' : '歌曲列表'"
    @scroll.passive="checkEnd"
  >
    <li
      v-for="(song, index) in songs"
      :key="song.id"
      :class="{ selected: selected === song.id, active: current?.id === song.id }"
    >
      <button
        class="track-main"
        :aria-pressed="selected === song.id"
        @click="emit('select', song.id)"
        @dblclick="emit('play', song.id, true)"
        @keydown.enter.prevent="emit('play', song.id, true)"
      >
        <span
          v-if="current?.id === song.id && current.playing"
          class="sound-wave"
          aria-label="正在播放"
        >
          <i></i><i></i><i></i>
        </span>
        <span v-else class="track-number">{{ String(index + 1).padStart(2, '0') }}</span>
        <span class="artwork">
          <img
            v-if="url(song) && failed[song.id] !== url(song)"
            :src="url(song)"
            alt=""
            @error="failed[song.id] = url(song)"
          />
          <Icon v-else icon="ep:headset" />
        </span>
        <span class="track-label">
          <strong :title="song.name">{{ song.name }}</strong>
          <span :title="song.singerName">{{ song.singerName }}</span>
          <span v-if="!queue" class="track-album" :title="song.albumName || undefined">{{
            song.albumName || '—'
          }}</span>
        </span>
      </button>
      <button
        class="track-action"
        :aria-label="(isPlaying(song.id) ? '暂停' : '播放') + song.name"
        @click="emit('play', song.id, false)"
      >
        <svg viewBox="0 0 24 24">
          <path :d="isPlaying(song.id) ? 'M6 5h4v14H6zm8 0h4v14h-4z' : 'M7 4v16l13-8z'" />
        </svg>
      </button>
    </li>
  </ol>
</template>
<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { SongSearchItem, SongResources } from '@/api/search/song'

type Row = SongSearchItem & SongResources
const props = defineProps<{
  songs: Row[]
  queue?: boolean
  covers?: Record<number, string>
  hasMore?: boolean
  selected?: number
  current?: { id: number; playing: boolean }
}>()
const emit = defineEmits<{ more: []; select: [id: number]; play: [id: number, restart: boolean] }>()
const list = ref<HTMLOListElement>()
const failed = ref<Record<number, string | null | undefined>>({})
const url = (song: Row) => props.covers?.[song.id] ?? song.coverUrl ?? undefined
const isPlaying = (id: number) => props.current?.id === id && props.current.playing

function checkEnd() {
  const box = list.value
  if (!props.hasMore || !box?.clientHeight) return
  if (box.scrollHeight - box.scrollTop - box.clientHeight <= 100) emit('more')
}

// 新搜索回到顶部，追加时保留位置，列表未满一屏时继续加载。
watch(
  [() => props.songs, () => props.songs.length],
  ([songs], [previous]) => {
    if (!props.queue && list.value && songs !== previous) list.value.scrollTop = 0
    checkEnd()
  },
  { flush: 'post' }
)

function revealCurrent() {
  const box = list.value
  if (!props.queue || !box?.clientHeight) return
  const index = props.songs.findIndex((song) => song.id === props.current?.id)
  const row = box.children[index] as HTMLElement | undefined
  if (row) box.scrollTop = row.offsetTop - (box.clientHeight - row.offsetHeight) / 2
}

// 队列收起时没有可用的行高，展开后再定位当前歌曲。
let observer: ResizeObserver | undefined
onMounted(() => {
  if (!list.value) return
  observer = new ResizeObserver(props.queue ? revealCurrent : checkEnd)
  observer.observe(list.value)
})
onBeforeUnmount(() => observer?.disconnect())
watch([() => props.current?.id, () => props.songs], revealCurrent, { flush: 'post' })
</script>

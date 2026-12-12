<template>
  <div ref="container"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import APlayer from 'aplayer'
import 'aplayer/dist/APlayer.min.css'
import { getSongResources, type SongResources, type SongSearchItem } from '@/api/search/song'

const props = defineProps<{
  tracks: (SongSearchItem & SongResources)[]
  startIndex: number
}>()
const emit = defineEmits<{ change: [current: { id: number; playing: boolean }] }>()
const container = ref<HTMLDivElement>()
const noLyrics = '[00:00.00]暂无歌词'
let player: APlayer
let disposed = false
let revision = 0
let refreshed = false

// APlayer 会将标题和歌手写入 innerHTML。
const escapeText = (text: string) =>
  text.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')

function notify() {
  if (!disposed)
    emit('change', { id: props.tracks[player.list.index].id, playing: !player.audio.paused })
}

async function loadLyrics(index: number) {
  const version = ++revision
  const track = player.list.audios[index]
  if (!track.lyricsUrl || track.lrc !== noLyrics) return
  try {
    const response = await fetch(track.lyricsUrl)
    if (!response.ok) return
    const text = await response.text()
    if (disposed || version !== revision || !/\[\d+:\d+/.test(text)) return
    track.lrc = text
    player.lrc.clear()
    player.lrc.switch(index)
  } catch {
    // 文件缺失或跨域不可读时保留默认歌词。
  }
}

async function retry(event: Event) {
  if (disposed || !player.audio.error) return
  // 先重签一次，避免 APlayer 在请求结束前自动跳到下一首。
  event.stopImmediatePropagation()
  if (refreshed) return player.notice('音频不可用')
  refreshed = true
  const version = revision
  const index = player.list.index
  const offset = player.audio.currentTime
  try {
    const urls = await getSongResources(props.tracks[index].id)
    if (disposed || version !== revision) return
    if (!urls.audioUrl) return player.notice('暂无音频')
    const track = player.list.audios[index]
    track.url = urls.audioUrl
    track.cover = urls.coverUrl || ''
    track.lyricsUrl = urls.lyricsUrl
    player.list.switch(index)
    refreshed = true
    player.audio.currentTime = offset
    player.play()
  } catch {
    if (!disposed && version === revision) player.notice('资源加载失败')
  }
}

function select(index: number) {
  if (index === player.list.index) return player.toggle()
  player.list.switch(index)
  player.play()
}

onMounted(() => {
  player = new APlayer({
    container: container.value!,
    listFolded: true,
    lrcType: 1,
    preload: 'none',
    audio: props.tracks.map((song) => ({
      name: escapeText(song.name),
      artist: escapeText(song.singerName),
      url: song.audioUrl!,
      cover: song.coverUrl || '',
      lyricsUrl: song.lyricsUrl,
      lrc: noLyrics
    }))
  })
  player.on('listswitch', ({ index }) => {
    refreshed = false
    void loadLyrics(index)
    queueMicrotask(notify)
  })
  player.on('play', notify)
  player.on('pause', notify)
  player.audio.addEventListener('error', retry, true)
  if (props.startIndex === 0) void loadLyrics(0)
  select(props.startIndex)
})

onBeforeUnmount(() => {
  disposed = true
  player.audio.removeEventListener('error', retry, true)
  player.list.audios.length = 0
  player.destroy()
})

defineExpose({ select })
</script>

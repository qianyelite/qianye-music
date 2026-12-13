<template>
  <div ref="engine" style="display: none" hidden></div>
  <SongLyrics
    v-if="lyricsOpen && track"
    :song="track"
    :cover="cover"
    :lrc="lrc"
    :time="time"
    @seek="seek"
    @close="emit('update:lyricsOpen', false)"
  />
  <footer class="music-bar">
    <button class="now-playing" :disabled="!track" aria-label="切换播放详情" @click="toggleLyrics">
      <span class="artwork">
        <img v-if="cover" :src="cover" alt="" @error="cover = undefined" />
        <Icon v-else icon="ep:headset" :size="22" />
      </span>
      <span class="track-label"
        ><strong>{{ track?.name || '未在播放' }}</strong
        ><span>{{ track?.singerName }}</span></span
      >
    </button>
    <div class="music-center">
      <div class="music-controls">
        <button title="随机播放" :aria-pressed="shuffle" @click="toggleShuffle">
          <svg viewBox="0 0 24 24">
            <path
              d="M3 6h2c6 0 7 12 14 12h2m-3-3 3 3-3 3M3 18h2c2 0 3-1 5-4m4-6c2-2 3-2 7-2m-3-3 3 3-3 3"
            />
          </svg>
        </button>
        <button :disabled="!track" title="上一首" @click="skip(-1)"
          ><svg viewBox="0 0 24 24" class="solid"><path d="M5 5h2v14H5zm14 0L8 12l11 7z" /></svg
        ></button>
        <button
          class="main-play"
          :disabled="!track"
          :aria-label="playing ? '暂停' : '播放'"
          @click="player?.toggle()"
        >
          <svg viewBox="0 0 24 24" class="solid">
            <path :d="playing ? 'M6 5h4v14H6zm8 0h4v14h-4z' : 'M7 4v16l13-8z'" />
          </svg>
        </button>
        <button :disabled="!track" title="下一首" @click="skip(1)"
          ><svg viewBox="0 0 24 24" class="solid"><path d="M17 5h2v14h-2zM5 5l11 7-11 7z" /></svg
        ></button>
        <button
          :title="loopLabel"
          :aria-label="loopLabel"
          :aria-pressed="loop !== 'none'"
          @click="cycleLoop"
        >
          <svg viewBox="0 0 24 24">
            <path d="M3 11V9a3 3 0 0 1 3-3h14m-3-3 3 3-3 3m4 4v2a3 3 0 0 1-3 3H4m3-3-3 3 3 3" />
            <path v-if="loop === 'one'" d="M11 11l2-1v4" />
          </svg>
        </button>
      </div>
      <div class="music-progress"
        >{{ format(time) }}
        <input
          type="range"
          aria-label="播放进度"
          min="0"
          step="0.1"
          :max="duration"
          :value="time"
          :style="{ '--fill': progress }"
          :disabled="!duration"
          @input="seek(($event.target as HTMLInputElement).valueAsNumber)"
        />
        {{ format(duration) }}
      </div>
    </div>
    <div class="music-tools">
      <button :disabled="!track" :aria-pressed="lyricsOpen" title="歌词" @click="toggleLyrics"
        >词</button
      >
      <button title="静音" :aria-pressed="!volume" @click="setVolume(volume ? 0 : lastVolume)">
        <svg viewBox="0 0 24 24">
          <path d="M3 9h4l5-4v14l-5-4H3z" />
          <path :d="volume ? 'M16 9q3 3 0 6m3-9q6 6 0 12' : 'M16 10l5 5m0-5-5 5'" />
        </svg>
      </button>
      <input
        type="range"
        aria-label="音量"
        min="0"
        max="1"
        step="0.01"
        :value="volume"
        :style="{ '--fill': volume * 100 + '%' }"
        @input="setVolume(($event.target as HTMLInputElement).valueAsNumber)"
      />
      <button title="播放队列" @click="emit('queue')"
        ><svg viewBox="0 0 24 24"><path d="M3 6h18M3 12h10M3 18h10m4-6 5 3-5 3z" /></svg
      ></button>
    </div>
  </footer>
</template>
<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import APlayer from 'aplayer'
import SongLyrics from './SongLyrics.vue'
import { getSongResources, type SongResources, type SongSearchItem } from '@/api/search/song'

type Track = SongSearchItem & SongResources
const props = defineProps<{
  playlist?: { tracks: Track[]; startIndex: number }
  lyricsOpen: boolean
}>()
const emit = defineEmits<{
  change: [current: { id: number; playing: boolean }]
  queue: []
  'update:lyricsOpen': [open: boolean]
}>()
const engine = ref<HTMLDivElement>()
const index = ref(0)
const track = computed(() => props.playlist?.tracks[index.value])
const cover = ref<string>()
const lrc = ref('')
const playing = ref(false)
const time = ref(0)
const duration = ref(0)
const progress = computed(() => {
  const ratio = duration.value > 0 ? time.value / duration.value : 0
  return Math.min(1, Math.max(0, ratio)) * 100 + '%'
})
const volume = ref(0.7)
let lastVolume = 0.7
const shuffle = ref(false)
const loop = ref<'all' | 'one' | 'none'>('all')
const loopLabel = computed(
  () => ({ all: '列表循环', one: '单曲循环', none: '顺序播放' })[loop.value]
)
let player: APlayer | undefined
let revision = 0
let refreshed = false

function toggleLyrics() {
  emit('update:lyricsOpen', !props.lyricsOpen)
}
function format(value: number) {
  return Math.floor(value / 60) + ':' + String(Math.floor(value % 60)).padStart(2, '0')
}
function seek(seconds: number) {
  if (!player || !duration.value) return
  time.value = Math.min(seconds, duration.value)
  player.seek(time.value)
}
function setVolume(value: number) {
  if (value) lastVolume = value
  volume.value = value
  player?.volume(value)
}
function toggleShuffle() {
  shuffle.value = !shuffle.value
  if (player) player.options.order = shuffle.value ? 'random' : 'list'
}
function cycleLoop() {
  loop.value = loop.value === 'all' ? 'one' : loop.value === 'one' ? 'none' : 'all'
  if (player) player.options.loop = loop.value
}
function skip(step: number) {
  if (!player) return
  if (step === 1) player.skipForward()
  else player.skipBack()
  player.play()
}
function select(next: number, restart: boolean) {
  if (!player) return
  if (next === player.list.index && !restart) return player.toggle()
  player.list.switch(next)
  player.play()
}
function notify() {
  if (!player || !track.value) return
  playing.value = !player.audio.paused
  emit('change', { id: track.value.id, playing: playing.value })
}

// listswitch 在 APlayer 更新内部索引之前触发。
async function switchTrack(next: number) {
  const version = ++revision
  refreshed = false
  index.value = next
  time.value = duration.value = 0
  lrc.value = ''
  const item = player!.list.audios[next]
  cover.value = item.cover || undefined
  queueMicrotask(notify)
  if (!item.lyricsUrl) return
  try {
    const response = await fetch(item.lyricsUrl)
    if (!response.ok) return
    const text = await response.text()
    if (version === revision) lrc.value = text
  } catch {
    // 保持暂无歌词，音频继续播放。
  }
}

async function retry(event: Event) {
  if (!player?.audio.error || !track.value) return
  event.stopImmediatePropagation()
  notify()
  if (refreshed) return ElMessage.warning('音频不可用')
  refreshed = true
  const version = revision
  const offset = player.audio.currentTime || time.value
  try {
    const urls = await getSongResources(track.value.id)
    if (version !== revision || !player) return
    if (!urls.audioUrl) return ElMessage.warning('暂无音频')
    const item = player.list.audios[index.value]
    item.url = urls.audioUrl
    item.cover = urls.coverUrl || ''
    item.lyricsUrl = urls.lyricsUrl
    player.list.switch(index.value)
    refreshed = true
    player.audio.currentTime = offset
    player.play()
  } catch {
    if (version === revision) ElMessage.warning('资源加载失败')
  }
}

function dispose() {
  ++revision
  if (!player) return
  const old = player
  player = undefined
  old.audio.removeEventListener('error', retry, true)
  old.list.audios.length = 0
  old.destroy()
}

watch(
  () => props.playlist,
  (playlist) => {
    dispose()
    if (!playlist) return
    // 隐藏原生界面，展示信息由 Vue 渲染，避免将元数据写入 APlayer 的 innerHTML。
    const instance = new APlayer({
      container: engine.value!,
      listFolded: true,
      lrcType: 0,
      preload: 'none',
      audio: playlist.tracks.map((song, i) => ({
        name: String(i + 1),
        artist: '',
        url: song.audioUrl!,
        cover: song.coverUrl || '',
        lyricsUrl: song.lyricsUrl
      }))
    })
    player = instance
    instance.options.order = shuffle.value ? 'random' : 'list'
    instance.options.loop = loop.value
    instance.volume(volume.value)
    instance.on('listswitch', ({ index }) => void switchTrack(index))
    instance.on('play', notify)
    instance.on('pause', notify)
    instance.on('timeupdate', () => {
      if (player === instance) time.value = instance.audio.currentTime
    })
    instance.on('durationchange', () => {
      if (player === instance)
        duration.value = Number.isFinite(instance.audio.duration) ? instance.audio.duration : 0
    })
    instance.audio.addEventListener('error', retry, true)
    if (playlist.startIndex === 0) void switchTrack(0)
    else instance.list.switch(playlist.startIndex)
    instance.play()
  }
)
onBeforeUnmount(dispose)
defineExpose({ select })
</script>

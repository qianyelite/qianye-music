<template>
  <div class="song-page" :class="{ 'music-standalone': standalone }">
    <div
      class="song-search"
      :class="{ 'queue-open': queueOpen, 'queue-closed': queueOpen === false }"
    >
      <div class="search-main" :inert="lyricsOpen">
        <form
          class="search-panel"
          role="search"
          aria-label="音乐搜索"
          @submit.prevent="submitSearch()"
        >
          <h1 v-if="standalone" class="music-brand">
            <svg viewBox="0 0 44 44" aria-hidden="true">
              <path d="M21 3a19 19 0 1 0 20 24A17 17 0 0 1 21 3Z" />
              <path
                class="brand-note"
                d="M29 3c2 6 12 6 10 15-1-4-5-5-8-6v12c0 6-12 9-13 3-1-4 5-7 10-6V3Z"
              />
            </svg>
            <span>千夜音乐</span>
          </h1>
          <el-input
            v-model="keyword"
            class="search-input"
            aria-label="歌名、歌手或专辑"
            placeholder="搜索歌曲、歌手或专辑…"
            size="large"
            clearable
            :maxlength="100"
          >
            <template #prefix>
              <button class="search-submit" type="submit" aria-label="搜索">
                <Icon icon="ep:search" :size="18" aria-hidden="true" />
              </button>
            </template>
          </el-input>

          <ThemeSwitch
            v-if="standalone"
            class="music-theme"
            :model-value="appStore.getIsDark"
            @update:model-value="toggleTheme"
          />

          <div v-if="quickTags.length" class="quick-tags" role="group" aria-label="快捷搜索">
            <button
              v-for="tag in quickTags"
              :key="tag"
              type="button"
              :aria-pressed="resultKeyword === tag"
              @click="submitSearch(tag)"
            >
              {{ tag }}
            </button>
          </div>
        </form>

        <div v-if="!searched && !loading && !songs.length" class="empty-state">
          <span class="empty-icon"><Icon icon="ep:headset" :size="24" /></span>
          <strong>想听点什么？</strong>
          <span>{{
            quickTags.length ? '搜索歌曲，或选择上方的快捷词' : '输入歌名、歌手或专辑'
          }}</span>
        </div>
        <section v-else class="search-results" aria-label="歌曲列表">
          <div class="result-divider" aria-hidden="true"></div>
          <p v-if="songs.length" class="result-count" role="status">
            <template v-if="searched">
              <strong>搜索结果</strong> {{ total.toLocaleString('zh-CN') }} 首
            </template>
            <strong v-else>默认歌曲</strong>
          </p>

          <p v-if="loading && !searched && !songs.length" class="search-status" role="status"
            >正在搜索…</p
          >
          <div v-else class="result-card" :aria-busy="loading">
            <SongPlaylist
              v-if="songs.length"
              :songs="songs"
              :covers="covers"
              :has-more="hasMore && !moreFailed"
              @more="loadMore"
              :selected="selected"
              :current="current"
              @select="selected = $event"
              @play="choose"
            />
            <div v-else-if="searched" class="empty-state" role="status">
              <span class="empty-icon" aria-hidden="true"
                ><Icon icon="ep:search" :size="17"
              /></span>
              <p>未找到与「{{ resultKeyword }}」匹配的歌曲</p>
              <span>试试其他歌名、歌手或专辑</span>
            </div>
          </div>

          <button v-if="moreFailed" class="retry-more" @click="loadMore">加载失败，点击重试</button>
        </section>
      </div>
      <button
        v-if="queueOpen"
        aria-label="关闭播放队列"
        class="queue-mask"
        @click="queueOpen = false"
      ></button>
      <aside ref="queuePanel" class="song-queue" :inert="lyricsOpen">
        <header
          >播放队列 <small>{{ playlist?.tracks.length || 0 }} 首</small>
          <button aria-label="收起播放队列" @click="queueOpen = false"
            ><Icon icon="ep:close"
          /></button>
        </header>
        <SongPlaylist
          v-if="playlist"
          queue
          :songs="playlist.tracks"
          :selected="selected"
          :current="current"
          @select="selected = $event"
          @play="playQueued"
        />
        <div v-else class="empty-state">
          <span class="empty-icon"><Icon icon="ep:headset" :size="24" /></span>
          <strong>队列为空</strong>
          <span>双击歌曲开始播放</span>
        </div>
      </aside>
      <SongPlayer
        ref="player"
        :playlist="playlist"
        v-model:lyrics-open="lyricsOpen"
        @change="current = $event"
        @queue="toggleQueue"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import SongPlaylist from './SongPlaylist.vue'
import SongPlayer from './SongPlayer.vue'
import { nextTick, onMounted, ref, shallowRef, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/config/axios'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { useAppStore } from '@/store/modules/app'
import { getSongResources, type SongResources, type SongSearchItem } from '@/api/search/song'
import { useSongSearch } from './useSongSearch'

defineOptions({ name: 'SongSearch' })
defineProps<{ standalone?: boolean }>()

const appStore = useAppStore()
let themeTransition: ViewTransition | undefined

async function toggleTheme(dark: boolean) {
  const toggle = document.querySelector('.music-standalone .music-theme')
  if (
    !toggle ||
    !document.startViewTransition ||
    matchMedia('(prefers-reduced-motion: reduce)').matches
  ) {
    appStore.setIsDark(dark)
    return
  }

  themeTransition?.skipTransition()
  const root = document.documentElement
  const { left, top, width, height } = toggle.getBoundingClientRect()
  root.style.setProperty('--music-origin', `${left + width / 2}px ${top + height / 2}px`)
  root.dataset.musicTransition = dark ? 'dark' : 'light'
  const transition = document.startViewTransition(async () => {
    appStore.setIsDark(dark)
    await nextTick()
  })
  themeTransition = transition
  try {
    await transition.finished
  } finally {
    // 快速连续切换时，仅由最后一次动画清理根节点上的临时样式。
    if (themeTransition === transition) {
      themeTransition = undefined
      delete root.dataset.musicTransition
      root.style.removeProperty('--music-origin')
    }
  }
}

const quickTags = ref<string[]>([])
onMounted(async () => {
  try {
    quickTags.value = await request.get<string[]>({ url: '/search/song/tags' })
  } catch {
    // 标签加载失败时仍可手动搜索。
  }
})

const {
  keyword,
  resultKeyword,
  songs,
  total,
  hasMore,
  moreFailed,
  loading,
  searched,
  submitSearch,
  loadMore
} = useSongSearch()

async function loadFirstSong() {
  try {
    const song = await request.get<SongSearchItem | null>({ url: '/search/song/first' })
    // 主动搜索优先，默认歌曲只用于首次展示。
    if (song && !loading.value && !searched.value) songs.value = [song]
  } catch {
    // 请求层统一提示错误，仍可手动搜索。
  }
}

onMounted(loadFirstSong)

type Track = SongSearchItem & SongResources
const selected = ref<number>()
const queuePanel = ref<HTMLElement>()
const queueOpen = ref<boolean>()
const lyricsOpen = ref(false)
const player = ref<InstanceType<typeof SongPlayer>>()
const current = ref<{ id: number; playing: boolean }>()
const covers = ref<Record<number, string>>({})
const playlist = shallowRef<{ tracks: Track[]; startIndex: number }>()
let tracksReady: Promise<Track[]> = Promise.resolve([])
let click = 0

// 新搜索重置封面，继续滚动时只签名新增歌曲。播放队列在选曲时更新。
watch([songs, () => songs.value.length], ([list], [previous, count]) => {
  const append = list === previous
  if (!append) {
    covers.value = {}
    ++click
  }
  const prior = append ? tracksReady : Promise.resolve<Track[]>([])
  const added = list.slice(append ? count : 0).map(async (song) => {
    const urls = await getSongResources(song.id).catch(() => null)
    if (songs.value === list && urls?.coverUrl) covers.value[song.id] = urls.coverUrl
    return { ...song, ...urls }
  })
  tracksReady = Promise.all([prior, Promise.all(added)]).then(([tracks, batch]) =>
    tracks.concat(batch.filter((song) => song.audioUrl))
  )
})

function toggleQueue() {
  lyricsOpen.value = false
  queueOpen.value = !queuePanel.value?.offsetWidth
}

function playQueued(id: number, restart: boolean) {
  ++click
  selected.value = id
  const index = playlist.value?.tracks.findIndex((song) => song.id === id)
  if (index !== undefined && index >= 0) player.value?.select(index, restart)
}

async function choose(id: number, restart: boolean) {
  selected.value = id
  if (!restart && current.value?.id === id) return playQueued(id, false)
  const token = ++click
  const tracks = await tracksReady
  if (token !== click) return
  const index = tracks.findIndex((song) => song.id === id)
  if (index < 0) return ElMessage.warning('暂无可播放的音频')
  if (tracks === playlist.value?.tracks) return player.value?.select(index, restart)
  playlist.value = { tracks, startIndex: index }
}
</script>

<style scoped src="./song-search.css"></style>
<style src="./song-player.css"></style>

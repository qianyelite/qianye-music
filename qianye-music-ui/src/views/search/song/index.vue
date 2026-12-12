<template>
  <div class="song-page">
    <div class="song-search">
      <form
        class="search-panel"
        role="search"
        aria-label="音乐搜索"
        @submit.prevent="submitSearch()"
      >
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

        <div class="quick-tags" role="group" aria-label="快捷搜索">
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

      <section v-if="searched || loading" class="search-results" aria-label="搜索结果">
        <p v-if="songs.length" class="result-count" role="status">
          为您找到 {{ total.toLocaleString('zh-CN') }} 首歌曲
        </p>

        <p v-if="loading && !searched" class="search-status" role="status">正在搜索…</p>
        <div v-else class="result-card" :aria-busy="loading">
          <ol v-if="songs.length" class="song-list" :start="firstResultNumber">
            <li v-for="(song, index) in songs" :key="song.id">
              <button
                type="button"
                class="song-row"
                :class="{ active: current?.id === song.id }"
                :aria-label="
                  (current?.playing && current.id === song.id ? '暂停' : '播放') +
                  song.name +
                  ' ' +
                  song.singerName
                "
                @click="choose(song.id)"
              >
                <span class="song-number" aria-hidden="true">
                  {{ String(firstResultNumber + index).padStart(2, '0') }}
                </span>
                <span class="song-cover" aria-hidden="true">
                  <img
                    v-if="covers[song.id]"
                    :src="covers[song.id]"
                    alt=""
                    @error="covers[song.id] = ''"
                  />
                  <Icon v-else icon="ep:headset" :size="18" />
                </span>
                <span class="song-info">
                  <strong :title="song.name">{{ song.name }}</strong>
                  <span
                    >{{ song.singerName }}{{ song.albumName ? ` · ${song.albumName}` : '' }}</span
                  >
                </span>
                <svg class="row-action" viewBox="0 0 24 24" aria-hidden="true">
                  <path
                    v-if="current?.playing && current.id === song.id"
                    d="M6 5h4v14H6zm8 0h4v14h-4z"
                  />
                  <path v-else d="M7 4v16l13-8z" />
                </svg>
              </button>
            </li>
          </ol>
          <div v-else-if="searched" class="empty-state" role="status">
            <span class="empty-icon" aria-hidden="true"><Icon icon="ep:search" :size="17" /></span>
            <p>未找到与「{{ resultKeyword }}」匹配的歌曲</p>
            <span>试试其他歌名、歌手或专辑</span>
          </div>
        </div>

        <el-pagination
          v-if="paginationTotal > pageSize"
          class="result-pagination"
          :current-page="pageNo"
          :page-size="pageSize"
          :pager-count="5"
          :total="paginationTotal"
          :aria-disabled="loading || undefined"
          layout="prev, pager, next"
          @current-change="changePage"
        />
      </section>
    </div>
    <SongPlayer
      v-if="playlist"
      :key="playlist.key"
      ref="player"
      :tracks="playlist.tracks"
      :start-index="playlist.startIndex"
      @change="current = $event"
    />
  </div>
</template>

<script setup lang="ts">
import SongPlayer from './SongPlayer.vue'
import { ref, shallowRef, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getSongResources, type SongResources, type SongSearchItem } from '@/api/search/song'
import { useSongSearch } from './useSongSearch'

defineOptions({ name: 'SongSearch' })

const quickTags = ['周杰伦', '晴天', 'City Pop', 'Lo-Fi', '林俊杰', '轻音乐']
const {
  keyword,
  resultKeyword,
  pageNo,
  pageSize,
  firstResultNumber,
  songs,
  total,
  paginationTotal,
  loading,
  searched,
  submitSearch,
  changePage
} = useSongSearch()

type Track = SongSearchItem & SongResources
const player = ref<InstanceType<typeof SongPlayer>>()
const current = ref<{ id: number; playing: boolean }>()
const covers = ref<Record<number, string>>({})
const playlist = shallowRef<{ tracks: Track[]; startIndex: number; key: symbol }>()
let page: Promise<Track[]>
let click = 0

// 列表封面和播放共用一次资源请求，切换搜索结果不替换当前播放列表。
watch(songs, (list) => {
  covers.value = {}
  page = Promise.all(
    list.map(async (song) => {
      const urls = await getSongResources(song.id).catch(() => null)
      if (songs.value === list && urls?.coverUrl) covers.value[song.id] = urls.coverUrl
      return { ...song, ...urls }
    })
  ).then((tracks) => tracks.filter((song) => song.audioUrl))
})

async function choose(id: number) {
  const token = ++click
  const tracks = current.value?.id === id && playlist.value ? playlist.value.tracks : await page
  if (token !== click) return
  const index = tracks.findIndex((song) => song.id === id)
  if (index < 0) return ElMessage.warning('暂无可播放的音频')
  if (tracks === playlist.value?.tracks) return player.value?.select(index)
  playlist.value = { tracks, startIndex: index, key: Symbol() }
}
</script>

<style scoped src="./song-search.css"></style>

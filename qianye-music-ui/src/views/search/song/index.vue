<template>
  <div class="song-search">
    <form class="search-panel" role="search" aria-label="音乐搜索" @submit.prevent="submitSearch()">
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
            <span class="song-number" aria-hidden="true">
              {{ String(firstResultNumber + index).padStart(2, '0') }}
            </span>
            <span class="song-cover" aria-hidden="true">
              <Icon icon="ep:headset" :size="18" />
            </span>
            <div class="song-info">
              <strong :title="song.name">{{ song.name }}</strong>
              <div>{{ song.singerName }}{{ song.albumName ? ` · ${song.albumName}` : '' }}</div>
            </div>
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
</template>

<script setup lang="ts">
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
</script>

<style scoped src="./song-search.css"></style>

import { computed, ref } from 'vue'
import { searchSongs, type SongSearchItem } from '@/api/search/song'

const PAGE_SIZE = 8
const MAX_RESULTS = 10_000

export const useSongSearch = () => {
  const keyword = ref('')
  const resultKeyword = ref('')
  const pageNo = ref(1)
  const songs = ref<SongSearchItem[]>([])
  const total = ref(0)
  const loading = ref(false)
  const searched = ref(false)
  const moreFailed = ref(false)
  const hasMore = computed(() => pageNo.value * PAGE_SIZE < Math.min(total.value, MAX_RESULTS))
  let requestId = 0

  const loadResults = async (query: string, requestedPage: number) => {
    const currentRequest = ++requestId
    loading.value = true
    moreFailed.value = false
    try {
      const result = await searchSongs({
        keyword: query,
        pageNo: requestedPage,
        pageSize: PAGE_SIZE
      })
      if (currentRequest !== requestId) return
      if (requestedPage === 1) {
        resultKeyword.value = query
        songs.value = result.list
        searched.value = true
      } else {
        // 追加时保留列表引用、滚动位置和已加载的资源。
        const existing = new Set(songs.value.map((song) => song.id))
        songs.value.push(...result.list.filter((song) => !existing.has(song.id)))
      }
      pageNo.value = requestedPage
      total.value = result.list.length ? result.total : songs.value.length
    } catch {
      // 请求层提示错误，追加失败时保留列表和页码，允许原地重试。
      if (currentRequest === requestId) moreFailed.value = requestedPage > 1
    } finally {
      if (currentRequest === requestId) {
        loading.value = false
      }
    }
  }

  const submitSearch = (value = keyword.value) => {
    const query = value.trim()
    if (!query) {
      return
    }
    keyword.value = query
    return loadResults(query, 1)
  }

  const loadMore = () => {
    if (loading.value || !hasMore.value) return
    return loadResults(resultKeyword.value, pageNo.value + 1)
  }

  return {
    keyword,
    resultKeyword,
    songs,
    total,
    loading,
    searched,
    submitSearch,
    hasMore,
    moreFailed,
    loadMore
  }
}

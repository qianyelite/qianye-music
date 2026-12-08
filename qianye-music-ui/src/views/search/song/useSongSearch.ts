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
  const firstResultNumber = computed(() => (pageNo.value - 1) * PAGE_SIZE + 1)
  const paginationTotal = computed(() => Math.min(total.value, MAX_RESULTS))
  let requestId = 0

  const loadResults = async (query: string, requestedPage: number) => {
    const currentRequest = ++requestId
    loading.value = true
    try {
      const result = await searchSongs({
        keyword: query,
        pageNo: requestedPage,
        pageSize: PAGE_SIZE
      })
      if (currentRequest === requestId) {
        resultKeyword.value = query
        pageNo.value = requestedPage
        songs.value = result.list
        total.value = result.total
        searched.value = true
      }
    } catch {
      // 请求层统一提示错误，保留已展示的搜索结果。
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

  const changePage = (nextPage: number) => {
    if (loading.value || !searched.value || nextPage === pageNo.value) {
      return
    }
    return loadResults(resultKeyword.value, nextPage)
  }

  return {
    keyword,
    resultKeyword,
    pageNo,
    pageSize: PAGE_SIZE,
    firstResultNumber,
    songs,
    total,
    paginationTotal,
    loading,
    searched,
    submitSearch,
    changePage
  }
}

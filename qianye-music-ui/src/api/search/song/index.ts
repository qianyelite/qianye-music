import request from '@/config/axios'

export interface SongSearchParams {
  keyword: string
  pageNo: number
  pageSize: number
}

export interface SongSearchItem {
  id: number
  orgId: string
  name: string
  singerName: string
  albumName?: string | null
  hot: number
  releaseDate?: string | null
}

export interface SongSearchResult {
  traceId: string
  total: number
  list: SongSearchItem[]
}

export const searchSongs = (data: SongSearchParams) =>
  request.post<SongSearchResult>({ url: '/search/song', data })

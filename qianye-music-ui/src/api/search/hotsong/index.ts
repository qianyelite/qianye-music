import request from '@/config/axios'

export interface HotSongFields {
  name: string
  singerName: string
  albumName: string | null
  hot: number
  isCopyright: number
  invalidate: string | null
  releaseDate: string | null
}

export interface HotSong extends HotSongFields {
  id: number
  orgId: string
  isEnabled: number
  firstStartState: number
  createTime: number
}

export interface HotSongPageParams {
  pageNo: number
  pageSize: number
  name?: string
  isCopyright?: number
  isEnabled?: number
  firstStartState?: number
}

const baseUrl = '/search/hot-song'

export const HotSongApi = {
  getHotSongPage: (params: HotSongPageParams) =>
    request.get<{ list: HotSong[]; total: number }>({ url: `${baseUrl}/page`, params }),

  getHotSong: (id: number) => request.get<HotSong>({ url: `${baseUrl}/get`, params: { id } }),

  createHotSong: (data: HotSongFields & { orgId: string }) =>
    request.post<number>({ url: `${baseUrl}/create`, data }),

  updateHotSong: (data: HotSongFields & { id: number }) =>
    request.put<boolean>({ url: `${baseUrl}/update`, data }),

  updateHotSongEnabled: (id: number, isEnabled: 0 | 1) =>
    request.put<boolean>({ url: `${baseUrl}/update-enabled`, data: { id, isEnabled } }),

  deleteHotSong: (id: number) =>
    request.delete<boolean>({ url: `${baseUrl}/delete`, params: { id } })
}

declare module 'aplayer' {
  interface Track {
    name: string
    artist: string
    url: string
    cover: string
    lyricsUrl?: string | null
  }

  export default class APlayer {
    constructor(options: {
      container: HTMLElement
      audio: Track[]
      listFolded: boolean
      lrcType: 0
      preload: 'none'
    })
    audio: HTMLAudioElement
    list: { index: number; audios: Track[]; switch(index: number): void }
    options: { order: 'list' | 'random'; loop: 'all' | 'one' | 'none' }
    seek(time: number): void
    volume(value: number): number
    skipForward(): void
    skipBack(): void
    on(event: 'listswitch', callback: (event: { index: number }) => void): void
    on(event: 'play' | 'pause' | 'timeupdate' | 'durationchange', callback: () => void): void
    play(): void
    toggle(): void
    destroy(): void
  }
}

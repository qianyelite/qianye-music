declare module 'aplayer' {
  interface Track {
    name: string
    artist: string
    url: string
    cover: string
    lyricsUrl?: string | null
    lrc: string
  }

  export default class APlayer {
    constructor(options: {
      container: HTMLElement
      audio: Track[]
      listFolded: boolean
      lrcType: 1
      preload: 'none'
    })
    audio: HTMLAudioElement
    list: { index: number; audios: Track[]; switch(index: number): void }
    lrc: { clear(): void; switch(index: number): void }
    on(event: 'listswitch', callback: (event: { index: number }) => void): void
    on(event: 'play' | 'pause', callback: () => void): void
    play(): void
    toggle(): void
    notice(message: string): void
    destroy(): void
  }
}

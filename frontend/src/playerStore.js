import { reactive } from 'vue'
import { tracks as tracksApi, isTokenExpired, refreshAuthToken } from './api'

export const playerState = reactive({
  queue: [],
  currentIndex: -1,
  shuffle: false,
  repeat: false, // false | 'all' | 'one'
  isPlaying: false,
  currentTrack: null,
  async playTrack(track, queue = null, index = -1) {
    console.log('[playerStore] playTrack called:', track)

    // Проверяем JWT токен перед воспроизведением
    const token = localStorage.getItem('token')
    if (isTokenExpired(token)) {
      console.log('[playerStore] Token expired, attempting refresh...')
      try {
        await refreshAuthToken()
        console.log('[playerStore] Token refreshed successfully')
      } catch (err) {
        console.error('[playerStore] Token refresh failed:', err)
        // При ошибке refresh токены очистятся interceptor'ом
        return
      }
    }

    this.currentTrack = track
    this.isPlaying = true
    if (queue !== null) {
      this.queue = [...queue]
      this.currentIndex = index >= 0 ? index : queue.findIndex(t => t.id === track.id)
    } else {
      this.queue = [track]
      this.currentIndex = 0
    }
    window.dispatchEvent(new CustomEvent('play-track', { detail: track }))
    console.log('[playerStore] Event dispatched, queue length:', this.queue.length, 'index:', this.currentIndex)

    // Регистрируем прослушивание
    if (track && track.id) {
      tracksApi.registerPlay(track.id).catch(err => {
        console.error('[playerStore] Error registering play:', err)
      })
    }
  },
  async playNext() {
    if (this.queue.length === 0) return

    // Проверяем, были ли мы на последнем треке до переключения
    const wasAtEnd = this.currentIndex === this.queue.length - 1

    let nextIndex
    if (this.shuffle) {
      nextIndex = Math.floor(Math.random() * this.queue.length)
    } else {
      nextIndex = (this.currentIndex + 1) % this.queue.length
    }
    this.currentIndex = nextIndex
    await this.playTrack(this.queue[this.currentIndex], this.queue, this.currentIndex)

    // Уведомляем о каждом переключении вперёд (для подгрузки рекомендаций)
    window.dispatchEvent(new Event('track-next'))

    // Если были в конце — уведомляем (для подгрузки новых рекомендаций)
    if (wasAtEnd) {
      window.dispatchEvent(new Event('rec-queue-ending'))
    }
  },
  async playPrev() {
    if (this.queue.length === 0) return
    let prevIndex
    if (this.shuffle) {
      prevIndex = Math.floor(Math.random() * this.queue.length)
    } else {
      prevIndex = (this.currentIndex - 1 + this.queue.length) % this.queue.length
    }
    this.currentIndex = prevIndex
    await this.playTrack(this.queue[this.currentIndex], this.queue, this.currentIndex)
  },
  toggleRepeat() {
    if (!this.repeat) this.repeat = 'all'
    else if (this.repeat === 'all') this.repeat = 'one'
    else this.repeat = false
  },
  toggleShuffle() {
    this.shuffle = !this.shuffle
  },
  togglePause() {
    window.dispatchEvent(new Event('player-toggle-pause'))
  },
  isRecPlaying() {
    return this.isPlaying && this.queue.length > 0
  }
})

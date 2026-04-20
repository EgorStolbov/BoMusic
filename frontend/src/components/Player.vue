<script setup>
import { ref, onMounted, onUnmounted, nextTick, computed, watch } from 'vue'
import { tracks as tracksApi } from '../api'
import FavoriteButton from './FavoriteButton.vue'
import DislikeButton from './DislikeButton.vue'
import { playerState } from '../playerStore'

const currentTrack = ref(null)
const isPlaying = ref(false)
const currentTime = ref(0)
const duration = ref(0)
const volume = ref(parseFloat(localStorage.getItem('playerVolume')) || 0.7)
const isMuted = ref(false)
const showProgressThumb = ref(false)
const showVolumeThumb = ref(false)
const fullscreen = ref(false)
const touchStartY = ref(0)
const isMobile = ref(window.innerWidth <= 768)

const updateMobile = () => {
  isMobile.value = window.innerWidth <= 768
}

const playerEl = ref(null)
const isClosing = ref(false)

const toggleFullscreen = () => {
  if (fullscreen.value) {
    isClosing.value = true
    setTimeout(() => {
      fullscreen.value = false
      isClosing.value = false
      document.body.style.overflow = ''
    }, 350)
  } else {
    fullscreen.value = true
    isClosing.value = false
    document.body.style.overflow = 'hidden'
  }
}

window.addEventListener('resize', updateMobile)

watch(volume, (val) => {
  localStorage.setItem('playerVolume', val.toString())
})

const handlePlayerClick = (e) => {
  if (!isMobile.value || fullscreen.value) return
  const target = e.target
  if (target.closest('.player-controls') || target.closest('.player-progress') || target.closest('.volume-control') || target.closest('.fav-btn') || target.closest('.dislike-btn') || target.closest('.track-info')) {
    return
  }
  toggleFullscreen()
}

const onTouchStart = (e) => {
  touchStartY.value = e.touches[0].clientY
}

const onTouchEnd = (e) => {
  if (!isMobile.value) return
  const deltaY = touchStartY.value - e.changedTouches[0].clientY
  if (!fullscreen.value && deltaY > 60) {
    toggleFullscreen()
  } else if (fullscreen.value && deltaY < -60) {
    toggleFullscreen()
  }
}

const audio = ref(null)
const progressBar = ref(null)
const volumeBar = ref(null)

const shuffle = computed(() => playerState.shuffle)
const repeat = computed(() => playerState.repeat)

const formatTime = (seconds) => {
  if (!seconds) return '0:00'
  const mins = Math.floor(seconds / 60)
  const secs = Math.floor(seconds % 60)
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

const playTrack = async (track) => {
  console.log('playTrack called:', track)
  currentTrack.value = track
  isPlaying.value = true

  await nextTick()

  if (audio.value) {
    audio.value.volume = volume.value
    const token = localStorage.getItem('token') || ''
    const streamUrl = `/api/tracks/${track.id}/stream?token=${token}`
    console.log('Stream URL:', streamUrl)

    audio.value.src = streamUrl
    audio.value.load()

    const playPromise = audio.value.play()
    if (playPromise !== undefined) {
      playPromise.then(() => {
        console.log('Playing successfully')
        isPlaying.value = true
        // Обновляем Media Session метаданные
        updateMediaSessionMetadata()
      }).catch(err => {
        console.error('Playback error:', err)
        audio.value.addEventListener('canplay', () => {
          audio.value.play().catch(e => console.error('Retry error:', e))
        }, { once: true })
      })
    }
  } else {
    console.error('Audio element is null after nextTick!')
  }
}

const togglePlay = () => {
  if (!audio.value) return

  if (isPlaying.value) {
    audio.value.pause()
  } else {
    audio.value.play()
  }
  isPlaying.value = !isPlaying.value
  playerState.isPlaying = isPlaying.value

  // Обновляем Media Session состояние
  if ('mediaSession' in navigator) {
    try {
      navigator.mediaSession.playbackState = isPlaying.value ? 'playing' : 'paused'
    } catch (err) {
      // ignore
    }
  }
}

const onTimeUpdate = (event) => {
  currentTime.value = event.target.currentTime
  duration.value = event.target.duration

  // Обновляем позицию в Media Session (throttle ~1сек)
  if ('mediaSession' in navigator && isPlaying.value) {
    updateMediaSessionPositionState()
  }
}

const seekProgress = (e) => {
  if (!audio.value || !duration.value) return
  const bar = progressBar.value
  const rect = bar.getBoundingClientRect()
  const percent = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  audio.value.currentTime = percent * duration.value
  currentTime.value = percent * duration.value
}

let isDraggingProgress = false
let isDraggingVolume = false

const onProgressMouseDown = (e) => {
  isDraggingProgress = true
  seekProgress(e)
  e.preventDefault()
}

const onTouchMoveProgress = (e) => {
  if (!isDraggingProgress) return
  const touch = e.touches[0]
  const fakeEvent = { clientX: touch.clientX, currentTarget: progressBar.value }
  seekProgress(fakeEvent)
}

const onTouchStartProgress = (e) => {
  isDraggingProgress = true
  const touch = e.touches[0]
  const fakeEvent = { clientX: touch.clientX, currentTarget: progressBar.value }
  seekProgress(fakeEvent)
  e.preventDefault()
}

const onTouchEndProgress = () => {
  isDraggingProgress = false
}

const setVolume = (e) => {
  if (!audio.value) return
  const bar = volumeBar.value
  const rect = bar.getBoundingClientRect()
  const percent = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  volume.value = percent
  audio.value.volume = percent
  isMuted.value = false
}

const onVolumeMouseDown = (e) => {
  isDraggingVolume = true
  setVolume(e)
  e.preventDefault()
}

const onTouchMoveVolume = (e) => {
  if (!isDraggingVolume) return
  const touch = e.touches[0]
  const fakeEvent = { clientX: touch.clientX, currentTarget: volumeBar.value }
  setVolume(fakeEvent)
}

const onTouchStartVolume = (e) => {
  isDraggingVolume = true
  const touch = e.touches[0]
  const fakeEvent = { clientX: touch.clientX, currentTarget: volumeBar.value }
  setVolume(fakeEvent)
  e.preventDefault()
}

const onTouchEndVolume = () => {
  isDraggingVolume = false
}

const onMouseMove = (e) => {
  if (isDraggingProgress) {
    seekProgress(e)
  }
  if (isDraggingVolume) {
    setVolume(e)
  }
}

const onMouseUp = () => {
  isDraggingProgress = false
  isDraggingVolume = false
}

const toggleMute = () => {
  if (!audio.value) return
  isMuted.value = !isMuted.value
  audio.value.volume = isMuted.value ? 0 : volume.value
}

const handlePlayTrack = (event) => {
  playTrack(event.detail)
}

const handlePlayerReset = () => {
  currentTrack.value = null
  isPlaying.value = false
  if (audio.value) {
    audio.value.pause()
    audio.value.src = ''
    audio.value.volume = volume.value
  }
}

const playNext = () => playerState.playNext().catch(err => console.error('[Player] playNext error:', err))
const playPrev = () => playerState.playPrev().catch(err => console.error('[Player] playPrev error:', err))
const toggleShuffle = () => playerState.toggleShuffle()
const toggleRepeat = () => playerState.toggleRepeat()

const handleTrackEnd = async () => {
  if (playerState.repeat === 'one') {
    audio.value.currentTime = 0
    audio.value.play()
  } else if (playerState.queue.length > 1 && (playerState.repeat === 'all' || playerState.currentIndex < playerState.queue.length - 1)) {
    await playNext()
  } else {
    isPlaying.value = false
  }
}

// ==================== Media Session API (мобильные / lock screen) ====================

const updateMediaSessionMetadata = () => {
  if (!('mediaSession' in navigator) || !currentTrack.value) return

  const art = currentTrack.value.albumCoverUrl
    ? [{ src: currentTrack.value.albumCoverUrl, sizes: '512x512', type: 'image/jpeg' }]
    : []

  navigator.mediaSession.metadata = new MediaMetadata({
    title: currentTrack.value.title || 'Неизвестный трек',
    artist: currentTrack.value.artist || 'Неизвестный исполнитель',
    album: currentTrack.value.album || '',
    artwork: art,
  })
}

const setupMediaSessionActions = () => {
  if (!('mediaSession' in navigator)) return

  const actions = {
    play: () => { if (!isPlaying.value) togglePlay() },
    pause: () => { if (isPlaying.value) togglePlay() },
    previoustrack: () => playPrev(),
    nexttrack: () => playNext(),
  }

  for (const [action, handler] of Object.entries(actions)) {
    try {
      navigator.mediaSession.setActionHandler(action, handler)
    } catch (err) {
      console.warn(`[MediaSession] Action "${action}" not supported:`, err)
    }
  }
}

const updateMediaSessionPositionState = () => {
  if (!('mediaSession' in navigator)) return

  try {
    navigator.mediaSession.setPositionState({
      duration: duration.value || 0,
      playbackRate: audio.value?.playbackRate || 1,
      position: currentTime.value || 0,
    })
  } catch (err) {
    // ignore
  }
}

onMounted(() => {
  window.addEventListener('play-track', handlePlayTrack)
  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
  window.addEventListener('player-reset', handlePlayerReset)
  window.addEventListener('player-toggle-pause', () => {
    togglePlay()
  })

  // Media Session API — инициализация
  if ('mediaSession' in navigator) {
    setupMediaSessionActions()
  }
})

onUnmounted(() => {
  window.removeEventListener('play-track', handlePlayTrack)
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseup', onMouseUp)
  window.removeEventListener('player-reset', handlePlayerReset)
  window.removeEventListener('player-toggle-pause', togglePlay)

  // Очистка Media Session
  if ('mediaSession' in navigator) {
    navigator.mediaSession.metadata = null
  }
})
</script>

<template>
  <Teleport to="body">
  <div v-if="currentTrack" ref="playerEl" :class="['player', { fullscreen, 'is-closing': isClosing }]" @click="handlePlayerClick" @touchstart.passive="onTouchStart" @touchend="onTouchEnd">
    <audio
      ref="audio"
      @timeupdate="onTimeUpdate"
      @ended="handleTrackEnd"
      preload="auto"
      playsinline
    />

    <button v-if="fullscreen" @click.stop="toggleFullscreen" class="fs-close">
      <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <path d="M6 6l12 12M18 6L6 18"/>
      </svg>
    </button>

    <!-- Mini player -->
    <div v-if="!fullscreen" class="mini-content">
      <div class="track-info">
        <div class="track-art" :class="{ 'has-cover': currentTrack.albumCoverUrl }">
          <img v-if="currentTrack.albumCoverUrl" :src="currentTrack.albumCoverUrl" alt="" />
          <span v-else>♪</span>
        </div>
        <div class="track-details">
          <span class="track-title">{{ currentTrack.title }}</span>
          <span class="track-artist">{{ currentTrack.artist || 'Неизвестный исполнитель' }}</span>
        </div>
        <FavoriteButton :track-id="currentTrack.id" :size="20" />
        <DislikeButton :track-id="currentTrack.id" :size="20" />
      </div>

      <div class="player-controls">
        <button @click="toggleShuffle" class="ctrl-btn" :class="{ active: shuffle }">
          <svg width="16" height="16" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
            <path d="M1 4h4l4 5-4 5H1"/><path d="M17 4h-4l-2.5 3.25"/><path d="M14.5 10.75L17 14h-4"/><path d="M15 2l2 2-2 2"/><path d="M15 12l2 2-2 2"/>
          </svg>
        </button>
        <button @click="playPrev" class="ctrl-btn">
          <svg width="14" height="14" viewBox="0 0 16 16" fill="currentColor">
            <rect x="1" y="3" width="2" height="10" rx="0.5"/><path d="M14 2.5v11a0.5 0.5 0 01-.78.42l-8-5.5a0.5 0.5 0 010-.84l8-5.5a0.5 0.5 0 01.78.42z"/>
          </svg>
        </button>
        <button @click="togglePlay" class="play-btn">
          <svg v-if="isPlaying" width="18" height="18" viewBox="0 0 18 18" fill="currentColor"><rect x="3" y="2" width="4" height="14" rx="1"/><rect x="11" y="2" width="4" height="14" rx="1"/></svg>
          <svg v-else width="18" height="18" viewBox="0 0 18 18" fill="currentColor"><path d="M4 2.5v13a1 1 0 001.5.8l10-6.5a1 1 0 000-1.6l-10-6.5A1 1 0 004 2.5z"/></svg>
        </button>
        <button @click="playNext" class="ctrl-btn">
          <svg width="14" height="14" viewBox="0 0 16 16" fill="currentColor">
            <rect x="13" y="3" width="2" height="10" rx="0.5"/><path d="M2 2.5v11a0.5 0.5 0 00.78.42l8-5.5a0.5 0.5 0 000-.84l-8-5.5a0.5 0.5 0 00-.78.42z"/>
          </svg>
        </button>
        <button @click="toggleRepeat" class="ctrl-btn" :class="{ active: repeat }">
          <svg width="16" height="16" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
            <path d="M14 5H5a3 3 0 00-3 3v0a3 3 0 003 3h9"/><path d="M4 5l2-2M4 5l2 2"/><path d="M4 11h9a3 3 0 003-3v0a3 3 0 00-3-3H4"/><path d="M14 11l-2-2M14 11l-2 2"/>
          </svg>
          <span v-if="repeat === 'one'" class="repeat-badge">1</span>
        </button>
      </div>

      <div class="player-progress">
        <span class="time">{{ formatTime(currentTime) }}</span>
        <div class="progress-bar" ref="progressBar" @mousedown="onProgressMouseDown" @touchstart.passive="onTouchStartProgress" @touchmove="onTouchMoveProgress" @touchend="onTouchEndProgress" @mouseenter="showProgressThumb = true" @mouseleave="showProgressThumb = false">
          <div class="progress-bg"></div>
          <div class="progress-fill" :style="{ width: `${duration ? (currentTime / duration) * 100 : 0}%` }"></div>
          <div class="progress-thumb" :class="{ visible: showProgressThumb }" :style="{ left: `${duration ? (currentTime / duration) * 100 : 0}%` }"></div>
        </div>
        <span class="time">{{ formatTime(duration) }}</span>
      </div>

      <div class="volume-control">
        <span class="volume-icon" @click="toggleMute">
          <svg v-if="isMuted" width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><path d="M10 3L6 7H2v4h4l4 4V3z"/><line x1="13" y1="13" x2="16" y2="5"/><line x1="16" y1="13" x2="13" y2="5"/></svg>
          <svg v-else width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M10 3L6 7H2v4h4l4 4V3z"/><path d="M13.5 7.5a3.5 3.5 0 010 3"/><path d="M15.5 5.5a6.5 6.5 0 010 7"/></svg>
        </span>
        <div class="volume-bar" ref="volumeBar" @mousedown="onVolumeMouseDown" @touchstart.passive="onTouchStartVolume" @touchmove="onTouchMoveVolume" @touchend="onTouchEndVolume" @mouseenter="showVolumeThumb = true" @mouseleave="showVolumeThumb = false">
          <div class="volume-bg"></div>
          <div class="volume-fill" :style="{ width: `${(isMuted ? 0 : volume) * 100}%` }"></div>
          <div class="volume-thumb" :class="{ visible: showVolumeThumb }" :style="{ left: `${(isMuted ? 0 : volume) * 100}%` }"></div>
        </div>
      </div>
    </div>

    <!-- Fullscreen mode -->
    <div v-else class="fs-layout">
      <div class="fs-cover">
        <div v-if="currentTrack.albumCoverUrl" class="fs-cover-img" :style="{ backgroundImage: `url(${currentTrack.albumCoverUrl})` }"></div>
        <div v-else class="fs-cover-placeholder"><span>♪</span></div>
      </div>

      <div class="fs-track-info">
        <span class="fs-title">{{ currentTrack.title }}</span>
        <span class="fs-artist">{{ currentTrack.artist || 'Неизвестный исполнитель' }}</span>
      </div>

      <div class="fs-progress">
        <span class="time">{{ formatTime(currentTime) }}</span>
        <div class="progress-bar" ref="progressBar" @mousedown="onProgressMouseDown" @touchstart.passive="onTouchStartProgress" @touchmove="onTouchMoveProgress" @touchend="onTouchEndProgress">
          <div class="progress-bg"></div>
          <div class="progress-fill" :style="{ width: `${duration ? (currentTime / duration) * 100 : 0}%` }"></div>
          <div class="progress-thumb" :class="{ visible: showProgressThumb }" :style="{ left: `${duration ? (currentTime / duration) * 100 : 0}%` }"></div>
        </div>
        <span class="time">{{ formatTime(duration) }}</span>
      </div>

      <div class="fs-controls">
        <div class="fs-fav-left">
          <FavoriteButton 
            :track-id="currentTrack.id" 
            :size="32" 
            :show-count="true" 
            :count="currentTrack.likesCount || 0" 
          />
        </div>
        <div class="fs-main-controls">
          <button @click="toggleShuffle" class="ctrl-btn" :class="{ active: shuffle }">
            <svg width="20" height="20" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M1 4h4l4 5-4 5H1"/><path d="M17 4h-4l-2.5 3.25"/><path d="M14.5 10.75L17 14h-4"/><path d="M15 2l2 2-2 2"/><path d="M15 12l2 2-2 2"/></svg>
          </button>
          <button @click="playPrev" class="ctrl-btn">
            <svg width="18" height="18" viewBox="0 0 16 16" fill="currentColor"><rect x="1" y="3" width="2" height="10" rx="0.5"/><path d="M14 2.5v11a0.5 0.5 0 01-.78.42l-8-5.5a0.5 0.5 0 010-.84l8-5.5a0.5 0.5 0 01.78.42z"/></svg>
          </button>
          <button @click="togglePlay" class="fs-play-btn">
            <svg v-if="isPlaying" width="24" height="24" viewBox="0 0 18 18" fill="currentColor"><rect x="3" y="2" width="4" height="14" rx="1"/><rect x="11" y="2" width="4" height="14" rx="1"/></svg>
            <svg v-else width="24" height="24" viewBox="0 0 18 18" fill="currentColor"><path d="M4 2.5v13a1 1 0 001.5.8l10-6.5a1 1 0 000-1.6l-10-6.5A1 1 0 004 2.5z"/></svg>
          </button>
          <button @click="playNext" class="ctrl-btn">
            <svg width="18" height="18" viewBox="0 0 16 16" fill="currentColor"><rect x="13" y="3" width="2" height="10" rx="0.5"/><path d="M2 2.5v11a0.5 0.5 0 00.78.42l8-5.5a0.5 0.5 0 000-.84l-8-5.5a0.5 0.5 0 00-.78.42z"/></svg>
          </button>
          <button @click="toggleRepeat" class="ctrl-btn" :class="{ active: repeat }">
            <svg width="20" height="20" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M14 5H5a3 3 0 00-3 3v0a3 3 0 003 3h9"/><path d="M4 5l2-2M4 5l2 2"/><path d="M4 11h9a3 3 0 003-3v0a3 3 0 00-3-3H4"/><path d="M14 11l-2-2M14 11l-2 2"/></svg>
            <span v-if="repeat === 'one'" class="repeat-badge">1</span>
          </button>
        </div>
        <div class="fs-fav-right">
          <DislikeButton 
            :track-id="currentTrack.id" 
            :size="32" 
            :show-count="true" 
            :count="currentTrack.dislikesCount || 0" 
          />
        </div>
      </div>
    </div>
  </div>
  </Teleport>
</template>

<style scoped>
.player {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: rgba(15, 12, 41, 0.95);
  backdrop-filter: blur(20px);
  border-top: 1px solid rgba(79, 195, 247, 0.1);
  padding: 14px 20px calc(14px + env(safe-area-inset-bottom, 0px));
  z-index: 100;
  animation: slideUp 0.3s ease;
  box-shadow: 0 -4px 30px rgba(0, 0, 0, 0.3);
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(100%);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Fullscreen mode */
.player.fullscreen {
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(180deg, #0f0c29 0%, #1a1a3e 50%, #24243e 100%);
  border-top: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  animation: fsSlideUp 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  overflow-y: auto;
}

@keyframes fsSlideUp {
  from {
    opacity: 0;
    transform: translateY(100%);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fsSlideDown {
  from {
    opacity: 1;
    transform: translateY(0);
  }
  to {
    opacity: 0;
    transform: translateY(100%);
  }
}

.player.fullscreen.is-closing {
  animation: fsSlideDown 0.35s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}

.fs-close {
  position: absolute;
  top: 16px;
  right: 16px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  color: #e0e0e0;
  padding: 8px;
  border-radius: 50%;
  z-index: 10;
}

.fs-close:hover {
  background: rgba(255, 255, 255, 0.15);
}

.fs-layout {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px 30px;
  gap: 20px;
  max-height: 100vh;
  overflow-y: auto;
}

.fs-cover {
  width: 100%;
  max-width: 300px;
  aspect-ratio: 1;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}

.fs-cover-img {
  width: 100%;
  height: 100%;
  background-size: cover;
  background-position: center;
}

.fs-cover-placeholder {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1a237e, #0d47a1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 80px;
  color: rgba(255, 255, 255, 0.3);
}

.fs-track-info {
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.fs-title {
  font-size: 22px;
  font-weight: 700;
  color: #e0e0e0;
}

.fs-artist {
  font-size: 15px;
  color: #9e9e9e;
}

.fs-progress {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 80%;
  max-width: 400px;
}

.fs-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  width: 100%;
  max-width: 400px;
}

.fs-fav-left,
.fs-fav-right {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 60px;
}

.fs-main-controls {
  display: flex;
  align-items: center;
  gap: 16px;
}

.fs-play-btn {
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  color: #ffffff;
  border-radius: 50%;
  width: 56px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  box-shadow: 0 6px 20px rgba(41, 182, 246, 0.4);
  transition: all 0.2s;
}

.fs-play-btn:hover {
  transform: scale(1.08);
  box-shadow: 0 8px 28px rgba(41, 182, 246, 0.5);
}

.fs-play-btn:active {
  transform: scale(0.95);
}

/* Mini player layout */
.mini-content {
  max-width: 1200px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr auto 1fr 150px;
  gap: 20px;
  align-items: center;
}

.track-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.track-art {
  width: 48px;
  height: 48px;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  color: white;
  flex-shrink: 0;
  overflow: hidden;
}

.track-art:not(.has-cover) {
  animation: pulse 2s ease-in-out infinite;
}

.track-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
    box-shadow: 0 4px 12px rgba(41, 182, 246, 0.3);
  }
  50% {
    transform: scale(1.05);
    box-shadow: 0 12px 24px rgba(41, 182, 246, 0.4);
  }
}

.track-details {
  display: flex;
  flex-direction: column;
}

.track-title {
  font-weight: 600;
  color: #e0e0e0;
  font-size: 14px;
}

.track-artist {
  font-size: 12px;
  color: #9e9e9e;
}

.player-controls {
  display: flex;
  align-items: center;
  gap: 12px;
}

.ctrl-btn {
  background: transparent;
  color: #9e9e9e;
  padding: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.2s;
  position: relative;
  min-width: 36px;
  min-height: 36px;
}

.ctrl-btn:hover {
  color: #e0e0e0;
  background: rgba(255, 255, 255, 0.08);
}

.ctrl-btn.active {
  color: #4fc3f7;
}

.ctrl-btn.active:hover {
  background: rgba(79, 195, 247, 0.12);
}

.repeat-badge {
  position: absolute;
  font-size: 9px;
  font-weight: 700;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  color: #4fc3f7;
  pointer-events: none;
}

.play-btn {
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  color: #ffffff;
  border-radius: 50%;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  box-shadow: 0 4px 15px rgba(41, 182, 246, 0.3);
}

.play-btn:hover {
  transform: scale(1.08);
  box-shadow: 0 6px 20px rgba(41, 182, 246, 0.5);
}

.play-btn:active {
  transform: scale(0.95);
}

.player-progress {
  display: flex;
  align-items: center;
  gap: 10px;
}

.time {
  font-size: 12px;
  color: #9e9e9e;
  min-width: 40px;
  font-variant-numeric: tabular-nums;
  user-select: none;
  -webkit-user-select: none;
}

.progress-bar {
  flex: 1;
  height: 6px;
  position: relative;
  cursor: pointer;
  border-radius: 3px;
  transition: height 0.15s;
  user-select: none;
  -webkit-user-select: none;
}

.progress-bar:hover {
  height: 8px;
}

.progress-bar:hover .progress-thumb {
  opacity: 1;
  transform: translateX(-50%) scale(1);
}

.progress-bg {
  position: absolute;
  inset: 0;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 3px;
}

.progress-fill {
  position: absolute;
  height: 100%;
  background: linear-gradient(90deg, #29b6f6, #4fc3f7);
  border-radius: 3px;
  transition: width 0.1s linear;
}

.progress-thumb {
  position: absolute;
  top: 50%;
  width: 14px;
  height: 14px;
  background: #4fc3f7;
  border-radius: 50%;
  transform: translateX(-50%) scale(0.8);
  opacity: 0;
  transition: all 0.15s;
  box-shadow: 0 2px 8px rgba(79, 195, 247, 0.5);
  pointer-events: none;
  z-index: 2;
}

.volume-control {
  display: flex;
  align-items: center;
  gap: 10px;
}

.volume-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  user-select: none;
  transition: transform 0.15s;
  color: #e0e0e0;
}

.volume-icon:hover {
  transform: scale(1.15);
}

.volume-bar {
  width: 100px;
  height: 6px;
  position: relative;
  cursor: pointer;
  border-radius: 3px;
  transition: height 0.15s;
  user-select: none;
  -webkit-user-select: none;
}

.volume-bar:hover {
  height: 8px;
}

.volume-bar:hover .volume-thumb {
  opacity: 1;
  transform: translateX(-50%) scale(1);
}

.volume-bg {
  position: absolute;
  inset: 0;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 3px;
}

.volume-fill {
  position: absolute;
  height: 100%;
  background: linear-gradient(90deg, #29b6f6, #4fc3f7);
  border-radius: 3px;
}

.volume-thumb {
  position: absolute;
  top: 50%;
  width: 14px;
  height: 14px;
  background: #4fc3f7;
  border-radius: 50%;
  transform: translateX(-50%) scale(0.8);
  opacity: 0;
  transition: all 0.15s;
  box-shadow: 0 2px 8px rgba(79, 195, 247, 0.5);
  pointer-events: none;
  z-index: 2;
}

@media (max-width: 768px) {
  .player {
    padding: 10px 12px;
  }

  .mini-content {
    grid-template-columns: auto 1fr auto;
    gap: 10px;
  }

  .track-info {
    gap: 8px;
    min-width: 0;
  }

  .track-art {
    width: 40px;
    height: 40px;
  }

  .track-details {
    min-width: 0;
  }

  .track-title {
    font-size: 13px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    display: block;
    max-width: 100%;
  }

  .track-artist {
    font-size: 11px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    display: block;
    max-width: 100%;
  }

  .player-controls {
    gap: 4px;
    justify-content: center;
  }

  .ctrl-btn {
    min-width: 28px;
    min-height: 28px;
    padding: 4px;
  }

  .ctrl-btn svg {
    width: 14px;
    height: 14px;
  }

  .play-btn {
    width: 36px;
    height: 36px;
  }

  .play-btn svg {
    width: 16px;
    height: 16px;
  }

  .volume-control {
    display: none;
  }

  .player-progress {
    grid-column: 1 / -1;
    margin-top: 4px;
  }

  .time {
    font-size: 11px;
    min-width: 32px;
  }

  .fs-layout {
    padding: 50px 16px 24px;
    gap: 16px;
  }

  .fs-cover {
    max-width: 240px;
  }

  .fs-title {
    font-size: 18px;
  }

  .fs-artist {
    font-size: 13px;
  }

  .fs-controls {
    gap: 12px;
  }

  .fs-main-controls {
    gap: 12px;
  }

  .fs-play-btn {
    width: 48px;
    height: 48px;
  }

  .fs-play-btn svg {
    width: 20px;
    height: 20px;
  }
}
</style>

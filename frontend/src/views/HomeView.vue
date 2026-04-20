<script setup>
import { ref, onMounted, computed, onUnmounted } from 'vue'
import { tracks as tracksApi, auth } from '../api'
import { playerState } from '../playerStore'
import TrackEdit from '../components/TrackEdit.vue'

const PAGE_SIZE = 30

const tracks = ref([])
const loading = ref(true)
const loadingMore = ref(false)
const editingTrack = ref(null)
const recLoading = ref(false)
const recQueue = ref([])
const recExcludedIds = ref(new Set())
const isLoggedIn = ref(false)
const isAdmin = ref(false)
const currentPage = ref(0)
const hasNext = ref(false)
const totalElements = ref(0)
const isAllLoaded = ref(false)
const isRecPlaying = computed(() => {
  return playerState.isPlaying && recQueue.value.length > 0 &&
    recQueue.value.some(t => t.id === playerState.currentTrack?.id)
})

const checkAuth = () => {
  isLoggedIn.value = !!localStorage.getItem('token')
}

const checkAdminStatus = async () => {
  const userId = localStorage.getItem('userId')
  if (!userId) {
    isAdmin.value = false
    return
  }
  try {
    const response = await auth.checkAdmin(userId)
    isAdmin.value = response.data.isAdmin
  } catch {
    isAdmin.value = false
  }
}

const loadTracksBatch = async (reset = false) => {
  if (reset) {
    tracks.value = []
    currentPage.value = 0
    isAllLoaded.value = false
    loading.value = true
  }

  try {
    if (reset) {
      loading.value = true
    } else {
      loadingMore.value = true
    }

    const response = await tracksApi.getPaginated(currentPage.value, PAGE_SIZE)
    const newTracks = response.data.tracks || []
    
    if (reset) {
      tracks.value = newTracks
    } else {
      tracks.value = [...tracks.value, ...newTracks]
    }

    hasNext.value = response.data.hasNext
    totalElements.value = response.data.totalElements
    isAllLoaded.value = !hasNext.value
    currentPage.value++
  } catch (error) {
    console.error('Error loading tracks:', error)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const loadMore = () => {
  if (!loadingMore.value && hasNext.value) {
    loadTracksBatch(false)
  }
}

// Intersection Observer для бесконечной прокрутки
let observer = null
const sentinelRef = ref(null)

const setupObserver = () => {
  if (observer) observer.disconnect()
  observer = new IntersectionObserver((entries) => {
    if (entries[0].isIntersecting && !isAllLoaded.value && !loadingMore.value) {
      loadMore()
    }
  }, { rootMargin: '400px' })
  
  if (sentinelRef.value) {
    observer.observe(sentinelRef.value)
  }
}

onMounted(async () => {
  checkAuth()
  await checkAdminStatus()
  await loadTracksBatch(true)
  setupObserver()

  // Слушаем изменения авторизации
  window.addEventListener('auth-change', () => {
    checkAuth()
    checkAdminStatus()
    loadTracksBatch(true)
  })

  // Автоподгрузка рекомендаций при окончании очереди
  window.addEventListener('rec-queue-ending', () => {
    if (recQueue.value.length > 0 && !recLoading.value) {
      loadRecommendations()
    }
  })

  // Предзагрузка рекомендаций при приближении к концу очереди
  window.addEventListener('track-next', () => {
    if (recQueue.value.length === 0 || recLoading.value) return

    // Сколько треков осталось до конца очереди
    const remaining = recQueue.value.length - (playerState.currentIndex + 1)

    // Если осталось меньше 10 треков — подгружаем ещё
    if (remaining < 10) {
      loadRecommendations()
    }
  })
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})

const loadTracks = async () => {
  await loadTracksBatch(true)
  setupObserver()
}

const playTrack = (track) => {
  const currentTracks = tracks.value
  const index = currentTracks.findIndex(t => t.id === track.id)
  playerState.playTrack(track, currentTracks, index)
}

const loadRecommendations = async () => {
  recLoading.value = true
  try {
    const excludeIds = Array.from(recExcludedIds.value)
    const response = excludeIds.length === 0
      ? await tracksApi.getRecommendations()
      : await tracksApi.getRecommendationsMore(excludeIds)

    if (response.data && response.data.length > 0) {
      const newTracks = response.data
      // Добавляем новые треки к очереди
      recQueue.value = [...recQueue.value, ...newTracks]
      // Добавляем их ID в исключения
      newTracks.forEach(t => recExcludedIds.value.add(t.id))

      // Обновляем очередь плеера, если он уже играет рекомендации
      if (isRecPlaying.value || recQueue.value.length > newTracks.length) {
        // Пересчитываем индекс текущего трека в обновлённой очереди
        const currentIdx = recQueue.value.findIndex(t => t.id === playerState.currentTrack?.id)
        playerState.queue = [...recQueue.value]
        if (currentIdx >= 0) {
          playerState.currentIndex = currentIdx
        }
      } else {
        // Первая загрузка — начинаем играть
        playerState.playTrack(newTracks[0], recQueue.value, 0)
      }
    }
  } catch (e) {
    console.error('Recommendations error:', e)
  } finally {
    recLoading.value = false
  }
}

const toggleRec = () => {
  if (recQueue.value.length === 0) {
    loadRecommendations()
  } else if (isRecPlaying.value) {
    playerState.togglePause()
  } else {
    // Resume playing
    if (recQueue.value.length > 0 && playerState.currentTrack) {
      const currentIdx = recQueue.value.findIndex(t => t.id === playerState.currentTrack?.id)
      playerState.playTrack(playerState.currentTrack, recQueue.value, currentIdx >= 0 ? currentIdx : 0)
    } else {
      playerState.playTrack(recQueue.value[0], recQueue.value, 0)
    }
  }
}

const formatPlayCount = (count) => {
  if (!count || count === 0) return '0'
  if (count >= 1000000) {
    return (count / 1000000).toFixed(1).replace('.0', '') + 'M'
  }
  if (count >= 1000) {
    return (count / 1000).toFixed(1).replace('.0', '') + 'K'
  }
  return count.toString()
}
</script>

<template>
  <div class="home">
    <div class="hero">
      <h1 class="title">
        <span class="gradient-text">BoMusic</span>
      </h1>
      <p class="subtitle">Открой для себя мир музыки</p>
    </div>
    
    <section class="tracks-section">
      <button @click="toggleRec" class="btn-rec" :disabled="recLoading">
        <svg v-if="isRecPlaying" width="20" height="20" viewBox="0 0 20 20" fill="currentColor">
          <rect x="4" y="3" width="4" height="14" rx="1"/>
          <rect x="12" y="3" width="4" height="14" rx="1"/>
        </svg>
        <svg v-else-if="recLoading" width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="10" cy="10" r="8" stroke-dasharray="5 3">
            <animateTransform attributeName="transform" type="rotate" from="0 10 10" to="360 10 10" dur="1s" repeatCount="indefinite"/>
          </circle>
        </svg>
        <svg v-else width="20" height="20" viewBox="0 0 20 20" fill="currentColor">
          <path d="M5 2.5v15a1 1 0 001.5.86l12-7.5a1 1 0 000-1.72L6.5 1.64A1 1 0 005 2.5z"/>
        </svg>
        {{ recLoading ? 'Подбираем...' : 'Умная подборка' }}
      </button>
      
      <h2 class="section-title">
        <svg class="title-icon" width="28" height="28" viewBox="0 0 28 28" fill="none">
          <path d="M14 3a11 11 0 100 22 11 11 0 000-22z" stroke="#4fc3f7" stroke-width="1.5" fill="none"/>
          <path d="M11 9v10l8-5-8-5z" fill="#4fc3f7"/>
        </svg>
        Все треки
      </h2>

      <div v-if="loading" class="loading">
        <div class="loading-spinner"></div>
        <p>Загрузка...</p>
      </div>

      <div v-else-if="tracks.length === 0" class="empty">
        <svg class="empty-icon" width="64" height="64" viewBox="0 0 64 64" fill="none">
          <path d="M32 8a24 24 0 100 48 24 24 0 000-48z" stroke="rgba(79,195,247,0.3)" stroke-width="2"/>
          <path d="M26 22v20l16-10-16-10z" fill="rgba(79,195,247,0.4)"/>
        </svg>
        <p>Треков пока нет. Загляните позже!</p>
      </div>

      <div v-else class="tracks-grid">
        <div
          v-for="(track, index) in tracks"
          :key="track.id"
          class="track-card"
          :style="{ animationDelay: `${Math.min(index * 0.05, 0.5)}s` }"
        >
          <div class="track-cover" @click="playTrack(track)">
            <div v-if="track.albumCoverUrl" class="cover-image" :style="{ backgroundImage: `url(${track.albumCoverUrl})` }"></div>
            <div v-else class="cover-gradient"></div>
            <svg v-if="!track.albumCoverUrl" class="music-icon" width="48" height="48" viewBox="0 0 48 48" fill="rgba(255,255,255,0.25)">
              <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
            </svg>
          </div>
          <div class="track-info">
            <h3>{{ track.title }}</h3>
            <p class="artist">{{ track.artist || 'Неизвестный исполнитель' }}</p>
            <p v-if="track.album" class="album">{{ track.album }}</p>
            <p class="plays-count">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
                <path d="M3 18v-6a9 9 0 0118 0v6"/>
                <path d="M21 19a2 2 0 01-2 2h-1a2 2 0 01-2-2v-3a2 2 0 012-2h3zM3 19a2 2 0 002 2h1a2 2 0 002-2v-3a2 2 0 00-2-2H3z"/>
              </svg>
              {{ formatPlayCount(track.playCount) }}
            </p>
          </div>
          <div v-if="isAdmin" class="track-edit" @click.stop="editingTrack = track">
            <svg width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12.5 2.5l3 3L5 16H2v-3L12.5 2.5z"/>
            </svg>
          </div>
        </div>
      </div>

      <!-- Sentinel для бесконечной прокрутки -->
      <div v-if="!isAllLoaded" ref="sentinelRef" class="load-more-sentinel">
        <div class="loading-spinner"></div>
      </div>
      <div v-else-if="isAllLoaded && tracks.length > 0" class="all-loaded">
        <svg width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M4 10l4 4 8-8"/>
        </svg>
        Все треки загружены ({{ totalElements }})
      </div>
    </section>

    <TrackEdit v-if="editingTrack" :track="editingTrack" :is-admin="isAdmin" @close="editingTrack = null" @updated="editingTrack = null; loadTracks()" />
  </div>
</template>

<style scoped>
.home {
  padding: 20px 0;
  animation: fadeIn 0.6s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.hero {
  text-align: center;
  padding: 40px 0 60px;
  position: relative;
}

.hero::before {
  content: '';
  position: absolute;
  top: -20px;
  left: 50%;
  transform: translateX(-50%);
  width: 200px;
  height: 200px;
  background: radial-gradient(circle, rgba(41, 182, 246, 0.15) 0%, transparent 70%);
  border-radius: 50%;
  z-index: -1;
}

.title {
  font-size: 64px;
  margin-bottom: 16px;
  letter-spacing: 2px;
}

.gradient-text {
  background: linear-gradient(135deg, #29b6f6 0%, #81d4fa 30%, #4fc3f7 60%, #03a9f4 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  animation: shimmer 3s ease-in-out infinite;
  background-size: 200% 200%;
}

@keyframes shimmer {
  0%, 100% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
}

.subtitle {
  color: #9e9e9e;
  font-size: 20px;
  font-weight: 300;
  letter-spacing: 1px;
}

.tracks-section {
  margin-top: 20px;
}

.section-title {
  font-size: 28px;
  margin-bottom: 24px;
  display: flex;
  align-items: center;
  gap: 12px;
  color: #e0e0e0;
}

.btn-rec {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.1) 0%, rgba(79, 195, 247, 0.1) 100%);
  color: #4fc3f7;
  font-size: 18px;
  font-weight: 600;
  padding: 14px 32px;
  border-radius: 24px;
  margin: 0 auto 24px;
  border: 1px solid rgba(79, 195, 247, 0.2);
  box-shadow: 0 4px 15px rgba(41, 182, 246, 0.15);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
}

.btn-rec::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.2) 0%, rgba(2, 136, 209, 0.2) 100%);
  opacity: 0;
  transition: opacity 0.3s;
}

.btn-rec:hover:not(:disabled)::before {
  opacity: 1;
}

.btn-rec:hover:not(:disabled) {
  color: #81d4fa;
  box-shadow: 0 6px 25px rgba(41, 182, 246, 0.3);
  transform: translateY(-2px);
  border-color: rgba(79, 195, 247, 0.4);
}

.btn-rec:active:not(:disabled) {
  transform: translateY(0) scale(0.98);
}

.btn-rec:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-rec svg {
  position: relative;
  z-index: 1;
}

.title-icon {
  display: inline-block;
  animation: bounce 2s ease-in-out infinite;
}

@keyframes bounce {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}

.loading {
  text-align: center;
  padding: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  color: #9e9e9e;
}

.loading-spinner {
  width: 48px;
  height: 48px;
  border: 3px solid rgba(79, 195, 247, 0.2);
  border-top-color: #29b6f6;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.empty {
  text-align: center;
  padding: 80px 40px;
  color: #9e9e9e;
}

.empty-icon {
  margin-bottom: 16px;
}

.tracks-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 24px;
}

.track-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(79, 195, 247, 0.08);
  animation: slideUp 0.5s ease both;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.track-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.1) 0%, transparent 50%);
  opacity: 0;
  transition: opacity 0.3s;
}

.track-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3), 0 0 30px rgba(41, 182, 246, 0.15);
  border-color: rgba(79, 195, 247, 0.2);
}

.track-card:hover::before {
  opacity: 1;
}

.track-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 14px;
}

.cover-gradient {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1a237e 0%, #0d47a1 30%, #01579b 60%, #006064 100%);
  position: absolute;
  transition: transform 0.4s;
}

.cover-image {
  width: 100%;
  height: 100%;
  background-size: cover;
  background-position: center;
  position: absolute;
  transition: transform 0.4s;
  pointer-events: none;
}

.track-card:hover .cover-gradient {
  transform: scale(1.05);
}

.music-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.track-info {
  position: relative;
  z-index: 1;
}

.track-info h3 {
  font-size: 16px;
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #e0e0e0;
}

.track-info .artist {
  font-size: 14px;
  color: #9e9e9e;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track-info .album {
  font-size: 12px;
  color: #757575;
  margin-top: 4px;
}

.track-info .plays-count {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #9e9e9e;
  margin-top: 6px;
  font-weight: 500;
}

.track-info .plays-count svg {
  opacity: 0.7;
}

.track-edit {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(10px);
  border-radius: 50%;
  color: #9e9e9e;
  cursor: pointer;
  transition: all 0.2s;
  opacity: 0;
}

.track-card:hover .track-edit {
  opacity: 1;
}

.track-edit:hover {
  background: rgba(79, 195, 247, 0.2);
  color: #4fc3f7;
}

.load-more-sentinel {
  display: flex;
  justify-content: center;
  padding: 40px;
  opacity: 0.7;
}

.all-loaded {
  text-align: center;
  padding: 32px;
  color: #4fc3f7;
  font-weight: 500;
  font-size: 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  background: rgba(79, 195, 247, 0.05);
  border-radius: 12px;
  margin-top: 16px;
}

.all-loaded svg {
  opacity: 0.8;
}

@media (max-width: 768px) {
  .title {
    font-size: 36px;
  }

  .subtitle {
    font-size: 16px;
  }

  .hero {
    padding: 20px 0 40px;
  }

  .tracks-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .btn-rec {
    font-size: 16px;
    padding: 12px 24px;
  }

  .track-card {
    padding: 12px;
  }

  .track-icon {
    font-size: 36px;
  }
}
</style>

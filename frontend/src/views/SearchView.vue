<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { tracks as tracksApi, artists as artistsApi } from '../api'
import { playerState } from '../playerStore'
import TrackEdit from '../components/TrackEdit.vue'
import ArtistEdit from '../components/ArtistEdit.vue'
import FavoriteButton from '../components/FavoriteButton.vue'
import DislikeButton from '../components/DislikeButton.vue'

const router = useRouter()
const route = useRoute()

const searchQuery = ref(route.query.q || '')
const results = ref([])
const artists = ref([])
const loading = ref(false)
const searched = ref(false)
const currentPage = ref(0)
const hasMore = ref(false)
const editingTrack = ref(null)
const editingArtist = ref(null)
const showArtistEdit = ref(false)
const isAdmin = ref(false)

const PAGE_SIZE = 20

const playTrack = (track) => {
  const index = results.value.findIndex(t => t.id === track.id)
  playerState.playTrack(track, results.value, index)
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

const checkAdmin = async () => {
  const userId = localStorage.getItem('userId')
  if (!userId) { isAdmin.value = false; return }
  try {
    const response = await import('../api').then(m => m.auth.checkAdmin(userId))
    isAdmin.value = response.data.isAdmin
  } catch {
    isAdmin.value = false
  }
}

const performSearch = async (append = false) => {
  if (!searchQuery.value.trim()) return

  if (!append) {
    currentPage.value = 0
    results.value = []
    artists.value = []
  }

  loading.value = true
  searched.value = true

  try {
    // Поиск авторов и треков параллельно
    const [artistsResponse, tracksResponse] = await Promise.all([
      artistsApi.search(searchQuery.value),
      tracksApi.search(searchQuery.value, currentPage.value, PAGE_SIZE)
    ])

    artists.value = artistsResponse.data || []
    const newTracks = tracksResponse.data || []

    if (append) {
      results.value = [...results.value, ...newTracks]
    } else {
      results.value = newTracks
    }

    hasMore.value = newTracks.length >= PAGE_SIZE
  } catch (e) {
    console.error('Search error:', e)
  } finally {
    loading.value = false
  }
}

const loadMore = () => {
  if (!loading.value && hasMore.value) {
    currentPage.value++
    performSearch(true)
  }
}

const openArtist = (artist) => {
  router.push(`/artist/${artist.id}`)
}

const openCreateArtist = () => {
  editingArtist.value = null
  showArtistEdit.value = true
}

const openEditArtist = (artist) => {
  editingArtist.value = artist
  showArtistEdit.value = true
}

const onArtistSaved = () => {
  showArtistEdit.value = false
  editingArtist.value = null
  performSearch()
}

// Intersection Observer для бесконечной прокрутки
let observer = null
const sentinelRef = ref(null)

const setupObserver = () => {
  if (observer) observer.disconnect()
  observer = new IntersectionObserver((entries) => {
    if (entries[0].isIntersecting && hasMore.value && !loading.value) {
      loadMore()
    }
  }, { rootMargin: '400px' })

  if (sentinelRef.value) {
    observer.observe(sentinelRef.value)
  }
}

onMounted(async () => {
  await checkAdmin()
  if (searchQuery.value.trim()) {
    performSearch()
  }
})

// Пересоздаём observer когда sentinel появляется в DOM
watch([hasMore, loading], async ([hm, ld]) => {
  if (hm && !ld) {
    await nextTick()
    setupObserver()
  }
})

watch(showArtistEdit, (val) => {
  if (!val) {
    editingArtist.value = null
  }
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})
</script>

<template>
  <div class="search-page">
    <div class="search-header">
      <h1 class="page-title">
        <svg class="title-icon" width="32" height="32" viewBox="0 0 32 32" fill="none" stroke="#4fc3f7" stroke-width="2" stroke-linecap="round">
          <circle cx="14" cy="14" r="10"/>
          <path d="M22 22l7 7"/>
        </svg>
        Поиск музыки
      </h1>

      <div class="search-box">
        <div class="search-input-wrapper">
          <svg class="search-icon" width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <circle cx="8" cy="8" r="6"/>
            <path d="M13 13l5 5"/>
          </svg>
          <input
            v-model="searchQuery"
            @keyup.enter="performSearch()"
            type="text"
            placeholder="Название трека или имя исполнителя..."
            class="search-input"
            autofocus
          />
        </div>
        <button @click="performSearch()" class="btn-search" :disabled="loading || !searchQuery.trim()">
          <svg v-if="loading" width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="10" cy="10" r="7" stroke-dasharray="4 3">
              <animateTransform attributeName="transform" type="rotate" from="0 10 10" to="360 10 10" dur="1s" repeatCount="indefinite"/>
            </circle>
          </svg>
          <svg v-else width="20" height="20" viewBox="0 0 20 20" fill="currentColor">
            <path d="M8 3a5 5 0 100 10A5 5 0 008 3z"/>
            <path d="M12 12l5 5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
          </svg>
        </button>
      </div>
    </div>

    <div v-if="searched && !loading && results.length === 0 && artists.length === 0 && !isAdmin" class="empty-results">
      <svg class="empty-icon" width="80" height="80" viewBox="0 0 80 80" fill="none" stroke="rgba(79,195,247,0.3)" stroke-width="2" stroke-linecap="round">
        <circle cx="34" cy="34" r="24"/>
        <path d="M52 52l20 20"/>
        <path d="M24 34h20" stroke-width="3"/>
      </svg>
      <p>Ничего не найдено по запросу «{{ searchQuery }}»</p>
      <p class="empty-hint">Попробуйте изменить запрос</p>
    </div>

    <!-- Секция авторов — показываем всегда когда поиск выполнен -->
    <div v-if="searched && !loading" class="artists-section">
      <div class="section-header">
        <h2 class="section-title">
          <svg class="section-icon" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#4fc3f7" stroke-width="2" stroke-linecap="round">
            <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/>
            <circle cx="12" cy="7" r="4"/>
          </svg>
          Исполнители
        </h2>
        <button v-if="isAdmin" @click="openCreateArtist" class="btn-add-artist">
          <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M8 3v10M3 8h10"/>
          </svg>
          Добавить
        </button>
      </div>

      <div v-if="artists.length > 0" class="artists-grid">
        <div
          v-for="artist in artists"
          :key="artist.id"
          class="artist-card"
          @click="openArtist(artist)"
        >
          <div class="artist-cover">
            <div v-if="artist.imageUrl" class="cover-image" :style="{ backgroundImage: `url(${artist.imageUrl})` }"></div>
            <div v-else class="cover-gradient"></div>
            <svg v-if="!artist.imageUrl" class="artist-icon" width="32" height="32" viewBox="0 0 24 24" fill="rgba(255,255,255,0.3)" stroke="none">
              <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/>
              <circle cx="12" cy="7" r="4"/>
            </svg>
          </div>
          <div class="artist-info">
            <h3>{{ artist.name }}</h3>
            <p v-if="artist.tracksCount" class="count">
              {{ artist.tracksCount }} {{ artist.tracksCount === 1 ? 'трек' : (artist.tracksCount < 5 ? 'трека' : 'треков') }}
            </p>
            <p v-else class="count no-tracks">Треков нет</p>
          </div>
          <div v-if="isAdmin" class="artist-actions" @click.stop>
            <button @click="openEditArtist(artist)" class="btn-edit-small" title="Редактировать">
              <svg width="14" height="14" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
                <path d="M12.5 2.5l3 3L5 16H2v-3L12.5 2.5z"/>
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div v-else class="no-artists">
        <svg class="no-artists-icon" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="rgba(79,195,247,0.3)" stroke-width="1.5" stroke-linecap="round">
          <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/>
          <circle cx="12" cy="7" r="4"/>
        </svg>
        <p v-if="!isAdmin">Исполнители не найдены</p>
        <p v-else>Исполнители не найдены. Создайте нового!</p>
      </div>
    </div>

    <!--Секция треков -->
    <div v-if="results.length > 0" class="tracks-section">
        <h2 class="section-title">
          <svg class="section-icon" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#4fc3f7" stroke-width="2" stroke-linecap="round">
            <path d="M9 18V5l12-2v13"/>
            <circle cx="6" cy="18" r="3"/>
            <circle cx="18" cy="16" r="3"/>
          </svg>
          Треки
        </h2>
        <div class="results-grid">
          <div
            v-for="(track, index) in results"
            :key="track.id"
            class="result-card"
            :style="{ animationDelay: `${Math.min(index * 0.03, 0.5)}s` }"
            @click="playTrack(track)"
          >
            <div class="result-cover">
              <div v-if="track.albumCoverUrl" class="cover-image" :style="{ backgroundImage: `url(${track.albumCoverUrl})` }"></div>
              <div v-else class="cover-gradient"></div>
              <svg v-if="!track.albumCoverUrl" class="music-icon" width="40" height="40" viewBox="0 0 48 48" fill="rgba(255,255,255,0.2)">
                <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
              </svg>
            </div>
            <div class="result-info">
              <h3>{{ track.title }}</h3>
              <p class="artist">{{ track.artist || 'Неизвестный исполнитель' }}</p>
              <p v-if="track.album" class="album">{{ track.album }}</p>
              <div class="result-stats">
                <span class="plays">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                    <path d="M3 18v-6a9 9 0 0118 0v6"/>
                    <path d="M21 19a2 2 0 01-2 2h-1a2 2 0 01-2-2v-3a2 2 0 012-2h3zM3 19a2 2 0 002 2h1a2 2 0 002-2v-3a2 2 0 00-2-2H3z"/>
                  </svg>
                  {{ formatPlayCount(track.playCount) }}
                </span>
              </div>
            </div>
            <div v-if="isAdmin" class="result-actions" @click.stop>
              <button @click="editingTrack = track" class="btn-edit">
                <svg width="16" height="16" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
                  <path d="M12.5 2.5l3 3L5 16H2v-3L12.5 2.5z"/>
                </svg>
              </button>
            </div>
          </div>
        </div>

        <!-- Sentinel для подгрузки -->
        <div v-if="hasMore && !loading" ref="sentinelRef" class="load-sentinel">
          <div class="loading-spinner"></div>
        </div>

        <div v-else-if="results.length > 0 && searched && !loading" class="all-loaded">
          Найдено треков: {{ results.length }}
        </div>
      </div>

    <TrackEdit v-if="editingTrack" :track="editingTrack" :is-admin="isAdmin" @close="editingTrack = null" />
    <ArtistEdit v-if="showArtistEdit" :artist="editingArtist" :is-admin="isAdmin" @close="showArtistEdit = false" @saved="onArtistSaved" />
  </div>
</template>

<style scoped>
.search-page {
  padding: 20px 0 60px;
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(15px); }
  to { opacity: 1; transform: translateY(0); }
}

.search-header {
  text-align: center;
  padding: 20px 0 40px;
}

.page-title {
  font-size: 36px;
  margin-bottom: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #e0e0e0;
}

.title-icon {
  display: inline-block;
}

.search-input-wrapper {
  position: relative;
  flex: 1;
}

.search-box {
  max-width: 600px;
  margin: 0 auto;
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  width: 100%;
  padding: 14px 18px 14px 48px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 16px;
  color: #fff;
  font-size: 16px;
  outline: none;
  transition: all 0.3s;
}

.search-input::placeholder {
  color: #888;
}

.search-input:focus {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(79, 195, 247, 0.4);
  box-shadow: 0 0 0 3px rgba(79, 195, 247, 0.1);
}

.search-icon {
  position: absolute;
  left: 16px;
  top: 50%;
  transform: translateY(-50%);
  color: #888;
  pointer-events: none;
  z-index: 2;
}

.btn-search {
  padding: 14px 24px;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.2), rgba(79, 195, 247, 0.2));
  border: 1px solid rgba(79, 195, 247, 0.3);
  border-radius: 16px;
  color: #4fc3f7;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
}

.btn-search:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.3), rgba(79, 195, 247, 0.3));
  border-color: rgba(79, 195, 247, 0.5);
  transform: translateY(-1px);
}

.btn-search:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.empty-results {
  text-align: center;
  padding: 60px 20px;
  color: #9e9e9e;
}

.empty-icon {
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-hint {
  font-size: 14px;
  color: #757575;
  margin-top: 8px;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 20px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.result-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(79, 195, 247, 0.08);
  animation: slideUp 0.4s ease both;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(25px); }
  to { opacity: 1; transform: translateY(0); }
}

.result-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 32px rgba(0, 0, 0, 0.3), 0 0 24px rgba(41, 182, 246, 0.12);
  border-color: rgba(79, 195, 247, 0.2);
}

.result-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 12px;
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

.result-card:hover .cover-gradient {
  transform: scale(1.05);
}

.music-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.result-info h3 {
  font-size: 15px;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #e0e0e0;
}

.result-info .artist {
  font-size: 13px;
  color: #9e9e9e;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.result-info .album {
  font-size: 12px;
  color: #757575;
  margin-top: 2px;
}

.result-stats .plays {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #9e9e9e;
  margin-top: 6px;
}

.result-actions {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
}

.btn-edit {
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
  border: none;
  padding: 0;
}

.btn-edit svg {
  display: block;
  width: 16px;
  height: 16px;
}

.btn-edit:hover {
  background: rgba(79, 195, 247, 0.2);
  color: #4fc3f7;
}

.load-sentinel {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid rgba(79, 195, 247, 0.2);
  border-top-color: #29b6f6;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.all-loaded {
  text-align: center;
  padding: 32px;
  color: #4fc3f7;
  font-weight: 500;
  font-size: 14px;
}

/* Секция авторов */
.artists-section {
  max-width: 1200px;
  margin: 0 auto 40px;
  padding: 0 20px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-title {
  font-size: 24px;
  color: #e0e0e0;
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
}

.section-icon {
  display: inline-block;
}

.btn-add-artist {
  padding: 8px 16px;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.2), rgba(79, 195, 247, 0.2));
  border: 1px solid rgba(79, 195, 247, 0.3);
  border-radius: 12px;
  color: #4fc3f7;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 500;
}

.btn-add-artist:hover {
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.3), rgba(79, 195, 247, 0.3));
  border-color: rgba(79, 195, 247, 0.5);
  transform: translateY(-1px);
}

.artists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 16px;
}

.artist-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(79, 195, 247, 0.08);
  animation: slideUp 0.4s ease both;
}

.artist-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 32px rgba(0, 0, 0, 0.3), 0 0 24px rgba(41, 182, 246, 0.12);
  border-color: rgba(79, 195, 247, 0.2);
}

.artist-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 12px;
}

.artist-cover .cover-gradient,
.artist-cover .cover-image {
  width: 100%;
  height: 100%;
  position: absolute;
  transition: transform 0.4s;
}

.artist-cover .cover-image {
  background-size: cover;
  background-position: center;
  pointer-events: none;
}

.artist-card:hover .cover-gradient {
  transform: scale(1.05);
}

.artist-cover .artist-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.artist-info h3 {
  font-size: 15px;
  margin: 0 0 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #e0e0e0;
}

.artist-info .count {
  font-size: 13px;
  color: #9e9e9e;
  margin: 0;
}

.artist-info .count.no-tracks {
  color: #757575;
  font-style: italic;
}

.artist-actions {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
}

.btn-edit-small {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(10px);
  border-radius: 50%;
  color: #9e9e9e;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
  padding: 0;
}

.btn-edit-small svg {
  display: block;
  width: 14px;
  height: 14px;
}

.btn-edit-small:hover {
  background: rgba(79, 195, 247, 0.2);
  color: #4fc3f7;
}

.no-artists {
  text-align: center;
  padding: 32px 20px;
  color: #757575;
  font-size: 14px;
}

.no-artists-icon {
  margin-bottom: 12px;
  opacity: 0.5;
}

.tracks-section {
  padding-top: 8px;
}

.tracks-section .results-grid {
  margin-top: 20px;
}

@media (max-width: 768px) {
  .page-title {
    font-size: 24px;
  }

  .artists-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .artist-card {
    padding: 12px;
  }

  .section-title {
    font-size: 20px;
  }

  .search-box {
    flex-direction: column;
    gap: 8px;
    padding: 0 16px;
  }

  .search-input {
    padding: 12px 16px 12px 42px;
    font-size: 15px;
  }

  .search-icon {
    left: 14px;
    width: 18px;
    height: 18px;
  }

  .btn-search {
    width: 100%;
    padding: 12px;
  }

  .results-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
    padding: 0 12px;
  }

  .result-card {
    padding: 12px;
  }

  .result-info h3 {
    font-size: 14px;
  }
}

@media (max-width: 480px) {
  .results-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { albums as albumsApi } from '../api'
import { playerState } from '../playerStore'
import FavoriteButton from '../components/FavoriteButton.vue'
import DislikeButton from '../components/DislikeButton.vue'

const route = useRoute()
const router = useRouter()

const album = ref(null)
const loading = ref(true)
const error = ref(null)

const albumId = computed(() => route.params.id)

const playTrack = (track) => {
  if (!album.value || !album.value.tracks) return
  const index = album.value.tracks.findIndex(t => t.id === track.id)
  playerState.playTrack(track, album.value.tracks, index)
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

const fetchAlbum = async () => {
  loading.value = true
  error.value = null
  try {
    const response = await albumsApi.getById(albumId.value)
    album.value = response.data
  } catch (e) {
    console.error('Failed to fetch album:', e)
    error.value = 'Не удалось загрузить информацию об альбоме'
  } finally {
    loading.value = false
  }
}

onMounted(fetchAlbum)
</script>

<template>
  <div class="album-page">
    <div v-if="loading" class="loading-state">
      <div class="loading-spinner"></div>
      <p>Загрузка...</p>
    </div>

    <div v-else-if="error" class="error-state">
      <svg class="error-icon" width="64" height="64" viewBox="0 0 64 64" fill="none" stroke="rgba(244,67,54,0.5)" stroke-width="2" stroke-linecap="round">
        <circle cx="32" cy="32" r="28"/>
        <path d="M32 20v16"/>
        <circle cx="32" cy="44" r="2" fill="rgba(244,67,54,0.5)"/>
      </svg>
      <p>{{ error }}</p>
      <button @click="router.push('/')" class="btn-primary">На главную</button>
    </div>

    <template v-else-if="album">
      <div class="album-header">
        <div class="album-cover">
          <div v-if="album.coverImageUrl" class="cover-image" :style="{ backgroundImage: `url(${album.coverImageUrl})` }"></div>
          <div v-else class="cover-gradient"></div>
        </div>
        <div class="album-info-overlay">
          <h1 class="album-title">{{ album.title }}</h1>
          <p class="album-artist">{{ album.artist }}</p>
          <p class="album-meta">
            {{ album.tracksCount }} {{ album.tracksCount === 1 ? 'трек' : (album.tracksCount < 5 ? 'трека' : 'треков') }}
          </p>
        </div>
      </div>

      <div v-if="album.tracks && album.tracks.length > 0" class="tracks-section">
        <h2 class="tracks-title">Треки</h2>
        <div class="tracks-list">
          <div
            v-for="(track, index) in album.tracks"
            :key="track.id"
            class="track-item"
            :style="{ animationDelay: `${index * 0.05}s` }"
            @click="playTrack(track)"
          >
            <div class="track-number">{{ index + 1 }}</div>
            <div class="track-cover">
              <div v-if="track.albumCoverUrl" class="cover-img" :style="{ backgroundImage: `url(${track.albumCoverUrl})` }"></div>
              <div v-else class="cover-gradient"></div>
              <svg v-if="!track.albumCoverUrl" class="music-icon" width="24" height="24" viewBox="0 0 48 48" fill="rgba(255,255,255,0.2)">
                <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
              </svg>
            </div>
            <div class="track-info">
              <h3>{{ track.title }}</h3>
              <div class="track-stats">
                <span class="plays">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                    <path d="M3 18v-6a9 9 0 0118 0v6"/>
                    <path d="M21 19a2 2 0 01-2 2h-1a2 2 0 01-2-2v-3a2 2 0 012-2h3zM3 19a2 2 0 002 2h1a2 2 0 002-2v-3a2 2 0 00-2-2H3z"/>
                  </svg>
                  {{ formatPlayCount(track.playCount) }}
                </span>
              </div>
            </div>
            <div class="track-actions" @click.stop>
              <FavoriteButton :track-id="track.id" />
              <DislikeButton :track-id="track.id" />
            </div>
          </div>
        </div>
      </div>

      <div v-else class="empty-tracks">
        <svg class="empty-icon" width="64" height="64" viewBox="0 0 48 48" fill="none" stroke="rgba(79,195,247,0.3)" stroke-width="2" stroke-linecap="round">
          <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
        </svg>
        <p>Треки пока не добавлены</p>
      </div>
    </template>
  </div>
</template>

<style scoped>
.album-page {
  padding: 20px 0 80px;
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(15px); }
  to { opacity: 1; transform: translateY(0); }
}

.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: #9e9e9e;
  text-align: center;
}

.loading-spinner {
  width: 48px;
  height: 48px;
  border: 3px solid rgba(79, 195, 247, 0.2);
  border-top-color: #29b6f6;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.error-icon {
  margin-bottom: 16px;
  opacity: 0.5;
}

.error-state p {
  font-size: 16px;
  margin-bottom: 20px;
}

.album-header {
  position: relative;
  width: 100%;
  max-width: 800px;
  margin: 0 auto 40px;
  display: flex;
  gap: 32px;
  align-items: flex-end;
  padding: 0 20px;
}

.album-cover {
  position: relative;
  width: 280px;
  height: 280px;
  border-radius: 16px;
  overflow: hidden;
  flex-shrink: 0;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.4);
  animation: slideUp 0.6s ease both;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}

.album-cover .cover-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
}

.album-cover .cover-gradient {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #1a237e 0%, #0d47a1 30%, #01579b 60%, #006064 100%);
}

.album-info-overlay {
  padding-bottom: 8px;
  animation: slideUp 0.6s ease both;
  animation-delay: 0.1s;
}

.album-title {
  font-size: 36px;
  font-weight: 800;
  color: #e0e0e0;
  margin: 0 0 8px;
}

.album-artist {
  font-size: 18px;
  color: #4fc3f7;
  margin: 0 0 8px;
}

.album-meta {
  font-size: 14px;
  color: #9e9e9e;
  margin: 0;
}

.tracks-section {
  max-width: 800px;
  margin: 0 auto;
  padding: 0 20px;
}

.tracks-title {
  font-size: 24px;
  color: #e0e0e0;
  margin-bottom: 20px;
}

.tracks-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.track-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid rgba(79, 195, 247, 0.08);
  animation: slideUp 0.4s ease both;
}

.track-item:hover {
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(79, 195, 247, 0.2);
  transform: translateX(4px);
}

.track-number {
  width: 32px;
  text-align: center;
  font-size: 14px;
  color: #757575;
  font-weight: 500;
  flex-shrink: 0;
}

.track-cover {
  position: relative;
  width: 56px;
  height: 56px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
}

.track-cover .cover-img,
.track-cover .cover-gradient {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
}

.track-cover .music-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.track-info {
  flex: 1;
  min-width: 0;
}

.track-info h3 {
  font-size: 15px;
  color: #e0e0e0;
  margin: 0 0 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track-stats .plays {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #9e9e9e;
}

.track-actions {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-shrink: 0;
}

.empty-tracks {
  text-align: center;
  padding: 60px 20px;
  color: #9e9e9e;
}

.empty-tracks .empty-icon {
  margin-bottom: 16px;
  opacity: 0.5;
}

@media (max-width: 768px) {
  .album-header {
    flex-direction: column;
    align-items: center;
    text-align: center;
    gap: 20px;
  }

  .album-cover {
    width: 220px;
    height: 220px;
  }

  .album-title {
    font-size: 28px;
  }

  .track-item {
    padding: 10px;
    gap: 12px;
  }

  .track-cover {
    width: 48px;
    height: 48px;
  }

  .track-number {
    width: 24px;
    font-size: 13px;
  }
}

@media (max-width: 480px) {
  .album-cover {
    width: 180px;
    height: 180px;
  }

  .album-title {
    font-size: 24px;
  }

  .album-artist {
    font-size: 16px;
  }

  .track-actions {
    display: none;
  }
}
</style>

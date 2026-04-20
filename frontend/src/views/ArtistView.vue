<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { artists, tracks as tracksApi, albums } from '../api'
import { playerState } from '../playerStore'
import FavoriteButton from '../components/FavoriteButton.vue'
import DislikeButton from '../components/DislikeButton.vue'

const route = useRoute()
const router = useRouter()

const artist = ref(null)
const loading = ref(true)
const error = ref(null)
const isAdmin = ref(false)

const artistId = computed(() => route.params.id)

const playTrack = (track) => {
  if (!artist.value || !artist.value.tracks) return
  const index = artist.value.tracks.findIndex(t => t.id === track.id)
  playerState.playTrack(track, artist.value.tracks, index)
}

const openAlbum = (id) => {
  router.push(`/album/${id}`)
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

const fetchArtist = async () => {
  loading.value = true
  error.value = null
  try {
    const response = await artists.getById(artistId.value)
    artist.value = response.data
  } catch (e) {
    console.error('Failed to fetch artist:', e)
    error.value = 'Не удалось загрузить информацию об авторе'
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await Promise.all([fetchArtist(), checkAdmin()])
})
</script>

<template>
  <div class="artist-page">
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

    <template v-else-if="artist">
      <div class="artist-header">
        <div class="artist-cover">
          <div v-if="artist.imageUrl" class="cover-image" :style="{ backgroundImage: `url(${artist.imageUrl})` }"></div>
          <div v-else class="cover-gradient"></div>
          <div class="cover-overlay">
            <div class="artist-info">
              <h1 class="artist-name">{{ artist.name }}</h1>
              <p v-if="artist.tracksCount" class="tracks-count">
                {{ artist.tracksCount }} {{ artist.tracksCount === 1 ? 'трек' : (artist.tracksCount < 5 ? 'трека' : 'треков') }}
              </p>
            </div>
          </div>
        </div>
      </div>

      <div v-if="artist.bio" class="artist-bio">
        <h2 class="bio-title">О исполнителе</h2>
        <p class="bio-text">{{ artist.bio }}</p>
      </div>

      <div v-if="artist.albums && artist.albums.length > 0" class="albums-section">
        <h2 class="albums-title">Альбомы</h2>
        <div class="albums-grid">
          <div
            v-for="(album, index) in artist.albums"
            :key="album.id"
            class="album-card"
            :style="{ animationDelay: `${index * 0.05}s` }"
            @click="openAlbum(album.id)"
          >
            <div class="album-cover-wrapper">
              <div v-if="album.coverImageUrl" class="cover-image" :style="{ backgroundImage: `url(${album.coverImageUrl})` }"></div>
              <div v-else class="cover-gradient"></div>
              <svg v-if="!album.coverImageUrl" class="album-icon" width="32" height="32" viewBox="0 0 48 48" fill="rgba(255,255,255,0.2)">
                <circle cx="24" cy="24" r="20"/>
                <circle cx="24" cy="24" r="6"/>
              </svg>
            </div>
            <div class="album-info">
              <h3>{{ album.title }}</h3>
              <p class="count">
                {{ album.tracksCount }} {{ album.tracksCount === 1 ? 'трек' : (album.tracksCount < 5 ? 'трека' : 'треков') }}
              </p>
            </div>
          </div>
        </div>
      </div>

      <div v-if="artist.tracks && artist.tracks.length > 0" class="tracks-section">
        <h2 class="tracks-title">Треки</h2>
        <div class="tracks-list">
          <div
            v-for="(track, index) in artist.tracks"
            :key="track.id"
            class="track-item"
            :style="{ animationDelay: `${index * 0.05}s` }"
            @click="playTrack(track)"
          >
            <div class="track-number">{{ index + 1 }}</div>
            <div class="track-cover">
              <div v-if="track.albumCoverUrl" class="cover-image" :style="{ backgroundImage: `url(${track.albumCoverUrl})` }"></div>
              <div v-else class="cover-gradient"></div>
              <svg v-if="!track.albumCoverUrl" class="music-icon" width="24" height="24" viewBox="0 0 48 48" fill="rgba(255,255,255,0.2)">
                <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
              </svg>
            </div>
            <div class="track-info">
              <h3>{{ track.title }}</h3>
              <p v-if="track.album" class="album">{{ track.album }}</p>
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
.artist-page {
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

.artist-header {
  margin-bottom: 32px;
}

.artist-cover {
  position: relative;
  width: 100%;
  height: 320px;
  overflow: hidden;
  border-radius: 0 0 24px 24px;
}

.artist-cover .cover-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  filter: blur(2px) brightness(0.4);
  transform: scale(1.1);
}

.artist-cover .cover-gradient {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #1a237e 0%, #0d47a1 30%, #01579b 60%, #006064 100%);
}

.cover-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.8) 0%, rgba(0,0,0,0.2) 50%, rgba(0,0,0,0.1) 100%);
  display: flex;
  align-items: flex-end;
  padding: 32px;
}

.artist-info {
  animation: slideUp 0.6s ease both;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}

.artist-name {
  font-size: 48px;
  font-weight: 800;
  color: #fff;
  margin: 0 0 8px;
  text-shadow: 0 2px 20px rgba(0,0,0,0.5);
}

.tracks-count {
  font-size: 16px;
  color: rgba(255,255,255,0.7);
  margin: 0;
}

.artist-bio {
  max-width: 800px;
  margin: 0 auto 40px;
  padding: 0 20px;
}

.bio-title {
  font-size: 20px;
  color: #e0e0e0;
  margin-bottom: 12px;
}

.bio-text {
  font-size: 15px;
  line-height: 1.7;
  color: #b0b0b0;
  white-space: pre-wrap;
}

.albums-section {
  max-width: 1200px;
  margin: 0 auto 40px;
  padding: 0 20px;
}

.albums-title {
  font-size: 24px;
  color: #e0e0e0;
  margin-bottom: 20px;
}

.albums-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 20px;
}

.album-card {
  background: rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: visible;
  border: 1px solid rgba(79, 195, 247, 0.08);
  animation: slideUp 0.4s ease both;
}

.album-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 32px rgba(0, 0, 0, 0.3), 0 0 24px rgba(41, 182, 246, 0.12);
  border-color: rgba(79, 195, 247, 0.2);
}

.album-cover-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 12px;
}

.album-cover-wrapper .cover-image,
.album-cover-wrapper .cover-gradient {
  width: 100%;
  height: 100%;
  position: absolute;
  transition: transform 0.4s;
}

.album-cover-wrapper .cover-image {
  background-size: cover;
  background-position: center;
  pointer-events: none;
  filter: none;
  transform: none;
}

.album-cover-wrapper .cover-gradient {
  background: linear-gradient(135deg, #1a237e 0%, #0d47a1 30%, #01579b 60%, #006064 100%);
}

.album-card:hover .cover-gradient {
  transform: scale(1.05);
}

.album-cover-wrapper .album-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.album-info h3 {
  font-size: 14px;
  margin: 0 0 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #e0e0e0;
}

.album-info .count {
  font-size: 12px;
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

.track-cover .cover-gradient,
.track-cover .cover-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  filter: none;
  transform: none;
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

.track-info .album {
  font-size: 13px;
  color: #757575;
  margin: 0 0 4px;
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
  .artist-cover {
    height: 240px;
  }

  .cover-overlay {
    padding: 20px;
  }

  .artist-name {
    font-size: 32px;
  }

  .albums-grid {
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
  }

  .album-card {
    padding: 12px;
  }

  .album-cover-wrapper .album-icon {
    width: 24px;
    height: 24px;
  }

  .album-card:hover {
    transform: none;
    box-shadow: none;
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
  .artist-name {
    font-size: 26px;
  }

  .albums-section {
    padding: 0 12px;
    margin-bottom: 32px;
  }

  .albums-title {
    font-size: 20px;
    margin-bottom: 16px;
  }

  .albums-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 10px;
  }

  .album-card {
    padding: 10px;
  }

  .album-info h3 {
    font-size: 13px;
  }

  .album-info .count {
    font-size: 11px;
  }

  .album-cover-wrapper .album-icon {
    width: 24px;
    height: 24px;
  }

  .album-card:hover {
    transform: none;
    box-shadow: none;
  }

  .track-actions {
    display: none;
  }
}
</style>

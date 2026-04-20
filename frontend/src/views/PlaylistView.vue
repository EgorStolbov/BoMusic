<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { playlists, tracks as tracksApi } from '../api'
import FavoriteButton from '../components/FavoriteButton.vue'
import { playerState } from '../playerStore'

const route = useRoute()
const playlist = ref(null)
const allTracks = ref([])
const loading = ref(true)
const showAddTrackDialog = ref(false)

const loadPlaylist = async () => {
  try {
    const response = await playlists.getById(route.params.id)
    playlist.value = response.data
  } catch (error) {
    console.error('Error loading playlist:', error)
  } finally {
    loading.value = false
  }
}

const loadAllTracks = async () => {
  try {
    const response = await tracksApi.getAll()
    allTracks.value = response.data
  } catch (error) {
    console.error('Error loading tracks:', error)
  }
}

const availableTracks = computed(() => {
  if (!playlist.value || !playlist.value.tracks) return allTracks.value
  const playlistTrackIds = playlist.value.tracks.map(t => t.id)
  return allTracks.value.filter(t => !playlistTrackIds.includes(t.id))
})

const addTrack = async (trackId) => {
  try {
    await playlists.addTrack(playlist.value.id, trackId)
    showAddTrackDialog.value = false
    loadPlaylist()
  } catch (error) {
    console.error('Error adding track:', error)
  }
}

const removeTrack = async (trackId) => {
  try {
    await playlists.removeTrack(playlist.value.id, trackId)
    loadPlaylist()
  } catch (error) {
    console.error('Error removing track:', error)
  }
}

const playPlaylist = () => {
  if (!playlist.value || !playlist.value.tracks || playlist.value.tracks.length === 0) return
  const firstTrack = playlist.value.tracks[0]
  playerState.playTrack(firstTrack, playlist.value.tracks, 0)
}

const playTrackFromList = (track, index) => {
  playerState.playTrack(track, playlist.value.tracks, index)
}

onMounted(() => {
  loadPlaylist()
  loadAllTracks()
})
</script>

<template>
  <div class="playlist-page">
    <div v-if="loading" class="loading">
      <div class="loading-spinner"></div>
      <p>Загрузка...</p>
    </div>
    
    <template v-else-if="playlist">
      <div class="playlist-header">
        <div class="playlist-cover">
          <div class="cover-gradient"></div>
          <svg class="cover-icon-svg" width="80" height="80" viewBox="0 0 80 80" fill="rgba(255,255,255,0.25)">
            <path d="M56 8v40a13 13 0 11-6.67-11.55V20L30 26v26a13 13 0 11-6.67-11.55V16l32.67-8z"/>
          </svg>
        </div>
        <div class="playlist-info">
          <p class="type">ПЛЕЙЛИСТ</p>
          <h1>{{ playlist.name }}</h1>
          <p v-if="playlist.description" class="description">{{ playlist.description }}</p>
          <p class="meta">
            <span class="meta-author">{{ playlist.ownerUsername }}</span> • {{ playlist.tracks?.length || 0 }} треков
          </p>
        </div>
      </div>
      
      <div class="actions">
        <button @click="playPlaylist" class="btn-primary play-all-btn">
          <svg width="18" height="18" viewBox="0 0 18 18" fill="currentColor">
            <path d="M3 1.5v15a0.8 0.8 0 001.2.7l12-7.5a0.8 0.8 0 000-1.4L4.2 0.8A0.8 0.8 0 003 1.5z"/>
          </svg>
          Слушать
        </button>
        <button @click="showAddTrackDialog = true" class="btn-secondary">
          <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="8" y1="2" x2="8" y2="14"/>
            <line x1="2" y1="8" x2="14" y2="8"/>
          </svg>
          Добавить трек
        </button>
      </div>
      
      <div class="tracks-list">
        <div v-if="playlist.tracks?.length === 0" class="empty">
          <svg class="empty-icon-svg" width="64" height="64" viewBox="0 0 64 64" fill="none">
            <path d="M32 8a24 24 0 100 48 24 24 0 000-48z" stroke="rgba(79,195,247,0.3)" stroke-width="2"/>
            <path d="M26 22v20l16-10-16-10z" fill="rgba(79,195,247,0.4)"/>
          </svg>
          <h3>Пока нет треков</h3>
          <p>Добавьте треки в этот плейлист</p>
        </div>
        
        <div v-else>
          <div 
            v-for="(track, index) in playlist.tracks" 
            :key="track.id" 
            class="track-row"
            :style="{ animationDelay: `${index * 0.05}s` }"
          >
            <div class="track-number">{{ index + 1 }}</div>
            <div class="track-art">
              <img v-if="track.albumCoverUrl" :src="track.albumCoverUrl" alt="" />
            </div>
            <div class="track-details" @click="playTrackFromList(track, index)">
              <h3>{{ track.title }}</h3>
              <p>{{ track.artist || 'Неизвестный исполнитель' }}</p>
            </div>
            <FavoriteButton :track-id="track.id" :size="18" @click.stop />
            <button @click.stop="removeTrack(track.id)" class="remove-btn" title="Удалить">
              <svg width="14" height="14" viewBox="0 0 14 14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
                <line x1="2" y1="2" x2="12" y2="12"/>
                <line x1="12" y1="2" x2="2" y2="12"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </template>
    
    <div v-if="showAddTrackDialog" class="dialog-overlay" @click="showAddTrackDialog = false">
      <div class="dialog" @click.stop>
        <div class="dialog-header">
          <div class="dialog-icon">
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="white" stroke-width="2" stroke-linecap="round">
              <path d="M6 4v12l10-6-10-6z"/>
            </svg>
          </div>
          <h2>Добавить трек</h2>
        </div>
        
        <div v-if="availableTracks.length === 0" class="no-tracks">
          <p>Нет доступных треков</p>
        </div>
        
        <div v-else class="tracks-select">
          <div 
            v-for="track in availableTracks" 
            :key="track.id" 
            class="track-option"
            @click="addTrack(track.id)"
          >
            <div class="track-art-small">
              <img v-if="track.albumCoverUrl" :src="track.albumCoverUrl" alt="" />
            </div>
            <div class="track-option-info">
              <h4>{{ track.title }}</h4>
              <p>{{ track.artist || 'Неизвестный исполнитель' }}</p>
            </div>
            <span class="add-icon">
              <svg width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="#4fc3f7" stroke-width="2" stroke-linecap="round">
                <line x1="9" y1="3" x2="9" y2="15"/>
                <line x1="3" y1="9" x2="15" y2="9"/>
              </svg>
            </span>
          </div>
        </div>
        
        <div class="dialog-actions">
          <button @click="showAddTrackDialog = false" class="btn-secondary">Закрыть</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.playlist-page {
  padding: 20px 0;
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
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
  to { transform: rotate(360deg); }
}

.playlist-header {
  display: flex;
  align-items: flex-end;
  gap: 28px;
  margin-bottom: 32px;
}

.playlist-cover {
  position: relative;
  width: 230px;
  height: 230px;
  border-radius: 16px;
  overflow: hidden;
  flex-shrink: 0;
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.4);
}

.cover-gradient {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1a237e 0%, #0d47a1 30%, #01579b 60%, #006064 100%);
  position: absolute;
}

.cover-icon-svg {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.playlist-info .type {
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 2px;
  margin-bottom: 8px;
  color: #4fc3f7;
  font-weight: 600;
}

.playlist-info h1 {
  font-size: 48px;
  margin-bottom: 12px;
  color: #e0e0e0;
  line-height: 1.1;
}

.description {
  color: #9e9e9e;
  margin-bottom: 8px;
  font-size: 15px;
}

.meta {
  color: #9e9e9e;
  font-size: 14px;
}

.meta-author {
  color: #4fc3f7;
  font-weight: 500;
}

.actions {
  margin-bottom: 32px;
  display: flex;
  gap: 12px;
  align-items: center;
}

.play-all-btn {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tracks-list {
  background: rgba(255, 255, 255, 0.03);
  border-radius: 16px;
  padding: 16px;
  border: 1px solid rgba(79, 195, 247, 0.06);
}

.empty {
  text-align: center;
  padding: 60px 40px;
  color: #9e9e9e;
}

.empty-icon-svg {
  margin-bottom: 12px;
}

.empty h3 {
  color: #e0e0e0;
  font-size: 22px;
  margin-bottom: 8px;
}

.track-row {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-radius: 10px;
  transition: all 0.2s;
  animation: slideIn 0.4s ease both;
  cursor: pointer;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.track-row:hover {
  background: rgba(255, 255, 255, 0.06);
}

.track-number {
  width: 32px;
  text-align: center;
  color: #757575;
  font-size: 14px;
}

.track-art {
  width: 44px;
  height: 44px;
  background: linear-gradient(135deg, #1a237e, #0d47a1);
  border-radius: 8px;
  margin-right: 16px;
  flex-shrink: 0;
  overflow: hidden;
  cursor: pointer;
}

.track-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.track-details {
  flex: 1;
  cursor: pointer;
}

.track-details h3 {
  font-size: 15px;
  margin-bottom: 4px;
  color: #e0e0e0;
}

.track-details p {
  font-size: 13px;
  color: #9e9e9e;
}

.remove-btn {
  background: transparent;
  color: #757575;
  padding: 10px;
  font-size: 14px;
  opacity: 0;
  transition: all 0.2s;
  border-radius: 50%;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.track-row:hover .remove-btn {
  opacity: 1;
}

.remove-btn:hover {
  color: #f44336;
  background: rgba(244, 67, 54, 0.1);
}

.dialog-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(5px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 200;
  animation: fadeIn 0.2s ease;
}

.dialog {
  background: rgba(30, 30, 50, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 28px;
  width: 90%;
  max-width: 600px;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  border: 1px solid rgba(79, 195, 247, 0.12);
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.4);
  animation: dialogIn 0.3s ease;
}

@keyframes dialogIn {
  from {
    opacity: 0;
    transform: scale(0.95) translateY(20px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

.dialog-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.dialog-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: white;
}

.dialog h2 {
  font-size: 22px;
  color: #e0e0e0;
}

.no-tracks {
  text-align: center;
  padding: 40px;
  color: #9e9e9e;
}

.tracks-select {
  overflow-y: auto;
  max-height: 50vh;
  padding-right: 8px;
}

.track-option {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 14px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.track-option:hover {
  background: rgba(255, 255, 255, 0.06);
}

.track-art-small {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #1a237e, #0d47a1);
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
}

.track-art-small img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.track-option-info {
  flex: 1;
}

.track-option-info h4 {
  font-size: 14px;
  margin-bottom: 4px;
  color: #e0e0e0;
}

.track-option-info p {
  font-size: 12px;
  color: #9e9e9e;
}

.add-icon {
  font-size: 22px;
  color: #4fc3f7;
  opacity: 0;
  transition: opacity 0.2s;
}

.track-option:hover .add-icon {
  opacity: 1;
}

.dialog-actions {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 768px) {
  .playlist-header {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .playlist-cover {
    width: 180px;
    height: 180px;
  }

  .playlist-info h1 {
    font-size: 28px;
  }

  .actions {
    flex-direction: column;
  }

  .actions button {
    width: 100%;
    justify-content: center;
  }

  .track-art {
    display: none;
  }

  .track-row {
    padding: 10px 12px;
  }

  .dialog {
    width: 95%;
    max-height: 90vh;
  }
}

@media (max-width: 480px) {
  .playlist-cover {
    width: 150px;
    height: 150px;
  }

  .playlist-info h1 {
    font-size: 24px;
  }
}
</style>

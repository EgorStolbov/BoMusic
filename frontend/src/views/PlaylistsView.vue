<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { playlists } from '../api'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()
const playlistsList = ref([])
const favoritesPlaylist = ref(null)
const loading = ref(true)
const showCreateDialog = ref(false)
const newPlaylist = ref({
  name: '',
  description: ''
})

const loadPlaylists = async () => {
  try {
    const response = await playlists.getAll()
    playlistsList.value = response.data
  } catch (error) {
    console.error('Error loading playlists:', error)
  } finally {
    loading.value = false
  }
}

const loadFavorites = async () => {
  try {
    const response = await playlists.getFavorites()
    console.log('[PlaylistsView] Favorites response:', response.data)
    if (response.data) {
      favoritesPlaylist.value = response.data
      console.log('[PlaylistsView] Favorites set:', favoritesPlaylist.value)
    } else {
      favoritesPlaylist.value = null
      console.log('[PlaylistsView] No favorites playlist found')
    }
  } catch (error) {
    console.error('Error loading favorites:', error)
  }
}

const createPlaylist = async () => {
  try {
    const response = await playlists.create(newPlaylist.value)
    showCreateDialog.value = false
    newPlaylist.value = { name: '', description: '' }
    loadPlaylists()
  } catch (error) {
    console.error('Error creating playlist:', error)
  }
}

const deletePlaylist = async (id) => {
  if (!confirm('Удалить этот плейлист?')) return
  
  try {
    await playlists.delete(id)
    loadPlaylists()
  } catch (error) {
    console.error('Error deleting playlist:', error)
  }
}

onMounted(() => {
  console.log('[PlaylistsView] Mounted, loading...')
  loadPlaylists()
  loadFavorites()
  window.addEventListener('favorites-changed', () => {
    console.log('[PlaylistsView] favorites-changed event received')
    loadFavorites()
  })
})

onUnmounted(() => {
  window.removeEventListener('favorites-changed', loadFavorites)
})

watch(() => route.path, () => {
  loadPlaylists()
  loadFavorites()
})
</script>

<template>
  <div class="playlists-page">
    <div class="header">
      <div class="header-content">
        <h1>
          <svg class="header-icon" width="32" height="32" viewBox="0 0 32 32" fill="none">
            <rect x="4" y="6" width="18" height="18" rx="3" stroke="#4fc3f7" stroke-width="1.5"/>
            <rect x="10" y="10" width="18" height="18" rx="3" stroke="#29b6f6" stroke-width="1.5" fill="rgba(41,182,246,0.1)"/>
          </svg>
          Мои плейлисты
        </h1>
        <p class="subtitle">{{ playlistsList.length }} плейлистов</p>
      </div>
      <button @click="showCreateDialog = true" class="btn-primary create-btn">
        <svg width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <line x1="9" y1="3" x2="9" y2="15"/>
          <line x1="3" y1="9" x2="15" y2="9"/>
        </svg>
        Создать плейлист
      </button>
    </div>
    
    <div v-if="loading" class="loading">
      <div class="loading-spinner"></div>
      <p>Загрузка...</p>
    </div>
    
    <div v-if="!loading && playlistsList.length === 0 && !favoritesPlaylist" class="empty">
      <svg class="empty-icon-svg" width="72" height="72" viewBox="0 0 72 72" fill="none">
        <rect x="12" y="18" width="30" height="30" rx="5" stroke="rgba(79,195,247,0.3)" stroke-width="2"/>
        <rect x="30" y="24" width="30" height="30" rx="5" stroke="rgba(41,182,246,0.3)" stroke-width="2"/>
        <line x1="54" y1="36" x2="66" y2="36" stroke="rgba(79,195,247,0.3)" stroke-width="2" stroke-linecap="round"/>
        <line x1="60" y1="30" x2="60" y2="42" stroke="rgba(79,195,247,0.3)" stroke-width="2" stroke-linecap="round"/>
      </svg>
      <h3>Пока нет плейлистов</h3>
      <p>Создайте свой первый плейлист и добавляйте треки</p>
      <button @click="showCreateDialog = true" class="btn-primary">
        <svg width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <line x1="9" y1="3" x2="9" y2="15"/>
          <line x1="3" y1="9" x2="15" y2="9"/>
        </svg>
        Создать первый плейлист
      </button>
    </div>

    <div v-if="!loading && (playlistsList.length > 0 || favoritesPlaylist)" class="playlists-grid">
      <div v-if="favoritesPlaylist" class="playlist-card favorites-card" @click="router.push({ name: 'playlist', params: { id: favoritesPlaylist.id } })">
        <div class="playlist-cover">
          <div class="cover-gradient favorites-gradient"></div>
          <svg class="cover-icon-svg" width="48" height="48" viewBox="0 0 48 48" fill="none">
            <path d="M24 42.75l-2.4-2.17C9.6 30.3 3 24.38 3 17.48 3 11.37 7.83 6 13.95 6c3.46 0 6.79 1.61 9.05 4.16C25.26 7.61 28.59 6 32.05 6 38.17 6 43 11.37 43 17.48c0 6.9-6.6 12.82-18.6 23.1L24 42.75z" stroke="rgba(255,255,255,0.5)" stroke-width="1.5" fill="rgba(255,255,255,0.15)"/>
          </svg>
        </div>
        <div class="playlist-info">
          <h3>Мне нравится</h3>
          <p>{{ favoritesPlaylist.tracks?.length || 0 }} треков</p>
        </div>
      </div>
      
      <div 
        v-for="(playlist, index) in playlistsList" 
        :key="playlist.id" 
        class="playlist-card"
        @click="router.push({ name: 'playlist', params: { id: playlist.id } })"
        :style="{ animationDelay: `${index * 0.08}s` }"
      >
        <div class="playlist-cover">
          <div class="cover-gradient"></div>
          <svg class="cover-icon-svg" width="48" height="48" viewBox="0 0 48 48" fill="rgba(255,255,255,0.35)">
            <path d="M34 4v24a8 8 0 11-4-6.93V12L18 16v16a8 8 0 11-4-6.93V10l20-6z"/>
          </svg>
        </div>
        <div class="playlist-info">
          <h3>{{ playlist.name }}</h3>
          <p>{{ playlist.tracks?.length || 0 }} треков</p>
        </div>
        <button 
          @click.stop="deletePlaylist(playlist.id)" 
          class="delete-btn"
          title="Удалить"
        >
          <svg width="14" height="14" viewBox="0 0 14 14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
            <line x1="2" y1="2" x2="12" y2="12"/>
            <line x1="12" y1="2" x2="2" y2="12"/>
          </svg>
        </button>
      </div>
    </div>

    <div v-if="showCreateDialog" class="dialog-overlay" @click="showCreateDialog = false">
      <div class="dialog" @click.stop>
        <div class="dialog-header">
          <div class="dialog-icon">
            <svg width="22" height="22" viewBox="0 0 22 22" fill="none" stroke="white" stroke-width="2" stroke-linecap="round">
              <line x1="11" y1="4" x2="11" y2="18"/>
              <line x1="4" y1="11" x2="18" y2="11"/>
            </svg>
          </div>
          <h2>Создать плейлист</h2>
        </div>
        <form @submit.prevent="createPlaylist">
          <div class="form-group">
            <label for="name">Название</label>
            <input id="name" v-model="newPlaylist.name" required placeholder="Название плейлиста" />
          </div>
          
          <div class="form-group">
            <label for="description">Описание (необязательно)</label>
            <textarea id="description" v-model="newPlaylist.description" placeholder="Описание плейлиста"></textarea>
          </div>
          
          <div class="dialog-actions">
            <button type="button" @click="showCreateDialog = false" class="btn-secondary">Отмена</button>
            <button type="submit" class="btn-primary">Создать</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.playlists-page {
  padding: 20px 0;
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  gap: 20px;
}

.header-content h1 {
  font-size: 36px;
  display: flex;
  align-items: center;
  gap: 12px;
  color: #e0e0e0;
}

.header-icon {
  animation: bounce 2s ease-in-out infinite;
}

@keyframes bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-5px); }
}

.subtitle {
  color: #9e9e9e;
  margin-top: 8px;
  font-size: 15px;
}

.create-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 24px;
  flex-shrink: 0;
}

.btn-icon {
  font-size: 20px;
  font-weight: 400;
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

.empty {
  text-align: center;
  padding: 80px 40px;
  color: #9e9e9e;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.empty-icon-svg {
  margin-bottom: 8px;
}

.empty h3 {
  color: #e0e0e0;
  font-size: 24px;
}

.empty p {
  font-size: 15px;
  max-width: 400px;
}

.playlists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 24px;
}

.favorites-gradient {
  background: linear-gradient(135deg, #880e4f 0%, #c2185b 30%, #e91e63 60%, #f06292 100%) !important;
}

.playlist-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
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

.playlist-card::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.1) 0%, transparent 50%);
  border-radius: 16px;
  opacity: 0;
  transition: opacity 0.3s;
}

.playlist-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3), 0 0 30px rgba(41, 182, 246, 0.15);
  border-color: rgba(79, 195, 247, 0.2);
}

.playlist-card:hover::before {
  opacity: 1;
}

.playlist-cover {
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

.playlist-card:hover .cover-gradient {
  transform: scale(1.05);
}

.cover-icon-svg {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.playlist-info {
  position: relative;
  z-index: 1;
}

.playlist-info h3 {
  font-size: 16px;
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #e0e0e0;
}

.playlist-info p {
  font-size: 14px;
  color: #9e9e9e;
}

.delete-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  color: #e0e0e0;
  padding: 8px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  font-size: 14px;
  opacity: 0;
  transition: all 0.3s;
  z-index: 2;
}

.playlist-card:hover .delete-btn {
  opacity: 1;
}

.delete-btn:hover {
  background: rgba(244, 67, 54, 0.2);
  color: #f44336;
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
  padding: 32px;
  width: 90%;
  max-width: 440px;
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
  margin-bottom: 24px;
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
  font-size: 24px;
  color: #e0e0e0;
}

.form-group {
  margin-bottom: 18px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

label {
  font-size: 13px;
  font-weight: 500;
  color: #b0b0b0;
}

textarea {
  min-height: 80px;
  resize: vertical;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 24px;
}

@media (max-width: 768px) {
  .header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-content h1 {
    font-size: 28px;
  }

  .create-btn {
    justify-content: center;
  }

  .playlists-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .favorites-card {
    max-width: none;
  }

  .dialog {
    width: 95%;
    max-height: 90vh;
  }
}

@media (max-width: 480px) {
  .header-content h1 {
    font-size: 24px;
  }

  .playlists-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 10px;
  }

  .playlist-card {
    padding: 12px;
  }
}
</style>

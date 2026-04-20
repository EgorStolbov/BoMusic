<script setup>
import { ref, onMounted, watch } from 'vue'
import { playlists } from '../api'

const props = defineProps({
  trackId: { type: Number, required: true },
  size: { type: Number, default: 20 },
  showCount: { type: Boolean, default: false },
  count: { type: Number, default: 0 }
})

const isFavorite = ref(false)
const loading = ref(true)

const checkStatus = async () => {
  loading.value = true
  try {
    const res = await playlists.checkFavorite(props.trackId)
    isFavorite.value = res.data.favorite
  } catch {
    isFavorite.value = false
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  checkStatus()
})

watch(() => props.trackId, () => {
  checkStatus()
})

const toggle = async () => {
  console.log('[FavoriteButton] Toggle clicked, trackId:', props.trackId)
  try {
    const res = await playlists.toggleFavorite(props.trackId)
    console.log('[FavoriteButton] Toggle response:', res.data)
    isFavorite.value = res.data.favorite
    // Notify other components
    window.dispatchEvent(new Event('favorites-changed'))
    console.log('[FavoriteButton] Event dispatched')
  } catch (e) {
    console.error('[FavoriteButton] Toggle favorite error:', e)
  }
}

const formatCount = (count) => {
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
  <button class="fav-btn" @click="toggle" :disabled="loading" :title="isFavorite ? 'Удалить из избранного' : 'В избранное'">
    <div class="fav-content">
      <svg :width="size" :height="size" viewBox="0 0 24 24" fill="none" :stroke="isFavorite ? '#e91e63' : 'currentColor'" :stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" :fill="isFavorite ? '#e91e63' : 'none'"/>
      </svg>
      <span v-if="showCount" class="fav-count">{{ formatCount(count) }}</span>
    </div>
  </button>
</template>

<style scoped>
.fav-btn {
  background: transparent;
  border: none;
  padding: 6px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.2s;
  color: #9e9e9e;
}

.fav-btn:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #e91e63;
  transform: scale(1.15);
}

.fav-btn:active {
  transform: scale(0.95);
}

.fav-btn:disabled {
  opacity: 0.5;
  cursor: default;
}

.fav-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.fav-count {
  font-size: 10px;
  color: #9e9e9e;
  font-weight: 500;
  user-select: none;
  -webkit-user-select: none;
}
</style>

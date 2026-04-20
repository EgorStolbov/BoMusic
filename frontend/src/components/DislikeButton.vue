<script setup>
import { ref, onMounted, watch } from 'vue'
import api from '../api'

const props = defineProps({
  trackId: { type: Number, required: true },
  size: { type: Number, default: 20 },
  showCount: { type: Boolean, default: false },
  count: { type: Number, default: 0 }
})

const isDisliked = ref(false)
const loading = ref(true)

const checkStatus = async () => {
  loading.value = true
  try {
    const res = await api.get(`/playlists/dislike/check/${props.trackId}`)
    isDisliked.value = res.data.disliked
  } catch {
    isDisliked.value = false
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
  try {
    const res = await api.post(`/playlists/dislike/${props.trackId}`)
    isDisliked.value = res.data.disliked
  } catch (e) {
    console.error('Toggle dislike error:', e)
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
  <button class="dislike-btn" @click="toggle" :disabled="loading" :title="isDisliked ? 'Убрать из исключённых' : 'Не нравится'">
    <div class="dislike-content">
      <svg :width="size" :height="size" viewBox="0 0 24 24" fill="none" :stroke="isDisliked ? '#f44336' : 'currentColor'" :stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <path d="M10 15v4a3 3 0 003 3l4-9V2H5.72a2 2 0 00-2 1.7l-1.38 9a3 3 0 003 2.72H10zm8-9h3a1 1 0 011 1v6a1 1 0 01-1 1h-2" />
      </svg>
      <span v-if="showCount" class="dislike-count">{{ formatCount(count) }}</span>
    </div>
  </button>
</template>

<style scoped>
.dislike-btn {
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

.dislike-btn:hover {
  background: rgba(244, 67, 54, 0.1);
  color: #f44336;
  transform: scale(1.15);
}

.dislike-btn:active {
  transform: scale(0.95);
}

.dislike-btn:disabled {
  opacity: 0.5;
  cursor: default;
}

.dislike-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.dislike-count {
  font-size: 10px;
  color: #9e9e9e;
  font-weight: 500;
  user-select: none;
  -webkit-user-select: none;
}
</style>

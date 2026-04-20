<script setup>
import { ref, computed } from 'vue'
import api, { tracks } from '../api'

const props = defineProps({
  track: { type: Object, required: true },
  isAdmin: { type: Boolean, default: false }
})
const emit = defineEmits(['close', 'updated'])

const form = ref({
  title: props.track.title,
  artist: props.track.artist || '',
  album: props.track.album || ''
})
const coverFile = ref(null)
const coverPreview = ref(props.track.albumCoverUrl || null)
const saving = ref(false)

const onCoverChange = (e) => {
  const file = e.target.files[0]
  if (file) {
    coverFile.value = file
    coverPreview.value = URL.createObjectURL(file)
  }
}

const save = async () => {
  saving.value = true
  try {
    // Update cover first
    if (coverFile.value) {
      const coverData = new FormData()
      coverData.append('file', coverFile.value)
      const coverRes = await api.post(`/tracks/${props.track.id}/cover`, coverData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      coverPreview.value = coverRes.data.albumCoverUrl
    }

    // Update track info
    await api.put(`/tracks/${props.track.id}`, {
      title: form.value.title,
      artist: form.value.artist,
      album: form.value.album
    })

    emit('updated')
  } catch (e) {
    console.error('Save error:', e)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <Teleport to="body">
  <div v-if="isAdmin" class="overlay" @click="$emit('close')">
    <div class="dialog" @click.stop>
      <div class="dialog-header">
        <h2>Редактировать трек</h2>
      </div>

      <div class="content">
        <div class="cover-section">
          <label class="cover-label">Обложка</label>
          <div class="cover-area">
            <div class="cover-preview" :style="coverPreview ? { backgroundImage: `url(${coverPreview})` } : {}">
              <span v-if="!coverPreview" class="cover-placeholder">🎵</span>
            </div>
            <input type="file" accept="image/*" @change="onCoverChange" class="cover-input" />
          </div>
        </div>

        <div class="form-group">
          <label>Название</label>
          <input v-model="form.title" placeholder="Название трека" />
        </div>

        <div class="form-group">
          <label>Исполнитель</label>
          <input v-model="form.artist" placeholder="Исполнитель" />
        </div>

        <div class="form-group">
          <label>Альбом</label>
          <input v-model="form.album" placeholder="Альбом" />
        </div>
      </div>

      <div class="dialog-actions">
        <button class="btn-secondary" @click="$emit('close')">Отмена</button>
        <button class="btn-primary" @click="save" :disabled="saving">
          {{ saving ? 'Сохранение...' : 'Сохранить' }}
        </button>
      </div>
    </div>
  </div>
  </Teleport>
</template>

<style scoped>
.overlay {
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

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

.dialog {
  background: rgba(30, 30, 50, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 28px;
  width: 90%;
  max-width: 420px;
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
  margin-bottom: 20px;
}

.dialog-header h2 {
  font-size: 22px;
  color: #e0e0e0;
}

.content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.cover-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.cover-label {
  font-size: 13px;
  font-weight: 500;
  color: #b0b0b0;
}

.cover-area {
  display: flex;
  align-items: center;
  gap: 16px;
}

.cover-preview {
  width: 80px;
  height: 80px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 1px solid rgba(79, 195, 247, 0.1);
}

.cover-placeholder {
  font-size: 32px;
  opacity: 0.4;
}

.cover-input {
  flex: 1;
  padding: 10px;
  cursor: pointer;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-group label {
  font-size: 13px;
  font-weight: 500;
  color: #b0b0b0;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>

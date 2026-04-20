<script setup>
import { ref, onUnmounted } from 'vue'
import api, { artists } from '../api'

const props = defineProps({
  artist: { type: Object, default: null },
  isAdmin: { type: Boolean, default: false }
})
const emit = defineEmits(['close', 'saved'])

const isEditing = !!props.artist

const form = ref({
  name: props.artist?.name || '',
  bio: props.artist?.bio || ''
})

const imageFile = ref(null)
const imagePreview = ref(props.artist?.imageUrl || null)
const saving = ref(false)
const error = ref(null)

const onImageChange = (e) => {
  const file = e.target.files[0]
  if (file) {
    imageFile.value = file
    imagePreview.value = URL.createObjectURL(file)
  }
}

const save = async () => {
  if (!form.value.name.trim()) {
    error.value = 'Имя исполнителя обязательно'
    return
  }

  saving.value = true
  error.value = null

  try {
    let artistResponse
    if (isEditing) {
      artistResponse = await artists.update(props.artist.id, {
        name: form.value.name,
        bio: form.value.bio,
        imageUrl: null
      })
    } else {
      artistResponse = await artists.create({
        name: form.value.name,
        bio: form.value.bio,
        imageUrl: null
      })
    }

    // Upload image if provided
    if (imageFile.value) {
      const artistId = isEditing ? props.artist.id : artistResponse.data.id
      const formData = new FormData()
      formData.append('file', imageFile.value)
      await api.post(`/artists/${artistId}/image`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
    }

    emit('saved')
  } catch (e) {
    console.error('Save error:', e)
    error.value = e.response?.data?.message === 'Artist with this name already exists'
      ? 'Исполнитель с таким именем уже существует'
      : 'Ошибка при сохранении'
  } finally {
    saving.value = false
  }
}

onUnmounted(() => {
  if (imagePreview.value && imagePreview.value.startsWith('blob:')) {
    URL.revokeObjectURL(imagePreview.value)
  }
})
</script>

<template>
  <Teleport to="body">
    <div v-if="isAdmin" class="overlay" @click="$emit('close')">
      <div class="dialog" @click.stop>
        <div class="dialog-header">
          <h2>{{ isEditing ? 'Редактировать исполнителя' : 'Новый исполнитель' }}</h2>
        </div>

        <div class="content">
          <div class="image-section">
            <label class="image-label">Изображение</label>
            <div class="image-area">
              <div class="image-preview" :style="imagePreview ? { backgroundImage: `url(${imagePreview})` } : {}">
                <span v-if="!imagePreview" class="image-placeholder">
                  <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="rgba(79,195,247,0.4)" stroke-width="1.5" stroke-linecap="round">
                    <rect x="3" y="3" width="18" height="18" rx="2"/>
                    <circle cx="8.5" cy="8.5" r="1.5"/>
                    <path d="M21 15l-5-5L5 21"/>
                  </svg>
                </span>
              </div>
              <div class="image-controls">
                <label class="btn-upload">
                  <input type="file" accept="image/*" @change="onImageChange" />
                  {{ imagePreview ? 'Заменить' : 'Загрузить' }}
                </label>
                <button v-if="imagePreview" @click="imageFile = null; imagePreview = null" class="btn-remove">
                  Удалить
                </button>
              </div>
            </div>
          </div>

          <div class="form-group">
            <label>Имя *</label>
            <input
              v-model="form.name"
              placeholder="Имя исполнителя или название группы"
              :class="{ 'input-error': error && error.includes('именем') }"
            />
          </div>

          <div class="form-group">
            <label>Биография</label>
            <textarea
              v-model="form.bio"
              placeholder="Расскажите об исполнителе..."
              rows="5"
            ></textarea>
          </div>

          <div v-if="error" class="error-message">
            {{ error }}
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
  max-width: 500px;
  max-height: 90vh;
  overflow-y: auto;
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

.image-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.image-label {
  font-size: 13px;
  font-weight: 500;
  color: #b0b0b0;
}

.image-area {
  display: flex;
  align-items: center;
  gap: 16px;
}

.image-preview {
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

.image-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0.6;
}

.image-controls {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.btn-upload {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.2), rgba(79, 195, 247, 0.2));
  border: 1px solid rgba(79, 195, 247, 0.3);
  border-radius: 10px;
  color: #4fc3f7;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.3s;
}

.btn-upload:hover {
  background: linear-gradient(135deg, rgba(41, 182, 246, 0.3), rgba(79, 195, 247, 0.3));
  border-color: rgba(79, 195, 247, 0.5);
}

.btn-upload input {
  display: none;
}

.btn-remove {
  padding: 6px 12px;
  background: rgba(244, 67, 54, 0.1);
  border: 1px solid rgba(244, 67, 54, 0.3);
  border-radius: 10px;
  color: #f44336;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s;
  align-self: flex-start;
}

.btn-remove:hover {
  background: rgba(244, 67, 54, 0.2);
  border-color: #f44336;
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

.form-group input,
.form-group textarea {
  padding: 12px 14px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 12px;
  color: #fff;
  font-size: 15px;
  outline: none;
  transition: all 0.3s;
  font-family: inherit;
}

.form-group input:focus,
.form-group textarea:focus {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(79, 195, 247, 0.4);
  box-shadow: 0 0 0 3px rgba(79, 195, 247, 0.1);
}

.form-group input::placeholder,
.form-group textarea::placeholder {
  color: #757575;
}

.form-group textarea {
  resize: vertical;
  min-height: 100px;
}

.form-group input.input-error {
  border-color: rgba(244, 67, 54, 0.5);
}

.error-message {
  padding: 12px 14px;
  background: rgba(244, 67, 54, 0.1);
  border: 1px solid rgba(244, 67, 54, 0.3);
  border-radius: 12px;
  color: #f44336;
  font-size: 14px;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>

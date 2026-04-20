<script setup>
import { ref } from 'vue'
import { tracks as tracksApi } from '../api'

const showUploadDialog = ref(false)
const form = ref({
  title: '',
  artist: '',
  album: '',
  file: null
})
const uploading = ref(false)
const error = ref('')
const success = ref('')

const onFileChange = (event) => {
  form.value.file = event.target.files[0]
  if (form.value.file && !form.value.title) {
    form.value.title = form.value.file.name.replace(/\.[^/.]+$/, '')
  }
}

const upload = async () => {
  if (!form.value.file) {
    error.value = 'Выберите файл'
    return
  }

  error.value = ''
  success.value = ''
  uploading.value = true

  try {
    const formData = new FormData()
    formData.append('file', form.value.file)
    formData.append('title', form.value.title)
    if (form.value.artist) formData.append('artist', form.value.artist)
    if (form.value.album) formData.append('album', form.value.album)

    await tracksApi.upload(formData)
    success.value = 'Трек успешно загружен!'
    form.value = { title: '', artist: '', album: '', file: null }
    setTimeout(() => {
      showUploadDialog.value = false
      success.value = ''
    }, 2000)
  } catch (err) {
    error.value = err.response?.data?.error || 'Ошибка загрузки'
  } finally {
    uploading.value = false
  }
}
</script>

<template>
  <div>
    <button @click="showUploadDialog = true" class="btn-primary upload-btn">
      <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <path d="M8 12V2"/>
        <path d="M4 6l4-4 4 4"/>
        <path d="M2 12v2h12v-2"/>
      </svg>
      <span class="btn-text">Загрузить</span>
    </button>

    <Teleport to="body">
    <div v-if="showUploadDialog" class="dialog-overlay" @click="showUploadDialog = false">
      <div class="dialog" @click.stop>
        <div class="dialog-header">
          <div class="dialog-icon">
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="white" stroke-width="2" stroke-linecap="round">
              <path d="M10 16V4"/>
              <path d="M5 9l5-5 5 5"/>
              <path d="M3 16v2h14v-2"/>
            </svg>
          </div>
          <h2>Загрузить трек</h2>
        </div>

        <form @submit.prevent="upload">
          <div v-if="error" class="error-message">
            <svg class="error-icon-svg" width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="#ef5350" stroke-width="1.5" stroke-linecap="round">
              <path d="M9 3a6 6 0 100 12A6 6 0 009 3z"/>
              <line x1="9" y1="7" x2="9" y2="11"/>
              <circle cx="9" cy="13.5" r="0.5" fill="#ef5350"/>
            </svg>
            {{ error }}
          </div>
          <div v-if="success" class="success-message">
            <svg width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="#66bb6a" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 9l4 4 6-8"/>
            </svg>
            {{ success }}
          </div>

          <div class="form-group">
            <label for="file">Аудиофайл</label>
            <input 
              id="file" 
              type="file" 
              accept="audio/*" 
              @change="onFileChange"
              required 
              class="file-input"
            />
          </div>

          <div class="form-group">
            <label for="title">Название</label>
            <input id="title" v-model="form.title" placeholder="Название трека" />
          </div>

          <div class="form-group">
            <label for="artist">Исполнитель</label>
            <input id="artist" v-model="form.artist" placeholder="Исполнитель" />
          </div>

          <div class="form-group">
            <label for="album">Альбом</label>
            <input id="album" v-model="form.album" placeholder="Альбом" />
          </div>

          <div class="dialog-actions">
            <button type="button" @click="showUploadDialog = false" class="btn-secondary">Отмена</button>
            <button type="submit" class="btn-primary" :disabled="uploading">
              <span v-if="uploading" class="btn-spinner"></span>
              <span v-else>Загрузить</span>
            </button>
          </div>
        </form>
      </div>
    </div>
    </Teleport>
  </div>
</template>

<style scoped>
.upload-btn {
  padding: 10px 20px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.btn-text {
  display: inline;
}

@media (max-width: 768px) {
  .upload-btn {
    padding: 10px 12px;
  }

  .btn-text {
    display: none;
  }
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

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

.dialog {
  background: rgba(30, 30, 50, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 32px;
  width: 90%;
  max-width: 450px;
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
  font-size: 20px;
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

.file-input {
  padding: 12px;
  cursor: pointer;
}

.error-message {
  background: rgba(244, 67, 54, 0.1);
  border: 1px solid rgba(244, 67, 54, 0.3);
  color: #ef5350;
  padding: 14px 16px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  margin-bottom: 16px;
  animation: shake 0.4s ease;
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-8px); }
  75% { transform: translateX(8px); }
}

.error-icon-svg {
  flex-shrink: 0;
}

.success-message {
  background: rgba(76, 175, 80, 0.1);
  border: 1px solid rgba(76, 175, 80, 0.3);
  color: #66bb6a;
  padding: 14px 16px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  margin-bottom: 16px;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 24px;
}

.btn-spinner {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
@media (max-width: 480px) {
  .dialog {
    padding: 24px 20px;
    width: 95%;
  }
}
</style>

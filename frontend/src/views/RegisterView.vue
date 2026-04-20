<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { auth } from '../api'

const router = useRouter()
const form = ref({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})
const error = ref('')
const loading = ref(false)

const register = async () => {
  error.value = ''
  
  if (form.value.password !== form.value.confirmPassword) {
    error.value = 'Пароли не совпадают'
    return
  }
  
  if (form.value.password.length < 6) {
    error.value = 'Пароль должен содержать минимум 6 символов'
    return
  }
  
  loading.value = true
  
  try {
    const { confirmPassword, ...registerData } = form.value
    await auth.register(registerData)
    window.dispatchEvent(new Event('auth-change'))
    router.push({ name: 'login' })
  } catch (err) {
    error.value = err.response?.data?.error || 'Ошибка регистрации'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-bg">
      <div class="bg-circle circle-1"></div>
      <div class="bg-circle circle-2"></div>
      <div class="bg-circle circle-3"></div>
    </div>
    
    <div class="auth-card">
      <div class="auth-header">
        <div class="logo-icon">
          <svg width="28" height="28" viewBox="0 0 20 20" fill="white">
            <path d="M3 3h4a3 3 0 012.1 5.1A3.5 3.5 0 017.5 15H3V3z"/>
            <path d="M3 8.5h3.5" stroke="white" stroke-width="1"/>
            <circle cx="14.5" cy="11.3" r="3.2"/>
          </svg>
        </div>
        <h1>Регистрация</h1>
        <p class="auth-subtitle">Присоединяйся к миру музыки</p>
      </div>
      
      <form @submit.prevent="register" class="auth-form">
        <div v-if="error" class="error-message">
          <svg class="error-icon-svg" width="18" height="18" viewBox="0 0 18 18" fill="none" stroke="#ef5350" stroke-width="1.5" stroke-linecap="round">
            <path d="M9 3a6 6 0 100 12A6 6 0 009 3z"/>
            <line x1="9" y1="7" x2="9" y2="11"/>
            <circle cx="9" cy="13.5" r="0.5" fill="#ef5350"/>
          </svg>
          {{ error }}
        </div>
        
        <div class="form-group">
          <label for="username" class="form-label">Имя пользователя</label>
          <input 
            id="username" 
            v-model="form.username" 
            type="text" 
            required
            placeholder="Придумайте имя пользователя"
            class="form-input"
          />
        </div>
        
        <div class="form-group">
          <label for="email" class="form-label">Email</label>
          <input 
            id="email" 
            v-model="form.email" 
            type="email" 
            required
            placeholder="Введите email"
            class="form-input"
          />
        </div>
        
        <div class="form-group">
          <label for="password" class="form-label">Пароль</label>
          <input 
            id="password" 
            v-model="form.password" 
            type="password" 
            required
            placeholder="Придумайте пароль"
            class="form-input"
          />
        </div>
        
        <div class="form-group">
          <label for="confirmPassword" class="form-label">Подтвердите пароль</label>
          <input 
            id="confirmPassword" 
            v-model="form.confirmPassword" 
            type="password" 
            required
            placeholder="Повторите пароль"
            class="form-input"
          />
        </div>
        
        <button type="submit" class="btn-primary btn-submit" :disabled="loading">
          <span v-if="loading" class="btn-spinner"></span>
          <span v-else>Зарегистрироваться</span>
        </button>
      </form>
      
      <p class="auth-link">
        Уже есть аккаунт? <router-link to="/login">Войти</router-link>
      </p>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: calc(100vh - 140px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  position: relative;
  overflow: hidden;
}

.auth-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
  z-index: 0;
}

.bg-circle {
  position: absolute;
  border-radius: 50%;
  opacity: 0.08;
  animation: float 8s ease-in-out infinite;
}

.circle-1 {
  width: 300px;
  height: 300px;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  top: -100px;
  left: -100px;
  animation-delay: 0s;
}

.circle-2 {
  width: 200px;
  height: 200px;
  background: linear-gradient(135deg, #4fc3f7, #039be5);
  bottom: -50px;
  right: -50px;
  animation-delay: 2s;
}

.circle-3 {
  width: 150px;
  height: 150px;
  background: linear-gradient(135deg, #81d4fa, #29b6f6);
  top: 50%;
  right: 20%;
  animation-delay: 4s;
}

@keyframes float {
  0%, 100% {
    transform: translate(0, 0) scale(1);
  }
  33% {
    transform: translate(20px, -20px) scale(1.1);
  }
  66% {
    transform: translate(-10px, 15px) scale(0.95);
  }
}

.auth-card {
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 48px 40px;
  width: 100%;
  max-width: 420px;
  border: 1px solid rgba(79, 195, 247, 0.12);
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.3);
  position: relative;
  z-index: 1;
  animation: fadeInUp 0.5s ease;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.auth-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  border-radius: 16px;
  font-size: 28px;
  color: white;
  margin-bottom: 16px;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1) rotate(0deg);
    box-shadow: 0 8px 20px rgba(41, 182, 246, 0.3);
  }
  50% {
    transform: scale(1.05) rotate(3deg);
    box-shadow: 0 12px 30px rgba(41, 182, 246, 0.4);
  }
}

h1 {
  text-align: center;
  margin-bottom: 8px;
  font-size: 32px;
  font-weight: 700;
  color: #e0e0e0;
}

.auth-subtitle {
  color: #9e9e9e;
  font-size: 15px;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-label {
  font-size: 13px;
  font-weight: 500;
  color: #b0b0b0;
  margin-left: 4px;
}

.form-input {
  padding: 14px 18px;
  border-radius: 12px;
  border: 1px solid rgba(79, 195, 247, 0.15);
  background: rgba(255, 255, 255, 0.04);
  color: #e0e0e0;
  font-size: 15px;
  transition: all 0.3s;
}

.form-input:focus {
  outline: none;
  border-color: #29b6f6;
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 20px rgba(41, 182, 246, 0.15);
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

.btn-submit {
  padding: 16px;
  font-size: 16px;
  margin-top: 8px;
  position: relative;
}

.btn-submit:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.btn-spinner {
  display: inline-block;
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.auth-link {
  text-align: center;
  margin-top: 24px;
  color: #9e9e9e;
  font-size: 14px;
}

.auth-link a {
  color: #4fc3f7;
  font-weight: 500;
  margin-left: 4px;
}

.auth-link a:hover {
  text-decoration: underline;
}

@media (max-width: 480px) {
  .auth-card {
    padding: 36px 24px;
  }
  
  h1 {
    font-size: 28px;
  }
}
</style>

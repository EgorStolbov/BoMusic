<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import UploadTrack from './UploadTrack.vue'
import { auth } from '../api'
import { clearTokens } from '../api'

const router = useRouter()
const route = useRoute()
const authTrigger = ref(0)

const isLoggedIn = computed(() => {
  authTrigger.value
  return !!localStorage.getItem('token')
})
const username = computed(() => {
  authTrigger.value
  return localStorage.getItem('username') || ''
})
const userId = computed(() => {
  authTrigger.value
  return localStorage.getItem('userId')
})

const updateAuth = () => {
  authTrigger.value++
}

const logout = async () => {
  try {
    await auth.logout()
  } catch (e) {
    // Ignore server errors during logout
  } finally {
    clearTokens()
    window.dispatchEvent(new Event('auth-change'))
    window.dispatchEvent(new Event('player-reset'))
    updateAuth()
    router.push({ name: 'login' })
  }
}

const handleStorageChange = (e) => {
  if (e.key === 'token' || e.key === 'refreshToken' || e.key === 'userId' || e.key === 'username') {
    updateAuth()
  }
}

onMounted(() => {
  window.addEventListener('storage', handleStorageChange)
  window.addEventListener('auth-change', updateAuth)
})

onUnmounted(() => {
  window.removeEventListener('storage', handleStorageChange)
  window.removeEventListener('auth-change', updateAuth)
})

watch(() => route.path, () => {
  updateAuth()
})
</script>

<template>
  <nav class="navbar">
    <div class="nav-content">
      <router-link to="/" class="logo">
        <span class="logo-icon">
          <svg width="20" height="20" viewBox="0 0 20 20" fill="white">
            <!-- B -->
            <path d="M3 3h4a3 3 0 012.1 5.1A3.5 3.5 0 017.5 15H3V3z"/>
            <path d="M3 8.5h3.5" stroke="white" stroke-width="1"/>
            <!-- o -->
            <circle cx="14.5" cy="11.3" r="3.2"/>
          </svg>
        </span>
        <span class="logo-text">BoMusic</span>
      </router-link>
      <div class="nav-links">
        <template v-if="isLoggedIn">
          <router-link to="/" class="nav-link">Главная</router-link>
          <router-link to="/search" class="nav-link">Поиск</router-link>
          <router-link to="/playlists" class="nav-link">Мои плейлисты</router-link>
          <UploadTrack />
          <span class="user-greeting">
            <span class="user-avatar">{{ username ? username[0].toUpperCase() : '?' }}</span>
            {{ username }}
          </span>
          <button @click="logout" class="btn-secondary btn-logout" title="Выйти">
            <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6 14H3a1 1 0 01-1-1V3a1 1 0 011-1h3"/>
              <path d="M10 11l3-3-3-3"/>
              <path d="M13 8H6"/>
            </svg>
            <span class="btn-text">Выйти</span>
          </button>
        </template>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.navbar {
  background: rgba(15, 12, 41, 0.85);
  backdrop-filter: blur(20px);
  padding: calc(12px + env(safe-area-inset-top, 0px)) 0 12px;
  position: sticky;
  top: 0;
  z-index: 100;
  border-bottom: 1px solid rgba(79, 195, 247, 0.1);
  box-shadow: 0 4px 30px rgba(0, 0, 0, 0.3);
}

.nav-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.logo {
  font-size: 28px;
  font-weight: 800;
  background: linear-gradient(135deg, #29b6f6 0%, #81d4fa 50%, #4fc3f7 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  display: flex;
  align-items: center;
  gap: 8px;
  text-decoration: none;
  transition: all 0.3s;
  letter-spacing: 1px;
}

.logo-text {
  display: inline;
}

.logo:hover {
  filter: brightness(1.2);
  transform: scale(1.02);
}

.logo-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  border-radius: 10px;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1) rotate(0deg);
  }
  50% {
    transform: scale(1.1) rotate(5deg);
  }
}

.nav-links {
  display: flex;
  gap: 16px;
  align-items: center;
}

.nav-link {
  color: #b0b0b0;
  font-weight: 500;
  padding: 8px 16px;
  border-radius: 12px;
  transition: all 0.3s;
  position: relative;
}

.nav-link::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 0;
  height: 2px;
  background: linear-gradient(90deg, #29b6f6, #4fc3f7);
  border-radius: 1px;
  transition: width 0.3s;
}

.nav-link:hover {
  color: #4fc3f7;
  background: rgba(79, 195, 247, 0.08);
}

.nav-link:hover::after {
  width: 60%;
}

.nav-link.router-link-active {
  color: #4fc3f7;
  background: rgba(79, 195, 247, 0.12);
}

.nav-link.router-link-active::after {
  width: 60%;
}

.user-greeting {
  color: #b0b0b0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 20px;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateX(10px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #29b6f6, #0288d1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 14px;
  font-weight: 600;
}

.btn-logout {
  padding: 8px 16px;
  font-size: 13px;
  border-color: rgba(244, 67, 54, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.btn-logout:hover {
  background: rgba(244, 67, 54, 0.15);
  border-color: #f44336;
  box-shadow: 0 4px 15px rgba(244, 67, 54, 0.2);
}

@media (max-width: 768px) {
  .nav-content {
    flex-direction: row;
    gap: 8px;
    flex-wrap: nowrap;
    justify-content: space-between;
    align-items: center;
  }

  .logo {
    font-size: 22px;
  }

  .logo-text {
    display: none;
  }

  .nav-links {
    gap: 6px;
    flex-shrink: 0;
  }

  .nav-link {
    padding: 6px 10px;
    font-size: 13px;
  }

  .user-greeting {
    display: none;
  }

  .btn-logout {
    padding: 8px 10px;
    font-size: 13px;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .btn-logout .btn-text {
    display: none;
  }
}
</style>

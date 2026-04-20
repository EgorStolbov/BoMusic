<script setup>
import { RouterView } from 'vue-router'
import NavBar from './components/NavBar.vue'
import Player from './components/Player.vue'
</script>

<template>
  <div id="app">
    <NavBar />
    <main class="container">
      <RouterView />
    </main>
    <Player />
  </div>
</template>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
  background: linear-gradient(135deg, #0f0c29 0%, #1a1a3e 30%, #24243e 60%, #1b2838 100%);
  background-attachment: fixed;
  color: #e0e0e0;
  height: 100dvh;
  overflow: hidden;
  padding-top: env(safe-area-inset-top, 0px);
}

#app {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding-left: env(safe-area-inset-left, 0px);
  padding-right: env(safe-area-inset-right, 0px);
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 20px calc(120px + env(safe-area-inset-bottom, 0px));
  width: 100%;
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.container::-webkit-scrollbar {
  display: none;
}

a {
  color: #4fc3f7;
  text-decoration: none;
  transition: color 0.2s, text-shadow 0.2s;
}

a:hover {
  color: #81d4fa;
  text-shadow: 0 0 8px rgba(79, 195, 247, 0.4);
  text-decoration: none;
}

button {
  cursor: pointer;
  border: none;
  border-radius: 24px;
  padding: 12px 24px;
  font-size: 14px;
  font-weight: 600;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
}

button::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  transition: width 0.4s, height 0.4s;
}

button:hover::before {
  width: 200%;
  height: 200%;
}

button:active {
  transform: scale(0.96);
}

.btn-primary {
  background: linear-gradient(135deg, #29b6f6 0%, #0288d1 100%);
  color: #ffffff;
  box-shadow: 0 4px 15px rgba(41, 182, 246, 0.3);
}

.btn-primary:hover {
  box-shadow: 0 6px 20px rgba(41, 182, 246, 0.5);
  transform: translateY(-2px);
}

.btn-primary:hover::before {
  width: 250%;
  height: 250%;
}

.btn-secondary {
  background: rgba(255, 255, 255, 0.08);
  color: #e0e0e0;
  border: 1px solid rgba(79, 195, 247, 0.3);
  backdrop-filter: blur(10px);
}

.btn-secondary:hover {
  background: rgba(79, 195, 247, 0.15);
  border-color: #4fc3f7;
  box-shadow: 0 4px 15px rgba(79, 195, 247, 0.2);
}

input, textarea {
  width: 100%;
  padding: 14px 18px;
  border-radius: 12px;
  border: 1px solid rgba(79, 195, 247, 0.2);
  background: rgba(255, 255, 255, 0.05);
  color: #e0e0e0;
  font-size: 14px;
  transition: all 0.3s;
  backdrop-filter: blur(5px);
}

input:focus, textarea:focus {
  outline: none;
  border-color: #4fc3f7;
  background: rgba(255, 255, 255, 0.08);
  box-shadow: 0 0 20px rgba(79, 195, 247, 0.15);
}

input::placeholder, textarea::placeholder {
  color: rgba(224, 224, 224, 0.4);
}

/* Animations */
@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateX(-30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.05);
  }
}

@keyframes glow {
  0%, 100% {
    box-shadow: 0 0 5px rgba(79, 195, 247, 0.3);
  }
  50% {
    box-shadow: 0 0 20px rgba(79, 195, 247, 0.6);
  }
}
@media (max-width: 768px) {
  .container {
    padding: 16px 12px;
  }
}
</style>

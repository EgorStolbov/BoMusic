import { createRouter, createWebHistory } from 'vue-router'
import LoginView from './views/LoginView.vue'
import RegisterView from './views/RegisterView.vue'
import PlaylistsView from './views/PlaylistsView.vue'
import PlaylistView from './views/PlaylistView.vue'
import HomeView from './views/HomeView.vue'
import SearchView from './views/SearchView.vue'
import ArtistView from './views/ArtistView.vue'
import AlbumView from './views/AlbumView.vue'

const routes = [
  { path: '/', name: 'home', component: HomeView },
  { path: '/search', name: 'search', component: SearchView, meta: { requiresAuth: true } },
  { path: '/login', name: 'login', component: LoginView },
  { path: '/register', name: 'register', component: RegisterView },
  { path: '/playlists', name: 'playlists', component: PlaylistsView, meta: { requiresAuth: true } },
  { path: '/playlists/:id', name: 'playlist', component: PlaylistView, meta: { requiresAuth: true } },
  { path: '/artist/:id', name: 'artist', component: ArtistView, meta: { requiresAuth: true } },
  { path: '/album/:id', name: 'album', component: AlbumView, meta: { requiresAuth: true } }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  
  if (!token && to.name !== 'login' && to.name !== 'register') {
    next({ name: 'login' })
  } else if (token && (to.name === 'login' || to.name === 'register')) {
    next({ name: 'home' })
  } else {
    next()
  }
})

export default router

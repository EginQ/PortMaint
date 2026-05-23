import { createApp } from 'vue'
import App from './App.vue'
import { authApi } from './api'
import router from './router'
import { getToken, logout, setUser } from './utils/auth'
import './styles/base.css'

async function bootstrap() {
  if (getToken()) {
    try {
      const profile = await authApi.profile()
      setUser(profile)
    } catch (e) {
      logout()
    }
  }

  createApp(App).use(router).mount('#app')
}

bootstrap()

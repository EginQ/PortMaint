import { http } from '../http'

export const authApi = {
  login(payload) {
    return http.post('/auth/login', payload)
  },
  profile() {
    return http.get('/auth/me')
  },
  logout() {
    return http.post('/auth/logout', {})
  }
}

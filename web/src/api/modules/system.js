import { http } from '../http'

export const systemApi = {
  listUsers(query = '') {
    return http.get(`/users${query}`)
  },
  updateUser(id, payload) {
    return http.put(`/users/${id}`, payload)
  },
  listRoles() {
    return http.get('/roles')
  }
}

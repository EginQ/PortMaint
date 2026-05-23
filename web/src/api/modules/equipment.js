import { http } from '../http'

export const equipmentApi = {
  list(query = '') {
    return http.get(`/equipment${query}`)
  },
  detail(id) {
    return http.get(`/equipment/${id}`)
  },
  maintenanceTimeline(id, query = '') {
    return http.get(`/equipment/${id}/timeline${query}`)
  }
}

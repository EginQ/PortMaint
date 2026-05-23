import { http } from '../http'

export const statsApi = {
  maintenance(query = '') {
    return http.get(`/stats/maintenance${query}`)
  },
  defect(query = '') {
    return http.get(`/stats/defect${query}`)
  },
  material(query = '') {
    return http.get(`/stats/material${query}`)
  }
}

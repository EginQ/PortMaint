import { http } from '../http'

export const dashboardApi = {
  fetchSummary(params = '') {
    return http.get(`/dashboard/summary${params}`)
  }
}

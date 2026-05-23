import { http } from '../http'

export const materialApi = {
  listMaterials(query = '') {
    return http.get(`/materials${query}`)
  },
  listUsage(query = '') {
    return http.get(`/material-usage${query}`)
  },
  listPurchasePlans(query = '') {
    return http.get(`/purchase-plans${query}`)
  },
  createPurchasePlan(payload) {
    return http.post('/purchase-plans', payload)
  }
}

import { http } from '../http'

export const auditApi = {
  listPlanAudits(query = '') {
    return http.get(`/maintenance-plans/audits${query}`)
  },
  reviewPlan(id, payload) {
    return http.post(`/maintenance-plans/${id}/review`, payload)
  },
  listDefectAudits(query = '') {
    return http.get(`/defects/audits${query}`)
  },
  reviewDefect(id, payload) {
    return http.post(`/defects/${id}/review`, payload)
  },
  listPurchasePlanAudits(query = '') {
    return http.get(`/purchase-plans/audits${query}`)
  },
  reviewPurchasePlan(id, payload) {
    return http.post(`/purchase-plans/${id}/review`, payload)
  }
}
